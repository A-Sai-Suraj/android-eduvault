package com.eduvault.presentation.navigation

import android.net.Uri
import com.eduvault.domain.model.LibraryTab

object EduVaultRoutes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val SEARCH = "search"
    const val NOTES = "notes"
    const val LIBRARY = "library?tab={tab}"

    const val SEMESTER_DETAIL = "semester/{semesterId}"
    const val SUBJECT_DETAIL = "subject/{subjectId}"
    const val UNIT_DETAIL = "unit/{subjectId}/{unitKey}"
    const val RESOURCE_DETAIL = "resource/{resourceId}"
    const val PDF_VIEWER = "pdf/{resourceId}"
    const val NOTE_EDITOR = "note_editor?noteId={noteId}&semesterId={semesterId}&subjectId={subjectId}&unitTitle={unitTitle}"
    const val SETTINGS = "settings"

    fun library(tab: LibraryTab = LibraryTab.BOOKMARKS): String = "library?tab=${tab.name}"
    fun semesterDetail(semesterId: Long): String = "semester/$semesterId"
    fun subjectDetail(subjectId: Long): String = "subject/$subjectId"
    fun unitDetail(subjectId: Long, unitKey: String): String = "unit/$subjectId/${Uri.encode(unitKey)}"
    fun resourceDetail(resourceId: Long): String = "resource/$resourceId"
    fun pdfViewer(resourceId: Long): String = "pdf/$resourceId"
    fun noteEditor(
        noteId: Long = 0L,
        semesterId: Long = 0L,
        subjectId: Long = 0L,
        unitTitle: String = "",
    ): String = "note_editor?noteId=$noteId&semesterId=$semesterId&subjectId=$subjectId&unitTitle=${Uri.encode(unitTitle)}"

    val bottomNavRoutes = setOf(HOME, EXPLORE, SEARCH, NOTES, LIBRARY)
}
