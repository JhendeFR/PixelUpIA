package com.jhendefr.pixelupia.ui.editor

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import com.jhendefr.pixelupia.domain.model.CropRectNormalized
import com.jhendefr.pixelupia.domain.model.ImageAdjustments
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pipeline GPU en tiempo real para el editor de fotos:
 * - API 33+ (Android 13+): RuntimeShader AGSL completo para los 11 ajustes,
 *   con soporte de cropBounds para que la vineta siempre se aplique al recorte activo.
 * - API 24-32: Fallback acelerado por GPU mediante ColorMatrix + overlay radial en el recorte.
 */
object EditorAgslShader {

    private const val AGSL_SOURCE = """
        uniform shader image;
        uniform float2 resolution;
        uniform float4 cropBounds;
        uniform float brightness;
        uniform float contrast;
        uniform float whitePoint;
        uniform float highlights;
        uniform float shadows;
        uniform float blackPoint;
        uniform float hue;
        uniform float saturation;
        uniform float warmth;
        uniform float vignette;
        uniform float sharpen;

        half4 main(float2 fragCoord) {
            half4 src = image.eval(fragCoord);
            float alpha = max(float(src.a), 0.0001);
            float3 rgb = float3(src.rgb) / alpha;

            if (sharpen > 0.005) {
                float3 n1 = float3(image.eval(fragCoord + float2(1.0, 0.0)).rgb) / max(float(image.eval(fragCoord + float2(1.0, 0.0)).a), 0.0001);
                float3 n2 = float3(image.eval(fragCoord + float2(-1.0, 0.0)).rgb) / max(float(image.eval(fragCoord + float2(-1.0, 0.0)).a), 0.0001);
                float3 n3 = float3(image.eval(fragCoord + float2(0.0, 1.0)).rgb) / max(float(image.eval(fragCoord + float2(0.0, 1.0)).a), 0.0001);
                float3 n4 = float3(image.eval(fragCoord + float2(0.0, -1.0)).rgb) / max(float(image.eval(fragCoord + float2(0.0, -1.0)).a), 0.0001);
                float3 blur = (n1 + n2 + n3 + n4) * 0.25;
                rgb = clamp(rgb + (rgb - blur) * (sharpen * 1.35), 0.0, 1.0);
            }

            rgb += brightness * 0.35;
            float cFactor = 1.0 + contrast * 0.65;
            rgb = (rgb - 0.5) * cFactor + 0.5;

            float lum = clamp(dot(rgb, float3(0.2126, 0.7152, 0.0722)), 0.0, 1.0);
            float shadowMask = (1.0 - lum) * (1.0 - lum);
            float highlightMask = lum * lum;
            rgb += shadows * 0.38 * shadowMask;
            rgb += highlights * 0.35 * highlightMask;

            float bp = blackPoint * 0.22;
            rgb = (rgb - bp) / max(1.0 - bp, 0.05);

            float wp = max(1.0 - whitePoint * 0.22, 0.05);
            rgb = rgb / wp;

            rgb.r += warmth * 0.14;
            rgb.g += warmth * 0.03;
            rgb.b -= warmth * 0.14;

            float lum2 = dot(rgb, float3(0.2126, 0.7152, 0.0722));
            rgb = mix(float3(lum2), rgb, 1.0 + saturation);

            if (abs(hue) > 0.005) {
                float angle = hue * 3.14159265;
                float cosA = cos(angle);
                float sinA = sin(angle);
                float3 k = float3(0.57735027);
                rgb = rgb * cosA + cross(k, rgb) * sinA + k * dot(k, rgb) * (1.0 - cosA);
            }

            if (vignette > 0.005) {
                float2 safeRes = max(resolution, float2(1.0, 1.0));
                float2 uv = fragCoord / safeRes;
                float2 cropSize = max(cropBounds.zw - cropBounds.xy, float2(0.01, 0.01));
                float2 cropUv = (uv - cropBounds.xy) / cropSize;
                float2 centered = (cropUv - 0.5) * 2.0;
                float dist = length(centered);
                float vig = smoothstep(0.45, 1.45, dist);
                rgb *= (1.0 - vig * vignette * 0.78);
            }

            rgb = clamp(rgb, 0.0, 1.0);
            return half4(rgb * float(src.a), float(src.a));
        }
    """

