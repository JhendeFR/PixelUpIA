package com.jhendefr.pixelupia.ui.gallery

import android.content.IntentSender
import com.jhendefr.pixelupia.domain.model.Album
import com.jhendefr.pixelupia.domain.model.AlbumDisplayItem
import com.jhendefr.pixelupia.domain.model.AlbumOrganizationState
import com.jhendefr.pixelupia.domain.model.AlbumSortOrder
import com.jhendefr.pixelupia.domain.model.IndexedFolderInfo
import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.domain.model.ScreenshotSubAlbum
import com.jhendefr.pixelupia.domain.model.ScreenshotSubAlbumsOrganizationState
import com.jhendefr.pixelupia.domain.model.SortOrder
import com.jhendefr.pixelupia.domain.model.VaultAuthMethod
import com.jhendefr.pixelupia.domain.model.VaultConfig
import com.jhendefr.pixelupia.domain.usecase.SmartCollectionItem
import com.jhendefr.pixelupia.ui.vault.VaultAuthDialogMode

enum class GalleryTab {
    PHOTOS,
    ALBUMS,
    SMART_AI
}

data class GalleryUiState(
    val isLoading: Boolean = true,
    val photos: List<Photo> = emptyList(),
    val albums: List<Album> = emptyList(),
    val smartPhotos: List<Photo> = emptyList(),
    val indexedFolders: List<IndexedFolderInfo> = emptyList(),
    val selectedIndexedFolderName: String? = null,
    val isBatchIndexing: Boolean = false,
    val batchIndexingProgress: Pair<Int, Int>? = null,
    val activeIndexingFolder: String? = null,
    val isFolderEnriching: Boolean = false,
    val folderEnrichingProgress: Pair<Int, Int>? = null,
    val activeEnrichingFolder: String? = null,
    val smartSearchQuery: String = "",
    val appCollections: List<SmartCollectionItem> = emptyList(),
    val visualCollections: List<SmartCollectionItem> = emptyList(),
    val selectedSmartCollection: SmartCollectionItem? = null,
    val faceClusters: List<com.jhendefr.pixelupia.domain.model.FaceCluster> = emptyList(),
    val selectedFaceCluster: com.jhendefr.pixelupia.domain.model.FaceCluster? = null,
    val selectedFaceClusterPhotos: List<Photo> = emptyList(),
    val showAddPhotosToClusterDialog: Boolean = false,
    val showMergeClusterDialog: Boolean = false,
    val showChooseCoverDialog: Boolean = false,
    val smartCollages: List<com.jhendefr.pixelupia.domain.model.SmartCollageItem> = emptyList(),
    val selectedFilterType: String = "Todos",
    val hiddenCollectionIds: Set<String> = emptySet(),
    val hiddenCollections: List<SmartCollectionItem> = emptyList(),
    val showHiddenCollectionsDialog: Boolean = false,
    val chosenIndexFolders: Set<String> = emptySet(),
    val showFolderManagerDialog: Boolean = false,
    val showIndexedCount: Boolean = true,
    val favoritePhotoIds: Set<Long> = emptySet(),
    val selectedTab: GalleryTab = GalleryTab.PHOTOS,
    val selectedAlbumName: String? = null,
    val sortOrder: SortOrder = SortOrder.DATE_DESC,
    val gridColumnCount: Int = 3,
    val isDynamicDateLayoutEnabled: Boolean = true,
    val showCreateFromSelectionSheet: Boolean = false,
    // Organizacion y gestion avanzada de la pantalla de Albumes
    val albumOrganization: AlbumOrganizationState = AlbumOrganizationState(),
    val organizedAlbumItems: List<AlbumDisplayItem> = emptyList(),
    val hiddenAlbums: List<Album> = emptyList(),
    val screenshotSubAlbumsOrg: ScreenshotSubAlbumsOrganizationState = ScreenshotSubAlbumsOrganizationState(),
    val screenshotSubAlbums: List<ScreenshotSubAlbum> = emptyList(),
    val hiddenScreenshotSubAlbums: List<ScreenshotSubAlbum> = emptyList(),
    val allScreenshots: List<Photo> = emptyList(),
    val selectedAlbumNames: Set<String> = emptySet(),
    val selectedAlbumGroupId: String? = null,
    val openAlbumGroupId: String? = null,
    val showCreateAlbumDialog: Boolean = false,
    val showHiddenAlbumsSheet: Boolean = false,
    val pickCoverForAlbumName: String? = null,
    val showGroupAlbumsDialog: Boolean = false,
    val showRenameAlbumDialog: Boolean = false,
    val renameGroupId: String? = null,
    val showAlbumDeleteConfirm: Boolean = false,
    val showAlbumMovePicker: Boolean = false,
    val showAlbumCopyPicker: Boolean = false,
    // Carpeta Privada (Espacio Seguro)
    val vaultConfig: VaultConfig = VaultConfig(),
    val showVaultAuthDialog: Boolean = false,
    val vaultAuthDialogMode: VaultAuthDialogMode = VaultAuthDialogMode.UNLOCK,
    val showVaultAllFilesPermissionDialog: Boolean = false,
    val openPrivateVaultNonce: Int = 0,
    val errorMessage: String? = null,
    val userMessage: String? = null,
    val selectedPhotoIds: Set<Long> = emptySet(),
    val showDeleteConfirm: Boolean = false,
    val showFolderPickerForMove: Boolean = false,
    val showFolderPickerForCopy: Boolean = false,
    val isProcessingAction: Boolean = false,
    val pendingIntentSender: IntentSender? = null,
    val memoryStories: List<com.jhendefr.pixelupia.data.local.room.MemoryStoryEntity> = emptyList(),
    val activeStory: com.jhendefr.pixelupia.data.local.room.MemoryStoryEntity? = null,
    val activeStoryPhotos: List<com.jhendefr.pixelupia.data.local.room.SmartPhotoEntity> = emptyList(),
    val storyToEditName: com.jhendefr.pixelupia.data.local.room.MemoryStoryEntity? = null,
    val storyToAddPhotos: com.jhendefr.pixelupia.data.local.room.MemoryStoryEntity? = null,
    val storyToManagePhotos: com.jhendefr.pixelupia.data.local.room.MemoryStoryEntity? = null,
    val showCreateManualStoryDialog: Boolean = false,
    val showMomentsCollageView: Boolean = false,
    val suggestedMemories: List<com.jhendefr.pixelupia.data.local.room.MemoryStoryEntity> = emptyList(),
    val showCustomizeFilterChipsDialog: Boolean = false,
    val activeFilterChips: List<String> = listOf("Lugares", "Documentos", "Ropa", "Eventos", "Pagos", "Mascotas", "Codigos QR"),
    val semanticPhotos: List<com.jhendefr.pixelupia.data.local.room.SmartPhotoEntity> = emptyList(),
    val showSemanticPhotosDialog: Boolean = false,
    val showAddPhotosToCollectionDialog: Boolean = false,
    val canUndoLastSearchBan: Boolean = false
) {
    val isSelectionMode: Boolean get() = selectedPhotoIds.isNotEmpty()
    val isAlbumSelectionMode: Boolean get() = selectedAlbumNames.isNotEmpty() || selectedAlbumGroupId != null
    val isAnySelectionMode: Boolean get() = isSelectionMode || isAlbumSelectionMode
    val selectedPhotos: List<Photo> get() = photos.filter { selectedPhotoIds.contains(it.id) }
    val selectedAlbumsPhotos: List<Photo>
        get() = if (selectedAlbumNames.isEmpty()) emptyList() else photos.filter { it.folderName in selectedAlbumNames }
    val existingFolderNames: List<String> get() = albums.map { it.name }.distinct()
    /** Conteo real de favoritos existentes en la galeria (nunca cuenta IDs eliminados u ocultos). */
    val activeFavoriteCount: Int get() = photos.count { it.id in favoritePhotoIds }
    val totalScreenshotCount: Int get() = allScreenshots.size
    val selectedGroupItem: AlbumDisplayItem.GroupItem?
        get() = selectedAlbumGroupId?.let { id ->
            organizedAlbumItems.filterIsInstance<AlbumDisplayItem.GroupItem>().firstOrNull { it.group.id == id }
        }
    val openGroupItem: AlbumDisplayItem.GroupItem?
        get() = openAlbumGroupId?.let { id ->
            organizedAlbumItems.filterIsInstance<AlbumDisplayItem.GroupItem>().firstOrNull { it.group.id == id }
        }
}

