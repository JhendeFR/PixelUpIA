package com.jhendefr.pixelupia.data.repository

import com.jhendefr.pixelupia.data.local.room.SmartGalleryDao
import com.jhendefr.pixelupia.data.media.PhotoExifMetadataDataSource
import com.jhendefr.pixelupia.domain.model.AiAnalysisStatus
import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.domain.model.PhotoDetails
import com.jhendefr.pixelupia.domain.repository.PhotoDetailsRepository

class PhotoDetailsRepositoryImpl(
    private val exifDataSource: PhotoExifMetadataDataSource,
    private val smartGalleryDao: SmartGalleryDao
) : PhotoDetailsRepository {

    override suspend fun getPhotoDetails(photo: Photo): PhotoDetails {
        val rawMeta = exifDataSource.readMetadata(photo.uri)
        val smartRecord = runCatching { smartGalleryDao.getPhotoById(photo.id) }.getOrNull()
        val aiStatus = when {
            smartRecord == null -> AiAnalysisStatus.NOT_ANALYZED
            smartRecord.isEnriched -> AiAnalysisStatus.ANALYZED_COMPLETE
            else -> AiAnalysisStatus.INDEXED_BASIC
        }
        return PhotoDetails(
            photo = photo,
            widthPx = rawMeta.widthPx,
            heightPx = rawMeta.heightPx,
            aiStatus = aiStatus,
            exif = rawMeta.exif
        )
    }
}
