package com.jhendefr.pixelupia.domain.repository

import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.domain.model.PhotoDetails

interface PhotoDetailsRepository {
    suspend fun getPhotoDetails(photo: Photo): PhotoDetails
}
