package com.jhendefr.pixelupia.domain.usecase

import android.net.Uri
import com.jhendefr.pixelupia.domain.classifier.ScreenshotSourceClassifier
import com.jhendefr.pixelupia.domain.model.Album
import com.jhendefr.pixelupia.domain.model.AlbumDisplayItem
import com.jhendefr.pixelupia.domain.model.AlbumGroup
import com.jhendefr.pixelupia.domain.model.AlbumOrganizationState
import com.jhendefr.pixelupia.domain.model.AlbumSortOrder
import com.jhendefr.pixelupia.domain.model.ScreenshotSubAlbum
import com.jhendefr.pixelupia.domain.model.ScreenshotSubAlbumsOrganizationState

data class OrganizedAlbumsResult(
    val visibleItems: List<AlbumDisplayItem>,
    val hiddenAlbums: List<Album>
)

data class OrganizedScreenshotSubAlbumsResult(
    val visibleSubAlbums: List<ScreenshotSubAlbum>,
    val hiddenSubAlbums: List<ScreenshotSubAlbum>
)

/**
 * Representacion pura de dominio (sin android.net.Uri) para pruebas unitarias JVM de ordenamiento,
 * agrupacion 2x2, fijado FIFO y ocultamiento.
 */
data class PureAlbumDescriptor(
    val name: String,
    val photoCount: Int,
    val lastModified: Long,
    val totalSize: Long
)

data class PureOrganizedAlbumEntry(
    val title: String,
    val isGroup: Boolean,
    val memberNames: List<String>,
    val photoCount: Int,
    val totalSize: Long,
    val lastModified: Long,
    val isPinned: Boolean
)

/**
 * Construye la lista final de albumes visibles (incluyendo tarjetas de Grupo 2x2,
 * portadas personalizadas, fijados en orden FIFO arriba y ordenamiento elegido) y los albumes ocultos.
 */
class BuildAlbumDisplayListUseCase {

    operator fun invoke(
        allAlbums: List<Album>,
        organization: AlbumOrganizationState
    ): OrganizedAlbumsResult {
        val hiddenSet = organization.hiddenAlbumNames
        val hiddenAlbums = allAlbums
            .filter { it.name in hiddenSet }
            .sortedBy { it.name.lowercase() }

        val visibleAlbums = allAlbums.filterNot { it.name in hiddenSet }
        val visibleByName = visibleAlbums.associateBy { it.name }

        val groupedAlbumNames = mutableSetOf<String>()
        val items = mutableListOf<AlbumDisplayItem>()

        // 1. Construir tarjetas de grupos de albumes (2x2 collage de portadas)
        for (group in organization.groups) {
            val members = group.albumNames.mapNotNull { visibleByName[it] }
            if (members.size >= 2) {
                members.forEach { groupedAlbumNames.add(it.name) }
                val covers = members.take(4).map { album ->
                    resolveEffectiveCoverUri(album, organization.customCovers)
                }
                items.add(
                    AlbumDisplayItem.GroupItem(
                        group = group,
                        albums = members,
                        collageCoverUris = covers,
                        photoCount = members.sumOf { it.photoCount },
                        totalSize = members.sumOf { it.totalSize },
                        lastModified = members.maxOfOrNull { it.lastModified } ?: 0L,
                        isPinned = organization.pinnedKeysOrder.contains(group.pinKey)
                    )
                )
            }
        }

        // 2. Construir tarjetas individuales para albumes no agrupados
        for (album in visibleAlbums) {
            if (album.name in groupedAlbumNames) continue
            val customRaw = organization.customCovers[album.name]
            val effectiveUri = resolveEffectiveCoverUri(album, organization.customCovers)
            items.add(
                AlbumDisplayItem.SingleAlbum(
                    album = album,
                    effectiveCoverUri = effectiveUri,
                    hasCustomCover = !customRaw.isNullOrBlank(),
                    isPinned = organization.pinnedKeysOrder.contains(album.name)
                )
            )
        }

        // 3. Fijados primero en orden FIFO (primer fijado aparece #1) + criterio de ordenamiento activo
        val pinIndexByKey = organization.pinnedKeysOrder.withIndex().associate { it.value to it.index }
        val sortedItems = items.sortedWith(buildComparator(organization.sortOrder, pinIndexByKey))
        return OrganizedAlbumsResult(
            visibleItems = sortedItems,
            hiddenAlbums = hiddenAlbums
        )
    }

