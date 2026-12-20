package com.jhendefr.pixelupia.ui.about

import android.content.Context
import android.graphics.BitmapFactory
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.ExifInterface
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jhendefr.pixelupia.ui.theme.PixelUpIAMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private const val LEGACY_EASTER_EGG_FILENAME = "pixel_drop_easter_egg_frame.jpg"

private val PIXEL_DROP_ENGLISH_PHRASES = listOf(
    "I am using PixelUp IA",
    "I support Open Source",
    "Android Dev",
    "100% On-Device Edge AI",
    "Material You · Pixel Drop",
    "Zero Cloud · Pure Privacy",
    "Built with Kotlin & Compose"
)

private enum class PlayfulShapeKind {
    SCALLOPED_BLOB,
    ROUNDED_ARC,
    U_MAGNET,
    BICOLOR_PILL,
    WIRE_LOOP,
    FOUR_POINT_STAR,
    SOFT_DOT,
    SQUIGGLE_WAVE,
    LOOP_CURL,
    CHEVRON_BOOMERANG,
    ROUNDED_BAR,
    MINI_X_BLOB
}

private data class ShapeBlueprint(
    val kind: PlayfulShapeKind,
    val homeNx: Float,
    val homeNy: Float,
    val radiusDp: Float,
    val mainColor: Color,
    val accentColor: Color,
    val initialAngle: Float,
    val depth: Float,
    val hasAccent: Boolean = false
)

private class PlayfulBody(
    val kind: PlayfulShapeKind,
    val homeNx: Float,
    val homeNy: Float,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var angle: Float,
    var vAngle: Float,
    val radius: Float,
    val mainColor: Color,
    val accentColor: Color,
    val hasAccent: Boolean,
    val depth: Float,
    val springK: Float,
    val wanderPhase: Float,
    val driftSpeed: Float,
    val driftAmpPx: Float,
    val spinSpeed: Float
)

private class SensorState {
    var baseInitialized = false
    var baseGx = 0f
    var baseGy = 0f
    var tiltX = 0f
    var tiltY = 0f
    var pendingImpulseX = 0f
    var pendingImpulseY = 0f
    var pendingSpin = 0f
    var pendingShake = false
    var lastShakeMs = 0L
}

private data class FloatingPillSpec(
    val initialPhraseIndex: Int,
    val baseRotation: Float,
    val bobPhase: Float,
    val depth: Float
)

private val FLOATING_PILL_SPECS = listOf(
    FloatingPillSpec(initialPhraseIndex = 0, baseRotation = -11f, bobPhase = 0.0f, depth = 0.85f),
    FloatingPillSpec(initialPhraseIndex = 1, baseRotation = 10f, bobPhase = 1.9f, depth = 1.0f),
    FloatingPillSpec(initialPhraseIndex = 2, baseRotation = -8f, bobPhase = 3.7f, depth = 0.95f)
)

// Paleta vibrante estilo Android 12 Pixel Expressive
private object PixelDropPalette {
    val Coral = Color(0xFFEE7658)
    val Peach = Color(0xFFF6B975)
    val BlushPink = Color(0xFFF6A5AA)
    val SageGreen = Color(0xFF8FB48C)
    val CyanTeal = Color(0xFF89D2D0)
    val Lavender = Color(0xFFC7B8EA)
    val TerracottaPlum = Color(0xFF6B3533)
    val DeepCocoa = Color(0xFF5A3E38)
    val ButterYellow = Color(0xFFECD57D)
    val WarmGold = Color(0xFFD9A664)
    val SoftWhite = Color(0xFFF0ECE9)
}

