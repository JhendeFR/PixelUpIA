package com.jhendefr.pixelupia.ui.gallery

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.ui.common.ConfirmDeleteDialog
import com.jhendefr.pixelupia.ui.common.FolderPickerDialog
import com.jhendefr.pixelupia.ui.theme.PixelUpIAMotion
import com.jhendefr.pixelupia.ui.vault.PrivateVaultStoragePermissionDialog
import com.jhendefr.pixelupia.ui.vault.VaultAuthDialog
import com.jhendefr.pixelupia.ui.vault.VaultAuthDialogMode
import com.jhendefr.pixelupia.ui.vault.buildAllFilesAccessIntent
import com.jhendefr.pixelupia.ui.vault.hasAllFilesAccessPermission

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumDetailScreen(
    viewModel: AlbumDetailViewModel,
    onBackClick: () -> Unit,
    onPhotoClick: (Photo) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showBatchMoreMenu by remember { mutableStateOf(false) }
    var hasResumedOnce by remember { mutableStateOf(false) }

    // Refrescar fotos al volver desde el visor individual (tras borrar, mover o editar)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (hasResumedOnce) {
                    viewModel.onEvent(AlbumDetailEvent.Refresh)
                } else {
                    hasResumedOnce = true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = uiState.isSelectionMode) {
        viewModel.onEvent(AlbumDetailEvent.ClearSelection)
    }

    val intentSenderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.onEvent(AlbumDetailEvent.OnIntentSenderCompleted)
        } else {
            viewModel.onEvent(AlbumDetailEvent.OnIntentSenderDismissed)
        }
    }

    val allFilesAccessLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.onEvent(AlbumDetailEvent.OnVaultAllFilesPermissionResult(hasAllFilesAccessPermission()))
    }

    LaunchedEffect(uiState.pendingIntentSender) {
        uiState.pendingIntentSender?.let { sender ->
            intentSenderLauncher.launch(
                IntentSenderRequest.Builder(sender).build()
            )
        }
    }

    LaunchedEffect(uiState.userMessage) {
        uiState.userMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.onEvent(AlbumDetailEvent.ClearUserMessage)
        }
    }

    if (uiState.showDeleteConfirm) {
        ConfirmDeleteDialog(
            count = uiState.selectedPhotoIds.size,
            onConfirm = { viewModel.onEvent(AlbumDetailEvent.ConfirmDeleteSelected) },
            onDismiss = { viewModel.onEvent(AlbumDetailEvent.DismissDeleteDialog) }
        )
    }

    if (uiState.showFolderPickerForMove) {
        FolderPickerDialog(
            title = "Mover ${uiState.selectedPhotoIds.size} fotos",
            existingFolders = uiState.existingFolders,
            onFolderSelected = { folder -> viewModel.onEvent(AlbumDetailEvent.ConfirmMoveSelected(folder)) },
            onDismiss = { viewModel.onEvent(AlbumDetailEvent.DismissMoveDialog) }
        )
    }

    if (uiState.showFolderPickerForCopy) {
        FolderPickerDialog(
            title = "Copiar ${uiState.selectedPhotoIds.size} fotos",
            existingFolders = uiState.existingFolders,
            onFolderSelected = { folder -> viewModel.onEvent(AlbumDetailEvent.ConfirmCopySelected(folder)) },
            onDismiss = { viewModel.onEvent(AlbumDetailEvent.DismissCopyDialog) }
        )
    }

    if (uiState.showVaultSetupDialog) {
        VaultAuthDialog(
            mode = VaultAuthDialogMode.SETUP,
            config = uiState.vaultConfig,
            onVerifySecret = viewModel::verifyVaultSecret,
            onConfigureAuth = { method, secret, bio ->
                viewModel.onEvent(AlbumDetailEvent.ConfigureVaultAndMove(method, secret, bio))
            },
            onAuthenticated = {},
            onDismiss = { viewModel.onEvent(AlbumDetailEvent.DismissVaultSetupDialog) }
        )
    }

    if (uiState.showVaultAllFilesPermissionDialog) {
        PrivateVaultStoragePermissionDialog(
            onGrantPermission = {
                viewModel.onEvent(AlbumDetailEvent.DismissVaultAllFilesPermissionDialog)
                allFilesAccessLauncher.launch(buildAllFilesAccessIntent(context))
            },
            onDismiss = { viewModel.onEvent(AlbumDetailEvent.DismissVaultAllFilesPermissionDialog) }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AnimatedContent(
                targetState = uiState.isSelectionMode,
                transitionSpec = {
                    (fadeIn(animationSpec = PixelUpIAMotion.effectsFloatSpring) +
                            slideInVertically(animationSpec = PixelUpIAMotion.spatialIntOffsetSpring) { -it / 2 })
                        .togetherWith(
                            fadeOut(animationSpec = PixelUpIAMotion.effectsFloatSpring) +
                                    slideOutVertically(animationSpec = PixelUpIAMotion.spatialIntOffsetSpring) { -it / 2 }
                        )
                },
                label = "AlbumTopBarAnimation"
            ) { isSelection ->
                if (isSelection) {
                    TopAppBar(
                        title = {
                            Text(
                                text = if (uiState.selectedPhotoIds.size == 1) "1 seleccionada" else "${uiState.selectedPhotoIds.size} seleccionadas",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { viewModel.onEvent(AlbumDetailEvent.ClearSelection) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Cancelar selección")
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { viewModel.onEvent(AlbumDetailEvent.SelectAll) },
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
                            Column {
                                Text(
                                    text = uiState.albumName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!uiState.isLoading) {
                                    Text(
                                        text = if (uiState.photos.size == 1) "1 foto" else "${uiState.photos.size} fotos",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = onBackClick,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Volver"
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                        )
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
            if (uiState.isLoading) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(48.dp)
                        .align(Alignment.Center)
                )
            } else if (uiState.errorMessage != null) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .padding(24.dp)
                        .align(Alignment.Center)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = uiState.errorMessage ?: "Error",
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = { viewModel.onEvent(AlbumDetailEvent.Refresh) }) {
                            Text("Reintentar")
                        }
                    }
                }
            } else {
                PhotoGrid(
                    photos = uiState.photos,
                    selectedIds = uiState.selectedPhotoIds,
                    isSelectionMode = uiState.isSelectionMode,
                    onPhotoClick = onPhotoClick,
                    onToggleSelection = { viewModel.onEvent(AlbumDetailEvent.TogglePhotoSelection(it)) }
                )
            }

            // Barra flotante M3 de acciones por lote (Compartir, Carpeta privada, Eliminar, Mas)
            AnimatedVisibility(
                visible = uiState.isSelectionMode,
                enter = slideInVertically(animationSpec = PixelUpIAMotion.spatialIntOffsetSpring) { it } +
                        fadeIn(animationSpec = PixelUpIAMotion.effectsFloatSpring),
                exit = slideOutVertically(animationSpec = PixelUpIAMotion.spatialIntOffsetSpring) { it } +
                        fadeOut(animationSpec = PixelUpIAMotion.effectsFloatSpring),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 22.dp)
                    .navigationBarsPadding()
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
                        IconButton(
                            onClick = { sharePhotos(context, uiState.selectedPhotos) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                Icons.Outlined.Share,
                                contentDescription = "Compartir",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = { viewModel.onEvent(AlbumDetailEvent.RequestMoveSelectedToVault) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = "Mover a carpeta segura",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { viewModel.onEvent(AlbumDetailEvent.RequestDeleteSelected) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                Icons.Outlined.Delete,
                                contentDescription = "Eliminar",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { showBatchMoreMenu = true },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    Icons.Rounded.MoreVert,
                                    contentDescription = "Más opciones",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            DropdownMenu(
                                expanded = showBatchMoreMenu,
                                onDismissRequest = { showBatchMoreMenu = false },
                                shape = RoundedCornerShape(20.dp),
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Mover a álbum", fontWeight = FontWeight.Medium) },
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null)
                                    },
                                    onClick = {
                                        showBatchMoreMenu = false
                                        viewModel.onEvent(AlbumDetailEvent.RequestMoveSelected)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Copiar a álbum", fontWeight = FontWeight.Medium) },
                                    leadingIcon = {
                                        Icon(Icons.Rounded.FileCopy, contentDescription = null)
                                    },
                                    onClick = {
                                        showBatchMoreMenu = false
                                        viewModel.onEvent(AlbumDetailEvent.RequestCopySelected)
                                    }
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                                DropdownMenuItem(
                                    text = { Text("Mover a carpeta segura", fontWeight = FontWeight.Medium) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    onClick = {
                                        showBatchMoreMenu = false
                                        viewModel.onEvent(AlbumDetailEvent.RequestMoveSelectedToVault)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
