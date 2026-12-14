package com.eduvault.data.repository

import android.content.Context
import com.eduvault.data.local.UserPreferencesDataStore
import com.eduvault.data.local.dao.AcademicDao
import com.eduvault.data.local.dao.ActivityDao
import com.eduvault.data.local.dao.BookmarkDao
import com.eduvault.data.local.dao.DownloadDao
import com.eduvault.data.local.dao.NoteDao
import com.eduvault.data.local.entity.BookmarkEntity
import com.eduvault.data.local.entity.DownloadEntity
import com.eduvault.data.local.entity.ResourceEntity
import com.eduvault.data.local.entity.SemesterEntity
import com.eduvault.data.local.entity.StudyProgressEntity
import com.eduvault.data.local.entity.SubjectEntity
import com.eduvault.data.remote.NetworkModule
import com.eduvault.data.remote.dto.CatalogDto
import com.eduvault.domain.model.AcademicResource
import com.eduvault.domain.model.AcademicUnit
import com.eduvault.domain.model.BookmarkType
import com.eduvault.domain.model.DashboardStats
import com.eduvault.domain.model.DownloadStatus
import com.eduvault.domain.model.GlobalSearchResults
import com.eduvault.domain.model.Semester
import com.eduvault.domain.model.Subject
import com.eduvault.utils.DriveUrlUtils
import com.eduvault.utils.UnitNormalizer
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.io.InputStreamReader
import java.util.Locale

