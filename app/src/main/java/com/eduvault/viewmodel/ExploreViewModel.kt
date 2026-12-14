package com.eduvault.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eduvault.data.repository.AcademicRepository
import com.eduvault.data.repository.DownloadRepository
import com.eduvault.data.repository.LibraryRepository
import com.eduvault.data.repository.NotesRepository
import com.eduvault.domain.model.AcademicResource
import com.eduvault.domain.model.AcademicUnit
import com.eduvault.domain.model.PersonalNote
import com.eduvault.domain.model.Semester
import com.eduvault.domain.model.Subject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SubjectFilter(val label: String) {
    ALL("All Subjects"),
    THEORY("Theory Only"),
    LABS("Labs & Practicals"),
}

class ExploreViewModel(
    private val academicRepository: AcademicRepository,
    private val libraryRepository: LibraryRepository,
    private val downloadRepository: DownloadRepository,
    private val notesRepository: NotesRepository,
) : ViewModel() {

    private val _subjectFilter = MutableStateFlow(SubjectFilter.ALL)
    val subjectFilter: StateFlow<SubjectFilter> = _subjectFilter

    val semesters: StateFlow<List<Semester>> = academicRepository.observeSemesters()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setSubjectFilter(filter: SubjectFilter) {
        _subjectFilter.value = filter
    }

    fun observeSemester(semesterId: Long): StateFlow<Semester?> =
        academicRepository.observeSemesters()
            .combine(_subjectFilter) { list, _ -> list.firstOrNull { it.id == semesterId } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun observeSubjectsForSemester(semesterId: Long): StateFlow<List<Subject>> =
        combine(
            academicRepository.observeSubjectsForSemester(semesterId),
            _subjectFilter,
        ) { subjects, filter ->
            when (filter) {
                SubjectFilter.ALL -> subjects
                SubjectFilter.THEORY -> subjects.filter { it.isTheory }
                SubjectFilter.LABS -> subjects.filter { !it.isTheory }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun observeSubject(subjectId: Long): StateFlow<Subject?> =
        academicRepository.observeSubject(subjectId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun observeUnitsForSubject(subjectId: Long): StateFlow<List<AcademicUnit>> =
        academicRepository.observeUnitsForSubject(subjectId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun observeNotesForSubject(subjectId: Long): StateFlow<List<PersonalNote>> =
        notesRepository.observeNotesForSubject(subjectId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun observeUnit(subjectId: Long, unitKey: String): StateFlow<AcademicUnit?> =
        academicRepository.observeUnit(subjectId, unitKey)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun observeResource(resourceId: Long): StateFlow<AcademicResource?> =
        academicRepository.observeResource(resourceId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun toggleSubjectBookmark(subject: Subject) {
        viewModelScope.launch { libraryRepository.toggleSubjectBookmark(subject) }
    }

    fun toggleUnitBookmark(unit: AcademicUnit) {
        viewModelScope.launch { libraryRepository.toggleUnitBookmark(unit) }
    }

    fun toggleResourceBookmark(resource: AcademicResource) {
        viewModelScope.launch { libraryRepository.toggleResourceBookmark(resource) }
    }

    fun downloadResource(resource: AcademicResource) {
        downloadRepository.startDownload(resource)
    }

    fun deleteDownload(resourceId: Long) {
        viewModelScope.launch { downloadRepository.deleteDownload(resourceId) }
    }

    fun toggleCompleted(resource: AcademicResource) {
        viewModelScope.launch { libraryRepository.toggleResourceCompleted(resource.id, resource.subjectId) }
    }

    fun recordResourceOpened(resource: AcademicResource) {
        viewModelScope.launch { libraryRepository.recordResourceOpened(resource) }
    }
}
