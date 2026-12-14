package com.eduvault.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.eduvault.data.local.dao.AcademicDao
import com.eduvault.data.local.dao.ActivityDao
import com.eduvault.data.local.dao.BookmarkDao
import com.eduvault.data.local.dao.DownloadDao
import com.eduvault.data.local.dao.NoteDao
import com.eduvault.data.local.entity.BookmarkEntity
import com.eduvault.data.local.entity.DownloadEntity
import com.eduvault.data.local.entity.NoteEntity
import com.eduvault.data.local.entity.RecentActivityEntity
import com.eduvault.data.local.entity.ResourceEntity
import com.eduvault.data.local.entity.SearchHistoryEntity
import com.eduvault.data.local.entity.SemesterEntity
import com.eduvault.data.local.entity.StudyProgressEntity
import com.eduvault.data.local.entity.SubjectEntity

@Database(
    entities = [
        SemesterEntity::class,
        SubjectEntity::class,
        ResourceEntity::class,
        NoteEntity::class,
        BookmarkEntity::class,
        DownloadEntity::class,
        RecentActivityEntity::class,
        SearchHistoryEntity::class,
        StudyProgressEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class EduVaultDatabase : RoomDatabase() {
    abstract fun academicDao(): AcademicDao
    abstract fun noteDao(): NoteDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun downloadDao(): DownloadDao
    abstract fun activityDao(): ActivityDao

    companion object {
        private const val DATABASE_NAME = "eduvault_local.db"

        fun create(context: Context): EduVaultDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                EduVaultDatabase::class.java,
                DATABASE_NAME,
            )
                .fallbackToDestructiveMigration(dropAllTables = false)
                .build()
        }
    }
}
