package com.eduvault.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.eduvault.data.local.entity.DownloadEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {

    @Query("SELECT * FROM downloads ORDER BY updated_at DESC")
    fun observeAllDownloads(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE resource_id = :resourceId LIMIT 1")
    fun observeDownload(resourceId: Long): Flow<DownloadEntity?>

    @Query("SELECT * FROM downloads WHERE resource_id = :resourceId LIMIT 1")
    suspend fun getDownload(resourceId: Long): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownload(download: DownloadEntity)

    @Query("UPDATE downloads SET status = :status, bytes_downloaded = :bytesDownloaded, total_bytes = :totalBytes, updated_at = :updatedAt WHERE resource_id = :resourceId")
    suspend fun updateProgress(
        resourceId: Long,
        status: String,
        bytesDownloaded: Long,
        totalBytes: Long,
        updatedAt: Long,
    )

    @Query("DELETE FROM downloads WHERE resource_id = :resourceId")
    suspend fun deleteDownload(resourceId: Long)
}
