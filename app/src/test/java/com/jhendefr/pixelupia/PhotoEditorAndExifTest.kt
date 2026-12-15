package com.jhendefr.pixelupia

import com.jhendefr.pixelupia.data.media.PhotoExifMetadataDataSource
import com.jhendefr.pixelupia.domain.model.AdjustmentParam
import com.jhendefr.pixelupia.domain.model.AspectRatioPreset
import com.jhendefr.pixelupia.domain.model.CropRectNormalized
import com.jhendefr.pixelupia.domain.model.EditHistoryStack
import com.jhendefr.pixelupia.domain.model.EditState
import com.jhendefr.pixelupia.domain.model.ImageAdjustments
import com.jhendefr.pixelupia.domain.model.SuperResolutionModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoEditorAndExifTest {

    @Test
    fun editHistoryStackSupportsUndoRedoAndClearsFutureOnNewBranch() {
        var stack = EditHistoryStack()
        assertFalse(stack.canUndo)
        assertFalse(stack.canRedo)

        val state1 = EditState(adjustments = ImageAdjustments(brightness = 0.3f))
        val state2 = state1.copy(adjustments = state1.adjustments.copy(contrast = 0.5f))
        val state3 = state1.copy(adjustments = state1.adjustments.copy(warmth = -0.25f))

        stack = stack.push(state1).push(state2)
        assertTrue(stack.canUndo)
        assertFalse(stack.canRedo)
        assertEquals(state2, stack.current)

        stack = stack.undo()
        assertEquals(state1, stack.current)
        assertTrue(stack.canRedo)

        stack = stack.redo()
        assertEquals(state2, stack.current)
        assertFalse(stack.canRedo)

        stack = stack.undo().push(state3)
        assertEquals(state3, stack.current)
        assertFalse(stack.canRedo)
        assertEquals(2, stack.past.size)
    }

    @Test
    fun imageAdjustmentsSupportsAllElevenParametersAndClamping() {
        var adj = ImageAdjustments()
        assertTrue(adj.isIdentity)

        for (param in AdjustmentParam.entries) {
            adj = adj.withValue(param, 5f)
            assertEquals(param.max, adj.valueOf(param), 0.0001f)
            adj = adj.withValue(param, -5f)
            assertEquals(param.min, adj.valueOf(param), 0.0001f)
        }
        assertEquals(11, AdjustmentParam.entries.size)
        assertFalse(adj.isIdentity)
    }

    @Test
    fun cropRectClampsBoundsSafely() {
        val invalid = CropRectNormalized(left = -0.5f, top = 0.99f, right = 0.01f, bottom = 2f).clamped()
        assertTrue(invalid.left >= 0f)
        assertTrue(invalid.right <= 1f)
        assertTrue(invalid.top >= 0f)
        assertTrue(invalid.bottom <= 1f)
        assertTrue(invalid.width >= 0.05f)
        assertTrue(invalid.height >= 0.05f)
    }

    @Test
    fun exifParsersFormatCameraMetadataAndGpsAccurately() {
        assertEquals("f/1.8", PhotoExifMetadataDataSource.formatAperture("18/10"))
        assertEquals("f/2", PhotoExifMetadataDataSource.formatAperture("2.0"))
        assertEquals("1/250 s", PhotoExifMetadataDataSource.formatExposureTime("0.004"))
        assertEquals("2 s", PhotoExifMetadataDataSource.formatExposureTime("2/1"))
        assertEquals("26 mm", PhotoExifMetadataDataSource.formatFocalLength("2600/100"))
        assertEquals("ISO 400", PhotoExifMetadataDataSource.formatIso("400"))

        val lat = PhotoExifMetadataDataSource.parseGpsCoordinate("16/1,30/1,0/1", "S")
        val lon = PhotoExifMetadataDataSource.parseGpsCoordinate("68/1,9/1,0/1", "W")
        assertNotNull(lat)
        assertNotNull(lon)
        assertEquals(-16.5, lat!!, 0.0001)
        assertEquals(-68.15, lon!!, 0.0001)
    }

    @Test
    fun aspectRatioPresetsIncludeRequestedVerticalAndHorizontalRatios() {
        val labels = AspectRatioPreset.entries.map { it.label }.toSet()
        val required = listOf(
            "Libre", "Original", "1:1",
            "3:4", "2:3", "3:5", "4:5", "5:7", "9:16",
            "4:3", "3:2", "5:3", "5:4", "7:5", "16:9"
        )
        for (label in required) {
            assertTrue("Missing aspect ratio preset $label", labels.contains(label))
        }
    }

    @Test
    fun superResolutionCatalogExposesBothStagedModels() {
        assertEquals(2, SuperResolutionModel.entries.size)
        assertEquals(
            "models/super_resolution/real_esrgan_general_x4v3.tflite",
            SuperResolutionModel.GENERAL_X4V3.assetPath
        )
        assertEquals(
            "models/super_resolution/4x_ultrasharp.tflite",
            SuperResolutionModel.ULTRA_SHARP.assetPath
        )
        assertEquals(
            "models/super_resolution/4x_ultrasharp_metadata.json",
            SuperResolutionModel.ULTRA_SHARP.metadataAssetPath
        )
        for (model in SuperResolutionModel.entries) {
            assertFalse("Model description should not expose file size", model.description.contains("MB"))
            assertFalse("Model display name should not expose x4/4x", model.displayName.lowercase().contains("4x") || model.displayName.lowercase().contains("x4"))
        }
    }
}
