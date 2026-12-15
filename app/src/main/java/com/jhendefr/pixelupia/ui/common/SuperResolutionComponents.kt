package com.jhendefr.pixelupia.ui.common

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Deblur
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jhendefr.pixelupia.domain.model.SuperResolutionCase
import com.jhendefr.pixelupia.domain.model.SuperResolutionModel
import com.jhendefr.pixelupia.domain.model.SuperResolutionOutput
import com.jhendefr.pixelupia.domain.model.SuperResolutionPlan
import com.jhendefr.pixelupia.domain.model.SuperResolutionProgress
import com.jhendefr.pixelupia.domain.model.SuperResolutionStrategy
import com.jhendefr.pixelupia.ui.theme.PixelUpIAMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Icono animado representativo de mejora de resolucion y nitidez (Deblur + halo suave M3).
 */
@Composable
fun AnimatedSuperResolutionIcon(
    modifier: Modifier = Modifier,
    sizeDp: Int = 20
) {
    val transition = rememberInfiniteTransition(label = "SrIconTransition")
    val pulse by transition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "SrIconPulse"
    )
    val haloAlpha by transition.animateFloat(
        initialValue = 0.12f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "SrHaloAlpha"
    )
    val tint by transition.animateColor(
        initialValue = MaterialTheme.colorScheme.primary,
        targetValue = MaterialTheme.colorScheme.tertiary,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "SrIconColor"
    )

    Box(
        modifier = modifier.size((sizeDp + 6).dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size((sizeDp + 6).dp)
                .scale(pulse)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(tint.copy(alpha = haloAlpha), Color.Transparent)
                    ),
                    shape = CircleShape
                )
        )
        Icon(
            imageVector = Icons.Rounded.Deblur,
            contentDescription = null,
            tint = tint,
            modifier = Modifier
                .size(sizeDp.dp)
                .scale(pulse)
        )
    }
}

/**
 * Hoja inferior Material 3 para configurar Super-Resolucion IA:
 * - Selector de modelo: Estandar (Real-ESRGAN General) vs Maxima calidad (UltraSharp).
 * - Manejo automatico de Caso A (reconstruccion directa) y Caso B (imagen de alta resolucion:
 *   optimizar imagen completa con ajuste previo suave o recortar un detalle en el editor).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuperResolutionOptionsSheet(
    plan: SuperResolutionPlan,
    isFromCrop: Boolean,
    onRunModel: (SuperResolutionModel, SuperResolutionStrategy) -> Unit,
    onCropDetailInEditor: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var selectedModel by remember { mutableStateOf(SuperResolutionModel.GENERAL_X4V3) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AnimatedSuperResolutionIcon(sizeDp = 24)
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isFromCrop) "Mejorar recorte con IA" else "Super Resolución IA",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Reconstrucción local de detalles y nitidez",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Seleccion de calidad: Estandar vs Maxima calidad
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Modo de reconstrucción",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )

                SuperResolutionModel.entries.forEach { model ->
                    val isSelected = selectedModel == model
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        border = if (isSelected) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(role = Role.RadioButton) { selectedModel = model }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (model == SuperResolutionModel.GENERAL_X4V3) {
                                            Icons.Rounded.Bolt
                                        } else {
                                            Icons.Rounded.Diamond
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = model.shortLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "· ${model.displayName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = model.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            RadioButton(
                                selected = isSelected,
                                onClick = null
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            if (plan.resolutionCase == SuperResolutionCase.DIRECT_NATIVE_4X) {
                Button(
                    onClick = { onRunModel(selectedModel, SuperResolutionStrategy.NATIVE_4X) },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Rounded.Deblur, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Aplicar ${selectedModel.shortLabel}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                // Caso B: imagen de alta resolucion -> explicacion clara sin ruido numerico
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = "Tu imagen es de alta resolución",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (onCropDetailInEditor != null) {
                                    "Al optimizar la imagen completa, realizaremos un ajuste previo suave para eliminar ruido y reconstruir texturas sin sobrecargar la memoria. Si buscas el máximo detalle en una zona puntual, recórtala primero en el editor."
                                } else {
                                    "Realizaremos un ajuste previo suave antes de eliminar ruido y reconstruir texturas en toda la imagen sin sobrecargar la memoria del dispositivo."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Button(
                    onClick = { onRunModel(selectedModel, SuperResolutionStrategy.DOWNSCALE_TO_1536_THEN_4X) },
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Rounded.Deblur, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Optimizar imagen completa",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (onCropDetailInEditor != null) {
                    FilledTonalButton(
                        onClick = onCropDetailInEditor,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(Icons.Rounded.Crop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Recortar un detalle en el editor",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

/**
 * Dialogo de progreso determinista durante la inferencia por mosaicos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuperResolutionProgressDialog(
    model: SuperResolutionModel,
    progress: SuperResolutionProgress,
    onCancel: () -> Unit
) {
    val animatedFraction by animateFloatAsState(
        targetValue = progress.fraction,
        label = "SrProgressFraction"
    )
    val percent = (animatedFraction * 100f).roundToInt()

    BasicAlertDialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AnimatedSuperResolutionIcon(sizeDp = 28)
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Mejorando Detalles con IA",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${model.shortLabel} · ${model.displayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (progress.totalTiles <= 1 && progress.completedTiles == 0) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        LinearProgressIndicator(
                            progress = { animatedFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = progress.phaseLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$percent%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                TextButton(onClick = onCancel) {
                    Text("Cancelar")
                }
            }
        }
    }
}

/**
 * Comparador interactivo a pantalla completa Antes / Despues con cortina deslizable (1 dedo)
 * y zoom + paneo sincronizado con 2 dedos para inspeccionar detalles finos.
 */
