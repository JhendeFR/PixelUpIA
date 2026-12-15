package com.jhendefr.pixelupia.domain.model

import android.content.IntentSender

enum class AspectOrientation {
    NEUTRAL,
    PORTRAIT,
    LANDSCAPE
}

enum class AspectRatioPreset(
    val label: String,
    val ratio: Float?,
    val orientation: AspectOrientation = AspectOrientation.NEUTRAL
) {
    FREE("Libre", null, AspectOrientation.NEUTRAL),
    ORIGINAL("Original", -1f, AspectOrientation.NEUTRAL),
    SQUARE("1:1", 1f, AspectOrientation.NEUTRAL),
    // Verticales (retrato)
    PORTRAIT_4_5("4:5", 4f / 5f, AspectOrientation.PORTRAIT),
    PORTRAIT_3_4("3:4", 3f / 4f, AspectOrientation.PORTRAIT),
    PORTRAIT_5_7("5:7", 5f / 7f, AspectOrientation.PORTRAIT),
    PORTRAIT_2_3("2:3", 2f / 3f, AspectOrientation.PORTRAIT),
    PORTRAIT_3_5("3:5", 3f / 5f, AspectOrientation.PORTRAIT),
    PORTRAIT_9_16("9:16", 9f / 16f, AspectOrientation.PORTRAIT),
    // Horizontales (paisaje)
    LANDSCAPE_5_4("5:4", 5f / 4f, AspectOrientation.LANDSCAPE),
    LANDSCAPE_4_3("4:3", 4f / 3f, AspectOrientation.LANDSCAPE),
    LANDSCAPE_7_5("7:5", 7f / 5f, AspectOrientation.LANDSCAPE),
    LANDSCAPE_3_2("3:2", 3f / 2f, AspectOrientation.LANDSCAPE),
    LANDSCAPE_5_3("5:3", 5f / 3f, AspectOrientation.LANDSCAPE),
    LANDSCAPE_16_9("16:9", 16f / 9f, AspectOrientation.LANDSCAPE)
}

/**
 * Rectangulo de recorte normalizado en coordenadas [0f..1f] relativas a la imagen transformada.
 */
data class CropRectNormalized(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f
) {
    val width: Float get() = (right - left).coerceAtLeast(0.05f)
    val height: Float get() = (bottom - top).coerceAtLeast(0.05f)
    val isFull: Boolean get() = left <= 0.001f && top <= 0.001f && right >= 0.999f && bottom >= 0.999f

    fun clamped(): CropRectNormalized {
        val minSize = 0.08f
        val l = left.coerceIn(0f, 1f - minSize)
        val t = top.coerceIn(0f, 1f - minSize)
        val r = right.coerceIn(l + minSize, 1f)
        val b = bottom.coerceIn(t + minSize, 1f)
        return CropRectNormalized(l, t, r, b)
    }
}

data class GeometryEdit(
    val aspectPreset: AspectRatioPreset = AspectRatioPreset.FREE,
    val cropRect: CropRectNormalized = CropRectNormalized(),
    /** Pasos de rotacion rapida de 90 grados a la derecha (0, 90, 180, 270). */
    val rotation90Steps: Int = 0,
    /** Rotacion libre de enderezado en grados [-45f..45f]. */
    val straightenDegrees: Float = 0f,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    /** Correccion de perspectiva vertical [-1f..1f]. */
    val perspectiveVertical: Float = 0f,
    /** Correccion de perspectiva horizontal [-1f..1f]. */
    val perspectiveHorizontal: Float = 0f
) {
    val totalRotationDegrees: Float get() = (rotation90Steps * 90f) + straightenDegrees

    val isIdentity: Boolean
        get() = cropRect.isFull &&
            rotation90Steps % 4 == 0 &&
            kotlin.math.abs(straightenDegrees) < 0.01f &&
            !flipHorizontal &&
            !flipVertical &&
            kotlin.math.abs(perspectiveVertical) < 0.005f &&
            kotlin.math.abs(perspectiveHorizontal) < 0.005f
}

enum class AdjustmentParam(
    val label: String,
    val min: Float = -1f,
    val max: Float = 1f
) {
    BRIGHTNESS("Brillo", -1f, 1f),
    CONTRAST("Contraste", -1f, 1f),
    WHITE_POINT("Punto blanco", -1f, 1f),
    HIGHLIGHTS("Altas luces", -1f, 1f),
    SHADOWS("Sombras", -1f, 1f),
    BLACK_POINT("Punto negro", -1f, 1f),
    HUE("Tono", -1f, 1f),
    SATURATION("Saturación", -1f, 1f),
    WARMTH("Calidez", -1f, 1f),
    VIGNETTE("Viñeta", 0f, 1f),
    SHARPEN("Nitidez", 0f, 1f)
}