    /**
     * Organiza los sub-albumes de Capturas de pantalla aplicando nombres personalizados,
     * fijado FIFO (solo dentro de sub-albumes), ocultamiento y ordenamiento.
     */
    fun organizeScreenshotSubAlbums(
        rawSubAlbums: List<ScreenshotSubAlbum>,
        organization: ScreenshotSubAlbumsOrganizationState
    ): OrganizedScreenshotSubAlbumsResult {
        val pinIndexByApp = organization.pinnedAppKeysOrder.withIndex().associate { it.value to it.index }

        val decorated = rawSubAlbums.map { sub ->
            val customTitle = organization.customDisplayNames[sub.appName]?.takeIf { it.isNotBlank() } ?: sub.appName
            sub.copy(
                displayName = customTitle,
                isPinned = pinIndexByApp.containsKey(sub.appName)
            )
        }

        val hidden = decorated
            .filter { it.appName in organization.hiddenAppKeys }
            .sortedBy { it.displayName.lowercase() }

        val visible = decorated
            .filterNot { it.appName in organization.hiddenAppKeys }
            .sortedWith(buildScreenshotComparator(organization.sortOrder, pinIndexByApp))

        return OrganizedScreenshotSubAlbumsResult(
            visibleSubAlbums = visible,
            hiddenSubAlbums = hidden
        )
    }

    /**
     * Motor puro Kotlin (sin dependencias Android) equivalente a invoke(), ideal para tests JVM.
     */
    fun organizePure(
        albums: List<PureAlbumDescriptor>,
        organization: AlbumOrganizationState
    ): Pair<List<PureOrganizedAlbumEntry>, List<String>> {
        val hiddenSet = organization.hiddenAlbumNames
        val hiddenNames = albums.filter { it.name in hiddenSet }.map { it.name }.sortedBy { it.lowercase() }
        val visible = albums.filterNot { it.name in hiddenSet }
        val byName = visible.associateBy { it.name }

        val grouped = mutableSetOf<String>()
        val entries = mutableListOf<PureOrganizedAlbumEntry>()
        val pinIndexByKey = organization.pinnedKeysOrder.withIndex().associate { it.value to it.index }
        val entryPinKey = HashMap<String, String>()

        for (group: AlbumGroup in organization.groups) {
            val members = group.albumNames.mapNotNull { byName[it] }
            if (members.size >= 2) {
                members.forEach { grouped.add(it.name) }
                entryPinKey["group:${group.name}"] = group.pinKey
                entries.add(
                    PureOrganizedAlbumEntry(
                        title = group.name,
                        isGroup = true,
                        memberNames = members.map { it.name },
                        photoCount = members.sumOf { it.photoCount },
                        totalSize = members.sumOf { it.totalSize },
                        lastModified = members.maxOfOrNull { it.lastModified } ?: 0L,
                        isPinned = pinIndexByKey.containsKey(group.pinKey)
                    )
                )
            }
        }

        for (album in visible) {
            if (album.name in grouped) continue
            entryPinKey["album:${album.name}"] = album.name
            entries.add(
                PureOrganizedAlbumEntry(
                    title = album.name,
                    isGroup = false,
                    memberNames = listOf(album.name),
                    photoCount = album.photoCount,
                    totalSize = album.totalSize,
                    lastModified = album.lastModified,
                    isPinned = pinIndexByKey.containsKey(album.name)
                )
            )
        }

        val comparator = buildPureComparator(organization.sortOrder, pinIndexByKey, entryPinKey)
        return entries.sortedWith(comparator) to hiddenNames
    }

    private fun resolveEffectiveCoverUri(album: Album, customCovers: Map<String, String>): Uri {
        val custom = customCovers[album.name]
        return if (!custom.isNullOrBlank()) {
            runCatching { Uri.parse(custom) }.getOrDefault(album.coverUri)
        } else {
            album.coverUri
        }
    }

    private fun pinOrderKeyOf(item: AlbumDisplayItem): String = when (item) {
        is AlbumDisplayItem.SingleAlbum -> item.album.name
        is AlbumDisplayItem.GroupItem -> item.group.pinKey
    }

