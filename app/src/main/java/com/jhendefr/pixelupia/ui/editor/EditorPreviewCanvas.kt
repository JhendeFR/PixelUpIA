package com.jhendefr.pixelupia.ui.editor

import android.graphics.Bitmap
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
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
import com.jhendefr.pixelupia.ui.theme.PixelUpIAMotion
import kotlinx.coroutines.launch
import java.util.Locale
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
    val coroutineScope = rememberCoroutineScope()
    val primaryHighlightArgb = MaterialTheme.colorScheme.primary.toArgb()

    val latestState by rememberUpdatedState(editState)
    val latestBrushColor by rememberUpdatedState(brushColorArgb)
    val latestBrushWidth by rememberUpdatedState(brushWidthFraction)
    val latestSelectedTextId by rememberUpdatedState(selectedTextId)
    val latestActiveTool by rememberUpdatedState(activeTool)
    val latestIsComparingOriginal by rememberUpdatedState(isComparingOriginal)

    val activePoints = remember { mutableStateListOf<NormalizedPoint>() }

    // Zoom interactivo con pinch-to-zoom dentro del editor (1x .. 4x).
    // Mantener instancias estables sin key(bitmap) para que pointerInput(Unit) nunca quede apuntando a Animatables obsoletos tras Super-Resolucion o Undo/Redo.
    val editorZoom = remember { Animatable(1f) }
    val editorPanX = remember { Animatable(0f) }
    val editorPanY = remember { Animatable(0f) }

    // Al cambiar de imagen base (Super-Resolucion / Undo / Redo) o de herramienta, restablecer zoom suavemente
    LaunchedEffect(bitmap, activeTool) {
        if (editorZoom.value != 1f || editorPanX.value != 0f || editorPanY.value != 0f) {
            launch { editorZoom.animateTo(1f, PixelUpIAMotion.spatialFloatSpring) }
            launch { editorPanX.animateTo(0f, PixelUpIAMotion.spatialFloatSpring) }
            launch { editorPanY.animateTo(0f, PixelUpIAMotion.spatialFloatSpring) }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0E0E12))
            .clipToBounds()
            .pointerInput(Unit) {
                // Pinch-to-zoom y paneo con 2 dedos en pass Initial para funcionar sobre cualquier herramienta sin conflicto
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    var wasMultiTouch = false
                    var singleFingerPanStarted = false
                    var totalDx = 0f
                    var totalDy = 0f
                    val slopPx = with(density) { 10.dp.toPx() }

                    while (true) {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) break
                        if (latestIsComparingOriginal) continue

                        if (pressed.size >= 2) {
                            wasMultiTouch = true
                            val zoom = event.calculateZoom()
                            val pan = event.calculatePan()
                            val centroid = event.calculateCentroid(useCurrent = true)
                            event.changes.forEach { it.consume() }
                            if (zoom != 1f || pan != Offset.Zero) {
                                coroutineScope.launch {
                                    val oldZoom = editorZoom.value
                                    val nextZoom = (oldZoom * zoom).coerceIn(1f, 4f)
                                    val ratio = if (oldZoom > 0f) nextZoom / oldZoom else 1f
                                    val cX = if (centroid != Offset.Unspecified) centroid.x - size.width * 0.5f else 0f
                                    val cY = if (centroid != Offset.Unspecified) centroid.y - size.height * 0.5f else 0f
                                    val maxPanX = (size.width * (nextZoom - 1f)).coerceAtLeast(0f) * 0.5f
                                    val maxPanY = (size.height * (nextZoom - 1f)).coerceAtLeast(0f) * 0.5f
                                    editorZoom.snapTo(nextZoom)
                                    if (nextZoom <= 1.01f) {
                                        editorPanX.snapTo(0f)
                                        editorPanY.snapTo(0f)
                                    } else {
                                        editorPanX.snapTo(
                                            (cX - (cX - editorPanX.value) * ratio + pan.x).coerceIn(-maxPanX, maxPanX)
                                        )
                                        editorPanY.snapTo(
                                            (cY - (cY - editorPanY.value) * ratio + pan.y).coerceIn(-maxPanY, maxPanY)
                                        )
                                    }
                                }
                            }
                        } else if (pressed.size == 1 &&
                            !wasMultiTouch &&
                            editorZoom.value > 1.04f &&
                            latestActiveTool == EditorTool.ADJUSTMENTS
                        ) {
                            val change = pressed.first()
                            val dx = change.position.x - change.previousPosition.x
                            val dy = change.position.y - change.previousPosition.y
                            totalDx += dx
                            totalDy += dy
                            if (!singleFingerPanStarted && hypot(totalDx, totalDy) > slopPx) {
                                singleFingerPanStarted = true
                            }
                            if (singleFingerPanStarted && (dx != 0f || dy != 0f)) {
                                change.consume()
                                coroutineScope.launch {
                                    val maxPanX = (size.width * (editorZoom.value - 1f)).coerceAtLeast(0f) * 0.5f
                                    val maxPanY = (size.height * (editorZoom.value - 1f)).coerceAtLeast(0f) * 0.5f
                                    editorPanX.snapTo((editorPanX.value + dx).coerceIn(-maxPanX, maxPanX))
                                    editorPanY.snapTo((editorPanY.value + dy).coerceIn(-maxPanY, maxPanY))
                                }
                            }
                        }
                    }
                    if (editorZoom.value < 1.04f && editorZoom.value != 1f) {
                        coroutineScope.launch {
                            launch { editorZoom.animateTo(1f, PixelUpIAMotion.spatialFloatSpring) }
                            launch { editorPanX.animateTo(0f, PixelUpIAMotion.spatialFloatSpring) }
                            launch { editorPanY.animateTo(0f, PixelUpIAMotion.spatialFloatSpring) }
                        }
                    }
                }
            }
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        val maxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val maxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        val geom = editState.geometry
        val crop = geom.cropRect.clamped()
        val isFocusedOnCrop = !isComparingOriginal && activeTool != EditorTool.GEOMETRY && !crop.isFull

        val rotatedOdd = geom.rotation90Steps % 2 != 0
        val srcW = if (rotatedOdd) bitmap.height.toFloat() else bitmap.width.toFloat()
        val srcH = if (rotatedOdd) bitmap.width.toFloat() else bitmap.height.toFloat()
        val fullImageAspect = (srcW / srcH.coerceAtLeast(1f)).coerceIn(0.2f, 5f)

        // Si estamos fuera de Geometria y existe un recorte, el lienzo hace foco exclusivamente en el recorte
        val stageAspect = if (isFocusedOnCrop) {
            ((crop.width * fullImageAspect) / crop.height).coerceIn(0.18f, 5.5f)
        } else {
            fullImageAspect
        }

        val stageW: Float
        val stageH: Float
        if (maxW / maxH > stageAspect) {
            stageH = maxH
            stageW = stageH * stageAspect
        } else {
            stageW = maxW
            stageH = stageW / stageAspect
        }

        // Dimensiones completas de la imagen dentro del lienzo (si hay foco en recorte, se escala para llenar exactamente el recorte)
        val contentImageW = if (isFocusedOnCrop) stageW / crop.width else stageW
        val contentImageH = if (isFocusedOnCrop) stageH / crop.height else stageH
        val cropOffsetX = if (isFocusedOnCrop) {
            // Centro de la imagen completa desplazado para que el centro del recorte coincida con el centro del escenario
            (0.5f - (crop.left + crop.width * 0.5f)) * contentImageW
        } else 0f
        val cropOffsetY = if (isFocusedOnCrop) {
            (0.5f - (crop.top + crop.height * 0.5f)) * contentImageH
        } else 0f

        val stageWidthDp = with(density) { stageW.toDp() }
        val stageHeightDp = with(density) { stageH.toDp() }
        val fullImageWidthDp = with(density) { contentImageW.toDp() }
        val fullImageHeightDp = with(density) { contentImageH.toDp() }

        // En modo enfocado en el recorte, el shader AGSL corre sobre el contenedor recortado [0..1]
        // En modo Geometria, el shader AGSL recibe cropBounds para que la vineta siga el recorte en vivo
        val shaderCropBounds = if (isFocusedOnCrop) CropRectNormalized() else crop
        val agslEffect = remember(editState.adjustments, stageW, stageH, shaderCropBounds, isComparingOriginal) {
            if (isComparingOriginal) null
            else EditorAgslShader.createRenderEffectOrNull(
                adjustments = editState.adjustments,
                widthPx = stageW,
                heightPx = stageH,
                cropBounds = shaderCropBounds
            )
        }
        val fallbackFilter = remember(editState.adjustments, agslEffect, isComparingOriginal) {
            if (isComparingOriginal || agslEffect != null) null
            else EditorAgslShader.createFallbackColorFilter(editState.adjustments)
        }

        // Contenedor con pinch-to-zoom del editor aplicado (Compose invierte automaticamente los toques en hijos)
        Box(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = editorZoom.value
                    scaleY = editorZoom.value
                    translationX = editorPanX.value
                    translationY = editorPanY.value
                }
                .size(width = stageWidthDp, height = stageHeightDp)
                .clipToBounds()
        ) {
            // Capa 1: Imagen transformada + AGSL aplicado directamente al area del escenario (vineta en el recorte)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .graphicsLayer {
                        if (agslEffect != null) {
                            renderEffect = agslEffect
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = imageBitmap,
                    contentDescription = "Vista previa de edición",
                    contentScale = ContentScale.Fit,
                    colorFilter = fallbackFilter,
                    modifier = Modifier
                        .requiredSize(width = fullImageWidthDp, height = fullImageHeightDp)
                        .graphicsLayer {
                            translationX = cropOffsetX
                            translationY = cropOffsetY
                            rotationZ = geom.totalRotationDegrees
                            scaleX = if (geom.flipHorizontal) -1f else 1f
                            scaleY = if (geom.flipVertical) -1f else 1f
                            rotationX = geom.perspectiveVertical * 18f
                            rotationY = -geom.perspectiveHorizontal * 18f
                            cameraDistance = 14f * density.density
                        }
                )
            }

            // Fallback de vineta en API < 33: centrada y limitada exactamente al area del recorte
            if (!isComparingOriginal && agslEffect == null && editState.adjustments.vignette > 0.005f) {
                val vigAlpha = (editState.adjustments.vignette * 0.72f).coerceIn(0f, 0.85f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val vLeft = if (isFocusedOnCrop) 0f else crop.left * size.width
                    val vTop = if (isFocusedOnCrop) 0f else crop.top * size.height
                    val vRight = if (isFocusedOnCrop) size.width else crop.right * size.width
                    val vBottom = if (isFocusedOnCrop) size.height else crop.bottom * size.height
                    val vW = (vRight - vLeft).coerceAtLeast(1f)
                    val vH = (vBottom - vTop).coerceAtLeast(1f)
                    clipRect(left = vLeft, top = vTop, right = vRight, bottom = vBottom) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = vigAlpha)),
                                center = Offset(vLeft + vW / 2f, vTop + vH / 2f),
                                radius = hypot(vW, vH) * 0.56f
                            ),
                            topLeft = Offset(vLeft, vTop),
                            size = Size(vW, vH)
                        )
                    }
                }
            }

            // Capa 2: Trazos de dibujo y textos superpuestos (alineados al recorte activo)
            if (!isComparingOriginal) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val overlayLeft = if (isFocusedOnCrop) 0f else crop.left * size.width
                    val overlayTop = if (isFocusedOnCrop) 0f else crop.top * size.height
                    val overlayW = if (isFocusedOnCrop) size.width else crop.width * size.width
                    val overlayH = if (isFocusedOnCrop) size.height else crop.height * size.height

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

                    clipRect(
                        left = overlayLeft,
                        top = overlayTop,
                        right = overlayLeft + overlayW,
                        bottom = overlayTop + overlayH
                    ) {
                        for (stroke in allStrokes) {
                            if (stroke.points.isEmpty()) continue
                            val strokePx = (stroke.strokeWidthFraction * overlayW).coerceAtLeast(2f)
                            val color = Color(stroke.colorArgb)
                            if (stroke.points.size == 1) {
                                val p = stroke.points[0]
                                drawCircle(
                                    color = color,
                                    radius = strokePx / 2f,
                                    center = Offset(overlayLeft + p.x * overlayW, overlayTop + p.y * overlayH)
                                )
                            } else {
                                val path = Path().apply {
                                    val first = stroke.points[0]
                                    moveTo(overlayLeft + first.x * overlayW, overlayTop + first.y * overlayH)
                                    for (i in 1 until stroke.points.size) {
                                        val prev = stroke.points[i - 1]
                                        val curr = stroke.points[i]
                                        quadraticTo(
                                            overlayLeft + prev.x * overlayW,
                                            overlayTop + prev.y * overlayH,
                                            overlayLeft + ((prev.x + curr.x) * 0.5f) * overlayW,
                                            overlayTop + ((prev.y + curr.y) * 0.5f) * overlayH
                                        )
                                    }
                                    val last = stroke.points.last()
                                    lineTo(overlayLeft + last.x * overlayW, overlayTop + last.y * overlayH)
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

                        val baseTextSize = (minOf(overlayW, overlayH) * 0.062f).coerceAtLeast(16f)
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
                                val cx = overlayLeft + item.xFraction * overlayW
                                val cy = overlayTop + item.yFraction * overlayH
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

                                // Resaltado claro y rotacion del texto sobre su centro
                                val isSelectedItem = activeTool == EditorTool.TEXT && item.id == selectedTextId
                                canvas.nativeCanvas.save()
                                if (abs(item.rotationDegrees) >= 0.05f) {
                                    canvas.nativeCanvas.rotate(item.rotationDegrees, cx, cy)
                                }

                                if (isSelectedItem) {
                                    val selPad = 8.dp.toPx()
                                    val selRect = android.graphics.RectF(
                                        boxRect.left - selPad,
                                        boxRect.top - selPad,
                                        boxRect.right + selPad,
                                        boxRect.bottom + selPad
                                    )
                                    val selCorner = textSizePx * 0.36f + 4.dp.toPx()
                                    val tintFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = (primaryHighlightArgb and 0x00FFFFFF) or (0x2A shl 24)
                                        style = Paint.Style.FILL
                                    }
                                    canvas.nativeCanvas.drawRoundRect(selRect, selCorner, selCorner, tintFill)
                                }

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

                                // Doble marco de seleccion (halo oscuro + borde primario + anclas en esquinas)
                                if (isSelectedItem) {
                                    val selPad = 8.dp.toPx()
                                    val selRect = android.graphics.RectF(
                                        boxRect.left - selPad,
                                        boxRect.top - selPad,
                                        boxRect.right + selPad,
                                        boxRect.bottom + selPad
                                    )
                                    val selCorner = textSizePx * 0.36f + 4.dp.toPx()
                                    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = 0xB3000000.toInt()
                                        style = Paint.Style.STROKE
                                        strokeWidth = 5.dp.toPx()
                                    }
                                    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = primaryHighlightArgb
                                        style = Paint.Style.STROKE
                                        strokeWidth = 2.4.dp.toPx()
                                        pathEffect = DashPathEffect(floatArrayOf(12f, 8f), 0f)
                                    }
                                    canvas.nativeCanvas.drawRoundRect(selRect, selCorner, selCorner, haloPaint)
                                    canvas.nativeCanvas.drawRoundRect(selRect, selCorner, selCorner, borderPaint)

                                    val dotRadius = 5.5.dp.toPx()
                                    val dotFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = 0xFFFFFFFF.toInt()
                                        style = Paint.Style.FILL
                                    }
                                    val dotRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                        color = primaryHighlightArgb
                                        style = Paint.Style.STROKE
                                        strokeWidth = 2.dp.toPx()
                                    }
                                    val corners = arrayOf(
                                        selRect.left to selRect.top,
                                        selRect.right to selRect.top,
                                        selRect.left to selRect.bottom,
                                        selRect.right to selRect.bottom
                                    )
                                    for ((px, py) in corners) {
                                        canvas.nativeCanvas.drawCircle(px, py, dotRadius, dotFill)
                                        canvas.nativeCanvas.drawCircle(px, py, dotRadius, dotRing)
                                    }
                                }
                                canvas.nativeCanvas.restore()
                            }
                        }
                    }
                }
            }

            // Capa 3: Gestos especificos de la herramienta activa
            if (!isComparingOriginal) {
                when (activeTool) {
                    EditorTool.GEOMETRY -> {
                        var activeHandle by remember { mutableStateOf(CropHandle.NONE) }
                        val targetAspect = remember(geom.aspectPreset, fullImageAspect) {
                            when (geom.aspectPreset) {
                                AspectRatioPreset.FREE -> null
                                AspectRatioPreset.ORIGINAL -> fullImageAspect
                                else -> geom.aspectPreset.ratio
                            }
                        }

                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(stageW, stageH, targetAspect) {
                                    detectDragGestures(
                                        onDragStart = { start ->
                                            val c = latestState.geometry.cropRect.clamped()
                                            val rect = Rect(
                                                c.left * stageW,
                                                c.top * stageH,
                                                c.right * stageW,
                                                c.bottom * stageH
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
                                            val dx = dragAmount.x / stageW
                                            val dy = dragAmount.y / stageH
                                            val cur = latestState.geometry.cropRect.clamped()
                                            val updated = updateCropWithHandle(
                                                current = cur,
                                                handle = activeHandle,
                                                dx = dx,
                                                dy = dy,
                                                imageAspect = fullImageAspect,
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
                                .pointerInput(stageW, stageH) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        activePoints.clear()
                                        activePoints.add(
                                            NormalizedPoint(
                                                (down.position.x / stageW).coerceIn(0f, 1f),
                                                (down.position.y / stageH).coerceIn(0f, 1f)
                                            )
                                        )
                                        var abortedForPinch = false
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val pressed = event.changes.filter { it.pressed }
                                            if (pressed.isEmpty()) break
                                            if (pressed.size >= 2) {
                                                // Ceder al pinch-to-zoom sin dejar un trazo accidental
                                                abortedForPinch = true
                                                activePoints.clear()
                                                break
                                            }
                                            val change = pressed.first()
                                            if (!change.isConsumed) {
                                                change.consume()
                                                val nx = (change.position.x / stageW).coerceIn(0f, 1f)
                                                val ny = (change.position.y / stageH).coerceIn(0f, 1f)
                                                val last = activePoints.lastOrNull()
                                                if (last == null || hypot(nx - last.x, ny - last.y) > 0.0035f) {
                                                    activePoints.add(NormalizedPoint(nx, ny))
                                                }
                                            }
                                        }
                                        if (!abortedForPinch && activePoints.isNotEmpty()) {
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
                                    }
                                }
                        )
                    }

                    EditorTool.TEXT -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(stageW, stageH) {
                                    detectTapGestures(
                                        onTap = { tap ->
                                            val hit = findHitText(latestState.texts, tap, stageW, stageH)
                                            onSelectText(hit?.id)
                                        },
                                        onDoubleTap = { tap ->
                                            val hit = findHitText(latestState.texts, tap, stageW, stageH)
                                            if (hit != null) {
                                                onEditTextDoubleTap(hit)
                                            }
                                        }
                                    )
                                }
                                .pointerInput(stageW, stageH) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val hit = findHitText(latestState.texts, down.position, stageW, stageH)
                                            ?: return@awaitEachGesture
                                        onSelectText(hit.id)
                                        var didTransform = false
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val pressed = event.changes.filter { it.pressed }
                                            if (pressed.isEmpty()) break
                                            if (pressed.size >= 2) {
                                                // Permitir pinch-to-zoom del lienzo si el usuario usa 2 dedos
                                                break
                                            }
                                            val change = pressed.first()
                                            val dx = change.position.x - change.previousPosition.x
                                            val dy = change.position.y - change.previousPosition.y
                                            if (dx != 0f || dy != 0f) {
                                                didTransform = true
                                                change.consume()
                                                onTransformTextLive(
                                                    hit.id,
                                                    dx / stageW,
                                                    dy / stageH,
                                                    1f
                                                )
                                            }
                                        }
                                        if (didTransform) {
                                            onTransformTextCommit()
                                        }
                                    }
                                }
                        )
                    }

                    EditorTool.ADJUSTMENTS -> {
                        // Doble toque en Ajustes restablece el zoom del editor a 1x
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onDoubleTap = {
                                            if (editorZoom.value > 1.05f) {
                                                coroutineScope.launch {
                                                    launch { editorZoom.animateTo(1f, PixelUpIAMotion.spatialFloatSpring) }
                                                    launch { editorPanX.animateTo(0f, PixelUpIAMotion.spatialFloatSpring) }
                                                    launch { editorPanY.animateTo(0f, PixelUpIAMotion.spatialFloatSpring) }
                                                }
                                            }
                                        }
                                    )
                                }
                        )
                    }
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
                .padding(top = 4.dp)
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

        // Insignia flotante de zoom activo dentro del editor con toque para volver a 1x
        AnimatedVisibility(
            visible = editorZoom.value > 1.05f && !isComparingOriginal,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 4.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable {
                        coroutineScope.launch {
                            launch { editorZoom.animateTo(1f, PixelUpIAMotion.spatialFloatSpring) }
                            launch { editorPanX.animateTo(0f, PixelUpIAMotion.spatialFloatSpring) }
                            launch { editorPanY.animateTo(0f, PixelUpIAMotion.spatialFloatSpring) }
                        }
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ZoomOutMap,
                        contentDescription = "Restablecer zoom",
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = String.format(Locale.US, "%.1fx", editorZoom.value),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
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

    drawRect(
        color = Color.White,
        topLeft = Offset(left, top),
        size = Size(rectW, rectH),
        style = Stroke(width = 2.dp.toPx())
    )

    val gridColor = Color.White.copy(alpha = 0.42f)
    val gridStroke = 1.dp.toPx()
    for (i in 1..2) {
        val x = left + rectW * (i / 3f)
        val y = top + rectH * (i / 3f)
        drawLine(gridColor, Offset(x, top), Offset(x, bottom), strokeWidth = gridStroke)
        drawLine(gridColor, Offset(left, y), Offset(right, y), strokeWidth = gridStroke)
    }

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
    val hitRadius = minOf(width, height) * 0.16f
    return texts.asReversed().firstOrNull { item ->
        val cx = item.xFraction * width
        val cy = item.yFraction * height
        hypot(tap.x - cx, tap.y - cy) <= hitRadius * item.scale.coerceIn(0.8f, 2.2f)
    }
}
