package com.eduvault

import com.eduvault.utils.UnitNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnitNormalizerTest {

    @Test
    fun `normalizes syllabus before units`() {
        val syllabus = UnitNormalizer.normalize("Unit 0", "Syllabus", "Syllabus")
        val unit1 = UnitNormalizer.normalize("Unit 1", "", "Unit 1 - Matrices.pdf")
        assertEquals("syllabus", syllabus.key)
        assertEquals("Syllabus", syllabus.title)
        assertTrue(syllabus.sortOrder < unit1.sortOrder)
    }

    @Test
    fun `normalizes chaptered and lowercase unit strings consistently`() {
        val ch1 = UnitNormalizer.normalize("Unit-1(CH-1)", "Notes", "CH-1")
        val lowerU4 = UnitNormalizer.normalize("unit 4", "Notes", "Notes")
        val roman = UnitNormalizer.normalize("Unit V", "", "Unit V_Protection.pdf")

        assertEquals("unit_1", ch1.key)
        assertEquals("Unit 1", ch1.title)
        assertEquals("unit_4", lowerU4.key)
        assertEquals("Unit 4", lowerU4.title)
        assertEquals("unit_5", roman.key)
        assertEquals("Unit 5", roman.title)
    }

    @Test
    fun `normalizes all units and textbooks`() {
        val allUnits = UnitNormalizer.normalize("ALL UNITS", "All Units", "EDC_notespdf")
        val book = UnitNormalizer.normalize("", "Book", "Let us C - Yashwant Kanetkar.pdf")

        assertEquals("all_units", allUnits.key)
        assertEquals("books", book.key)
        assertEquals("Textbooks & References", book.title)
    }
}
