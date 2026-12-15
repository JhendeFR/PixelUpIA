package com.jhendefr.pixelupia.domain.usecase

import com.jhendefr.pixelupia.domain.model.EditState
import com.jhendefr.pixelupia.domain.model.EditorSaveMode
import com.jhendefr.pixelupia.domain.model.EditorSaveResult
import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.domain.repository.PhotoEditorRepository

class SaveEditedPhotoUseCase(
    private val repository: PhotoEditorRepository
) {
    suspend operator fun invoke(
        sourcePhoto: Photo,
        editState: EditState,
        saveMode: EditorSaveMode,
        writePermissionGranted: Boolean = false
    ): EditorSaveResult {
        return repository.saveEditedPhoto(
            sourcePhoto = sourcePhoto,
            editState = editState,
            saveMode = saveMode,
            writePermissionGranted = writePermissionGranted
        )
    }
}
