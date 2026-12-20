package com.jhendefr.pixelupia

import com.jhendefr.pixelupia.domain.classifier.ScreenshotSourceClassifier
import com.jhendefr.pixelupia.domain.model.AlbumGroup
import com.jhendefr.pixelupia.domain.model.AlbumOrganizationState
import com.jhendefr.pixelupia.domain.model.AlbumSortOrder
import com.jhendefr.pixelupia.domain.model.AlbumViewMode
import com.jhendefr.pixelupia.domain.usecase.BuildAlbumDisplayListUseCase
import com.jhendefr.pixelupia.domain.usecase.PureAlbumDescriptor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlbumsAndScreenshotsTest {

    @Test
    fun albumViewModeCyclesThroughAllFiveModes() {
        var mode = AlbumViewMode.GRID_2
        val visited = mutableListOf(mode)
        repeat(5) {
            mode = mode.next()
            visited.add(mode)
        }
        assertEquals(
            listOf(
                AlbumViewMode.GRID_2,
                AlbumViewMode.GRID_3,
                AlbumViewMode.GRID_4,
                AlbumViewMode.LIST_VERTICAL,
                AlbumViewMode.LIST_HORIZONTAL,
                AlbumViewMode.GRID_2
            ),
            visited
        )
    }

    @Test
    fun screenshotClassifierNormalizesPackagesActivitiesAndOemFilenames() {
        assertEquals(
            "WhatsApp",
            ScreenshotSourceClassifier.extractSourceApp("Screenshot_2026-04-10-14-30-22-123_com.whatsapp.jpg")
        )
        assertEquals(
            "Instagram",
            ScreenshotSourceClassifier.extractSourceApp("Screenshot_2026-04-10-14-30-22_com.instagram.android-edit.png")
        )
        assertEquals(
            "TikTok",
            ScreenshotSourceClassifier.extractSourceApp("Screenshot_20260410_143022_com.zhiliaoapp.musically.png")
        )
        assertEquals(
            "YouTube",
            ScreenshotSourceClassifier.extractSourceApp("Screenshot_20260410_143022_com.google.android.youtube.MainActivity.jpg")
        )
        assertEquals(
            "Chrome",
            ScreenshotSourceClassifier.extractSourceApp("Screenshot_20260410-143022_Chrome.png")
        )
        assertEquals(
            "Telegram",
            ScreenshotSourceClassifier.extractSourceApp("Screenshot_2026-04-10-14-30-22_org.telegram.messenger.jpg")
        )
        assertEquals(
            "My Reader",
            ScreenshotSourceClassifier.extractSourceApp("Screenshot_2026-04-10-14-30-22_com.acme.myReader.MainActivity.png")
        )
        assertNull(
            ScreenshotSourceClassifier.extractSourceApp("Screenshot_20260410-143022.png")
        )
        assertNull(
            ScreenshotSourceClassifier.extractSourceApp("IMG_20260410_143022.jpg")
        )
    }

    @Test
    fun screenshotClassifierExifExtractorFiltersOsNoiseAndAcceptsAppTags() {
        assertNull(
            ScreenshotSourceClassifier.extractFromExifMetadata("Android 14", null)
        )
        assertNull(
            ScreenshotSourceClassifier.extractFromExifMetadata("One UI 6.1", "Screenshot")
        )
        assertEquals(
            "WhatsApp",
            ScreenshotSourceClassifier.extractFromExifMetadata("com.whatsapp", null)
        )
        assertEquals(
            "Spotify",
            ScreenshotSourceClassifier.extractFromExifMetadata(null, "Spotify")
        )
    }

    @Test
    fun buildAlbumDisplayListPreservesFifoPinningOrderAndHandlesGroupingHidingAndSorting() {
        val useCase = BuildAlbumDisplayListUseCase()

        val albums = listOf(
            PureAlbumDescriptor("Camera", photoCount = 120, lastModified = 5000L, totalSize = 500_000_000L),
            PureAlbumDescriptor("Viajes", photoCount = 40, lastModified = 3000L, totalSize = 150_000_000L),
            PureAlbumDescriptor("Playa", photoCount = 25, lastModified = 4000L, totalSize = 80_000_000L),
            PureAlbumDescriptor("Memes", photoCount = 300, lastModified = 1000L, totalSize = 40_000_000L),
            PureAlbumDescriptor("Oculto", photoCount = 10, lastModified = 9000L, totalSize = 10_000_000L)
        )

        val group = AlbumGroup(id = "g1", name = "Vacaciones", albumNames = listOf("Viajes", "Playa"))
        // Fijamos primero Memes, luego Vacaciones, luego Camera -> deben aparecer en ese exacto orden FIFO
        val org = AlbumOrganizationState(
            sortOrder = AlbumSortOrder.NAME_ASC,
            pinnedKeysOrder = listOf("Memes", group.pinKey, "Camera"),
            hiddenAlbumNames = setOf("Oculto"),
            groups = listOf(group)
        )

        val (visible, hidden) = useCase.organizePure(albums, org)

        assertEquals(listOf("Oculto"), hidden)
        assertEquals(3, visible.size)
        assertEquals("Memes", visible[0].title)
        assertEquals("Vacaciones", visible[1].title)
        assertEquals("Camera", visible[2].title)
        assertTrue(visible.all { it.isPinned })

        val groupEntry = visible[1]
        assertTrue(groupEntry.isGroup)
        assertEquals(65, groupEntry.photoCount)
        assertEquals(230_000_000L, groupEntry.totalSize)
        assertEquals(4000L, groupEntry.lastModified)
        assertFalse(visible[0].isGroup)
    }
}
