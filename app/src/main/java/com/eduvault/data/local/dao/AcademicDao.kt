package com.eduvault.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.eduvault.data.local.entity.ResourceEntity
import com.eduvault.data.local.entity.SemesterEntity
import com.eduvault.data.local.entity.SubjectEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AcademicDao {

    @Query("SELECT * FROM semesters ORDER BY id ASC")
    fun observeSemesters(): Flow<List<SemesterEntity>>

    @Query("SELECT * FROM subjects ORDER BY id ASC")
    fun observeAllSubjects(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects WHERE semester_id = :semesterId ORDER BY id ASC")
    fun observeSubjectsBySemester(semesterId: Long): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects WHERE id = :subjectId LIMIT 1")
    fun observeSubject(subjectId: Long): Flow<SubjectEntity?>

    @Query("SELECT * FROM semesters WHERE id = :semesterId LIMIT 1")
    fun observeSemester(semesterId: Long): Flow<SemesterEntity?>

    @Query("SELECT * FROM resources ORDER BY id ASC")
    fun observeAllResources(): Flow<List<ResourceEntity>>

    @Query("SELECT * FROM resources WHERE subject_id = :subjectId ORDER BY id ASC")
    fun observeResourcesBySubject(subjectId: Long): Flow<List<ResourceEntity>>

    @Query("SELECT * FROM resources WHERE id = :resourceId LIMIT 1")
    fun observeResource(resourceId: Long): Flow<ResourceEntity?>

    @Query("SELECT * FROM resources WHERE id = :resourceId LIMIT 1")
    suspend fun getResourceById(resourceId: Long): ResourceEntity?

    @Query("SELECT * FROM subjects WHERE id = :subjectId LIMIT 1")
    suspend fun getSubjectById(subjectId: Long): SubjectEntity?

    @Query("SELECT * FROM semesters WHERE id = :semesterId LIMIT 1")
    suspend fun getSemesterById(semesterId: Long): SemesterEntity?

    @Query("SELECT COUNT(*) FROM semesters")
    suspend fun getSemesterCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSemesters(semesters: List<SemesterEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjects(subjects: List<SubjectEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResources(resources: List<ResourceEntity>)

    @Query("DELETE FROM resources")
    suspend fun clearResources()

    @Query("DELETE FROM subjects")
    suspend fun clearSubjects()

    @Query("DELETE FROM semesters")
    suspend fun clearSemesters()

    /**
     * Atomically replaces only the read-only academic catalog tables.
     * Personal notes, bookmarks, downloads, recent activity, and study progress
     * live in separate tables without CASCADE deletes and are always preserved.
     */
    @Transaction
    suspend fun replaceCatalog(
        semesters: List<SemesterEntity>,
        subjects: List<SubjectEntity>,
        resources: List<ResourceEntity>,
    ) {
        clearResources()
        clearSubjects()
        clearSemesters()
        insertSemesters(semesters)
        insertSubjects(subjects)
        insertResources(resources)
    }
}
