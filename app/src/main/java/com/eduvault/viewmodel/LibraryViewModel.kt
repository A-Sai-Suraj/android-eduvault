package com.eduvault.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eduvault.data.repository.AcademicRepository
import com.eduvault.data.repository.DownloadRepository
import com.eduvault.data.repository.LibraryRepository
import com.eduvault.domain.model.AcademicResource
import com.eduvault.domain.model.BookmarkItem
import com.eduvault.domain.model.BookmarkType
import com.eduvault.domain.model.DownloadItem
import com.eduvault.domain.model.LibraryTab
import com.eduvault.domain.model.RecentActivityItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

enum class BookmarkSort(val label: String) {
    RECENT("Recently Saved"),
    NAME("Title A–Z"),
}

data class LibraryUiState(
    val selectedTab: LibraryTab = LibraryTab.BOOKMARKS,
    val bookmarkQuery: String = "",
    val bookmarkFilter: BookmarkType? = null,
    val bookmarkSort: BookmarkSort = BookmarkSort.RECENT,
    val bookmarks: List<BookmarkItem> = emptyList(),
    val downloads: List<DownloadItem> = emptyList(),
    val recentActivity: List<RecentActivityItem> = emptyList(),
    val allResources: List<AcademicResource> = emptyList(),
    val totalDownloadedBytes: Long = 0L,
)

class LibraryViewModel(
    private val libraryRepository: LibraryRepository,
    private val downloadRepository: DownloadRepository,
    academicRepository: AcademicRepository,
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(LibraryTab.BOOKMARKS)
    private val _bookmarkQuery = MutableStateFlow("")
    private val _bookmarkFilter = MutableStateFlow<BookmarkType?>(null)
    private val _bookmarkSort = MutableStateFlow(BookmarkSort.RECENT)

    val uiState: StateFlow<LibraryUiState> = combine(
        _selectedTab,
        _bookmarkQuery,
        _bookmarkFilter,
        _bookmarkSort,
        libraryRepository.observeBookmarks(),
    ) { tab, query, filter, sort, bookmarks ->
        val trimmed = query.trim().lowercase(Locale.ROOT)
        val filtered = bookmarks.filter { bm ->
            val matchesType = filter == null || bm.type == filter
            val matchesQuery = trimmed.isEmpty() ||
                bm.title.lowercase(Locale.ROOT).contains(trimmed) ||
                bm.subtitle.lowercase(Locale.ROOT).contains(trimmed)
            matchesType && matchesQuery
        }.let { list ->
            when (sort) {
                BookmarkSort.RECENT -> list.sortedByDescending { it.createdAt }
                BookmarkSort.NAME -> list.sortedBy { it.title.lowercase(Locale.ROOT) }
            }
        }
        LibraryUiState(
            selectedTab = tab,
            bookmarkQuery = query,
            bookmarkFilter = filter,
            bookmarkSort = sort,
            bookmarks = filtered,
        )
    }.combine(downloadRepository.observeDownloads()) { state, downloads ->
        state.copy(
            downloads = downloads,
            totalDownloadedBytes = downloads.sumOf { it.totalBytes.coerceAtLeast(0L) },
        )
    }.combine(libraryRepository.observeRecentActivity()) { state, activity ->
        state.copy(recentActivity = activity)
    }.combine(academicRepository.observeAllResources()) { state, resources ->
        state.copy(allResources = resources)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    fun selectTab(tab: LibraryTab) {
        _selectedTab.value = tab
    }

    fun onBookmarkQueryChange(q: String) {
        _bookmarkQuery.value = q
    }

    fun setBookmarkFilter(type: BookmarkType?) {
        _bookmarkFilter.value = type
    }

    fun setBookmarkSort(sort: BookmarkSort) {
        _bookmarkSort.value = sort
    }

    fun removeBookmark(id: Long) {
        viewModelScope.launch { libraryRepository.removeBookmark(id) }
    }

    fun retryDownload(resourceId: Long) {
        viewModelScope.launch { downloadRepository.retryDownload(resourceId) }
    }

    fun deleteDownload(resourceId: Long) {
        viewModelScope.launch { downloadRepository.deleteDownload(resourceId) }
    }

    fun clearRecentActivity() {
        viewModelScope.launch { libraryRepository.clearRecentActivity() }
    }
}
