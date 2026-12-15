package com.jhendefr.pixelupia.domain.model

/**
 * Catalogo de modelos de Super-Resolucion empaquetados en assets.
 * El pipeline de inferencia TFLite se implementara en la siguiente fase.
 */
enum class SuperResolutionModel(
    val displayName: String,
    val description: String,
    val assetPath: String,
    val metadataAssetPath: String,
    val scaleFactor: Int = 4
) {
    GENERAL_X4V3(
        displayName = "Real-ESRGAN General x4v3",
        description = "Rápido y ligero para uso general y fotografías cotidianas",
        assetPath = "models/super_resolution/real_esrgan_general_x4v3.tflite",
        metadataAssetPath = "models/super_resolution/real_esrgan_general_x4v3_metadata.json",
        scaleFactor = 4
    ),
    X4_PLUS(
        displayName = "Real-ESRGAN x4plus",
        description = "Máxima fidelidad y reconstrucción de textura detallada",
        assetPath = "models/super_resolution/real_esrgan_x4plus.tflite",
        metadataAssetPath = "models/super_resolution/real_esrgan_x4plus_metadata.json",
        scaleFactor = 4
    )
}
