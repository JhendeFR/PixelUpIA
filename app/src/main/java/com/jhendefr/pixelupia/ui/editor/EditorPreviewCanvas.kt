package com.jhendefr.pixelupia.ui.editor

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jhendefr.pixelupia.domain.model.AspectRatioPreset
import com.jhendefr.pixelupia.domain.model.CropRectNormalized
import com.jhendefr.pixelupia.domain.model.DrawingStroke
import com.jhendefr.pixelupia.domain.model.EditState
import com.jhendefr.pixelupia.domain.model.NormalizedPoint
import com.jhendefr.pixelupia.domain.model.TextOverlayItem
import kotlin.math.abs
import kotlin.math.hypot

private enum class CropHandle {
    NONE, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT, MOVE
}

@Composable
fun EditorPreviewCanvas(
    bitmap: Bitmap,
    editState: EditState,
    activeTool: EditorTool,
    isComparingOriginal: Boolean,
    brushColorArgb: Int,
    brushWidthFraction: Float,
    selectedTextId: Long?,
    onCropChangeLive: (CropRectNormalized) -> Unit,
    onCropCommit: () -> Unit,
    onStrokeFinished: (DrawingStroke) -> Unit,
    onSelectText: (Long?) -> Unit,
    onEditTextDoubleTap: (TextOverlayItem) -> Unit,
    onTransformTextLive: (id: Long, dxFrac: Float, dyFrac: Float, scaleFactor: Float) -> Unit,
    onTransformTextCommit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    val density = LocalDensity.current

    val latestState by rememberUpdatedState(editState)
    val latestBrushColor by rememberUpdatedState(brushColorArgb)
    val latestBrushWidth by rememberUpdatedState(brushWidthFraction)
    val latestSelectedTextId by rememberUpdatedState(selectedTextId)

    val activePoints = remember { mutableStateListOf<NormalizedPoint>() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0E0E12))
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        val maxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val maxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        val rotatedOdd = editState.geometry.rotation90Steps % 2 != 0
        val srcW = if (rotatedOdd) bitmap.height.toFloat() else bitmap.width.toFloat()
        val srcH = if (rotatedOdd) bitmap.width.toFloat() else bitmap.height.toFloat()
        val aspect = (srcW / srcH.coerceAtLeast(1f)).coerceIn(0.2f, 5f)

        val fitW: Float
        val fitH: Float
        if (maxW / maxH > aspect) {
            fitH = maxH
            fitW = fitH * aspect
        } else {
            fitW = maxW
            fitH = fitW / aspect
        }

        val boxWidthDp = with(density) { fitW.toDp() }
        val boxHeightDp = with(density) { fitH.toDp() }

        val agslEffect = remember(editState.adjustments, fitW, fitH, isComparingOriginal) {
            if (isComparingOriginal) null
            else EditorAgslShader.createRenderEffectOrNull(editState.adjustments, fitW, fitH)
        }
        val fallbackFilter = remember(editState.adjustments, agslEffect, isComparingOriginal) {
            if (isComparingOriginal || agslEffect != null) null
            else EditorAgslShader.createFallbackColorFilter(editState.adjustments)
        }

        Box(
            modifier = Modifier
                .size(width = boxWidthDp, height = boxHeightDp)
                .clipToBounds()
        ) {
            // Capa 1: Imagen con transformaciones geometricas y ajustes GPU en tiempo real
            val geom = editState.geometry
            Image(
                bitmap = imageBitmap,
                contentDescription = "Vista previa de edición",
                contentScale = ContentScale.Fit,
                colorFilter = fallbackFilter,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationZ = geom.totalRotationDegrees
                        scaleX = if (geom.flipHorizontal) -1f else 1f
                        scaleY = if (geom.flipVertical) -1f else 1f
                        rotationX = geom.perspectiveVertical * 18f
                        rotationY = -geom.perspectiveHorizontal * 18f
                        cameraDistance = 14f * density.density
                        if (agslEffect != null) {
                            renderEffect = agslEffect
                        }
                    }
            )

            // Fallback de vineta en tiempo real para API < 33 (cuando AGSL no esta activo)
            if (!isComparingOriginal && agslEffect == null && editState.adjustments.vignette > 0.005f) {
                val vigAlpha = (editState.adjustments.vignette * 0.72f).coerceIn(0f, 0.85f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = vigAlpha)),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = hypot(size.width, size.height) * 0.56f
                        )
                    )
                }
            }

            // Capa 2: Sombreado de recorte activo fuera de la pestana Geometria
            if (!isComparingOriginal && !geom.cropRect.isFull && activeTool != EditorTool.GEOMETRY) {
                val crop = geom.cropRect.clamped()
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCropScrim(crop, size, drawHandles = false)
                }
            }

            // Capa 3: Trazos de dibujo a mano alzada y textos superpuestos
            if (!isComparingOriginal) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val allStrokes = if (activePoints.isNotEmpty()) {
                        editState.strokes + DrawingStroke(
                            id = -1L,
                            points = activePoints.toList(),
                            colorArgb = brushColorArgb,
                            strokeWidthFraction = brushWidthFraction
                        )
                    } else {
                        editState.strokes
                    }

                    for (stroke in allStrokes) {
                        if (stroke.points.isEmpty()) continue
                        val strokePx = (stroke.strokeWidthFraction * size.width).coerceAtLeast(2f)
                        val color = Color(stroke.colorArgb)
                        if (stroke.points.size == 1) {
                            val p = stroke.points[0]
                            drawCircle(
                                color = color,
                                radius = strokePx / 2f,
                                center = Offset(p.x * size.width, p.y * size.height)
                            )
                        } else {
                            val path = Path().apply {
                                val first = stroke.points[0]
                                moveTo(first.x * size.width, first.y * size.height)
                                for (i in 1 until stroke.points.size) {
                                    val prev = stroke.points[i - 1]
                                    val curr = stroke.points[i]
                                    quadraticTo(
                                        prev.x * size.width,
                                        prev.y * size.height,
                                        ((prev.x + curr.x) * 0.5f) * size.width,
                                        ((prev.y + curr.y) * 0.5f) * size.height
                                    )
                                }
                                val last = stroke.points.last()
                                lineTo(last.x * size.width, last.y * size.height)
                            }
                            drawPath(
                                path = path,
                                color = color,
                                style = Stroke(
                                    width = strokePx,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }

                    // Render de textos superpuestos (exactamente igual al exportador)
                    val baseTextSize = (minOf(size.width, size.height) * 0.062f).coerceAtLeast(16f)
                    drawIntoCanvas { canvas ->
                        for (item in editState.texts) {
                            if (item.text.isBlank()) continue
                            val textSizePx = baseTextSize * item.scale.coerceIn(0.45f, 3.5f)
                            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = item.textColorArgb
                                textSize = textSizePx
                                typeface = Typeface.DEFAULT_BOLD
                                textAlign = Paint.Align.CENTER
                            }
                            val cx = item.xFraction * size.width
                            val cy = item.yFraction * size.height
                            val fm = fillPaint.fontMetrics
                            val baselineY = cy - (fm.ascent + fm.descent) * 0.5f
                            val measuredW = fillPaint.measureText(item.text)
                            val padH = textSizePx * 0.45f
                            val padV = textSizePx * 0.28f
                            val boxRect = android.graphics.RectF(
                                cx - measuredW / 2f - padH,
                                baselineY + fm.ascent - padV,
                                cx + measuredW / 2f + padH,
                                baselineY + fm.descent + padV
                            )

                            item.backgroundColorArgb?.let { bg ->
                                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    color = bg
                                    style = Paint.Style.FILL
                                }
                                canvas.nativeCanvas.drawRoundRect(
                                    boxRect,
                                    textSizePx * 0.32f,
                                    textSizePx * 0.32f,
                                    bgPaint
                                )
                            }

                            item.strokeColorArgb?.let { border ->
                                val outlinePaint = Paint(fillPaint).apply {
                                    color = border
                                    style = Paint.Style.STROKE
                                    strokeWidth = (textSizePx * 0.11f).coerceAtLeast(2f)
                                    strokeJoin = Paint.Join.ROUND
                                }
                                canvas.nativeCanvas.drawText(item.text, cx, baselineY, outlinePaint)
                            }

                            canvas.nativeCanvas.drawText(item.text, cx, baselineY, fillPaint)

                            // Marco punteado de seleccion en modo Texto
                            if (activeTool == EditorTool.TEXT && item.id == selectedTextId) {
                                val selPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                    color = 0xFFFFFFFF.toInt()
                                    style = Paint.Style.STROKE
                                    strokeWidth = 3f
                                }
                                canvas.nativeCanvas.drawRoundRect(
                                    boxRect,
                                    textSizePx * 0.32f,
                                    textSizePx * 0.32f,
                                    selPaint
                                )
                            }
                        }
                    }
                }
            }

            // Capa 4: Gestos interactivos segun la herramienta activa
            if (!isComparingOriginal) {
                when (activeTool) {
                    EditorTool.GEOMETRY -> {
                        val crop = editState.geometry.cropRect.clamped()
                        var activeHandle by remember { mutableStateOf(CropHandle.NONE) }
                        val targetAspect = remember(editState.geometry.aspectPreset, aspect) {
                            when (editState.geometry.aspectPreset) {
                                AspectRatioPreset.FREE -> null
                                AspectRatioPreset.ORIGINAL -> aspect
                                else -> editState.geometry.aspectPreset.ratio
                            }
                        }

                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(fitW, fitH, targetAspect) {
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            val c = latestState.geometry.cropRect.clamped()
                                            val rect = Rect(
                                                c.left * fitW,
                                                c.top * fitH,
                                                c.right * fitW,
                                                c.bottom * fitH
                                            )
                                            val cornerRadius = 44.dp.toPx()
                                            activeHandle = when {
                                                hypot(start.x - rect.left, start.y - rect.top) <= cornerRadius -> CropHandle.TOP_LEFT
                                                hypot(start.x - rect.right, start.y - rect.top) <= cornerRadius -> CropHandle.TOP_RIGHT
                                                hypot(start.x - rect.left, start.y - rect.bottom) <= cornerRadius -> CropHandle.BOTTOM_LEFT
                                                hypot(start.x - rect.right, start.y - rect.bottom) <= cornerRadius -> CropHandle.BOTTOM_RIGHT
                                                rect.contains(start) -> CropHandle.MOVE
                                                else -> CropHandle.NONE
                                            }
                                        },
                                        onDragEnd = {
                                            activeHandle = CropHandle.NONE
                                            onCropCommit()
                                        },
                                        onDragCancel = {
                                            activeHandle = CropHandle.NONE
                                            onCropCommit()
                                        },
                                        onDrag = { change, dragAmount ->
                                            if (activeHandle == CropHandle.NONE) return@detectDragGestures
                                            change.consume()
                                            val dx = dragAmount.x / fitW
                                            val dy = dragAmount.y / fitH
                                            val cur = latestState.geometry.cropRect.clamped()
                                            val updated = updateCropWithHandle(
                                                current = cur,
                                                handle = activeHandle,
                                                dx = dx,
                                                dy = dy,
                                                imageAspect = aspect,
                                                lockedAspect = targetAspect
                                            )
                                            onCropChangeLive(updated)
                                        }
                                    )
                                }
                        ) {
                            drawCropScrim(crop, size, drawHandles = true)
                        }
                    }

                    EditorTool.DRAW -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(fitW, fitH) {
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            activePoints.clear()
                                            activePoints.add(
                                                NormalizedPoint(
                                                    (start.x / fitW).coerceIn(0f, 1f),
                                                    (start.y / fitH).coerceIn(0f, 1f)
                                                )
                                            )
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            val pos = change.position
                                            val nx = (pos.x / fitW).coerceIn(0f, 1f)
                                            val ny = (pos.y / fitH).coerceIn(0f, 1f)
                                            val last = activePoints.lastOrNull()
                                            if (last == null || hypot(nx - last.x, ny - last.y) > 0.004f) {
                                                activePoints.add(NormalizedPoint(nx, ny))
                                            }
                                        },
                                        onDragEnd = {
                                            if (activePoints.isNotEmpty()) {
                                                onStrokeFinished(
                                                    DrawingStroke(
                                                        id = 0L,
                                                        points = activePoints.toList(),
                                                        colorArgb = latestBrushColor,
                                                        strokeWidthFraction = latestBrushWidth
                                                    )
                                                )
                                                activePoints.clear()
                                            }
                                        },
                                        onDragCancel = {
                                            activePoints.clear()
                                        }
                                    )
                                }
                        )
                    }

                    EditorTool.TEXT -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(fitW, fitH) {
                                    detectTapGestures(
                                        onTap = { tap ->
                                            val hit = findHitText(latestState.texts, tap, fitW, fitH)
                                            onSelectText(hit?.id)
                                        },
                                        onDoubleTap = { tap ->
                                            val hit = findHitText(latestState.texts, tap, fitW, fitH)
                                            if (hit != null) {
                                                onEditTextDoubleTap(hit)
                                            }
                                        }
                                    )
                                }
                                .pointerInput(fitW, fitH) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val hit = findHitText(latestState.texts, down.position, fitW, fitH)
                                            ?: latestState.texts.firstOrNull { it.id == latestSelectedTextId }
                                            ?: return@awaitEachGesture
                                        onSelectText(hit.id)
                                        var didTransform = false
                                        do {
                                            val event = awaitPointerEvent()
                                            val pan = event.calculatePan()
                                            val zoom = event.calculateZoom()
                                            if (pan != Offset.Zero || abs(zoom - 1f) > 0.002f) {
                                                didTransform = true
                                                onTransformTextLive(
                                                    hit.id,
                                                    pan.x / fitW,
                                                    pan.y / fitH,
                                                    zoom
                                                )
                                                event.changes.forEach { it.consume() }
                                            }
                                        } while (event.changes.any { it.pressed })
                                        if (didTransform) {
                                            onTransformTextCommit()
                                        }
                                    }
                                }
                        )
                    }

                    EditorTool.ADJUSTMENTS -> Unit
                }
            }
        }

        // Insignia flotante al mantener presionado "Ver original"
        AnimatedVisibility(
            visible = isComparingOriginal,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.92f),
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                shadowElevation = 4.dp
            ) {
                Text(
                    text = "Original",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCropScrim(
    crop: CropRectNormalized,
    canvasSize: Size,
    drawHandles: Boolean
) {
    val left = crop.left * canvasSize.width
    val top = crop.top * canvasSize.height
    val right = crop.right * canvasSize.width
    val bottom = crop.bottom * canvasSize.height
    val rectW = (right - left).coerceAtLeast(1f)
    val rectH = (bottom - top).coerceAtLeast(1f)

    val scrim = Color.Black.copy(alpha = if (drawHandles) 0.58f else 0.72f)
    drawRect(color = scrim, topLeft = Offset.Zero, size = Size(canvasSize.width, top))
    drawRect(color = scrim, topLeft = Offset(0f, bottom), size = Size(canvasSize.width, canvasSize.height - bottom))
    drawRect(color = scrim, topLeft = Offset(0f, top), size = Size(left, rectH))
    drawRect(color = scrim, topLeft = Offset(right, top), size = Size(canvasSize.width - right, rectH))

    if (!drawHandles) return

    // Borde principal del area de recorte
    drawRect(
        color = Color.White,
        topLeft = Offset(left, top),
        size = Size(rectW, rectH),
        style = Stroke(width = 2.dp.toPx())
    )

    // Regla de tercios
    val gridColor = Color.White.copy(alpha = 0.42f)
    val gridStroke = 1.dp.toPx()
    for (i in 1..2) {
        val x = left + rectW * (i / 3f)
        val y = top + rectH * (i / 3f)
        drawLine(gridColor, Offset(x, top), Offset(x, bottom), strokeWidth = gridStroke)
        drawLine(gridColor, Offset(left, y), Offset(right, y), strokeWidth = gridStroke)
    }

    // Asas en L en las 4 esquinas
    val handleLen = 20.dp.toPx().coerceAtMost(minOf(rectW, rectH) * 0.35f)
    val handleStroke = 4.dp.toPx()
    drawLine(Color.White, Offset(left, top), Offset(left + handleLen, top), handleStroke, cap = StrokeCap.Round)
    drawLine(Color.White, Offset(left, top), Offset(left, top + handleLen), handleStroke, cap = StrokeCap.Round)

    drawLine(Color.White, Offset(right, top), Offset(right - handleLen, top), handleStroke, cap = StrokeCap.Round)
    drawLine(Color.White, Offset(right, top), Offset(right, top + handleLen), handleStroke, cap = StrokeCap.Round)

    drawLine(Color.White, Offset(left, bottom), Offset(left + handleLen, bottom), handleStroke, cap = StrokeCap.Round)
    drawLine(Color.White, Offset(left, bottom), Offset(left, bottom - handleLen), handleStroke, cap = StrokeCap.Round)

    drawLine(Color.White, Offset(right, bottom), Offset(right - handleLen, bottom), handleStroke, cap = StrokeCap.Round)
    drawLine(Color.White, Offset(right, bottom), Offset(right, bottom - handleLen), handleStroke, cap = StrokeCap.Round)
}

private fun updateCropWithHandle(
    current: CropRectNormalized,
    handle: CropHandle,
    dx: Float,
    dy: Float,
    imageAspect: Float,
    lockedAspect: Float?
): CropRectNormalized {
    val minSize = 0.14f
    if (handle == CropHandle.MOVE) {
        val w = current.width
        val h = current.height
        val newLeft = (current.left + dx).coerceIn(0f, 1f - w)
        val newTop = (current.top + dy).coerceIn(0f, 1f - h)
        return CropRectNormalized(newLeft, newTop, newLeft + w, newTop + h)
    }

    var l = current.left
    var t = current.top
    var r = current.right
    var b = current.bottom

    when (handle) {
        CropHandle.TOP_LEFT -> {
            l = (l + dx).coerceIn(0f, r - minSize)
            t = (t + dy).coerceIn(0f, b - minSize)
        }
        CropHandle.TOP_RIGHT -> {
            r = (r + dx).coerceIn(l + minSize, 1f)
            t = (t + dy).coerceIn(0f, b - minSize)
        }
        CropHandle.BOTTOM_LEFT -> {
            l = (l + dx).coerceIn(0f, r - minSize)
            b = (b + dy).coerceIn(t + minSize, 1f)
        }
        CropHandle.BOTTOM_RIGHT -> {
            r = (r + dx).coerceIn(l + minSize, 1f)
            b = (b + dy).coerceIn(t + minSize, 1f)
        }
        else -> Unit
    }

    if (lockedAspect != null) {
        // Mantener relacion de aspecto exacta: (widthNorm * imageAspect) / heightNorm == lockedAspect
        val desiredW = (r - l).coerceAtLeast(minSize)
        val requiredH = (desiredW * imageAspect / lockedAspect).coerceIn(minSize, 1f)
        val actualW = (requiredH * lockedAspect / imageAspect).coerceIn(minSize, 1f)
        when (handle) {
            CropHandle.TOP_LEFT -> {
                l = (r - actualW).coerceIn(0f, r - minSize)
                t = (b - requiredH).coerceIn(0f, b - minSize)
            }
            CropHandle.TOP_RIGHT -> {
                r = (l + actualW).coerceIn(l + minSize, 1f)
                t = (b - requiredH).coerceIn(0f, b - minSize)
            }
            CropHandle.BOTTOM_LEFT -> {
                l = (r - actualW).coerceIn(0f, r - minSize)
                b = (t + requiredH).coerceIn(t + minSize, 1f)
            }
            CropHandle.BOTTOM_RIGHT -> {
                r = (l + actualW).coerceIn(l + minSize, 1f)
                b = (t + requiredH).coerceIn(t + minSize, 1f)
            }
            else -> Unit
        }
    }

    return CropRectNormalized(l, t, r, b).clamped()
}

private fun findHitText(
    texts: List<TextOverlayItem>,
    tap: Offset,
    width: Float,
    height: Float
): TextOverlayItem? {
    val hitRadius = minOf(width, height) * 0.14f
    return texts.asReversed().firstOrNull { item ->
        val cx = item.xFraction * width
        val cy = item.yFraction * height
        hypot(tap.x - cx, tap.y - cy) <= hitRadius * item.scale.coerceIn(0.8f, 2f)
    }
}
