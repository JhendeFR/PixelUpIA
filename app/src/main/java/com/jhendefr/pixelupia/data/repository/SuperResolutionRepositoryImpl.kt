package com.jhendefr.pixelupia.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.jhendefr.pixelupia.data.media.EditorBitmapRenderer
import com.jhendefr.pixelupia.data.media.PhotoEditorStorageDataSource
import com.jhendefr.pixelupia.data.ml.ImageUtils
import com.jhendefr.pixelupia.data.ml.SuperResolutionDataSource
import com.jhendefr.pixelupia.domain.model.EditorSaveResult
import com.jhendefr.pixelupia.domain.model.GeometryEdit
import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.domain.model.SuperResolutionModel
import com.jhendefr.pixelupia.domain.model.SuperResolutionOutput
import com.jhendefr.pixelupia.domain.model.SuperResolutionPlan
import com.jhendefr.pixelupia.domain.model.SuperResolutionProgress
import com.jhendefr.pixelupia.domain.model.SuperResolutionStrategy
import com.jhendefr.pixelupia.domain.repository.SuperResolutionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

class SuperResolutionRepositoryImpl(
    private val context: Context,
    private val superResolutionDataSource: SuperResolutionDataSource,
    private val storageDataSource: PhotoEditorStorageDataSource
) : SuperResolutionRepository {

    override suspend fun enhanceImage(
        sourceUri: Uri,
        existingBasePath: String?,
        geometry: GeometryEdit?,
        model: SuperResolutionModel,
        strategy: SuperResolutionStrategy,
        onProgress: (SuperResolutionProgress) -> Unit
    ): Result<SuperResolutionOutput> = withContext(Dispatchers.Default) {
        val startTime = System.currentTimeMillis()
        var loaded: Bitmap? = null
        var afterGeometry: Bitmap? = null
        var preparedInput: Bitmap? = null
        var upscaled: Bitmap? = null

        try {
            onProgress(SuperResolutionProgress(0, 1, "Preparando imagen de entrada..."))

            loaded = withContext(Dispatchers.IO) {
                if (!existingBasePath.isNullOrBlank()) {
                    BitmapFactory.decodeFile(existingBasePath)
                } else {
                    // Cargar a resolucion completa (hasta 8192 px) para que los recortes de detalle conserven pixeles nativos
                    ImageUtils.loadCorrectlyOrientedBitmap(context, sourceUri, maxDimension = 8192)
                }
            } ?: return@withContext Result.failure(IllegalStateException("No se pudo decodificar la imagen"))

            afterGeometry = if (geometry != null && !geometry.isIdentity) {
                EditorBitmapRenderer.applyGeometry(loaded, geometry)
            } else {
                loaded
            }
            if (afterGeometry !== loaded) {
                loaded.recycle()
                loaded = null
            }

            val geomW = afterGeometry.width
            val geomH = afterGeometry.height
            val longEdge = max(geomW, geomH)

            // Aplicar politica Caso A (<= 1536 px nativo) vs Caso B (> 1536 px -> escalado bilineal suave a 1536 px)
            preparedInput = if (strategy == SuperResolutionStrategy.DOWNSCALE_TO_1536_THEN_4X &&
                longEdge > SuperResolutionPlan.MAX_DIRECT_LONG_EDGE_PX
            ) {
                val factor = SuperResolutionPlan.MAX_DIRECT_LONG_EDGE_PX.toFloat() / longEdge.toFloat()
                val targetW = (geomW * factor).roundToInt().coerceAtLeast(1)
                val targetH = (geomH * factor).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(afterGeometry, targetW, targetH, true)
            } else if (longEdge > SuperResolutionPlan.MAX_DIRECT_LONG_EDGE_PX) {
                // Salvaguarda de memoria RAM (maximo 1536 px -> 6144 px 4x)
                val factor = SuperResolutionPlan.MAX_DIRECT_LONG_EDGE_PX.toFloat() / longEdge.toFloat()
                val targetW = (geomW * factor).roundToInt().coerceAtLeast(1)
                val targetH = (geomH * factor).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(afterGeometry, targetW, targetH, true)
            } else {
                afterGeometry
            }
            if (preparedInput !== afterGeometry) {
                afterGeometry.recycle()
                afterGeometry = null
            }

            // Guardar miniatura "Antes" para el comparador interactivo Antes / Despues
            val cacheDir = File(context.cacheDir, "super_resolution").apply { mkdirs() }
            cleanupOldCacheFiles(cacheDir)
            val batchId = UUID.randomUUID().toString().take(8)
            val beforeFile = File(cacheDir, "before_$batchId.png")
            withContext(Dispatchers.IO) {
                savePreviewPng(preparedInput, beforeFile, maxDimension = 1600)
            }

            // Ejecutar inferencia Real-ESRGAN por mosaicos 128x128 -> 512x512
            upscaled = superResolutionDataSource.upscaleTiled(
                source = preparedInput,
                model = model,
                onProgress = onProgress
            )

            onProgress(SuperResolutionProgress(1, 1, "Finalizando imagen mejorada..."))

            val outW = upscaled.width
            val outH = upscaled.height
            val enhancedFile = File(cacheDir, "enhanced_$batchId.png")
            withContext(Dispatchers.IO) {
                FileOutputStream(enhancedFile).use { fos ->
                    upscaled.compress(Bitmap.CompressFormat.PNG, 100, fos)
                }
            }

            Result.success(
                SuperResolutionOutput(
                    enhancedCachePath = enhancedFile.absolutePath,
                    beforePreviewPath = beforeFile.absolutePath,
                    outputWidth = outW,
                    outputHeight = outH,
                    model = model,
                    elapsedMillis = System.currentTimeMillis() - startTime
                )
            )
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (oom: OutOfMemoryError) {
            Result.failure(IllegalStateException("Memoria RAM insuficiente para esta resolución. Intenta recortar un detalle."))
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            if (upscaled != null && !upscaled.isRecycled) upscaled.recycle()
            if (preparedInput != null && !preparedInput.isRecycled) preparedInput.recycle()
            if (afterGeometry != null && afterGeometry !== preparedInput && !afterGeometry.isRecycled) afterGeometry.recycle()
            if (loaded != null && loaded !== afterGeometry && loaded !== preparedInput && !loaded.isRecycled) loaded.recycle()
        }
    }

    override suspend fun saveEnhancedCopy(
        sourcePhoto: Photo,
        enhancedCachePath: String,
        model: SuperResolutionModel
    ): EditorSaveResult = withContext(Dispatchers.IO) {
        val bitmap = BitmapFactory.decodeFile(enhancedCachePath)
            ?: return@withContext EditorSaveResult.Error("No se encontró el resultado de Super-Resolución")
        try {
            val suffix = if (model == SuperResolutionModel.ULTRA_SHARP) "sr_ultra" else "sr"
            storageDataSource.saveBitmapAsCopy(sourcePhoto, bitmap, nameSuffix = suffix)
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    private fun savePreviewPng(source: Bitmap, targetFile: File, maxDimension: Int) {
        val longEdge = max(source.width, source.height)
        val preview = if (longEdge > maxDimension) {
            val factor = maxDimension.toFloat() / longEdge.toFloat()
            Bitmap.createScaledBitmap(
                source,
                (source.width * factor).roundToInt().coerceAtLeast(1),
                (source.height * factor).roundToInt().coerceAtLeast(1),
                true
            )
        } else {
            source
        }
        try {
            FileOutputStream(targetFile).use { fos ->
                preview.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
        } finally {
            if (preview !== source && !preview.isRecycled) preview.recycle()
        }
    }

    private fun cleanupOldCacheFiles(dir: File) {
        val files = dir.listFiles()?.sortedByDescending { it.lastModified() } ?: return
        if (files.size > 12) {
            files.drop(12).forEach { runCatching { it.delete() } }
        }
    }
}
