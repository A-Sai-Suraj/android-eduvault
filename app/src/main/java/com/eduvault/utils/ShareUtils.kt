package com.eduvault.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.eduvault.domain.model.AcademicResource
import java.io.File

object ShareUtils {

    fun shareResource(context: Context, resource: AcademicResource) {
        val localFile = resource.localFilePath?.let(::File)?.takeIf { it.exists() }
        if (localFile != null && localFile.name.endsWith(".pdf", ignoreCase = true)) {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                localFile,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    "${resource.fileName} — ${resource.subjectName}",
                )
                putExtra(
                    Intent.EXTRA_TEXT,
                    buildShareText(resource),
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share ${resource.fileName}"))
        } else {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    "${resource.fileName} — ${resource.subjectName}",
                )
                putExtra(Intent.EXTRA_TEXT, buildShareText(resource))
            }
            context.startActivity(Intent.createChooser(intent, "Share Resource"))
        }
    }

    fun openExternally(context: Context, url: String, localFile: File? = null) {
        if (localFile != null && localFile.exists()) {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                localFile,
            )
            val mime = when (localFile.extension.lowercase()) {
                "pdf" -> "application/pdf"
                "ppt", "pptx" -> "application/vnd.ms-powerpoint"
                "doc", "docx" -> "application/msword"
                else -> "*/*"
            }
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            runCatching {
                context.startActivity(Intent.createChooser(intent, "Open with"))
            }.onFailure {
                openUrlInBrowser(context, url)
            }
        } else {
            openUrlInBrowser(context, url)
        }
    }

    fun openUrlInBrowser(context: Context, url: String) {
        if (!DriveUrlUtils.isValidHttpsUrl(url)) return
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        runCatching {
            context.startActivity(intent)
        }
    }

    private fun buildShareText(resource: AcademicResource): String {
        return buildString {
            appendLine("📚 ${resource.fileName}")
            if (resource.subjectName.isNotBlank()) {
                appendLine("Subject: ${resource.subjectName} (${resource.subjectCode})")
            }
            if (resource.badgeText.isNotBlank()) {
                appendLine("Category: ${resource.badgeText}")
            }
            if (resource.url.isNotBlank()) {
                appendLine("Link: ${resource.url}")
            }
            append("Shared via EduVault · R25 CSE VNR VJIET")
        }
    }
}
