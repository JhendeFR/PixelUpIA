package com.jhendefr.pixelupia.domain.repository

import com.jhendefr.pixelupia.domain.model.EditState
import com.jhendefr.pixelupia.domain.model.EditorSaveMode
import com.jhendefr.pixelupia.domain.model.EditorSaveResult
import com.jhendefr.pixelupia.domain.model.Photo

interface PhotoEditorRepository {
    suspend fun saveEditedPhoto(
        sourcePhoto: Photo,
        editState: EditState,
        saveMode: EditorSaveMode,
        writePermissionGranted: Boolean = false
    ): EditorSaveResult
}
