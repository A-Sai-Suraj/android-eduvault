package com.eduvault.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eduvault.data.local.UserPreferences
import com.eduvault.data.local.UserPreferencesDataStore
import com.eduvault.data.repository.AcademicRepository
import com.eduvault.data.repository.DownloadRepository
import com.eduvault.data.repository.LibraryRepository
import com.eduvault.data.repository.StorageStats
import com.eduvault.domain.model.Semester
import com.eduvault.domain.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val semesters: List<Semester> = emptyList(),
    val storageStats: StorageStats = StorageStats(0, 0L, 0L),
    val isSyncing: Boolean = false,
    val statusMessage: String? = null,
)

class SettingsViewModel(
    private val preferencesDataStore: UserPreferencesDataStore,
    private val academicRepository: AcademicRepository,
    private val downloadRepository: DownloadRepository,
    private val libraryRepository: LibraryRepository,
) : ViewModel() {

    private val _storageStats = MutableStateFlow(StorageStats(0, 0L, 0L))
    private val _isSyncing = MutableStateFlow(false)
    private val _statusMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesDataStore.preferencesFlow,
        academicRepository.observeSemesters(),
        _storageStats,
        _isSyncing,
        _statusMessage,
    ) { prefs, semesters, storage, syncing, msg ->
        SettingsUiState(
            preferences = prefs,
            semesters = semesters,
            storageStats = storage,
            isSyncing = syncing,
            statusMessage = msg,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    init {
        refreshStorageStats()
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            _storageStats.value = downloadRepository.getStorageStats()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesDataStore.setThemeMode(mode) }
    }

    fun setDefaultSemester(semesterKey: String) {
        viewModelScope.launch { preferencesDataStore.setDefaultSemesterKey(semesterKey) }
    }

    fun updateApiBaseUrl(url: String) {
        viewModelScope.launch {
            preferencesDataStore.setApiBaseUrl(url)
            _statusMessage.value = "API endpoint saved."
        }
    }

    fun syncCatalogNow(url: String) {
        viewModelScope.launch {
            _isSyncing.value = true
            _statusMessage.value = null
            preferencesDataStore.setApiBaseUrl(url)
            val result = academicRepository.syncFromServer(url)
            _isSyncing.value = false
            _statusMessage.value = result.fold(
                onSuccess = { it },
                onFailure = { "Offline cache retained (${it.localizedMessage ?: "server unreachable"})" },
            )
        }
    }

    fun clearPreviewCache() {
        viewModelScope.launch {
            downloadRepository.clearPreviewCache()
            refreshStorageStats()
            _statusMessage.value = "PDF preview cache cleared."
        }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            libraryRepository.clearSearchHistory()
            _statusMessage.value = "Search history cleared."
        }
    }

    fun clearRecentActivity() {
        viewModelScope.launch {
            libraryRepository.clearRecentActivity()
            _statusMessage.value = "Recent activity cleared."
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }
}
