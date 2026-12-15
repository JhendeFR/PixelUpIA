package com.jhendefr.pixelupia.data.media

import android.app.RecoverableSecurityException
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.jhendefr.pixelupia.data.ml.ImageUtils
import com.jhendefr.pixelupia.domain.model.EditState
import com.jhendefr.pixelupia.domain.model.EditorSaveMode
import com.jhendefr.pixelupia.domain.model.EditorSaveResult
import com.jhendefr.pixelupia.domain.model.Photo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PhotoEditorStorageDataSource(
    private val context: Context
) {
    private val preservedExifTags = listOf(
        ExifInterface.TAG_DATETIME,
        ExifInterface.TAG_DATETIME_ORIGINAL,
        ExifInterface.TAG_DATETIME_DIGITIZED,
        ExifInterface.TAG_MAKE,
        ExifInterface.TAG_MODEL,
        ExifInterface.TAG_F_NUMBER,
        ExifInterface.TAG_EXPOSURE_TIME,
        ExifInterface.TAG_FOCAL_LENGTH,
        "PhotographicSensitivity",
        "ISOSpeedRatings",
        ExifInterface.TAG_GPS_LATITUDE,
        ExifInterface.TAG_GPS_LATITUDE_REF,
        ExifInterface.TAG_GPS_LONGITUDE,
        ExifInterface.TAG_GPS_LONGITUDE_REF,
        ExifInterface.TAG_GPS_ALTITUDE,
        ExifInterface.TAG_GPS_ALTITUDE_REF
    )

    suspend fun saveEditedPhoto(
        sourcePhoto: Photo,
        editState: EditState,
        saveMode: EditorSaveMode,
        writePermissionGranted: Boolean
    ): EditorSaveResult = withContext(Dispatchers.IO) {
        try {
            // En Android 11+, solicitar permiso explicito de escritura antes de sobrescribir el original
            if (saveMode == EditorSaveMode.OVERWRITE_ORIGINAL &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                !writePermissionGranted
            ) {
                val pendingIntent = MediaStore.createWriteRequest(
                    context.contentResolver,
                    listOf(sourcePhoto.uri)
                )
                return@withContext EditorSaveResult.RequiresWritePermission(pendingIntent.intentSender)
            }

            val sourceExifSnapshot = readBasicExifTags(sourcePhoto.uri)
            val sourceBitmap = if (editState.hasEnhancedBase) {
                BitmapFactory.decodeFile(editState.enhancedBasePath)
            } else {
                ImageUtils.loadCorrectlyOrientedBitmap(
                    context = context,
                    uri = sourcePhoto.uri,
                    maxDimension = 4096
                )
            } ?: return@withContext EditorSaveResult.Error("No se pudo cargar la imagen base")

            val rendered = try {
                EditorBitmapRenderer.render(sourceBitmap, editState)
            } finally {
                if (!sourceBitmap.isRecycled) sourceBitmap.recycle()
            }

            try {
                when (saveMode) {
                    EditorSaveMode.SAVE_AS_COPY -> saveAsCopy(sourcePhoto, rendered, sourceExifSnapshot)
                    EditorSaveMode.OVERWRITE_ORIGINAL -> overwriteOriginal(sourcePhoto, rendered, sourceExifSnapshot)
                }
            } finally {
                if (!rendered.isRecycled) rendered.recycle()
            }
        } catch (sec: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && sec is RecoverableSecurityException) {
                EditorSaveResult.RequiresWritePermission(sec.userAction.actionIntent.intentSender)
            } else {
                EditorSaveResult.Error("Permiso denegado para modificar la imagen")
            }
        } catch (e: Exception) {
            EditorSaveResult.Error(e.message ?: "Error al guardar la foto editada")
        }
    }

    suspend fun saveBitmapAsCopy(
        sourcePhoto: Photo,
        bitmap: Bitmap,
        nameSuffix: String = "sr"
    ): EditorSaveResult = withContext(Dispatchers.IO) {
        try {
            val exif = readBasicExifTags(sourcePhoto.uri)
            saveAsCopy(sourcePhoto, bitmap, exif, nameSuffix)
        } catch (e: Exception) {
            EditorSaveResult.Error(e.message ?: "Error al guardar la copia mejorada")
        }
    }

    private fun saveAsCopy(
        sourcePhoto: Photo,
        bitmap: Bitmap,
        exifTags: Map<String, String>,
        nameSuffix: String = "edit"
    ): EditorSaveResult {
        val baseName = sourcePhoto.name.substringBeforeLast('.').ifBlank { "PixelUp" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val displayName = "${baseName}_${nameSuffix}_$stamp.jpg"
        val relativePath = resolveRelativePath(sourcePhoto.folderName)

        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.DATE_TAKEN, sourcePhoto.dateTaken)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, relativePath)
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val targetUri = context.contentResolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            values
        ) ?: return EditorSaveResult.Error("No se pudo crear la copia en la galería")

        try {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)) {
                    throw IllegalStateException("Error al codificar la imagen JPEG")
                }
            } ?: throw IllegalStateException("No se pudo abrir el flujo de escritura")

            writeBasicExifTags(targetUri, exifTags)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val publish = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                context.contentResolver.update(targetUri, publish, null, null)
            }
            return EditorSaveResult.Saved(
                message = "Copia guardada en ${sourcePhoto.folderName}",
                overwrittenOriginal = false
            )
        } catch (e: Exception) {
            runCatching { context.contentResolver.delete(targetUri, null, null) }
            throw e
        }
    }

    private fun overwriteOriginal(
        sourcePhoto: Photo,
        bitmap: Bitmap,
        exifTags: Map<String, String>
    ): EditorSaveResult {
        val isPng = sourcePhoto.mimeType.equals("image/png", ignoreCase = true)
        val format = if (isPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        val quality = if (isPng) 100 else 95

        context.contentResolver.openOutputStream(sourcePhoto.uri, "wt")?.use { out ->
            if (!bitmap.compress(format, quality, out)) {
                throw IllegalStateException("Error al guardar el archivo sobrescrito")
            }
        } ?: return EditorSaveResult.Error("No se pudo abrir el archivo original para escritura")

        if (!isPng) {
            writeBasicExifTags(sourcePhoto.uri, exifTags)
        }

        runCatching {
            val touch = ContentValues().apply {
                put(MediaStore.Images.Media.DATE_MODIFIED, System.currentTimeMillis() / 1000L)
            }
            context.contentResolver.update(sourcePhoto.uri, touch, null, null)
        }

        return EditorSaveResult.Saved(
            message = "Imagen original actualizada",
            overwrittenOriginal = true
        )
    }

    private fun readBasicExifTags(uri: Uri): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                for (tag in preservedExifTags) {
                    val value = exif.getAttribute(tag)
                    if (!value.isNullOrBlank()) {
                        result[tag] = value
                    }
                }
            }
        }
        return result
    }

    private fun writeBasicExifTags(uri: Uri, tags: Map<String, String>) {
        if (tags.isEmpty()) return
        runCatching {
            context.contentResolver.openFileDescriptor(uri, "rw")?.use { pfd ->
                val exif = ExifInterface(pfd.fileDescriptor)
                for ((tag, value) in tags) {
                    exif.setAttribute(tag, value)
                }
                exif.setAttribute(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL.toString()
                )
                exif.saveAttributes()
            }
        }
    }

    private fun resolveRelativePath(folderName: String): String {
        val clean = folderName.trim().trim('/')
        return when {
            clean.isEmpty() -> "Pictures/PixelUpIA/"
            clean.equals("Camera", ignoreCase = true) -> "DCIM/Camera/"
            clean.equals("Screenshots", ignoreCase = true) -> "Pictures/Screenshots/"
            clean.startsWith("DCIM", ignoreCase = true) -> "$clean/"
            clean.startsWith("Pictures", ignoreCase = true) -> "$clean/"
            else -> "Pictures/$clean/"
        }
    }
}
