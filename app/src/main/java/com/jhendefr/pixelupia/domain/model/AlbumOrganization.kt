package com.jhendefr.pixelupia.domain.model

import android.net.Uri

enum class AlbumViewMode(val shortLabel: String) {
    GRID_2("Cuadrícula 2 columnas"),
    GRID_3("Cuadrícula 3 columnas"),
    GRID_4("Cuadrícula 4 columnas"),
    LIST_VERTICAL("Lista"),
    LIST_HORIZONTAL("Carpetas");

    fun next(): AlbumViewMode {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

enum class AlbumSortOrder(val label: String) {
    LAST_PHOTO_DESC("Última foto"),
    LAST_PHOTO_ASC("Última foto"),
    NAME_ASC("Nombre"),
    NAME_DESC("Nombre"),
    COUNT_DESC("Cantidad"),
    COUNT_ASC("Cantidad"),
    SIZE_DESC("Peso total"),
    SIZE_ASC("Peso total")
}

data class AlbumGroup(
    val id: String,
    val name: String,
    val albumNames: List<String>,
    val createdAt: Long = System.currentTimeMillis()
) {
    val pinKey: String get() = "$GROUP_PIN_PREFIX$id"

    companion object {
        const val GROUP_PIN_PREFIX = "group:"
    }
}

data class AlbumOrganizationState(
    val viewMode: AlbumViewMode = AlbumViewMode.GRID_2,
    val sortOrder: AlbumSortOrder = AlbumSortOrder.LAST_PHOTO_DESC,
    /** Lista ordenada FIFO: los primeros albumes fijados aparecen primero. */
    val pinnedKeysOrder: List<String> = emptyList(),
    val hiddenAlbumNames: Set<String> = emptySet(),
    val customCovers: Map<String, String> = emptyMap(),
    val groups: List<AlbumGroup> = emptyList()
) {
    val pinnedKeys: Set<String> get() = pinnedKeysOrder.toSet()
}

data class ScreenshotSubAlbumsOrganizationState(
    val viewMode: AlbumViewMode = AlbumViewMode.GRID_2,
    val sortOrder: AlbumSortOrder = AlbumSortOrder.COUNT_DESC,
    /** Orden FIFO de sub-albumes fijados (exclusivo de la pantalla de sub-albumes). */
    val pinnedAppKeysOrder: List<String> = emptyList(),
    val hiddenAppKeys: Set<String> = emptySet(),
    /** Mapa canonicalAppKey -> nombre visible personalizado (no afecta la clasificacion automatica). */
    val customDisplayNames: Map<String, String> = emptyMap()
) {
    val pinnedAppKeys: Set<String> get() = pinnedAppKeysOrder.toSet()
}

sealed interface AlbumDisplayItem {
    val stableKey: String
    val displayTitle: String
    val photoCount: Int
    val totalSize: Long
    val lastModified: Long
    val isPinned: Boolean

    data class SingleAlbum(
        val album: Album,
        val effectiveCoverUri: Uri,
        val hasCustomCover: Boolean,
        override val isPinned: Boolean
    ) : AlbumDisplayItem {
        override val stableKey: String get() = "album:${album.name}"
        override val displayTitle: String get() = album.name
        override val photoCount: Int get() = album.photoCount
        override val totalSize: Long get() = album.totalSize
        override val lastModified: Long get() = album.lastModified
    }

    data class GroupItem(
        val group: AlbumGroup,
        val albums: List<Album>,
        val collageCoverUris: List<Uri>,
        override val photoCount: Int,
        override val totalSize: Long,
        override val lastModified: Long,
        override val isPinned: Boolean
    ) : AlbumDisplayItem {
        override val stableKey: String get() = group.pinKey
        override val displayTitle: String get() = group.name
    }
}

data class ScreenshotSubAlbum(
    /** Clave canonica detectada por el extractor automatico (ej. "WhatsApp", "Otras capturas"). */
    val appName: String,
    /** Nombre visible (personalizado por el usuario si lo renombro, o appName por defecto). */
    val displayName: String = appName,
    val photos: List<Photo>,
    val coverUri: Uri,
    val lastModified: Long,
    val totalSize: Long,
    val isPinned: Boolean = false
) {
    val photoCount: Int get() = photos.size
}
