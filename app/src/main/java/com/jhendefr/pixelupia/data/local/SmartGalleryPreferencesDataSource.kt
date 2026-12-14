package com.jhendefr.pixelupia.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class SmartGalleryPreferencesDataSource(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("snapvault_smart_gallery_prefs", Context.MODE_PRIVATE)

    private val keyHiddenCollections = "hidden_smart_collection_ids"
    private val keyChosenFolders = "chosen_index_folder_names"
    private val keyShowIndexedCount = "show_indexed_count_toggle"
    private val keyFilterChips = "custom_filter_chips_list"
    private val keyGridColumnCount = "gallery_grid_column_count"
    private val keyDynamicDateLayout = "gallery_dynamic_date_layout"

    private val defaultFilterChips = listOf("Lugares", "Documentos", "Ropa", "Eventos", "Pagos", "Mascotas", "Codigos QR")

    private val _hiddenCollectionsFlow = MutableStateFlow(loadHiddenCollections())
    val hiddenCollectionsFlow: Flow<Set<String>> = _hiddenCollectionsFlow.asStateFlow()

    private val _chosenFoldersFlow = MutableStateFlow(loadChosenFolders())
    val chosenFoldersFlow: Flow<Set<String>> = _chosenFoldersFlow.asStateFlow()

    private val _showIndexedCountFlow = MutableStateFlow(loadShowIndexedCount())
    val showIndexedCountFlow: Flow<Boolean> = _showIndexedCountFlow.asStateFlow()

    private val _activeFilterChipsFlow = MutableStateFlow(loadActiveFilterChips())
    val activeFilterChipsFlow: Flow<List<String>> = _activeFilterChipsFlow.asStateFlow()

    private val _gridColumnCountFlow = MutableStateFlow(loadGridColumnCount())
    val gridColumnCountFlow: Flow<Int> = _gridColumnCountFlow.asStateFlow()

    private val _isDynamicDateLayoutFlow = MutableStateFlow(loadDynamicDateLayout())
    val isDynamicDateLayoutFlow: Flow<Boolean> = _isDynamicDateLayoutFlow.asStateFlow()

    private fun loadHiddenCollections(): Set<String> {
        return prefs.getStringSet(keyHiddenCollections, emptySet()) ?: emptySet()
    }

    private fun loadChosenFolders(): Set<String> {
        val stored = prefs.getStringSet(keyChosenFolders, null)
        return stored ?: emptySet()
    }

    private fun loadShowIndexedCount(): Boolean {
        return prefs.getBoolean(keyShowIndexedCount, true)
    }

    private fun loadActiveFilterChips(): List<String> {
        val raw = prefs.getString(keyFilterChips, null)
        return if (raw.isNullOrBlank()) {
            defaultFilterChips
        } else {
            raw.split(",").map { it.trim() }.filter { it.isNotBlank() }
        }
    }

    fun saveActiveFilterChips(chips: List<String>) {
        val clean = chips.map { it.trim() }.filter { it.isNotBlank() && !it.equals("Todos", ignoreCase = true) }.distinct()
        val toSave = if (clean.isEmpty()) defaultFilterChips else clean
        prefs.edit().putString(keyFilterChips, toSave.joinToString(",")).apply()
        _activeFilterChipsFlow.value = toSave
    }

    fun resetFilterChipsToDefault() {
        prefs.edit().remove(keyFilterChips).apply()
        _activeFilterChipsFlow.value = defaultFilterChips
    }

    fun hideCollection(collectionId: String) {
        val current = loadHiddenCollections().toMutableSet()
        current.add(collectionId)
        prefs.edit().putStringSet(keyHiddenCollections, current).apply()
        _hiddenCollectionsFlow.value = current
    }

    fun unhideCollection(collectionId: String) {
        val current = loadHiddenCollections().toMutableSet()
        current.remove(collectionId)
        prefs.edit().putStringSet(keyHiddenCollections, current).apply()
        _hiddenCollectionsFlow.value = current
    }

    fun isCollectionHidden(collectionId: String): Boolean {
        return loadHiddenCollections().contains(collectionId)
    }

    fun setChosenFolders(folders: Set<String>) {
        prefs.edit().putStringSet(keyChosenFolders, folders).apply()
        _chosenFoldersFlow.value = folders
    }

    fun toggleFolderIndexing(folderName: String) {
        val current = loadChosenFolders().toMutableSet()
        if (current.contains(folderName)) {
            current.remove(folderName)
        } else {
            current.add(folderName)
        }
        prefs.edit().putStringSet(keyChosenFolders, current).apply()
        _chosenFoldersFlow.value = current
    }

    fun toggleShowIndexedCount(): Boolean {
        val current = loadShowIndexedCount()
        val newValue = !current
        prefs.edit().putBoolean(keyShowIndexedCount, newValue).apply()
        _showIndexedCountFlow.value = newValue
        return newValue
    }

    private fun loadGridColumnCount(): Int {
        return prefs.getInt(keyGridColumnCount, 3).coerceIn(3, 5)
    }

    fun setGridColumnCount(columns: Int) {
        val coerced = columns.coerceIn(3, 5)
        prefs.edit().putInt(keyGridColumnCount, coerced).apply()
        _gridColumnCountFlow.value = coerced
    }

    private fun loadDynamicDateLayout(): Boolean {
        return prefs.getBoolean(keyDynamicDateLayout, true)
    }

    fun setDynamicDateLayout(enabled: Boolean) {
        prefs.edit().putBoolean(keyDynamicDateLayout, enabled).apply()
        _isDynamicDateLayoutFlow.value = enabled
    }
}
