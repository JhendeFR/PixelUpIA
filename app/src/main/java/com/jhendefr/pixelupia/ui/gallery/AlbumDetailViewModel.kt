package com.jhendefr.pixelupia.ui.gallery

import android.content.IntentSender
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jhendefr.pixelupia.data.media.ScreenshotMetadataExtractor
import com.jhendefr.pixelupia.domain.classifier.ScreenshotSourceClassifier
import com.jhendefr.pixelupia.domain.model.MediaOperationResult
import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.domain.model.SortOrder
import com.jhendefr.pixelupia.domain.model.VaultAuthMethod
import com.jhendefr.pixelupia.domain.model.VaultConfig
import com.jhendefr.pixelupia.domain.model.VaultMoveResult
import com.jhendefr.pixelupia.domain.repository.PrivateVaultRepository
import com.jhendefr.pixelupia.domain.usecase.CopyPhotosUseCase
import com.jhendefr.pixelupia.domain.usecase.DeletePhotosUseCase
import com.jhendefr.pixelupia.domain.usecase.GetAlbumsUseCase
import com.jhendefr.pixelupia.domain.usecase.GetFavoritePhotosUseCase
import com.jhendefr.pixelupia.domain.usecase.GetPhotosUseCase
import com.jhendefr.pixelupia.domain.usecase.MovePhotosUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AlbumDetailUiState(
    val albumName: String = "",
    val collectionId: String? = null,
    val isLoading: Boolean = true,
    val photos: List<Photo> = emptyList(),
    val existingFolders: List<String> = emptyList(),
    val sortOrder: SortOrder = SortOrder.DATE_DESC,
    val errorMessage: String? = null,
    val userMessage: String? = null,
    val selectedPhotoIds: Set<Long> = emptySet(),
    val showDeleteConfirm: Boolean = false,
    val showFolderPickerForMove: Boolean = false,
    val showFolderPickerForCopy: Boolean = false,
    val showVaultSetupDialog: Boolean = false,
    val showVaultAllFilesPermissionDialog: Boolean = false,
    val vaultConfig: VaultConfig = VaultConfig(),
    val isProcessingAction: Boolean = false,
    val pendingIntentSender: IntentSender? = null
) {
    val isSelectionMode: Boolean get() = selectedPhotoIds.isNotEmpty()
    val selectedPhotos: List<Photo> get() = photos.filter { selectedPhotoIds.contains(it.id) }
}

sealed interface AlbumDetailEvent {
    data class ChangeSortOrder(val newOrder: SortOrder) : AlbumDetailEvent
    data class TogglePhotoSelection(val photoId: Long) : AlbumDetailEvent
    object SelectAll : AlbumDetailEvent
    object ClearSelection : AlbumDetailEvent
    object Refresh : AlbumDetailEvent

    object RequestDeleteSelected : AlbumDetailEvent
    object ConfirmDeleteSelected : AlbumDetailEvent
    object DismissDeleteDialog : AlbumDetailEvent

    object RequestMoveSelected : AlbumDetailEvent
    data class ConfirmMoveSelected(val targetFolder: String) : AlbumDetailEvent
    object DismissMoveDialog : AlbumDetailEvent

    object RequestCopySelected : AlbumDetailEvent
    data class ConfirmCopySelected(val targetFolder: String) : AlbumDetailEvent
    object DismissCopyDialog : AlbumDetailEvent

    object RequestMoveSelectedToVault : AlbumDetailEvent
    data class ConfigureVaultAndMove(val method: VaultAuthMethod, val secret: String, val biometric: Boolean) : AlbumDetailEvent
    object DismissVaultSetupDialog : AlbumDetailEvent
    data class OnVaultAllFilesPermissionResult(val granted: Boolean) : AlbumDetailEvent
    object DismissVaultAllFilesPermissionDialog : AlbumDetailEvent

    object OnIntentSenderCompleted : AlbumDetailEvent
    object OnIntentSenderDismissed : AlbumDetailEvent
    object ClearUserMessage : AlbumDetailEvent
}

