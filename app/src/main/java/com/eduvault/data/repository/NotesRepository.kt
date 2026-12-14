package com.eduvault.data.repository

import com.eduvault.data.local.dao.NoteDao
import com.eduvault.data.local.entity.NoteEntity
import com.eduvault.domain.model.PersonalNote
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class NotesRepository(
    private val noteDao: NoteDao,
) {

    fun observeAllNotes(): Flow<List<PersonalNote>> =
        noteDao.observeAllNotes().map { list -> list.map { it.toDomain() } }

    fun observeNotesForSubject(subjectId: Long): Flow<List<PersonalNote>> =
        noteDao.observeNotesForSubject(subjectId).map { list -> list.map { it.toDomain() } }

    suspend fun getNoteById(noteId: Long): PersonalNote? =
        noteDao.getNoteById(noteId)?.toDomain()

    suspend fun saveNote(note: PersonalNote): Long {
        val now = System.currentTimeMillis()
        val tagsCsv = note.tags
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(",")

        val entity = NoteEntity(
            id = note.id,
            title = note.title,
            content = note.content,
            tagsCsv = tagsCsv,
            semesterId = note.semesterId,
            semesterName = note.semesterName,
            subjectId = note.subjectId,
            subjectName = note.subjectName,
            subjectCode = note.subjectCode,
            unitTitle = note.unitTitle,
            isPinned = note.isPinned,
            createdAt = if (note.id == 0L) now else note.createdAt,
            updatedAt = now,
        )
        return noteDao.insertNote(entity)
    }

    suspend fun togglePin(noteId: Long, currentlyPinned: Boolean) {
        noteDao.setPinned(noteId, !currentlyPinned, System.currentTimeMillis())
    }

    suspend fun deleteNote(noteId: Long) {
        noteDao.deleteNote(noteId)
    }

    private fun NoteEntity.toDomain(): PersonalNote = PersonalNote(
        id = id,
        title = title,
        content = content,
        tags = tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
        semesterId = semesterId,
        semesterName = semesterName,
        subjectId = subjectId,
        subjectName = subjectName,
        subjectCode = subjectCode,
        unitTitle = unitTitle,
        isPinned = isPinned,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
}
