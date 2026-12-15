package com.jhendefr.pixelupia.data.ml

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.jhendefr.pixelupia.domain.model.SuperResolutionModel
import com.jhendefr.pixelupia.domain.model.SuperResolutionPlan
import com.jhendefr.pixelupia.domain.model.SuperResolutionProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.tensorflow.lite.Delegate
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.gpu.GpuDelegate
import org.tensorflow.lite.gpu.GpuDelegateFactory
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel
import kotlin.math.roundToInt

/**
 * Motor de inferencia TFLite por mosaicos para los modelos de Super-Resolucion (Real-ESRGAN / UltraSharp):
 * - Entrada: [1, 128, 128, 3] FLOAT32 RGB normalizado [0.0, 1.0]
 * - Salida:  [1, 512, 512, 3] FLOAT32 RGB normalizado [0.0, 1.0]
 *
 * Usa solapamiento de 8 px (32 px en salida) con recorte del nucleo interior para eliminar
 * uniones visibles entre mosaicos, transferencia en bloque via FloatArray (~4 MB reutilizables)
 * y delegacion GPU con respaldo automatico a CPU XNNPACK.
 */
class SuperResolutionDataSource(
    private val context: Context
) {
    suspend fun upscaleTiled(
        source: Bitmap,
        model: SuperResolutionModel,
        onProgress: (SuperResolutionProgress) -> Unit
    ): Bitmap = withContext(Dispatchers.Default) {
        val inW = source.width
        val inH = source.height
        val scale = model.scaleFactor
        val outW = inW * scale
        val outH = inH * scale

        val tileStartsX = computeTileStarts(inW)
        val tileStartsY = computeTileStarts(inH)
        val totalTiles = tileStartsX.size * tileStartsY.size

        onProgress(
            SuperResolutionProgress(
                completedTiles = 0,
                totalTiles = totalTiles,
                phaseLabel = "Preparando GPU para ${model.shortLabel}..."
            )
        )

        var gpuDelegate: Delegate? = null
        var interpreter: Interpreter? = null

        try {
            val mappedModel = mapAssetFile(model.assetPath)
            val created = createInterpreterWithFallback(mappedModel, model)
            interpreter = created.first
            gpuDelegate = created.second

            val inputTensor = interpreter.getInputTensor(0)
            val outputTensor = interpreter.getOutputTensor(0)
            val inputShape = inputTensor.shape()
            val outputShape = outputTensor.shape()
            Log.i(
                TAG,
                "Model=${model.displayName} | in=${inputShape.contentToString()} (${inputTensor.dataType()}) | " +
                    "out=${outputShape.contentToString()} (${outputTensor.dataType()}) | " +
                    "backend=${if (gpuDelegate != null) "GPU" else "CPU-XNNPACK"} | " +
                    "image=${inW}x${inH} -> ${outW}x${outH} ($totalTiles tiles)"
            )

            val tileIn = model.inputTileSize // 128
            val tileOut = model.outputTileSize // 512
            val overlapIn = SuperResolutionPlan.TILE_OVERLAP_IN // 8

            val inputFloatCount = tileIn * tileIn * 3
            val outputFloatCount = tileOut * tileOut * 3

            val inputBuffer = ByteBuffer.allocateDirect(inputTensor.numBytes())
                .order(ByteOrder.nativeOrder())
            val outputBuffer = ByteBuffer.allocateDirect(outputTensor.numBytes())
                .order(ByteOrder.nativeOrder())

            // Crear las vistas FloatBuffer con position == 0 para que su limite sea exactamente inputFloatCount/outputFloatCount
            val inputFloatView = inputBuffer.asFloatBuffer()
            val outputFloatView = outputBuffer.asFloatBuffer()
            val inputFloats = FloatArray(inputFloatCount)
            val outputFloats = FloatArray(outputFloatCount)

            val sourcePixels = IntArray(inW * inH)
            source.getPixels(sourcePixels, 0, inW, 0, 0, inW, inH)

            val outputBitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val tileOutPixels = IntArray(tileOut * tileOut)

            var completed = 0
            for (row in tileStartsY.indices) {
                val tileY = tileStartsY[row]
                val destTop = if (row == 0) 0 else (tileStartsY[row - 1] + tileIn - overlapIn) * scale
                val destBottom = if (row == tileStartsY.lastIndex) outH else (tileY + tileIn - overlapIn) * scale
                val localStartY = destTop - (tileY * scale)
                val copyH = (destBottom - destTop).coerceAtLeast(1)

                for (col in tileStartsX.indices) {
                    currentCoroutineContext().ensureActive()

                    val tileX = tileStartsX[col]
                    val destLeft = if (col == 0) 0 else (tileStartsX[col - 1] + tileIn - overlapIn) * scale
                    val destRight = if (col == tileStartsX.lastIndex) outW else (tileX + tileIn - overlapIn) * scale
                    val localStartX = destLeft - (tileX * scale)
                    val copyW = (destRight - destLeft).coerceAtLeast(1)

                    // 1. Llenar tensor de entrada [1, 128, 128, 3] en [0.0, 1.0] RGB con clamp en bordes
                    var inIdx = 0
                    for (ty in 0 until tileIn) {
                        val sy = (tileY + ty).coerceIn(0, inH - 1)
                        val rowOffset = sy * inW
                        for (tx in 0 until tileIn) {
                            val sx = (tileX + tx).coerceIn(0, inW - 1)
                            val px = sourcePixels[rowOffset + sx]
                            inputFloats[inIdx++] = ((px ushr 16) and 0xFF) * INV_255
                            inputFloats[inIdx++] = ((px ushr 8) and 0xFF) * INV_255
                            inputFloats[inIdx++] = (px and 0xFF) * INV_255
                        }
                    }

                    inputFloatView.rewind()
                    inputFloatView.put(inputFloats)
                    inputBuffer.rewind()
                    outputBuffer.rewind()

                    // 2. Inferencia TFLite del mosaico
                    interpreter.run(inputBuffer, outputBuffer)

                    // 3. Rebobinar outputFloatView y copiar en bloque (evita IndexOutOfBounds cuando position == limit)
                    outputFloatView.rewind()
                    outputFloatView.get(outputFloats)

                    for (ly in 0 until copyH) {
                        val outTileY = localStartY + ly
                        val floatRowBase = (outTileY * tileOut + localStartX) * 3
                        val dstRowBase = ly * copyW
                        for (lx in 0 until copyW) {
                            val fIdx = floatRowBase + lx * 3
                            val r = (outputFloats[fIdx].coerceIn(0f, 1f) * 255f).roundToInt()
                            val g = (outputFloats[fIdx + 1].coerceIn(0f, 1f) * 255f).roundToInt()
                            val b = (outputFloats[fIdx + 2].coerceIn(0f, 1f) * 255f).roundToInt()
                            tileOutPixels[dstRowBase + lx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                        }
                    }

                    outputBitmap.setPixels(tileOutPixels, 0, copyW, destLeft, destTop, copyW, copyH)

                    completed++
                    onProgress(
                        SuperResolutionProgress(
                            completedTiles = completed,
                            totalTiles = totalTiles,
                            phaseLabel = "Reconstruyendo detalles ($completed/$totalTiles)"
                        )
                    )
                }
            }

            outputBitmap
        } finally {
            runCatching { interpreter?.close() }
            runCatching { gpuDelegate?.close() }
        }
    }

    private fun createInterpreterWithFallback(
        modelBuffer: MappedByteBuffer,
        model: SuperResolutionModel
    ): Pair<Interpreter, Delegate?> {
        // Intentar aceleracion GPU (FP16 + cache de shaders en disco para inicios instantaneos tras la 1ra vez)
        val gpuAttempt = runCatching {
            val shaderCacheDir = File(context.codeCacheDir, "litert_gpu_cache").apply { mkdirs() }
            val gpuOptions = GpuDelegateFactory.Options().apply {
                isPrecisionLossAllowed = true
                inferencePreference = GpuDelegateFactory.Options.INFERENCE_PREFERENCE_SUSTAINED_SPEED
                setSerializationParams(shaderCacheDir.absolutePath, "pixelup_${model.name.lowercase()}_v1")
            }
            val delegate = GpuDelegate(gpuOptions)
            try {
                val options = Interpreter.Options().apply {
                    addDelegate(delegate)
                }
                Interpreter(modelBuffer, options) to (delegate as Delegate)
            } catch (e: Throwable) {
                Log.w(TAG, "GpuDelegate failed for ${model.displayName}, falling back to CPU XNNPACK: ${e.message}")
                runCatching { delegate.close() }
                throw e
            }
        }.onFailure { e ->
            Log.w(TAG, "GpuDelegate init skipped for ${model.displayName}: ${e.message}")
        }.getOrNull()

        if (gpuAttempt != null) return gpuAttempt

        val threads = Runtime.getRuntime().availableProcessors().coerceIn(2, 6)
        val cpuOptions = Interpreter.Options().apply {
            setNumThreads(threads)
            setUseXNNPACK(true)
        }
        return Interpreter(modelBuffer, cpuOptions) to null
    }

    private fun mapAssetFile(assetPath: String): MappedByteBuffer {
        return context.assets.openFd(assetPath).use { afd ->
            FileInputStream(afd.fileDescriptor).use { fis ->
                fis.channel.map(FileChannel.MapMode.READ_ONLY, afd.startOffset, afd.declaredLength)
            }
        }
    }

    companion object {
        private const val TAG = "SuperResolution"
        private const val INV_255 = 1f / 255f

        /**
         * Calcula los inicios exactos de mosaicos de 128 px con solapamiento de 8 px (paso 112 px).
         * Garantiza cobertura exacta [0..length) sin saltos ni uniones visibles.
         */
        internal fun computeTileStarts(length: Int): IntArray {
            val tileIn = SuperResolutionPlan.TILE_INPUT_SIZE
            val stride = SuperResolutionPlan.TILE_STRIDE_IN
            if (length <= tileIn) return intArrayOf(0)

            val starts = ArrayList<Int>((length / stride) + 2)
            var current = 0
            while (true) {
                if (current + tileIn >= length) {
                    val pinned = (length - tileIn).coerceAtLeast(0)
                    if (starts.isEmpty() || starts.last() != pinned) {
                        starts.add(pinned)
                    }
                    break
                }
                starts.add(current)
                current += stride
            }
            return starts.toIntArray()
        }
    }
}
