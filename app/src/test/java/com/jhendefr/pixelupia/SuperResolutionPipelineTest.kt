package com.jhendefr.pixelupia

import com.jhendefr.pixelupia.data.ml.SuperResolutionDataSource
import com.jhendefr.pixelupia.domain.model.EditHistoryStack
import com.jhendefr.pixelupia.domain.model.EditState
import com.jhendefr.pixelupia.domain.model.GeometryEdit
import com.jhendefr.pixelupia.domain.model.CropRectNormalized
import com.jhendefr.pixelupia.domain.model.SuperResolutionCase
import com.jhendefr.pixelupia.domain.model.SuperResolutionPlan
import com.jhendefr.pixelupia.domain.model.TextOverlayItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SuperResolutionPipelineTest {

    @Test
    fun caseALowAndMediumResolutionUsesDirectNative4x() {
        val whatsappPlan = SuperResolutionPlan.create(1280, 720)
        assertEquals(SuperResolutionCase.DIRECT_NATIVE_4X, whatsappPlan.resolutionCase)
        assertEquals(1280, whatsappPlan.processingWidth)
        assertEquals(720, whatsappPlan.processingHeight)
        assertEquals(5120, whatsappPlan.outputWidth)
        assertEquals(2880, whatsappPlan.outputHeight)
        assertEquals(14.7456, whatsappPlan.outputMegapixels, 0.01)

        val boundaryPlan = SuperResolutionPlan.create(1536, 1024)
        assertEquals(SuperResolutionCase.DIRECT_NATIVE_4X, boundaryPlan.resolutionCase)
        assertEquals(6144, boundaryPlan.outputWidth)
        assertEquals(4096, boundaryPlan.outputHeight)
    }

    @Test
    fun caseBHighResolutionDownscalesLongEdgeTo1536AndUpscaresTo4xSafely() {
        val twelveMpPlan = SuperResolutionPlan.create(4000, 3000)
        assertEquals(SuperResolutionCase.HIGH_RES_REQUIRES_CHOICE, twelveMpPlan.resolutionCase)
        assertEquals(1536, twelveMpPlan.processingWidth)
        assertEquals(1152, twelveMpPlan.processingHeight)
        assertEquals(6144, twelveMpPlan.outputWidth)
        assertEquals(4608, twelveMpPlan.outputHeight)
        assertTrue(twelveMpPlan.estimatedRamMb in 105..115)

        val fiftyMpPortrait = SuperResolutionPlan.create(6000, 8000)
        assertEquals(SuperResolutionCase.HIGH_RES_REQUIRES_CHOICE, fiftyMpPortrait.resolutionCase)
        assertEquals(1152, fiftyMpPortrait.processingWidth)
        assertEquals(1536, fiftyMpPortrait.processingHeight)
        assertEquals(4608, fiftyMpPortrait.outputWidth)
        assertEquals(6144, fiftyMpPortrait.outputHeight)
    }

    @Test
    fun tiledStartsCoverEveryDimensionWithoutGapsOrOutOfBounds() {
        val tileIn = SuperResolutionPlan.TILE_INPUT_SIZE
        val overlap = SuperResolutionPlan.TILE_OVERLAP_IN

        for (len in listOf(40, 128, 129, 256, 720, 1080, 1280, 1536)) {
            val starts = SuperResolutionDataSource.computeTileStarts(len)
            assertTrue("Must have >= 1 tile for $len", starts.isNotEmpty())
            assertEquals(0, starts.first())
            if (len <= tileIn) {
                assertEquals(1, starts.size)
            } else {
                assertEquals(len - tileIn, starts.last())
                for (i in 1 until starts.size) {
                    val prevValidRight = starts[i - 1] + tileIn - overlap
                    val currValidLeft = starts[i] + overlap
                    assertTrue(
                        "Gap detected between tiles at length=$len: prevRight=$prevValidRight, currLeft=$currValidLeft",
                        currValidLeft <= prevValidRight
                    )
                }
            }
        }
    }

    @Test
    fun undoRestoresPreviousCropBeforeSuperResolutionBaseReplacement() {
        val croppedState = EditState(
            geometry = GeometryEdit(cropRect = CropRectNormalized(0.2f, 0.2f, 0.6f, 0.6f))
        )
        val enhancedState = croppedState.copy(
            geometry = GeometryEdit(),
            enhancedBasePath = "/cache/sr_demo.png",
            enhancedBaseWidth = 2048,
            enhancedBaseHeight = 2048
        )

        var stack = EditHistoryStack().push(croppedState).push(enhancedState)
        assertTrue(stack.current.hasEnhancedBase)
        assertTrue(stack.current.geometry.isIdentity)

        stack = stack.undo()
        assertFalse(stack.current.hasEnhancedBase)
        assertNull(stack.current.enhancedBasePath)
        assertEquals(croppedState.geometry.cropRect, stack.current.geometry.cropRect)

        stack = stack.redo()
        assertTrue(stack.current.hasEnhancedBase)
        assertEquals("/cache/sr_demo.png", stack.current.enhancedBasePath)
    }

    @Test
    fun textOverlaySupportsRotationDegrees() {
        val rotated = TextOverlayItem(id = 1L, text = "Hola", scale = 1.5f, rotationDegrees = -25f)
        assertEquals(-25f, rotated.rotationDegrees, 0.001f)
        assertEquals(1.5f, rotated.scale, 0.001f)
    }
}
