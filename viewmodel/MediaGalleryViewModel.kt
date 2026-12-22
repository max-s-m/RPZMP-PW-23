package com.example.pw23.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.pw23.data.SubstationMediaVault
import com.example.pw23.model.MediaKind
import com.example.pw23.model.MediaSortBy
import com.example.pw23.model.SubstationMediaEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MediaGalleryViewModel(application: Application) : AndroidViewModel(application) {
    private val vault = SubstationMediaVault(application)

    val substationObjects = listOf("Трансформатор Т1", "КРУЕ-110 кВ", "Фідер Північ 10 кВ")

    private val _allMedia = MutableStateFlow<List<SubstationMediaEntry>>(emptyList())
    private val _selectedObject = MutableStateFlow(substationObjects.first())
    val selectedObject: StateFlow<String> = _selectedObject.asStateFlow()

    private val _filterByObjectEnabled = MutableStateFlow(false)
    val filterByObjectEnabled: StateFlow<Boolean> = _filterByObjectEnabled.asStateFlow()

    private val _kindFilter = MutableStateFlow<MediaKind?>(null)
    val kindFilter: StateFlow<MediaKind?> = _kindFilter.asStateFlow()

    private val _sortBy = MutableStateFlow(MediaSortBy.DATE_DESC)
    val sortBy: StateFlow<MediaSortBy> = _sortBy.asStateFlow()

    private val _previewEntry = MutableStateFlow<SubstationMediaEntry?>(null)
    val previewEntry: StateFlow<SubstationMediaEntry?> = _previewEntry.asStateFlow()

    private val _previewBitmap = MutableStateFlow<Bitmap?>(null)
    val previewBitmap: StateFlow<Bitmap?> = _previewBitmap.asStateFlow()

    private val _previewDocxText = MutableStateFlow<String?>(null)
    val previewDocxText: StateFlow<String?> = _previewDocxText.asStateFlow()

    private val _statusMessage = MutableStateFlow("Оберіть файл або створіть зразки")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    val visibleMedia: StateFlow<List<SubstationMediaEntry>> = combine(
        _allMedia,
        _kindFilter,
        _sortBy,
        _selectedObject,
        _filterByObjectEnabled
    ) { list, kind, sort, objName, byObj ->
        val filtered = list.filter { item ->
            (kind == null || item.kind == kind) && (!byObj || item.stationObject == objName)
        }
        when (sort) {
            MediaSortBy.DATE_DESC -> filtered.sortedByDescending { it.addedAtMs }
            MediaSortBy.TYPE -> filtered.sortedBy { it.kind.label }
            MediaSortBy.NAME -> filtered.sortedBy { it.displayName }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectObject(obj: String) { _selectedObject.value = obj }
    fun toggleObjectFilter() { _filterByObjectEnabled.value = !_filterByObjectEnabled.value }
    fun setKindFilter(kind: MediaKind?) { _kindFilter.value = kind }
    fun setSortBy(sort: MediaSortBy) { _sortBy.value = sort }

    fun importFile(uri: Uri) {
        viewModelScope.launch {
            vault.importFromUri(uri, _selectedObject.value)
                .onSuccess { entry ->
                    _allMedia.value = listOf(entry) + _allMedia.value
                    _statusMessage.value = "Збережено ${entry.kind.label}: ${entry.displayName} (${entry.sizeKb} КБ)"
                }
                .onFailure { _statusMessage.value = "Помилка: ${it.message}" }
        }
    }

    fun generateEmulatorSamples() {
        viewModelScope.launch {
            val samples = vault.createEmulatorSamples(_selectedObject.value)
            _allMedia.value = samples + _allMedia.value
            _statusMessage.value = "Додано фото, PDF та DOCX для «${_selectedObject.value}»"
        }
    }

    fun renameMedia(id: String, newName: String) {
        if (newName.isBlank()) return
        _allMedia.value = _allMedia.value.map {
            if (it.id == id) it.copy(displayName = newName.trim()) else it
        }
        _statusMessage.value = "Назву файлу оновлено"
    }

    fun openPreview(entry: SubstationMediaEntry) {
        _previewEntry.value = entry
        _previewBitmap.value = null
        _previewDocxText.value = null
        viewModelScope.launch {
            if (entry.kind == MediaKind.DOCX) {
                _previewDocxText.value = vault.readDocxPreviewText(entry)
            } else {
                _previewBitmap.value = vault.loadPreviewBitmap(entry)
            }
        }
    }

    fun closePreview() { _previewEntry.value = null }

    suspend fun getThumbnailBitmap(entry: SubstationMediaEntry): Bitmap? = vault.loadPreviewBitmap(entry)
}