package com.jhendefr.pixelupia.ui.albums

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Screenshot
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.jhendefr.pixelupia.domain.model.Album
import com.jhendefr.pixelupia.domain.model.AlbumDisplayItem
import com.jhendefr.pixelupia.domain.model.AlbumSortOrder
import com.jhendefr.pixelupia.domain.model.AlbumViewMode
import com.jhendefr.pixelupia.ui.theme.PixelUpIAMotion
import kotlinx.coroutines.launch
import kotlin.math.exp
import kotlin.math.roundToInt

/**
 * Contenido principal de la pestana Albumes (Material Design 3):
 * - Bloque superior colapsable (enter-always): desaparece al bajar y reaparece al subir.
 * - Gesto elastico y fluido hacia abajo en el tope superior para abrir Carpeta Privada (sin saltos de layout).
 * - 5 modos de vista: 2 cols, 3 cols, 4 cols, Lista vertical y Lista horizontal estilo Windows.
 */
@Composable
fun AlbumsTabContent(
    items: List<AlbumDisplayItem>,
    viewMode: AlbumViewMode,
    sortOrder: AlbumSortOrder,
    favoriteCount: Int,
    screenshotSubAlbumCount: Int,
    screenshotTotalCount: Int,
    faceClusterCount: Int,
    selectedAlbumNames: Set<String>,
    selectedGroupId: String?,
    onOpenFavorites: () -> Unit,
    onOpenScreenshots: () -> Unit,
    onOpenPeopleAndPets: () -> Unit,
    onOpenPrivateVault: () -> Unit,
    onAlbumClick: (Album) -> Unit,
    onGroupClick: (AlbumDisplayItem.GroupItem) -> Unit,
    onToggleAlbumSelection: (String) -> Unit,
    onSelectGroup: (String?) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val isSelectionMode = selectedAlbumNames.isNotEmpty() || selectedGroupId != null

    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()

    // Estado del bloque superior colapsable (enter-always, igual que el TopAppBar principal)
    var headerHeightPx by remember { mutableFloatStateOf(0f) }
    var headerOffsetPx by remember { mutableFloatStateOf(0f) }

    // Estado del gesto elastico suave para abrir Carpeta Privada
    val triggerVisualPx = with(density) { 78.dp.toPx() }
    val maxVisualPullPx = with(density) { 112.dp.toPx() }
    var rawPullAccumPx by remember { mutableFloatStateOf(0f) }
    val visualPullAnim = remember { Animatable(0f) }
    var hapticFired by remember { mutableStateOf(false) }

    fun rubberBand(rawPx: Float): Float {
        if (rawPx <= 0f) return 0f
        // Curva exponencial suave: reactiva al principio, amortiguacion elastica progresiva
        val normalized = (rawPx / (maxVisualPullPx * 2.1f)).coerceAtLeast(0f)
        return maxVisualPullPx * (1f - exp(-normalized))
    }

    fun releaseVaultPull() {
        val shouldOpen = visualPullAnim.value >= triggerVisualPx && !isSelectionMode
        rawPullAccumPx = 0f
        hapticFired = false
        scope.launch {
            visualPullAnim.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        if (shouldOpen) {
            onOpenPrivateVault()
        }
    }

    LaunchedEffect(viewMode, isSelectionMode) {
        headerOffsetPx = 0f
        rawPullAccumPx = 0f
        hapticFired = false
        visualPullAnim.snapTo(0f)
    }

    val nestedScrollConnection = remember(viewMode, isSelectionMode, triggerVisualPx, maxVisualPullPx) {
        object : NestedScrollConnection {
            private fun isAtTop(): Boolean = when (viewMode) {
                AlbumViewMode.LIST_VERTICAL ->
                    listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                else ->
                    gridState.firstVisibleItemIndex == 0 && gridState.firstVisibleItemScrollOffset == 0
            }

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (isSelectionMode) return Offset.Zero

                // 1. Si estamos tirando para abrir Carpeta Privada y el usuario empuja hacia arriba, recoger suavemente
                if (rawPullAccumPx > 0f && available.y < 0f) {
                    val prevVisual = visualPullAnim.value
                    rawPullAccumPx = (rawPullAccumPx + available.y * 1.4f).coerceAtLeast(0f)
                    val nextVisual = rubberBand(rawPullAccumPx)
                    if (nextVisual < triggerVisualPx) hapticFired = false
                    scope.launch { visualPullAnim.snapTo(nextVisual) }
                    val consumedY = (nextVisual - prevVisual).coerceIn(available.y, 0f)
                    return Offset(0f, consumedY)
                }

                // 2. Comportamiento colapsable enter-always del bloque superior (igual al titulo principal)
                if (headerHeightPx > 0f) {
                    val prev = headerOffsetPx
                    val next = (prev + available.y).coerceIn(-headerHeightPx, 0f)
                    val delta = next - prev
                    if (delta != 0f) {
                        headerOffsetPx = next
                        return Offset(0f, delta)
                    }
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (isSelectionMode || source != NestedScrollSource.UserInput) return Offset.Zero
                if (available.y > 0f && isAtTop() && headerOffsetPx >= -1f) {
                    rawPullAccumPx = (rawPullAccumPx + available.y).coerceAtMost(maxVisualPullPx * 5f)
                    val nextVisual = rubberBand(rawPullAccumPx)
                    scope.launch { visualPullAnim.snapTo(nextVisual) }
                    if (nextVisual >= triggerVisualPx && !hapticFired) {
                        hapticFired = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (rawPullAccumPx > 0f || visualPullAnim.value > 0f) {
                    releaseVaultPull()
                }
                return Velocity.Zero
            }
        }
    }

    val pullProgress = (visualPullAnim.value / triggerVisualPx).coerceIn(0f, 1f)
    val isVaultPullReady = pullProgress >= 1f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection)
            // Detectar liberacion del dedo con 100% fiabilidad incluso cuando se suelta muy despacio (velocity == 0)
            .pointerInput(isSelectionMode) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Final)
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) {
                            if (rawPullAccumPx > 0f || visualPullAnim.value > 0f) {
                                releaseVaultPull()
                            }
                            break
                        }
                    }
                }
            }
    ) {
        // Contenido principal desplazado suavemente con curva elastica al tirar para Carpeta Privada
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = visualPullAnim.value * 0.58f
                }
        ) {
            // Bloque superior colapsable (desaparece al bajar, reaparece al subir)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clipToBounds()
                    .onSizeChanged { sz ->
                        if (sz.height > 0 && headerHeightPx == 0f) {
                            headerHeightPx = sz.height.toFloat()
                        }
                    }
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        val naturalHeight = placeable.height
                        if (naturalHeight > 0 && headerHeightPx != naturalHeight.toFloat()) {
                            headerHeightPx = naturalHeight.toFloat()
                        }
                        val clampedOffset = headerOffsetPx.coerceIn(-naturalHeight.toFloat(), 0f)
                        val visibleHeight = (naturalHeight + clampedOffset.roundToInt()).coerceAtLeast(0)
                        layout(placeable.width, visibleHeight) {
                            placeable.placeRelative(0, clampedOffset.roundToInt())
                        }
                    }
            ) {
                FixedSpecialAlbumsRow(
                    favoriteCount = favoriteCount,
                    screenshotSubAlbumCount = screenshotSubAlbumCount,
                    screenshotTotalCount = screenshotTotalCount,
                    faceClusterCount = faceClusterCount,
                    enabled = !isSelectionMode,
                    onOpenFavorites = onOpenFavorites,
                    onOpenScreenshots = onOpenScreenshots,
                    onOpenPeopleAndPets = onOpenPeopleAndPets,
                    onOpenPrivateVault = onOpenPrivateVault
                )
            }

            // Encabezado de seccion con estado de ordenamiento
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Tus álbumes (${items.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = sortOrder.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }

            if (items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No hay álbumes visibles",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                AnimatedContent(
                    targetState = viewMode,
                    transitionSpec = {
                        fadeIn(PixelUpIAMotion.effectsFloatSpring) togetherWith
                            fadeOut(PixelUpIAMotion.effectsFloatSpring)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    label = "AlbumViewModeTransition"
                ) { mode ->
                    when (mode) {
                        AlbumViewMode.GRID_2, AlbumViewMode.GRID_3, AlbumViewMode.GRID_4 -> {
                            val columns = when (mode) {
                                AlbumViewMode.GRID_2 -> 2
                                AlbumViewMode.GRID_3 -> 3
                                else -> 4
                            }
                            val compact = columns >= 3
                            val ultraCompact = columns == 4

                            LazyVerticalGrid(
                                state = gridState,
                                columns = GridCells.Fixed(columns),
                                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 104.dp),
                                horizontalArrangement = Arrangement.spacedBy(if (ultraCompact) 7.dp else if (compact) 8.dp else 10.dp),
                                verticalArrangement = Arrangement.spacedBy(if (ultraCompact) 9.dp else 12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(items, key = { it.stableKey }) { item ->
                                    when (item) {
                                        is AlbumDisplayItem.SingleAlbum -> {
                                            val isSelected = item.album.name in selectedAlbumNames
                                            AlbumGridCard(
                                                item = item,
                                                compact = compact,
                                                ultraCompact = ultraCompact,
                                                isSelected = isSelected,
                                                isSelectionMode = isSelectionMode,
                                                onClick = {
                                                    if (isSelectionMode) {
                                                        onToggleAlbumSelection(item.album.name)
                                                    } else {
                                                        onAlbumClick(item.album)
                                                    }
                                                },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onSelectGroup(null)
                                                    onToggleAlbumSelection(item.album.name)
                                                }
                                            )
                                        }

                                        is AlbumDisplayItem.GroupItem -> {
                                            val isSelected = selectedGroupId == item.group.id
                                            AlbumGroupGridCard(
                                                item = item,
                                                compact = compact,
                                                ultraCompact = ultraCompact,
                                                isSelected = isSelected,
                                                isSelectionMode = isSelectionMode,
                                                onClick = {
                                                    if (isSelectionMode) {
                                                        onSelectGroup(if (isSelected) null else item.group.id)
                                                    } else {
                                                        onGroupClick(item)
                                                    }
                                                },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onSelectGroup(if (isSelected) null else item.group.id)
                                                }
                                            )
                                        }
                                    }
                                }
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                            }
                        }

                        AlbumViewMode.LIST_VERTICAL -> {
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 104.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(items, key = { it.stableKey }) { item ->
                                    AlbumListItemEntry(
                                        item = item,
                                        selectedAlbumNames = selectedAlbumNames,
                                        selectedGroupId = selectedGroupId,
                                        isSelectionMode = isSelectionMode,
                                        compactHorizontal = false,
                                        onAlbumClick = onAlbumClick,
                                        onGroupClick = onGroupClick,
                                        onToggleAlbumSelection = onToggleAlbumSelection,
                                        onSelectGroup = onSelectGroup
                                    )
                                }
                            }
                        }

                        AlbumViewMode.LIST_HORIZONTAL -> {
                            // Vista de carpetas estilo Windows 11 con portada asomando desde el interior
                            LazyVerticalGrid(
                                state = gridState,
                                columns = GridCells.Fixed(3),
                                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 104.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(items, key = { it.stableKey }) { item ->
                                    when (item) {
                                        is AlbumDisplayItem.SingleAlbum -> {
                                            val isSelected = item.album.name in selectedAlbumNames
                                            WindowsFolderCard(
                                                title = item.album.name,
                                                subtitle = if (item.album.photoCount == 1) "1 foto" else "${item.album.photoCount} fotos",
                                                coverUris = listOf(item.effectiveCoverUri),
                                                isGroup = false,
                                                isPinned = item.isPinned,
                                                isSelected = isSelected,
                                                isSelectionMode = isSelectionMode,
                                                onClick = {
                                                    if (isSelectionMode) onToggleAlbumSelection(item.album.name)
                                                    else onAlbumClick(item.album)
                                                },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onSelectGroup(null)
                                                    onToggleAlbumSelection(item.album.name)
                                                }
                                            )
                                        }

                                        is AlbumDisplayItem.GroupItem -> {
                                            val isSelected = selectedGroupId == item.group.id
                                            WindowsFolderCard(
                                                title = item.group.name,
                                                subtitle = "${item.albums.size} álbumes · ${item.photoCount}",
                                                coverUris = item.collageCoverUris,
                                                isGroup = true,
                                                groupAlbumCount = item.albums.size,
                                                isPinned = item.isPinned,
                                                isSelected = isSelected,
                                                isSelectionMode = isSelectionMode,
                                                onClick = {
                                                    if (isSelectionMode) onSelectGroup(if (isSelected) null else item.group.id)
                                                    else onGroupClick(item)
                                                },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onSelectGroup(if (isSelected) null else item.group.id)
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
        }

        // Indicador flotante superpuesto (cero saltos de layout) del gesto elastico hacia Carpeta Privada
        if (visualPullAnim.value > 2f) {
            val pillScale by animateFloatAsState(
                targetValue = if (isVaultPullReady) 1.04f else 0.88f + 0.12f * pullProgress,
                animationSpec = PixelUpIAMotion.spatialFloatSpring,
                label = "VaultPillScale"
            )
            Surface(
                shape = CircleShape,
                color = if (isVaultPullReady) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = if (isVaultPullReady) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                tonalElevation = 6.dp,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp)
                    .graphicsLayer {
                        alpha = (pullProgress * 1.4f).coerceIn(0f, 1f)
                        scaleX = pillScale
                        scaleY = pillScale
                        translationY = (visualPullAnim.value * 0.22f) - 10f * (1f - pullProgress)
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { pullProgress },
                            strokeWidth = 2.4.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Icon(
                            imageVector = if (isVaultPullReady) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = if (isVaultPullReady) "Suelta para abrir Carpeta privada" else "Desliza para Carpeta privada",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun AlbumListItemEntry(
    item: AlbumDisplayItem,
    selectedAlbumNames: Set<String>,
    selectedGroupId: String?,
    isSelectionMode: Boolean,
    compactHorizontal: Boolean,
    onAlbumClick: (Album) -> Unit,
    onGroupClick: (AlbumDisplayItem.GroupItem) -> Unit,
    onToggleAlbumSelection: (String) -> Unit,
    onSelectGroup: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    when (item) {
        is AlbumDisplayItem.SingleAlbum -> {
            val isSelected = item.album.name in selectedAlbumNames
            AlbumListRow(
                title = item.album.name,
                subtitle = "${item.album.photoCount} fotos · ${formatBytesHuman(item.album.totalSize)}",
                coverUris = listOf(item.effectiveCoverUri),
                isGroup = false,
                isPinned = item.isPinned,
                isSelected = isSelected,
                isSelectionMode = isSelectionMode,
                compactHorizontal = compactHorizontal,
                onClick = {
                    if (isSelectionMode) onToggleAlbumSelection(item.album.name)
                    else onAlbumClick(item.album)
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSelectGroup(null)
                    onToggleAlbumSelection(item.album.name)
                },
                modifier = modifier
            )
        }

        is AlbumDisplayItem.GroupItem -> {
            val isSelected = selectedGroupId == item.group.id
            AlbumListRow(
                title = item.group.name,
                subtitle = "${item.albums.size} álbumes · ${item.photoCount} fotos · ${formatBytesHuman(item.totalSize)}",
                coverUris = item.collageCoverUris,
                isGroup = true,
                isPinned = item.isPinned,
                isSelected = isSelected,
                isSelectionMode = isSelectionMode,
                compactHorizontal = compactHorizontal,
                onClick = {
                    if (isSelectionMode) onSelectGroup(if (isSelected) null else item.group.id)
                    else onGroupClick(item)
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSelectGroup(if (isSelected) null else item.group.id)
                },
                modifier = modifier
            )
        }
    }
}

@Composable
private fun FixedSpecialAlbumsRow(
    favoriteCount: Int,
    screenshotSubAlbumCount: Int,
    screenshotTotalCount: Int,
    faceClusterCount: Int,
    enabled: Boolean,
    onOpenFavorites: () -> Unit,
    onOpenScreenshots: () -> Unit,
    onOpenPeopleAndPets: () -> Unit,
    onOpenPrivateVault: () -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item(key = "special_favorites") {
            SpecialAlbumTile(
                icon = Icons.Rounded.Favorite,
                title = "Favoritos",
                subtitle = if (favoriteCount == 1) "1 foto" else "$favoriteCount fotos",
                badgeText = if (favoriteCount > 0) "$favoriteCount" else null,
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                iconTint = Color(0xFFE91E63),
                enabled = enabled,
                onClick = onOpenFavorites
            )
        }
        item(key = "special_screenshots") {
            SpecialAlbumTile(
                icon = Icons.Rounded.Screenshot,
                title = "Capturas",
                subtitle = if (screenshotTotalCount == 1) "1 captura" else "$screenshotTotalCount capturas",
                badgeText = if (screenshotSubAlbumCount > 0) "$screenshotSubAlbumCount apps" else null,
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                enabled = enabled,
                onClick = onOpenScreenshots
            )
        }
        item(key = "special_people") {
            SpecialAlbumTile(
                icon = Icons.Rounded.FaceRetouchingNatural,
                title = "Personas y mascotas",
                subtitle = if (faceClusterCount > 0) "$faceClusterCount grupos" else "IA local",
                badgeText = if (faceClusterCount > 0) "$faceClusterCount" else null,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                enabled = enabled,
                onClick = onOpenPeopleAndPets
            )
        }
        item(key = "special_private") {
            SpecialAlbumTile(
                icon = Icons.Rounded.Lock,
                title = "Carpeta privada",
                subtitle = "Espacio seguro",
                badgeText = null,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                iconTint = MaterialTheme.colorScheme.primary,
                enabled = enabled,
                onClick = onOpenPrivateVault
            )
        }
    }
}

@Composable
private fun SpecialAlbumTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeText: String?,
    containerColor: Color,
    iconTint: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
        modifier = Modifier
            .width(126.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (!badgeText.isNullOrBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.9f)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumGridCard(
    item: AlbumDisplayItem.SingleAlbum,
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
        label = "albumCardScale"
    )
    val corner = if (ultraCompact) 12.dp else if (compact) 14.dp else 18.dp
    val badgePad = if (ultraCompact) 4.dp else if (compact) 6.dp else 8.dp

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
                        item.isPinned -> Modifier.border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.85f), RoundedCornerShape(corner))
                        else -> Modifier
                    }
                )
        ) {
            AsyncImage(
                model = item.effectiveCoverUri,
                contentDescription = item.album.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                )
            }

            if (isSelectionMode) {
                SelectionCheckIndicator(
                    isSelected = isSelected,
                    compact = ultraCompact,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(badgePad)
                )
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(badgePad)
            ) {
                Text(
                    text = "${item.album.photoCount}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = if (ultraCompact) 5.dp else 8.dp, vertical = 2.dp)
                )
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 3.dp, vertical = if (ultraCompact) 4.dp else 6.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = item.album.name,
                style = if (ultraCompact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall,
                fontWeight = if (item.isPinned) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (item.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            if (!ultraCompact) {
                Text(
                    text = if (item.album.photoCount == 1) "1 foto" else "${item.album.photoCount} fotos",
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
private fun AlbumGroupGridCard(
    item: AlbumDisplayItem.GroupItem,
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
        label = "groupCardScale"
    )
    val outerCorner = if (ultraCompact) 12.dp else if (compact) 14.dp else 18.dp
    val innerCorner = if (ultraCompact) 9.dp else if (compact) 11.dp else 14.dp
    val badgePad = if (ultraCompact) 3.dp else 6.dp

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(RoundedCornerShape(outerCorner))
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
                .clip(RoundedCornerShape(outerCorner))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .border(
                    width = when {
                        isSelected -> 2.5.dp
                        item.isPinned -> 2.dp
                        else -> 1.dp
                    },
                    color = when {
                        isSelected -> MaterialTheme.colorScheme.primary
                        item.isPinned -> MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    },
                    shape = RoundedCornerShape(outerCorner)
                )
                .padding(if (ultraCompact) 2.dp else 4.dp)
        ) {
            GroupCollage2x2(
                uris = item.collageCoverUris,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(innerCorner))
            )

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(innerCorner))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                )
            }

            if (isSelectionMode) {
                SelectionCheckIndicator(
                    isSelected = isSelected,
                    compact = ultraCompact,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(badgePad)
                )
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(badgePad)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = if (ultraCompact) 5.dp else 7.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(Icons.Rounded.FolderCopy, contentDescription = null, modifier = Modifier.size(if (ultraCompact) 10.dp else 12.dp))
                    Text(
                        text = "${item.albums.size}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 3.dp, vertical = if (ultraCompact) 4.dp else 6.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = item.group.name,
                style = if (ultraCompact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall,
                fontWeight = if (item.isPinned) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (item.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            if (!ultraCompact) {
                Text(
                    text = "${item.albums.size} álbumes · ${item.photoCount} fotos",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumListRow(
    title: String,
    subtitle: String,
    coverUris: List<Uri>,
    isGroup: Boolean,
    isPinned: Boolean,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    compactHorizontal: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(if (compactHorizontal) 16.dp else 18.dp),
        color = if (isSelected) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = when {
            isSelected -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
            isPinned -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.72f))
            else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f))
        },
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (compactHorizontal) 16.dp else 18.dp))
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
                .padding(horizontal = if (compactHorizontal) 10.dp else 12.dp, vertical = if (compactHorizontal) 8.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(if (compactHorizontal) 48.dp else 60.dp)
                    .clip(RoundedCornerShape(if (compactHorizontal) 12.dp else 14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                if (isGroup) {
                    GroupCollage2x2(uris = coverUris, modifier = Modifier.fillMaxSize())
                } else {
                    AsyncImage(
                        model = coverUris.firstOrNull(),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Spacer(modifier = Modifier.width(if (compactHorizontal) 10.dp else 14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = if (compactHorizontal) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    fontWeight = if (isPinned) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = if (compactHorizontal) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isSelectionMode) {
                Spacer(modifier = Modifier.width(6.dp))
                SelectionCheckIndicator(isSelected = isSelected)
            } else if (!compactHorizontal) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun GroupCollage2x2(
    uris: List<Uri>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            CollageCell(uri = uris.getOrNull(0), modifier = Modifier.weight(1f).fillMaxSize())
            CollageCell(uri = uris.getOrNull(1), modifier = Modifier.weight(1f).fillMaxSize())
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            CollageCell(uri = uris.getOrNull(2), modifier = Modifier.weight(1f).fillMaxSize())
            CollageCell(uri = uris.getOrNull(3), modifier = Modifier.weight(1f).fillMaxSize())
        }
    }
}

@Composable
private fun CollageCell(
    uri: Uri?,
    modifier: Modifier = Modifier
) {
    if (uri != null) {
        AsyncImage(
            model = uri,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.PhotoLibrary,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun PinBadge(
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = modifier.size(if (compact) 18.dp else 24.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = "Fijado arriba",
                modifier = Modifier.size(if (compact) 10.dp else 13.dp)
            )
        }
    }
}

@Composable
private fun SelectionCheckIndicator(
    isSelected: Boolean,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val sizeDp = if (compact) 18.dp else 24.dp
    if (isSelected) {
        Box(
            modifier = modifier
                .size(sizeDp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .border(1.5.dp, MaterialTheme.colorScheme.surfaceContainerLowest, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Seleccionado",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(if (compact) 11.dp else 15.dp)
            )
        }
    } else {
        Box(
            modifier = modifier
                .size(if (compact) 16.dp else 22.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.28f))
                .border(1.5.dp, Color.White.copy(alpha = 0.92f), CircleShape)
        )
    }
}

/**
 * Pildora inferior flotante Material 3 al seleccionar uno o mas albumes (o un grupo):
 * - 1 album: Portada, Fijar/Desfijar, Ocultar, Compartir y Mas (Mover a carpeta segura, Renombrar, Copiar, Mover, Eliminar).
 * - 2+ albumes: Agrupar, Fijar/Desfijar, Ocultar, Compartir y Mas (Mover a carpeta segura, Copiar, Mover, Eliminar).
 * - 1 grupo: Renombrar, Fijar/Desfijar, Desagrupar.
 */
@Composable
fun AlbumSelectionFloatingToolbar(
    selectedAlbumCount: Int,
    selectedGroupItem: AlbumDisplayItem.GroupItem?,
    areAllSelectedPinned: Boolean,
    onChangeCover: () -> Unit,
    onGroupSelected: () -> Unit,
    onHideSelected: () -> Unit,
    onShareSelected: () -> Unit,
    onMoveToPrivateVault: () -> Unit,
    onTogglePinSelected: () -> Unit,
    onRenameSelected: () -> Unit,
    onCopySelected: () -> Unit,
    onMoveSelected: () -> Unit,
    onDeleteSelected: () -> Unit,
    onDissolveGroup: () -> Unit
) {
    var showMoreMenu by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.97f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
        modifier = Modifier.padding(horizontal = 12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectedGroupItem != null && selectedAlbumCount == 0) {
                AlbumPillAction(
                    icon = Icons.Rounded.DriveFileRenameOutline,
                    label = "Renombrar",
                    highlighted = true,
                    onClick = onRenameSelected
                )
                AlbumPillAction(
                    icon = Icons.Rounded.PushPin,
                    label = if (selectedGroupItem.isPinned) "Desfijar" else "Fijar",
                    onClick = onTogglePinSelected
                )
                AlbumPillAction(
                    icon = Icons.Rounded.FolderOff,
                    label = "Desagrupar",
                    destructive = true,
                    onClick = onDissolveGroup
                )
            } else {
                if (selectedAlbumCount == 1) {
                    AlbumPillAction(
                        icon = Icons.Rounded.PhotoLibrary,
                        label = "Portada",
                        highlighted = true,
                        onClick = onChangeCover
                    )
                } else {
                    AlbumPillAction(
                        icon = Icons.Rounded.FolderCopy,
                        label = "Agrupar",
                        highlighted = true,
                        onClick = onGroupSelected
                    )
                }

                // Fijar / Desfijar directamente en la pildora inferior
                AlbumPillAction(
                    icon = Icons.Rounded.PushPin,
                    label = if (areAllSelectedPinned) "Desfijar" else "Fijar",
                    onClick = onTogglePinSelected
                )

                AlbumPillAction(
                    icon = Icons.Rounded.VisibilityOff,
                    label = "Ocultar",
                    onClick = onHideSelected
                )

                AlbumPillAction(
                    icon = Icons.Outlined.Share,
                    label = "Compartir",
                    onClick = onShareSelected
                )

                Box {
                    AlbumPillAction(
                        icon = Icons.Rounded.MoreVert,
                        label = "Más",
                        onClick = { showMoreMenu = true }
                    )

                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false },
                        shape = RoundedCornerShape(20.dp),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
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
                                onMoveToPrivateVault()
                            }
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )

                        if (selectedAlbumCount == 1) {
                            DropdownMenuItem(
                                text = { Text("Renombrar", fontWeight = FontWeight.Medium) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = null)
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onRenameSelected()
                                }
                            )
                        }

                        DropdownMenuItem(
                            text = { Text("Copiar", fontWeight = FontWeight.Medium) },
                            leadingIcon = {
                                Icon(Icons.Rounded.FileCopy, contentDescription = null)
                            },
                            onClick = {
                                showMoreMenu = false
                                onCopySelected()
                            }
                        )

                        DropdownMenuItem(
                            text = { Text("Mover", fontWeight = FontWeight.Medium) },
                            leadingIcon = {
                                Icon(Icons.AutoMirrored.Rounded.DriveFileMove, contentDescription = null)
                            },
                            onClick = {
                                showMoreMenu = false
                                onMoveSelected()
                            }
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 4.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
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
                                onDeleteSelected()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumPillAction(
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
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        contentColor = contentColor,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, modifier = Modifier.size(19.dp))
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
