package com.jhendefr.pixelupia.ui.viewer

import android.content.IntentSender
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jhendefr.pixelupia.domain.model.MediaOperationResult
import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.domain.model.PhotoDetails
import com.jhendefr.pixelupia.domain.usecase.CopyPhotosUseCase
import com.jhendefr.pixelupia.domain.usecase.DeletePhotosUseCase
import com.jhendefr.pixelupia.domain.usecase.GetAlbumsUseCase
import com.jhendefr.pixelupia.domain.usecase.GetFavoritePhotoIdsUseCase
import com.jhendefr.pixelupia.domain.usecase.GetFavoritePhotosUseCase
import com.jhendefr.pixelupia.domain.usecase.GetPhotoDetailsUseCase
import com.jhendefr.pixelupia.domain.usecase.GetPhotosForClusterUseCase
import com.jhendefr.pixelupia.domain.usecase.GetPhotosUseCase
import com.jhendefr.pixelupia.domain.usecase.GetSmartCollectionsUseCase
import com.jhendefr.pixelupia.domain.usecase.MovePhotosUseCase
import com.jhendefr.pixelupia.domain.usecase.SearchSmartPhotosUseCase
import com.jhendefr.pixelupia.domain.usecase.ToggleFavoriteUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ViewerUiState(
    val photos: List<Photo> = emptyList(),
    val initialIndex: Int = 0,
    val isLoading: Boolean = true,
    val favoritePhotoIds: Set<Long> = emptySet(),
    val photoPendingAction: Photo? = null,
    val showDeleteConfirm: Boolean = false,
    val showFolderPickerForMove: Boolean = false,
    val showFolderPickerForCopy: Boolean = false,
    val existingFolders: List<String> = emptyList(),
    val userMessage: String? = null,
    val isPhotoDeleted: Boolean = false,
    val pendingIntentSender: IntentSender? = null,
    val isDeletePendingApproval: Boolean = false,
    // Panel de Detalles y EXIF
    val showDetailsSheet: Boolean = false,
    val isLoadingDetails: Boolean = false,
    val currentPhotoDetails: PhotoDetails? = null,
    // Modo IA (por ahora solo Super-Resolucion)
    val isAiModeActive: Boolean = false,
    val showSuperResolutionSheet: Boolean = false,
    // Editor de Fotos integrado
    val isEditorOpen: Boolean = false,
    val imageReloadVersion: Int = 0
)

sealed interface ViewerEvent {
    data class ToggleFavorite(val photoId: Long) : ViewerEvent
    data class OnActivePhotoChanged(val photo: Photo) : ViewerEvent
    data class OpenDetails(val photo: Photo) : ViewerEvent
    object DismissDetails : ViewerEvent
    object OpenEditor : ViewerEvent
    object CloseEditor : ViewerEvent
    data class OnEditorSaved(val message: String, val overwrittenOriginal: Boolean) : ViewerEvent
    object ToggleAiMode : ViewerEvent
    object CloseAiMode : ViewerEvent
    object OpenSuperResolutionSheet : ViewerEvent
    object DismissSuperResolutionSheet : ViewerEvent
    data class RequestDelete(val photo: Photo) : ViewerEvent
    object ConfirmDelete : ViewerEvent
    object DismissDeleteDialog : ViewerEvent
    data class RequestMove(val photo: Photo) : ViewerEvent
    data class ConfirmMove(val targetFolder: String) : ViewerEvent
    object DismissMoveDialog : ViewerEvent
    data class RequestCopy(val photo: Photo) : ViewerEvent
    data class ConfirmCopy(val targetFolder: String) : ViewerEvent
    object DismissCopyDialog : ViewerEvent
    object OnIntentSenderCompleted : ViewerEvent
    object OnIntentSenderDismissed : ViewerEvent
    object ClearUserMessage : ViewerEvent
}