data class ImageAdjustments(
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val whitePoint: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val blackPoint: Float = 0f,
    val hue: Float = 0f,
    val saturation: Float = 0f,
    val warmth: Float = 0f,
    val vignette: Float = 0f,
    val sharpen: Float = 0f
) {
    val isIdentity: Boolean
        get() = brightness == 0f &&
            contrast == 0f &&
            whitePoint == 0f &&
            highlights == 0f &&
            shadows == 0f &&
            blackPoint == 0f &&
            hue == 0f &&
            saturation == 0f &&
            warmth == 0f &&
            vignette == 0f &&
            sharpen == 0f

    fun valueOf(param: AdjustmentParam): Float = when (param) {
        AdjustmentParam.BRIGHTNESS -> brightness
        AdjustmentParam.CONTRAST -> contrast
        AdjustmentParam.WHITE_POINT -> whitePoint
        AdjustmentParam.HIGHLIGHTS -> highlights
        AdjustmentParam.SHADOWS -> shadows
        AdjustmentParam.BLACK_POINT -> blackPoint
        AdjustmentParam.HUE -> hue
        AdjustmentParam.SATURATION -> saturation
        AdjustmentParam.WARMTH -> warmth
        AdjustmentParam.VIGNETTE -> vignette
        AdjustmentParam.SHARPEN -> sharpen
    }

    fun withValue(param: AdjustmentParam, value: Float): ImageAdjustments {
        val clamped = value.coerceIn(param.min, param.max)
        return when (param) {
            AdjustmentParam.BRIGHTNESS -> copy(brightness = clamped)
            AdjustmentParam.CONTRAST -> copy(contrast = clamped)
            AdjustmentParam.WHITE_POINT -> copy(whitePoint = clamped)
            AdjustmentParam.HIGHLIGHTS -> copy(highlights = clamped)
            AdjustmentParam.SHADOWS -> copy(shadows = clamped)
            AdjustmentParam.BLACK_POINT -> copy(blackPoint = clamped)
            AdjustmentParam.HUE -> copy(hue = clamped)
            AdjustmentParam.SATURATION -> copy(saturation = clamped)
            AdjustmentParam.WARMTH -> copy(warmth = clamped)
            AdjustmentParam.VIGNETTE -> copy(vignette = clamped)
            AdjustmentParam.SHARPEN -> copy(sharpen = clamped)
        }
    }
}

/** Punto normalizado [0f..1f] relativo al rectangulo de la imagen editada. */
data class NormalizedPoint(
    val x: Float,
    val y: Float
)

data class DrawingStroke(
    val id: Long,
    val points: List<NormalizedPoint>,
    val colorArgb: Int,
    /** Grosor normalizado relativo al ancho de la imagen (ej. 0.004f..0.035f). */
    val strokeWidthFraction: Float
)

data class TextOverlayItem(
    val id: Long,
    val text: String,
    /** Posicion normalizada del centro del texto [0f..1f]. */
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.5f,
    val scale: Float = 1f,
    /** Rotacion libre del texto en grados [-180f..180f]. */
    val rotationDegrees: Float = 0f,
    val textColorArgb: Int = 0xFFFFFFFF.toInt(),
    val strokeColorArgb: Int? = 0xFF000000.toInt(),
    val backgroundColorArgb: Int? = null
)

/**
 * Estado inmutable completo de una sesion de edicion fotografica.
 * Cuando se aplica Super-Resolucion en el editor, [enhancedBasePath] apunta al archivo
 * temporal sin perdida que reemplaza la imagen base, permitiendo Deshacer/Rehacer
 * instantaneamente al recorte previo y seguir aplicando ajustes encima.
 */
data class EditState(
    val geometry: GeometryEdit = GeometryEdit(),
    val adjustments: ImageAdjustments = ImageAdjustments(),
    val strokes: List<DrawingStroke> = emptyList(),
    val texts: List<TextOverlayItem> = emptyList(),
    val enhancedBasePath: String? = null,
    val enhancedBaseWidth: Int = 0,
    val enhancedBaseHeight: Int = 0
) {
    val hasEnhancedBase: Boolean get() = !enhancedBasePath.isNullOrBlank()

    val hasChanges: Boolean
        get() = hasEnhancedBase || !geometry.isIdentity || !adjustments.isIdentity || strokes.isNotEmpty() || texts.isNotEmpty()
}

/**
 * Pila inmutable de historial de estados con Deshacer (Undo) y Rehacer (Redo).
 */
data class EditHistoryStack(
    val past: List<EditState> = emptyList(),
    val current: EditState = EditState(),
    val future: List<EditState> = emptyList()
) {
    val canUndo: Boolean get() = past.isNotEmpty()
    val canRedo: Boolean get() = future.isNotEmpty()

    fun push(nextState: EditState, maxHistory: Int = 40): EditHistoryStack {
        if (nextState == current) return this
        val updatedPast = (past + current).let { list ->
            if (list.size > maxHistory) list.drop(list.size - maxHistory) else list
        }
        return EditHistoryStack(
            past = updatedPast,
            current = nextState,
            future = emptyList()
        )
    }

    fun undo(): EditHistoryStack {
        if (past.isEmpty()) return this
        val previous = past.last()
        return EditHistoryStack(
            past = past.dropLast(1),
            current = previous,
            future = listOf(current) + future
        )
    }

    fun redo(): EditHistoryStack {
        if (future.isEmpty()) return this
        val next = future.first()
        return EditHistoryStack(
            past = past + current,
            current = next,
            future = future.drop(1)
        )
    }

    fun reset(): EditHistoryStack = push(EditState())
}

enum class EditorSaveMode {
    SAVE_AS_COPY,
    OVERWRITE_ORIGINAL
}

sealed interface EditorSaveResult {
    data class Saved(val message: String, val overwrittenOriginal: Boolean) : EditorSaveResult
    data class RequiresWritePermission(val intentSender: IntentSender) : EditorSaveResult
    data class Error(val message: String) : EditorSaveResult
}
