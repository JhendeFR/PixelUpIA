package com.jhendefr.pixelupia

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jhendefr.pixelupia.data.ml.SuperResolutionDataSource
import com.jhendefr.pixelupia.domain.model.SuperResolutionModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SuperResolutionInstrumentedTest {

    private fun createSyntheticPhoto(width: Int, height: Int): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.drawColor(Color.rgb(42, 95, 168))
        paint.color = Color.rgb(240, 185, 65)
        canvas.drawCircle(width * 0.5f, height * 0.5f, minOf(width, height) * 0.3f, paint)
        paint.color = Color.WHITE
        paint.strokeWidth = 4f
        canvas.drawLine(0f, 0f, width.toFloat(), height.toFloat(), paint)
        return bmp
    }

    @Test
    fun bothRealEsrganModelsUpscaleTiledOnDeviceWithoutOutOfBounds() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dataSource = SuperResolutionDataSource(context)
        // 160x120 fuerza 2 mosaicos en X (solapamiento) y 1 en Y (clamping), probando ambos casos de borde
        val input = createSyntheticPhoto(160, 120)

        for (model in SuperResolutionModel.entries) {
            val start = System.currentTimeMillis()
            var lastCompleted = 0
            var totalTiles = 0
            val output = dataSource.upscaleTiled(input, model) { progress ->
                lastCompleted = progress.completedTiles
                totalTiles = progress.totalTiles
            }
            val elapsed = System.currentTimeMillis() - start

            assertEquals(640, output.width)
            assertEquals(480, output.height)
            assertEquals(totalTiles, lastCompleted)
            assertTrue("Expected >= 2 tiles", totalTiles >= 2)

            val centerPixel = output.getPixel(output.width / 2, output.height / 2)
            val cornerPixel = output.getPixel(10, 10)
            assertTrue("Output center pixel should not be pure black", Color.red(centerPixel) > 100)
            assertTrue("Output corner pixel should preserve blue background", Color.blue(cornerPixel) > 80)

            Log.i(
                "SuperResolutionTest",
                "PASSED ${model.displayName}: ${input.width}x${input.height} -> ${output.width}x${output.height} in ${elapsed}ms ($totalTiles tiles)"
            )
            output.recycle()
        }
        input.recycle()
    }
}
