package com.jhendefr.pixelupia.domain.model

enum class AiAnalysisStatus {
    NOT_ANALYZED,
    INDEXED_BASIC,
    ANALYZED_COMPLETE
}

data class PhotoExifData(
    val cameraMake: String? = null,
    val cameraModel: String? = null,
    val aperture: String? = null,
    val shutterSpeed: String? = null,
    val focalLength: String? = null,
    val iso: String? = null,
    val gpsLatitude: Double? = null,
    val gpsLongitude: Double? = null
) {
    val hasCameraDetails: Boolean
        get() = !aperture.isNullOrBlank() ||
            !shutterSpeed.isNullOrBlank() ||
            !focalLength.isNullOrBlank() ||
            !iso.isNullOrBlank() ||
            !cameraDisplayName.isNullOrBlank()

    val cameraDisplayName: String?
        get() {
            val make = cameraMake?.trim().orEmpty()
            val model = cameraModel?.trim().orEmpty()
            return when {
                model.isNotEmpty() && make.isNotEmpty() && model.startsWith(make, ignoreCase = true) -> model
                model.isNotEmpty() && make.isNotEmpty() -> "$make $model"
                model.isNotEmpty() -> model
                make.isNotEmpty() -> make
                else -> null
            }
        }

    val hasGps: Boolean
        get() = gpsLatitude != null && gpsLongitude != null
}

data class PhotoDetails(
    val photo: Photo,
    val widthPx: Int,
    val heightPx: Int,
    val aiStatus: AiAnalysisStatus,
    val exif: PhotoExifData
) {
    val megapixels: Double
        get() = if (widthPx > 0 && heightPx > 0) {
            (widthPx.toDouble() * heightPx.toDouble()) / 1_000_000.0
        } else {
            0.0
        }

    val hasResolution: Boolean
        get() = widthPx > 0 && heightPx > 0
}
