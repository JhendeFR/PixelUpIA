package com.jhendefr.pixelupia.ui.vault

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.domain.model.VaultMoveResult
import com.jhendefr.pixelupia.domain.model.VaultPhoto
import com.jhendefr.pixelupia.domain.repository.PrivateVaultRepository
import com.jhendefr.pixelupia.ui.common.ConfirmDeleteDialog
import com.jhendefr.pixelupia.ui.theme.PixelUpIAMotion
import kotlinx.coroutines.launch
import java.io.File

/**
 * Pantalla protegida de Carpeta Privada (Espacio Seguro):
 * - Activa FLAG_SECURE mientras esta abierta (bloquea capturas de pantalla y miniaturas en Recientes).
 * - Permite ver imagenes ocultas, anadir nuevas fotos desde el selector interno,
 *   restaurarlas a la galeria publica, eliminarlas o cambiar el metodo de acceso.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun PrivateVaultScreen(
    vaultRepository: PrivateVaultRepository,
    allGalleryPhotos: List<Photo>,
    onGalleryChanged: () -> Unit,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val vaultPhotos by vaultRepository.vaultPhotos.collectAsStateWithLifecycle()
    val vaultConfig by vaultRepository.config.collectAsStateWithLifecycle()

    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var viewingPhotoIndex by remember { mutableStateOf<Int?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showSecuritySetup by remember { mutableStateOf(false) }
    var showAddPhotosPicker by remember { mutableStateOf(false) }
    var showAllFilesPermissionDialog by remember { mutableStateOf(false) }
    var pendingPhotosForVault by remember { mutableStateOf<List<Photo>>(emptyList()) }
    var pendingStagedIds by remember { mutableStateOf<List<String>>(emptyList()) }

    val isSelectionMode = selectedIds.isNotEmpty()

    // Bloquear capturas de pantalla y vista previa en aplicaciones recientes mientras este abierta
    DisposableEffect(activity) {
        val window = activity?.window
        val hadSecure = ((window?.attributes?.flags ?: 0) and WindowManager.LayoutParams.FLAG_SECURE) != 0
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            if (!hadSecure) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }

    BackHandler(enabled = isSelectionMode) {
        selectedIds = emptySet()
    }

    val deleteConfirmationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val count = pendingStagedIds.size
            pendingStagedIds = emptyList()
            onGalleryChanged()
            scope.launch {
                snackbarHostState.showSnackbar(
                    if (count == 1) "1 imagen movida a Carpeta privada"
                    else "$count imágenes movidas a Carpeta privada"
                )
            }
        } else {
            val toRollback = pendingStagedIds
            pendingStagedIds = emptyList()
            scope.launch {
                vaultRepository.rollbackStagedMove(toRollback)
                snackbarHostState.showSnackbar("Movimiento cancelado")
            }
        }
    }

    if (showDeleteConfirm && selectedIds.isNotEmpty()) {
        ConfirmDeleteDialog(
            count = selectedIds.size,
            onConfirm = {
                val ids = selectedIds
                showDeleteConfirm = false
                selectedIds = emptySet()
                scope.launch {
                    val removed = vaultRepository.deleteVaultPhotos(ids).getOrDefault(0)
                    snackbarHostState.showSnackbar(
                        if (removed == 1) "1 imagen eliminada permanentemente"
                        else "$removed imágenes eliminadas permanentemente"
                    )
                }
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    if (showSecuritySetup) {
        VaultAuthDialog(
            mode = VaultAuthDialogMode.SETUP,
            config = vaultConfig,
            titleOverride = "Cambiar seguridad",
            subtitleOverride = "Actualiza tu PIN, patrón o acceso biométrico",
            onVerifySecret = vaultRepository::verifySecret,
            onConfigureAuth = vaultRepository::configureAuth,
            onAuthenticated = {
                showSecuritySetup = false
                scope.launch { snackbarHostState.showSnackbar("Método de acceso actualizado") }
            },
            onDismiss = { showSecuritySetup = false }
        )
    }

    val allFilesAccessLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        val queued = pendingPhotosForVault
        pendingPhotosForVault = emptyList()
        if (queued.isNotEmpty() && hasAllFilesAccessPermission()) {
            scope.launch {
                when (val res = vaultRepository.movePhotosToVault(queued)) {
                    is VaultMoveResult.Success -> {
                        onGalleryChanged()
                        snackbarHostState.showSnackbar(
                            if (res.movedCount == 1) "1 imagen movida a Carpeta privada"
                            else "${res.movedCount} imágenes movidas a Carpeta privada"
                        )
                    }
                    is VaultMoveResult.Failure -> snackbarHostState.showSnackbar(res.message)
                    else -> Unit
                }
            }
        }
    }

    if (showAllFilesPermissionDialog) {
        PrivateVaultStoragePermissionDialog(
            onGrantPermission = {
                showAllFilesPermissionDialog = false
                allFilesAccessLauncher.launch(buildAllFilesAccessIntent(context))
            },
            onDismiss = {
                showAllFilesPermissionDialog = false
                pendingPhotosForVault = emptyList()
            }
        )
    }

    if (showAddPhotosPicker) {
        VaultPhotoPickerDialog(
            photos = allGalleryPhotos,
            onConfirm = { chosen ->
                showAddPhotosPicker = false
                scope.launch {
                    when (val res = vaultRepository.movePhotosToVault(chosen)) {
                        is VaultMoveResult.Success -> {
                            onGalleryChanged()
                            snackbarHostState.showSnackbar(
                                if (res.movedCount == 1) "1 imagen movida a Carpeta privada"
                                else "${res.movedCount} imágenes movidas a Carpeta privada"
                            )
                        }
                        is VaultMoveResult.RequiresAllFilesAccess -> {
                            pendingPhotosForVault = chosen
                            showAllFilesPermissionDialog = true
                        }
                        is VaultMoveResult.RequiresDeleteConfirmation -> {
                            pendingStagedIds = res.stagedVaultIds
                            deleteConfirmationLauncher.launch(
                                IntentSenderRequest.Builder(res.intentSender).build()
                            )
                        }
                        is VaultMoveResult.Failure -> {
                            snackbarHostState.showSnackbar(res.message)
                        }
                    }
                }
            },
            onDismiss = { showAddPhotosPicker = false }
        )
    }

    val openIndex = viewingPhotoIndex
    if (openIndex != null && vaultPhotos.isNotEmpty()) {
        PrivateVaultPhotoViewerDialog(
            photos = vaultPhotos,
            initialIndex = openIndex.coerceIn(0, vaultPhotos.lastIndex),
            onRestore = { photo ->
                viewingPhotoIndex = null
                scope.launch {
                    val count = vaultRepository.restorePhotosToGallery(listOf(photo)).getOrDefault(0)
                    if (count > 0) {
                        onGalleryChanged()
                        snackbarHostState.showSnackbar("Imagen restaurada en tu galería")
                    }
                }
            },
            onDelete = { photo ->
                viewingPhotoIndex = null
                scope.launch {
                    vaultRepository.deleteVaultPhotos(setOf(photo.id))
                    snackbarHostState.showSnackbar("Imagen eliminada permanentemente")
                }
            },
            onDismiss = { viewingPhotoIndex = null }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            AnimatedContent(
                targetState = isSelectionMode,
                transitionSpec = {
                    fadeIn(PixelUpIAMotion.effectsFloatSpring) togetherWith
                        fadeOut(PixelUpIAMotion.effectsFloatSpring)
                },
                label = "VaultTopBar"
            ) { selecting ->
                if (selecting) {
                    TopAppBar(
                        title = {
                            Text(
                                text = if (selectedIds.size == 1) "1 seleccionada" else "${selectedIds.size} seleccionadas",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = { selectedIds = emptySet() }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cancelar selección")
                            }
                        },
                        actions = {
                            IconButton(onClick = { selectedIds = vaultPhotos.map { it.id }.toSet() }) {
                                Icon(Icons.Rounded.SelectAll, contentDescription = "Seleccionar todo")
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
                                    text = "Carpeta privada",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (vaultPhotos.size == 1) "1 elemento oculto" else "${vaultPhotos.size} elementos ocultos",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = onBackClick) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
                            }
                        },
                        actions = {
                            IconButton(onClick = { showAddPhotosPicker = true }) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Añadir fotos")
                            }
                            IconButton(onClick = { showSecuritySetup = true }) {
                                Icon(Icons.Rounded.Key, contentDescription = "Cambiar seguridad")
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
            if (vaultPhotos.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(64.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(30.dp))
                                }
                            }
                            Text(
                                text = "Tu espacio privado está vacío",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Las imágenes que muevas aquí dejarán de aparecer en todo el teléfono y solo serán accesibles con tu método de bloqueo.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = { showAddPhotosPicker = true },
                                shape = CircleShape
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Añadir fotos", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 96.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(vaultPhotos, key = { it.id }) { item ->
                        val isSelected = item.id in selectedIds
                        val tileScale by animateFloatAsState(
                            targetValue = if (isSelected) 0.87f else 1f,
                            animationSpec = PixelUpIAMotion.spatialFloatSpring,
                            label = "vaultTileScale"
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
                                        if (isSelectionMode) {
                                            selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                                        } else {
                                            viewingPhotoIndex = vaultPhotos.indexOf(item)
                                        }
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        selectedIds = if (isSelected) selectedIds - item.id else selectedIds + item.id
                                    }
                                )
                        ) {
                            AsyncImage(
                                model = File(item.filePath),
                                contentDescription = item.originalName,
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
                                        Icons.Rounded.Check,
                                        contentDescription = "Seleccionada",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isSelectionMode,
                enter = slideInVertically(PixelUpIAMotion.spatialIntOffsetSpring) { it } + fadeIn(),
                exit = slideOutVertically(PixelUpIAMotion.spatialIntOffsetSpring) { it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 22.dp)
                    .navigationBarsPadding()
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                    tonalElevation = 6.dp,
                    shadowElevation = 10.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                val chosen = vaultPhotos.filter { it.id in selectedIds }
                                selectedIds = emptySet()
                                scope.launch {
                                    val restored = vaultRepository.restorePhotosToGallery(chosen).getOrDefault(0)
                                    if (restored > 0) {
                                        onGalleryChanged()
                                        snackbarHostState.showSnackbar(
                                            if (restored == 1) "1 imagen restaurada a la galería"
                                            else "$restored imágenes restauradas a la galería"
                                        )
                                    }
                                }
                            },
                            shape = CircleShape
                        ) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restaurar", fontWeight = FontWeight.SemiBold)
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            IconButton(onClick = { showDeleteConfirm = true }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Eliminar permanentemente")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VaultPhotoPickerDialog(
    photos: List<Photo>,
    onConfirm: (List<Photo>) -> Unit,
    onDismiss: () -> Unit
) {
    var chosenIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = if (chosenIds.isEmpty()) "Elegir fotos para ocultar" else "${chosenIds.size} seleccionadas",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Cancelar")
                        }
                    },
                    actions = {
                        Button(
                            onClick = { onConfirm(photos.filter { it.id in chosenIds }) },
                            enabled = chosenIds.isNotEmpty(),
                            shape = CircleShape,
                            modifier = Modifier.padding(end = 8.dp)
                        ) {
                            Text("Mover (${chosenIds.size})", fontWeight = FontWeight.SemiBold)
                        }
                    }
                )
            }
        ) { paddingValues ->
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(4.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                items(photos, key = { it.id }) { photo ->
                    val isSelected = photo.id in chosenIds
                    Box(
                        modifier = Modifier
                            .padding(2.dp)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .combinedClickable(
                                onClick = {
                                    chosenIds = if (isSelected) chosenIds - photo.id else chosenIds + photo.id
                                }
                            )
                    ) {
                        AsyncImage(
                            model = photo.uri,
                            contentDescription = photo.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrivateVaultPhotoViewerDialog(
    photos: List<VaultPhoto>,
    initialIndex: Int,
    onRestore: (VaultPhoto) -> Unit,
    onDelete: (VaultPhoto) -> Unit,
    onDismiss: () -> Unit
) {
    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { photos.size })
    val current = photos.getOrNull(pagerState.currentPage) ?: photos.first()
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showDeleteConfirm) {
        ConfirmDeleteDialog(
            count = 1,
            onConfirm = {
                showDeleteConfirm = false
                onDelete(current)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                pageSpacing = 12.dp
            ) { page ->
                val item = photos[page]
                AsyncImage(
                    model = File(item.filePath),
                    contentDescription = item.originalName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Cerrar", tint = Color.White)
                }
                Text(
                    text = current.originalName,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.94f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { onRestore(current) },
                        shape = CircleShape
                    ) {
                        Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sacar de privada")
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Eliminar",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}
