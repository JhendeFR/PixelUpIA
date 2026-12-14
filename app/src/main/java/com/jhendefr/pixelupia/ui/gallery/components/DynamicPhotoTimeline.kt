package com.jhendefr.pixelupia.ui.gallery.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.domain.model.SortOrder
import com.jhendefr.pixelupia.ui.gallery.timeline.PhotoTimelineBuilder
import com.jhendefr.pixelupia.ui.gallery.timeline.TimelineRow
import com.jhendefr.pixelupia.ui.gallery.timeline.containsPhoto
import com.jhendefr.pixelupia.ui.theme.PixelUpIAMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Linea de tiempo principal de fotos de PixelUp IA.
 *
 * Caracteristicas:
 * - Division dinamica por fechas con composicion tipo mosaico (estilo Google Photos)
 *   habilitable/deshabilitable desde el menu de 3 puntos.
 * - Gestos pinch-to-zoom sobre la cuadricula para alternar suavemente entre 3, 4 y 5 columnas
 *   manteniendo el ancla visual en la foto visible.
 * - Barra de desplazamiento rapido (Fast-Scroller) con burbuja de Mes/Ano para 10,000+ fotos.
 * - Seleccion multiple con feedback tactil y seleccion rapida por fecha completa.
 */
@Composable
fun DynamicPhotoTimeline(
    photos: List<Photo>,
    sortOrder: SortOrder,
    columns: Int,
    isDynamicDateLayoutEnabled: Boolean,
    selectedIds: Set<Long>,
    isSelectionMode: Boolean,
    onPhotoClick: (Photo) -> Unit,
    onToggleSelection: (Long) -> Unit,
    onToggleDateGroupSelection: (List<Long>) -> Unit,
    onColumnsChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState()
) {
    if (photos.isEmpty()) {
        EmptyPhotosState(modifier = modifier)
        return
    }

    val haptic = LocalHapticFeedback.current
    val currentColumns by rememberUpdatedState(columns)
    val latestOnColumnsChanged by rememberUpdatedState(onColumnsChanged)

    // Construccion asincrona en Dispatchers.Default para no bloquear el hilo principal con 10,000+ fotos
    val timelineRows by produceState(
        initialValue = if (photos.size <= 300) {
            PhotoTimelineBuilder.build(photos, sortOrder, columns, isDynamicDateLayoutEnabled)
        } else {
            emptyList()
        },
        key1 = photos,
        key2 = sortOrder,
        key3 = Pair(columns, isDynamicDateLayoutEnabled)
    ) {
        value = withContext(Dispatchers.Default) {
            PhotoTimelineBuilder.build(
                photos = photos,
                sortOrder = sortOrder,
                columns = columns,
                dynamicDateLayoutEnabled = isDynamicDateLayoutEnabled
            )
        }
    }

    // Ancla de foto para mantener posicion al cambiar de columnas con pinch-to-zoom
    var pendingAnchorPhotoId by remember { mutableStateOf<Long?>(null) }
    var showColumnBadge by remember { mutableStateOf(false) }
    var isFastScrubbing by remember { mutableStateOf(false) }

    LaunchedEffect(columns) {
        if (pendingAnchorPhotoId != null) {
            showColumnBadge = true
            delay(1100L)
            showColumnBadge = false
        }
    }

    LaunchedEffect(timelineRows, pendingAnchorPhotoId) {
        val anchorId = pendingAnchorPhotoId ?: return@LaunchedEffect
        if (timelineRows.isNotEmpty()) {
            val targetIdx = timelineRows.indexOfFirst { it.containsPhoto(anchorId) }
            if (targetIdx >= 0) {
                listState.scrollToItem(targetIdx)
            }
            pendingAnchorPhotoId = null
        }
    }

    val showDatePill by remember(timelineRows, isDynamicDateLayoutEnabled, sortOrder) {
        derivedStateOf {
            if (!isDynamicDateLayoutEnabled || !PhotoTimelineBuilder.isDateSort(sortOrder)) {
                false
            } else {
                val firstIdx = listState.firstVisibleItemIndex
                firstIdx > 0 && (listState.isScrollInProgress || isFastScrubbing)
            }
        }
    }

    val floatingDateText by remember(timelineRows) {
        derivedStateOf {
            val idx = listState.firstVisibleItemIndex
            timelineRows.getOrNull(idx)?.datePillLabel.orEmpty()
        }
    }

    val cellGap = when (columns) {
        3 -> 3.dp
        4 -> 2.5.dp
        else -> 2.dp
    }
    val horizontalPadding = if (isDynamicDateLayoutEnabled && PhotoTimelineBuilder.isDateSort(sortOrder) && columns <= 4) {
        4.dp
    } else {
        2.dp
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(timelineRows) {
                awaitEachGesture {
                    var cumulativeScale = 1f
                    var isPinching = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val pressedChanges = event.changes.filter { it.pressed }
                        if (pressedChanges.isEmpty()) break

                        if (pressedChanges.size >= 2) {
                            val zoomChange = event.calculateZoom()
                            if (zoomChange != 1f) {
                                isPinching = true
                                cumulativeScale *= zoomChange

                                // Pinch-out (> 1.22) => fotos mas grandes / menos columnas (5 -> 4 -> 3)
                                // Pinch-in  (< 0.82) => fotos mas pequenas / mas columnas (3 -> 4 -> 5)
                                val nextCols = when {
                                    cumulativeScale > 1.22f -> (currentColumns - 1).coerceAtLeast(3)
                                    cumulativeScale < 0.82f -> (currentColumns + 1).coerceAtMost(5)
                                    else -> currentColumns
                                }

                                if (nextCols != currentColumns) {
                                    val firstVisibleIdx = listState.firstVisibleItemIndex
                                    pendingAnchorPhotoId = findAnchorPhotoId(timelineRows, firstVisibleIdx)
                                    cumulativeScale = 1f
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    latestOnColumnsChanged(nextCols)
                                }
                            }
                            pressedChanges.forEach { it.consume() }
                        } else if (isPinching) {
                            // Un dedo levantado tras terminar el gesto pinch
                            break
                        }
                    }
                }
            }
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = horizontalPadding,
                end = horizontalPadding,
                top = 4.dp,
                bottom = 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(cellGap),
            modifier = Modifier.fillMaxSize()
        ) {
            items(
                items = timelineRows,
                key = { it.key },
                contentType = { row ->
                    when (row) {
                        is TimelineRow.DateHeader -> "date_header"
                        is TimelineRow.HeroPhoto -> "hero"
                        is TimelineRow.TwoSplitPhotos -> "two_split"
                        is TimelineRow.Asymmetric3ColBlock -> "asym_3"
                        is TimelineRow.Asymmetric4ColBlock -> "asym_4"
                        is TimelineRow.UniformRow -> "uniform_${row.columns}"
                    }
                }
            ) { row ->
                when (row) {
                    is TimelineRow.DateHeader -> {
                        val allDaySelected = isSelectionMode &&
                            row.photoIds.isNotEmpty() &&
                            row.photoIds.all { selectedIds.contains(it) }
                        TimelineDateHeader(
                            title = row.title,
                            photoCount = row.photoCount,
                            isSelectionMode = isSelectionMode,
                            isAllSelected = allDaySelected,
                            onToggleDaySelection = { onToggleDateGroupSelection(row.photoIds) }
                        )
                    }

                    is TimelineRow.HeroPhoto -> {
                        TimelinePhotoTile(
                            photo = row.photo,
                            isSelected = selectedIds.contains(row.photo.id),
                            isSelectionMode = isSelectionMode,
                            cornerRadius = 14.dp,
                            onPhotoClick = onPhotoClick,
                            onToggleSelection = onToggleSelection,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(row.aspectRatio)
                        )
                    }

                    is TimelineRow.TwoSplitPhotos -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(2.05f),
                            horizontalArrangement = Arrangement.spacedBy(cellGap)
                        ) {
                            TimelinePhotoTile(
                                photo = row.left,
                                isSelected = selectedIds.contains(row.left.id),
                                isSelectionMode = isSelectionMode,
                                cornerRadius = 8.dp,
                                onPhotoClick = onPhotoClick,
                                onToggleSelection = onToggleSelection,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                            TimelinePhotoTile(
                                photo = row.right,
                                isSelected = selectedIds.contains(row.right.id),
                                isSelectionMode = isSelectionMode,
                                cornerRadius = 8.dp,
                                onPhotoClick = onPhotoClick,
                                onToggleSelection = onToggleSelection,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }

                    is TimelineRow.Asymmetric3ColBlock -> {
                        // Geometria exacta: ancho 3c, alto 2c -> aspectRatio = 1.5f
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1.5f),
                            horizontalArrangement = Arrangement.spacedBy(cellGap)
                        ) {
                            if (row.bigOnRight) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(cellGap)
                                ) {
                                    TimelinePhotoTile(
                                        photo = row.stackedTop,
                                        isSelected = selectedIds.contains(row.stackedTop.id),
                                        isSelectionMode = isSelectionMode,
                                        cornerRadius = 6.dp,
                                        onPhotoClick = onPhotoClick,
                                        onToggleSelection = onToggleSelection,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                    )
                                    TimelinePhotoTile(
                                        photo = row.stackedBottom,
                                        isSelected = selectedIds.contains(row.stackedBottom.id),
                                        isSelectionMode = isSelectionMode,
                                        cornerRadius = 6.dp,
                                        onPhotoClick = onPhotoClick,
                                        onToggleSelection = onToggleSelection,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                    )
                                }
                                TimelinePhotoTile(
                                    photo = row.bigPhoto,
                                    isSelected = selectedIds.contains(row.bigPhoto.id),
                                    isSelectionMode = isSelectionMode,
                                    cornerRadius = 10.dp,
                                    onPhotoClick = onPhotoClick,
                                    onToggleSelection = onToggleSelection,
                                    modifier = Modifier
                                        .weight(2f)
                                        .fillMaxHeight()
                                )
                            } else {
                                TimelinePhotoTile(
                                    photo = row.bigPhoto,
                                    isSelected = selectedIds.contains(row.bigPhoto.id),
                                    isSelectionMode = isSelectionMode,
                                    cornerRadius = 10.dp,
                                    onPhotoClick = onPhotoClick,
                                    onToggleSelection = onToggleSelection,
                                    modifier = Modifier
                                        .weight(2f)
                                        .fillMaxHeight()
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(cellGap)
                                ) {
                                    TimelinePhotoTile(
                                        photo = row.stackedTop,
                                        isSelected = selectedIds.contains(row.stackedTop.id),
                                        isSelectionMode = isSelectionMode,
                                        cornerRadius = 6.dp,
                                        onPhotoClick = onPhotoClick,
                                        onToggleSelection = onToggleSelection,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                    )
                                    TimelinePhotoTile(
                                        photo = row.stackedBottom,
                                        isSelected = selectedIds.contains(row.stackedBottom.id),
                                        isSelectionMode = isSelectionMode,
                                        cornerRadius = 6.dp,
                                        onPhotoClick = onPhotoClick,
                                        onToggleSelection = onToggleSelection,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    is TimelineRow.Asymmetric4ColBlock -> {
                        // Geometria exacta: ancho 4c, alto 2c -> aspectRatio = 2f
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(2f),
                            horizontalArrangement = Arrangement.spacedBy(cellGap)
                        ) {
                            val miniGrid: @Composable () -> Unit = {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(cellGap)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(cellGap)
                                    ) {
                                        TimelinePhotoTile(
                                            photo = row.smallPhotos[0],
                                            isSelected = selectedIds.contains(row.smallPhotos[0].id),
                                            isSelectionMode = isSelectionMode,
                                            cornerRadius = 4.dp,
                                            onPhotoClick = onPhotoClick,
                                            onToggleSelection = onToggleSelection,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                        TimelinePhotoTile(
                                            photo = row.smallPhotos[1],
                                            isSelected = selectedIds.contains(row.smallPhotos[1].id),
                                            isSelectionMode = isSelectionMode,
                                            cornerRadius = 4.dp,
                                            onPhotoClick = onPhotoClick,
                                            onToggleSelection = onToggleSelection,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(cellGap)
                                    ) {
                                        TimelinePhotoTile(
                                            photo = row.smallPhotos[2],
                                            isSelected = selectedIds.contains(row.smallPhotos[2].id),
                                            isSelectionMode = isSelectionMode,
                                            cornerRadius = 4.dp,
                                            onPhotoClick = onPhotoClick,
                                            onToggleSelection = onToggleSelection,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                        TimelinePhotoTile(
                                            photo = row.smallPhotos[3],
                                            isSelected = selectedIds.contains(row.smallPhotos[3].id),
                                            isSelectionMode = isSelectionMode,
                                            cornerRadius = 4.dp,
                                            onPhotoClick = onPhotoClick,
                                            onToggleSelection = onToggleSelection,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )
                                    }
                                }
                            }

                            if (row.bigOnRight) {
                                miniGrid()
                                TimelinePhotoTile(
                                    photo = row.bigPhoto,
                                    isSelected = selectedIds.contains(row.bigPhoto.id),
                                    isSelectionMode = isSelectionMode,
                                    cornerRadius = 8.dp,
                                    onPhotoClick = onPhotoClick,
                                    onToggleSelection = onToggleSelection,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            } else {
                                TimelinePhotoTile(
                                    photo = row.bigPhoto,
                                    isSelected = selectedIds.contains(row.bigPhoto.id),
                                    isSelectionMode = isSelectionMode,
                                    cornerRadius = 8.dp,
                                    onPhotoClick = onPhotoClick,
                                    onToggleSelection = onToggleSelection,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                                miniGrid()
                            }
                        }
                    }

                    is TimelineRow.UniformRow -> {
                        val corner = when (row.columns) {
                            3 -> 6.dp
                            4 -> 4.dp
                            else -> 2.dp
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(cellGap)
                        ) {
                            for (slot in 0 until row.columns) {
                                val photo = row.photos.getOrNull(slot)
                                if (photo != null) {
                                    TimelinePhotoTile(
                                        photo = photo,
                                        isSelected = selectedIds.contains(photo.id),
                                        isSelectionMode = isSelectionMode,
                                        cornerRadius = corner,
                                        onPhotoClick = onPhotoClick,
                                        onToggleSelection = onToggleSelection,
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                    )
                                } else {
                                    Spacer(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pildora flotante con la fecha actual durante el scroll (estilo Google Photos)
        AnimatedVisibility(
            visible = showDatePill && floatingDateText.isNotBlank() && !showColumnBadge,
            enter = fadeIn(PixelUpIAMotion.effectsFloatSpring) + slideInVertically { -it / 2 },
            exit = fadeOut(PixelUpIAMotion.effectsFloatSpring) + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 4.dp,
                shadowElevation = 4.dp
            ) {
                Text(
                    text = floatingDateText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                )
            }
        }

        // Indicador flotante al hacer pinch-to-zoom entre 3, 4 y 5 columnas
        AnimatedVisibility(
            visible = showColumnBadge,
            enter = fadeIn(PixelUpIAMotion.effectsFloatSpring) + slideInVertically { -it / 2 },
            exit = fadeOut(PixelUpIAMotion.effectsFloatSpring) + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                tonalElevation = 4.dp,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.GridView,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "$columns columnas",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Fast-Scroller lateral con burbuja de Mes/Ano
        GalleryFastScroller(
            listState = listState,
            totalItems = timelineRows.size,
            labelForIndex = { idx -> timelineRows.getOrNull(idx)?.fastScrollLabel.orEmpty() },
            onDraggingChanged = { isFastScrubbing = it },
            modifier = Modifier.align(Alignment.CenterEnd)
        )
    }
}

@Composable
private fun TimelineDateHeader(
    title: String,
    photoCount: Int,
    isSelectionMode: Boolean,
    isAllSelected: Boolean,
    onToggleDaySelection: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 10.dp, end = 6.dp, top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isSelectionMode) {
            IconButton(
                onClick = onToggleDaySelection,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            if (isAllSelected) MaterialTheme.colorScheme.primary
                            else Color.Transparent
                        )
                        .border(
                            width = 2.dp,
                            color = if (isAllSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isAllSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Deseleccionar grupo $title",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = if (photoCount == 1) "1 foto" else "$photoCount fotos",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 6.dp)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimelinePhotoTile(
    photo: Photo,
    isSelected: Boolean,
    isSelectionMode: Boolean,
    cornerRadius: Dp,
    onPhotoClick: (Photo) -> Unit,
    onToggleSelection: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val imageScale by animateFloatAsState(
        targetValue = if (isSelected) 0.86f else 1f,
        animationSpec = PixelUpIAMotion.spatialFloatSpring,
        label = "tileSelectionScale"
    )
    val effectiveRadius by animateDpAsState(
        targetValue = if (isSelected) 14.dp else cornerRadius,
        animationSpec = PixelUpIAMotion.spatialDpSpring,
        label = "tileSelectionRadius"
    )

    val imageRequest = remember(photo.uri) {
        ImageRequest.Builder(context)
            .data(photo.uri)
            .crossfade(120)
            .build()
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .semantics {
                selected = isSelected
                contentDescription = if (isSelected) {
                    "${photo.name}, seleccionada"
                } else {
                    photo.name
                }
            }
            .combinedClickable(
                role = Role.Image,
                onClick = {
                    if (isSelectionMode) {
                        onToggleSelection(photo.id)
                    } else {
                        onPhotoClick(photo)
                    }
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleSelection(photo.id)
                }
            )
    ) {
        AsyncImage(
            model = imageRequest,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .scale(imageScale)
                .clip(RoundedCornerShape(effectiveRadius))
        )

        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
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
                    contentDescription = null,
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
                    .border(1.75.dp, Color.White.copy(alpha = 0.9f), CircleShape)
            )
        }
    }
}

@Composable
private fun EmptyPhotosState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            Text(
                text = "Tu galería está vacía",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Cuando tomes o guardes fotos en el dispositivo aparecerán aquí organizadas por fecha.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun findAnchorPhotoId(rows: List<TimelineRow<Photo>>, startIndex: Int): Long? {
    for (idx in startIndex until rows.size) {
        when (val row = rows[idx]) {
            is TimelineRow.DateHeader -> continue
            is TimelineRow.HeroPhoto -> return row.photo.id
            is TimelineRow.TwoSplitPhotos -> return row.left.id
            is TimelineRow.Asymmetric3ColBlock -> return row.bigPhoto.id
            is TimelineRow.Asymmetric4ColBlock -> return row.bigPhoto.id
            is TimelineRow.UniformRow -> return row.photos.firstOrNull()?.id
        }
    }
    return null
}
