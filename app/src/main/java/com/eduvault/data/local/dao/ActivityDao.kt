package com.eduvault.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.eduvault.data.local.entity.RecentActivityEntity
import com.eduvault.data.local.entity.SearchHistoryEntity
import com.eduvault.data.local.entity.StudyProgressEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityDao {

    @Query("SELECT * FROM recent_activity ORDER BY opened_at DESC LIMIT 30")
    fun observeRecentActivity(): Flow<List<RecentActivityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecentActivity(activity: RecentActivityEntity)

    @Query("UPDATE recent_activity SET last_page = :lastPage, total_pages = :totalPages, opened_at = :openedAt WHERE resource_id = :resourceId")
    suspend fun updateRecentActivityPage(resourceId: Long, lastPage: Int, totalPages: Int, openedAt: Long)

    @Query("DELETE FROM recent_activity")
    suspend fun clearRecentActivity()

    @Query("SELECT * FROM study_progress")
    fun observeAllStudyProgress(): Flow<List<StudyProgressEntity>>

    @Query("SELECT * FROM study_progress WHERE resource_id = :resourceId LIMIT 1")
    fun observeStudyProgress(resourceId: Long): Flow<StudyProgressEntity?>

    @Query("SELECT * FROM study_progress WHERE resource_id = :resourceId LIMIT 1")
    suspend fun getStudyProgress(resourceId: Long): StudyProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudyProgress(progress: StudyProgressEntity)

    @Query("SELECT * FROM search_history ORDER BY searched_at DESC LIMIT 15")
    fun observeSearchHistory(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSearchHistory(entry: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE query = :query")
    suspend fun deleteSearchQuery(query: String)

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()
}
