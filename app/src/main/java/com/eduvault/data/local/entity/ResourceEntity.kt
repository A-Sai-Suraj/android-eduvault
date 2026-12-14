package com.eduvault.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "resources",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subject_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["subject_id"]),
        Index(value = ["file_name"]),
    ],
)
data class ResourceEntity(
    @PrimaryKey val id: Long,
    @ColumnInfo(name = "subject_id") val subjectId: Long,
    val unit: String,
    val type: String,
    @ColumnInfo(name = "file_name") val fileName: String,
    val url: String,
    val description: String,
    val website: String,
    @ColumnInfo(name = "source_regulation") val sourceRegulation: String,
)