    val supportsAgsl: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun createRenderEffectOrNull(
        adjustments: ImageAdjustments,
        widthPx: Float,
        heightPx: Float,
        cropBounds: CropRectNormalized = CropRectNormalized()
    ): RenderEffect? {
        if (!supportsAgsl || adjustments.isIdentity) return null
        return createAgslEffectApi33(adjustments, widthPx, heightPx, cropBounds)
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun createAgslEffectApi33(
        adj: ImageAdjustments,
        widthPx: Float,
        heightPx: Float,
        cropBounds: CropRectNormalized
    ): RenderEffect? {
        return runCatching {
            val c = cropBounds.clamped()
            val shader = RuntimeShader(AGSL_SOURCE)
            shader.setFloatUniform("resolution", widthPx.coerceAtLeast(1f), heightPx.coerceAtLeast(1f))
            shader.setFloatUniform("cropBounds", c.left, c.top, c.right, c.bottom)
            shader.setFloatUniform("brightness", adj.brightness)
            shader.setFloatUniform("contrast", adj.contrast)
            shader.setFloatUniform("whitePoint", adj.whitePoint)
            shader.setFloatUniform("highlights", adj.highlights)
            shader.setFloatUniform("shadows", adj.shadows)
            shader.setFloatUniform("blackPoint", adj.blackPoint)
            shader.setFloatUniform("hue", adj.hue)
            shader.setFloatUniform("saturation", adj.saturation)
            shader.setFloatUniform("warmth", adj.warmth)
            shader.setFloatUniform("vignette", adj.vignette)
            shader.setFloatUniform("sharpen", adj.sharpen)
            AndroidRenderEffect.createRuntimeShaderEffect(shader, "image").asComposeRenderEffect()
        }.getOrNull()
    }

    /**
     * Fallback GPU en tiempo real para API < 33 o cuando el driver no soporta RuntimeShader.
     */
    fun createFallbackColorFilter(adj: ImageAdjustments): ColorFilter? {
        if (adj.isIdentity) return null

        val result = ColorMatrix()

        val contrastScale = (1f + adj.contrast * 0.65f) *
            (1f / (1f - adj.whitePoint * 0.22f).coerceAtLeast(0.05f)) *
            (1f / (1f - adj.blackPoint * 0.22f).coerceAtLeast(0.05f))
        val translate = (
            adj.brightness * 0.35f +
                adj.shadows * 0.14f +
                adj.highlights * 0.12f -
                adj.blackPoint * 0.22f +
                0.5f * (1f - (1f + adj.contrast * 0.65f))
            ) * 255f

        val toneMatrix = ColorMatrix(
            floatArrayOf(
                contrastScale, 0f, 0f, 0f, translate + adj.warmth * 35f,
                0f, contrastScale, 0f, 0f, translate + adj.warmth * 7f,
                0f, 0f, contrastScale, 0f, translate - adj.warmth * 35f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        result.timesAssign(toneMatrix)

        if (abs(adj.saturation) > 0.005f) {
            val satMatrix = ColorMatrix().apply {
                setToSaturation((1f + adj.saturation).coerceIn(0f, 2.5f))
            }
            result.timesAssign(satMatrix)
        }

        if (abs(adj.hue) > 0.005f) {
            val angle = adj.hue * PI.toFloat()
            val cosA = cos(angle)
            val sinA = sin(angle)
            val k = 1f / sqrt(3f)
            val k2 = k * k * (1f - cosA)
            val ks = k * sinA
            val hueMatrix = ColorMatrix(
                floatArrayOf(
                    cosA + k2, k2 - ks, k2 + ks, 0f, 0f,
                    k2 + ks, cosA + k2, k2 - ks, 0f, 0f,
                    k2 - ks, k2 + ks, cosA + k2, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            result.timesAssign(hueMatrix)
        }

        return ColorFilter.colorMatrix(result)
    }
}
