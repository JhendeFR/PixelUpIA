package com.jhendefr.pixelupia.ui.viewer

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.domain.usecase.RunSuperResolutionUseCase
import com.jhendefr.pixelupia.domain.usecase.SaveEditedPhotoUseCase
import com.jhendefr.pixelupia.ui.common.AnimatedSuperResolutionIcon
import com.jhendefr.pixelupia.ui.common.ConfirmDeleteDialog
import com.jhendefr.pixelupia.ui.common.FolderPickerDialog
import com.jhendefr.pixelupia.ui.common.SuperResolutionCompareDialog
import com.jhendefr.pixelupia.ui.common.SuperResolutionOptionsSheet
import com.jhendefr.pixelupia.ui.common.SuperResolutionProgressDialog
import com.jhendefr.pixelupia.ui.editor.EditorTool
import com.jhendefr.pixelupia.ui.editor.PhotoEditorScreen
import com.jhendefr.pixelupia.ui.editor.PhotoEditorViewModel
import com.jhendefr.pixelupia.ui.gallery.sharePhotos
import com.jhendefr.pixelupia.ui.theme.PixelUpIAMotion
import com.jhendefr.pixelupia.ui.vault.PrivateVaultStoragePermissionDialog
import com.jhendefr.pixelupia.ui.vault.VaultAuthDialog
import com.jhendefr.pixelupia.ui.vault.VaultAuthDialogMode
import com.jhendefr.pixelupia.ui.vault.buildAllFilesAccessIntent
import com.jhendefr.pixelupia.ui.vault.hasAllFilesAccessPermission
import com.jhendefr.pixelupia.ui.viewer.components.PhotoDetailsBottomSheet
import com.jhendefr.pixelupia.ui.viewer.components.ZoomablePhotoStage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewerScreen(
    viewModel: ViewerViewModel,
    saveEditedPhotoUseCase: SaveEditedPhotoUseCase,
    runSuperResolutionUseCase: RunSuperResolutionUseCase,
    isFromAi: Boolean = false,
    onSearchSuggestion: ((String) -> Unit)? = null,
    onBackClick: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showUI by remember { mutableStateOf(true) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var backdropAlpha by remember { mutableFloatStateOf(1f) }
    var isPagerLocked by remember { mutableStateOf(false) }

    // Retroceso escalonado (editor maneja su propio BackHandler cuando esta abierto)
    BackHandler(enabled = !uiState.isEditorOpen && uiState.showDetailsSheet) {
        viewModel.onEvent(ViewerEvent.DismissDetails)
    }
    BackHandler(enabled = !uiState.isEditorOpen && !uiState.showDetailsSheet && uiState.showSuperResolutionSheet) {
        viewModel.onEvent(ViewerEvent.DismissSuperResolutionSheet)
    }
    BackHandler(enabled = !uiState.isEditorOpen && !uiState.showDetailsSheet && !uiState.showSuperResolutionSheet && uiState.isAiModeActive) {
        viewModel.onEvent(ViewerEvent.CloseAiMode)
    }

    val intentSenderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.onEvent(ViewerEvent.OnIntentSenderCompleted)
        } else {
            viewModel.onEvent(ViewerEvent.OnIntentSenderDismissed)
        }
    }

    val allFilesAccessLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.onEvent(ViewerEvent.OnVaultAllFilesPermissionResult(hasAllFilesAccessPermission()))
    }

    LaunchedEffect(uiState.pendingIntentSender) {
        uiState.pendingIntentSender?.let { sender ->
            intentSenderLauncher.launch(IntentSenderRequest.Builder(sender).build())
        }
    }

    LaunchedEffect(uiState.isPhotoDeleted) {
        if (uiState.isPhotoDeleted) {
            onBackClick()
        }
    }

    LaunchedEffect(uiState.userMessage) {
        uiState.userMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.onEvent(ViewerEvent.ClearUserMessage)
        }
    }

    if (uiState.isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    if (uiState.photos.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No se encontraron fotos",
                color = Color.White,
                style = MaterialTheme.typography.bodyLarge
            )
        }
        return
    }

    val pagerState = rememberPagerState(
        initialPage = uiState.initialIndex.coerceIn(0, (uiState.photos.size - 1).coerceAtLeast(0)),
        pageCount = { uiState.photos.size }
    )

    val currentPhoto = uiState.photos.getOrNull(pagerState.currentPage) ?: uiState.photos.first()

    LaunchedEffect(currentPhoto.id) {
        isPagerLocked = false
        backdropAlpha = 1f
        viewModel.onEvent(ViewerEvent.OnActivePhotoChanged(currentPhoto))
    }

    // Editor de Fotos a pantalla completa
    if (uiState.isEditorOpen) {
        val editorKey = "editor_${currentPhoto.id}_${uiState.editorInitialEnhancedOutput?.enhancedCachePath ?: "orig"}"
        val editorViewModel: PhotoEditorViewModel = viewModel(
            key = editorKey,
            factory = object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return PhotoEditorViewModel(
                        context = context.applicationContext,
                        saveEditedPhotoUseCase = saveEditedPhotoUseCase,
                        runSuperResolutionUseCase = runSuperResolutionUseCase
                    ) as T
                }
            }
        )
        PhotoEditorScreen(
            photo = currentPhoto,
            viewModel = editorViewModel,
            initialTool = uiState.editorInitialTool,
            initialEnhancedOutput = uiState.editorInitialEnhancedOutput,
            onClose = { viewModel.onEvent(ViewerEvent.CloseEditor) },
            onSaved = { msg, overwritten ->
                viewModel.onEvent(ViewerEvent.OnEditorSaved(msg, overwritten))
            }
        )
        return
    }

    // Dialogos M3 de gestion
    if (uiState.showDeleteConfirm) {
        ConfirmDeleteDialog(
            count = 1,
            onConfirm = { viewModel.onEvent(ViewerEvent.ConfirmDelete) },
            onDismiss = { viewModel.onEvent(ViewerEvent.DismissDeleteDialog) }
        )
    }

    if (uiState.showFolderPickerForMove) {
        FolderPickerDialog(
            title = "Mover foto",
            existingFolders = uiState.existingFolders,
            onFolderSelected = { folder -> viewModel.onEvent(ViewerEvent.ConfirmMove(folder)) },
            onDismiss = { viewModel.onEvent(ViewerEvent.DismissMoveDialog) }
        )
    }

    if (uiState.showFolderPickerForCopy) {
        FolderPickerDialog(
            title = "Copiar foto",
            existingFolders = uiState.existingFolders,
            onFolderSelected = { folder -> viewModel.onEvent(ViewerEvent.ConfirmCopy(folder)) },
            onDismiss = { viewModel.onEvent(ViewerEvent.DismissCopyDialog) }
        )
    }

    if (uiState.showVaultSetupDialog) {
        VaultAuthDialog(
            mode = VaultAuthDialogMode.SETUP,
            config = uiState.vaultConfig,
            onVerifySecret = viewModel::verifyVaultSecret,
            onConfigureAuth = { method, secret, bio ->
                viewModel.onEvent(ViewerEvent.ConfigureVaultAndMove(method, secret, bio))
            },
            onAuthenticated = {},
            onDismiss = { viewModel.onEvent(ViewerEvent.DismissVaultSetupDialog) }
        )
    }

    if (uiState.showVaultAllFilesPermissionDialog) {
        PrivateVaultStoragePermissionDialog(
            onGrantPermission = {
                viewModel.onEvent(ViewerEvent.DismissVaultAllFilesPermissionDialog(keepPendingAction = true))
                allFilesAccessLauncher.launch(buildAllFilesAccessIntent(context))
            },
            onDismiss = { viewModel.onEvent(ViewerEvent.DismissVaultAllFilesPermissionDialog(keepPendingAction = false)) }
        )
    }

    // Hoja inferior de Detalles y EXIF (se abre con swipe-up o menu de 3 puntos)
    if (uiState.showDetailsSheet) {
        PhotoDetailsBottomSheet(
            photo = currentPhoto,
            details = uiState.currentPhotoDetails,
            isLoading = uiState.isLoadingDetails,
            onDismiss = { viewModel.onEvent(ViewerEvent.DismissDetails) }
        )
    }

    // Hoja de configuracion de Super-Resolucion (Caso A / Caso B + Estandar / Maxima calidad)
    val srPlan = uiState.superResolutionPlan
    if (uiState.showSuperResolutionSheet && srPlan != null) {
        SuperResolutionOptionsSheet(
            plan = srPlan,
            isFromCrop = false,
            onRunModel = { model, strategy ->
                viewModel.onEvent(
                    ViewerEvent.RunFullImageSuperResolution(
                        photo = currentPhoto,
                        model = model,
                        strategy = strategy
                    )
                )
            },
            onCropDetailInEditor = {
                viewModel.onEvent(ViewerEvent.OpenEditor(initialTool = EditorTool.GEOMETRY))
            },
            onDismiss = { viewModel.onEvent(ViewerEvent.DismissSuperResolutionSheet) }
        )
    }

    // Progreso determinista de inferencia Real-ESRGAN por mosaicos
    if (uiState.isRunningSuperResolution) {
        SuperResolutionProgressDialog(
            model = uiState.activeSrModel,
            progress = uiState.srProgress,
            onCancel = { viewModel.onEvent(ViewerEvent.CancelSuperResolution) }
        )
    }

    // Comparador interactivo Antes / Despues de imagen completa
    val srCompareOutput = uiState.srCompareOutput
    if (srCompareOutput != null) {
        SuperResolutionCompareDialog(
            output = srCompareOutput,
            primaryActionLabel = "Guardar copia",
            onPrimaryAction = { viewModel.onEvent(ViewerEvent.SaveSuperResolutionCopy(currentPhoto)) },
            onDismiss = { viewModel.onEvent(ViewerEvent.DismissSuperResolutionCompare) }
        )
    }

    val photoDateSubtitle = remember(currentPhoto.dateTaken) {
        val fmt = SimpleDateFormat("d MMM yyyy · HH:mm", Locale.forLanguageTag("es-ES"))
        fmt.format(Date(currentPhoto.dateTaken))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = backdropAlpha))
    ) {
        HorizontalPager(
            state = pagerState,
            key = { index -> uiState.photos.getOrNull(index)?.id ?: index },
            modifier = Modifier.fillMaxSize(),
            userScrollEnabled = !isPagerLocked,
            pageSpacing = 16.dp
        ) { page ->
            val photo = uiState.photos.getOrNull(page) ?: return@HorizontalPager
            ZoomablePhotoStage(
                photo = photo,
                reloadVersion = if (photo.id == currentPhoto.id) uiState.imageReloadVersion else 0,
                onTap = { showUI = !showUI },
                onSwipeUp = { viewModel.onEvent(ViewerEvent.OpenDetails(photo)) },
                onSwipeDownDismiss = onBackClick,
                onZoomOrDragActiveChanged = { locked ->
                    if (page == pagerState.currentPage) {
                        isPagerLocked = locked
                    }
                },
                onBackdropAlphaChanged = { alpha ->
                    if (page == pagerState.currentPage) {
                        backdropAlpha = alpha
                    }
                }
            )
        }

        // Top Bar con degradado suave y menu de 3 puntos (Copiar, Mover, Eliminar, Detalles)
        AnimatedVisibility(
            visible = showUI && backdropAlpha > 0.85f,
            enter = fadeIn(PixelUpIAMotion.effectsFloatSpring) +
                slideInVertically(PixelUpIAMotion.spatialIntOffsetSpring) { -it },
            exit = fadeOut(PixelUpIAMotion.effectsFloatSpring) +
                slideOutVertically(PixelUpIAMotion.spatialIntOffsetSpring) { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
            ) {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = currentPhoto.name,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = photoDateSubtitle,
                                color = Color.White.copy(alpha = 0.76f),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Regresar",
                                tint = Color.White
                            )
                        }
                    },
                    actions = {
                        Box {
                            IconButton(
                                onClick = { showMoreMenu = true },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = "Más opciones",
                                    tint = Color.White
                                )
                            }
                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false },
                                shape = RoundedCornerShape(20.dp),
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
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
                                        showMoreMenu = false
                                        viewModel.onEvent(ViewerEvent.RequestCopy(currentPhoto))
                                    }
                                )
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
                                        showMoreMenu = false
                                        viewModel.onEvent(ViewerEvent.RequestMove(currentPhoto))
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
                                        showMoreMenu = false
                                        viewModel.onEvent(ViewerEvent.RequestMoveToVault(currentPhoto))
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Eliminar",
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        viewModel.onEvent(ViewerEvent.RequestDelete(currentPhoto))
                                    }
                                )
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                                DropdownMenuItem(
                                    text = { Text("Detalles", fontWeight = FontWeight.Medium) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Info,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        viewModel.onEvent(ViewerEvent.OpenDetails(currentPhoto))
                                    }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            }
        }

        // Barra inferior flotante M3 Expressive (Favorito, Editar, IA, Compartir) / Modo IA (Super Resolucion)
        AnimatedVisibility(
            visible = showUI && backdropAlpha > 0.85f,
            enter = fadeIn(PixelUpIAMotion.effectsFloatSpring) +
                slideInVertically(PixelUpIAMotion.spatialIntOffsetSpring) { it },
            exit = fadeOut(PixelUpIAMotion.effectsFloatSpring) +
                slideOutVertically(PixelUpIAMotion.spatialIntOffsetSpring) { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp, start = 16.dp, end = 16.dp)
                .navigationBarsPadding()
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                tonalElevation = 6.dp,
                shadowElevation = 10.dp
            ) {
                AnimatedContent(
                    targetState = uiState.isAiModeActive,
                    transitionSpec = {
                        (fadeIn(PixelUpIAMotion.effectsFloatSpring) +
                            slideInHorizontally(PixelUpIAMotion.spatialIntOffsetSpring) { it / 4 })
                            .togetherWith(
                                fadeOut(PixelUpIAMotion.effectsFloatSpring) +
                                    slideOutHorizontally(PixelUpIAMotion.spatialIntOffsetSpring) { -it / 4 }
                            )
                    },
                    label = "ViewerBottomDockTransition"
                ) { isAiActive ->
                    if (isAiActive) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = { viewModel.onEvent(ViewerEvent.OpenSuperResolutionSheet(currentPhoto)) },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                AnimatedSuperResolutionIcon(sizeDp = 18)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Super Resolución",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            FilledTonalIconButton(
                                onClick = { viewModel.onEvent(ViewerEvent.CloseAiMode) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Cerrar menú IA",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else {
                        // Barra flotante de 5 acciones con IA centrada y animacion sutil
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val isFavorite = uiState.favoritePhotoIds.contains(currentPhoto.id)
                            val favScale by animateFloatAsState(
                                targetValue = if (isFavorite) 1.15f else 1f,
                                animationSpec = PixelUpIAMotion.spatialFloatSpring,
                                label = "ViewerFavScale"
                            )

                            ViewerDockAction(
                                icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                label = "Favorito",
                                iconTint = if (isFavorite) Color(0xFFE91E63) else MaterialTheme.colorScheme.onSurface,
                                iconModifier = Modifier.scale(favScale),
                                onClick = { viewModel.onEvent(ViewerEvent.ToggleFavorite(currentPhoto.id)) }
                            )

                            ViewerDockAction(
                                icon = Icons.Rounded.Tune,
                                label = "Editar",
                                onClick = { viewModel.onEvent(ViewerEvent.OpenEditor()) }
                            )

                            ViewerAnimatedAiAction(
                                onClick = { viewModel.onEvent(ViewerEvent.ToggleAiMode) }
                            )

                            ViewerDockAction(
                                icon = Icons.Outlined.Share,
                                label = "Compartir",
                                onClick = { sharePhotos(context, listOf(currentPhoto)) }
                            )

                            ViewerDockAction(
                                icon = Icons.Rounded.DeleteOutline,
                                label = "Eliminar",
                                iconTint = MaterialTheme.colorScheme.error,
                                labelColor = MaterialTheme.colorScheme.error,
                                onClick = { viewModel.onEvent(ViewerEvent.RequestDelete(currentPhoto)) }
                            )
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 94.dp)
        )
    }
}

