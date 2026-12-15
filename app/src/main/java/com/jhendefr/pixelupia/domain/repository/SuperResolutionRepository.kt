package com.jhendefr.pixelupia.domain.repository

import android.net.Uri
import com.jhendefr.pixelupia.domain.model.EditorSaveResult
import com.jhendefr.pixelupia.domain.model.GeometryEdit
import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.domain.model.SuperResolutionModel
import com.jhendefr.pixelupia.domain.model.SuperResolutionOutput
import com.jhendefr.pixelupia.domain.model.SuperResolutionProgress
import com.jhendefr.pixelupia.domain.model.SuperResolutionStrategy

interface SuperResolutionRepository {
    /**
     * Ejecuta Real-ESRGAN por mosaicos (128x128 -> 512x512) sobre una imagen (o recorte geometrico)
     * y persiste la salida sin perdida en cache interna para comparacion Antes/Despues y edicion continua.
     */
    suspend fun enhanceImage(
        sourceUri: Uri,
        existingBasePath: String?,
        geometry: GeometryEdit?,
        model: SuperResolutionModel,
        strategy: SuperResolutionStrategy,
        onProgress: (SuperResolutionProgress) -> Unit
    ): Result<SuperResolutionOutput>

    /**
     * Guarda el resultado mejorado como una copia en la galeria preservando los metadatos EXIF basicos.
     */
    suspend fun saveEnhancedCopy(
        sourcePhoto: Photo,
        enhancedCachePath: String,
        model: SuperResolutionModel
    ): EditorSaveResult
}
