package com.eduvault.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "notes",
    indices = [
        Index(value = ["subject_id"]),
        Index(value = ["semester_id"]),
        Index(value = ["is_pinned", "updated_at"]),
    ],
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val content: String,
    @ColumnInfo(name = "tags_csv") val tagsCsv: String = "",
    @ColumnInfo(name = "semester_id") val semesterId: Long? = null,
    @ColumnInfo(name = "semester_name") val semesterName: String? = null,
    @ColumnInfo(name = "subject_id") val subjectId: Long? = null,
    @ColumnInfo(name = "subject_name") val subjectName: String? = null,
    @ColumnInfo(name = "subject_code") val subjectCode: String? = null,
    @ColumnInfo(name = "unit_title") val unitTitle: String? = null,
    @ColumnInfo(name = "is_pinned") val isPinned: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)
