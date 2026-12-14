package com.eduvault.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "recent_activity",
    indices = [Index(value = ["resource_id"], unique = true)],
)
data class RecentActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "resource_id") val resourceId: Long,
    @ColumnInfo(name = "subject_id") val subjectId: Long,
    val title: String,
    val subtitle: String,
    val url: String,
    @ColumnInfo(name = "last_page") val lastPage: Int = 0,
    @ColumnInfo(name = "total_pages") val totalPages: Int = 0,
    @ColumnInfo(name = "opened_at") val openedAt: Long,
)
