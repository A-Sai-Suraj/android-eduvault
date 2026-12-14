package com.eduvault

import com.eduvault.domain.model.ResourceKind
import com.eduvault.utils.DriveUrlUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DriveUrlUtilsTest {

    @Test
    fun `extractDriveId handles drivesdk sharing and drive_link URLs`() {
        assertEquals(
            "12jQh1d_AwNNF3odzwXttjClMV-9O6rIc",
            DriveUrlUtils.extractDriveId("https://drive.google.com/file/d/12jQh1d_AwNNF3odzwXttjClMV-9O6rIc/view?usp=drivesdk"),
        )
        assertEquals(
            "1cdMrGEIKSRz0FggDv8E9-7rzQL4WQFsg",
            DriveUrlUtils.extractDriveId("https://drive.google.com/file/d/1cdMrGEIKSRz0FggDv8E9-7rzQL4WQFsg/view?usp=sharing"),
        )
        assertEquals(
            "1iP6SYiLUtGlR3-t6A9jCHbewPsrNA-N_",
            DriveUrlUtils.extractDriveId("https://drive.google.com/open?id=1iP6SYiLUtGlR3-t6A9jCHbewPsrNA-N_"),
        )
        assertNull(DriveUrlUtils.extractDriveId("https://www.geeksforgeeks.org/c/c-programming-language/"))
    }

    @Test
    fun `makeDirectDownloadUrl converts Drive URLs and preserves external HTTPS URLs`() {
        val driveUrl = "https://drive.google.com/file/d/12jQh1d_AwNNF3odzwXttjClMV-9O6rIc/view?usp=drivesdk"
        assertEquals(
            "https://drive.usercontent.google.com/download?id=12jQh1d_AwNNF3odzwXttjClMV-9O6rIc&export=download&confirm=t",
            DriveUrlUtils.makeDirectDownloadUrl(driveUrl),
        )
        val gfgUrl = "https://www.geeksforgeeks.org/c/c-programming-language/"
        assertEquals(gfgUrl, DriveUrlUtils.makeDirectDownloadUrl(gfgUrl))
        assertNull(DriveUrlUtils.makeDirectDownloadUrl("http://insecure.example.com/file.pdf"))
    }

    @Test
    fun `isValidHttpsUrl rejects non-https URLs`() {
        assertTrue(DriveUrlUtils.isValidHttpsUrl("https://drive.google.com/file/d/abc/view"))
        assertFalse(DriveUrlUtils.isValidHttpsUrl("http://drive.google.com/file/d/abc/view"))
        assertFalse(DriveUrlUtils.isValidHttpsUrl("javascript:alert(1)"))
    }

    @Test
    fun `inferResourceKind identifies PDF, Slides, Document, and Web links`() {
        assertEquals(
            ResourceKind.PDF,
            DriveUrlUtils.inferResourceKind("Syllabus", "https://drive.google.com/file/d/123/view", "Syllabus", ""),
        )
        assertEquals(
            ResourceKind.SLIDES,
            DriveUrlUtils.inferResourceKind("Transformers.ppt", "https://drive.google.com/file/d/123/view", "", ""),
        )
        assertEquals(
            ResourceKind.DOCUMENT,
            DriveUrlUtils.inferResourceKind("SE Unit-2 Notes.docx", "https://drive.google.com/file/d/123/view", "", ""),
        )
        assertEquals(
            ResourceKind.WEB_LINK,
            DriveUrlUtils.inferResourceKind(
                "C Programming Language",
                "https://www.geeksforgeeks.org/c/c-programming-language/",
                "Tutorial / Learning Resource",
                "GeeksforGeeks",
            ),
        )
    }

    @Test
    fun `formatBytes formats sizes human-readably`() {
        assertEquals("0 B", DriveUrlUtils.formatBytes(0))
        assertEquals("512 B", DriveUrlUtils.formatBytes(512))
        assertEquals("1.5 KB", DriveUrlUtils.formatBytes(1536))
        assertEquals("2 MB", DriveUrlUtils.formatBytes(2L * 1024L * 1024L))
    }
}
