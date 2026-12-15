package com.jhendefr.pixelupia.data.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import com.jhendefr.pixelupia.domain.model.DrawingStroke
import com.jhendefr.pixelupia.domain.model.EditState
import com.jhendefr.pixelupia.domain.model.GeometryEdit
import com.jhendefr.pixelupia.domain.model.ImageAdjustments
import com.jhendefr.pixelupia.domain.model.TextOverlayItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Motor de renderizado determinista de alta resolucion para exportar el EditState final.
 * Aplica geometria (rotacion, espejo, perspectiva, recorte), los 11 ajustes de imagen
 * (incluyendo altas luces, sombras, punto blanco/negro, tono, calidez, vineta y nitidez),
 * trazos a mano alzada y textos superpuestos en todos los niveles de API (24-36).
 */
object EditorBitmapRenderer {

    suspend fun render(source: Bitmap, editState: EditState): Bitmap = withContext(Dispatchers.Default) {
        val working = if (source.config == Bitmap.Config.ARGB_8888 && source.isMutable) {
            source.copy(Bitmap.Config.ARGB_8888, true)
        } else {
            source.copy(Bitmap.Config.ARGB_8888, true)
        }

        val afterGeometry = applyGeometry(working, editState.geometry)
        if (afterGeometry !== working) working.recycle()

        val afterAdjustments = applyAdjustments(afterGeometry, editState.adjustments)
        if (afterAdjustments !== afterGeometry) afterGeometry.recycle()

        if (editState.strokes.isNotEmpty() || editState.texts.isNotEmpty()) {
            applyCreativeOverlays(afterAdjustments, editState.strokes, editState.texts)
        }

        afterAdjustments
    }

