package com.eduvault.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eduvault.data.repository.AcademicRepository
import com.eduvault.data.repository.DownloadRepository
import com.eduvault.data.repository.LibraryRepository
import com.eduvault.domain.model.AcademicResource
import com.eduvault.domain.model.GlobalSearchResults
import com.eduvault.domain.model.SearchCategory
import com.eduvault.domain.model.Semester
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val selectedCategory: SearchCategory = SearchCategory.ALL,
    val selectedSemesterId: Long? = null,
    val semesters: List<Semester> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val suggestions: List<String> = listOf(
        "Matrices",
        "Data Structures",
        "Java",
        "Operating Systems",
        "DAA",
        "Syllabus",
        "DBMS",
        "Chemistry",
    ),
    val results: GlobalSearchResults = GlobalSearchResults(),
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(
    private val academicRepository: AcademicRepository,
    private val libraryRepository: LibraryRepository,
    private val downloadRepository: DownloadRepository,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    private val _category = MutableStateFlow(SearchCategory.ALL)
    private val _semesterId = MutableStateFlow<Long?>(null)

    private val searchResultsFlow = combine(
        _query.debounce(180),
        _semesterId,
    ) { q, semId -> q to semId }.flatMapLatest { (q, semId) ->
        academicRepository.searchGlobal(q, semId)
    }

    val uiState: StateFlow<SearchUiState> = combine(
        _query,
        _category,
        _semesterId,
        academicRepository.observeSemesters(),
        libraryRepository.observeSearchHistory(),
    ) { query, cat, semId, semesters, history ->
        SearchUiState(
            query = query,
            selectedCategory = cat,
            selectedSemesterId = semId,
            semesters = semesters,
            recentSearches = history,
        )
    }.combine(searchResultsFlow) { state, results ->
        state.copy(results = results)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SearchUiState(),
    )

    fun onQueryChange(newQuery: String) {
        _query.value = newQuery
    }

    fun submitSearch(query: String = _query.value) {
        _query.value = query
        if (query.trim().length >= 2) {
            viewModelScope.launch { libraryRepository.recordSearchQuery(query) }
        }
    }

    fun clearQuery() {
        _query.value = ""
    }

    fun selectCategory(category: SearchCategory) {
        _category.value = category
    }

    fun selectSemester(semesterId: Long?) {
        _semesterId.value = semesterId
    }

    fun removeHistoryItem(query: String) {
        viewModelScope.launch { libraryRepository.deleteSearchQuery(query) }
    }

    fun clearHistory() {
        viewModelScope.launch { libraryRepository.clearSearchHistory() }
    }

    fun toggleResourceBookmark(resource: AcademicResource) {
        viewModelScope.launch { libraryRepository.toggleResourceBookmark(resource) }
    }

    fun downloadResource(resource: AcademicResource) {
        downloadRepository.startDownload(resource)
    }

    fun recordResourceOpened(resource: AcademicResource) {
        viewModelScope.launch { libraryRepository.recordResourceOpened(resource) }
    }
}
