package com.jhendefr.pixelupia.ui.gallery.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.jhendefr.pixelupia.ui.theme.PixelUpIAMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Barra de desplazamiento rapido (Fast-Scroller) estilo Material 3 Expressive
 * con burbuja flotante de Mes/Ano (o letra/tamano segun el orden activo).
 *
 * Optimizado para colecciones grandes (10,000+ fotos) con salto O(1) mediante scrollToItem
 * y area tactil accesible de 48dp en el borde derecho.
 */
@Composable
fun GalleryFastScroller(
    listState: LazyListState,
    totalItems: Int,
    labelForIndex: (Int) -> String,
    modifier: Modifier = Modifier,
    topPadding: Dp = 12.dp,
    bottomPadding: Dp = 104.dp,
    onDraggingChanged: (Boolean) -> Unit = {}
) {
    if (totalItems < 8) return

    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val latestTotalItems by rememberUpdatedState(totalItems)
    val latestLabelForIndex by rememberUpdatedState(labelForIndex)

    var trackContainerHeightPx by remember { mutableIntStateOf(0) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var isVisible by remember { mutableStateOf(false) }
    var lastHapticLabel by remember { mutableStateOf("") }

    val thumbHeightDp = 48.dp
    val thumbHeightPx = with(density) { thumbHeightDp.toPx() }
    val topPaddingPx = with(density) { topPadding.toPx() }
    val bottomPaddingPx = with(density) { bottomPadding.toPx() }

    val scrollFraction by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val total = layoutInfo.totalItemsCount
            val visibleCount = layoutInfo.visibleItemsInfo.size
            val maxFirstIndex = (total - visibleCount).coerceAtLeast(1)
            if (total <= visibleCount) 0f
            else (listState.firstVisibleItemIndex.toFloat() / maxFirstIndex.toFloat()).coerceIn(0f, 1f)
        }
    }

    val effectiveFraction = if (isDragging) dragFraction else scrollFraction

    val currentIndex by remember {
        derivedStateOf {
            if (isDragging) {
                (dragFraction * (latestTotalItems - 1)).roundToInt().coerceIn(0, (latestTotalItems - 1).coerceAtLeast(0))
            } else {
                listState.firstVisibleItemIndex.coerceIn(0, (latestTotalItems - 1).coerceAtLeast(0))
            }
        }
    }

    val currentLabel = remember(currentIndex, totalItems) {
        if (totalItems == 0) "" else latestLabelForIndex(currentIndex)
    }

    // Mostrar al desplazar o arrastrar y ocultar suavemente tras inactividad
    LaunchedEffect(listState.isScrollInProgress, isDragging) {
        if (listState.isScrollInProgress || isDragging) {
            isVisible = true
        } else {
            delay(1400L)
            if (!listState.isScrollInProgress && !isDragging) {
                isVisible = false
            }
        }
    }

    LaunchedEffect(isDragging) {
        onDraggingChanged(isDragging)
    }

    val thumbAlpha by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = PixelUpIAMotion.effectsFloatSpring,
        label = "fastScrollerAlpha"
    )

    val thumbColor by animateColorAsState(
        targetValue = if (isDragging) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.94f)
        },
        animationSpec = PixelUpIAMotion.effectsColorSpring,
        label = "fastScrollerThumbColor"
    )

    val thumbContentColor by animateColorAsState(
        targetValue = if (isDragging) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = PixelUpIAMotion.effectsColorSpring,
        label = "fastScrollerIconColor"
    )

    val thumbWidth by animateDpAsState(
        targetValue = if (isDragging) 48.dp else 40.dp,
        animationSpec = PixelUpIAMotion.spatialDpSpring,
        label = "fastScrollerThumbWidth"
    )

    val usableTrackPx = (trackContainerHeightPx - topPaddingPx - bottomPaddingPx - thumbHeightPx).coerceAtLeast(1f)
    val thumbOffsetY = (topPaddingPx + effectiveFraction * usableTrackPx).roundToInt()

    Box(
        modifier = modifier
            .fillMaxHeight()
            .onSizeChanged { trackContainerHeightPx = it.height }
    ) {
        // Burbuja flotante con Mes/Ano junto al pulgar mientras se arrastra
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset { IntOffset(x = 0, y = thumbOffsetY) }
                .padding(end = 58.dp)
        ) {
            AnimatedVisibility(
                visible = isDragging && currentLabel.isNotBlank(),
                enter = fadeIn(PixelUpIAMotion.effectsFloatSpring) + scaleIn(
                    animationSpec = PixelUpIAMotion.spatialFloatSpring,
                    initialScale = 0.85f
                ),
                exit = fadeOut(PixelUpIAMotion.effectsFloatSpring) + scaleOut(
                    animationSpec = PixelUpIAMotion.effectsFloatSpring,
                    targetScale = 0.85f
                )
            ) {
                Surface(
                    shape = RoundedCornerShape(
                        topStart = 24.dp,
                        bottomStart = 24.dp,
                        topEnd = 24.dp,
                        bottomEnd = 6.dp
                    ),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    tonalElevation = 6.dp,
                    shadowElevation = 6.dp
                ) {
                    Text(
                        text = currentLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }

        // Franja tactil de 48dp en el borde derecho para arrastrar con comodidad
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .fillMaxHeight()
                .width(48.dp)
                .semantics {
                    contentDescription = "Desplazamiento rapido por linea de tiempo"
                    if (currentLabel.isNotBlank()) {
                        stateDescription = currentLabel
                    }
                }
                .pointerInput(usableTrackPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val currentThumbTop = topPaddingPx + scrollFraction * usableTrackPx
                        val currentThumbBottom = currentThumbTop + thumbHeightPx
                        val touchTolerancePx = with(density) { 28.dp.toPx() }
                        val hitThumb = isVisible &&
                            down.position.y in (currentThumbTop - touchTolerancePx)..(currentThumbBottom + touchTolerancePx)

                        if (!hitThumb) return@awaitEachGesture

                        down.consume()
                        isDragging = true
                        isVisible = true
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                        fun updatePosition(pointerY: Float) {
                            val newFraction = ((pointerY - topPaddingPx - thumbHeightPx / 2f) / usableTrackPx)
                                .coerceIn(0f, 1f)
                            dragFraction = newFraction
                            val count = latestTotalItems
                            if (count > 0) {
                                val targetIndex = (newFraction * (count - 1)).roundToInt().coerceIn(0, count - 1)
                                val label = latestLabelForIndex(targetIndex)
                                if (label.isNotBlank() && label != lastHapticLabel) {
                                    lastHapticLabel = label
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                coroutineScope.launch {
                                    listState.scrollToItem(targetIndex)
                                }
                            }
                        }

                        updatePosition(down.position.y)

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()
                            updatePosition(change.position.y)
                        }

                        isDragging = false
                    }
                }
        ) {
            if (thumbAlpha > 0.01f) {
                Surface(
                    shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 8.dp, bottomEnd = 8.dp),
                    color = thumbColor,
                    contentColor = thumbContentColor,
                    tonalElevation = 4.dp,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset { IntOffset(x = 0, y = thumbOffsetY) }
                        .alpha(thumbAlpha)
                        .size(width = thumbWidth, height = thumbHeightDp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.UnfoldMore,
                            contentDescription = "Arrastrar para navegar rapido",
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}
