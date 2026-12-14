package com.jhendefr.pixelupia

import com.jhendefr.pixelupia.domain.model.SortOrder
import com.jhendefr.pixelupia.ui.gallery.timeline.PhotoTimelineBuilder
import com.jhendefr.pixelupia.ui.gallery.timeline.TimelineRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class PhotoTimelineBuilderTest {

    private data class FakePhoto(
        val id: Long,
        val name: String,
        val dateTaken: Long,
        val size: Long
    )

    private fun buildRows(
        items: List<FakePhoto>,
        sortOrder: SortOrder = SortOrder.DATE_DESC,
        columns: Int = 3,
        dynamicDateLayoutEnabled: Boolean = true,
        nowMillis: Long = timestampOf(2026, Calendar.DECEMBER, 14, 12, 0)
    ): List<TimelineRow<FakePhoto>> = PhotoTimelineBuilder.buildGeneric(
        items = items,
        idOf = { it.id },
        dateTakenOf = { it.dateTaken },
        nameOf = { it.name },
        sizeOf = { it.size },
        sortOrder = sortOrder,
        columns = columns,
        dynamicDateLayoutEnabled = dynamicDateLayoutEnabled,
        nowMillis = nowMillis,
        locale = Locale.forLanguageTag("es-ES")
    )

    private fun extractPhotoIds(rows: List<TimelineRow<FakePhoto>>): List<Long> {
        val ids = mutableListOf<Long>()
        for (row in rows) {
            when (row) {
                is TimelineRow.DateHeader -> Unit
                is TimelineRow.HeroPhoto -> ids.add(row.photo.id)
                is TimelineRow.TwoSplitPhotos -> {
                    ids.add(row.left.id)
                    ids.add(row.right.id)
                }
                is TimelineRow.Asymmetric3ColBlock -> {
                    if (row.bigOnRight) {
                        ids.add(row.stackedTop.id)
                        ids.add(row.stackedBottom.id)
                        ids.add(row.bigPhoto.id)
                    } else {
                        ids.add(row.bigPhoto.id)
                        ids.add(row.stackedTop.id)
                        ids.add(row.stackedBottom.id)
                    }
                }
                is TimelineRow.Asymmetric4ColBlock -> {
                    ids.add(row.bigPhoto.id)
                    row.smallPhotos.forEach { ids.add(it.id) }
                }
                is TimelineRow.UniformRow -> row.photos.forEach { ids.add(it.id) }
            }
        }
        return ids
    }

    private fun timestampOf(year: Int, month: Int, day: Int, hour: Int = 10, minute: Int = 0): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun dynamic3ColLayoutMatchesGooglePhotosRhythmAndPreservesAllPhotos() {
        val now = timestampOf(2026, Calendar.DECEMBER, 14, 15, 0)
        val todayTs = timestampOf(2026, Calendar.DECEMBER, 14, 11, 0)
        val photos = (1L..7L).map { id ->
            FakePhoto(id = id, name = "IMG_$id.jpg", dateTaken = todayTs - id * 1000L, size = 2_000_000L)
        }

        val rows = buildRows(photos, columns = 3, dynamicDateLayoutEnabled = true, nowMillis = now)

        assertTrue(rows[0] is TimelineRow.DateHeader)
        assertEquals("Hoy", (rows[0] as TimelineRow.DateHeader).title)
        assertTrue(rows[1] is TimelineRow.HeroPhoto)
        assertTrue(rows[2] is TimelineRow.UniformRow)
        assertEquals(3, (rows[2] as TimelineRow.UniformRow).photos.size)
        assertTrue(rows[3] is TimelineRow.Asymmetric3ColBlock)
        assertTrue((rows[3] as TimelineRow.Asymmetric3ColBlock).bigOnRight)

        assertEquals(photos.map { it.id }, extractPhotoIds(rows))
    }

    @Test
    fun disablingDynamicLayoutProducesFlatUniformGridWithoutDateHeaders() {
        val ts1 = timestampOf(2026, Calendar.DECEMBER, 14)
        val ts2 = timestampOf(2026, Calendar.DECEMBER, 10)
        val photos = listOf(
            FakePhoto(1, "a.jpg", ts1, 1000),
            FakePhoto(2, "b.jpg", ts1, 1000),
            FakePhoto(3, "c.jpg", ts2, 1000),
            FakePhoto(4, "d.jpg", ts2, 1000)
        )

        val rows = buildRows(photos, columns = 4, dynamicDateLayoutEnabled = false)

        assertTrue(rows.none { it is TimelineRow.DateHeader })
        assertEquals(1, rows.size)
        assertTrue(rows[0] is TimelineRow.UniformRow)
        assertEquals(listOf(1L, 2L, 3L, 4L), extractPhotoIds(rows))
    }

    @Test
    fun nonDateSortsFallBackToUniformRowsWithContextualFastScrollLabels() {
        val ts = timestampOf(2026, Calendar.JUNE, 19)
        val photos = listOf(
            FakePhoto(1, "Almuerzo.jpg", ts, 5_242_880L),
            FakePhoto(2, "Bosque.jpg", ts, 512_000L),
            FakePhoto(3, "Casa.jpg", ts, 1024L)
        )

        val byName = buildRows(photos, sortOrder = SortOrder.NAME_ASC, columns = 3, dynamicDateLayoutEnabled = true)
        assertTrue(byName.none { it is TimelineRow.DateHeader })
        assertEquals("A", byName.first().fastScrollLabel)

        val bySize = buildRows(photos, sortOrder = SortOrder.SIZE_DESC, columns = 3, dynamicDateLayoutEnabled = true)
        assertTrue(bySize.none { it is TimelineRow.DateHeader })
        assertEquals("5.0 MB", bySize.first().fastScrollLabel)
    }

    @Test
    fun largeLibrary10000PhotosBuildsFastAndPreservesEveryPhotoAcrossAllColumnCounts() {
        val baseTs = timestampOf(2026, Calendar.DECEMBER, 14, 18, 0)
        val oneHourMs = 3_600_000L
        val tenThousandPhotos = (1..10_000).map { i ->
            FakePhoto(
                id = i.toLong(),
                name = "IMG_$i.jpg",
                dateTaken = baseTs - (i * oneHourMs),
                size = 1_500_000L
            )
        }
        val expectedIds = tenThousandPhotos.map { it.id }

        for (cols in listOf(3, 4, 5)) {
            val rows = buildRows(
                items = tenThousandPhotos,
                sortOrder = SortOrder.DATE_DESC,
                columns = cols,
                dynamicDateLayoutEnabled = true,
                nowMillis = baseTs
            )
            assertEquals("Column count $cols dropped or reordered photos", expectedIds, extractPhotoIds(rows))
            assertTrue("Expected unique keys for $cols columns", rows.map { it.key }.distinct().size == rows.size)
            assertFalse("Fast-scroll labels must not be blank", rows.any { it.fastScrollLabel.isBlank() })
        }
    }
}
