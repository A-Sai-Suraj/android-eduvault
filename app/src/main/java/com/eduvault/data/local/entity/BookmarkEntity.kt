package com.eduvault.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "bookmarks",
    indices = [Index(value = ["target_type", "target_id"], unique = true)],
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "target_type") val targetType: String,
    @ColumnInfo(name = "target_id") val targetId: String,
    val title: String,
    val subtitle: String,
    @ColumnInfo(name = "semester_id") val semesterId: Long = 0L,
    @ColumnInfo(name = "subject_id") val subjectId: Long = 0L,
    @ColumnInfo(name = "unit_key") val unitKey: String = "",
    @ColumnInfo(name = "resource_id") val resourceId: Long = 0L,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)