private fun buildPerimeterBlueprints(): List<ShapeBlueprint> = listOf(
    // Franja superior
    ShapeBlueprint(PlayfulShapeKind.BICOLOR_PILL, 0.10f, 0.05f, 24f, PixelDropPalette.BlushPink, PixelDropPalette.TerracottaPlum, -24f, 0.95f),
    ShapeBlueprint(PlayfulShapeKind.ROUNDED_ARC, 0.30f, 0.05f, 26f, PixelDropPalette.BlushPink, PixelDropPalette.Peach, -40f, 1.05f),
    ShapeBlueprint(PlayfulShapeKind.SOFT_DOT, 0.59f, 0.05f, 22f, PixelDropPalette.Peach, PixelDropPalette.Coral, 0f, 0.72f),
    ShapeBlueprint(PlayfulShapeKind.WIRE_LOOP, 0.10f, 0.16f, 29f, PixelDropPalette.SoftWhite, PixelDropPalette.Peach, -12f, 1.1f, true),
    ShapeBlueprint(PlayfulShapeKind.FOUR_POINT_STAR, 0.48f, 0.13f, 18f, PixelDropPalette.TerracottaPlum, PixelDropPalette.Coral, 14f, 0.85f),
    ShapeBlueprint(PlayfulShapeKind.ROUNDED_ARC, 0.62f, 0.15f, 31f, PixelDropPalette.ButterYellow, PixelDropPalette.Peach, -108f, 1.0f),
    ShapeBlueprint(PlayfulShapeKind.U_MAGNET, 0.86f, 0.14f, 28f, PixelDropPalette.DeepCocoa, PixelDropPalette.Peach, -162f, 0.9f, true),
    ShapeBlueprint(PlayfulShapeKind.SCALLOPED_BLOB, 0.31f, 0.24f, 40f, PixelDropPalette.Coral, PixelDropPalette.Peach, 18f, 0.68f),
    ShapeBlueprint(PlayfulShapeKind.MINI_X_BLOB, 0.53f, 0.27f, 16f, PixelDropPalette.CyanTeal, PixelDropPalette.SoftWhite, 12f, 1.15f),
    ShapeBlueprint(PlayfulShapeKind.SCALLOPED_BLOB, 0.74f, 0.24f, 38f, PixelDropPalette.TerracottaPlum, PixelDropPalette.BlushPink, 32f, 0.64f),

    // Borde izquierdo
    ShapeBlueprint(PlayfulShapeKind.SOFT_DOT, 0.07f, 0.31f, 8.5f, PixelDropPalette.BlushPink, PixelDropPalette.Coral, 0f, 1.18f),
    ShapeBlueprint(PlayfulShapeKind.SCALLOPED_BLOB, 0.09f, 0.42f, 36f, PixelDropPalette.SageGreen, PixelDropPalette.CyanTeal, 15f, 0.66f),
    ShapeBlueprint(PlayfulShapeKind.U_MAGNET, 0.08f, 0.53f, 24f, PixelDropPalette.DeepCocoa, PixelDropPalette.WarmGold, -52f, 0.85f),
    ShapeBlueprint(PlayfulShapeKind.BICOLOR_PILL, 0.08f, 0.59f, 22f, PixelDropPalette.BlushPink, PixelDropPalette.Coral, -42f, 1.05f),
    ShapeBlueprint(PlayfulShapeKind.LOOP_CURL, 0.08f, 0.66f, 25f, PixelDropPalette.ButterYellow, PixelDropPalette.Peach, 8f, 1.12f),
    ShapeBlueprint(PlayfulShapeKind.SOFT_DOT, 0.08f, 0.73f, 8.5f, PixelDropPalette.BlushPink, PixelDropPalette.Peach, 0f, 1.2f),

    // Borde derecho
    ShapeBlueprint(PlayfulShapeKind.BICOLOR_PILL, 0.91f, 0.36f, 24f, PixelDropPalette.SageGreen, PixelDropPalette.Peach, 56f, 1.0f),
    ShapeBlueprint(PlayfulShapeKind.FOUR_POINT_STAR, 0.94f, 0.43f, 14f, PixelDropPalette.Coral, PixelDropPalette.Peach, 22f, 1.22f),
    ShapeBlueprint(PlayfulShapeKind.WIRE_LOOP, 0.90f, 0.49f, 27f, PixelDropPalette.SoftWhite, PixelDropPalette.Lavender, 165f, 1.08f, true),
    ShapeBlueprint(PlayfulShapeKind.BICOLOR_PILL, 0.91f, 0.56f, 23f, PixelDropPalette.Lavender, PixelDropPalette.BlushPink, 46f, 0.96f),
    ShapeBlueprint(PlayfulShapeKind.CHEVRON_BOOMERANG, 0.91f, 0.64f, 21f, PixelDropPalette.CyanTeal, PixelDropPalette.SageGreen, -14f, 1.12f),
    ShapeBlueprint(PlayfulShapeKind.SOFT_DOT, 0.91f, 0.71f, 16f, PixelDropPalette.Lavender, PixelDropPalette.BlushPink, 0f, 0.88f),

    // Franja inferior
    ShapeBlueprint(PlayfulShapeKind.SOFT_DOT, 0.42f, 0.77f, 13f, PixelDropPalette.Peach, PixelDropPalette.Coral, 0f, 1.02f),
    ShapeBlueprint(PlayfulShapeKind.SCALLOPED_BLOB, 0.63f, 0.77f, 38f, PixelDropPalette.Coral, PixelDropPalette.Peach, 22f, 0.66f),
    ShapeBlueprint(PlayfulShapeKind.FOUR_POINT_STAR, 0.84f, 0.76f, 17f, PixelDropPalette.BlushPink, PixelDropPalette.SoftWhite, 8f, 1.15f),
    ShapeBlueprint(PlayfulShapeKind.BICOLOR_PILL, 0.12f, 0.84f, 24f, PixelDropPalette.CyanTeal, PixelDropPalette.Peach, -48f, 1.04f),
    ShapeBlueprint(PlayfulShapeKind.BICOLOR_PILL, 0.25f, 0.85f, 24f, PixelDropPalette.Coral, PixelDropPalette.Peach, 36f, 1.0f),
    ShapeBlueprint(PlayfulShapeKind.SQUIGGLE_WAVE, 0.86f, 0.86f, 30f, PixelDropPalette.Coral, PixelDropPalette.BlushPink, -112f, 1.08f),
    ShapeBlueprint(PlayfulShapeKind.SQUIGGLE_WAVE, 0.18f, 0.91f, 33f, PixelDropPalette.Lavender, PixelDropPalette.BlushPink, 16f, 0.96f),
    ShapeBlueprint(PlayfulShapeKind.ROUNDED_BAR, 0.26f, 0.94f, 30f, PixelDropPalette.TerracottaPlum, PixelDropPalette.Coral, -12f, 0.8f),
    ShapeBlueprint(PlayfulShapeKind.ROUNDED_BAR, 0.51f, 0.93f, 30f, PixelDropPalette.WarmGold, PixelDropPalette.Peach, 9f, 0.82f),
    ShapeBlueprint(PlayfulShapeKind.ROUNDED_BAR, 0.75f, 0.93f, 27f, PixelDropPalette.BlushPink, PixelDropPalette.SoftWhite, -11f, 0.86f)
)

