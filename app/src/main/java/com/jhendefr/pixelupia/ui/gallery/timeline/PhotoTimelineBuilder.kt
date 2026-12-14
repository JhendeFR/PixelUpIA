package com.jhendefr.pixelupia.ui.gallery.timeline

import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.domain.model.SortOrder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Representa una fila plana dentro del timeline de fotos de PixelUp IA.
 * Permite renderizar tanto cuadriculas uniformes (3/4/5 columnas) como
 * composiciones dinamicas tipo mosaico agrupadas por fecha en un unico LazyColumn
 * de alto rendimiento (optimizado para 10,000+ fotos).
 */
sealed interface TimelineRow<out T> {
    val key: String
    val fastScrollLabel: String
    val datePillLabel: String?

    fun containsId(id: Long, idOf: (T) -> Long): Boolean

    data class DateHeader(
        override val key: String,
        val dayKey: Int,
        val title: String,
        val photoCount: Int,
        val photoIds: List<Long>,
        override val fastScrollLabel: String,
        override val datePillLabel: String
    ) : TimelineRow<Nothing> {
        override fun containsId(id: Long, idOf: (Nothing) -> Long): Boolean = false
    }

    data class HeroPhoto<T>(
        override val key: String,
        val photo: T,
        val aspectRatio: Float = 1.48f,
        override val fastScrollLabel: String,
        override val datePillLabel: String?
    ) : TimelineRow<T> {
        override fun containsId(id: Long, idOf: (T) -> Long): Boolean = idOf(photo) == id
    }

    data class TwoSplitPhotos<T>(
        override val key: String,
        val left: T,
        val right: T,
        override val fastScrollLabel: String,
        override val datePillLabel: String?
    ) : TimelineRow<T> {
        override fun containsId(id: Long, idOf: (T) -> Long): Boolean =
            idOf(left) == id || idOf(right) == id
    }

    /**
     * Bloque asimetrico de 3 columnas estilo Google Photos:
     * 1 imagen destacada 2x2 (2/3 del ancho) junto a 2 imagenes cuadradas apiladas (1/3 del ancho).
     */
    data class Asymmetric3ColBlock<T>(
        override val key: String,
        val bigPhoto: T,
        val stackedTop: T,
        val stackedBottom: T,
        val bigOnRight: Boolean,
        override val fastScrollLabel: String,
        override val datePillLabel: String?
    ) : TimelineRow<T> {
        override fun containsId(id: Long, idOf: (T) -> Long): Boolean =
            idOf(bigPhoto) == id || idOf(stackedTop) == id || idOf(stackedBottom) == id
    }

    /**
     * Bloque asimetrico de 4 columnas:
     * 1 imagen destacada 2x2 (2/4 del ancho) junto a una subcuadricula 2x2 de 4 imagenes (2/4 del ancho).
     */
    data class Asymmetric4ColBlock<T>(
        override val key: String,
        val bigPhoto: T,
        val smallPhotos: List<T>,
        val bigOnRight: Boolean,
        override val fastScrollLabel: String,
        override val datePillLabel: String?
    ) : TimelineRow<T> {
        override fun containsId(id: Long, idOf: (T) -> Long): Boolean =
            idOf(bigPhoto) == id || smallPhotos.any { idOf(it) == id }
    }

    data class UniformRow<T>(
        override val key: String,
        val photos: List<T>,
        val columns: Int,
        override val fastScrollLabel: String,
        override val datePillLabel: String?
    ) : TimelineRow<T> {
        override fun containsId(id: Long, idOf: (T) -> Long): Boolean = photos.any { idOf(it) == id }
    }
}

fun TimelineRow<Photo>.containsPhoto(photoId: Long): Boolean = containsId(photoId) { it.id }

object PhotoTimelineBuilder {

    fun isDateSort(sortOrder: SortOrder): Boolean =
        sortOrder == SortOrder.DATE_DESC || sortOrder == SortOrder.DATE_ASC

    fun build(
        photos: List<Photo>,
        sortOrder: SortOrder,
        columns: Int,
        dynamicDateLayoutEnabled: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
        locale: Locale = Locale.forLanguageTag("es-ES")
    ): List<TimelineRow<Photo>> = buildGeneric(
        items = photos,
        idOf = { it.id },
        dateTakenOf = { it.dateTaken },
        nameOf = { it.name },
        sizeOf = { it.size },
        sortOrder = sortOrder,
        columns = columns,
        dynamicDateLayoutEnabled = dynamicDateLayoutEnabled,
        nowMillis = nowMillis,
        locale = locale
    )