sealed interface GalleryEvent {
    data class ChangeSortOrder(val newOrder: SortOrder) : GalleryEvent
    data class ChangeGridColumns(val columns: Int) : GalleryEvent
    data class ToggleDynamicDateLayout(val enabled: Boolean) : GalleryEvent
    data class ToggleDateGroupSelection(val photoIds: List<Long>) : GalleryEvent
    data class ToggleCreateFromSelectionSheet(val show: Boolean) : GalleryEvent
    data class CreateManualMemoryFromSelection(val title: String, val photoIds: List<Long>) : GalleryEvent
    data class AddSelectedPhotosToExistingStory(val storyId: Long, val photoIds: List<Long>) : GalleryEvent
    data class SelectTab(val tab: GalleryTab) : GalleryEvent
    data class SelectAlbum(val albumName: String?) : GalleryEvent
    data class SelectIndexedFolder(val folderName: String?) : GalleryEvent
    data class SelectSmartCollection(val collection: SmartCollectionItem?) : GalleryEvent
    data class SelectFaceCluster(val cluster: com.jhendefr.pixelupia.domain.model.FaceCluster?) : GalleryEvent
    data class RenameFaceCluster(val clusterId: Long, val newName: String) : GalleryEvent
    data class AddPhotoToFaceCluster(val clusterId: Long, val photo: Photo) : GalleryEvent
    data class RemovePhotoFromFaceCluster(val clusterId: Long, val photoId: Long) : GalleryEvent
    data class SetClusterCover(val clusterId: Long, val photo: Photo) : GalleryEvent
    data class MergeFaceClusters(val targetClusterId: Long, val sourceClusterId: Long) : GalleryEvent
    data class HideFaceCluster(val clusterId: Long) : GalleryEvent
    data class ToggleAddPhotosToClusterDialog(val show: Boolean) : GalleryEvent
    data class ToggleMergeClusterDialog(val show: Boolean) : GalleryEvent
    data class ToggleChooseCoverDialog(val show: Boolean) : GalleryEvent
    data class SelectFilterType(val filterType: String) : GalleryEvent
    data class RemoveCollagePhoto(val collage: com.jhendefr.pixelupia.domain.model.SmartCollageItem, val photo: Photo) : GalleryEvent
    data class AddCollagePhoto(val collage: com.jhendefr.pixelupia.domain.model.SmartCollageItem) : GalleryEvent
    data class TriggerBatchIndexFolder(val folderName: String) : GalleryEvent
    data class TriggerFolderMultimodalEnrichment(val folderName: String) : GalleryEvent
    data class TogglePhotoSelection(val photoId: Long) : GalleryEvent
    data class ToggleFavorite(val photoId: Long) : GalleryEvent
    data class UpdateSmartSearchQuery(val query: String) : GalleryEvent
    object SelectAll : GalleryEvent
    object ClearSelection : GalleryEvent
    object Refresh : GalleryEvent

