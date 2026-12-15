package com.jhendefr.pixelupia.data.media

import android.content.Context
import android.graphics.BitmapFactory
import android.media.ExifInterface
import android.net.Uri
import com.jhendefr.pixelupia.domain.model.PhotoExifData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

data class RawPhotoMediaMetadata(
    val widthPx: Int,
    val heightPx: Int,
    val exif: PhotoExifData
)

class PhotoExifMetadataDataSource(
    private val context: Context
) {
    suspend fun readMetadata(uri: Uri): RawPhotoMediaMetadata = withContext(Dispatchers.IO) {
        var width = 0
        var height = 0

        runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            }
            width = opts.outWidth.coerceAtLeast(0)
            height = opts.outHeight.coerceAtLeast(0)
        }

        var exifData = PhotoExifData()
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)

                // Ajustar dimensiones si la orientacion EXIF rota 90 o 270 grados
                val orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
                if (orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
                    orientation == ExifInterface.ORIENTATION_ROTATE_270 ||
                    orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
                    orientation == ExifInterface.ORIENTATION_TRANSVERSE
                ) {
                    val tmp = width
                    width = height
                    height = tmp
                }

                val aperture = formatAperture(exif.getAttribute(ExifInterface.TAG_F_NUMBER))
                val shutter = formatExposureTime(exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME))
                val focal = formatFocalLength(exif.getAttribute(ExifInterface.TAG_FOCAL_LENGTH))
                val iso = formatIso(
                    exif.getAttribute("PhotographicSensitivity")
                        ?: exif.getAttribute("ISOSpeedRatings")
                )
                val lat = parseGpsCoordinate(
                    exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE),
                    exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE_REF)
                )
                val lon = parseGpsCoordinate(
                    exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE),
                    exif.getAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF)
                )

                exifData = PhotoExifData(
                    cameraMake = exif.getAttribute(ExifInterface.TAG_MAKE)?.trim()?.takeIf { it.isNotEmpty() },
                    cameraModel = exif.getAttribute(ExifInterface.TAG_MODEL)?.trim()?.takeIf { it.isNotEmpty() },
                    aperture = aperture,
                    shutterSpeed = shutter,
                    focalLength = focal,
                    iso = iso,
                    gpsLatitude = lat,
                    gpsLongitude = lon
                )
            }
        }

        RawPhotoMediaMetadata(
            widthPx = width,
            heightPx = height,
            exif = exifData
        )
    }

    companion object {
        internal fun parseRationalOrDouble(raw: String?): Double? {
            val clean = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            return if (clean.contains('/')) {
                val parts = clean.split('/')
                if (parts.size == 2) {
                    val num = parts[0].trim().toDoubleOrNull()
                    val den = parts[1].trim().toDoubleOrNull()
                    if (num != null && den != null && den != 0.0) num / den else null
                } else {
                    null
                }
            } else {
                clean.toDoubleOrNull()
            }
        }

        internal fun formatAperture(raw: String?): String? {
            val value = parseRationalOrDouble(raw) ?: return null
            if (value <= 0.0) return null
            val formatted = if (abs(value - value.roundToInt()) < 0.05) {
                String.format(Locale.US, "%.0f", value)
            } else {
                String.format(Locale.US, "%.1f", value)
            }
            return "f/$formatted"
        }

        internal fun formatExposureTime(raw: String?): String? {
            val seconds = parseRationalOrDouble(raw) ?: return null
            if (seconds <= 0.0) return null
            return if (seconds < 1.0) {
                val denom = (1.0 / seconds).roundToInt().coerceAtLeast(1)
                "1/$denom s"
            } else if (abs(seconds - seconds.roundToInt()) < 0.05) {
                "${seconds.roundToInt()} s"
            } else {
                String.format(Locale.US, "%.1f s", seconds)
            }
        }

        internal fun formatFocalLength(raw: String?): String? {
            val mm = parseRationalOrDouble(raw) ?: return null
            if (mm <= 0.0) return null
            return if (abs(mm - mm.roundToInt()) < 0.05) {
                "${mm.roundToInt()} mm"
            } else {
                String.format(Locale.US, "%.1f mm", mm)
            }
        }

        internal fun formatIso(raw: String?): String? {
            val clean = raw?.trim()?.split(",", " ")?.firstOrNull()?.toIntOrNull() ?: return null
            if (clean <= 0) return null
            return "ISO $clean"
        }

        internal fun parseGpsCoordinate(dms: String?, ref: String?): Double? {
            val cleanDms = dms?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val parts = cleanDms.split(",")
            if (parts.size != 3) return null
            val deg = parseRationalOrDouble(parts[0]) ?: return null
            val min = parseRationalOrDouble(parts[1]) ?: return null
            val sec = parseRationalOrDouble(parts[2]) ?: return null
            var result = deg + (min / 60.0) + (sec / 3600.0)
            if (ref.equals("S", ignoreCase = true) || ref.equals("W", ignoreCase = true)) {
                result = -result
            }
            return if (result.isFinite()) result else null
        }
    }
}