    internal fun <T> buildGeneric(
        items: List<T>,
        idOf: (T) -> Long,
        dateTakenOf: (T) -> Long,
        nameOf: (T) -> String,
        sizeOf: (T) -> Long,
        sortOrder: SortOrder,
        columns: Int,
        dynamicDateLayoutEnabled: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
        locale: Locale = Locale.forLanguageTag("es-ES")
    ): List<TimelineRow<T>> {
        if (items.isEmpty()) return emptyList()

        val safeColumns = columns.coerceIn(3, 5)
        val useDateGrouping = dynamicDateLayoutEnabled && isDateSort(sortOrder)

        val cal = Calendar.getInstance()
        cal.timeInMillis = nowMillis
        val todayYear = cal.get(Calendar.YEAR)
        val todayKey = encodeDayKey(todayYear, cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val yesterdayKey = encodeDayKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))

        val dayFormatSameYear = SimpleDateFormat("EEE, d 'de' MMM", locale)
        val dayFormatOtherYear = SimpleDateFormat("EEE, d 'de' MMM 'de' yyyy", locale)
        val monthYearFormat = SimpleDateFormat("MMM yyyy", locale)

        val dayTitleCache = HashMap<Int, String>(128)
        val monthLabelCache = HashMap<Int, String>(48)

        fun getMonthYearLabel(timestamp: Long): String {
            cal.timeInMillis = timestamp
            val monthKey = cal.get(Calendar.YEAR) * 100 + cal.get(Calendar.MONTH)
            return monthLabelCache.getOrPut(monthKey) {
                capitalizeFirst(monthYearFormat.format(Date(timestamp)).replace(".", ""), locale)
            }
        }

        fun getDayTitle(dayKey: Int, timestamp: Long, year: Int): String {
            return dayTitleCache.getOrPut(dayKey) {
                when (dayKey) {
                    todayKey -> "Hoy"
                    yesterdayKey -> "Ayer"
                    else -> {
                        val fmt = if (year == todayYear) dayFormatSameYear else dayFormatOtherYear
                        capitalizeFirst(fmt.format(Date(timestamp)).replace(".", ""), locale)
                    }
                }
            }
        }

        if (!useDateGrouping) {
            return buildFlatUniformRows(
                items = items,
                idOf = idOf,
                dateTakenOf = dateTakenOf,
                nameOf = nameOf,
                sizeOf = sizeOf,
                sortOrder = sortOrder,
                columns = safeColumns,
                monthYearProvider = ::getMonthYearLabel
            )
        }

        val rows = ArrayList<TimelineRow<T>>((items.size / safeColumns) + 64)
        var groupStart = 0

        while (groupStart < items.size) {
            val firstItem = items[groupStart]
            val firstDate = dateTakenOf(firstItem)
            cal.timeInMillis = firstDate
            val groupYear = cal.get(Calendar.YEAR)
            val groupDayKey = encodeDayKey(groupYear, cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))

            var groupEnd = groupStart + 1
            while (groupEnd < items.size) {
                cal.timeInMillis = dateTakenOf(items[groupEnd])
                val nextKey = encodeDayKey(
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
                )
                if (nextKey != groupDayKey) break
                groupEnd++
            }

            val groupItems = items.subList(groupStart, groupEnd)
            val dayTitle = getDayTitle(groupDayKey, firstDate, groupYear)
            val monthLabel = getMonthYearLabel(firstDate)

            rows.add(
                TimelineRow.DateHeader(
                    key = "header_${groupDayKey}_${idOf(firstItem)}",
                    dayKey = groupDayKey,
                    title = dayTitle,
                    photoCount = groupItems.size,
                    photoIds = groupItems.map(idOf),
                    fastScrollLabel = monthLabel,
                    datePillLabel = dayTitle
                )
            )

            when (safeColumns) {
                3 -> appendDynamic3ColRows(rows, groupItems, idOf, monthLabel, dayTitle)
                4 -> appendDynamic4ColRows(rows, groupItems, idOf, monthLabel, dayTitle)
                else -> appendUniformGroupRows(rows, groupItems, idOf, safeColumns, monthLabel, dayTitle)
            }

