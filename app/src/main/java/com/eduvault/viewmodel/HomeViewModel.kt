package com.eduvault.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eduvault.data.local.UserPreferencesDataStore
import com.eduvault.data.repository.AcademicRepository
import com.eduvault.data.repository.DownloadRepository
import com.eduvault.data.repository.LibraryRepository
import com.eduvault.data.repository.NotesRepository
import com.eduvault.domain.model.AcademicResource
import com.eduvault.domain.model.BookmarkItem
import com.eduvault.domain.model.DashboardStats
import com.eduvault.domain.model.DownloadItem
import com.eduvault.domain.model.DownloadStatus
import com.eduvault.domain.model.PersonalNote
import com.eduvault.domain.model.RecentActivityItem
import com.eduvault.domain.model.Semester
import com.eduvault.domain.model.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val stats: DashboardStats = DashboardStats(),
    val semesters: List<Semester> = emptyList(),
    val continueLearning: AcademicResource? = null,
    val continueLearningSubtitle: String = "",
    val recentActivity: List<RecentActivityItem> = emptyList(),
    val recentNotes: List<PersonalNote> = emptyList(),
    val bookmarkedResources: List<BookmarkItem> = emptyList(),
    val downloadedItems: List<DownloadItem> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val preferredSemesterKey: String = "semester_4",
)

class HomeViewModel(
    private val academicRepository: AcademicRepository,
    notesRepository: NotesRepository,
    libraryRepository: LibraryRepository,
    downloadRepository: DownloadRepository,
    private val preferencesDataStore: UserPreferencesDataStore,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        academicRepository.observeDashboardStats(),
        academicRepository.observeSemesters(),
        academicRepository.observeAllResources(),
        libraryRepository.observeRecentActivity(),
        notesRepository.observeAllNotes(),
    ) { stats, semesters, allResources, recent, notes ->
        val latest = recent.firstOrNull()
        val continueRes = latest?.let { act -> allResources.firstOrNull { it.id == act.resourceId } }
        val continueSubtitle = if (latest != null && latest.totalPages > 0) {
            "Page ${latest.lastPage + 1} of ${latest.totalPages} · ${continueRes?.subjectName.orEmpty()}"
        } else {
            continueRes?.subjectName.orEmpty()
        }
        HomeUiState(
            stats = stats,
            semesters = semesters,
            continueLearning = continueRes,
            continueLearningSubtitle = continueSubtitle,
            recentActivity = recent.take(5),
            recentNotes = notes.take(4),
        )
    }.combine(libraryRepository.observeBookmarks()) { state, bookmarks ->
        state.copy(bookmarkedResources = bookmarks.take(5))
    }.combine(downloadRepository.observeDownloads()) { state, downloads ->
        state.copy(
            downloadedItems = downloads
                .filter { it.status == DownloadStatus.COMPLETED }
                .take(5),
        )
    }.combine(preferencesDataStore.preferencesFlow) { state, prefs ->
        state.copy(
            themeMode = prefs.themeMode,
            preferredSemesterKey = prefs.defaultSemesterKey,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    fun cycleThemeMode() {
        viewModelScope.launch {
            val next = when (uiState.value.themeMode) {
                ThemeMode.SYSTEM -> ThemeMode.LIGHT
                ThemeMode.LIGHT -> ThemeMode.DARK
                ThemeMode.DARK -> ThemeMode.SYSTEM
            }
            preferencesDataStore.setThemeMode(next)
        }
    }
}