    // Gestion de la Pantalla de Albumes
    object ToggleAlbumViewMode : GalleryEvent
    data class ChangeAlbumSortOrder(val order: AlbumSortOrder) : GalleryEvent
    data class ToggleAlbumSelection(val albumName: String) : GalleryEvent
    data class SelectAlbumGroup(val groupId: String?) : GalleryEvent
    object SelectAllAlbums : GalleryEvent
    object ClearAlbumSelection : GalleryEvent
    data class OpenAlbumGroupDetail(val groupId: String?) : GalleryEvent
    data class ToggleCreateAlbumDialog(val show: Boolean) : GalleryEvent
    data class CreateAlbumWithPhotos(
        val albumName: String,
        val photos: List<Photo>,
        val moveInsteadOfCopy: Boolean
    ) : GalleryEvent
    data class ToggleHiddenAlbumsSheet(val show: Boolean) : GalleryEvent
    object HideSelectedAlbums : GalleryEvent
    data class UnhideAlbum(val albumName: String) : GalleryEvent
    data class OpenPickAlbumCover(val albumName: String?) : GalleryEvent
    data class SetAlbumCustomCover(val albumName: String, val coverUriString: String?) : GalleryEvent
    data class ToggleGroupAlbumsDialog(val show: Boolean) : GalleryEvent
    data class ConfirmGroupSelectedAlbums(val groupName: String) : GalleryEvent
    object OpenRenameSelectedAlbumOrGroup : GalleryEvent
    data class OpenRenameGroup(val groupId: String) : GalleryEvent
    data class ConfirmRenameAlbum(val newName: String) : GalleryEvent
    data class ConfirmRenameGroup(val groupId: String, val newName: String) : GalleryEvent
    object DismissRenameAlbumDialogs : GalleryEvent
    object TogglePinSelectedAlbumsOrGroup : GalleryEvent
    data class TogglePinGroup(val groupId: String) : GalleryEvent
    data class RemoveAlbumFromGroup(val groupId: String, val albumName: String) : GalleryEvent
    data class DissolveAlbumGroup(val groupId: String) : GalleryEvent
    object RequestDeleteSelectedAlbums : GalleryEvent
    object ConfirmDeleteSelectedAlbums : GalleryEvent
    object DismissAlbumDeleteDialog : GalleryEvent
    object RequestMoveSelectedAlbums : GalleryEvent
    data class ConfirmMoveSelectedAlbums(val targetFolder: String) : GalleryEvent
    object DismissAlbumMoveDialog : GalleryEvent
    object RequestCopySelectedAlbums : GalleryEvent
    data class ConfirmCopySelectedAlbums(val targetFolder: String) : GalleryEvent
    object DismissAlbumCopyDialog : GalleryEvent

