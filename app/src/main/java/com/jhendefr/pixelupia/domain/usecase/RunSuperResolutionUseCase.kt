package com.jhendefr.pixelupia.domain.usecase

import android.net.Uri
import com.jhendefr.pixelupia.domain.model.EditorSaveResult
import com.jhendefr.pixelupia.domain.model.GeometryEdit
import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.domain.model.SuperResolutionModel
import com.jhendefr.pixelupia.domain.model.SuperResolutionOutput
import com.jhendefr.pixelupia.domain.model.SuperResolutionProgress
import com.jhendefr.pixelupia.domain.model.SuperResolutionStrategy
import com.jhendefr.pixelupia.domain.repository.SuperResolutionRepository

class RunSuperResolutionUseCase(
    private val repository: SuperResolutionRepository
) {
    suspend operator fun invoke(
        sourceUri: Uri,
        existingBasePath: String? = null,
        geometry: GeometryEdit? = null,
        model: SuperResolutionModel,
        strategy: SuperResolutionStrategy,
        onProgress: (SuperResolutionProgress) -> Unit
    ): Result<SuperResolutionOutput> {
        return repository.enhanceImage(
            sourceUri = sourceUri,
            existingBasePath = existingBasePath,
            geometry = geometry,
            model = model,
            strategy = strategy,
            onProgress = onProgress
        )
    }

    suspend fun saveEnhancedCopy(
        sourcePhoto: Photo,
        enhancedCachePath: String,
        model: SuperResolutionModel
    ): EditorSaveResult {
        return repository.saveEnhancedCopy(sourcePhoto, enhancedCachePath, model)
    }
}