class ViewerViewModel(
    private val initialPhotoId: Long,
    private val albumName: String?,
    private val collectionId: String? = null,
    private val getPhotosUseCase: GetPhotosUseCase,
    private val getAlbumsUseCase: GetAlbumsUseCase,
    private val deletePhotosUseCase: DeletePhotosUseCase,
    private val movePhotosUseCase: MovePhotosUseCase,
    private val copyPhotosUseCase: CopyPhotosUseCase,
    private val getFavoritePhotoIdsUseCase: GetFavoritePhotoIdsUseCase,
    private val toggleFavoriteUseCase: ToggleFavoriteUseCase,
    private val getPhotoDetailsUseCase: GetPhotoDetailsUseCase,
    private val getFavoritePhotosUseCase: GetFavoritePhotosUseCase? = null,
    private val getSmartCollectionsUseCase: GetSmartCollectionsUseCase? = null,
    private val searchSmartPhotosUseCase: SearchSmartPhotosUseCase? = null,
    private val getPhotosForClusterUseCase: GetPhotosForClusterUseCase? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(ViewerUiState())
    val uiState: StateFlow<ViewerUiState> = _uiState.asStateFlow()

    private var loadPhotosJob: Job? = null
    private var detailsJob: Job? = null
    private var currentActivePhotoId: Long = initialPhotoId

    init {
        loadPhotos()
        loadAlbums()
        observeFavorites()
    }

    private fun observeFavorites() {
        viewModelScope.launch {
            getFavoritePhotoIdsUseCase().collect { favs ->
                _uiState.update { it.copy(favoritePhotoIds = favs) }
            }
        }
    }

    fun onEvent(event: ViewerEvent) {
        when (event) {
            is ViewerEvent.ToggleFavorite -> {
                val isFav = toggleFavoriteUseCase(event.photoId)
                _uiState.update {
                    it.copy(userMessage = if (isFav) "Añadida a Favoritos" else "Eliminada de Favoritos")
                }
            }

            is ViewerEvent.OnActivePhotoChanged -> {
                currentActivePhotoId = event.photo.id
                if (_uiState.value.currentPhotoDetails?.photo?.id != event.photo.id) {
                    _uiState.update { it.copy(currentPhotoDetails = null) }
                }
                if (_uiState.value.showDetailsSheet) {
                    loadDetailsFor(event.photo)
                }
            }

            is ViewerEvent.OpenDetails -> {
                _uiState.update { it.copy(showDetailsSheet = true) }
                loadDetailsFor(event.photo)
            }

            ViewerEvent.DismissDetails -> {
                _uiState.update { it.copy(showDetailsSheet = false) }
            }

            ViewerEvent.OpenEditor -> {
                _uiState.update {
                    it.copy(
                        isEditorOpen = true,
                        isAiModeActive = false,
                        showDetailsSheet = false
                    )
                }
            }

            ViewerEvent.CloseEditor -> {
                _uiState.update { it.copy(isEditorOpen = false) }
            }

            is ViewerEvent.OnEditorSaved -> {
                _uiState.update { state ->
                    state.copy(
                        isEditorOpen = false,
                        currentPhotoDetails = null,
                        imageReloadVersion = if (event.overwrittenOriginal) state.imageReloadVersion + 1 else state.imageReloadVersion,
                        userMessage = event.message
                    )
                }
                loadPhotos(preserveActivePhotoId = currentActivePhotoId)
            }

            ViewerEvent.ToggleAiMode -> {
                _uiState.update { it.copy(isAiModeActive = !it.isAiModeActive) }
            }

            ViewerEvent.CloseAiMode -> {
                _uiState.update {
                    it.copy(
                        isAiModeActive = false,
                        showSuperResolutionSheet = false
                    )
                }
            }

            ViewerEvent.OpenSuperResolutionSheet -> {
                _uiState.update { it.copy(showSuperResolutionSheet = true) }
            }

            ViewerEvent.DismissSuperResolutionSheet -> {
                _uiState.update { it.copy(showSuperResolutionSheet = false) }
            }

            is ViewerEvent.RequestDelete -> {
                _uiState.update { it.copy(photoPendingAction = event.photo, showDeleteConfirm = true) }
            }

            ViewerEvent.DismissDeleteDialog -> {
                _uiState.update { it.copy(showDeleteConfirm = false, photoPendingAction = null) }
            }

            ViewerEvent.ConfirmDelete -> {
                val photo = _uiState.value.photoPendingAction ?: return
                _uiState.update { it.copy(showDeleteConfirm = false) }
                viewModelScope.launch {
                    when (val result = deletePhotosUseCase(photo)) {
                        is MediaOperationResult.Success -> {
                            _uiState.update { it.copy(isPhotoDeleted = true, userMessage = "Foto eliminada") }
                        }
                        is MediaOperationResult.RequiresIntentSender -> {
                            _uiState.update {
                                it.copy(
                                    pendingIntentSender = result.intentSender,
                                    isDeletePendingApproval = true
                                )
                            }
                        }
                        is MediaOperationResult.Failure -> {
                            _uiState.update { it.copy(userMessage = result.message) }
                        }
                    }
                }
            }

            is ViewerEvent.RequestMove -> {
                _uiState.update { it.copy(photoPendingAction = event.photo, showFolderPickerForMove = true) }
            }

            ViewerEvent.DismissMoveDialog -> {
                _uiState.update { it.copy(showFolderPickerForMove = false, photoPendingAction = null) }
            }

            is ViewerEvent.ConfirmMove -> {
                val photo = _uiState.value.photoPendingAction ?: return
                _uiState.update { it.copy(showFolderPickerForMove = false) }
                viewModelScope.launch {
                    when (val result = movePhotosUseCase(photo, event.targetFolder)) {
                        is MediaOperationResult.Success -> {
                            _uiState.update { it.copy(userMessage = "Foto movida a ${event.targetFolder}") }
                            loadPhotos(preserveActivePhotoId = currentActivePhotoId)
                        }
                        is MediaOperationResult.RequiresIntentSender -> {
                            _uiState.update {
                                it.copy(
                                    pendingIntentSender = result.intentSender,
                                    isDeletePendingApproval = true
                                )
                            }
                        }
                        is MediaOperationResult.Failure -> {
                            _uiState.update { it.copy(userMessage = result.message) }
                        }
                    }
                }
            }

            is ViewerEvent.RequestCopy -> {
                _uiState.update { it.copy(photoPendingAction = event.photo, showFolderPickerForCopy = true) }
            }

            ViewerEvent.DismissCopyDialog -> {
                _uiState.update { it.copy(showFolderPickerForCopy = false, photoPendingAction = null) }
            }

            is ViewerEvent.ConfirmCopy -> {
                val photo = _uiState.value.photoPendingAction ?: return
                _uiState.update { it.copy(showFolderPickerForCopy = false) }
                viewModelScope.launch {
                    when (val result = copyPhotosUseCase(photo, event.targetFolder)) {
                        is MediaOperationResult.Success -> {
                            _uiState.update { it.copy(userMessage = "Copia guardada en ${event.targetFolder}") }
                            loadPhotos(preserveActivePhotoId = currentActivePhotoId)
                        }
                        is MediaOperationResult.RequiresIntentSender -> {
                            _uiState.update { it.copy(pendingIntentSender = result.intentSender) }
                        }
                        is MediaOperationResult.Failure -> {
                            _uiState.update { it.copy(userMessage = result.message) }
                        }
                    }
                }
            }

            ViewerEvent.OnIntentSenderCompleted -> {
                val wasDelete = _uiState.value.isDeletePendingApproval
                _uiState.update {
                    it.copy(
                        pendingIntentSender = null,
                        isDeletePendingApproval = false,
                        isPhotoDeleted = wasDelete,
                        userMessage = "Operación completada"
                    )
                }
                if (!wasDelete) {
                    loadPhotos(preserveActivePhotoId = currentActivePhotoId)
                }
            }

            ViewerEvent.OnIntentSenderDismissed -> {
                _uiState.update {
                    it.copy(pendingIntentSender = null, isDeletePendingApproval = false)
                }
            }

            ViewerEvent.ClearUserMessage -> {
                _uiState.update { it.copy(userMessage = null) }
            }
        }
    }

    private fun loadDetailsFor(photo: Photo) {
        detailsJob?.cancel()
        _uiState.update { it.copy(isLoadingDetails = true) }
        detailsJob = viewModelScope.launch {
            val details = getPhotoDetailsUseCase(photo)
            _uiState.update {
                it.copy(
                    isLoadingDetails = false,
                    currentPhotoDetails = details
                )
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

    private fun loadPhotos(preserveActivePhotoId: Long = initialPhotoId) {
        loadPhotosJob?.cancel()
        loadPhotosJob = viewModelScope.launch {
            if (!collectionId.isNullOrEmpty()) {
                when {
                    collectionId == GetFavoritePhotosUseCase.VIRTUAL_FAVORITES_COLLECTION_ID -> {
                        getFavoritePhotosUseCase?.invoke()?.collect { favPhotos ->
                            updateDisplayPhotos(favPhotos, preserveActivePhotoId)
                        } ?: getPhotosUseCase().collect { updateDisplayPhotos(it, preserveActivePhotoId) }
                    }
                    collectionId.startsWith("folder_") -> {
                        val folder = collectionId.removePrefix("folder_")
                        getPhotosUseCase().collect { allPhotos ->
                            updateDisplayPhotos(allPhotos.filter { it.folderName == folder }, preserveActivePhotoId)
                        }
                    }
                    collectionId.startsWith("cluster_") -> {
                        val clusterId = collectionId.removePrefix("cluster_").toLongOrNull() ?: 0L
                        getPhotosForClusterUseCase?.invoke(clusterId)?.collect { clusterPhotos ->
                            updateDisplayPhotos(clusterPhotos, preserveActivePhotoId)
                        } ?: getPhotosUseCase().collect { updateDisplayPhotos(it, preserveActivePhotoId) }
                    }
                    collectionId.startsWith("search_") -> {
                        val query = collectionId.removePrefix("search_")
                        searchSmartPhotosUseCase?.invoke(query)?.collect { searchPhotos ->
                            updateDisplayPhotos(searchPhotos, preserveActivePhotoId)
                        } ?: getPhotosUseCase().collect { updateDisplayPhotos(it, preserveActivePhotoId) }
                    }
                    collectionId.startsWith("app_") || collectionId.startsWith("visual_") -> {
                        getPhotosUseCase().collect { allPhotos ->
                            getSmartCollectionsUseCase?.invoke(allPhotos)?.collect { result ->
                                val allCollections = result.appCollections + result.visualCollections
                                val matched = allCollections.firstOrNull { it.id == collectionId }
                                updateDisplayPhotos(matched?.photos ?: allPhotos, preserveActivePhotoId)
                            }
                        }
                    }
                    else -> {
                        getPhotosUseCase().collect { updateDisplayPhotos(it, preserveActivePhotoId) }
                    }
                }
            } else if (!albumName.isNullOrEmpty()) {
                getPhotosUseCase().collect { allPhotos ->
                    updateDisplayPhotos(allPhotos.filter { it.folderName == albumName }, preserveActivePhotoId)
                }
            } else {
                getPhotosUseCase().collect { allPhotos ->
                    updateDisplayPhotos(allPhotos, preserveActivePhotoId)
                }
            }
        }
    }

    private fun updateDisplayPhotos(displayPhotos: List<Photo>, targetPhotoId: Long) {
        if (displayPhotos.isEmpty()) {
            _uiState.update { it.copy(isLoading = false, photos = emptyList()) }
            return
        }
        val index = displayPhotos.indexOfFirst { it.id == targetPhotoId }.coerceAtLeast(0)
        _uiState.update {
            it.copy(
                photos = displayPhotos,
                initialIndex = index,
                isLoading = false
            )
        }
    }
}
