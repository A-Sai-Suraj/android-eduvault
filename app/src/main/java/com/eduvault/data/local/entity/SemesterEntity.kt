package com.eduvault.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "semesters",
    indices = [Index(value = ["semester_key"], unique = true)],
)
data class SemesterEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "semester_key") val semesterKey: String,
    val name: String,
)
