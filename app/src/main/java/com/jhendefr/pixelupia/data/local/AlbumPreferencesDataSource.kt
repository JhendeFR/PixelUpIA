package com.jhendefr.pixelupia.data.local

import android.content.Context
import android.content.SharedPreferences
import com.jhendefr.pixelupia.domain.model.AlbumGroup
import com.jhendefr.pixelupia.domain.model.AlbumOrganizationState
import com.jhendefr.pixelupia.domain.model.AlbumSortOrder
import com.jhendefr.pixelupia.domain.model.AlbumViewMode
import com.jhendefr.pixelupia.domain.model.ScreenshotSubAlbumsOrganizationState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Persistencia local de la organizacion de Albumes y Sub-albumes de Capturas:
 * vistas (2/3/4 cols, lista vertical, lista horizontal), ordenamiento, fijado FIFO,
 * ocultos, portadas personalizadas, grupos y renombres de sub-albumes.
 */
class AlbumPreferencesDataSource(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("pixelup_album_organization_prefs", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<AlbumOrganizationState> = _state.asStateFlow()

    private val _screenshotSubAlbumsState = MutableStateFlow(loadScreenshotState())
    val screenshotSubAlbumsState: StateFlow<ScreenshotSubAlbumsOrganizationState> =
        _screenshotSubAlbumsState.asStateFlow()

    // --- Albumes principales ---

    fun setViewMode(mode: AlbumViewMode) {
        prefs.edit().putString(KEY_VIEW_MODE, mode.name).apply()
        _state.value = _state.value.copy(viewMode = mode)
    }

    fun setSortOrder(order: AlbumSortOrder) {
        prefs.edit().putString(KEY_SORT_ORDER, order.name).apply()
        _state.value = _state.value.copy(sortOrder = order)
    }

    fun togglePinned(key: String): Boolean {
        val current = _state.value.pinnedKeysOrder.toMutableList()
        val nowPinned = if (current.contains(key)) {
            current.remove(key)
            false
        } else {
            current.add(key) // FIFO: los primeros fijados quedan al inicio
            true
        }
        saveStringList(KEY_PINNED_KEYS_ORDER, current)
        _state.value = _state.value.copy(pinnedKeysOrder = current)
        return nowPinned
    }

    fun setPinned(keys: Collection<String>, pinned: Boolean) {
        val current = _state.value.pinnedKeysOrder.toMutableList()
        if (pinned) {
            for (k in keys) {
                if (!current.contains(k)) current.add(k)
            }
        } else {
            current.removeAll(keys.toSet())
        }
        saveStringList(KEY_PINNED_KEYS_ORDER, current)
        _state.value = _state.value.copy(pinnedKeysOrder = current)
    }

    fun hideAlbums(albumNames: Collection<String>) {
        if (albumNames.isEmpty()) return
        val current = _state.value.hiddenAlbumNames.toMutableSet()
        current.addAll(albumNames)
        prefs.edit().putStringSet(KEY_HIDDEN_ALBUMS, current).apply()
        _state.value = _state.value.copy(hiddenAlbumNames = current)
    }

    fun unhideAlbum(albumName: String) {
        val current = _state.value.hiddenAlbumNames.toMutableSet()
        if (current.remove(albumName)) {
            prefs.edit().putStringSet(KEY_HIDDEN_ALBUMS, current).apply()
            _state.value = _state.value.copy(hiddenAlbumNames = current)
        }
    }

    fun setCustomCover(albumName: String, coverUriString: String?) {
        val current = _state.value.customCovers.toMutableMap()
        if (coverUriString.isNullOrBlank()) {
            current.remove(albumName)
        } else {
            current[albumName] = coverUriString
        }
        saveStringMap(KEY_CUSTOM_COVERS, current)
        _state.value = _state.value.copy(customCovers = current)
    }

    fun createGroup(name: String, albumNames: List<String>): AlbumGroup? {
        val cleanName = name.trim()
        val distinctAlbums = albumNames.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (cleanName.isBlank() || distinctAlbums.size < 2) return null

        val albumSet = distinctAlbums.toSet()
        val cleanedExisting = _state.value.groups.mapNotNull { group ->
            val remaining = group.albumNames.filterNot { it in albumSet }
            if (remaining.size >= 2) group.copy(albumNames = remaining) else null
        }

        val created = AlbumGroup(
            id = UUID.randomUUID().toString().take(12),
            name = cleanName,
            albumNames = distinctAlbums,
            createdAt = System.currentTimeMillis()
        )
        val updated = cleanedExisting + created
        saveGroups(updated)
        _state.value = _state.value.copy(groups = updated)
        return created
    }

    fun renameGroup(groupId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isBlank()) return
        val updated = _state.value.groups.map { group ->
            if (group.id == groupId) group.copy(name = clean) else group
        }
        saveGroups(updated)
        _state.value = _state.value.copy(groups = updated)
    }

    fun removeAlbumFromGroup(groupId: String, albumName: String) {
        val updated = _state.value.groups.mapNotNull { group ->
            if (group.id != groupId) {
                group
            } else {
                val remaining = group.albumNames.filterNot { it == albumName }
                if (remaining.size >= 2) group.copy(albumNames = remaining) else null
            }
        }
        saveGroups(updated)
        _state.value = _state.value.copy(groups = updated)
    }

    fun dissolveGroup(groupId: String) {
        val updated = _state.value.groups.filterNot { it.id == groupId }
        val pinned = _state.value.pinnedKeysOrder.filterNot { it == "${AlbumGroup.GROUP_PIN_PREFIX}$groupId" }
        saveGroups(updated)
        saveStringList(KEY_PINNED_KEYS_ORDER, pinned)
        _state.value = _state.value.copy(groups = updated, pinnedKeysOrder = pinned)
    }

    fun migrateAlbumName(oldName: String, newName: String) {
        if (oldName == newName || newName.isBlank()) return
        val cur = _state.value

        val updatedPins = cur.pinnedKeysOrder.map { if (it == oldName) newName else it }.distinct()
        val updatedHidden = cur.hiddenAlbumNames.map { if (it == oldName) newName else it }.toSet()
        val updatedCovers = cur.customCovers.toMutableMap().apply {
            val cover = remove(oldName)
            if (cover != null) put(newName, cover)
        }
        val updatedGroups = cur.groups.map { group ->
            if (group.albumNames.contains(oldName)) {
                group.copy(albumNames = group.albumNames.map { if (it == oldName) newName else it }.distinct())
            } else {
                group
            }
        }

        saveStringList(KEY_PINNED_KEYS_ORDER, updatedPins)
        prefs.edit().putStringSet(KEY_HIDDEN_ALBUMS, updatedHidden).apply()
        saveStringMap(KEY_CUSTOM_COVERS, updatedCovers)
        saveGroups(updatedGroups)

        _state.value = cur.copy(
            pinnedKeysOrder = updatedPins,
            hiddenAlbumNames = updatedHidden,
            customCovers = updatedCovers,
            groups = updatedGroups
        )
    }

    // --- Sub-albumes de Capturas de pantalla ---

    fun cycleScreenshotViewMode(): AlbumViewMode {
        val next = _screenshotSubAlbumsState.value.viewMode.next()
        prefs.edit().putString(KEY_SS_VIEW_MODE, next.name).apply()
        _screenshotSubAlbumsState.value = _screenshotSubAlbumsState.value.copy(viewMode = next)
        return next
    }

    fun setScreenshotSortOrder(order: AlbumSortOrder) {
        prefs.edit().putString(KEY_SS_SORT_ORDER, order.name).apply()
        _screenshotSubAlbumsState.value = _screenshotSubAlbumsState.value.copy(sortOrder = order)
    }

    fun setScreenshotSubAlbumsPinned(appKeys: Collection<String>, pinned: Boolean) {
        val current = _screenshotSubAlbumsState.value.pinnedAppKeysOrder.toMutableList()
        if (pinned) {
            for (key in appKeys) {
                if (!current.contains(key)) current.add(key)
            }
        } else {
            current.removeAll(appKeys.toSet())
        }
        saveStringList(KEY_SS_PINNED_ORDER, current)
        _screenshotSubAlbumsState.value = _screenshotSubAlbumsState.value.copy(pinnedAppKeysOrder = current)
    }

    fun hideScreenshotSubAlbums(appKeys: Collection<String>) {
        if (appKeys.isEmpty()) return
        val current = _screenshotSubAlbumsState.value.hiddenAppKeys.toMutableSet()
        current.addAll(appKeys)
        prefs.edit().putStringSet(KEY_SS_HIDDEN_KEYS, current).apply()
        _screenshotSubAlbumsState.value = _screenshotSubAlbumsState.value.copy(hiddenAppKeys = current)
    }

    fun unhideScreenshotSubAlbum(appKey: String) {
        val current = _screenshotSubAlbumsState.value.hiddenAppKeys.toMutableSet()
        if (current.remove(appKey)) {
            prefs.edit().putStringSet(KEY_SS_HIDDEN_KEYS, current).apply()
            _screenshotSubAlbumsState.value = _screenshotSubAlbumsState.value.copy(hiddenAppKeys = current)
        }
    }

    fun renameScreenshotSubAlbum(canonicalAppKey: String, customDisplayName: String) {
        val clean = customDisplayName.trim()
        val current = _screenshotSubAlbumsState.value.customDisplayNames.toMutableMap()
        if (clean.isBlank() || clean == canonicalAppKey) {
            current.remove(canonicalAppKey)
        } else {
            current[canonicalAppKey] = clean
        }
        saveStringMap(KEY_SS_CUSTOM_NAMES, current)
        _screenshotSubAlbumsState.value = _screenshotSubAlbumsState.value.copy(customDisplayNames = current)
    }

    // --- Carga y serializacion ---

    private fun parseViewMode(raw: String?): AlbumViewMode {
        return when (raw) {
            "GRID" -> AlbumViewMode.GRID_2
            "LIST" -> AlbumViewMode.LIST_VERTICAL
            null -> AlbumViewMode.GRID_2
            else -> runCatching { AlbumViewMode.valueOf(raw) }.getOrDefault(AlbumViewMode.GRID_2)
        }
    }

    private fun loadState(): AlbumOrganizationState {
        val viewMode = parseViewMode(prefs.getString(KEY_VIEW_MODE, null))
        val sortOrder = runCatching {
            AlbumSortOrder.valueOf(
                prefs.getString(KEY_SORT_ORDER, AlbumSortOrder.LAST_PHOTO_DESC.name)
                    ?: AlbumSortOrder.LAST_PHOTO_DESC.name
            )
        }.getOrDefault(AlbumSortOrder.LAST_PHOTO_DESC)

        // Migrar desde antiguo Set si existia y la lista FIFO aun no existe
        val pinnedOrder = if (prefs.contains(KEY_PINNED_KEYS_ORDER)) {
            loadStringList(KEY_PINNED_KEYS_ORDER)
        } else {
            val legacy = prefs.getStringSet(KEY_PINNED_KEYS_LEGACY, emptySet())?.toList().orEmpty()
            if (legacy.isNotEmpty()) saveStringList(KEY_PINNED_KEYS_ORDER, legacy)
            legacy
        }

        val hidden = prefs.getStringSet(KEY_HIDDEN_ALBUMS, emptySet())?.toSet() ?: emptySet()
        val covers = loadStringMap(KEY_CUSTOM_COVERS)
        val groups = loadGroups()

        return AlbumOrganizationState(
            viewMode = viewMode,
            sortOrder = sortOrder,
            pinnedKeysOrder = pinnedOrder,
            hiddenAlbumNames = hidden,
            customCovers = covers,
            groups = groups
        )
    }

    private fun loadScreenshotState(): ScreenshotSubAlbumsOrganizationState {
        val viewMode = parseViewMode(prefs.getString(KEY_SS_VIEW_MODE, null))
        val sortOrder = runCatching {
            AlbumSortOrder.valueOf(
                prefs.getString(KEY_SS_SORT_ORDER, AlbumSortOrder.COUNT_DESC.name)
                    ?: AlbumSortOrder.COUNT_DESC.name
            )
        }.getOrDefault(AlbumSortOrder.COUNT_DESC)
        val pinnedOrder = loadStringList(KEY_SS_PINNED_ORDER)
        val hidden = prefs.getStringSet(KEY_SS_HIDDEN_KEYS, emptySet())?.toSet() ?: emptySet()
        val customNames = loadStringMap(KEY_SS_CUSTOM_NAMES)
        return ScreenshotSubAlbumsOrganizationState(
            viewMode = viewMode,
            sortOrder = sortOrder,
            pinnedAppKeysOrder = pinnedOrder,
            hiddenAppKeys = hidden,
            customDisplayNames = customNames
        )
    }

    private fun loadStringList(key: String): List<String> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val result = ArrayList<String>(arr.length())
            for (i in 0 until arr.length()) {
                arr.optString(i).takeIf { it.isNotBlank() }?.let { result.add(it) }
            }
            result.distinct()
        }.getOrDefault(emptyList())
    }

    private fun saveStringList(key: String, values: List<String>) {
        val arr = JSONArray()
        values.distinct().forEach { arr.put(it) }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    private fun loadStringMap(key: String): Map<String, String> {
        val raw = prefs.getString(key, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = LinkedHashMap<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optString(k)
                if (k.isNotBlank() && v.isNotBlank()) result[k] = v
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun saveStringMap(key: String, map: Map<String, String>) {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString(key, obj.toString()).apply()
    }

    private fun loadGroups(): List<AlbumGroup> {
        val raw = prefs.getString(KEY_GROUPS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            val list = ArrayList<AlbumGroup>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val name = obj.optString("name").takeIf { it.isNotBlank() } ?: continue
                val albumsJson = obj.optJSONArray("albumNames") ?: continue
                val albumNames = mutableListOf<String>()
                for (j in 0 until albumsJson.length()) {
                    albumsJson.optString(j).takeIf { it.isNotBlank() }?.let { albumNames.add(it) }
                }
                if (albumNames.isNotEmpty()) {
                    list.add(
                        AlbumGroup(
                            id = id,
                            name = name,
                            albumNames = albumNames.distinct(),
                            createdAt = obj.optLong("createdAt", 0L)
                        )
                    )
                }
            }
            list
        }.getOrDefault(emptyList())
    }

    private fun saveGroups(groups: List<AlbumGroup>) {
        val array = JSONArray()
        for (group in groups) {
            val obj = JSONObject().apply {
                put("id", group.id)
                put("name", group.name)
                put("createdAt", group.createdAt)
                val albumsArr = JSONArray()
                group.albumNames.forEach { albumsArr.put(it) }
                put("albumNames", albumsArr)
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_GROUPS, array.toString()).apply()
    }

    companion object {
        private const val KEY_VIEW_MODE = "album_view_mode"
        private const val KEY_SORT_ORDER = "album_sort_order"
        private const val KEY_PINNED_KEYS_LEGACY = "album_pinned_keys"
        private const val KEY_PINNED_KEYS_ORDER = "album_pinned_keys_order_json"
        private const val KEY_HIDDEN_ALBUMS = "album_hidden_names"
        private const val KEY_CUSTOM_COVERS = "album_custom_covers_json"
        private const val KEY_GROUPS = "album_groups_json"

        private const val KEY_SS_VIEW_MODE = "ss_subalbums_view_mode"
        private const val KEY_SS_SORT_ORDER = "ss_subalbums_sort_order"
        private const val KEY_SS_PINNED_ORDER = "ss_subalbums_pinned_order_json"
        private const val KEY_SS_HIDDEN_KEYS = "ss_subalbums_hidden_keys"
        private const val KEY_SS_CUSTOM_NAMES = "ss_subalbums_custom_names_json"
    }
}
