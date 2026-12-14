package com.eduvault.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.eduvault.data.repository.AcademicRepository
import com.eduvault.data.repository.NotesRepository
import com.eduvault.domain.model.PersonalNote
import com.eduvault.domain.model.Semester
import com.eduvault.domain.model.Subject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SaveState {
    IDLE,
    SAVING,
    SAVED,
}

data class NoteEditorUiState(
    val noteId: Long = 0L,
    val title: String = "",
    val content: String = "",
    val tags: List<String> = emptyList(),
    val semesterId: Long? = null,
    val semesterName: String? = null,
    val subjectId: Long? = null,
    val subjectName: String? = null,
    val subjectCode: String? = null,
    val unitTitle: String? = null,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val saveState: SaveState = SaveState.IDLE,
    val isPreviewMode: Boolean = false,
    val isLoaded: Boolean = false,
)

class NoteEditorViewModel(
    private val noteIdArg: Long,
    private val initialSemesterId: Long?,
    private val initialSubjectId: Long?,
    private val initialUnitTitle: String?,
    private val notesRepository: NotesRepository,
    private val academicRepository: AcademicRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NoteEditorUiState())
    val uiState: StateFlow<NoteEditorUiState> = _uiState.asStateFlow()

    val semesters: StateFlow<List<Semester>> = academicRepository.observeSemesters()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allSubjects: StateFlow<List<Subject>> = academicRepository.observeAllSubjects()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var autosaveJob: Job? = null

    init {
        viewModelScope.launch {
            if (noteIdArg > 0L) {
                val existing = notesRepository.getNoteById(noteIdArg)
                if (existing != null) {
                    _uiState.value = NoteEditorUiState(
                        noteId = existing.id,
                        title = existing.title,
                        content = existing.content,
                        tags = existing.tags,
                        semesterId = existing.semesterId,
                        semesterName = existing.semesterName,
                        subjectId = existing.subjectId,
                        subjectName = existing.subjectName,
                        subjectCode = existing.subjectCode,
                        unitTitle = existing.unitTitle,
                        isPinned = existing.isPinned,
                        createdAt = existing.createdAt,
                        updatedAt = existing.updatedAt,
                        saveState = SaveState.SAVED,
                        isLoaded = true,
                    )
                    return@launch
                }
            }

            // New note: pre-populate academic context if opened from Subject/Unit
            val subjects = academicRepository.observeAllSubjects().first()
            val sems = academicRepository.observeSemesters().first()
            val preSubject = initialSubjectId?.let { id -> subjects.firstOrNull { it.id == id } }
            val preSemester = (preSubject?.semesterId ?: initialSemesterId)?.let { id ->
                sems.firstOrNull { it.id == id }
            }
            _uiState.update {
                it.copy(
                    semesterId = preSemester?.id,
                    semesterName = preSemester?.name,
                    subjectId = preSubject?.id,
                    subjectName = preSubject?.name,
                    subjectCode = preSubject?.code,
                    unitTitle = initialUnitTitle?.takeIf { u -> u.isNotBlank() },
                    isLoaded = true,
                )
            }
        }
    }

    fun onTitleChange(title: String) {
        _uiState.update { it.copy(title = title, saveState = SaveState.SAVING) }
        scheduleAutosave()
    }

    fun onContentChange(content: String) {
        _uiState.update { it.copy(content = content, saveState = SaveState.SAVING) }
        scheduleAutosave()
    }

    fun addTag(tag: String) {
        val cleaned = tag.trim().removePrefix("#")
        if (cleaned.isEmpty()) return
        _uiState.update { state ->
            if (state.tags.any { it.equals(cleaned, ignoreCase = true) }) state
            else state.copy(tags = state.tags + cleaned, saveState = SaveState.SAVING)
        }
        scheduleAutosave()
    }

    fun removeTag(tag: String) {
        _uiState.update { state ->
            state.copy(tags = state.tags.filterNot { it == tag }, saveState = SaveState.SAVING)
        }
        scheduleAutosave()
    }

    fun selectSemester(semester: Semester?) {
        _uiState.update { state ->
            val clearSubject = semester != null && state.subjectId != null &&
                allSubjects.value.firstOrNull { it.id == state.subjectId }?.semesterId != semester.id
            state.copy(
                semesterId = semester?.id,
                semesterName = semester?.name,
                subjectId = if (clearSubject) null else state.subjectId,
                subjectName = if (clearSubject) null else state.subjectName,
                subjectCode = if (clearSubject) null else state.subjectCode,
                saveState = SaveState.SAVING,
            )
        }
        scheduleAutosave()
    }

    fun selectSubject(subject: Subject?) {
        val sem = subject?.let { sub -> semesters.value.firstOrNull { it.id == sub.semesterId } }
        _uiState.update { state ->
            state.copy(
                semesterId = sem?.id ?: state.semesterId,
                semesterName = sem?.name ?: state.semesterName,
                subjectId = subject?.id,
                subjectName = subject?.name,
                subjectCode = subject?.code,
                saveState = SaveState.SAVING,
            )
        }
        scheduleAutosave()
    }

    fun setUnitTitle(unitTitle: String?) {
        _uiState.update {
            it.copy(
                unitTitle = unitTitle?.trim()?.takeIf { s -> s.isNotEmpty() },
                saveState = SaveState.SAVING,
            )
        }
        scheduleAutosave()
    }

    fun togglePinned() {
        _uiState.update { it.copy(isPinned = !it.isPinned, saveState = SaveState.SAVING) }
        scheduleAutosave()
    }

    fun togglePreviewMode() {
        _uiState.update { it.copy(isPreviewMode = !it.isPreviewMode) }
    }

    fun insertFormattingLine(prefix: String) {
        val current = _uiState.value.content
        val updated = when {
            current.isEmpty() -> prefix
            current.endsWith("\n") -> "$current$prefix"
            else -> "$current\n$prefix"
        }
        onContentChange(updated)
    }

    fun toggleChecklistLine(lineIndex: Int) {
        val lines = _uiState.value.content.lines().toMutableList()
        if (lineIndex !in lines.indices) return
        val line = lines[lineIndex]
        lines[lineIndex] = when {
            line.trimStart().startsWith("- [ ] ") -> line.replaceFirst("- [ ] ", "- [x] ")
            line.trimStart().startsWith("- [x] ", ignoreCase = true) ->
                line.replaceFirst(Regex("""-\s*\[[xX]]\s*"""), "- [ ] ")
            else -> line
        }
        onContentChange(lines.joinToString("\n"))
    }

    private fun scheduleAutosave() {
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(500)
            persistNow()
        }
    }

    suspend fun persistNow() {
        val state = _uiState.value
        val hasContent = state.title.isNotBlank() || state.content.isNotBlank() || state.tags.isNotEmpty()
        if (!hasContent && state.noteId == 0L) {
            _uiState.update { it.copy(saveState = SaveState.IDLE) }
            return
        }
        val now = System.currentTimeMillis()
        val savedId = notesRepository.saveNote(
            PersonalNote(
                id = state.noteId,
                title = state.title.trim().ifEmpty { "Untitled Note" },
                content = state.content,
                tags = state.tags,
                semesterId = state.semesterId,
                semesterName = state.semesterName,
                subjectId = state.subjectId,
                subjectName = state.subjectName,
                subjectCode = state.subjectCode,
                unitTitle = state.unitTitle,
                isPinned = state.isPinned,
                createdAt = state.createdAt,
                updatedAt = now,
            ),
        )
        _uiState.update {
            it.copy(
                noteId = if (it.noteId == 0L) savedId else it.noteId,
                updatedAt = now,
                saveState = SaveState.SAVED,
            )
        }
    }

    fun saveExplicitly() {
        autosaveJob?.cancel()
        viewModelScope.launch { persistNow() }
    }

    fun deleteCurrentNote(onDeleted: () -> Unit) {
        autosaveJob?.cancel()
        val id = _uiState.value.noteId
        viewModelScope.launch {
            if (id > 0L) {
                notesRepository.deleteNote(id)
            }
            onDeleted()
        }
    }

    override fun onCleared() {
        autosaveJob?.cancel()
        super.onCleared()
    }
}
