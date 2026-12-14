package com.eduvault.data.repository

import com.eduvault.data.local.dao.ActivityDao
import com.eduvault.data.local.dao.BookmarkDao
import com.eduvault.data.local.entity.BookmarkEntity
import com.eduvault.data.local.entity.RecentActivityEntity
import com.eduvault.data.local.entity.SearchHistoryEntity
import com.eduvault.data.local.entity.StudyProgressEntity
import com.eduvault.domain.model.AcademicResource
import com.eduvault.domain.model.AcademicUnit
import com.eduvault.domain.model.BookmarkItem
import com.eduvault.domain.model.BookmarkType
import com.eduvault.domain.model.RecentActivityItem
import com.eduvault.domain.model.Subject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LibraryRepository(
    private val bookmarkDao: BookmarkDao,
    private val activityDao: ActivityDao,
) {

    fun observeBookmarks(): Flow<List<BookmarkItem>> =
        bookmarkDao.observeAllBookmarks().map { list ->
            list.map { entity ->
                BookmarkItem(
                    id = entity.id,
                    type = runCatching { BookmarkType.valueOf(entity.targetType) }
                        .getOrDefault(BookmarkType.RESOURCE),
                    targetId = entity.targetId,
                    title = entity.title,
                    subtitle = entity.subtitle,
                    semesterId = entity.semesterId,
                    subjectId = entity.subjectId,
                    unitKey = entity.unitKey,
                    resourceId = entity.resourceId,
                    createdAt = entity.createdAt,
                )
            }
        }

    suspend fun toggleResourceBookmark(resource: AcademicResource): Boolean {
        val targetId = resource.id.toString()
        val existing = bookmarkDao.findBookmark(BookmarkType.RESOURCE.name, targetId)
        return if (existing != null) {
            bookmarkDao.deleteById(existing.id)
            false
        } else {
            bookmarkDao.insertBookmark(
                BookmarkEntity(
                    targetType = BookmarkType.RESOURCE.name,
                    targetId = targetId,
                    title = resource.fileName,
                    subtitle = listOf(resource.subjectName, resource.badgeText)
                        .filter { it.isNotBlank() }
                        .joinToString(" · "),
                    semesterId = resource.semesterId,
                    subjectId = resource.subjectId,
                    unitKey = resource.normalizedUnitKey,
                    resourceId = resource.id,
                    createdAt = System.currentTimeMillis(),
                ),
            )
            true
        }
    }

    suspend fun toggleSubjectBookmark(subject: Subject): Boolean {
        val targetId = subject.id.toString()
        val existing = bookmarkDao.findBookmark(BookmarkType.SUBJECT.name, targetId)
        return if (existing != null) {
            bookmarkDao.deleteById(existing.id)
            false
        } else {
            bookmarkDao.insertBookmark(
                BookmarkEntity(
                    targetType = BookmarkType.SUBJECT.name,
                    targetId = targetId,
                    title = subject.name,
                    subtitle = "${subject.code} · ${subject.semesterName}",
                    semesterId = subject.semesterId,
                    subjectId = subject.id,
                    createdAt = System.currentTimeMillis(),
                ),
            )
            true
        }
    }

    suspend fun toggleUnitBookmark(unit: AcademicUnit): Boolean {
        val targetId = "${unit.subjectId}_${unit.key}"
        val existing = bookmarkDao.findBookmark(BookmarkType.UNIT.name, targetId)
        return if (existing != null) {
            bookmarkDao.deleteById(existing.id)
            false
        } else {
            bookmarkDao.insertBookmark(
                BookmarkEntity(
                    targetType = BookmarkType.UNIT.name,
                    targetId = targetId,
                    title = "${unit.subjectName} — ${unit.title}",
                    subtitle = "${unit.semesterName} · ${unit.resources.size} resources",
                    semesterId = unit.semesterId,
                    subjectId = unit.subjectId,
                    unitKey = unit.key,
                    createdAt = System.currentTimeMillis(),
                ),
            )
            true
        }
    }

    suspend fun removeBookmark(bookmarkId: Long) {
        bookmarkDao.deleteById(bookmarkId)
    }

    fun observeRecentActivity(): Flow<List<RecentActivityItem>> =
        activityDao.observeRecentActivity().map { list ->
            list.map {
                RecentActivityItem(
                    id = it.id,
                    resourceId = it.resourceId,
                    subjectId = it.subjectId,
                    title = it.title,
                    subtitle = it.subtitle,
                    url = it.url,
                    lastPage = it.lastPage,
                    totalPages = it.totalPages,
                    openedAt = it.openedAt,
                )
            }
        }

    suspend fun recordResourceOpened(
        resource: AcademicResource,
        lastPage: Int = resource.lastPage,
        totalPages: Int = resource.totalPages,
    ) {
        val now = System.currentTimeMillis()
        activityDao.upsertRecentActivity(
            RecentActivityEntity(
                resourceId = resource.id,
                subjectId = resource.subjectId,
                title = resource.fileName,
                subtitle = "${resource.subjectName} · ${resource.badgeText}",
                url = resource.url,
                lastPage = lastPage,
                totalPages = totalPages,
                openedAt = now,
            ),
        )
    }

    suspend fun updateReadingProgress(
        resourceId: Long,
        subjectId: Long,
        lastPage: Int,
        totalPages: Int,
    ) {
        val now = System.currentTimeMillis()
        val existing = activityDao.getStudyProgress(resourceId)
        val autoComplete = totalPages > 0 && lastPage >= (totalPages - 1)
        activityDao.upsertStudyProgress(
            StudyProgressEntity(
                resourceId = resourceId,
                subjectId = subjectId,
                isCompleted = (existing?.isCompleted == true) || autoComplete,
                lastPage = lastPage,
                totalPages = totalPages,
                updatedAt = now,
            ),
        )
        activityDao.updateRecentActivityPage(
            resourceId = resourceId,
            lastPage = lastPage,
            totalPages = totalPages,
            openedAt = now,
        )
    }

    suspend fun toggleResourceCompleted(resourceId: Long, subjectId: Long) {
        val existing = activityDao.getStudyProgress(resourceId)
        activityDao.upsertStudyProgress(
            StudyProgressEntity(
                resourceId = resourceId,
                subjectId = subjectId,
                isCompleted = !(existing?.isCompleted ?: false),
                lastPage = existing?.lastPage ?: 0,
                totalPages = existing?.totalPages ?: 0,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun clearRecentActivity() {
        activityDao.clearRecentActivity()
    }

    fun observeSearchHistory(): Flow<List<String>> =
        activityDao.observeSearchHistory().map { list -> list.map { it.query } }

    suspend fun recordSearchQuery(query: String) {
        val cleaned = query.trim()
        if (cleaned.length < 2) return
        activityDao.upsertSearchHistory(
            SearchHistoryEntity(
                query = cleaned,
                searchedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun deleteSearchQuery(query: String) {
        activityDao.deleteSearchQuery(query)
    }

    suspend fun clearSearchHistory() {
        activityDao.clearSearchHistory()
    }
}