/**
 * Easter Egg secreto (10 toques en el logo dentro de "Acerca de la app"):
 * - Estetica Android 12 Pixel Expressive con figuras geometricas flotando libremente
 *   alrededor de todo el perimetro.
 * - Fisica sin gravedad fija: orbita organica + resorte elastico suave + paralaje por
 *   inclinacion, impulsos del giroscopio/sacudida y onda expansiva al tocar.
 * - 4 capsulas inclinadas y translúcidas orbitando las esquinas de la foto central.
 * - Imagen efimera adaptable a cualquier relacion de aspecto (9:16, 1:1, 16:9).
 */
@Composable
fun PixelDropEasterEggScreen(
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val cs = MaterialTheme.colorScheme
    val isDark = cs.surfaceContainerLowest.luminance() < 0.5f

    // Imagen efimera en memoria: se limpia al salir de la pantalla
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var imageAspectRatio by remember { mutableFloatStateOf(0.67f) }

    // Indice de frase independiente para cada una de las 3 capsulas inclinadas
    val pillPhraseIndices = remember {
        mutableStateListOf(
            FLOATING_PILL_SPECS[0].initialPhraseIndex,
            FLOATING_PILL_SPECS[1].initialPhraseIndex,
            FLOATING_PILL_SPECS[2].initialPhraseIndex
        )
    }

    // Limpiar archivo antiguo si existia de versiones previas
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            runCatching { File(context.filesDir, LEGACY_EASTER_EGG_FILENAME).delete() }
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val ratio = withContext(Dispatchers.IO) {
                    readUriAspectRatio(context, uri)
                }
                selectedImageUri = uri
                imageAspectRatio = ratio
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        }
    }

    val openImagePicker = {
        imagePickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    // Sensores con linea base adaptativa (evita que los iconos se caigan a un solo borde)
    val sensorState = remember { SensorState() }
    val bodies = remember { mutableListOf<PlayfulBody>() }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val gravitySensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val gyroSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_GRAVITY, Sensor.TYPE_ACCELEROMETER -> {
                        val rawGx = -event.values[0]
                        val rawGy = event.values[1]
                        if (!sensorState.baseInitialized) {
                            sensorState.baseGx = rawGx
                            sensorState.baseGy = rawGy
                            sensorState.baseInitialized = true
                        } else {
                            // Recentrada muy suave (~5 s) para que siempre floten libres
                            sensorState.baseGx += (rawGx - sensorState.baseGx) * 0.004f
                            sensorState.baseGy += (rawGy - sensorState.baseGy) * 0.004f
                        }
                        val targetTiltX = ((rawGx - sensorState.baseGx) / 6.5f).coerceIn(-1.2f, 1.2f)
                        val targetTiltY = ((rawGy - sensorState.baseGy) / 6.5f).coerceIn(-1.2f, 1.2f)
                        sensorState.tiltX = sensorState.tiltX * 0.84f + targetTiltX * 0.16f
                        sensorState.tiltY = sensorState.tiltY * 0.84f + targetTiltY * 0.16f
                    }

                    Sensor.TYPE_GYROSCOPE -> {
                        val gx = event.values[1]
                        val gy = event.values[0]
                        val gz = event.values[2]
                        sensorState.pendingImpulseX =
                            (sensorState.pendingImpulseX + gx * 95f).coerceIn(-680f, 680f)
                        sensorState.pendingImpulseY =
                            (sensorState.pendingImpulseY + gy * 95f).coerceIn(-680f, 680f)
                        sensorState.pendingSpin =
                            (sensorState.pendingSpin + gz * 36f).coerceIn(-180f, 180f)

                        val rotSpeed = hypot(gx, gy)
                        val nowMs = System.currentTimeMillis()
                        if (rotSpeed > 4.2f && nowMs - sensorState.lastShakeMs > 420L) {
                            sensorState.lastShakeMs = nowMs
                            sensorState.pendingShake = true
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        gravitySensor?.let { sensorManager?.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME) }
        gyroSensor?.let { sensorManager?.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME) }

        onDispose {
            sensorManager?.unregisterListener(listener)
        }
    }

    var stageSize by remember { mutableStateOf(IntSize.Zero) }
    var stageCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var cardCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var cardBounds by remember { mutableStateOf<Rect?>(null) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var elapsedSeconds by remember { mutableFloatStateOf(0f) }

    val updateCardBounds = {
        val sc = stageCoords
        val cc = cardCoords
        if (sc != null && cc != null && sc.isAttached && cc.isAttached) {
            cardBounds = sc.localBoundingBoxOf(cc, clipBounds = false)
        }
    }

    // Funcion para dar un impulso radial divertido desde cualquier punto
    val applyRadialBurst: (Offset, Float) -> Unit = { origin, strength ->
        for (b in bodies) {
            val dx = b.x - origin.x
            val dy = b.y - origin.y
            val dist = hypot(dx, dy).coerceAtLeast(36f)
            val falloff = (260_000f / (dist * dist + 18_000f)).coerceIn(0.45f, 1.55f)
            val force = strength * falloff * (0.75f + b.depth * 0.35f)
            b.vx += (dx / dist) * force
            b.vy += (dy / dist) * force
            b.vAngle += (if (dx >= 0f) 1f else -1f) * (80f + Random.nextFloat() * 70f)
        }
    }

    val blueprints = remember { buildPerimeterBlueprints() }
    val scratchPath = remember { Path() }

    // Bucle fisico 60/120 fps unificado: inicializa figuras y actualiza su movimiento sin gravedad fija
    LaunchedEffect(stageSize) {
        if (stageSize.width <= 0 || stageSize.height <= 0) return@LaunchedEffect

        if (bodies.isEmpty()) {
            val w = stageSize.width.toFloat()
            val h = stageSize.height.toFloat()
            val rng = Random(System.currentTimeMillis())
            blueprints.forEachIndexed { idx, bp ->
                val rPx = with(density) { bp.radiusDp.dp.toPx() }
                bodies.add(
                    PlayfulBody(
                        kind = bp.kind,
                        homeNx = bp.homeNx,
                        homeNy = bp.homeNy,
                        x = bp.homeNx * w,
                        y = bp.homeNy * h,
                        vx = (rng.nextFloat() - 0.5f) * 90f,
                        vy = (rng.nextFloat() - 0.5f) * 90f,
                        angle = bp.initialAngle,
                        vAngle = (rng.nextFloat() - 0.5f) * 18f,
                        radius = rPx,
                        mainColor = bp.mainColor,
                        accentColor = bp.accentColor,
                        hasAccent = bp.hasAccent,
                        depth = bp.depth,
                        springK = 6.2f + rng.nextFloat() * 2.4f,
                        wanderPhase = idx * 0.87f,
                        driftSpeed = 0.55f + rng.nextFloat() * 0.5f,
                        driftAmpPx = with(density) { (16f + rng.nextFloat() * 14f).dp.toPx() },
                        spinSpeed = (if (idx % 2 == 0) 1f else -1f) * (4f + rng.nextFloat() * 10f)
                    )
                )
            }
        }

        val maxTiltPx = with(density) { 42.dp.toPx() }
        val bounce = 0.72f
        val hapticMinSpeed = 340f
        var lastNanos = 0L
        var lastHapticMs = 0L
        var elapsedSec = 0f

        while (true) {
            withFrameNanos { now ->
                if (lastNanos == 0L) {
                    lastNanos = now
                    return@withFrameNanos
                }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.033f)
                lastNanos = now
                elapsedSec += dt

                val w = stageSize.width.toFloat()
                val h = stageSize.height.toFloat()
                val drag = exp(-3.1f * dt)
                val rotDrag = exp(-2.4f * dt)

                val tiltX = sensorState.tiltX
                val tiltY = sensorState.tiltY
                val impX = sensorState.pendingImpulseX
                val impY = sensorState.pendingImpulseY
                val impSpin = sensorState.pendingSpin
                val doShake = sensorState.pendingShake
                sensorState.pendingImpulseX = 0f
                sensorState.pendingImpulseY = 0f
                sensorState.pendingSpin = 0f
                sensorState.pendingShake = false

                if (doShake) {
                    val rng = Random(now)
                    for (b in bodies) {
                        b.vx += (rng.nextFloat() - 0.5f) * 620f
                        b.vy += (rng.nextFloat() - 0.5f) * 620f
                        b.vAngle += (rng.nextFloat() - 0.5f) * 190f
                    }
                }

                var hitWallHard = false
                val rect = cardBounds

                for (b in bodies) {
                    // Deriva orbital suave e independiente para cada figura
                    val driftX = sin(elapsedSec * b.driftSpeed + b.wanderPhase) * b.driftAmpPx +
                            cos(elapsedSec * b.driftSpeed * 0.63f + b.wanderPhase * 1.7f) * (b.driftAmpPx * 0.45f)
                    val driftY = cos(elapsedSec * b.driftSpeed * 0.85f + b.wanderPhase * 1.2f) * b.driftAmpPx +
                            sin(elapsedSec * b.driftSpeed * 0.51f + b.wanderPhase * 2.1f) * (b.driftAmpPx * 0.42f)

                    // Paralaje segun profundidad al inclinar el telefono
                    val targetX = b.homeNx * w + driftX + tiltX * maxTiltPx * b.depth
                    val targetY = b.homeNy * h + driftY + tiltY * maxTiltPx * b.depth

                    // Resorte suave + impulso del giroscopio
                    val ax = (targetX - b.x) * b.springK
                    val ay = (targetY - b.y) * b.springK

                    b.vx = (b.vx + ax * dt + impX * b.depth * 0.42f) * drag
                    b.vy = (b.vy + ay * dt + impY * b.depth * 0.42f) * drag

                    val speed = hypot(b.vx, b.vy)
                    if (speed > 1100f) {
                        val s = 1100f / speed
                        b.vx *= s
                        b.vy *= s
                    }

                    b.x += b.vx * dt
                    b.y += b.vy * dt

                    b.vAngle = (b.vAngle + impSpin * 0.25f) * rotDrag
                    b.angle = (b.angle + (b.spinSpeed + b.vAngle) * dt) % 360f

                    // Permitir que las figuras se asomen en los bordes de la foto sin esconderse en el centro
                    if (rect != null) {
                        val peekInset = b.radius * 0.35f
                        val innerLeft = rect.left + peekInset
                        val innerRight = rect.right - peekInset
                        val innerTop = rect.top + peekInset
                        val innerBottom = rect.bottom - peekInset
                        if (innerRight > innerLeft && innerBottom > innerTop &&
                            b.x in innerLeft..innerRight && b.y in innerTop..innerBottom
                        ) {
                            val dLeft = b.x - innerLeft
                            val dRight = innerRight - b.x
                            val dTop = b.y - innerTop
                            val dBottom = innerBottom - b.y
                            val minD = minOf(dLeft, dRight, dTop, dBottom)
                            val pushForce = 180f * dt
                            when (minD) {
                                dLeft -> b.vx -= pushForce
                                dRight -> b.vx += pushForce
                                dTop -> b.vy -= pushForce
                                else -> b.vy += pushForce
                            }
                        }
                    }

                    // Rebote elastico en bordes de pantalla
                    val pad = b.radius * 0.6f
                    if (b.x < pad) {
                        b.x = pad
                        if (abs(b.vx) > hapticMinSpeed) hitWallHard = true
                        b.vx = abs(b.vx) * bounce
                    } else if (b.x > w - pad) {
                        b.x = w - pad
                        if (abs(b.vx) > hapticMinSpeed) hitWallHard = true
                        b.vx = -abs(b.vx) * bounce
                    }

                    if (b.y < pad) {
                        b.y = pad
                        if (abs(b.vy) > hapticMinSpeed) hitWallHard = true
                        b.vy = abs(b.vy) * bounce
                    } else if (b.y > h - pad) {
                        b.y = h - pad
                        if (abs(b.vy) > hapticMinSpeed) hitWallHard = true
                        b.vy = -abs(b.vy) * bounce
                    }
                }

                // Separacion muy suave entre figuras para mantener fluidez sin vibraciones
                for (i in 0 until bodies.size) {
                    val a = bodies[i]
                    for (j in i + 1 until bodies.size) {
                        val b = bodies[j]
                        val dx = b.x - a.x
                        val dy = b.y - a.y
                        val dist = hypot(dx, dy)
                        val minDist = (a.radius + b.radius) * 0.68f
                        if (dist > 0.001f && dist < minDist) {
                            val nx = dx / dist
                            val ny = dy / dist
                            val push = (minDist - dist) * 1.9f * dt
                            a.vx -= nx * push * 18f
                            a.vy -= ny * push * 18f
                            b.vx += nx * push * 18f
                            b.vy += ny * push * 18f
                        }
                    }
                }

                if (hitWallHard) {
                    val nowMs = System.currentTimeMillis()
                    if (nowMs - lastHapticMs > 110L) {
                        lastHapticMs = nowMs
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }

                elapsedSeconds = elapsedSec
                frameTick = now
            }
        }
    }

    val bgCenter = if (isDark) Color(0xFF1E1311) else cs.surfaceContainerLow
    val bgEdge = if (isDark) Color(0xFF0A0707) else cs.surfaceContainerLowest
    val pillBg = if (isDark) Color(0xFF1F1715).copy(alpha = 0.78f) else cs.surfaceContainerHigh.copy(alpha = 0.88f)
    val pillBorder = if (isDark) Color.White.copy(alpha = 0.14f) else cs.outlineVariant.copy(alpha = 0.55f)
    val pillTextColor = if (isDark) Color(0xFFF3ECE8) else cs.onSurface
    val wireColor = if (isDark) PixelDropPalette.SoftWhite.copy(alpha = 0.88f) else cs.onSurface.copy(alpha = 0.72f)
    val hairlineColor = if (isDark) PixelDropPalette.Coral.copy(alpha = 0.22f) else cs.primary.copy(alpha = 0.18f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(colors = listOf(bgCenter, bgEdge))
            )
            .onSizeChanged { stageSize = it }
            .onGloballyPositioned { coords ->
                stageCoords = coords
                updateCardBounds()
            }
            .pointerInput(Unit) {
                detectTapGestures { tap ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    applyRadialBurst(tap, 520f)
                }
            }
    ) {
        // Capa fisica de figuras estilo Android 12 Pixel + lineas sutiles de fondo
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (frameTick == -1L) return@Canvas

            // Trazos curvos finos decorativos en el fondo
            drawDecorativeHairlines(hairlineColor, scratchPath)

            // Dibujar primero los blobs grandes de fondo y encima los acentos pequenos
            for (pass in 0..1) {
                for (b in bodies) {
                    val isBack = b.depth < 0.84f
                    if ((pass == 0) != isBack) continue
                    translate(left = b.x, top = b.y) {
                        rotate(degrees = b.angle, pivot = Offset.Zero) {
                            drawPlayfulShape(
                                kind = b.kind,
                                radius = b.radius,
                                mainColor = b.mainColor,
                                accentColor = b.accentColor,
                                strokeColor = wireColor,
                                hasAccent = b.hasAccent,
                                scratchPath = scratchPath
                            )
                        }
                    }
                }
            }
        }

        // Interfaz superpuesta: cabecera limpia + marco adaptable + 4 capsulas inclinadas flotando
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Cabecera limpia: solo boton cerrar en esquina superior derecha
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    shape = CircleShape,
                    color = pillBg,
                    border = BorderStroke(1.dp, pillBorder),
                    modifier = Modifier.size(46.dp)
                ) {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cerrar Easter Egg",
                            tint = pillTextColor
                        )
                    }
                }
            }

            // Area central adaptable con margen generoso para las figuras y las 4 capsulas inclinadas
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val maxW = maxWidth
                val maxH = maxHeight
                val ratio = imageAspectRatio.coerceIn(0.45f, 2.1f)

                val targetW: Dp
                val targetH: Dp
                if (selectedImageUri == null) {
                    val side = minOf(maxW * 0.68f, maxH * 0.44f, 265.dp)
                    targetW = side
                    targetH = side
                } else {
                    val availW = maxW * if (ratio > 1.15f) 0.80f else 0.70f
                    val availH = maxH * 0.58f
                    if (availW / availH > ratio) {
                        targetH = availH
                        targetW = availH * ratio
                    } else {
                        targetW = availW
                        targetH = availW / ratio
                    }
                }

                val animW by animateDpAsState(
                    targetValue = targetW,
                    animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow),
                    label = "FrameAdaptiveWidth"
                )
                val animH by animateDpAsState(
                    targetValue = targetH,
                    animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMediumLow),
                    label = "FrameAdaptiveHeight"
                )

                // Recuadro central de la foto
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = if (isDark) Color(0xFF211816).copy(alpha = 0.88f) else cs.surfaceContainerHigh.copy(alpha = 0.90f),
                    border = BorderStroke(
                        width = 1.5.dp,
                        color = if (selectedImageUri != null) {
                            Color.White.copy(alpha = 0.72f)
                        } else {
                            pillBorder.copy(alpha = 0.45f)
                        }
                    ),
                    shadowElevation = 18.dp,
                    modifier = Modifier
                        .size(width = animW, height = animH)
                        .onGloballyPositioned { coords ->
                            cardCoords = coords
                            updateCardBounds()
                        }
                        .clip(RoundedCornerShape(26.dp))
                        .clickable(role = Role.Button, onClick = openImagePicker)
                ) {
                    AnimatedContent(
                        targetState = selectedImageUri,
                        transitionSpec = {
                            (fadeIn(PixelUpIAMotion.effectsFloatSpring) + scaleIn(initialScale = 0.92f))
                                .togetherWith(fadeOut(PixelUpIAMotion.effectsFloatSpring) + scaleOut(targetScale = 0.96f))
                        },
                        label = "EasterEggPhotoContent"
                    ) { uri ->
                        if (uri != null) {
                            AsyncImage(
                                model = uri,
                                contentDescription = "Selected photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = PixelDropPalette.Coral.copy(alpha = 0.20f),
                                    contentColor = PixelDropPalette.Peach,
                                    modifier = Modifier.size(62.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.AddPhotoAlternate,
                                            contentDescription = null,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Tap to pick a photo",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = pillTextColor,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Tilt, shake & tap around",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = pillTextColor.copy(alpha = 0.65f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // 3 capsulas inclinadas y escalonadas orbitando la foto
                val minY = -maxH * 0.5f + 34.dp
                val maxY = maxH * 0.5f - 34.dp
                val pillOffsets = listOf(
                    // Arriba-izquierda: cerca del borde superior de la foto
                    (-(animW * 0.24f).coerceAtMost(maxW * 0.22f)) to (-(animH * 0.5f) - 28.dp).coerceIn(minY, maxY),
                    // Arriba-derecha: escalonada mas arriba para evitar choques en pantallas angostas
                    ((animW * 0.22f).coerceAtMost(maxW * 0.20f)) to (-(animH * 0.5f) - 68.dp).coerceIn(minY, maxY),
                    // Inferior: centrada con ligera inclinacion bajo la foto
                    ((animW * 0.08f).coerceAtMost(maxW * 0.12f)) to ((animH * 0.5f) + 34.dp).coerceIn(minY, maxY)
                )

                val bobAmpPx = with(density) { 4.dp.toPx() }
                val pillTiltPx = with(density) { 10.dp.toPx() }

                FLOATING_PILL_SPECS.forEachIndexed { idx, spec ->
                    val (offX, offY) = pillOffsets[idx]
                    FloatingTiltedPill(
                        text = PIXEL_DROP_ENGLISH_PHRASES[pillPhraseIndices[idx]],
                        backgroundColor = pillBg,
                        borderColor = pillBorder,
                        textColor = pillTextColor,
                        maxWidth = maxW * 0.58f,
                        modifier = Modifier
                            .offset(x = offX, y = offY)
                            .graphicsLayer {
                                val t = elapsedSeconds
                                // Leer frameTick aqui para animar solo en fase de capa (0 recomposiciones)
                                if (frameTick >= 0L) {
                                    translationX = sin(t * 0.85f + spec.bobPhase) * bobAmpPx * 0.7f +
                                            sensorState.tiltX * pillTiltPx * spec.depth
                                    translationY = cos(t * 0.95f + spec.bobPhase) * bobAmpPx +
                                            sensorState.tiltY * pillTiltPx * spec.depth
                                    rotationZ = spec.baseRotation +
                                            sin(t * 0.7f + spec.bobPhase * 1.3f) * 1.9f +
                                            sensorState.tiltX * 2.2f
                                }
                            },
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            pillPhraseIndices[idx] =
                                (pillPhraseIndices[idx] + 1) % PIXEL_DROP_ENGLISH_PHRASES.size
                            val burstOrigin = Offset(
                                x = stageSize.width * 0.5f + with(density) { offX.toPx() },
                                y = stageSize.height * 0.5f + with(density) { offY.toPx() }
                            )
                            applyRadialBurst(burstOrigin, 440f)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingTiltedPill(
    text: String,
    backgroundColor: Color,
    borderColor: Color,
    textColor: Color,
    maxWidth: Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var popped by remember { mutableStateOf(false) }
    val popScale by animateFloatAsState(
        targetValue = if (popped) 1.09f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "PillPopScale"
    )

    LaunchedEffect(popped) {
        if (popped) {
            delay(150L)
            popped = false
        }
    }

    Surface(
        shape = CircleShape,
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 6.dp,
        modifier = modifier
            .widthIn(max = maxWidth)
            .graphicsLayer {
                scaleX = popScale
                scaleY = popScale
            }
            .clip(CircleShape)
            .clickable(role = Role.Button) {
                popped = true
                onClick()
            }
    ) {
        AnimatedContent(
            targetState = text,
            transitionSpec = {
                fadeIn(PixelUpIAMotion.effectsFloatSpring) togetherWith
                        fadeOut(PixelUpIAMotion.effectsFloatSpring)
            },
            label = "FloatingPillText"
        ) { label ->
            Text(
                text = label,
                fontSize = 12.5.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Medium,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
            )
        }
    }
}

private fun DrawScope.drawDecorativeHairlines(
    color: Color,
    scratchPath: Path
) {
    val w = size.width
    val h = size.height
    val sw = 1.4.dp.toPx()

    // Curva suave izquierda
    scratchPath.reset()
    scratchPath.moveTo(-w * 0.05f, h * 0.34f)
    scratchPath.cubicTo(w * 0.16f, h * 0.44f, w * 0.18f, h * 0.62f, -w * 0.04f, h * 0.72f)
    drawPath(scratchPath, color = color, style = Stroke(width = sw, cap = StrokeCap.Round))

    // Curva suave inferior derecha
    scratchPath.reset()
    scratchPath.moveTo(w * 0.56f, h * 0.96f)
    scratchPath.cubicTo(w * 0.60f, h * 0.78f, w * 0.80f, h * 0.84f, w * 0.96f, h * 0.72f)
    drawPath(scratchPath, color = color, style = Stroke(width = sw, cap = StrokeCap.Round))
}

private fun DrawScope.drawPlayfulShape(
    kind: PlayfulShapeKind,
    radius: Float,
    mainColor: Color,
    accentColor: Color,
    strokeColor: Color,
    hasAccent: Boolean,
    scratchPath: Path
) {
    when (kind) {
        PlayfulShapeKind.SCALLOPED_BLOB -> {
            val lobes = 10
            val steps = 96
            scratchPath.reset()
            for (i in 0..steps) {
                val theta = (i.toFloat() / steps) * (2.0 * PI)
                val r = radius * (0.86f + 0.14f * cos(lobes * theta).toFloat())
                val px = (r * cos(theta)).toFloat()
                val py = (r * sin(theta)).toFloat()
                if (i == 0) scratchPath.moveTo(px, py) else scratchPath.lineTo(px, py)
            }
            scratchPath.close()
            drawPath(scratchPath, color = mainColor)
            if (hasAccent) {
                drawCircle(color = accentColor, radius = radius * 0.22f, center = Offset.Zero)
            }
        }

        PlayfulShapeKind.ROUNDED_ARC -> {
            val strokeW = radius * 0.42f
            drawArc(
                color = mainColor,
                startAngle = -140f,
                sweepAngle = 128f,
                useCenter = false,
                topLeft = Offset(-radius * 0.70f, -radius * 0.70f),
                size = Size(radius * 1.40f, radius * 1.40f),
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
            if (hasAccent) {
                val endRad = (-12.0 * PI / 180.0)
                drawCircle(
                    color = accentColor,
                    radius = strokeW * 0.36f,
                    center = Offset(
                        (radius * 0.70f * cos(endRad)).toFloat(),
                        (radius * 0.70f * sin(endRad)).toFloat()
                    )
                )
            }
        }

        PlayfulShapeKind.U_MAGNET -> {
            val strokeW = radius * 0.36f
            val halfW = radius * 0.50f
            scratchPath.reset()
            scratchPath.moveTo(-halfW, -radius * 0.56f)
            scratchPath.lineTo(-halfW, radius * 0.14f)
            scratchPath.cubicTo(-halfW, radius * 0.84f, halfW, radius * 0.84f, halfW, radius * 0.14f)
            scratchPath.lineTo(halfW, -radius * 0.56f)
            drawPath(
                path = scratchPath,
                color = mainColor,
                style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            if (hasAccent) {
                drawCircle(
                    color = accentColor,
                    radius = strokeW * 0.34f,
                    center = Offset(halfW, -radius * 0.56f)
                )
            }
        }

        PlayfulShapeKind.BICOLOR_PILL -> {
            // clipPath garantiza un corte recto perfecto entre los dos colores
            val w = radius * 2.15f
            val h = radius * 0.90f
            scratchPath.reset()
            scratchPath.addRoundRect(
                RoundRect(
                    left = -w * 0.5f,
                    top = -h * 0.5f,
                    right = w * 0.5f,
                    bottom = h * 0.5f,
                    cornerRadius = CornerRadius(h * 0.5f, h * 0.5f)
                )
            )
            clipPath(scratchPath) {
                drawRect(
                    color = mainColor,
                    topLeft = Offset(-w * 0.5f, -h * 0.5f),
                    size = Size(w * 0.5f, h)
                )
                drawRect(
                    color = accentColor,
                    topLeft = Offset(0f, -h * 0.5f),
                    size = Size(w * 0.5f, h)
                )
            }
        }

        PlayfulShapeKind.WIRE_LOOP -> {
            val sw = 1.9.dp.toPx()
            scratchPath.reset()
            scratchPath.moveTo(-radius * 0.62f, radius * 0.42f)
            scratchPath.lineTo(-radius * 0.62f, -radius * 0.25f)
            scratchPath.cubicTo(
                -radius * 0.62f, -radius * 0.82f,
                radius * 0.62f, -radius * 0.82f,
                radius * 0.62f, -radius * 0.15f
            )
            scratchPath.lineTo(radius * 0.62f, radius * 0.28f)
            scratchPath.cubicTo(
                radius * 0.62f, radius * 0.78f,
                -radius * 0.22f, radius * 0.78f,
                -radius * 0.78f, radius * 0.22f
            )
            drawPath(
                path = scratchPath,
                color = strokeColor,
                style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            if (hasAccent) {
                drawCircle(
                    color = accentColor,
                    radius = radius * 0.21f,
                    center = Offset(radius * 0.58f, -radius * 0.35f)
                )
            }
        }

        PlayfulShapeKind.FOUR_POINT_STAR -> {
            val inner = radius * 0.26f
            scratchPath.reset()
            scratchPath.moveTo(0f, -radius)
            scratchPath.quadraticTo(0f, -inner, inner, -inner)
            scratchPath.quadraticTo(inner, 0f, radius, 0f)
            scratchPath.quadraticTo(inner, 0f, inner, inner)
            scratchPath.quadraticTo(0f, inner, 0f, radius)
            scratchPath.quadraticTo(0f, inner, -inner, inner)
            scratchPath.quadraticTo(-inner, 0f, -radius, 0f)
            scratchPath.quadraticTo(-inner, 0f, -inner, -inner)
            scratchPath.quadraticTo(0f, -inner, 0f, -radius)
            scratchPath.close()
            drawPath(scratchPath, color = mainColor)
        }

        PlayfulShapeKind.SOFT_DOT -> {
            drawCircle(color = mainColor, radius = radius, center = Offset.Zero)
        }

        PlayfulShapeKind.SQUIGGLE_WAVE -> {
            val sw = radius * 0.28f
            scratchPath.reset()
            scratchPath.moveTo(-radius * 0.95f, radius * 0.25f)
            scratchPath.cubicTo(
                -radius * 0.60f, -radius * 0.70f,
                -radius * 0.25f, radius * 0.70f,
                0f, -radius * 0.10f
            )
            scratchPath.cubicTo(
                radius * 0.25f, -radius * 0.85f,
                radius * 0.62f, radius * 0.65f,
                radius * 0.95f, -radius * 0.20f
            )
            drawPath(
                path = scratchPath,
                color = mainColor,
                style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        PlayfulShapeKind.LOOP_CURL -> {
            val sw = radius * 0.24f
            scratchPath.reset()
            scratchPath.moveTo(-radius * 0.85f, radius * 0.35f)
            scratchPath.cubicTo(
                -radius * 0.35f, -radius * 0.80f,
                radius * 0.45f, -radius * 0.75f,
                radius * 0.20f, -radius * 0.05f
            )
            scratchPath.cubicTo(
                -radius * 0.05f, radius * 0.60f,
                -radius * 0.55f, radius * 0.20f,
                -radius * 0.05f, -radius * 0.25f
            )
            scratchPath.cubicTo(
                radius * 0.35f, -radius * 0.55f,
                radius * 0.85f, -radius * 0.15f,
                radius * 0.78f, radius * 0.45f
            )
            drawPath(
                path = scratchPath,
                color = mainColor,
                style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        PlayfulShapeKind.CHEVRON_BOOMERANG -> {
            val sw = radius * 0.40f
            scratchPath.reset()
            scratchPath.moveTo(-radius * 0.48f, -radius * 0.62f)
            scratchPath.lineTo(radius * 0.42f, 0f)
            scratchPath.lineTo(-radius * 0.48f, radius * 0.62f)
            drawPath(
                path = scratchPath,
                color = mainColor,
                style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        PlayfulShapeKind.ROUNDED_BAR -> {
            val w = radius * 2.55f
            val h = radius * 0.58f
            drawRoundRect(
                color = mainColor,
                topLeft = Offset(-w * 0.5f, -h * 0.5f),
                size = Size(w, h),
                cornerRadius = CornerRadius(h * 0.5f, h * 0.5f)
            )
        }

        PlayfulShapeKind.MINI_X_BLOB -> {
            val sw = radius * 0.56f
            val d = radius * 0.58f
            drawLine(mainColor, Offset(-d, -d), Offset(d, d), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(mainColor, Offset(d, -d), Offset(-d, d), strokeWidth = sw, cap = StrokeCap.Round)
        }
    }
}

private fun readUriAspectRatio(context: Context, uri: Uri): Float {
    return runCatching {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        }
        var w = opts.outWidth.coerceAtLeast(1)
        var h = opts.outHeight.coerceAtLeast(1)
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val orientation = ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
            if (orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
                orientation == ExifInterface.ORIENTATION_ROTATE_270 ||
                orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
                orientation == ExifInterface.ORIENTATION_TRANSVERSE
            ) {
                val tmp = w
                w = h
                h = tmp
            }
        }
        (w.toFloat() / h.toFloat()).coerceIn(0.45f, 2.1f)
    }.getOrDefault(0.67f)
}