class AlbumDetailViewModel(
    private val albumName: String,
    private val collectionId: String? = null,
    private val getPhotosUseCase: GetPhotosUseCase,
    private val getAlbumsUseCase: GetAlbumsUseCase,
    private val deletePhotosUseCase: DeletePhotosUseCase,
    private val movePhotosUseCase: MovePhotosUseCase,
    private val copyPhotosUseCase: CopyPhotosUseCase,
    private val getFavoritePhotosUseCase: GetFavoritePhotosUseCase? = null,
    private val screenshotMetadataExtractor: ScreenshotMetadataExtractor? = null,
    private val privateVaultRepository: PrivateVaultRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AlbumDetailUiState(
            albumName = albumName,
            collectionId = collectionId,
            vaultConfig = privateVaultRepository?.config?.value ?: VaultConfig()
        )
    )
    val uiState: StateFlow<AlbumDetailUiState> = _uiState.asStateFlow()

    private var pendingVaultStagedIds: List<String> = emptyList()

    init {
        loadPhotos()
        loadAlbums()
        privateVaultRepository?.let { repo ->
            viewModelScope.launch {
                repo.config.collect { cfg ->
                    _uiState.update { it.copy(vaultConfig = cfg) }
                }
            }
        }
    }

    fun verifyVaultSecret(secret: String): Boolean {
        return privateVaultRepository?.verifySecret(secret) ?: false
    }

    fun onEvent(event: AlbumDetailEvent) {
        when (event) {
            is AlbumDetailEvent.ChangeSortOrder -> {
                _uiState.update { it.copy(sortOrder = event.newOrder) }
                loadPhotos()
            }
            is AlbumDetailEvent.TogglePhotoSelection -> {
                val currentSelection = _uiState.value.selectedPhotoIds.toMutableSet()
                if (currentSelection.contains(event.photoId)) {
                    currentSelection.remove(event.photoId)
                } else {
                    currentSelection.add(event.photoId)
                }
                _uiState.update { it.copy(selectedPhotoIds = currentSelection) }
            }
            AlbumDetailEvent.SelectAll -> {
                val allIds = _uiState.value.photos.map { it.id }.toSet()
                _uiState.update { it.copy(selectedPhotoIds = allIds) }
            }
            AlbumDetailEvent.ClearSelection -> {
                _uiState.update { it.copy(selectedPhotoIds = emptySet()) }
            }
            AlbumDetailEvent.Refresh -> {
                loadPhotos()
                loadAlbums()
            }

            // Eliminar
            AlbumDetailEvent.RequestDeleteSelected -> {
                if (_uiState.value.selectedPhotoIds.isNotEmpty()) {
                    _uiState.update { it.copy(showDeleteConfirm = true) }
                }
            }
            AlbumDetailEvent.DismissDeleteDialog -> {
                _uiState.update { it.copy(showDeleteConfirm = false) }
            }
            AlbumDetailEvent.ConfirmDeleteSelected -> {
                val photosToDelete = _uiState.value.selectedPhotos
                _uiState.update { it.copy(showDeleteConfirm = false, isProcessingAction = true) }
                viewModelScope.launch {
                    when (val result = deletePhotosUseCase(photosToDelete)) {
                        is MediaOperationResult.Success -> {
                            _uiState.update {
                                it.copy(
                                    isProcessingAction = false,
                                    selectedPhotoIds = emptySet(),
                                    userMessage = "${photosToDelete.size} fotos eliminadas"
                                )
                            }
                            loadPhotos()
                        }
                        is MediaOperationResult.RequiresIntentSender -> {
                            _uiState.update {
                                it.copy(
                                    isProcessingAction = false,
                                    pendingIntentSender = result.intentSender
                                )
                            }
                        }
                        is MediaOperationResult.Failure -> {
                            _uiState.update {
                                it.copy(
                                    isProcessingAction = false,
                                    errorMessage = result.message
                                )
                            }
                        }
                    }
                }
            }

            // Mover
            AlbumDetailEvent.RequestMoveSelected -> {
                if (_uiState.value.selectedPhotoIds.isNotEmpty()) {
                    _uiState.update { it.copy(showFolderPickerForMove = true) }
                }
            }
            AlbumDetailEvent.DismissMoveDialog -> {
                _uiState.update { it.copy(showFolderPickerForMove = false) }
            }
            is AlbumDetailEvent.ConfirmMoveSelected -> {
                val photosToMove = _uiState.value.selectedPhotos
                _uiState.update { it.copy(showFolderPickerForMove = false, isProcessingAction = true) }
                viewModelScope.launch {
                    when (val result = movePhotosUseCase(photosToMove, event.targetFolder)) {
                        is MediaOperationResult.Success -> {
                            _uiState.update {
                                it.copy(
                                    isProcessingAction = false,
                                    selectedPhotoIds = emptySet(),
                                    userMessage = "${photosToMove.size} fotos movidas a ${event.targetFolder}"
                                )
                            }
                            loadPhotos()
                        }
                        is MediaOperationResult.RequiresIntentSender -> {
                            _uiState.update {
                                it.copy(
                                    isProcessingAction = false,
                                    pendingIntentSender = result.intentSender
                                )
                            }
                        }
                        is MediaOperationResult.Failure -> {
                            _uiState.update {
                                it.copy(
                                    isProcessingAction = false,
                                    errorMessage = result.message
                                )
                            }
                        }
                    }
                }
            }

            // Copiar
            AlbumDetailEvent.RequestCopySelected -> {
                if (_uiState.value.selectedPhotoIds.isNotEmpty()) {
                    _uiState.update { it.copy(showFolderPickerForCopy = true) }
                }
            }
            AlbumDetailEvent.DismissCopyDialog -> {
                _uiState.update { it.copy(showFolderPickerForCopy = false) }
            }
            is AlbumDetailEvent.ConfirmCopySelected -> {
                val photosToCopy = _uiState.value.selectedPhotos
                _uiState.update { it.copy(showFolderPickerForCopy = false, isProcessingAction = true) }
                viewModelScope.launch {
                    when (val result = copyPhotosUseCase(photosToCopy, event.targetFolder)) {
                        is MediaOperationResult.Success -> {
                            _uiState.update {
                                it.copy(
                                    isProcessingAction = false,
                                    selectedPhotoIds = emptySet(),
                                    userMessage = "${photosToCopy.size} fotos copiadas a ${event.targetFolder}"
                                )
                            }
                            loadPhotos()
                        }
                        is MediaOperationResult.RequiresIntentSender -> {
                            _uiState.update {
                                it.copy(
                                    isProcessingAction = false,
                                    pendingIntentSender = result.intentSender
                                )
                            }
                        }
                        is MediaOperationResult.Failure -> {
                            _uiState.update {
                                it.copy(
                                    isProcessingAction = false,
                                    errorMessage = result.message
                                )
                            }
                        }
                    }
                }
            }

            // Carpeta Privada
            AlbumDetailEvent.RequestMoveSelectedToVault -> {
                val repo = privateVaultRepository ?: return
                if (_uiState.value.selectedPhotoIds.isEmpty()) return
                if (!repo.config.value.isConfigured) {
                    _uiState.update { it.copy(showVaultSetupDialog = true) }
                } else {
                    moveSelectedToVaultNow()
                }
            }
            is AlbumDetailEvent.ConfigureVaultAndMove -> {
                privateVaultRepository?.configureAuth(event.method, event.secret, event.biometric)
                _uiState.update { it.copy(showVaultSetupDialog = false) }
                moveSelectedToVaultNow()
            }
            AlbumDetailEvent.DismissVaultSetupDialog -> {
                _uiState.update { it.copy(showVaultSetupDialog = false) }
            }
            is AlbumDetailEvent.OnVaultAllFilesPermissionResult -> {
                _uiState.update { it.copy(showVaultAllFilesPermissionDialog = false) }
                if (event.granted) {
                    moveSelectedToVaultNow()
                }
            }
            AlbumDetailEvent.DismissVaultAllFilesPermissionDialog -> {
                _uiState.update { it.copy(showVaultAllFilesPermissionDialog = false) }
            }

            AlbumDetailEvent.OnIntentSenderCompleted -> {
                val wasVaultMove = pendingVaultStagedIds.isNotEmpty()
                val vaultCount = pendingVaultStagedIds.size
                pendingVaultStagedIds = emptyList()
                _uiState.update {
                    it.copy(
                        pendingIntentSender = null,
                        selectedPhotoIds = emptySet(),
                        userMessage = if (wasVaultMove) {
                            if (vaultCount == 1) "1 foto movida a Carpeta privada"
                            else "$vaultCount fotos movidas a Carpeta privada"
                        } else {
                            "Operación completada con éxito"
                        }
                    )
                }
                loadPhotos()
            }
            AlbumDetailEvent.OnIntentSenderDismissed -> {
                val toRollback = pendingVaultStagedIds
                pendingVaultStagedIds = emptyList()
                if (toRollback.isNotEmpty()) {
                    viewModelScope.launch {
                        privateVaultRepository?.rollbackStagedMove(toRollback)
                    }
                }
                _uiState.update { it.copy(pendingIntentSender = null) }
            }
            AlbumDetailEvent.ClearUserMessage -> {
                _uiState.update { it.copy(userMessage = null, errorMessage = null) }
            }
        }
    }

    private fun moveSelectedToVaultNow() {
        val repo = privateVaultRepository ?: return
        val photosToMove = _uiState.value.selectedPhotos
        if (photosToMove.isEmpty()) return
        _uiState.update { it.copy(isProcessingAction = true) }
        viewModelScope.launch {
            when (val res = repo.movePhotosToVault(photosToMove)) {
                is VaultMoveResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isProcessingAction = false,
                            selectedPhotoIds = emptySet(),
                            userMessage = if (res.movedCount == 1) "1 foto movida a Carpeta privada"
                            else "${res.movedCount} fotos movidas a Carpeta privada"
                        )
                    }
                    loadPhotos()
                }
                is VaultMoveResult.RequiresAllFilesAccess -> {
                    _uiState.update {
                        it.copy(
                            isProcessingAction = false,
                            showVaultAllFilesPermissionDialog = true
                        )
                    }
                }
                is VaultMoveResult.RequiresDeleteConfirmation -> {
                    pendingVaultStagedIds = res.stagedVaultIds
                    _uiState.update {
                        it.copy(
                            isProcessingAction = false,
                            pendingIntentSender = res.intentSender
                        )
                    }
                }
                is VaultMoveResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isProcessingAction = false,
                            errorMessage = res.message
                        )
                    }
                }
            }
        }
    }

    private fun loadAlbums() {
        viewModelScope.launch {
            getAlbumsUseCase().collect { albums ->
                val names = albums.map { it.name }.distinct()
                _uiState.update { it.copy(existingFolders = names) }
            }
        }
    }

    private fun loadPhotos() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when {
                collectionId == GetFavoritePhotosUseCase.VIRTUAL_FAVORITES_COLLECTION_ID && getFavoritePhotosUseCase != null -> {
                    getFavoritePhotosUseCase()
                        .catch { error -> _uiState.update { it.copy(isLoading = false, errorMessage = error.message) } }
                        .collect { favPhotos ->
                            _uiState.update { it.copy(isLoading = false, photos = favPhotos) }
                        }
                }
                collectionId?.startsWith(SCREENSHOT_APP_COLLECTION_PREFIX) == true -> {
                    val targetApp = collectionId.removePrefix(SCREENSHOT_APP_COLLECTION_PREFIX)
                    getPhotosUseCase(_uiState.value.sortOrder)
                        .catch { error -> _uiState.update { it.copy(isLoading = false, errorMessage = error.message) } }
                        .collect { allPhotos ->
                            val filtered = withContext(Dispatchers.IO) {
                                val screenshots = allPhotos.filter { ScreenshotSourceClassifier.isScreenshot(it) }
                                if (screenshotMetadataExtractor != null) {
                                    screenshots.filter { screenshotMetadataExtractor.resolveSourceApp(it) == targetApp }
                                } else {
                                    screenshots.filter {
                                        (it.sourceApp ?: ScreenshotSourceClassifier.FALLBACK_OTHER_SCREENSHOTS) == targetApp
                                    }
                                }
                            }
                            _uiState.update { it.copy(isLoading = false, photos = filtered) }
                        }
                }
                else -> {
                    getPhotosUseCase(_uiState.value.sortOrder)
                        .catch { error ->
                            _uiState.update { it.copy(isLoading = false, errorMessage = error.message) }
                        }
                        .collect { allPhotos ->
                            val filteredPhotos = allPhotos.filter { it.folderName == albumName }
                            _uiState.update { it.copy(isLoading = false, photos = filteredPhotos) }
                        }
                }
            }
        }
    }

    companion object {
        const val SCREENSHOT_APP_COLLECTION_PREFIX = "screenshot_app_"
    }
}