    // Sub-albumes de Capturas de pantalla
    object CycleScreenshotSubAlbumsViewMode : GalleryEvent
    data class ChangeScreenshotSubAlbumsSortOrder(val order: AlbumSortOrder) : GalleryEvent
    data class TogglePinScreenshotSubAlbums(val appKeys: Set<String>, val pin: Boolean) : GalleryEvent
    data class HideScreenshotSubAlbums(val appKeys: Set<String>) : GalleryEvent
    data class UnhideScreenshotSubAlbum(val appKey: String) : GalleryEvent
    data class RenameScreenshotSubAlbum(val canonicalAppKey: String, val newDisplayName: String) : GalleryEvent

    // Carpeta Privada (Espacio Seguro)
    object RequestOpenPrivateVault : GalleryEvent
    object RequestMoveSelectedPhotosToVault : GalleryEvent
    object RequestMoveSelectedAlbumsToVault : GalleryEvent
    data class OnVaultConfigured(val method: VaultAuthMethod, val secret: String, val biometric: Boolean) : GalleryEvent
    object OnVaultAuthenticated : GalleryEvent
    object ConsumeOpenPrivateVault : GalleryEvent
    object DismissVaultAuthDialog : GalleryEvent
    data class OnVaultAllFilesPermissionResult(val granted: Boolean) : GalleryEvent
    data class DismissVaultAllFilesPermissionDialog(val keepPendingAction: Boolean = false) : GalleryEvent