    private fun buildComparator(
        order: AlbumSortOrder,
        pinIndexByKey: Map<String, Int>
    ): Comparator<AlbumDisplayItem> {
        val base = compareBy<AlbumDisplayItem> { item ->
            pinIndexByKey[pinOrderKeyOf(item)] ?: Int.MAX_VALUE
        }
        return when (order) {
            AlbumSortOrder.LAST_PHOTO_DESC -> base.thenByDescending { it.lastModified }.thenBy { it.displayTitle.lowercase() }
            AlbumSortOrder.LAST_PHOTO_ASC -> base.thenBy { it.lastModified }.thenBy { it.displayTitle.lowercase() }
            AlbumSortOrder.NAME_ASC -> base.thenBy { it.displayTitle.lowercase() }
            AlbumSortOrder.NAME_DESC -> base.thenByDescending { it.displayTitle.lowercase() }
            AlbumSortOrder.COUNT_DESC -> base.thenByDescending { it.photoCount }.thenBy { it.displayTitle.lowercase() }
            AlbumSortOrder.COUNT_ASC -> base.thenBy { it.photoCount }.thenBy { it.displayTitle.lowercase() }
            AlbumSortOrder.SIZE_DESC -> base.thenByDescending { it.totalSize }.thenBy { it.displayTitle.lowercase() }
            AlbumSortOrder.SIZE_ASC -> base.thenBy { it.totalSize }.thenBy { it.displayTitle.lowercase() }
        }
    }

    private fun buildScreenshotComparator(
        order: AlbumSortOrder,
        pinIndexByApp: Map<String, Int>
    ): Comparator<ScreenshotSubAlbum> {
        val base = compareBy<ScreenshotSubAlbum> { sub ->
            pinIndexByApp[sub.appName] ?: Int.MAX_VALUE
        }
        return when (order) {
            AlbumSortOrder.LAST_PHOTO_DESC -> base.thenByDescending { it.lastModified }.thenBy { it.displayName.lowercase() }
            AlbumSortOrder.LAST_PHOTO_ASC -> base.thenBy { it.lastModified }.thenBy { it.displayName.lowercase() }
            AlbumSortOrder.NAME_ASC -> base.thenBy { it.displayName.lowercase() }
            AlbumSortOrder.NAME_DESC -> base.thenByDescending { it.displayName.lowercase() }
            AlbumSortOrder.COUNT_DESC -> base
                .thenBy { !it.isPinned && it.appName == ScreenshotSourceClassifier.FALLBACK_OTHER_SCREENSHOTS }
                .thenByDescending { it.photoCount }
                .thenBy { it.displayName.lowercase() }
            AlbumSortOrder.COUNT_ASC -> base.thenBy { it.photoCount }.thenBy { it.displayName.lowercase() }
            AlbumSortOrder.SIZE_DESC -> base.thenByDescending { it.totalSize }.thenBy { it.displayName.lowercase() }
            AlbumSortOrder.SIZE_ASC -> base.thenBy { it.totalSize }.thenBy { it.displayName.lowercase() }
        }
    }

    private fun buildPureComparator(
        order: AlbumSortOrder,
        pinIndexByKey: Map<String, Int>,
        entryPinKey: Map<String, String>
    ): Comparator<PureOrganizedAlbumEntry> {
        val base = compareBy<PureOrganizedAlbumEntry> { entry ->
            val lookupKey = if (entry.isGroup) "group:${entry.title}" else "album:${entry.title}"
            val pKey = entryPinKey[lookupKey]
            pinIndexByKey[pKey] ?: Int.MAX_VALUE
        }
        return when (order) {
            AlbumSortOrder.LAST_PHOTO_DESC -> base.thenByDescending { it.lastModified }.thenBy { it.title.lowercase() }
            AlbumSortOrder.LAST_PHOTO_ASC -> base.thenBy { it.lastModified }.thenBy { it.title.lowercase() }
            AlbumSortOrder.NAME_ASC -> base.thenBy { it.title.lowercase() }
            AlbumSortOrder.NAME_DESC -> base.thenByDescending { it.title.lowercase() }
            AlbumSortOrder.COUNT_DESC -> base.thenByDescending { it.photoCount }.thenBy { it.title.lowercase() }
            AlbumSortOrder.COUNT_ASC -> base.thenBy { it.photoCount }.thenBy { it.title.lowercase() }
            AlbumSortOrder.SIZE_DESC -> base.thenByDescending { it.totalSize }.thenBy { it.title.lowercase() }
            AlbumSortOrder.SIZE_ASC -> base.thenBy { it.totalSize }.thenBy { it.title.lowercase() }
        }
    }
}