@Composable
private fun ViewerDockAction(
    icon: ImageVector,
    label: String,
    iconTint: Color? = null,
    labelColor: Color? = null,
    iconModifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val contentColor = MaterialTheme.colorScheme.onSurface

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint ?: contentColor,
                modifier = iconModifier.size(21.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = labelColor ?: contentColor,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

/**
 * Accion central de IA sin contorno fijo (para no parecer presionada) con una animacion
 * ligera de pulso, inclinacion suave y brillo de color para destacar con elegancia M3.
 */
@Composable
private fun ViewerAnimatedAiAction(
    onClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "AiSparkleTransition")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "AiPulseScale"
    )
    val tiltDegrees by infiniteTransition.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "AiTiltDegrees"
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "AiGlowAlpha"
    )
    val sparkleTint by infiniteTransition.animateColor(
        initialValue = MaterialTheme.colorScheme.primary,
        targetValue = MaterialTheme.colorScheme.tertiary,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "AiSparkleColor"
    )

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .scale(pulseScale)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    sparkleTint.copy(alpha = glowAlpha),
                                    Color.Transparent
                                )
                            ),
                            shape = CircleShape
                        )
                )
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "IA",
                    tint = sparkleTint,
                    modifier = Modifier
                        .size(22.dp)
                        .scale(pulseScale)
                        .rotate(tiltDegrees)
                )
            }
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = "IA",
                style = MaterialTheme.typography.labelSmall,
                color = sparkleTint,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

