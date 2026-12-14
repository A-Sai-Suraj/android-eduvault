package com.eduvault.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eduvault.data.repository.AcademicRepository
import com.eduvault.data.repository.DownloadRepository
import com.eduvault.data.repository.LibraryRepository
import com.eduvault.domain.model.AcademicResource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class PdfViewerUiState(
    val isLoading: Boolean = true,
    val loadingProgress: Int = 0,
    val pdfFile: File? = null,
    val pageCount: Int = 0,
    val currentPage: Int = 0,
    val isFullScreen: Boolean = false,
    val errorMessage: String? = null,
)

class PdfViewerViewModel(
    private val resourceId: Long,
    private val academicRepository: AcademicRepository,
    private val downloadRepository: DownloadRepository,
    private val libraryRepository: LibraryRepository,
) : ViewModel() {

    val resource: StateFlow<AcademicResource?> = academicRepository.observeResource(resourceId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _uiState = MutableStateFlow(PdfViewerUiState())
    val uiState: StateFlow<PdfViewerUiState> = _uiState.asStateFlow()

    private var hasInitialized = false

    fun loadIfNeeded(res: AcademicResource) {
        if (hasInitialized) return
        hasInitialized = true
        loadPdf(res)
    }

    fun reload(res: AcademicResource) {
        loadPdf(res)
    }

    private fun loadPdf(res: AcademicResource) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, loadingProgress = 0, errorMessage = null)
            }
            libraryRepository.recordResourceOpened(res)
            val result = downloadRepository.resolvePdfForViewing(res) { pct ->
                _uiState.update { it.copy(loadingProgress = pct) }
            }
            result.onSuccess { file ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        pdfFile = file,
                        currentPage = res.lastPage.coerceAtLeast(0),
                        errorMessage = null,
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.localizedMessage ?: "Unable to load PDF document.",
                    )
                }
            }
        }
    }

    fun onDocumentOpened(totalPages: Int) {
        _uiState.update { state ->
            state.copy(
                pageCount = totalPages,
                currentPage = state.currentPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0)),
            )
        }
        val res = resource.value ?: return
        viewModelScope.launch {
            libraryRepository.updateReadingProgress(
                resourceId = res.id,
                subjectId = res.subjectId,
                lastPage = _uiState.value.currentPage,
                totalPages = totalPages,
            )
        }
    }

    fun onPageChanged(pageIndex: Int) {
        val total = _uiState.value.pageCount
        if (total <= 0) return
        val clamped = pageIndex.coerceIn(0, total - 1)
        if (clamped == _uiState.value.currentPage) return
        _uiState.update { it.copy(currentPage = clamped) }
        val res = resource.value ?: return
        viewModelScope.launch {
            libraryRepository.updateReadingProgress(
                resourceId = res.id,
                subjectId = res.subjectId,
                lastPage = clamped,
                totalPages = total,
            )
        }
    }

    fun toggleFullScreen() {
        _uiState.update { it.copy(isFullScreen = !it.isFullScreen) }
    }

    fun toggleBookmark() {
        val res = resource.value ?: return
        viewModelScope.launch { libraryRepository.toggleResourceBookmark(res) }
    }

    fun startPermanentDownload() {
        val res = resource.value ?: return
        downloadRepository.startDownload(res)
    }
}