    // Gestion de Colecciones y Ocultos (IA)
    data class HideCollection(val collectionId: String) : GalleryEvent
    data class UnhideCollection(val collectionId: String) : GalleryEvent
    data class ToggleHiddenCollectionsDialog(val show: Boolean) : GalleryEvent
    data class RemovePhotosFromSmartCollection(val collection: SmartCollectionItem, val photoIds: List<Long>) : GalleryEvent
    data class AddPhotoToSmartCollection(val collection: SmartCollectionItem, val photo: Photo) : GalleryEvent
    data class ToggleAddPhotosToCollectionDialog(val show: Boolean) : GalleryEvent

    // Gestion de Carpetas Indexadas Dinamicas y Visibilidad de Conteo
    data class ToggleFolderManagerDialog(val show: Boolean) : GalleryEvent
    data class ToggleFolderIndexing(val folderName: String) : GalleryEvent
    object ToggleShowIndexedCount : GalleryEvent

    // Indexar y Desindexar Individualmente
    data class UnindexPhoto(val photoId: Long) : GalleryEvent
    data class IndexPhoto(val photo: Photo) : GalleryEvent

    // Acciones por lote (Fotos)
    object RequestDeleteSelected : GalleryEvent
    object ConfirmDeleteSelected : GalleryEvent
    object DismissDeleteDialog : GalleryEvent

    object RequestMoveSelected : GalleryEvent
    data class ConfirmMoveSelected(val targetFolder: String) : GalleryEvent
    object DismissMoveDialog : GalleryEvent

    object RequestCopySelected : GalleryEvent
    data class ConfirmCopySelected(val targetFolder: String) : GalleryEvent
    object DismissCopyDialog : GalleryEvent

    object OnIntentSenderCompleted : GalleryEvent
    object OnIntentSenderDismissed : GalleryEvent
    object ClearUserMessage : GalleryEvent
    object RebuildAllClustersAndReEnrich : GalleryEvent

    // Recuerdos Inteligentes (Smart Moments)
    data class OpenStory(val story: com.jhendefr.pixelupia.data.local.room.MemoryStoryEntity) : GalleryEvent
    object CloseStory : GalleryEvent
    object GenerateMemories : GalleryEvent
    data class OpenEditStoryName(val story: com.jhendefr.pixelupia.data.local.room.MemoryStoryEntity?) : GalleryEvent
    data class RenameStory(val storyId: Long, val newTitle: String) : GalleryEvent
    data class OpenAddPhotosToStory(val story: com.jhendefr.pixelupia.data.local.room.MemoryStoryEntity?) : GalleryEvent
    data class AddPhotosToStory(val storyId: Long, val newPhotoIds: List<Long>) : GalleryEvent
    data class OpenManageStoryPhotos(val story: com.jhendefr.pixelupia.data.local.room.MemoryStoryEntity?) : GalleryEvent
    data class RemovePhotoFromStory(val storyId: Long, val photoId: Long) : GalleryEvent
    data class ToggleStoryPinned(val storyId: Long, val isPinned: Boolean) : GalleryEvent
    data class DeleteStory(val storyId: Long) : GalleryEvent
    data class ToggleCreateManualStoryDialog(val show: Boolean) : GalleryEvent
    data class CreateManualStory(val title: String, val photoIds: List<Long>) : GalleryEvent
    data class CreateStoryFromSuggestion(val suggestion: com.jhendefr.pixelupia.data.local.room.MemoryStoryEntity) : GalleryEvent
    object LoadSuggestedMemories : GalleryEvent
    data class ToggleMomentsCollageView(val show: Boolean) : GalleryEvent
    data class ToggleCustomizeFilterChipsDialog(val show: Boolean) : GalleryEvent
    data class SaveActiveFilterChips(val chips: List<String>) : GalleryEvent
    object ResetFilterChipsToDefault : GalleryEvent
    object ClearAllInferences : GalleryEvent
    data class ToggleSemanticPhotosDialog(val show: Boolean) : GalleryEvent
    object BanSelectedPhotosFromSearch : GalleryEvent
    object UndoLastSearchBan : GalleryEvent
}
