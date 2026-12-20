package com.jhendefr.pixelupia.data.media

import android.content.Context
import android.media.ExifInterface
import com.jhendefr.pixelupia.domain.classifier.ScreenshotSourceClassifier
import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.domain.model.ScreenshotSubAlbum
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Ejecuta la cadena completa de clasificacion de capturas de pantalla:
 * 1) Regex sobre nombre de archivo + normalizacion de paquetes/actividades (ScreenshotSourceClassifier).
 * 2) Inspeccion EXIF (TAG_SOFTWARE y TAG_IMAGE_DESCRIPTION) para nombres genericos, con cache en memoria.
 * 3) Fallback a "Otras capturas".
 */
class ScreenshotMetadataExtractor(
    private val context: Context
) {
    private val resolvedAppCache = ConcurrentHashMap<Long, String>()

    suspend fun groupScreenshotsBySourceApp(allPhotos: List<Photo>): List<ScreenshotSubAlbum> =
        withContext(Dispatchers.IO) {
            val screenshots = allPhotos.filter { ScreenshotSourceClassifier.isScreenshot(it) }
            if (screenshots.isEmpty()) return@withContext emptyList()

            val grouped = LinkedHashMap<String, MutableList<Photo>>()
            for (photo in screenshots) {
                val appName = resolveSourceApp(photo)
                grouped.getOrPut(appName) { mutableListOf() }.add(photo)
            }

            grouped.entries
                .map { (appName, photosInApp) ->
                    val sorted = photosInApp.sortedByDescending { it.dateTaken }
                    ScreenshotSubAlbum(
                        appName = appName,
                        photos = sorted,
                        coverUri = sorted.first().uri,
                        lastModified = sorted.first().dateTaken,
                        totalSize = sorted.sumOf { it.size }
                    )
                }
                .sortedWith(
                    compareBy<ScreenshotSubAlbum> {
                        it.appName == ScreenshotSourceClassifier.FALLBACK_OTHER_SCREENSHOTS
                    }.thenByDescending { it.photoCount }
                        .thenBy { it.appName.lowercase() }
                )
        }

    fun resolveSourceApp(photo: Photo): String {
        resolvedAppCache[photo.id]?.let { return it }

        // Paso 1: Regex sobre el nombre de archivo
        val fromFileName = photo.sourceApp?.takeIf { it.isNotBlank() }
            ?: ScreenshotSourceClassifier.extractSourceApp(photo.name)
        if (!fromFileName.isNullOrBlank()) {
            resolvedAppCache[photo.id] = fromFileName
            return fromFileName
        }

        // Paso 2: Inspeccion EXIF (TAG_SOFTWARE / TAG_IMAGE_DESCRIPTION)
        val fromExif = inspectExifSource(photo)
        if (!fromExif.isNullOrBlank()) {
            resolvedAppCache[photo.id] = fromExif
            return fromExif
        }

        // Paso 3: Fallback
        val fallback = ScreenshotSourceClassifier.FALLBACK_OTHER_SCREENSHOTS
        resolvedAppCache[photo.id] = fallback
        return fallback
    }

    private fun inspectExifSource(photo: Photo): String? {
        return runCatching {
            context.contentResolver.openInputStream(photo.uri)?.use { stream ->
                val exif = ExifInterface(stream)
                val software = exif.getAttribute(ExifInterface.TAG_SOFTWARE)
                val description = exif.getAttribute(ExifInterface.TAG_IMAGE_DESCRIPTION)
                ScreenshotSourceClassifier.extractFromExifMetadata(software, description)
            }
        }.getOrNull()
    }
}
