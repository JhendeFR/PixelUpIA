package com.jhendefr.pixelupia.ui.gallery

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileCopy
import androidx.compose.material.icons.filled.FolderDelete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LayersClear
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material.icons.filled.Portrait
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.AddToPhotos
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.PhotoAlbum
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.jhendefr.pixelupia.domain.model.Album
import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.domain.model.SortOrder
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.ViewAgenda
import com.jhendefr.pixelupia.domain.model.AlbumViewMode
import com.jhendefr.pixelupia.ui.albums.AlbumGroupDetailSheet
import com.jhendefr.pixelupia.ui.albums.AlbumSelectionFloatingToolbar
import com.jhendefr.pixelupia.ui.albums.AlbumViewModeCycleButton
import com.jhendefr.pixelupia.ui.albums.AlbumsTabContent
import com.jhendefr.pixelupia.ui.albums.AlbumsTopOptionsMenu
import com.jhendefr.pixelupia.ui.albums.CreateAlbumFlowDialog
import com.jhendefr.pixelupia.ui.albums.GroupAlbumsDialog
import com.jhendefr.pixelupia.ui.albums.HiddenAlbumsSheet
import com.jhendefr.pixelupia.ui.albums.PickAlbumCoverSheet
import com.jhendefr.pixelupia.ui.albums.RenameAlbumOrGroupDialog
import com.jhendefr.pixelupia.ui.common.ConfirmDeleteDialog
import com.jhendefr.pixelupia.ui.common.FolderPickerDialog
import com.jhendefr.pixelupia.ui.common.PixelUpLogoIcon
import com.jhendefr.pixelupia.ui.gallery.components.CreateFromSelectionSheet
import com.jhendefr.pixelupia.ui.gallery.components.DynamicPhotoTimeline
import com.jhendefr.pixelupia.ui.gallery.components.GalleryOptionsMenu
import com.jhendefr.pixelupia.ui.theme.PixelUpIAMotion
import com.jhendefr.pixelupia.ui.vault.PrivateVaultStoragePermissionDialog
import com.jhendefr.pixelupia.ui.vault.VaultAuthDialog
import com.jhendefr.pixelupia.ui.vault.VaultAuthDialogMode
import com.jhendefr.pixelupia.ui.vault.buildAllFilesAccessIntent
import com.jhendefr.pixelupia.ui.vault.hasAllFilesAccessPermission
import java.util.ArrayList

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
    viewModel: GalleryViewModel,
    onPhotoClick: (Photo, Boolean, String?) -> Unit = { _, _, _ -> },
    onAlbumClick: (Album) -> Unit = {},
    onOpenFavorites: () -> Unit = {},
    onOpenScreenshots: () -> Unit = {},
    onOpenPrivateVault: () -> Unit = {},
    onAboutClick: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showOptionsMenu by remember { mutableStateOf(false) }
    var showAlbumsOptionsMenu by remember { mutableStateOf(false) }
    val photosTimelineState = rememberLazyListState()
    val topBarScrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(rememberTopAppBarState())

    LaunchedEffect(uiState.isAnySelectionMode, uiState.selectedTab) {
        topBarScrollBehavior.state.heightOffset = 0f
    }

    LaunchedEffect(uiState.openPrivateVaultNonce) {
        if (uiState.openPrivateVaultNonce > 0) {
            viewModel.onEvent(GalleryEvent.ConsumeOpenPrivateVault)
            onOpenPrivateVault()
        }
    }

    // Manejo de retroceso nativo de Android
    BackHandler(enabled = uiState.isAlbumSelectionMode) {
        viewModel.onEvent(GalleryEvent.ClearAlbumSelection)
    }

    BackHandler(enabled = !uiState.isAlbumSelectionMode && uiState.isSelectionMode) {
        viewModel.onEvent(GalleryEvent.ClearSelection)
    }

    BackHandler(enabled = !uiState.isAnySelectionMode && uiState.selectedFaceCluster != null) {
        viewModel.onEvent(GalleryEvent.SelectFaceCluster(null))
    }

    BackHandler(enabled = !uiState.isAnySelectionMode && uiState.selectedFaceCluster == null && uiState.selectedIndexedFolderName != null) {
        viewModel.onEvent(GalleryEvent.SelectIndexedFolder(null))
    }

    BackHandler(enabled = !uiState.isAnySelectionMode && uiState.selectedFaceCluster == null && uiState.selectedIndexedFolderName == null && uiState.selectedSmartCollection != null) {
        viewModel.onEvent(GalleryEvent.SelectSmartCollection(null))
    }

    BackHandler(enabled = !uiState.isAnySelectionMode && uiState.selectedFaceCluster == null && uiState.selectedIndexedFolderName == null && uiState.selectedSmartCollection == null && uiState.selectedTab != GalleryTab.PHOTOS) {
        viewModel.onEvent(GalleryEvent.SelectTab(GalleryTab.PHOTOS))
    }

    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasPermission by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasPermission = isGranted
        if (isGranted) {
            viewModel.onEvent(GalleryEvent.Refresh)
        }
    }

    val intentSenderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.onEvent(GalleryEvent.OnIntentSenderCompleted)
        } else {
            viewModel.onEvent(GalleryEvent.OnIntentSenderDismissed)
        }
    }

    val allFilesAccessLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.onEvent(GalleryEvent.OnVaultAllFilesPermissionResult(hasAllFilesAccessPermission()))
    }

    LaunchedEffect(Unit) {
        permissionLauncher.launch(permission)
    }

    LaunchedEffect(uiState.pendingIntentSender) {
        uiState.pendingIntentSender?.let { sender ->
            intentSenderLauncher.launch(
                IntentSenderRequest.Builder(sender).build()
            )
        }
    }

    LaunchedEffect(uiState.userMessage, uiState.canUndoLastSearchBan) {
        uiState.userMessage?.let { message ->
            val canUndo = uiState.canUndoLastSearchBan
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = if (canUndo) "Deshacer" else null,
                duration = if (canUndo) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed && canUndo) {
                viewModel.onEvent(GalleryEvent.UndoLastSearchBan)
            } else {
                viewModel.onEvent(GalleryEvent.ClearUserMessage)
            }
        }
    }

    // Dialogos de gestion por lotes
    if (uiState.showDeleteConfirm) {
        ConfirmDeleteDialog(
            count = uiState.selectedPhotoIds.size,
            onConfirm = { viewModel.onEvent(GalleryEvent.ConfirmDeleteSelected) },
            onDismiss = { viewModel.onEvent(GalleryEvent.DismissDeleteDialog) }
        )
    }

    if (uiState.showFolderPickerForMove) {
        FolderPickerDialog(
            title = "Mover ${uiState.selectedPhotoIds.size} fotos",
            existingFolders = uiState.existingFolderNames,
            onFolderSelected = { folder -> viewModel.onEvent(GalleryEvent.ConfirmMoveSelected(folder)) },
            onDismiss = { viewModel.onEvent(GalleryEvent.DismissMoveDialog) }
        )
    }

    if (uiState.showFolderPickerForCopy) {
        FolderPickerDialog(
            title = "Copiar ${uiState.selectedPhotoIds.size} fotos",
            existingFolders = uiState.existingFolderNames,
            onFolderSelected = { folder -> viewModel.onEvent(GalleryEvent.ConfirmCopySelected(folder)) },
            onDismiss = { viewModel.onEvent(GalleryEvent.DismissCopyDialog) }
        )
    }

    // Hoja inferior Material 3 para crear recuerdo manual desde seleccion multiple
    if (uiState.showCreateFromSelectionSheet && uiState.selectedPhotoIds.isNotEmpty()) {
        CreateFromSelectionSheet(
            selectedPhotos = uiState.selectedPhotos,
            existingStories = uiState.memoryStories,
            onCreateManualMemory = { title, ids ->
                viewModel.onEvent(GalleryEvent.CreateManualMemoryFromSelection(title, ids))
            },
            onAddToExistingMemory = { storyId, ids ->
                viewModel.onEvent(GalleryEvent.AddSelectedPhotosToExistingStory(storyId, ids))
            },
            onDismiss = { viewModel.onEvent(GalleryEvent.ToggleCreateFromSelectionSheet(false)) }
        )
    }

    // Visor de Historias / Recuerdos Inteligentes a Pantalla Completa
    val currentActiveStory = uiState.activeStory
    if (currentActiveStory != null && uiState.activeStoryPhotos.isNotEmpty()) {
        com.jhendefr.pixelupia.ui.gallery.components.StoryViewerDialog(
            story = currentActiveStory,
            photos = uiState.activeStoryPhotos,
            onDismiss = { viewModel.onEvent(GalleryEvent.CloseStory) },
            onEditName = { viewModel.onEvent(GalleryEvent.OpenEditStoryName(it)) },
            onAddPhotos = { viewModel.onEvent(GalleryEvent.OpenAddPhotosToStory(it)) },
            onRemoveCurrentPhoto = { story, photoId -> viewModel.onEvent(GalleryEvent.RemovePhotoFromStory(story.storyId, photoId)) },
            onTogglePin = { viewModel.onEvent(GalleryEvent.ToggleStoryPinned(it.storyId, !it.isPinned)) },
            onDeleteStory = { viewModel.onEvent(GalleryEvent.DeleteStory(it.storyId)) }
        )
    }

    // Dialogos de gestion de recuerdos
    val storyToEdit = uiState.storyToEditName
    if (storyToEdit != null) {
        com.jhendefr.pixelupia.ui.gallery.components.EditStoryNameDialog(
            story = storyToEdit,
            onConfirm = { newTitle -> viewModel.onEvent(GalleryEvent.RenameStory(storyToEdit.storyId, newTitle)) },
            onDismiss = { viewModel.onEvent(GalleryEvent.OpenEditStoryName(null)) }
        )
    }

    val storyToAdd = uiState.storyToAddPhotos
    if (storyToAdd != null) {
        com.jhendefr.pixelupia.ui.gallery.components.AddPhotosToStoryDialog(
            story = storyToAdd,
            allPhotos = uiState.photos,
            onAddPhotos = { ids -> viewModel.onEvent(GalleryEvent.AddPhotosToStory(storyToAdd.storyId, ids)) },
            onDismiss = { viewModel.onEvent(GalleryEvent.OpenAddPhotosToStory(null)) }
        )
    }

    val storyToManage = uiState.storyToManagePhotos
    if (storyToManage != null) {
        com.jhendefr.pixelupia.ui.gallery.components.ManageStoryPhotosDialog(
            story = storyToManage,
            allPhotos = uiState.photos,
            onRemovePhoto = { photoId -> viewModel.onEvent(GalleryEvent.RemovePhotoFromStory(storyToManage.storyId, photoId)) },
            onDismiss = { viewModel.onEvent(GalleryEvent.OpenManageStoryPhotos(null)) }
        )
    }

    if (uiState.showCreateManualStoryDialog) {
        com.jhendefr.pixelupia.ui.gallery.components.CreateManualStoryDialog(
            allPhotos = uiState.photos,
            suggestedMemories = uiState.suggestedMemories,
            onCreateSuggestion = { suggestion -> viewModel.onEvent(GalleryEvent.CreateStoryFromSuggestion(suggestion)) },
            onCreate = { title, ids -> viewModel.onEvent(GalleryEvent.CreateManualStory(title, ids)) },
            onDismiss = { viewModel.onEvent(GalleryEvent.ToggleCreateManualStoryDialog(false)) }
        )
    }

    if (uiState.showCustomizeFilterChipsDialog) {
        val allDetectedCategories = uiState.visualCollections
            .map { it.title }
            .filterNot { com.jhendefr.pixelupia.data.ml.ColorAttributeExtractor.isColorLabel(it) }
            .distinct()
        com.jhendefr.pixelupia.ui.gallery.components.CustomizeFilterChipsDialog(
            activeChips = uiState.activeFilterChips,
            availableSuggestions = allDetectedCategories,
            onSave = { chips -> viewModel.onEvent(GalleryEvent.SaveActiveFilterChips(chips)) },
            onResetToDefault = { viewModel.onEvent(GalleryEvent.ResetFilterChipsToDefault) },
            onDismiss = { viewModel.onEvent(GalleryEvent.ToggleCustomizeFilterChipsDialog(false)) }
        )
    }

    // Dialogos y hojas de la pantalla de Albumes y Carpeta Privada
    if (uiState.showCreateAlbumDialog) {
        CreateAlbumFlowDialog(
            allPhotos = uiState.photos,
            existingAlbumNames = uiState.existingFolderNames,
            onConfirmCreate = { name, chosen, move ->
                viewModel.onEvent(GalleryEvent.CreateAlbumWithPhotos(name, chosen, move))
            },
            onDismiss = { viewModel.onEvent(GalleryEvent.ToggleCreateAlbumDialog(false)) }
        )
    }

    if (uiState.showHiddenAlbumsSheet) {
        HiddenAlbumsSheet(
            hiddenAlbums = uiState.hiddenAlbums,
            onOpenAlbum = { album ->
                viewModel.onEvent(GalleryEvent.ToggleHiddenAlbumsSheet(false))
                onAlbumClick(album)
            },
            onUnhideAlbum = { name -> viewModel.onEvent(GalleryEvent.UnhideAlbum(name)) },
            onDismiss = { viewModel.onEvent(GalleryEvent.ToggleHiddenAlbumsSheet(false)) }
        )
    }

    val pickCoverAlbum = uiState.pickCoverForAlbumName
    if (pickCoverAlbum != null) {
        val albumPhotos = remember(uiState.photos, pickCoverAlbum) {
            uiState.photos.filter { it.folderName == pickCoverAlbum }
        }
        PickAlbumCoverSheet(
            albumName = pickCoverAlbum,
            albumPhotos = albumPhotos,
            hasCustomCover = uiState.albumOrganization.customCovers.containsKey(pickCoverAlbum),
            onSelectPhoto = { photo ->
                viewModel.onEvent(GalleryEvent.SetAlbumCustomCover(pickCoverAlbum, photo.uri.toString()))
            },
            onResetCover = {
                viewModel.onEvent(GalleryEvent.SetAlbumCustomCover(pickCoverAlbum, null))
            },
            onDismiss = { viewModel.onEvent(GalleryEvent.OpenPickAlbumCover(null)) }
        )
    }

    if (uiState.showGroupAlbumsDialog && uiState.selectedAlbumNames.size >= 2) {
        GroupAlbumsDialog(
            selectedAlbumNames = uiState.selectedAlbumNames.toList(),
            onConfirm = { groupName ->
                viewModel.onEvent(GalleryEvent.ConfirmGroupSelectedAlbums(groupName))
            },
            onDismiss = { viewModel.onEvent(GalleryEvent.ToggleGroupAlbumsDialog(false)) }
        )
    }

    if (uiState.showRenameAlbumDialog && uiState.selectedAlbumNames.size == 1) {
        val currentName = uiState.selectedAlbumNames.first()
        RenameAlbumOrGroupDialog(
            title = "Renombrar álbum",
            initialName = currentName,
            supportingHint = "Las fotos se moverán al nuevo nombre de carpeta.",
            onConfirm = { newName -> viewModel.onEvent(GalleryEvent.ConfirmRenameAlbum(newName)) },
            onDismiss = { viewModel.onEvent(GalleryEvent.DismissRenameAlbumDialogs) }
        )
    }

    val renameGroupTargetId = uiState.renameGroupId
    if (renameGroupTargetId != null) {
        val groupObj = uiState.albumOrganization.groups.firstOrNull { it.id == renameGroupTargetId }
        if (groupObj != null) {
            RenameAlbumOrGroupDialog(
                title = "Renombrar grupo",
                initialName = groupObj.name,
                onConfirm = { newName -> viewModel.onEvent(GalleryEvent.ConfirmRenameGroup(renameGroupTargetId, newName)) },
                onDismiss = { viewModel.onEvent(GalleryEvent.DismissRenameAlbumDialogs) }
            )
        }
    }

    val openGroupItem = uiState.openGroupItem
    if (openGroupItem != null) {
        AlbumGroupDetailSheet(
            groupItem = openGroupItem,
            customCovers = uiState.albumOrganization.customCovers,
            onAlbumClick = onAlbumClick,
            onRenameGroup = {
                viewModel.onEvent(GalleryEvent.OpenAlbumGroupDetail(null))
                viewModel.onEvent(GalleryEvent.OpenRenameGroup(openGroupItem.group.id))
            },
            onTogglePinGroup = { viewModel.onEvent(GalleryEvent.TogglePinGroup(openGroupItem.group.id)) },
            onRemoveAlbumFromGroup = { albumName ->
                viewModel.onEvent(GalleryEvent.RemoveAlbumFromGroup(openGroupItem.group.id, albumName))
            },
            onDissolveGroup = {
                viewModel.onEvent(GalleryEvent.DissolveAlbumGroup(openGroupItem.group.id))
            },
            onDismiss = { viewModel.onEvent(GalleryEvent.OpenAlbumGroupDetail(null)) }
        )
    }

    if (uiState.showAlbumDeleteConfirm && uiState.selectedAlbumNames.isNotEmpty()) {
        ConfirmDeleteDialog(
            count = uiState.selectedAlbumsPhotos.size.coerceAtLeast(1),
            onConfirm = { viewModel.onEvent(GalleryEvent.ConfirmDeleteSelectedAlbums) },
            onDismiss = { viewModel.onEvent(GalleryEvent.DismissAlbumDeleteDialog) }
        )
    }

    if (uiState.showAlbumMovePicker && uiState.selectedAlbumNames.isNotEmpty()) {
        FolderPickerDialog(
            title = "Mover ${uiState.selectedAlbumsPhotos.size} fotos",
            existingFolders = uiState.existingFolderNames.filterNot { it in uiState.selectedAlbumNames },
            onFolderSelected = { folder -> viewModel.onEvent(GalleryEvent.ConfirmMoveSelectedAlbums(folder)) },
            onDismiss = { viewModel.onEvent(GalleryEvent.DismissAlbumMoveDialog) }
        )
    }

    if (uiState.showAlbumCopyPicker && uiState.selectedAlbumNames.isNotEmpty()) {
        FolderPickerDialog(
            title = "Copiar ${uiState.selectedAlbumsPhotos.size} fotos",
            existingFolders = uiState.existingFolderNames,
            onFolderSelected = { folder -> viewModel.onEvent(GalleryEvent.ConfirmCopySelectedAlbums(folder)) },
            onDismiss = { viewModel.onEvent(GalleryEvent.DismissAlbumCopyDialog) }
        )
    }

    if (uiState.showVaultAuthDialog) {
        VaultAuthDialog(
            mode = uiState.vaultAuthDialogMode,
            config = uiState.vaultConfig,
            onVerifySecret = viewModel::verifyVaultSecret,
            onConfigureAuth = { method, secret, bio ->
                viewModel.onEvent(GalleryEvent.OnVaultConfigured(method, secret, bio))
            },
            onAuthenticated = {
                if (uiState.vaultAuthDialogMode == VaultAuthDialogMode.UNLOCK) {
                    viewModel.onEvent(GalleryEvent.OnVaultAuthenticated)
                }
            },
            onDismiss = { viewModel.onEvent(GalleryEvent.DismissVaultAuthDialog) }
        )
    }

    if (uiState.showVaultAllFilesPermissionDialog) {
        PrivateVaultStoragePermissionDialog(
            onGrantPermission = {
                viewModel.onEvent(GalleryEvent.DismissVaultAllFilesPermissionDialog(keepPendingAction = true))
                allFilesAccessLauncher.launch(buildAllFilesAccessIntent(context))
            },
            onDismiss = { viewModel.onEvent(GalleryEvent.DismissVaultAllFilesPermissionDialog(keepPendingAction = false)) }
        )
    }

    Scaffold(
        modifier = if (!uiState.isAnySelectionMode) {
            Modifier.nestedScroll(topBarScrollBehavior.nestedScrollConnection)
        } else {
            Modifier
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 86.dp)
            )
        },
        topBar = {
            AnimatedContent(
                targetState = uiState.isAnySelectionMode,
                transitionSpec = {
                    (fadeIn(animationSpec = PixelUpIAMotion.effectsFloatSpring) +
                            slideInVertically(animationSpec = PixelUpIAMotion.spatialIntOffsetSpring) { -it / 2 })
                        .togetherWith(
                            fadeOut(animationSpec = PixelUpIAMotion.effectsFloatSpring) +
                                    slideOutVertically(animationSpec = PixelUpIAMotion.spatialIntOffsetSpring) { -it / 2 }
                        )
                },
                label = "TopBarAnimation"
            ) { isSelection ->
                if (isSelection && uiState.isAlbumSelectionMode) {
                    val albumCount = uiState.selectedAlbumNames.size
                    val titleText = when {
                        uiState.selectedAlbumGroupId != null -> "1 grupo seleccionado"
                        albumCount == 1 -> "1 álbum seleccionado"
                        else -> "$albumCount álbumes"
                    }
                    TopAppBar(
                        title = {
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { viewModel.onEvent(GalleryEvent.ClearAlbumSelection) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Cancelar selección")
                            }
                        },
                        actions = {
                            if (uiState.selectedAlbumGroupId == null) {
                                IconButton(
                                    onClick = { viewModel.onEvent(GalleryEvent.SelectAllAlbums) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Default.SelectAll, contentDescription = "Seleccionar todos los álbumes")
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            titleContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            navigationIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            actionIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    )
                } else if (isSelection) {
                    val selectedCount = uiState.selectedPhotoIds.size
                    TopAppBar(
                        title = {
                            Text(
                                text = if (selectedCount == 1) "1 seleccionada" else "$selectedCount seleccionadas",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { viewModel.onEvent(GalleryEvent.ClearSelection) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Cancelar selección")
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { viewModel.onEvent(GalleryEvent.SelectAll) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.SelectAll, contentDescription = "Seleccionar todo")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            titleContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            navigationIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            actionIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    )
                } else {
                    TopAppBar(
                        title = {
                            if (uiState.selectedTab == GalleryTab.PHOTOS) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(role = Role.Button, onClick = onAboutClick)
                                        .semantics {
                                            contentDescription = "PixelUp IA, ver información de la aplicación"
                                        }
                                        .padding(horizontal = 4.dp, vertical = 6.dp)
                                ) {
                                    PixelUpLogoIcon(
                                        size = 32.dp,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "PixelUp IA",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Text(
                                    text = when (uiState.selectedTab) {
                                        GalleryTab.PHOTOS -> "PixelUp IA"
                                        GalleryTab.ALBUMS -> "Álbumes"
                                        GalleryTab.SMART_AI -> "SnapVault IA"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        },
                        actions = {
                            if (uiState.selectedTab == GalleryTab.PHOTOS) {
                                Box {
                                    IconButton(
                                        onClick = { showOptionsMenu = true },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = "Opciones de vista y orden"
                                        )
                                    }
                                    GalleryOptionsMenu(
                                        expanded = showOptionsMenu,
                                        showLayoutOptions = true,
                                        isDynamicDateLayoutEnabled = uiState.isDynamicDateLayoutEnabled,
                                        gridColumnCount = uiState.gridColumnCount,
                                        currentOrder = uiState.sortOrder,
                                        onDismiss = { showOptionsMenu = false },
                                        onToggleDynamicDateLayout = {
                                            viewModel.onEvent(GalleryEvent.ToggleDynamicDateLayout(it))
                                        },
                                        onChangeGridColumns = {
                                            viewModel.onEvent(GalleryEvent.ChangeGridColumns(it))
                                        },
                                        onSortChange = {
                                            viewModel.onEvent(GalleryEvent.ChangeSortOrder(it))
                                        }
                                    )
                                }
                            } else if (uiState.selectedTab == GalleryTab.ALBUMS) {
                                // Selector unico de 5 vistas: 2 col, 3 col, 4 col, Lista vertical, Lista horizontal
                                AlbumViewModeCycleButton(
                                    viewMode = uiState.albumOrganization.viewMode,
                                    onCycle = { viewModel.onEvent(GalleryEvent.ToggleAlbumViewMode) }
                                )

                                Box {
                                    IconButton(
                                        onClick = { showAlbumsOptionsMenu = true },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = "Opciones de álbumes"
                                        )
                                    }
                                    AlbumsTopOptionsMenu(
                                        expanded = showAlbumsOptionsMenu,
                                        currentSortOrder = uiState.albumOrganization.sortOrder,
                                        hiddenAlbumCount = uiState.hiddenAlbums.size,
                                        onDismiss = { showAlbumsOptionsMenu = false },
                                        onCreateAlbumClick = {
                                            viewModel.onEvent(GalleryEvent.ToggleCreateAlbumDialog(true))
                                        },
                                        onHiddenAlbumsClick = {
                                            viewModel.onEvent(GalleryEvent.ToggleHiddenAlbumsSheet(true))
                                        },
                                        onSortChange = { order ->
                                            viewModel.onEvent(GalleryEvent.ChangeAlbumSortOrder(order))
                                        }
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        scrollBehavior = topBarScrollBehavior
                    )
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (!hasPermission) {
                    PermissionRequiredCard(
                        onRequestPermission = { permissionLauncher.launch(permission) }
                    )
                } else if (uiState.isLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                } else if (uiState.errorMessage != null) {
                    ErrorRetryCard(
                        message = uiState.errorMessage ?: "Error desconocido",
                        onRetry = { viewModel.onEvent(GalleryEvent.Refresh) }
                    )
                } else {
                    when (uiState.selectedTab) {
                        GalleryTab.PHOTOS -> {
                            DynamicPhotoTimeline(
                                photos = uiState.photos,
                                sortOrder = uiState.sortOrder,
                                columns = uiState.gridColumnCount,
                                isDynamicDateLayoutEnabled = uiState.isDynamicDateLayoutEnabled,
                                selectedIds = uiState.selectedPhotoIds,
                                isSelectionMode = uiState.isSelectionMode,
                                onPhotoClick = { photo -> onPhotoClick(photo, false, null) },
                                onToggleSelection = { viewModel.onEvent(GalleryEvent.TogglePhotoSelection(it)) },
                                onToggleDateGroupSelection = { ids ->
                                    viewModel.onEvent(GalleryEvent.ToggleDateGroupSelection(ids))
                                },
                                onColumnsChanged = { cols ->
                                    viewModel.onEvent(GalleryEvent.ChangeGridColumns(cols))
                                },
                                listState = photosTimelineState
                            )
                        }
                        GalleryTab.ALBUMS -> {
                            AlbumsTabContent(
                                items = uiState.organizedAlbumItems,
                                viewMode = uiState.albumOrganization.viewMode,
                                sortOrder = uiState.albumOrganization.sortOrder,
                                favoriteCount = uiState.activeFavoriteCount,
                                screenshotSubAlbumCount = uiState.screenshotSubAlbums.size,
                                screenshotTotalCount = uiState.totalScreenshotCount,
                                faceClusterCount = uiState.faceClusters.size,
                                selectedAlbumNames = uiState.selectedAlbumNames,
                                selectedGroupId = uiState.selectedAlbumGroupId,
                                onOpenFavorites = onOpenFavorites,
                                onOpenScreenshots = onOpenScreenshots,
                                onOpenPeopleAndPets = {
                                    viewModel.onEvent(GalleryEvent.SelectTab(GalleryTab.SMART_AI))
                                },
                                onOpenPrivateVault = {
                                    viewModel.onEvent(GalleryEvent.RequestOpenPrivateVault)
                                },
                                onAlbumClick = onAlbumClick,
                                onGroupClick = { groupItem ->
                                    viewModel.onEvent(GalleryEvent.OpenAlbumGroupDetail(groupItem.group.id))
                                },
                                onToggleAlbumSelection = { name ->
                                    viewModel.onEvent(GalleryEvent.ToggleAlbumSelection(name))
                                },
                                onSelectGroup = { groupId ->
                                    viewModel.onEvent(GalleryEvent.SelectAlbumGroup(groupId))
                                }
                            )
                        }
                        GalleryTab.SMART_AI -> {
                            SmartGalleryView(
                                searchQuery = uiState.smartSearchQuery,
                                smartPhotos = uiState.smartPhotos,
                                allPhotos = uiState.photos,
                                indexedFolders = uiState.indexedFolders,
                                selectedIndexedFolder = uiState.selectedIndexedFolderName,
                                appCollections = uiState.appCollections,
                                visualCollections = uiState.visualCollections,
                                selectedSmartCollection = uiState.selectedSmartCollection,
                                hiddenCollections = uiState.hiddenCollections,
                                showHiddenCollectionsDialog = uiState.showHiddenCollectionsDialog,
                                showFolderManagerDialog = uiState.showFolderManagerDialog,
                                showIndexedCount = uiState.showIndexedCount,
                                allDeviceFolders = uiState.existingFolderNames,
                                chosenIndexFolders = uiState.chosenIndexFolders,
                                isBatchIndexing = uiState.isBatchIndexing,
                                batchIndexingProgress = uiState.batchIndexingProgress,
                                activeIndexingFolder = uiState.activeIndexingFolder,
                                isFolderEnriching = uiState.isFolderEnriching,
                                folderEnrichingProgress = uiState.folderEnrichingProgress,
                                activeEnrichingFolder = uiState.activeEnrichingFolder,
                                selectedIds = uiState.selectedPhotoIds,
                                isSelectionMode = uiState.isSelectionMode,
                                faceClusters = uiState.faceClusters,
                                memoryStories = uiState.memoryStories,
                                onStoryClick = { viewModel.onEvent(GalleryEvent.OpenStory(it)) },
                                onEditStoryName = { viewModel.onEvent(GalleryEvent.OpenEditStoryName(it)) },
                                onAddPhotosToStory = { viewModel.onEvent(GalleryEvent.OpenAddPhotosToStory(it)) },
                                onManageStoryPhotos = { viewModel.onEvent(GalleryEvent.OpenManageStoryPhotos(it)) },
                                onToggleStoryPin = { viewModel.onEvent(GalleryEvent.ToggleStoryPinned(it.storyId, !it.isPinned)) },
                                onDeleteStory = { viewModel.onEvent(GalleryEvent.DeleteStory(it.storyId)) },
                                onCreateManualStory = { viewModel.onEvent(GalleryEvent.ToggleCreateManualStoryDialog(true)) },
                                onOpenCollageView = { viewModel.onEvent(GalleryEvent.ToggleMomentsCollageView(true)) },
                                showMomentsCollageView = uiState.showMomentsCollageView,
                                onCloseCollageView = { viewModel.onEvent(GalleryEvent.ToggleMomentsCollageView(false)) },
                                selectedFaceCluster = uiState.selectedFaceCluster,
                                selectedFaceClusterPhotos = uiState.selectedFaceClusterPhotos,
                                showAddPhotosToClusterDialog = uiState.showAddPhotosToClusterDialog,
                                showMergeClusterDialog = uiState.showMergeClusterDialog,
                                showChooseCoverDialog = uiState.showChooseCoverDialog,
                                onSelectFaceCluster = { viewModel.onEvent(GalleryEvent.SelectFaceCluster(it)) },
                                onRenameFaceCluster = { id, name -> viewModel.onEvent(GalleryEvent.RenameFaceCluster(id, name)) },
                                onToggleAddPhotosToClusterDialog = { viewModel.onEvent(GalleryEvent.ToggleAddPhotosToClusterDialog(it)) },
                                onToggleMergeClusterDialog = { viewModel.onEvent(GalleryEvent.ToggleMergeClusterDialog(it)) },
                                onToggleChooseCoverDialog = { viewModel.onEvent(GalleryEvent.ToggleChooseCoverDialog(it)) },
                                onSetClusterCover = { clusterId, photo -> viewModel.onEvent(GalleryEvent.SetClusterCover(clusterId, photo)) },
                                onMergeFaceClusters = { targetId, sourceId -> viewModel.onEvent(GalleryEvent.MergeFaceClusters(targetId, sourceId)) },
                                onHideFaceCluster = { viewModel.onEvent(GalleryEvent.HideFaceCluster(it)) },
                                onAddPhotoToFaceCluster = { clusterId, photo -> viewModel.onEvent(GalleryEvent.AddPhotoToFaceCluster(clusterId, photo)) },
                                onRemovePhotoFromFaceCluster = { clusterId, photoId -> viewModel.onEvent(GalleryEvent.RemovePhotoFromFaceCluster(clusterId, photoId)) },
                                smartCollages = uiState.smartCollages,
                                selectedFilterType = uiState.selectedFilterType,
                                activeFilterChips = uiState.activeFilterChips,
                                onSelectFilterType = { viewModel.onEvent(GalleryEvent.SelectFilterType(it)) },
                                onToggleCustomizeFilterChips = { viewModel.onEvent(GalleryEvent.ToggleCustomizeFilterChipsDialog(it)) },
                                onRemoveCollagePhoto = { collage, photo -> viewModel.onEvent(GalleryEvent.RemoveCollagePhoto(collage, photo)) },
                                onAddCollagePhoto = { viewModel.onEvent(GalleryEvent.AddCollagePhoto(it)) },
                                onQueryChange = { viewModel.onEvent(GalleryEvent.UpdateSmartSearchQuery(it)) },
                                onSelectFolder = { viewModel.onEvent(GalleryEvent.SelectIndexedFolder(it)) },
                                onSelectSmartCollection = { viewModel.onEvent(GalleryEvent.SelectSmartCollection(it)) },
                                onHideCollection = { viewModel.onEvent(GalleryEvent.HideCollection(it)) },
                                onUnhideCollection = { viewModel.onEvent(GalleryEvent.UnhideCollection(it)) },
                                onToggleHiddenCollectionsDialog = { viewModel.onEvent(GalleryEvent.ToggleHiddenCollectionsDialog(it)) },
                                onToggleFolderManagerDialog = { viewModel.onEvent(GalleryEvent.ToggleFolderManagerDialog(it)) },
                                onToggleFolderIndexing = { viewModel.onEvent(GalleryEvent.ToggleFolderIndexing(it)) },
                                onToggleShowIndexedCount = { viewModel.onEvent(GalleryEvent.ToggleShowIndexedCount) },
                                onTriggerBatchIndex = { viewModel.onEvent(GalleryEvent.TriggerBatchIndexFolder(it)) },
                                onTriggerFolderEnrichment = { viewModel.onEvent(GalleryEvent.TriggerFolderMultimodalEnrichment(it)) },
                                onPhotoClick = { photo, collectionId -> onPhotoClick(photo, true, collectionId) },
                                onToggleSelection = { viewModel.onEvent(GalleryEvent.TogglePhotoSelection(it)) },
                                onClearAllInferences = { viewModel.onEvent(GalleryEvent.ClearAllInferences) },
                                showAddPhotosToCollectionDialog = uiState.showAddPhotosToCollectionDialog,
                                onToggleAddPhotosToCollectionDialog = { viewModel.onEvent(GalleryEvent.ToggleAddPhotosToCollectionDialog(it)) },
                                onAddPhotoToSmartCollection = { col, photo -> viewModel.onEvent(GalleryEvent.AddPhotoToSmartCollection(col, photo)) }
                            )
                        }
                    }
                }
            }

            // BARRA FLOTANTE INFERIOR: NAVEGACION, SELECCION DE FOTOS O SELECCION DE ALBUMES
            val bottomBarMode = when {
                uiState.isAlbumSelectionMode -> 2
                uiState.isSelectionMode -> 1
                else -> 0
            }
            AnimatedContent(
                targetState = bottomBarMode,
                transitionSpec = {
                    (slideInVertically(animationSpec = PixelUpIAMotion.spatialIntOffsetSpring) { it } +
                            fadeIn(animationSpec = PixelUpIAMotion.effectsFloatSpring))
                        .togetherWith(
                            slideOutVertically(animationSpec = PixelUpIAMotion.spatialIntOffsetSpring) { it } +
                                    fadeOut(animationSpec = PixelUpIAMotion.effectsFloatSpring)
                        )
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
                    .navigationBarsPadding(),
                label = "FloatingBottomBarTransition"
            ) { mode ->
                when (mode) {
                    2 -> {
                        val allPinned = uiState.selectedAlbumNames.isNotEmpty() &&
                            uiState.selectedAlbumNames.all { it in uiState.albumOrganization.pinnedKeys }
                        AlbumSelectionFloatingToolbar(
                            selectedAlbumCount = uiState.selectedAlbumNames.size,
                            selectedGroupItem = uiState.selectedGroupItem,
                            areAllSelectedPinned = allPinned,
                            onChangeCover = {
                                uiState.selectedAlbumNames.firstOrNull()?.let { name ->
                                    viewModel.onEvent(GalleryEvent.OpenPickAlbumCover(name))
                                }
                            },
                            onGroupSelected = {
                                viewModel.onEvent(GalleryEvent.ToggleGroupAlbumsDialog(true))
                            },
                            onHideSelected = {
                                viewModel.onEvent(GalleryEvent.HideSelectedAlbums)
                            },
                            onShareSelected = {
                                val photosToShare = uiState.selectedAlbumsPhotos.take(50)
                                sharePhotos(context, photosToShare)
                            },
                            onMoveToPrivateVault = {
                                viewModel.onEvent(GalleryEvent.RequestMoveSelectedAlbumsToVault)
                            },
                            onTogglePinSelected = {
                                viewModel.onEvent(GalleryEvent.TogglePinSelectedAlbumsOrGroup)
                            },
                            onRenameSelected = {
                                viewModel.onEvent(GalleryEvent.OpenRenameSelectedAlbumOrGroup)
                            },
                            onCopySelected = {
                                viewModel.onEvent(GalleryEvent.RequestCopySelectedAlbums)
                            },
                            onMoveSelected = {
                                viewModel.onEvent(GalleryEvent.RequestMoveSelectedAlbums)
                            },
                            onDeleteSelected = {
                                viewModel.onEvent(GalleryEvent.RequestDeleteSelectedAlbums)
                            },
                            onDissolveGroup = {
                                uiState.selectedAlbumGroupId?.let { id ->
                                    viewModel.onEvent(GalleryEvent.DissolveAlbumGroup(id))
                                }
                            }
                        )
                    }
                    1 -> {
                        BatchSelectionFloatingToolbar(
                            uiState = uiState,
                            onShare = { sharePhotos(context, uiState.selectedPhotos) },
                            onOpenCreateSheet = {
                                viewModel.onEvent(GalleryEvent.ToggleCreateFromSelectionSheet(true))
                            },
                            onRequestMove = { viewModel.onEvent(GalleryEvent.RequestMoveSelected) },
                            onRequestCopy = { viewModel.onEvent(GalleryEvent.RequestCopySelected) },
                            onRequestMoveToVault = { viewModel.onEvent(GalleryEvent.RequestMoveSelectedPhotosToVault) },
                            onRequestDelete = { viewModel.onEvent(GalleryEvent.RequestDeleteSelected) },
                            onEvent = viewModel::onEvent
                        )
                    }
                    else -> {
                        FloatingNavigationDock(
                            selectedTab = uiState.selectedTab,
                            onSelectTab = { viewModel.onEvent(GalleryEvent.SelectTab(it)) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingNavigationDock(
    selectedTab: GalleryTab,
    onSelectTab: (GalleryTab) -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
        modifier = Modifier.padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FloatingNavItem(
                icon = if (selectedTab == GalleryTab.PHOTOS) Icons.Filled.Photo else Icons.Outlined.Photo,
                label = "Fotos",
                isSelected = selectedTab == GalleryTab.PHOTOS,
                onClick = { onSelectTab(GalleryTab.PHOTOS) }
            )
            FloatingNavItem(
                icon = if (selectedTab == GalleryTab.ALBUMS) Icons.Filled.PhotoAlbum else Icons.Outlined.PhotoAlbum,
                label = "Álbumes",
                isSelected = selectedTab == GalleryTab.ALBUMS,
                onClick = { onSelectTab(GalleryTab.ALBUMS) }
            )
            FloatingNavItem(
                icon = if (selectedTab == GalleryTab.SMART_AI) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome,
                label = "IA SnapVault",
                isSelected = selectedTab == GalleryTab.SMART_AI,
                onClick = { onSelectTab(GalleryTab.SMART_AI) }
            )
        }
    }
}

@Composable
private fun BatchSelectionFloatingToolbar(
    uiState: GalleryUiState,
    onShare: () -> Unit,
    onOpenCreateSheet: () -> Unit,
    onRequestMove: () -> Unit,
    onRequestCopy: () -> Unit,
    onRequestMoveToVault: () -> Unit,
    onRequestDelete: () -> Unit,
    onEvent: (GalleryEvent) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.97f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
        modifier = Modifier.padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (uiState.selectedTab == GalleryTab.SMART_AI && uiState.selectedFaceCluster != null) {
                val currentCluster = uiState.selectedFaceCluster
                IconButton(
                    onClick = {
                        val clusterId = currentCluster.id
                        uiState.selectedPhotoIds.forEach { photoId ->
                            onEvent(GalleryEvent.RemovePhotoFromFaceCluster(clusterId, photoId))
                        }
                        onEvent(GalleryEvent.ClearSelection)
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        Icons.Default.PersonRemove,
                        contentDescription = "Quitar del grupo",
                        tint = MaterialTheme.colorScheme.error
                    )
                }

                if (uiState.selectedPhotoIds.size == 1) {
                    IconButton(
                        onClick = {
                            val photo = uiState.selectedPhotos.firstOrNull()
                            if (photo != null) {
                                onEvent(GalleryEvent.SetClusterCover(currentCluster.id, photo))
                            }
                            onEvent(GalleryEvent.ClearSelection)
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            Icons.Default.Portrait,
                            contentDescription = "Elegir como portada",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                IconButton(
                    onClick = onShare,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        Icons.Default.Share,
                        contentDescription = "Compartir",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                DestructiveBatchIconButton(
                    icon = Icons.Outlined.Delete,
                    contentDescription = "Eliminar",
                    onClick = onRequestDelete
                )
            } else if (uiState.selectedTab == GalleryTab.SMART_AI) {
                IconButton(
                    onClick = onOpenCreateSheet,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        Icons.Outlined.AddToPhotos,
                        contentDescription = "Crear recuerdo o álbum",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onRequestMove,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.DriveFileMove,
                        contentDescription = "Mover",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onRequestCopy,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        Icons.Default.FileCopy,
                        contentDescription = "Copiar",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onShare,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        Icons.Default.Share,
                        contentDescription = "Compartir",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (uiState.selectedSmartCollection != null) {
                    val col = uiState.selectedSmartCollection
                    IconButton(
                        onClick = {
                            onEvent(
                                GalleryEvent.RemovePhotosFromSmartCollection(
                                    collection = col,
                                    photoIds = uiState.selectedPhotoIds.toList()
                                )
                            )
                            onEvent(GalleryEvent.ClearSelection)
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.FolderDelete,
                            contentDescription = "Quitar del álbum",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                } else if (uiState.smartSearchQuery.isNotBlank()) {
                    IconButton(
                        onClick = { onEvent(GalleryEvent.BanSelectedPhotosFromSearch) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.SearchOff,
                            contentDescription = "Banear de esta búsqueda",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                } else {
                    IconButton(
                        onClick = {
                            uiState.selectedPhotoIds.forEach { id ->
                                onEvent(GalleryEvent.UnindexPhoto(id))
                            }
                            onEvent(GalleryEvent.ClearSelection)
                        },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.LayersClear,
                            contentDescription = "Desindexar",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                DestructiveBatchIconButton(
                    icon = Icons.Outlined.Delete,
                    contentDescription = "Eliminar",
                    onClick = onRequestDelete
                )
            } else {
                // Acciones por lotes principales de la pantalla Fotos: Crear, Compartir, Eliminar y Mas
                var showMoreBatchMenu by remember { mutableStateOf(false) }

                LabeledBatchAction(
                    icon = Icons.Outlined.AddToPhotos,
                    label = "Crear",
                    highlighted = true,
                    onClick = onOpenCreateSheet
                )
                LabeledBatchAction(
                    icon = Icons.Outlined.Share,
                    label = "Compartir",
                    onClick = onShare
                )
                LabeledBatchAction(
                    icon = Icons.Outlined.Delete,
                    label = "Eliminar",
                    destructive = true,
                    onClick = onRequestDelete
                )
                Box {
                    LabeledBatchAction(
                        icon = Icons.Rounded.MoreVert,
                        label = "Más",
                        onClick = { showMoreBatchMenu = true }
                    )
                    DropdownMenu(
                        expanded = showMoreBatchMenu,
                        onDismissRequest = { showMoreBatchMenu = false },
                        shape = RoundedCornerShape(20.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        DropdownMenuItem(
                            text = { Text("Mover", fontWeight = FontWeight.Medium) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.DriveFileMove,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            onClick = {
                                showMoreBatchMenu = false
                                onRequestMove()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Copiar", fontWeight = FontWeight.Medium) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.FileCopy,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            onClick = {
                                showMoreBatchMenu = false
                                onRequestCopy()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Mover a carpeta segura", fontWeight = FontWeight.Medium) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            onClick = {
                                showMoreBatchMenu = false
                                onRequestMoveToVault()
                            }
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                        DropdownMenuItem(
                            enabled = false,
                            text = {
                                Column {
                                    Text(
                                        text = "Analizar con IA",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Próximamente",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null
                                )
                            },
                            onClick = {}
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LabeledBatchAction(
    icon: ImageVector,
    label: String,
    highlighted: Boolean = false,
    destructive: Boolean = false,
    onClick: () -> Unit
) {
    val containerColor = when {
        destructive -> MaterialTheme.colorScheme.errorContainer
        highlighted -> MaterialTheme.colorScheme.primaryContainer
        else -> Color.Transparent
    }
    val contentColor = when {
        destructive -> MaterialTheme.colorScheme.onErrorContainer
        highlighted -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        contentColor = contentColor,
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (highlighted || destructive) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DestructiveBatchIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Box(
            modifier = Modifier.size(40.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun PermissionRequiredCard(onRequestPermission: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.padding(24.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Image,
                    contentDescription = null,
                    modifier = Modifier.size(64.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Permiso requerido",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "PixelUp IA necesita acceso a tus fotos para organizarlas y visualizarlas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onRequestPermission,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Conceder Permiso", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun ErrorRetryCard(
    message: String,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.padding(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onRetry) {
                    Text("Reintentar")
                }
            }
        }
    }
}

@Composable
fun FloatingNavItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val backgroundColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
        animationSpec = PixelUpIAMotion.effectsColorSpring,
        label = "navItemBg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = PixelUpIAMotion.effectsColorSpring,
        label = "navItemContent"
    )

    Surface(
        shape = CircleShape,
        color = backgroundColor,
        modifier = Modifier
            .clip(CircleShape)
            .semantics { selected = isSelected }
            .clickable(role = Role.Tab, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            AnimatedVisibility(
                visible = isSelected,
                enter = fadeIn() + expandHorizontally(),
                exit = fadeOut() + shrinkHorizontally()
            ) {
                Row {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = contentColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotoGrid(
    photos: List<Photo>,
    selectedIds: Set<Long> = emptySet(),
    isSelectionMode: Boolean = false,
    onPhotoClick: (Photo) -> Unit,
    onToggleSelection: (Long) -> Unit = {}
) {
    if (photos.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "No hay fotos disponibles",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val haptic = LocalHapticFeedback.current

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 110.dp),
        contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 96.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(photos, key = { it.id }) { photo ->
            val isSelected = selectedIds.contains(photo.id)
            val tileScale by animateFloatAsState(
                targetValue = if (isSelected) 0.87f else 1f,
                animationSpec = PixelUpIAMotion.spatialFloatSpring,
                label = "gridSelectionScale"
            )

            Box(
                modifier = Modifier
                    .padding(2.dp)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .semantics { selected = isSelected }
                    .combinedClickable(
                        role = Role.Image,
                        onClick = {
                            if (isSelectionMode) onToggleSelection(photo.id)
                            else onPhotoClick(photo)
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleSelection(photo.id)
                        }
                    )
            ) {
                AsyncImage(
                    model = photo.uri,
                    contentDescription = photo.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(tileScale)
                        .clip(RoundedCornerShape(if (isSelected) 12.dp else 8.dp))
                )

                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .border(1.5.dp, MaterialTheme.colorScheme.surfaceContainerLowest, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Seleccionada",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                } else if (isSelectionMode) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.25f))
                            .border(1.5.dp, Color.White.copy(alpha = 0.9f), CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
fun AlbumGrid(
    albums: List<Album>,
    onAlbumClick: (Album) -> Unit
) {
    if (albums.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "No hay álbumes creados",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 156.dp),
        contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 96.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(albums, key = { it.name }) { album ->
            Card(
                modifier = Modifier
                    .padding(6.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                onClick = { onAlbumClick(album) }
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                    ) {
                        AsyncImage(
                            model = album.coverUri,
                            contentDescription = album.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.88f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "${album.photoCount}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = album.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SortMenu(
    expanded: Boolean,
    currentOrder: SortOrder,
    onDismiss: () -> Unit,
    onSortChange: (SortOrder) -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        SortMenuItem(
            label = "Fecha",
            categoryIcon = Icons.Rounded.CalendarMonth,
            isSelected = currentOrder == SortOrder.DATE_DESC || currentOrder == SortOrder.DATE_ASC,
            isDesc = currentOrder == SortOrder.DATE_DESC,
            onClick = {
                val next = if (currentOrder == SortOrder.DATE_DESC) SortOrder.DATE_ASC else SortOrder.DATE_DESC
                onSortChange(next)
            }
        )
        SortMenuItem(
            label = "Nombre",
            categoryIcon = Icons.Rounded.SortByAlpha,
            isSelected = currentOrder == SortOrder.NAME_ASC || currentOrder == SortOrder.NAME_DESC,
            isDesc = currentOrder == SortOrder.NAME_DESC,
            onClick = {
                val next = if (currentOrder == SortOrder.NAME_ASC) SortOrder.NAME_DESC else SortOrder.NAME_ASC
                onSortChange(next)
            }
        )
        SortMenuItem(
            label = "Tamaño",
            categoryIcon = Icons.Rounded.DataUsage,
            isSelected = currentOrder == SortOrder.SIZE_DESC || currentOrder == SortOrder.SIZE_ASC,
            isDesc = currentOrder == SortOrder.SIZE_DESC,
            onClick = {
                val next = if (currentOrder == SortOrder.SIZE_DESC) SortOrder.SIZE_ASC else SortOrder.SIZE_DESC
                onSortChange(next)
            }
        )
    }
}

@Composable
fun SortMenuItem(
    label: String,
    categoryIcon: ImageVector,
    isSelected: Boolean,
    isDesc: Boolean,
    onClick: () -> Unit
) {
    val contentColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    val backgroundColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else Color.Transparent

    DropdownMenuItem(
        modifier = Modifier
            .background(backgroundColor)
            .minimumInteractiveComponentSize(),
        text = {
            Text(text = label, color = contentColor, fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal)
        },
        leadingIcon = {
            Icon(imageVector = categoryIcon, contentDescription = null, tint = contentColor)
        },
        trailingIcon = {
            if (isSelected) {
                val rotation by animateFloatAsState(
                    targetValue = if (isDesc) 0f else 180f,
                    animationSpec = PixelUpIAMotion.spatialFloatSpring,
                    label = "arrowRotation"
                )
                Icon(
                    imageVector = Icons.Rounded.ArrowDownward,
                    contentDescription = if (isDesc) "Descendente" else "Ascendente",
                    modifier = Modifier.rotate(rotation),
                    tint = contentColor
                )
            }
        },
        onClick = onClick
    )
}

fun sharePhotos(context: Context, photos: List<Photo>) {
    if (photos.isEmpty()) return
    if (photos.size == 1) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = photos.first().mimeType
            putExtra(Intent.EXTRA_STREAM, photos.first().uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Compartir foto"))
    } else {
        val uris = ArrayList<Uri>().apply {
            photos.forEach { add(it.uri) }
        }
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Compartir ${photos.size} fotos"))
    }
}
