package com.eduvault.utils

import com.eduvault.domain.model.ResourceKind
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object DriveUrlUtils {

    private val driveIdPatterns = listOf(
        Regex("""/file/d/([A-Za-z0-9_-]+)"""),
        Regex("""[?&]id=([A-Za-z0-9_-]+)"""),
    )

    fun isValidHttpsUrl(url: String): Boolean {
        val trimmed = url.trim()
        return trimmed.startsWith("https://", ignoreCase = true)
    }

    fun isDriveUrl(url: String): Boolean {
        return url.contains("drive.google.com", ignoreCase = true) ||
            url.contains("drive.usercontent.google.com", ignoreCase = true)
    }

    fun extractDriveId(url: String): String? {
        if (url.isBlank()) return null
        for (pattern in driveIdPatterns) {
            val match = pattern.find(url)
            if (match != null && match.groupValues.size > 1) {
                return match.groupValues[1]
            }
        }
        return null
    }

    /**
     * Converts a Google Drive view/share URL into a direct binary download URL.
     * Falls back to the validated HTTPS URL if it is not a Drive link.
     */
    fun makeDirectDownloadUrl(url: String): String? {
        val trimmed = url.trim()
        if (!isValidHttpsUrl(trimmed)) return null
        val driveId = extractDriveId(trimmed)
        return if (driveId != null) {
            "https://drive.usercontent.google.com/download?id=$driveId&export=download&confirm=t"
        } else {
            trimmed
        }
    }

    fun makeDrivePreviewUrl(url: String): String {
        val driveId = extractDriveId(url) ?: return url
        return "https://drive.google.com/file/d/$driveId/view"
    }

    fun inferResourceKind(fileName: String, url: String, type: String, website: String): ResourceKind {
        val lowerName = fileName.lowercase(Locale.ROOT)
        val lowerType = type.lowercase(Locale.ROOT)
        return when {
            website.isNotBlank() || (!isDriveUrl(url) && !lowerName.endsWith(".pdf")) -> ResourceKind.WEB_LINK
            lowerName.endsWith(".ppt") || lowerName.endsWith(".pptx") -> ResourceKind.SLIDES
            lowerName.endsWith(".doc") || lowerName.endsWith(".docx") -> ResourceKind.DOCUMENT
            lowerName.endsWith(".pdf") -> ResourceKind.PDF
            isDriveUrl(url) && (lowerType.contains("syllabus") || lowerType.contains("notes") ||
                lowerType.contains("book") || lowerType.contains("textbook") ||
                lowerType.contains("grammar") || lowerType.contains("mid") ||
                lowerType.contains("all units") || lowerType.contains("full set") ||
                lowerType.isBlank()) -> ResourceKind.PDF
            else -> ResourceKind.OTHER
        }
    }

    fun sanitizeFileName(fileName: String, kind: ResourceKind): String {
        val cleaned = fileName.trim()
            .replace(Regex("""[\\/:*?"<>|]"""), "_")
            .replace(Regex("""\s+"""), " ")
            .ifEmpty { "eduvault_resource" }
        val hasKnownExt = cleaned.contains('.') &&
            cleaned.substringAfterLast('.').lowercase(Locale.ROOT) in setOf("pdf", "ppt", "pptx", "doc", "docx")
        return if (hasKnownExt) {
            cleaned
        } else {
            when (kind) {
                ResourceKind.PDF -> "$cleaned.pdf"
                ResourceKind.SLIDES -> "$cleaned.pptx"
                ResourceKind.DOCUMENT -> "$cleaned.docx"
                else -> "$cleaned.pdf"
            }
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
            .coerceIn(0, units.lastIndex)
        val value = bytes / Math.pow(1024.0, digitGroups.toDouble())
        return "${DecimalFormat("#,##0.#").format(value)} ${units[digitGroups]}"
    }

    fun formatRelativeTime(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        val diff = (nowMs - timestampMs).coerceAtLeast(0L)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(diff)
        val hours = TimeUnit.MILLISECONDS.toHours(diff)
        val days = TimeUnit.MILLISECONDS.toDays(diff)
        return when {
            minutes < 1 -> "Just now"
            minutes < 60 -> "${minutes}m ago"
            hours < 24 -> "${hours}h ago"
            days < 7 -> "${days}d ago"
            else -> SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(timestampMs))
        }
    }

    fun formatDateTime(timestampMs: Long): String {
        return SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(timestampMs))
    }
}
