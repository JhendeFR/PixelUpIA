package com.jhendefr.pixelupia.domain.model

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Catalogo de modelos de Super-Resolucion (float32 [0..1] RGB, 128x128 -> 512x512).
 */
enum class SuperResolutionModel(
    val shortLabel: String,
    val displayName: String,
    val description: String,
    val assetPath: String,
    val metadataAssetPath: String,
    val scaleFactor: Int = 4,
    val inputTileSize: Int = 128,
    val outputTileSize: Int = 512
) {
    GENERAL_X4V3(
        shortLabel = "Estándar",
        displayName = "Real-ESRGAN General",
        description = "Rápido y equilibrado. Ideal para mejorar nitidez general, capturas y fotos de mensajería en segundos.",
        assetPath = "models/super_resolution/real_esrgan_general_x4v3.tflite",
        metadataAssetPath = "models/super_resolution/real_esrgan_general_x4v3_metadata.json",
        scaleFactor = 4,
        inputTileSize = 128,
        outputTileSize = 512
    ),
    ULTRA_SHARP(
        shortLabel = "Máxima calidad",
        displayName = "UltraSharp",
        description = "Reconstrucción profunda de texturas y detalles finos. Ideal para rostros, paisajes y recortes exigentes; toma más tiempo.",
        assetPath = "models/super_resolution/4x_ultrasharp.tflite",
        metadataAssetPath = "models/super_resolution/4x_ultrasharp_metadata.json",
        scaleFactor = 4,
        inputTileSize = 128,
        outputTileSize = 512
    )
}

enum class SuperResolutionCase {
    /** Caso A: lado mayor <= 1536 px -> procesamiento nativo 100% sin reduccion previa. */
    DIRECT_NATIVE_4X,
    /** Caso B: lado mayor > 1536 px -> requiere elegir entre optimizar completa (1536 -> 4x) o recortar detalle. */
    HIGH_RES_REQUIRES_CHOICE
}

enum class SuperResolutionStrategy {
    /** Procesa al 100% del tamano de entrada (Caso A o recorte <= 1536 px). */
    NATIVE_4X,
    /** Reduce primero con escalado bilineal suave a 1536 px en lado mayor y luego aplica 4x (Caso B). */
    DOWNSCALE_TO_1536_THEN_4X
}

data class SuperResolutionPlan(
    val sourceWidth: Int,
    val sourceHeight: Int,
    val processingWidth: Int,
    val processingHeight: Int,
    val outputWidth: Int,
    val outputHeight: Int,
    val resolutionCase: SuperResolutionCase,
    val estimatedTiles: Int
) {
    val outputMegapixels: Double
        get() = (outputWidth.toDouble() * outputHeight.toDouble()) / 1_000_000.0

    val estimatedRamMb: Int
        get() = ((outputWidth.toLong() * outputHeight.toLong() * 4L) / (1024L * 1024L)).toInt().coerceAtLeast(1)

    companion object {
        const val MAX_DIRECT_LONG_EDGE_PX = 1536
        const val CROP_TRIGGER_LONG_EDGE_PX = 1080
        const val TILE_INPUT_SIZE = 128
        const val TILE_OVERLAP_IN = 8
        const val TILE_STRIDE_IN = TILE_INPUT_SIZE - (TILE_OVERLAP_IN * 2) // 112 px

        fun create(sourceWidth: Int, sourceHeight: Int, scaleFactor: Int = 4): SuperResolutionPlan {
            val w = sourceWidth.coerceAtLeast(1)
            val h = sourceHeight.coerceAtLeast(1)
            val longEdge = max(w, h)
            val isHighRes = longEdge > MAX_DIRECT_LONG_EDGE_PX

            val procW: Int
            val procH: Int
            if (isHighRes) {
                val factor = MAX_DIRECT_LONG_EDGE_PX.toFloat() / longEdge.toFloat()
                procW = (w * factor).roundToInt().coerceAtLeast(1)
                procH = (h * factor).roundToInt().coerceAtLeast(1)
            } else {
                procW = w
                procH = h
            }

            val tilesX = countTilesForAxis(procW)
            val tilesY = countTilesForAxis(procH)

            return SuperResolutionPlan(
                sourceWidth = w,
                sourceHeight = h,
                processingWidth = procW,
                processingHeight = procH,
                outputWidth = procW * scaleFactor,
                outputHeight = procH * scaleFactor,
                resolutionCase = if (isHighRes) {
                    SuperResolutionCase.HIGH_RES_REQUIRES_CHOICE
                } else {
                    SuperResolutionCase.DIRECT_NATIVE_4X
                },
                estimatedTiles = tilesX * tilesY
            )
        }

        fun countTilesForAxis(lengthPx: Int): Int {
            if (lengthPx <= TILE_INPUT_SIZE) return 1
            return ceil((lengthPx - TILE_OVERLAP_IN * 2).toDouble() / TILE_STRIDE_IN.toDouble())
                .toInt()
                .coerceAtLeast(1)
        }
    }
}

data class SuperResolutionProgress(
    val completedTiles: Int,
    val totalTiles: Int,
    val phaseLabel: String
) {
    val fraction: Float
        get() = if (totalTiles <= 0) 0f else (completedTiles.toFloat() / totalTiles.toFloat()).coerceIn(0f, 1f)
}

data class SuperResolutionOutput(
    val enhancedCachePath: String,
    val beforePreviewPath: String,
    val outputWidth: Int,
    val outputHeight: Int,
    val model: SuperResolutionModel,
    val elapsedMillis: Long
)
