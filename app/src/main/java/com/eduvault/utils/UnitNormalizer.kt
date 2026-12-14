package com.eduvault.utils

import java.util.Locale

data class NormalizedUnit(
    val key: String,
    val title: String,
    val sortOrder: Int,
)

/**
 * Maps inconsistent raw unit/type strings from the source database (e.g. "Unit 1",
 * "Unit-1(CH-1)", "unit 4", "ALL UNITS", "Unit 0" + "Syllabus") into clean,
 * consistently ordered Unit groups while keeping original resource metadata intact.
 */
object UnitNormalizer {

    fun normalize(rawUnit: String, rawType: String, fileName: String): NormalizedUnit {
        val u = rawUnit.trim()
        val t = rawType.trim()
        val f = fileName.trim()
        val combined = "$u $t $f".lowercase(Locale.ROOT)

        if ("syllabus" in combined) {
            return NormalizedUnit(key = "syllabus", title = "Syllabus", sortOrder = 0)
        }
        if ("mid 1" in combined || "mid-1" in combined || "mid1" in combined) {
            return NormalizedUnit(key = "mid_1", title = "Mid 1 & Part A", sortOrder = 10)
        }
        if ("mid 2" in combined || "mid-2" in combined || "mid2" in combined) {
            return NormalizedUnit(key = "mid_2", title = "Mid 2 & Part B", sortOrder = 11)
        }
        if ("all units" in combined || "full set" in combined || "unit 1-5" in combined || "1-5" in combined) {
            return NormalizedUnit(key = "all_units", title = "All Units & Full Sets", sortOrder = 8)
        }
        if ("units 3, 4, 5" in combined || "unit 3-5" in combined) {
            return NormalizedUnit(key = "units_3_5", title = "Units 3 – 5 Combined", sortOrder = 6)
        }

        val unitRegex = Regex("""unit[\s\-_]*(?:([1-5])|\b(i{1,3}|iv|v)\b)""", RegexOption.IGNORE_CASE)
        val match = unitRegex.find(u) ?: unitRegex.find(f)
        if (match != null) {
            val digit = match.groupValues[1].ifEmpty {
                when (match.groupValues[2].lowercase(Locale.ROOT)) {
                    "i" -> "1"
                    "ii" -> "2"
                    "iii" -> "3"
                    "iv" -> "4"
                    "v" -> "5"
                    else -> ""
                }
            }
            if (digit.isNotEmpty()) {
                val num = digit.toInt()
                return NormalizedUnit(
                    key = "unit_$num",
                    title = "Unit $num",
                    sortOrder = num,
                )
            }
        }

        if ("5th unit" in combined) {
            return NormalizedUnit(key = "unit_5", title = "Unit 5", sortOrder = 5)
        }

        if ("book" in t.lowercase(Locale.ROOT) || "textbook" in combined || "reference" in u.lowercase(Locale.ROOT)) {
            return NormalizedUnit(key = "books", title = "Textbooks & References", sortOrder = 12)
        }
        if ("grammar" in t.lowercase(Locale.ROOT)) {
            return NormalizedUnit(key = "grammar", title = "Grammar & Skills", sortOrder = 13)
        }
        if ("topic" in t.lowercase(Locale.ROOT) || "tutorial" in t.lowercase(Locale.ROOT)) {
            return NormalizedUnit(key = "topics", title = "Topics & Tutorials", sortOrder = 14)
        }

        return NormalizedUnit(key = "general", title = "Course Materials", sortOrder = 15)
    }
}