class AcademicRepository(
    private val context: Context,
    private val academicDao: AcademicDao,
    private val noteDao: NoteDao,
    private val bookmarkDao: BookmarkDao,
    private val downloadDao: DownloadDao,
    private val activityDao: ActivityDao,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val okHttpClient: OkHttpClient,
    private val gson: Gson = Gson(),
) {

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (academicDao.getSemesterCount() > 0) return@withContext
        context.assets.open("eduvault_catalog.json").use { stream ->
            InputStreamReader(stream, Charsets.UTF_8).use { reader ->
                val catalog = gson.fromJson(reader, CatalogDto::class.java)
                saveCatalogToRoom(catalog)
            }
        }
    }

    suspend fun syncFromServer(baseUrl: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val api = NetworkModule.createApiService(baseUrl, okHttpClient)
            val catalog = api.getCatalog()
            require(catalog.semesters.isNotEmpty()) { "Server returned an empty catalog." }
            saveCatalogToRoom(catalog)
            val totalResources = catalog.semesters.sumOf { sem -> sem.subjects.sumOf { it.resources.size } }
            val message = "Synced ${catalog.semesters.size} semesters · $totalResources resources"
            preferencesDataStore.updateSyncStatus(System.currentTimeMillis(), message)
            message
        }.onFailure { error ->
            preferencesDataStore.updateSyncStatus(
                System.currentTimeMillis(),
                "Sync failed: ${error.localizedMessage ?: "Unreachable"} (offline cache active)",
            )
        }
    }

    private suspend fun saveCatalogToRoom(catalog: CatalogDto) {
        val semesterEntities = catalog.semesters.map { sem ->
            SemesterEntity(
                id = sem.id,
                semesterKey = sem.semesterKey,
                name = sem.name,
            )
        }
        val subjectEntities = catalog.semesters.flatMap { sem ->
            sem.subjects.map { sub ->
                SubjectEntity(
                    id = sub.id,
                    semesterId = sub.semesterId,
                    code = sub.code,
                    name = sub.name,
                    isTheory = sub.isTheory,
                    mappingNote = sub.mappingNote,
                )
            }
        }
        val resourceEntities = catalog.semesters.flatMap { sem ->
            sem.subjects.flatMap { sub ->
                sub.resources.map { res ->
                    ResourceEntity(
                        id = res.id,
                        subjectId = res.subjectId,
                        unit = res.unit,
                        type = res.type,
                        fileName = res.fileName,
                        url = res.url,
                        description = res.description,
                        website = res.website,
                        sourceRegulation = res.sourceRegulation,
                    )
                }
            }
        }
        academicDao.replaceCatalog(semesterEntities, subjectEntities, resourceEntities)
    }

    private val catalogBundleFlow: Flow<CatalogBundle> = combine(
        academicDao.observeSemesters(),
        academicDao.observeAllSubjects(),
        academicDao.observeAllResources(),
        bookmarkDao.observeAllBookmarks(),
        downloadDao.observeAllDownloads(),
    ) { semesters, subjects, resources, bookmarks, downloads ->
        CatalogBundle(semesters, subjects, resources, bookmarks, downloads)
    }.combine(activityDao.observeAllStudyProgress()) { bundle, progressList ->
        bundle.copy(progress = progressList)
    }.combine(noteDao.observeAllNotes()) { bundle, notes ->
        bundle.copy(notes = notes.map { it.subjectId })
    }

    fun observeSemesters(): Flow<List<Semester>> = catalogBundleFlow.combine(
        academicDao.observeSemesters(),
    ) { bundle, _ ->
        val progressByResource = bundle.progress.associateBy { it.resourceId }
        val subjectsBySem = bundle.subjects.groupBy { it.semesterId }
        val resourcesBySubject = bundle.resources.groupBy { it.subjectId }

        bundle.semesters.map { sem ->
            val semSubjects = subjectsBySem[sem.id].orEmpty()
            val semResources = semSubjects.flatMap { resourcesBySubject[it.id].orEmpty() }
            val completedCount = semResources.count { progressByResource[it.id]?.isCompleted == true }
            Semester(
                id = sem.id,
                semesterKey = sem.semesterKey,
                name = sem.name,
                subjectCount = semSubjects.size,
                theorySubjectCount = semSubjects.count { it.isTheory },
                resourceCount = semResources.size,
                completedResourceCount = completedCount,
            )
        }
    }

    fun observeSubjectsForSemester(semesterId: Long): Flow<List<Subject>> =
        catalogBundleFlow.combine(academicDao.observeSemester(semesterId)) { bundle, _ ->
            mapSubjects(bundle).filter { it.semesterId == semesterId }
        }

    fun observeAllSubjects(): Flow<List<Subject>> =
        catalogBundleFlow.combine(academicDao.observeSemesters()) { bundle, _ ->
            mapSubjects(bundle)
        }

    fun observeSubject(subjectId: Long): Flow<Subject?> =
        catalogBundleFlow.combine(academicDao.observeSubject(subjectId)) { bundle, _ ->
            mapSubjects(bundle).firstOrNull { it.id == subjectId }
        }

    fun observeUnitsForSubject(subjectId: Long): Flow<List<AcademicUnit>> =
        catalogBundleFlow.combine(academicDao.observeSubject(subjectId)) { bundle, _ ->
            buildUnitsForSubject(bundle, subjectId)
        }

    fun observeUnit(subjectId: Long, unitKey: String): Flow<AcademicUnit?> =
        observeUnitsForSubject(subjectId).combine(academicDao.observeSubject(subjectId)) { units, _ ->
            units.firstOrNull { it.key == unitKey }
        }

    fun observeResource(resourceId: Long): Flow<AcademicResource?> =
        catalogBundleFlow.combine(academicDao.observeResource(resourceId)) { bundle, _ ->
            mapResources(bundle).firstOrNull { it.id == resourceId }
        }

    fun observeAllResources(): Flow<List<AcademicResource>> =
        catalogBundleFlow.combine(academicDao.observeAllResources()) { bundle, _ ->
            mapResources(bundle)
        }

    fun observeDashboardStats(): Flow<DashboardStats> = catalogBundleFlow.combine(
        noteDao.observeNoteCount(),
    ) { bundle, noteCount ->
        DashboardStats(
            semesterCount = bundle.semesters.size,
            theorySubjectCount = bundle.subjects.count { it.isTheory },
            totalSubjectCount = bundle.subjects.size,
            totalResourceCount = bundle.resources.size,
            downloadedCount = bundle.downloads.count { it.status == DownloadStatus.COMPLETED.name },
            noteCount = noteCount,
            bookmarkCount = bundle.bookmarks.size,
            completedCount = bundle.progress.count { it.isCompleted },
        )
    }

    fun searchGlobal(query: String, semesterIdFilter: Long? = null): Flow<GlobalSearchResults> {
        val trimmed = query.trim().lowercase(Locale.ROOT)
        return combine(
            catalogBundleFlow,
            noteDao.observeAllNotes(),
        ) { bundle, noteEntities ->
            if (trimmed.isEmpty()) {
                return@combine GlobalSearchResults()
            }

            val allSemesters = bundle.semesters.map { sem ->
                val subs = bundle.subjects.filter { it.semesterId == sem.id }
                val res = subs.flatMap { s -> bundle.resources.filter { it.subjectId == s.id } }
                Semester(
                    id = sem.id,
                    semesterKey = sem.semesterKey,
                    name = sem.name,
                    subjectCount = subs.size,
                    theorySubjectCount = subs.count { it.isTheory },
                    resourceCount = res.size,
                )
            }.filter {
                (semesterIdFilter == null || it.id == semesterIdFilter) &&
                    (it.name.lowercase(Locale.ROOT).contains(trimmed) ||
                        it.semesterKey.lowercase(Locale.ROOT).contains(trimmed))
            }

            val mappedSubjects = mapSubjects(bundle).filter { sub ->
                (semesterIdFilter == null || sub.semesterId == semesterIdFilter) &&
                    (sub.name.lowercase(Locale.ROOT).contains(trimmed) ||
                        sub.code.lowercase(Locale.ROOT).contains(trimmed) ||
                        sub.name.split(Regex("\\s+"))
                            .mapNotNull { it.firstOrNull()?.lowercaseChar() }
                            .joinToString("")
                            .contains(trimmed))
            }

            val mappedResources = mapResources(bundle).filter { res ->
                (semesterIdFilter == null || res.semesterId == semesterIdFilter) &&
                    (res.fileName.lowercase(Locale.ROOT).contains(trimmed) ||
                        res.unit.lowercase(Locale.ROOT).contains(trimmed) ||
                        res.type.lowercase(Locale.ROOT).contains(trimmed) ||
                        res.description.lowercase(Locale.ROOT).contains(trimmed) ||
                        res.subjectName.lowercase(Locale.ROOT).contains(trimmed) ||
                        res.subjectCode.lowercase(Locale.ROOT).contains(trimmed))
            }

            val candidateSubjects = bundle.subjects.filter {
                semesterIdFilter == null || it.semesterId == semesterIdFilter
            }
            val matchedUnits = candidateSubjects.flatMap { sub ->
                buildUnitsForSubject(bundle, sub.id).filter { unit ->
                    unit.title.lowercase(Locale.ROOT).contains(trimmed) ||
                        unit.subjectName.lowercase(Locale.ROOT).contains(trimmed) ||
                        unit.resources.any { it.fileName.lowercase(Locale.ROOT).contains(trimmed) }
                }
            }

            val matchedNotes = noteEntities.filter { note ->
                (semesterIdFilter == null || note.semesterId == semesterIdFilter) &&
                    (note.title.lowercase(Locale.ROOT).contains(trimmed) ||
                        note.content.lowercase(Locale.ROOT).contains(trimmed) ||
                        note.tagsCsv.lowercase(Locale.ROOT).contains(trimmed) ||
                        (note.subjectName?.lowercase(Locale.ROOT)?.contains(trimmed) == true))
            }.map { entity ->
                com.eduvault.domain.model.PersonalNote(
                    id = entity.id,
                    title = entity.title,
                    content = entity.content,
                    tags = entity.tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                    semesterId = entity.semesterId,
                    semesterName = entity.semesterName,
                    subjectId = entity.subjectId,
                    subjectName = entity.subjectName,
                    subjectCode = entity.subjectCode,
                    unitTitle = entity.unitTitle,
                    isPinned = entity.isPinned,
                    createdAt = entity.createdAt,
                    updatedAt = entity.updatedAt,
                )
            }

            GlobalSearchResults(
                semesters = allSemesters,
                subjects = mappedSubjects,
                units = matchedUnits,
                resources = mappedResources,
                notes = matchedNotes,
            )
        }
    }

    private fun mapSubjects(bundle: CatalogBundle): List<Subject> {
        val semesterMap = bundle.semesters.associateBy { it.id }
        val resourcesBySubject = bundle.resources.groupBy { it.subjectId }
        val progressByResource = bundle.progress.associateBy { it.resourceId }
        val bookmarkedSubjectIds = bundle.bookmarks
            .filter { it.targetType == BookmarkType.SUBJECT.name }
            .map { it.targetId }
            .toSet()
        val noteCounts = bundle.notes.filterNotNull().groupingBy { it }.eachCount()

        return bundle.subjects.map { sub ->
            val sem = semesterMap[sub.semesterId]
            val resList = resourcesBySubject[sub.id].orEmpty()
            Subject(
                id = sub.id,
                semesterId = sub.semesterId,
                semesterKey = sem?.semesterKey.orEmpty(),
                semesterName = sem?.name.orEmpty(),
                code = sub.code,
                name = sub.name,
                isTheory = sub.isTheory,
                mappingNote = sub.mappingNote,
                resourceCount = resList.size,
                completedResourceCount = resList.count { progressByResource[it.id]?.isCompleted == true },
                noteCount = noteCounts[sub.id] ?: 0,
                isBookmarked = sub.id.toString() in bookmarkedSubjectIds,
            )
        }
    }

    private fun mapResources(bundle: CatalogBundle): List<AcademicResource> {
        val semesterMap = bundle.semesters.associateBy { it.id }
        val subjectMap = bundle.subjects.associateBy { it.id }
        val bookmarkedResourceIds = bundle.bookmarks
            .filter { it.targetType == BookmarkType.RESOURCE.name }
            .map { it.targetId }
            .toSet()
        val downloadMap = bundle.downloads.associateBy { it.resourceId }
        val progressMap = bundle.progress.associateBy { it.resourceId }

        return bundle.resources.map { res ->
            val sub = subjectMap[res.subjectId]
            val sem = sub?.let { semesterMap[it.semesterId] }
            val normalized = UnitNormalizer.normalize(res.unit, res.type, res.fileName)
            val dl = downloadMap[res.id]
            val prog = progressMap[res.id]
            val dlStatus = dl?.let { runCatching { DownloadStatus.valueOf(it.status) }.getOrNull() }
            val dlPercent = if (dl != null && dl.totalBytes > 0L) {
                ((dl.bytesDownloaded * 100L) / dl.totalBytes).toInt().coerceIn(0, 100)
            } else {
                0
            }

            AcademicResource(
                id = res.id,
                subjectId = res.subjectId,
                subjectCode = sub?.code.orEmpty(),
                subjectName = sub?.name.orEmpty(),
                semesterId = sem?.id ?: 0L,
                semesterKey = sem?.semesterKey.orEmpty(),
                semesterName = sem?.name.orEmpty(),
                unit = res.unit,
                normalizedUnitKey = normalized.key,
                normalizedUnitTitle = normalized.title,
                type = res.type,
                fileName = res.fileName,
                url = res.url,
                description = res.description,
                website = res.website,
                sourceRegulation = res.sourceRegulation,
                kind = DriveUrlUtils.inferResourceKind(res.fileName, res.url, res.type, res.website),
                isBookmarked = res.id.toString() in bookmarkedResourceIds,
                downloadStatus = dlStatus,
                downloadProgress = dlPercent,
                localFilePath = dl?.localPath?.takeIf { dlStatus == DownloadStatus.COMPLETED },
                fileSizeBytes = dl?.totalBytes ?: 0L,
                isCompleted = prog?.isCompleted == true,
                lastPage = prog?.lastPage ?: 0,
                totalPages = prog?.totalPages ?: 0,
            )
        }
    }

    private fun buildUnitsForSubject(bundle: CatalogBundle, subjectId: Long): List<AcademicUnit> {
        val sub = bundle.subjects.firstOrNull { it.id == subjectId } ?: return emptyList()
        val sem = bundle.semesters.firstOrNull { it.id == sub.semesterId }
        val resources = mapResources(bundle).filter { it.subjectId == subjectId }
        val bookmarkedUnits = bundle.bookmarks
            .filter { it.targetType == BookmarkType.UNIT.name }
            .map { it.targetId }
            .toSet()

        return resources.groupBy {
            UnitNormalizer.normalize(it.unit, it.type, it.fileName)
        }.entries
            .sortedBy { it.key.sortOrder }
            .map { (norm, list) ->
                val targetKey = "${subjectId}_${norm.key}"
                AcademicUnit(
                    key = norm.key,
                    title = norm.title,
                    sortOrder = norm.sortOrder,
                    subjectId = subjectId,
                    subjectName = sub.name,
                    subjectCode = sub.code,
                    semesterId = sem?.id ?: 0L,
                    semesterName = sem?.name.orEmpty(),
                    resources = list,
                    isBookmarked = targetKey in bookmarkedUnits,
                )
            }
    }

    private data class CatalogBundle(
        val semesters: List<SemesterEntity>,
        val subjects: List<SubjectEntity>,
        val resources: List<ResourceEntity>,
        val bookmarks: List<BookmarkEntity>,
        val downloads: List<DownloadEntity>,
        val progress: List<StudyProgressEntity> = emptyList(),
        val notes: List<Long?> = emptyList(),
    )
}