            groupStart = groupEnd
        }

        return rows
    }

    private fun <T> buildFlatUniformRows(
        items: List<T>,
        idOf: (T) -> Long,
        dateTakenOf: (T) -> Long,
        nameOf: (T) -> String,
        sizeOf: (T) -> Long,
        sortOrder: SortOrder,
        columns: Int,
        monthYearProvider: (Long) -> String
    ): List<TimelineRow<T>> {
        val rows = ArrayList<TimelineRow<T>>((items.size + columns - 1) / columns)
        var idx = 0
        while (idx < items.size) {
            val end = minOf(idx + columns, items.size)
            val slice = items.subList(idx, end)
            val anchor = slice.first()
            val label = fastScrollLabelForSort(
                dateTaken = dateTakenOf(anchor),
                name = nameOf(anchor),
                size = sizeOf(anchor),
                sortOrder = sortOrder,
                monthYearProvider = monthYearProvider
            )
            rows.add(
                TimelineRow.UniformRow(
                    key = "flat_${columns}_${idOf(anchor)}",
                    photos = slice,
                    columns = columns,
                    fastScrollLabel = label,
                    datePillLabel = null
                )
            )
            idx = end
        }
        return rows
    }

    private fun <T> appendDynamic3ColRows(
        out: MutableList<TimelineRow<T>>,
        groupPhotos: List<T>,
        idOf: (T) -> Long,
        monthLabel: String,
        dayTitle: String
    ) {
        val count = groupPhotos.size
        when (count) {
            1 -> {
                val p = groupPhotos[0]
                out.add(
                    TimelineRow.HeroPhoto(
                        key = "hero3_${idOf(p)}",
                        photo = p,
                        aspectRatio = 1.48f,
                        fastScrollLabel = monthLabel,
                        datePillLabel = dayTitle
                    )
                )
                return
            }
            2 -> {
                out.add(
                    TimelineRow.TwoSplitPhotos(
                        key = "split3_${idOf(groupPhotos[0])}",
                        left = groupPhotos[0],
                        right = groupPhotos[1],
                        fastScrollLabel = monthLabel,
                        datePillLabel = dayTitle
                    )
                )
                return
            }
            3 -> {
                out.add(
                    TimelineRow.HeroPhoto(
                        key = "hero3_${idOf(groupPhotos[0])}",
                        photo = groupPhotos[0],
                        aspectRatio = 1.52f,
                        fastScrollLabel = monthLabel,
                        datePillLabel = dayTitle
                    )
                )
                out.add(
                    TimelineRow.TwoSplitPhotos(
                        key = "split3_${idOf(groupPhotos[1])}",
                        left = groupPhotos[1],
                        right = groupPhotos[2],
                        fastScrollLabel = monthLabel,
                        datePillLabel = dayTitle
                    )
                )
                return
            }
        }

        out.add(
            TimelineRow.HeroPhoto(
                key = "hero3_${idOf(groupPhotos[0])}",
                photo = groupPhotos[0],
                aspectRatio = 1.48f,
                fastScrollLabel = monthLabel,
                datePillLabel = dayTitle
            )
        )

        var i = 1
        var step = 0
        var asymIndex = 0
        while (i < count) {
            val rem = count - i
            if (rem >= 3) {
                if (step % 2 == 0) {
                    val slice = groupPhotos.subList(i, i + 3)
                    out.add(
                        TimelineRow.UniformRow(
                            key = "u3_${idOf(slice[0])}",
                            photos = slice,
                            columns = 3,
                            fastScrollLabel = monthLabel,
                            datePillLabel = dayTitle
                        )
                    )
                } else {
                    val bigOnRight = (asymIndex % 2 == 0)
                    val bigPhoto = if (bigOnRight) groupPhotos[i + 2] else groupPhotos[i]
                    val topPhoto = if (bigOnRight) groupPhotos[i] else groupPhotos[i + 1]
                    val bottomPhoto = if (bigOnRight) groupPhotos[i + 1] else groupPhotos[i + 2]
                    out.add(
                        TimelineRow.Asymmetric3ColBlock(
                            key = "asym3_${idOf(groupPhotos[i])}",
                            bigPhoto = bigPhoto,
                            stackedTop = topPhoto,
                            stackedBottom = bottomPhoto,
                            bigOnRight = bigOnRight,
                            fastScrollLabel = monthLabel,
                            datePillLabel = dayTitle
                        )
                    )
                    asymIndex++
                }
                i += 3
                step++
            } else if (rem == 2) {
                out.add(
                    TimelineRow.TwoSplitPhotos(
                        key = "split3_${idOf(groupPhotos[i])}",
                        left = groupPhotos[i],
                        right = groupPhotos[i + 1],
                        fastScrollLabel = monthLabel,
                        datePillLabel = dayTitle
                    )
                )
                i += 2
            } else {
                out.add(
                    TimelineRow.UniformRow(
                        key = "u3_${idOf(groupPhotos[i])}",
                        photos = groupPhotos.subList(i, i + 1),
                        columns = 3,
                        fastScrollLabel = monthLabel,
                        datePillLabel = dayTitle
                    )
                )
                i += 1
            }
        }
    }

    private fun <T> appendDynamic4ColRows(
        out: MutableList<TimelineRow<T>>,
        groupPhotos: List<T>,
        idOf: (T) -> Long,
        monthLabel: String,
        dayTitle: String
    ) {
        val count = groupPhotos.size
        when (count) {
            1 -> {
                out.add(
                    TimelineRow.HeroPhoto(
                        key = "hero4_${idOf(groupPhotos[0])}",
                        photo = groupPhotos[0],
                        aspectRatio = 1.85f,
                        fastScrollLabel = monthLabel,
                        datePillLabel = dayTitle
                    )
                )
                return
            }
            2 -> {
                out.add(
                    TimelineRow.TwoSplitPhotos(
                        key = "split4_${idOf(groupPhotos[0])}",
                        left = groupPhotos[0],
                        right = groupPhotos[1],
                        fastScrollLabel = monthLabel,
                        datePillLabel = dayTitle
                    )
                )
                return
            }
            3, 4 -> {
                out.add(
                    TimelineRow.UniformRow(
                        key = "u4_${idOf(groupPhotos[0])}",
                        photos = groupPhotos,
                        columns = 4,
                        fastScrollLabel = monthLabel,
                        datePillLabel = dayTitle
                    )
                )
                return
            }
        }

        var i = 0
        var step = 0
        var asymIndex = 0
        while (i < count) {
            val rem = count - i
            if (step % 2 == 0 && rem >= 5) {
                val bigOnRight = (asymIndex % 2 == 1)
                val bigPhoto = groupPhotos[i]
                val smallFour = groupPhotos.subList(i + 1, i + 5)
                out.add(
                    TimelineRow.Asymmetric4ColBlock(
                        key = "asym4_${idOf(bigPhoto)}",
                        bigPhoto = bigPhoto,
                        smallPhotos = smallFour,
                        bigOnRight = bigOnRight,
                        fastScrollLabel = monthLabel,
                        datePillLabel = dayTitle
                    )
                )
                i += 5
                asymIndex++
                step++
            } else {
                val take = minOf(4, rem)
                val slice = groupPhotos.subList(i, i + take)
                out.add(
                    TimelineRow.UniformRow(
                        key = "u4_${idOf(slice[0])}",
                        photos = slice,
                        columns = 4,
                        fastScrollLabel = monthLabel,
                        datePillLabel = dayTitle
                    )
                )
                i += take
                step++
            }
        }
    }

    private fun <T> appendUniformGroupRows(
        out: MutableList<TimelineRow<T>>,
        groupPhotos: List<T>,
        idOf: (T) -> Long,
        columns: Int,
        monthLabel: String,
        dayTitle: String
    ) {
        var i = 0
        while (i < groupPhotos.size) {
            val end = minOf(i + columns, groupPhotos.size)
            val slice = groupPhotos.subList(i, end)
            out.add(
                TimelineRow.UniformRow(
                    key = "u${columns}_${idOf(slice[0])}",
                    photos = slice,
                    columns = columns,
                    fastScrollLabel = monthLabel,
                    datePillLabel = dayTitle
                )
            )
            i = end
        }
    }

    private fun fastScrollLabelForSort(
        dateTaken: Long,
        name: String,
        size: Long,
        sortOrder: SortOrder,
        monthYearProvider: (Long) -> String
    ): String = when (sortOrder) {
        SortOrder.DATE_DESC, SortOrder.DATE_ASC -> monthYearProvider(dateTaken)
        SortOrder.NAME_ASC, SortOrder.NAME_DESC -> {
            val firstChar = name.trim().firstOrNull()?.uppercaseChar()
            if (firstChar != null && firstChar.isLetter()) firstChar.toString() else "#"
        }
        SortOrder.SIZE_DESC, SortOrder.SIZE_ASC -> formatCompactSize(size)
    }

    internal fun formatCompactSize(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
        val mb = kb / 1024.0
        return if (mb < 10.0) {
            String.format(Locale.US, "%.1f MB", mb)
        } else {
            String.format(Locale.US, "%.0f MB", mb)
        }
    }

    private fun encodeDayKey(year: Int, monthZeroBased: Int, dayOfMonth: Int): Int {
        return year * 10000 + (monthZeroBased + 1) * 100 + dayOfMonth
    }

    private fun capitalizeFirst(text: String, locale: Locale): String {
        if (text.isEmpty()) return text
        return text.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
        }
    }
}
