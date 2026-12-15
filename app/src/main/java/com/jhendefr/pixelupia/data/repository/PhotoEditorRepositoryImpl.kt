package com.jhendefr.pixelupia.data.repository

import com.jhendefr.pixelupia.data.media.PhotoEditorStorageDataSource
import com.jhendefr.pixelupia.domain.model.EditState
import com.jhendefr.pixelupia.domain.model.EditorSaveMode
import com.jhendefr.pixelupia.domain.model.EditorSaveResult
import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.domain.repository.PhotoEditorRepository

class PhotoEditorRepositoryImpl(
    private val storageDataSource: PhotoEditorStorageDataSource
) : PhotoEditorRepository {
    override suspend fun saveEditedPhoto(
        sourcePhoto: Photo,
        editState: EditState,
        saveMode: EditorSaveMode,
        writePermissionGranted: Boolean
    ): EditorSaveResult {
        return storageDataSource.saveEditedPhoto(
            sourcePhoto = sourcePhoto,
            editState = editState,
            saveMode = saveMode,
            writePermissionGranted = writePermissionGranted
        )
    }
}
