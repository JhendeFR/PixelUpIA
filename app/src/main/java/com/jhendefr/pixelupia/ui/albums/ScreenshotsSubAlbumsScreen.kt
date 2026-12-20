package com.jhendefr.pixelupia.ui.albums

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.jhendefr.pixelupia.domain.model.AlbumSortOrder
import com.jhendefr.pixelupia.domain.model.AlbumViewMode
import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.domain.model.ScreenshotSubAlbum
import com.jhendefr.pixelupia.domain.model.ScreenshotSubAlbumsOrganizationState
import com.jhendefr.pixelupia.ui.theme.PixelUpIAMotion
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Pantalla del album virtual "Capturas de pantalla":
 * - HorizontalPager para deslizar izquierda/derecha entre "Por aplicacion" (icono Android) y "Todas" (icono Captura).
 * - Selector de 5 modos de vista (2/3/4 columnas, lista vertical, lista horizontal estilo Windows).
 * - Menu superior de 3 puntos: Sub-albumes ocultos y Ordenamiento.
 * - Pulsacion larga en sub-albumes: Renombrar (sin afectar clasificacion automatica), Fijar (solo en sub-albumes, FIFO) y Ocultar.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ScreenshotsSubAlbumsScreen(
    visibleSubAlbums: List<ScreenshotSubAlbum>,
    hiddenSubAlbums: List<ScreenshotSubAlbum>,
    allScreenshots: List<Photo>,
    organization: ScreenshotSubAlbumsOrganizationState,
    onCycleViewMode: () -> Unit,
    onChangeSortOrder: (AlbumSortOrder) -> Unit,
    onTogglePinSubAlbums: (Set<String>, Boolean) -> Unit,
    onHideSubAlbums: (Set<String>) -> Unit,
    onUnhideSubAlbum: (String) -> Unit,
    onRenameSubAlbum: (canonicalAppKey: String, newDisplayName: String) -> Unit,
    onSubAlbumClick: (ScreenshotSubAlbum) -> Unit,
    onPhotoClick: (Photo) -> Unit,
    onBackClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })

    var showOptionsMenu by remember { mutableStateOf(false) }
    var showHiddenSheet by remember { mutableStateOf(false) }
    var selectedAppKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var renameTargetSubAlbum by remember { mutableStateOf<ScreenshotSubAlbum?>(null) }

    val isSelectionMode = selectedAppKeys.isNotEmpty()

    BackHandler(enabled = isSelectionMode) {
        selectedAppKeys = emptySet()
    }

    if (showHiddenSheet) {
        HiddenScreenshotSubAlbumsSheet(
            hiddenSubAlbums = hiddenSubAlbums,
            onOpenSubAlbum = { sub ->
                showHiddenSheet = false
                onSubAlbumClick(sub)
            },
            onUnhide = onUnhideSubAlbum,
            onDismiss = { showHiddenSheet = false }
        )
    }

    val renameTarget = renameTargetSubAlbum
    if (renameTarget != null) {
        RenameAlbumOrGroupDialog(
            title = "Renombrar sub-álbum",
            initialName = renameTarget.displayName,
            supportingHint = "Solo cambia el nombre visible. Las nuevas capturas de ${renameTarget.appName} seguirán agrupándose aquí automáticamente.",
            onConfirm = { newName ->
                onRenameSubAlbum(renameTarget.appName, newName)
                renameTargetSubAlbum = null
                selectedAppKeys = emptySet()
            },
            onDismiss = { renameTargetSubAlbum = null }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        topBar = {
            AnimatedContent(
                targetState = isSelectionMode,
                transitionSpec = {
                    fadeIn(PixelUpIAMotion.effectsFloatSpring) togetherWith
                        fadeOut(PixelUpIAMotion.effectsFloatSpring)
                },
                label = "ScreenshotsTopBar"
            ) { selecting ->
                if (selecting) {
                    TopAppBar(
                        title = {
                            Text(
                                text = if (selectedAppKeys.size == 1) "1 sub-álbum" else "${selectedAppKeys.size} sub-álbumes",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = { selectedAppKeys = emptySet() }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cancelar selección")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            titleContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            navigationIconContentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    )
                } else {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = "Capturas de pantalla",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${visibleSubAlbums.size} sub-álbumes · ${allScreenshots.size} capturas",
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
                            if (pagerState.currentPage == 0) {
                                AlbumViewModeCycleButton(
                                    viewMode = organization.viewMode,
                                    onCycle = onCycleViewMode
                                )
                            }
                            Box {
                                IconButton(
                                    onClick = { showOptionsMenu = true },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = "Opciones de sub-álbumes")
                                }
                                ScreenshotSubAlbumsOptionsMenu(
                                    expanded = showOptionsMenu,
                                    currentSortOrder = organization.sortOrder,
                                    hiddenCount = hiddenSubAlbums.size,
                                    onDismiss = { showOptionsMenu = false },
                                    onOpenHidden = { showHiddenSheet = true },
                                    onSortChange = onChangeSortOrder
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
            if (allScreenshots.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(28.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Screenshot,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Text(
                            text = "No se encontraron capturas de pantalla",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Cuando tomes capturas en tu dispositivo se organizarán automáticamente por aplicación.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Chips sincronizados con HorizontalPager (deslizar izquierda/derecha)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = pagerState.currentPage == 0,
                            onClick = {
                                selectedAppKeys = emptySet()
                                scope.launch { pagerState.animateScrollToPage(0) }
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Android, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            label = { Text("Por aplicación (${visibleSubAlbums.size})") }
                        )
                        FilterChip(
                            selected = pagerState.currentPage == 1,
                            onClick = {
                                selectedAppKeys = emptySet()
                                scope.launch { pagerState.animateScrollToPage(1) }
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Screenshot, contentDescription = null, modifier = Modifier.size(18.dp))
                            },
                            label = { Text("Todas (${allScreenshots.size})") }
                        )
                    }

                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = !isSelectionMode,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) { page ->
                        if (page == 0) {
                            if (visibleSubAlbums.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "No hay sub-álbumes visibles",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                ScreenshotSubAlbumsView(
                                    subAlbums = visibleSubAlbums,
                                    viewMode = organization.viewMode,
                                    selectedAppKeys = selectedAppKeys,
                                    isSelectionMode = isSelectionMode,
                                    onSubAlbumClick = { sub ->
                                        if (isSelectionMode) {
                                            selectedAppKeys = if (sub.appName in selectedAppKeys) {
                                                selectedAppKeys - sub.appName
                                            } else {
                                                selectedAppKeys + sub.appName
                                            }
                                        } else {
                                            onSubAlbumClick(sub)
                                        }
                                    },
                                    onSubAlbumLongClick = { sub ->
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        selectedAppKeys = if (sub.appName in selectedAppKeys) {
                                            selectedAppKeys - sub.appName
                                        } else {
                                            selectedAppKeys + sub.appName
                                        }
                                    }
                                )
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                contentPadding = PaddingValues(4.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(allScreenshots, key = { it.id }) { photo ->
                                    Box(
                                        modifier = Modifier
                                            .padding(2.dp)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                            .clickable(role = Role.Image) { onPhotoClick(photo) }
                                    ) {
                                        AsyncImage(
                                            model = photo.uri,
                                            contentDescription = photo.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Pildora flotante inferior de acciones para sub-albumes seleccionados
            AnimatedVisibility(
                visible = isSelectionMode,
                enter = slideInVertically(PixelUpIAMotion.spatialIntOffsetSpring) { it } + fadeIn(),
                exit = slideOutVertically(PixelUpIAMotion.spatialIntOffsetSpring) { it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 22.dp)
                    .navigationBarsPadding()
            ) {
                val allPinned = selectedAppKeys.isNotEmpty() && selectedAppKeys.all { it in organization.pinnedAppKeys }
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.97f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                    tonalElevation = 6.dp,
                    shadowElevation = 10.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (selectedAppKeys.size == 1) {
                            val singleKey = selectedAppKeys.first()
                            val singleSub = visibleSubAlbums.firstOrNull { it.appName == singleKey }
                            SubAlbumPillAction(
                                icon = Icons.Rounded.DriveFileRenameOutline,
                                label = "Renombrar",
                                highlighted = true,
                                onClick = {
                                    if (singleSub != null) renameTargetSubAlbum = singleSub
                                }
                            )
                        }
                        SubAlbumPillAction(
                            icon = Icons.Rounded.PushPin,
                            label = if (allPinned) "Desfijar" else "Fijar",
                            highlighted = selectedAppKeys.size > 1,
                            onClick = {
                                onTogglePinSubAlbums(selectedAppKeys, !allPinned)
                                selectedAppKeys = emptySet()
                            }
                        )
                        SubAlbumPillAction(
                            icon = Icons.Rounded.VisibilityOff,
                            label = "Ocultar",
                            onClick = {
                                onHideSubAlbums(selectedAppKeys)
                                selectedAppKeys = emptySet()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScreenshotSubAlbumsView(
    subAlbums: List<ScreenshotSubAlbum>,
    viewMode: AlbumViewMode,
    selectedAppKeys: Set<String>,
    isSelectionMode: Boolean,
    onSubAlbumClick: (ScreenshotSubAlbum) -> Unit,
    onSubAlbumLongClick: (ScreenshotSubAlbum) -> Unit
) {
    AnimatedContent(
        targetState = viewMode,
        transitionSpec = {
            fadeIn(PixelUpIAMotion.effectsFloatSpring) togetherWith
                fadeOut(PixelUpIAMotion.effectsFloatSpring)
        },
        label = "ScreenshotSubAlbumViewMode"
    ) { mode ->
        when (mode) {
            AlbumViewMode.GRID_2, AlbumViewMode.GRID_3, AlbumViewMode.GRID_4 -> {
                val cols = when (mode) {
                    AlbumViewMode.GRID_2 -> 2
                    AlbumViewMode.GRID_3 -> 3
                    else -> 4
                }
                val compact = cols >= 3
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(subAlbums, key = { it.appName }) { subAlbum ->
                        ScreenshotSubAlbumGridCard(
                            subAlbum = subAlbum,
                            compact = compact,
                            ultraCompact = cols == 4,
                            isSelected = subAlbum.appName in selectedAppKeys,
                            isSelectionMode = isSelectionMode,
                            onClick = { onSubAlbumClick(subAlbum) },
                            onLongClick = { onSubAlbumLongClick(subAlbum) }
                        )
                    }
                }
            }

            AlbumViewMode.LIST_VERTICAL -> {
                LazyColumn(
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(subAlbums, key = { it.appName }) { subAlbum ->
                        ScreenshotSubAlbumListRow(
                            subAlbum = subAlbum,
                            isSelected = subAlbum.appName in selectedAppKeys,
                            isSelectionMode = isSelectionMode,
                            onClick = { onSubAlbumClick(subAlbum) },
                            onLongClick = { onSubAlbumLongClick(subAlbum) }
                        )
                    }
                }
            }

            AlbumViewMode.LIST_HORIZONTAL -> {
                // Vista de carpetas estilo Windows 11 para sub-albumes de capturas
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 96.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(subAlbums, key = { it.appName }) { subAlbum ->
                        WindowsFolderCard(
                            title = subAlbum.displayName,
                            subtitle = if (subAlbum.photoCount == 1) "1 captura" else "${subAlbum.photoCount} capturas",
                            coverUris = listOf(subAlbum.coverUri),
                            isGroup = false,
                            isPinned = subAlbum.isPinned,
                            isSelected = subAlbum.appName in selectedAppKeys,
                            isSelectionMode = isSelectionMode,
                            onClick = { onSubAlbumClick(subAlbum) },
                            onLongClick = { onSubAlbumLongClick(subAlbum) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ScreenshotSubAlbumGridCard(
    subAlbum: ScreenshotSubAlbum,
    compact: Boolean,
    ultraCompact: Boolean,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 0.94f else 1f,
        animationSpec = PixelUpIAMotion.spatialFloatSpring,
        label = "ssCardScale"
    )
    val corner = if (ultraCompact) 12.dp else if (compact) 14.dp else 18.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(corner))
            .semantics { selected = isSelected }
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(corner))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .then(
                    when {
                        isSelected -> Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(corner))
                        subAlbum.isPinned -> Modifier.border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.85f), RoundedCornerShape(corner))
                        else -> Modifier
                    }
                )
        ) {
            if (subAlbum.photos.size >= 4 && !ultraCompact) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        AsyncImage(model = subAlbum.photos[0].uri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxSize())
                        AsyncImage(model = subAlbum.photos[1].uri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxSize())
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        AsyncImage(model = subAlbum.photos[2].uri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxSize())
                        AsyncImage(model = subAlbum.photos[3].uri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.weight(1f).fillMaxSize())
                    }
                }
            } else {
                AsyncImage(
                    model = subAlbum.coverUri,
                    contentDescription = subAlbum.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                )
            }

            if (isSelectionMode) {
                SubAlbumCheckDot(
                    isSelected = isSelected,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(if (ultraCompact) 4.dp else 7.dp)
                )
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(if (ultraCompact) 4.dp else 7.dp)
            ) {
                Text(
                    text = "${subAlbum.photoCount}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = if (ultraCompact) 5.dp else 7.dp, vertical = 2.dp)
                )
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = if (ultraCompact) 4.dp else 6.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = subAlbum.displayName,
                style = if (ultraCompact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall,
                fontWeight = if (subAlbum.isPinned) FontWeight.Bold else FontWeight.SemiBold,
                color = if (subAlbum.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!ultraCompact) {
                Text(
                    text = formatBytesHuman(subAlbum.totalSize),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ScreenshotSubAlbumListRow(
    subAlbum: ScreenshotSubAlbum,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    compactHorizontal: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        border = when {
            isSelected -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
            subAlbum.isPinned -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.72f))
            else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
        },
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .semantics { selected = isSelected }
            .combinedClickable(
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = if (compactHorizontal) 8.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = subAlbum.coverUri,
                contentDescription = subAlbum.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(if (compactHorizontal) 48.dp else 58.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = subAlbum.displayName,
                    style = if (compactHorizontal) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    fontWeight = if (subAlbum.isPinned) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (subAlbum.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${subAlbum.photoCount} capturas · ${formatBytesHuman(subAlbum.totalSize)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isSelectionMode) {
                Spacer(modifier = Modifier.width(6.dp))
                SubAlbumCheckDot(isSelected = isSelected)
            } else if (!compactHorizontal) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ScreenshotSubAlbumsOptionsMenu(
    expanded: Boolean,
    currentSortOrder: AlbumSortOrder,
    hiddenCount: Int,
    onDismiss: () -> Unit,
    onOpenHidden: () -> Unit,
    onSortChange: (AlbumSortOrder) -> Unit
) {
    val haptic = LocalHapticFeedback.current

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.widthIn(min = 276.dp, max = 312.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp)
                .clip(RoundedCornerShape(14.dp))
                .minimumInteractiveComponentSize()
                .clickable(role = Role.Button) {
                    onDismiss()
                    onOpenHidden()
                }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Sub-álbumes ocultos",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            if (hiddenCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    Text(
                        text = "$hiddenCount",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 6.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )

        Text(
            text = "Ordenar sub-álbumes por",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )

        SubAlbumSortRow(
            label = "Última captura",
            subtitle = when (currentSortOrder) {
                AlbumSortOrder.LAST_PHOTO_DESC -> "Más recientes primero"
                AlbumSortOrder.LAST_PHOTO_ASC -> "Más antiguas primero"
                else -> "Fecha de última captura"
            },
            icon = Icons.Rounded.CalendarMonth,
            isSelected = currentSortOrder == AlbumSortOrder.LAST_PHOTO_DESC || currentSortOrder == AlbumSortOrder.LAST_PHOTO_ASC,
            isDesc = currentSortOrder == AlbumSortOrder.LAST_PHOTO_DESC,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSortChange(
                    if (currentSortOrder == AlbumSortOrder.LAST_PHOTO_DESC) AlbumSortOrder.LAST_PHOTO_ASC
                    else AlbumSortOrder.LAST_PHOTO_DESC
                )
            }
        )

        SubAlbumSortRow(
            label = "Nombre",
            subtitle = when (currentSortOrder) {
                AlbumSortOrder.NAME_ASC -> "A → Z"
                AlbumSortOrder.NAME_DESC -> "Z → A"
                else -> "Orden alfabético"
            },
            icon = Icons.Rounded.SortByAlpha,
            isSelected = currentSortOrder == AlbumSortOrder.NAME_ASC || currentSortOrder == AlbumSortOrder.NAME_DESC,
            isDesc = currentSortOrder == AlbumSortOrder.NAME_DESC,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSortChange(
                    if (currentSortOrder == AlbumSortOrder.NAME_ASC) AlbumSortOrder.NAME_DESC
                    else AlbumSortOrder.NAME_ASC
                )
            }
        )

        SubAlbumSortRow(
            label = "Cantidad",
            subtitle = when (currentSortOrder) {
                AlbumSortOrder.COUNT_DESC -> "Más capturas primero"
                AlbumSortOrder.COUNT_ASC -> "Menos capturas primero"
                else -> "Cantidad de elementos"
            },
            icon = Icons.Rounded.FilterNone,
            isSelected = currentSortOrder == AlbumSortOrder.COUNT_DESC || currentSortOrder == AlbumSortOrder.COUNT_ASC,
            isDesc = currentSortOrder == AlbumSortOrder.COUNT_DESC,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSortChange(
                    if (currentSortOrder == AlbumSortOrder.COUNT_DESC) AlbumSortOrder.COUNT_ASC
                    else AlbumSortOrder.COUNT_DESC
                )
            }
        )

        SubAlbumSortRow(
            label = "Peso total",
            subtitle = when (currentSortOrder) {
                AlbumSortOrder.SIZE_DESC -> "Mayor a menor"
                AlbumSortOrder.SIZE_ASC -> "Menor a mayor"
                else -> "Espacio ocupado"
            },
            icon = Icons.Rounded.DataUsage,
            isSelected = currentSortOrder == AlbumSortOrder.SIZE_DESC || currentSortOrder == AlbumSortOrder.SIZE_ASC,
            isDesc = currentSortOrder == AlbumSortOrder.SIZE_DESC,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSortChange(
                    if (currentSortOrder == AlbumSortOrder.SIZE_DESC) AlbumSortOrder.SIZE_ASC
                    else AlbumSortOrder.SIZE_DESC
                )
            }
        )

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun SubAlbumSortRow(
    label: String,
    subtitle: String,
    icon: ImageVector,
    isSelected: Boolean,
    isDesc: Boolean,
    onClick: () -> Unit
) {
    val bg by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f) else Color.Transparent,
        animationSpec = PixelUpIAMotion.effectsColorSpring,
        label = "ssSortBg"
    )
    val iconBg by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
        animationSpec = PixelUpIAMotion.effectsColorSpring,
        label = "ssSortIconBg"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = PixelUpIAMotion.effectsColorSpring,
        label = "ssSortIconTint"
    )
    val arrowRot by animateFloatAsState(
        targetValue = if (isDesc) 0f else 180f,
        animationSpec = PixelUpIAMotion.spatialFloatSpring,
        label = "ssSortArrow"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .minimumInteractiveComponentSize()
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = iconBg,
            contentColor = iconTint,
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        AnimatedVisibility(
            visible = isSelected,
            enter = fadeIn() + scaleIn(initialScale = 0.7f),
            exit = fadeOut() + scaleOut(targetScale = 0.7f)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = null,
                        modifier = Modifier
                            .size(16.dp)
                            .graphicsLayer { rotationZ = arrowRot }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HiddenScreenshotSubAlbumsSheet(
    hiddenSubAlbums: List<ScreenshotSubAlbum>,
    onOpenSubAlbum: (ScreenshotSubAlbum) -> Unit,
    onUnhide: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Sub-álbumes ocultos",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
            if (hiddenSubAlbums.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No tienes sub-álbumes de capturas ocultos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                ) {
                    items(hiddenSubAlbums, key = { it.appName }) { sub ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onOpenSubAlbum(sub) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = sub.coverUri,
                                    contentDescription = sub.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sub.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${sub.photoCount} capturas · ${formatBytesHuman(sub.totalSize)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                FilledTonalButton(
                                    onClick = { onUnhide(sub.appName) },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Mostrar", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun SubAlbumCheckDot(
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    if (isSelected) {
        Box(
            modifier = modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .border(1.5.dp, MaterialTheme.colorScheme.surfaceContainerLowest, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
        }
    } else {
        Box(
            modifier = modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.28f))
                .border(1.5.dp, Color.White.copy(alpha = 0.9f), CircleShape)
        )
    }
}

@Composable
private fun SubAlbumPillAction(
    icon: ImageVector,
    label: String,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        contentColor = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

fun formatBytesHuman(bytes: Long): String {
    val safe = bytes.coerceAtLeast(0L)
    val kb = 1024.0
    val mb = kb * 1024.0
    val gb = mb * 1024.0
    return when {
        safe >= gb -> String.format(Locale.US, "%.2f GB", safe / gb)
        safe >= mb -> String.format(Locale.US, "%.1f MB", safe / mb)
        safe >= kb -> String.format(Locale.US, "%.0f KB", safe / kb)
        else -> "$safe B"
    }
}