    internal fun applyGeometry(input: Bitmap, geometry: GeometryEdit): Bitmap {
        if (geometry.isIdentity) return input

        var current = input

        // 1. Rotacion (90 deg + enderezado libre) y espejo horizontal/vertical
        val hasAffine = (geometry.rotation90Steps % 4 != 0) ||
            abs(geometry.straightenDegrees) >= 0.01f ||
            geometry.flipHorizontal ||
            geometry.flipVertical

        if (hasAffine) {
            val matrix = Matrix()
            val scaleX = if (geometry.flipHorizontal) -1f else 1f
            val scaleY = if (geometry.flipVertical) -1f else 1f
            matrix.postScale(scaleX, scaleY)
            if (abs(geometry.totalRotationDegrees) >= 0.01f) {
                matrix.postRotate(geometry.totalRotationDegrees)
            }
            val transformed = Bitmap.createBitmap(current, 0, 0, current.width, current.height, matrix, true)
            if (transformed !== current) {
                current.recycle()
                current = transformed
            }
        }

        // 2. Correccion de perspectiva (trapecio con Matrix.setPolyToPoly)
        if (abs(geometry.perspectiveVertical) >= 0.005f || abs(geometry.perspectiveHorizontal) >= 0.005f) {
            val w = current.width.toFloat()
            val h = current.height.toFloat()
            val vInset = geometry.perspectiveVertical.coerceIn(-1f, 1f) * w * 0.22f
            val hInset = geometry.perspectiveHorizontal.coerceIn(-1f, 1f) * h * 0.22f

            val src = floatArrayOf(
                0f, 0f,
                w, 0f,
                w, h,
                0f, h
            )
            val topLeftX = if (vInset > 0f) vInset else 0f
            val topRightX = if (vInset > 0f) w - vInset else w
            val bottomRightX = if (vInset < 0f) w + vInset else w
            val bottomLeftX = if (vInset < 0f) -vInset else 0f

            val topLeftY = if (hInset > 0f) hInset else 0f
            val bottomLeftY = if (hInset > 0f) h - hInset else h
            val topRightY = if (hInset < 0f) -hInset else 0f
            val bottomRightY = if (hInset < 0f) h + hInset else h

            val dst = floatArrayOf(
                topLeftX, topLeftY,
                topRightX, topRightY,
                bottomRightX, bottomRightY,
                bottomLeftX, bottomLeftY
            )

            val polyMatrix = Matrix()
            if (polyMatrix.setPolyToPoly(src, 0, dst, 0, 4)) {
                val warped = Bitmap.createBitmap(current.width, current.height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(warped)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                canvas.drawBitmap(current, polyMatrix, paint)
                current.recycle()
                current = warped
            }
        }

        // 3. Recorte normalizado
        val crop = geometry.cropRect.clamped()
        if (!crop.isFull) {
            val leftPx = (crop.left * current.width).roundToInt().coerceIn(0, current.width - 1)
            val topPx = (crop.top * current.height).roundToInt().coerceIn(0, current.height - 1)
            val cropW = (crop.width * current.width).roundToInt().coerceIn(1, current.width - leftPx)
            val cropH = (crop.height * current.height).roundToInt().coerceIn(1, current.height - topPx)
            val cropped = Bitmap.createBitmap(current, leftPx, topPx, cropW, cropH)
            if (cropped !== current) {
                current.recycle()
                current = cropped
            }
        }

        return current
    }

    private fun applyAdjustments(input: Bitmap, adj: ImageAdjustments): Bitmap {
        if (adj.isIdentity) return input

        val width = input.width
        val height = input.height
        val total = width * height
        val pixels = IntArray(total)
        input.getPixels(pixels, 0, width, 0, 0, width, height)

        // Paso 1: Nitidez (unsharp mask cruz 3x3) sobre pixeles originales antes del tono
        if (adj.sharpen > 0.005f) {
            val sharpenStrength = adj.sharpen * 1.35f
            val sharpened = pixels.copyOf()
            for (y in 1 until height - 1) {
                val rowOffset = y * width
                for (x in 1 until width - 1) {
                    val idx = rowOffset + x
                    val c = pixels[idx]
                    val n1 = pixels[idx - 1]
                    val n2 = pixels[idx + 1]
                    val n3 = pixels[idx - width]
                    val n4 = pixels[idx + width]

                    val a = c ushr 24
                    val r = (c ushr 16) and 0xFF
                    val g = (c ushr 8) and 0xFF
                    val b = c and 0xFF

                    val blurR = (((n1 ushr 16) and 0xFF) + ((n2 ushr 16) and 0xFF) + ((n3 ushr 16) and 0xFF) + ((n4 ushr 16) and 0xFF)) * 0.25f
                    val blurG = (((n1 ushr 8) and 0xFF) + ((n2 ushr 8) and 0xFF) + ((n3 ushr 8) and 0xFF) + ((n4 ushr 8) and 0xFF)) * 0.25f
                    val blurB = ((n1 and 0xFF) + (n2 and 0xFF) + (n3 and 0xFF) + (n4 and 0xFF)) * 0.25f

                    val outR = (r + (r - blurR) * sharpenStrength).roundToInt().coerceIn(0, 255)
                    val outG = (g + (g - blurG) * sharpenStrength).roundToInt().coerceIn(0, 255)
                    val outB = (b + (b - blurB) * sharpenStrength).roundToInt().coerceIn(0, 255)
                    sharpened[idx] = (a shl 24) or (outR shl 16) or (outG shl 8) or outB
                }
            }
            System.arraycopy(sharpened, 0, pixels, 0, total)
        }

        // Constantes precalculadas para el paso de tono/color/vineta
        val brightnessOffset = adj.brightness * 0.35f
        val contrastFactor = 1f + adj.contrast * 0.65f
        val bp = adj.blackPoint * 0.22f
        val bpDenom = (1f - bp).coerceAtLeast(0.05f)
        val wpDenom = (1f - adj.whitePoint * 0.22f).coerceAtLeast(0.05f)
        val hasHue = abs(adj.hue) >= 0.005f
        val hueRad = adj.hue * PI.toFloat()
        val cosA = cos(hueRad)
        val sinA = sin(hueRad)
        val k = 1f / sqrt(3f)
        val satFactor = 1f + adj.saturation
        val hasVignette = adj.vignette > 0.005f
        val invW = 1f / width.coerceAtLeast(1)
        val invH = 1f / height.coerceAtLeast(1)

        for (y in 0 until height) {
            val rowOffset = y * width
            val cy = if (hasVignette) ((y + 0.5f) * invH - 0.5f) * 2f else 0f
            for (x in 0 until width) {
                val idx = rowOffset + x
                val c = pixels[idx]
                val a = c ushr 24
                var r = ((c ushr 16) and 0xFF) / 255f
                var g = ((c ushr 8) and 0xFF) / 255f
                var b = (c and 0xFF) / 255f

                // Brillo y contraste
                r = (r + brightnessOffset - 0.5f) * contrastFactor + 0.5f
                g = (g + brightnessOffset - 0.5f) * contrastFactor + 0.5f
                b = (b + brightnessOffset - 0.5f) * contrastFactor + 0.5f

                // Sombras y altas luces
                val lum = (0.2126f * r + 0.7152f * g + 0.0722f * b).coerceIn(0f, 1f)
                if (abs(adj.shadows) >= 0.005f) {
                    val sMask = (1f - lum).pow(2f) * adj.shadows * 0.38f
                    r += sMask; g += sMask; b += sMask
                }
                if (abs(adj.highlights) >= 0.005f) {
                    val hMask = lum.pow(2f) * adj.highlights * 0.35f
                    r += hMask; g += hMask; b += hMask
                }

                // Punto negro y punto blanco
                if (abs(adj.blackPoint) >= 0.005f) {
                    r = (r - bp) / bpDenom
                    g = (g - bp) / bpDenom
                    b = (b - bp) / bpDenom
                }
                if (abs(adj.whitePoint) >= 0.005f) {
                    r /= wpDenom
                    g /= wpDenom
                    b /= wpDenom
                }

                // Calidez
                if (abs(adj.warmth) >= 0.005f) {
                    r += adj.warmth * 0.14f
                    g += adj.warmth * 0.03f
                    b -= adj.warmth * 0.14f
                }

                // Saturacion
                if (abs(adj.saturation) >= 0.005f) {
                    val l2 = 0.2126f * r + 0.7152f * g + 0.0722f * b
                    r = l2 + (r - l2) * satFactor
                    g = l2 + (g - l2) * satFactor
                    b = l2 + (b - l2) * satFactor
                }

                // Rotacion de tono (Rodrigues alrededor del eje gris (1,1,1)/sqrt(3))
                if (hasHue) {
                    val dotK = k * (r + g + b)
                    val crossR = k * (b - g)
                    val crossG = k * (r - b)
                    val crossB = k * (g - r)
                    val nr = r * cosA + crossR * sinA + k * dotK * (1f - cosA)
                    val ng = g * cosA + crossG * sinA + k * dotK * (1f - cosA)
                    val nb = b * cosA + crossB * sinA + k * dotK * (1f - cosA)
                    r = nr; g = ng; b = nb
                }

                // Vineta
                if (hasVignette) {
                    val cx = ((x + 0.5f) * invW - 0.5f) * 2f
                    val dist = hypot(cx, cy)
                    val t = ((dist - 0.45f) / 1.0f).coerceIn(0f, 1f)
                    val smooth = t * t * (3f - 2f * t)
                    val mul = 1f - smooth * adj.vignette * 0.78f
                    r *= mul; g *= mul; b *= mul
                }

                val outR = (r.coerceIn(0f, 1f) * 255f).roundToInt()
                val outG = (g.coerceIn(0f, 1f) * 255f).roundToInt()
                val outB = (b.coerceIn(0f, 1f) * 255f).roundToInt()
                pixels[idx] = (a shl 24) or (outR shl 16) or (outG shl 8) or outB
            }
        }

        val outBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        outBitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        return outBitmap
    }

    private fun applyCreativeOverlays(
        bitmap: Bitmap,
        strokes: List<DrawingStroke>,
        texts: List<TextOverlayItem>
    ) {
        val canvas = Canvas(bitmap)
        val w = bitmap.width.toFloat()
        val h = bitmap.height.toFloat()

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        for (stroke in strokes) {
            if (stroke.points.isEmpty()) continue
            strokePaint.color = stroke.colorArgb
            strokePaint.strokeWidth = (stroke.strokeWidthFraction * w).coerceAtLeast(2f)

            if (stroke.points.size == 1) {
                val p = stroke.points[0]
                canvas.drawPoint(p.x * w, p.y * h, strokePaint)
            } else {
                val path = Path()
                val first = stroke.points[0]
                path.moveTo(first.x * w, first.y * h)
                for (i in 1 until stroke.points.size) {
                    val prev = stroke.points[i - 1]
                    val curr = stroke.points[i]
                    val midX = ((prev.x + curr.x) * 0.5f) * w
                    val midY = ((prev.y + curr.y) * 0.5f) * h
                    path.quadTo(prev.x * w, prev.y * h, midX, midY)
                }
                val last = stroke.points.last()
                path.lineTo(last.x * w, last.y * h)
                canvas.drawPath(path, strokePaint)
            }
        }

        val baseTextSize = (minOf(w, h) * 0.062f).coerceAtLeast(24f)
        for (item in texts) {
            if (item.text.isBlank()) continue
            val textSizePx = baseTextSize * item.scale.coerceIn(0.4f, 4f)
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = item.textColorArgb
                textSize = textSizePx
                typeface = Typeface.DEFAULT_BOLD
                textAlign = Paint.Align.CENTER
            }

            val cx = item.xFraction.coerceIn(0.05f, 0.95f) * w
            val cy = item.yFraction.coerceIn(0.05f, 0.95f) * h
            val fm = fillPaint.fontMetrics
            val baselineY = cy - (fm.ascent + fm.descent) * 0.5f
            val measuredWidth = fillPaint.measureText(item.text)
            val padH = textSizePx * 0.45f
            val padV = textSizePx * 0.28f

            canvas.save()
            if (abs(item.rotationDegrees) >= 0.05f) {
                canvas.rotate(item.rotationDegrees, cx, cy)
            }

            item.backgroundColorArgb?.let { bgColor ->
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = bgColor
                    style = Paint.Style.FILL
                }
                val rect = RectF(
                    cx - measuredWidth / 2f - padH,
                    baselineY + fm.ascent - padV,
                    cx + measuredWidth / 2f + padH,
                    baselineY + fm.descent + padV
                )
                val corner = textSizePx * 0.32f
                canvas.drawRoundRect(rect, corner, corner, bgPaint)
            }

            item.strokeColorArgb?.let { borderColor ->
                val outlinePaint = Paint(fillPaint).apply {
                    color = borderColor
                    style = Paint.Style.STROKE
                    strokeWidth = (textSizePx * 0.11f).coerceAtLeast(2f)
                    strokeJoin = Paint.Join.ROUND
                }
                canvas.drawText(item.text, cx, baselineY, outlinePaint)
            }

            canvas.drawText(item.text, cx, baselineY, fillPaint)
            canvas.restore()
        }
    }
}
