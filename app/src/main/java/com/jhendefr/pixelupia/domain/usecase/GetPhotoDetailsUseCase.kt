package com.jhendefr.pixelupia.domain.usecase

import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.domain.model.PhotoDetails
import com.jhendefr.pixelupia.domain.repository.PhotoDetailsRepository

class GetPhotoDetailsUseCase(
    private val repository: PhotoDetailsRepository
) {
    suspend operator fun invoke(photo: Photo): PhotoDetails {
        return repository.getPhotoDetails(photo)
    }
}
