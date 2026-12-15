package com.jhendefr.pixelupia.ui.viewer.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.ui.theme.PixelUpIAMotion
import kotlinx.coroutines.launch
import kotlin.math.abs

private enum class VerticalDragLock {
    UNDECIDED,
    HORIZONTAL,
    VERTICAL_DOWN,
    VERTICAL_UP
}

/**
 * Escenario interactivo de foto individual con gestos refinados:
 * - Pinch-to-zoom (1x..5x) anclado al centroide de los dedos.
 * - Doble toque (1x <-> 2.5x) centrado exactamente en el punto tocado.
 * - Toque simple para alternar modo inmersivo.
 * - Swipe-down interactivo con desplazamiento, escala elastica y desvanecimiento del fondo para cerrar.
 * - Swipe-up preciso para abrir Detalles sin interferir con HorizontalPager.
 */
@Composable
fun ZoomablePhotoStage(
    photo: Photo,
    reloadVersion: Int,
    onTap: () -> Unit,
    onSwipeUp: () -> Unit,
    onSwipeDownDismiss: () -> Unit,
    onZoomOrDragActiveChanged: (Boolean) -> Unit,
    onBackdropAlphaChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    val scale = remember(photo.id) { Animatable(1f) }
    val offsetX = remember(photo.id) { Animatable(0f) }
    val offsetY = remember(photo.id) { Animatable(0f) }
    val dismissTranslationY = remember(photo.id) { Animatable(0f) }

    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    val latestOnTap by rememberUpdatedState(onTap)
    val latestOnSwipeUp by rememberUpdatedState(onSwipeUp)
    val latestOnSwipeDownDismiss by rememberUpdatedState(onSwipeDownDismiss)
    val latestOnLockChanged by rememberUpdatedState(onZoomOrDragActiveChanged)
    val latestOnAlphaChanged by rememberUpdatedState(onBackdropAlphaChanged)

    val touchSlopPx = with(density) { 12.dp.toPx() }
    val swipeUpTriggerPx = with(density) { 68.dp.toPx() }
    val swipeDownDismissPx = with(density) { 148.dp.toPx() }

    val imageRequest = remember(photo.uri, reloadVersion) {
        ImageRequest.Builder(context)
            .data(photo.uri)
            .memoryCacheKey("${photo.uri}_v$reloadVersion")
            .diskCachePolicy(if (reloadVersion > 0) CachePolicy.WRITE_ONLY else CachePolicy.ENABLED)
            .crossfade(120)
            .build()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(photo.id) {
                detectTapGestures(
                    onTap = { latestOnTap() },
                    onDoubleTap = { tapOffset ->
                        coroutineScope.launch {
                            val currentScale = scale.value
                            if (currentScale > 1.08f) {
                                latestOnLockChanged(false)
                                launch { scale.animateTo(1f, PixelUpIAMotion.spatialFloatSpring) }
                                launch { offsetX.animateTo(0f, PixelUpIAMotion.spatialFloatSpring) }
                                launch { offsetY.animateTo(0f, PixelUpIAMotion.spatialFloatSpring) }
                            } else {
                                val targetScale = 2.5f
                                val w = containerSize.width.toFloat().coerceAtLeast(1f)
                                val h = containerSize.height.toFloat().coerceAtLeast(1f)
                                val maxX = (w * (targetScale - 1f)) / 2f
                                val maxY = (h * (targetScale - 1f)) / 2f
                                val targetX = ((w / 2f - tapOffset.x) * (targetScale - 1f)).coerceIn(-maxX, maxX)
                                val targetY = ((h / 2f - tapOffset.y) * (targetScale - 1f)).coerceIn(-maxY, maxY)

                                latestOnLockChanged(true)
                                launch { scale.animateTo(targetScale, PixelUpIAMotion.spatialFloatSpring) }
                                launch { offsetX.animateTo(targetX, PixelUpIAMotion.spatialFloatSpring) }
                                launch { offsetY.animateTo(targetY, PixelUpIAMotion.spatialFloatSpring) }
                            }
                        }
                    }
                )
            }
            .pointerInput(photo.id) {
                awaitEachGesture {
                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                    var verticalLock = VerticalDragLock.UNDECIDED
                    var isSingleFingerZoomPanning = false
                    var totalDx = 0f
                    var totalDy = 0f
                    var swipeUpFired = false
                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(firstDown.uptimeMillis, firstDown.position)

                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) break

                        val pointerCount = pressed.size
                        val isZoomed = scale.value > 1.03f

                        if (pointerCount >= 2) {
                            val zoom = event.calculateZoom()
                            val pan = event.calculatePan()
                            val centroid = event.calculateCentroid(useCurrent = false)

                            if (zoom != 1f || pan != Offset.Zero) {
                                event.changes.forEach { it.consume() }
                                coroutineScope.launch {
                                    val oldScale = scale.value
                                    val newScale = (oldScale * zoom).coerceIn(1f, 5f)
                                    val w = containerSize.width.toFloat().coerceAtLeast(1f)
                                    val h = containerSize.height.toFloat().coerceAtLeast(1f)

                                    val scaleChange = newScale / oldScale.coerceAtLeast(0.001f)
                                    val center = Offset(w / 2f, h / 2f)
                                    val centroidRel = if (centroid != Offset.Unspecified) {
                                        centroid - center
                                    } else {
                                        Offset.Zero
                                    }

                                    val rawX = (offsetX.value - centroidRel.x) * scaleChange + centroidRel.x + pan.x
                                    val rawY = (offsetY.value - centroidRel.y) * scaleChange + centroidRel.y + pan.y

                                    val maxX = (w * (newScale - 1f)).coerceAtLeast(0f) / 2f
                                    val maxY = (h * (newScale - 1f)).coerceAtLeast(0f) / 2f

                                    scale.snapTo(newScale)
                                    offsetX.snapTo(rawX.coerceIn(-maxX, maxX))
                                    offsetY.snapTo(rawY.coerceIn(-maxY, maxY))
                                    latestOnLockChanged(newScale > 1.03f)
                                }
                            }
                        } else if (pointerCount == 1 && isZoomed) {
                            // No consumir pequenos movimientos (< touchSlop) para que el doble toque vuelva a 1x siempre
                            val change = pressed.first()
                            val dx = change.position.x - change.previousPosition.x
                            val dy = change.position.y - change.previousPosition.y
                            totalDx += dx
                            totalDy += dy

                            if (!isSingleFingerZoomPanning &&
                                kotlin.math.hypot(totalDx, totalDy) > touchSlopPx
                            ) {
                                isSingleFingerZoomPanning = true
                            }

                            if (isSingleFingerZoomPanning && (dx != 0f || dy != 0f)) {
                                change.consume()
                                coroutineScope.launch {
                                    val w = containerSize.width.toFloat().coerceAtLeast(1f)
                                    val h = containerSize.height.toFloat().coerceAtLeast(1f)
                                    val maxX = (w * (scale.value - 1f)).coerceAtLeast(0f) / 2f
                                    val maxY = (h * (scale.value - 1f)).coerceAtLeast(0f) / 2f
                                    offsetX.snapTo((offsetX.value + dx).coerceIn(-maxX, maxX))
                                    offsetY.snapTo((offsetY.value + dy).coerceIn(-maxY, maxY))
                                }
                            }
                        } else if (pointerCount == 1) {
                            val change = pressed.first()
                            val dx = change.position.x - change.previousPosition.x
                            val dy = change.position.y - change.previousPosition.y
                            totalDx += dx
                            totalDy += dy
                            velocityTracker.addPosition(change.uptimeMillis, change.position)

                            if (verticalLock == VerticalDragLock.UNDECIDED) {
                                if (abs(totalDx) > touchSlopPx || abs(totalDy) > touchSlopPx) {
                                    verticalLock = when {
                                        abs(totalDy) > abs(totalDx) * 1.45f && totalDy > 0f -> {
                                            latestOnLockChanged(true)
                                            VerticalDragLock.VERTICAL_DOWN
                                        }
                                        abs(totalDy) > abs(totalDx) * 1.45f && totalDy < 0f -> {
                                            VerticalDragLock.VERTICAL_UP
                                        }
                                        else -> VerticalDragLock.HORIZONTAL
                                    }
                                }
                            }

                            when (verticalLock) {
                                VerticalDragLock.VERTICAL_DOWN -> {
                                    change.consume()
                                    val clampedY = totalDy.coerceAtLeast(0f)
                                    val progress = (clampedY / (swipeDownDismissPx * 2f)).coerceIn(0f, 1f)
                                    latestOnAlphaChanged((1f - progress * 0.72f).coerceIn(0.25f, 1f))
                                    coroutineScope.launch {
                                        dismissTranslationY.snapTo(clampedY)
                                    }
                                }

                                VerticalDragLock.VERTICAL_UP -> {
                                    if (!swipeUpFired && totalDy < -swipeUpTriggerPx) {
                                        swipeUpFired = true
                                        change.consume()
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        latestOnSwipeUp()
                                    }
                                }

                                else -> Unit
                            }
                        }
                    }

                    // Finalizacion del gesto vertical hacia abajo o reajuste de zoom minimo
                    if (verticalLock == VerticalDragLock.VERTICAL_DOWN) {
                        val velocityY = velocityTracker.calculateVelocity().y
                        val draggedY = dismissTranslationY.value
                        if (draggedY > swipeDownDismissPx || (draggedY > swipeUpTriggerPx && velocityY > 950f)) {
                            coroutineScope.launch {
                                val exitTarget = (containerSize.height.toFloat().coerceAtLeast(600f))
                                latestOnAlphaChanged(0f)
                                dismissTranslationY.animateTo(exitTarget, PixelUpIAMotion.spatialFloatSpring)
                                latestOnSwipeDownDismiss()
                            }
                        } else {
                            latestOnAlphaChanged(1f)
                            latestOnLockChanged(scale.value > 1.03f)
                            coroutineScope.launch {
                                dismissTranslationY.animateTo(0f, PixelUpIAMotion.spatialFloatSpring)
                            }
                        }
                    } else if (scale.value <= 1.04f && scale.value != 1f) {
                        latestOnLockChanged(false)
                        coroutineScope.launch {
                            launch { scale.animateTo(1f, PixelUpIAMotion.spatialFloatSpring) }
                            launch { offsetX.animateTo(0f, PixelUpIAMotion.spatialFloatSpring) }
                            launch { offsetY.animateTo(0f, PixelUpIAMotion.spatialFloatSpring) }
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        containerSize = IntSize(constraints.maxWidth, constraints.maxHeight)

        val dismissFraction = (dismissTranslationY.value / (swipeDownDismissPx * 2.5f)).coerceIn(0f, 1f)
        val effectiveScale = scale.value * (1f - dismissFraction * 0.16f)

        AsyncImage(
            model = imageRequest,
            contentDescription = photo.name,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = effectiveScale,
                    scaleY = effectiveScale,
                    translationX = offsetX.value,
                    translationY = offsetY.value + dismissTranslationY.value
                )
        )
    }
}
