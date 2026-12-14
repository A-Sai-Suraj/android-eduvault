package com.eduvault

import com.eduvault.data.remote.dto.CatalogDto
import com.eduvault.utils.DriveUrlUtils
import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CatalogIntegrityTest {

    @Test
    fun `bundled catalog preserves all 4 semesters, 43 subjects, and 122 valid HTTPS resources`() {
        val candidates = listOf(
            File("src/main/assets/eduvault_catalog.json"),
            File("app/src/main/assets/eduvault_catalog.json"),
        )
        val catalogFile = candidates.first { it.exists() }
        val catalog = Gson().fromJson(catalogFile.readText(Charsets.UTF_8), CatalogDto::class.java)

        assertEquals(4, catalog.semesters.size)
        val allSubjects = catalog.semesters.flatMap { it.subjects }
        assertEquals(43, allSubjects.size)
        assertEquals(26, allSubjects.count { it.isTheory })
        assertTrue(allSubjects.any { it.code == "25MN6HS101" && !it.isTheory })

        val allResources = allSubjects.flatMap { it.resources }
        assertEquals(122, allResources.size)

        allResources.forEach { res ->
            assertTrue("Missing fileName for resource ${res.id}", res.fileName.isNotBlank())
            assertTrue("Invalid HTTPS URL for resource ${res.id}: ${res.url}", DriveUrlUtils.isValidHttpsUrl(res.url))
        }
    }
}