@Composable
fun SuperResolutionCompareDialog(
    output: SuperResolutionOutput,
    primaryActionLabel: String,
    onPrimaryAction: () -> Unit,
    onDismiss: () -> Unit
) {
    var beforeBitmap by remember(output.beforePreviewPath) { mutableStateOf<Bitmap?>(null) }
    var afterBitmap by remember(output.enhancedCachePath) { mutableStateOf<Bitmap?>(null) }
    var splitFraction by remember { mutableFloatStateOf(0.5f) }

    val compareZoom = remember { Animatable(1f) }
    val comparePanX = remember { Animatable(0f) }
    val comparePanY = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(output) {
        compareZoom.snapTo(1f)
        comparePanX.snapTo(0f)
        comparePanY.snapTo(0f)
        withContext(Dispatchers.IO) {
            beforeBitmap = decodePreviewBitmap(output.beforePreviewPath, maxDim = 1800)
            afterBitmap = decodePreviewBitmap(output.enhancedCachePath, maxDim = 2400)
        }
    }

    val seconds = String.format(Locale.US, "%.1f s", output.elapsedMillis / 1000.0)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color(0xFF0E0E12),
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Cabecera
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Descartar", tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Antes y Después",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = "${output.model.shortLabel} · $seconds",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                }

                // Lienzo comparador con cortina deslizable (1 dedo) y zoom/paneo sincronizado (2 dedos)
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val before = beforeBitmap
                    val after = afterBitmap
                    if (before == null || after == null) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    } else {
                        val beforeImg = remember(before) { before.asImageBitmap() }
                        val afterImg = remember(after) { after.asImageBitmap() }
                        val density = LocalDensity.current
                        val imgAspect = (after.width.toFloat() / after.height.coerceAtLeast(1).toFloat()).coerceIn(0.2f, 5f)
                        val maxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                        val maxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                        val boxW: Float
                        val boxH: Float
                        if (maxW / maxH > imgAspect) {
                            boxH = maxH
                            boxW = boxH * imgAspect
                        } else {
                            boxW = maxW
                            boxH = boxW / imgAspect
                        }

                        Box(
                            modifier = Modifier
                                .size(
                                    width = with(density) { boxW.toDp() },
                                    height = with(density) { boxH.toDp() }
                                )
                                .clip(RoundedCornerShape(16.dp))
                                .clipToBounds()
                                .pointerInput(boxW, boxH) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        var wasMultiTouch = false

                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val pressed = event.changes.filter { it.pressed }
                                            if (pressed.isEmpty()) break

                                            if (pressed.size >= 2) {
                                                wasMultiTouch = true
                                                val zoomChange = event.calculateZoom()
                                                val panChange = event.calculatePan()
                                                val centroid = event.calculateCentroid(useCurrent = true)
                                                event.changes.forEach { it.consume() }

                                                if (zoomChange != 1f || panChange != Offset.Zero) {
                                                    coroutineScope.launch {
                                                        val oldZoom = compareZoom.value
                                                        val nextZoom = (oldZoom * zoomChange).coerceIn(1f, 5f)
                                                        val ratio = if (oldZoom > 0f) nextZoom / oldZoom else 1f
                                                        val cX = if (centroid != Offset.Unspecified) centroid.x - boxW * 0.5f else 0f
                                                        val cY = if (centroid != Offset.Unspecified) centroid.y - boxH * 0.5f else 0f
                                                        val maxPanX = (boxW * (nextZoom - 1f)).coerceAtLeast(0f) * 0.5f
                                                        val maxPanY = (boxH * (nextZoom - 1f)).coerceAtLeast(0f) * 0.5f
                                                        compareZoom.snapTo(nextZoom)
                                                        if (nextZoom <= 1.01f) {
                                                            comparePanX.snapTo(0f)
                                                            comparePanY.snapTo(0f)
                                                        } else {
                                                            comparePanX.snapTo(
                                                                (cX - (cX - comparePanX.value) * ratio + panChange.x)
                                                                    .coerceIn(-maxPanX, maxPanX)
                                                            )
                                                            comparePanY.snapTo(
                                                                (cY - (cY - comparePanY.value) * ratio + panChange.y)
                                                                    .coerceIn(-maxPanY, maxPanY)
                                                            )
                                                        }
                                                    }
                                                }
                                            } else if (pressed.size == 1 && !wasMultiTouch) {
                                                val change = pressed.first()
                                                val dx = change.position.x - change.previousPosition.x
                                                if (dx != 0f) {
                                                    change.consume()
                                                    splitFraction = (splitFraction + dx / boxW).coerceIn(0.05f, 0.95f)
                                                }
                                            }
                                        }

                                        if (compareZoom.value < 1.04f && compareZoom.value != 1f) {
                                            coroutineScope.launch {
                                                launch { compareZoom.animateTo(1f, PixelUpIAMotion.spatialFloatSpring) }
                                                launch { comparePanX.animateTo(0f, PixelUpIAMotion.spatialFloatSpring) }
                                                launch { comparePanY.animateTo(0f, PixelUpIAMotion.spatialFloatSpring) }
                                            }
                                        }
                                    }
                                }
                        ) {
                            // Fondo: Despues (IA) con zoom y paneo sincronizado
                            Image(
                                bitmap = afterImg,
                                contentDescription = "Después",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = compareZoom.value
                                        scaleY = compareZoom.value
                                        translationX = comparePanX.value
                                        translationY = comparePanY.value
                                    }
                            )

                            // Cortina izquierda: Antes recortada en coordenadas de pantalla para mantenerse alineada al divisor
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .drawWithContent {
                                        clipRect(right = size.width * splitFraction) {
                                            this@drawWithContent.drawContent()
                                        }
                                    }
                            ) {
                                Image(
                                    bitmap = beforeImg,
                                    contentDescription = "Antes",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = compareZoom.value
                                            scaleY = compareZoom.value
                                            translationX = comparePanX.value
                                            translationY = comparePanY.value
                                        }
                                )
                            }

                            // Linea divisora y tirador central
                            val dividerX = (boxW * splitFraction).roundToInt()
                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(x = dividerX - 1, y = 0) }
                                    .width(2.dp)
                                    .fillMaxHeight()
                                    .background(Color.White.copy(alpha = 0.92f))
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                shadowElevation = 6.dp,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .offset { IntOffset(x = dividerX - with(density) { 20.dp.roundToPx() }, y = 0) }
                                    .size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.CompareArrows,
                                        contentDescription = "Deslizar comparador",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            // Etiquetas Antes / Despues
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.62f),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = "Antes",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = "Después · IA",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }

                            // Insignia flotante de zoom activo con toque para restablecer a 1x
                            androidx.compose.animation.AnimatedVisibility(
                                visible = compareZoom.value > 1.05f,
                                enter = fadeIn(),
                                exit = fadeOut(),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    shadowElevation = 4.dp,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable(role = Role.Button) {
                                            coroutineScope.launch {
                                                launch { compareZoom.animateTo(1f, PixelUpIAMotion.spatialFloatSpring) }
                                                launch { comparePanX.animateTo(0f, PixelUpIAMotion.spatialFloatSpring) }
                                                launch { comparePanY.animateTo(0f, PixelUpIAMotion.spatialFloatSpring) }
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
                                            text = String.format(Locale.US, "%.1fx", compareZoom.value),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Barra de acciones inferiores
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text("Descartar")
                        }
                        Button(
                            onClick = onPrimaryAction,
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(primaryActionLabel, maxLines = 1, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

private fun decodePreviewBitmap(path: String, maxDim: Int): Bitmap? {
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, opts)
    val maxSide = maxOf(opts.outWidth, opts.outHeight).coerceAtLeast(1)
    var sample = 1
    while (maxSide / sample > maxDim) sample *= 2
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeFile(path, decodeOpts)
}
