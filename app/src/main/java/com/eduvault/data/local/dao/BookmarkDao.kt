package com.eduvault.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.eduvault.data.local.entity.BookmarkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {

    @Query("SELECT * FROM bookmarks ORDER BY created_at DESC")
    fun observeAllBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE target_type = :targetType AND target_id = :targetId)")
    fun observeIsBookmarked(targetType: String, targetId: String): Flow<Boolean>

    @Query("SELECT * FROM bookmarks WHERE target_type = :targetType AND target_id = :targetId LIMIT 1")
    suspend fun findBookmark(targetType: String, targetId: String): BookmarkEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity): Long

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM bookmarks WHERE target_type = :targetType AND target_id = :targetId")
    suspend fun deleteByTarget(targetType: String, targetId: String)
}
