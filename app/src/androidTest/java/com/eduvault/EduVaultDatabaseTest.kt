package com.eduvault

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.eduvault.data.local.EduVaultDatabase
import com.eduvault.data.local.entity.BookmarkEntity
import com.eduvault.data.local.entity.NoteEntity
import com.eduvault.data.local.entity.ResourceEntity
import com.eduvault.data.local.entity.SemesterEntity
import com.eduvault.data.local.entity.SubjectEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EduVaultDatabaseTest {

    private lateinit var db: EduVaultDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, EduVaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun personalNotesCrudAndCatalogSyncPreservation() = runTest {
        val noteDao = db.noteDao()
        val bookmarkDao = db.bookmarkDao()
        val academicDao = db.academicDao()

        val noteId = noteDao.insertNote(
            NoteEntity(
                title = "AVL Tree Rotations",
                content = "# Left-Right Rotation\n- [ ] Practice LL, RR, LR, RL",
                tagsCsv = "dsa,unit3",
                subjectId = 15L,
                subjectName = "Data Structures",
                subjectCode = "25ES1IT102",
                isPinned = false,
                createdAt = 1000L,
                updatedAt = 1000L,
            ),
        )

        val fetched = noteDao.getNoteById(noteId)
        assertNotNull(fetched)
        assertEquals("AVL Tree Rotations", fetched?.title)

        noteDao.setPinned(noteId, true, 2000L)
        assertEquals(true, noteDao.getNoteById(noteId)?.isPinned)

        bookmarkDao.insertBookmark(
            BookmarkEntity(
                targetType = "RESOURCE",
                targetId = "1",
                title = "Unit 1 - Matrices.pdf",
                subtitle = "Matrices and Calculus",
                resourceId = 1L,
                createdAt = 1000L,
            ),
        )

        // Simulate catalog sync replacing semesters, subjects, and resources
        academicDao.replaceCatalog(
            semesters = listOf(SemesterEntity(1L, "semester_1", "Semester 1")),
            subjects = listOf(SubjectEntity(1L, 1L, "25BS1MT101", "Matrices and Calculus", true)),
            resources = listOf(
                ResourceEntity(
                    id = 1L,
                    subjectId = 1L,
                    unit = "Unit 1",
                    type = "",
                    fileName = "Unit 1 - Matrices.pdf",
                    url = "https://drive.google.com/file/d/12jQh1d_AwNNF3odzwXttjClMV-9O6rIc/view",
                    description = "",
                    website = "",
                    sourceRegulation = "R25",
                ),
            ),
        )

        // Personal notes and bookmarks must survive catalog sync
        assertEquals(1, noteDao.observeAllNotes().first().size)
        assertEquals(1, bookmarkDao.observeAllBookmarks().first().size)

        noteDao.deleteNote(noteId)
        assertNull(noteDao.getNoteById(noteId))
    }
}
