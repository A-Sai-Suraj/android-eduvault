package com.eduvault.domain.model

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

enum class ResourceKind(val label: String) {
    PDF("PDF"),
    SLIDES("Slides"),
    DOCUMENT("Document"),
    WEB_LINK("Web Resource"),
    OTHER("File"),
}

enum class BookmarkType {
    RESOURCE,
    SUBJECT,
    UNIT,
}

enum class DownloadStatus {
    PENDING,
    DOWNLOADING,
    COMPLETED,
    FAILED,
}

enum class SearchCategory(val label: String) {
    ALL("All"),
    SUBJECTS("Subjects"),
    UNITS("Units"),
    RESOURCES("Resources"),
    NOTES("My Notes"),
}

enum class LibraryTab(val label: String) {
    BOOKMARKS("Bookmarks"),
    DOWNLOADS("Downloads"),
    ACTIVITY("Recent"),
}

data class Semester(
    val id: Long,
    val semesterKey: String,
    val name: String,
    val subjectCount: Int = 0,
    val theorySubjectCount: Int = 0,
    val resourceCount: Int = 0,
    val completedResourceCount: Int = 0,
)

data class Subject(
    val id: Long,
    val semesterId: Long,
    val semesterKey: String = "",
    val semesterName: String = "",
    val code: String,
    val name: String,
    val isTheory: Boolean,
    val mappingNote: String = "",
    val resourceCount: Int = 0,
    val completedResourceCount: Int = 0,
    val noteCount: Int = 0,
    val isBookmarked: Boolean = false,
)

data class AcademicUnit(
    val key: String,
    val title: String,
    val sortOrder: Int,
    val subjectId: Long,
    val subjectName: String,
    val subjectCode: String,
    val semesterId: Long,
    val semesterName: String,
    val resources: List<AcademicResource>,
    val isBookmarked: Boolean = false,
) {
    val completedCount: Int get() = resources.count { it.isCompleted }
}

data class AcademicResource(
    val id: Long,
    val subjectId: Long,
    val subjectCode: String = "",
    val subjectName: String = "",
    val semesterId: Long = 0L,
    val semesterKey: String = "",
    val semesterName: String = "",
    val unit: String,
    val normalizedUnitKey: String = "",
    val normalizedUnitTitle: String = "",
    val type: String,
    val fileName: String,
    val url: String,
    val description: String,
    val website: String,
    val sourceRegulation: String,
    val kind: ResourceKind = ResourceKind.OTHER,
    val isBookmarked: Boolean = false,
    val downloadStatus: DownloadStatus? = null,
    val downloadProgress: Int = 0,
    val localFilePath: String? = null,
    val fileSizeBytes: Long = 0L,
    val isCompleted: Boolean = false,
    val lastPage: Int = 0,
    val totalPages: Int = 0,
) {
    val isR22: Boolean get() = sourceRegulation.equals("R22", ignoreCase = true)
    val badgeText: String
        get() = listOf(unit.trim(), type.trim()).filter { it.isNotEmpty() }.joinToString(" · ")
            .ifEmpty { kind.label }
}

data class PersonalNote(
    val id: Long = 0L,
    val title: String,
    val content: String,
    val tags: List<String> = emptyList(),
    val semesterId: Long? = null,
    val semesterName: String? = null,
    val subjectId: Long? = null,
    val subjectName: String? = null,
    val subjectCode: String? = null,
    val unitTitle: String? = null,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

data class BookmarkItem(
    val id: Long,
    val type: BookmarkType,
    val targetId: String,
    val title: String,
    val subtitle: String,
    val semesterId: Long = 0L,
    val subjectId: Long = 0L,
    val unitKey: String = "",
    val resourceId: Long = 0L,
    val createdAt: Long,
)

data class DownloadItem(
    val resourceId: Long,
    val subjectId: Long,
    val fileName: String,
    val subjectName: String,
    val unitLabel: String,
    val remoteUrl: String,
    val localPath: String,
    val mimeType: String,
    val status: DownloadStatus,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val errorMessage: String? = null,
    val updatedAt: Long,
) {
    val progressPercent: Int
        get() = if (totalBytes > 0L) ((bytesDownloaded * 100L) / totalBytes).toInt().coerceIn(0, 100) else 0
}

data class RecentActivityItem(
    val id: Long,
    val resourceId: Long,
    val subjectId: Long,
    val title: String,
    val subtitle: String,
    val url: String,
    val lastPage: Int,
    val totalPages: Int,
    val openedAt: Long,
)

data class DashboardStats(
    val semesterCount: Int = 0,
    val theorySubjectCount: Int = 0,
    val totalSubjectCount: Int = 0,
    val totalResourceCount: Int = 0,
    val downloadedCount: Int = 0,
    val noteCount: Int = 0,
    val bookmarkCount: Int = 0,
    val completedCount: Int = 0,
) {
    val studyProgressPercent: Int
        get() = if (totalResourceCount > 0) ((completedCount * 100) / totalResourceCount).coerceIn(0, 100) else 0
}

data class GlobalSearchResults(
    val semesters: List<Semester> = emptyList(),
    val subjects: List<Subject> = emptyList(),
    val units: List<AcademicUnit> = emptyList(),
    val resources: List<AcademicResource> = emptyList(),
    val notes: List<PersonalNote> = emptyList(),
) {
    val totalCount: Int
        get() = semesters.size + subjects.size + units.size + resources.size + notes.size
}
