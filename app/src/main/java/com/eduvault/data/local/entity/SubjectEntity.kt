package com.eduvault.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "subjects",
    foreignKeys = [
        ForeignKey(
            entity = SemesterEntity::class,
            parentColumns = ["id"],
            childColumns = ["semester_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["semester_id", "code"], unique = true),
        Index(value = ["semester_id"]),
    ],
)
data class SubjectEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "semester_id") val semesterId: Long,
    val code: String,
    val name: String,
    @ColumnInfo(name = "is_theory") val isTheory: Boolean,
    @ColumnInfo(name = "mapping_note") val mappingNote: String = "",
)
