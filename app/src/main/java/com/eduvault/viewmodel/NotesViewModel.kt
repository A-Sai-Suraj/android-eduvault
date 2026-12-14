package com.eduvault.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eduvault.data.repository.AcademicRepository
import com.eduvault.data.repository.NotesRepository
import com.eduvault.domain.model.PersonalNote
import com.eduvault.domain.model.Subject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

data class NotesUiState(
    val query: String = "",
    val selectedSubjectId: Long? = null,
    val pinnedOnly: Boolean = false,
    val notes: List<PersonalNote> = emptyList(),
    val subjectsWithNotes: List<Subject> = emptyList(),
    val totalCount: Int = 0,
)

class NotesViewModel(
    private val notesRepository: NotesRepository,
    academicRepository: AcademicRepository,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    private val _selectedSubjectId = MutableStateFlow<Long?>(null)
    private val _pinnedOnly = MutableStateFlow(false)

    val uiState: StateFlow<NotesUiState> = combine(
        notesRepository.observeAllNotes(),
        academicRepository.observeAllSubjects(),
        _query,
        _selectedSubjectId,
        _pinnedOnly,
    ) { allNotes, allSubjects, query, subjectFilter, pinnedOnly ->
        val trimmed = query.trim().lowercase(Locale.ROOT)
        val filtered = allNotes.filter { note ->
            val matchesPin = !pinnedOnly || note.isPinned
            val matchesSubject = subjectFilter == null || note.subjectId == subjectFilter
            val matchesQuery = trimmed.isEmpty() ||
                note.title.lowercase(Locale.ROOT).contains(trimmed) ||
                note.content.lowercase(Locale.ROOT).contains(trimmed) ||
                note.tags.any { it.lowercase(Locale.ROOT).contains(trimmed) } ||
                (note.subjectName?.lowercase(Locale.ROOT)?.contains(trimmed) == true)
            matchesPin && matchesSubject && matchesQuery
        }

        val usedSubjectIds = allNotes.mapNotNull { it.subjectId }.toSet()
        NotesUiState(
            query = query,
            selectedSubjectId = subjectFilter,
            pinnedOnly = pinnedOnly,
            notes = filtered,
            subjectsWithNotes = allSubjects.filter { it.id in usedSubjectIds },
            totalCount = allNotes.size,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotesUiState())

    fun onQueryChange(q: String) {
        _query.value = q
    }

    fun selectSubjectFilter(subjectId: Long?) {
        _selectedSubjectId.value = subjectId
    }

    fun togglePinnedOnly() {
        _pinnedOnly.value = !_pinnedOnly.value
    }

    fun togglePin(note: PersonalNote) {
        viewModelScope.launch { notesRepository.togglePin(note.id, note.isPinned) }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch { notesRepository.deleteNote(noteId) }
    }
}
