package com.eduvault.data.repository

import android.content.Context
import com.eduvault.data.local.dao.AcademicDao
import com.eduvault.data.local.dao.DownloadDao
import com.eduvault.data.local.entity.DownloadEntity
import com.eduvault.domain.model.AcademicResource
import com.eduvault.domain.model.DownloadItem
import com.eduvault.domain.model.DownloadStatus
import com.eduvault.domain.model.ResourceKind
import com.eduvault.utils.DriveUrlUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

data class StorageStats(
    val downloadedCount: Int,
    val downloadedBytes: Long,
    val previewCacheBytes: Long,
)

class DownloadRepository(
    private val context: Context,
    private val downloadDao: DownloadDao,
    private val academicDao: AcademicDao,
    private val okHttpClient: OkHttpClient,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<Long, Boolean>()

    private val downloadsDir: File
        get() = File(context.filesDir, "downloads").apply { mkdirs() }

    private val previewCacheDir: File
        get() = File(context.cacheDir, "pdf_preview").apply { mkdirs() }

    fun observeDownloads(): Flow<List<DownloadItem>> =
        downloadDao.observeAllDownloads().map { list ->
            list.map {
                DownloadItem(
                    resourceId = it.resourceId,
                    subjectId = it.subjectId,
                    fileName = it.fileName,
                    subjectName = it.subjectName,
                    unitLabel = it.unitLabel,
                    remoteUrl = it.remoteUrl,
                    localPath = it.localPath,
                    mimeType = it.mimeType,
                    status = runCatching { DownloadStatus.valueOf(it.status) }
                        .getOrDefault(DownloadStatus.FAILED),
                    bytesDownloaded = it.bytesDownloaded,
                    totalBytes = it.totalBytes,
                    errorMessage = it.errorMessage,
                    updatedAt = it.updatedAt,
                )
            }
        }

    fun startDownload(resource: AcademicResource) {
        if (activeJobs.putIfAbsent(resource.id, true) != null) return

        scope.launch {
            try {
                val directUrl = DriveUrlUtils.makeDirectDownloadUrl(resource.url)
                if (directUrl == null || !DriveUrlUtils.isValidHttpsUrl(directUrl)) {
                    downloadDao.upsertDownload(
                        DownloadEntity(
                            resourceId = resource.id,
                            subjectId = resource.subjectId,
                            fileName = resource.fileName,
                            subjectName = resource.subjectName,
                            unitLabel = resource.badgeText,
                            remoteUrl = resource.url,
                            localPath = "",
                            mimeType = "application/pdf",
                            status = DownloadStatus.FAILED.name,
                            bytesDownloaded = 0L,
                            totalBytes = 0L,
                            errorMessage = "Invalid or unsupported download URL.",
                            updatedAt = System.currentTimeMillis(),
                        ),
                    )
                    return@launch
                }

                val safeName = "${resource.id}_${DriveUrlUtils.sanitizeFileName(resource.fileName, resource.kind)}"
                val targetFile = File(downloadsDir, safeName)

                downloadDao.upsertDownload(
                    DownloadEntity(
                        resourceId = resource.id,
                        subjectId = resource.subjectId,
                        fileName = resource.fileName,
                        subjectName = resource.subjectName,
                        unitLabel = resource.badgeText,
                        remoteUrl = resource.url,
                        localPath = targetFile.absolutePath,
                        mimeType = inferMime(resource.kind),
                        status = DownloadStatus.DOWNLOADING.name,
                        bytesDownloaded = 0L,
                        totalBytes = 0L,
                        errorMessage = null,
                        updatedAt = System.currentTimeMillis(),
                    ),
                )

                val result = streamToFile(directUrl, targetFile, expectPdf = resource.kind == ResourceKind.PDF) { bytes, total ->
                    downloadDao.updateProgress(
                        resourceId = resource.id,
                        status = DownloadStatus.DOWNLOADING.name,
                        bytesDownloaded = bytes,
                        totalBytes = total,
                        updatedAt = System.currentTimeMillis(),
                    )
                }

                result.onSuccess { totalSize ->
                    downloadDao.upsertDownload(
                        DownloadEntity(
                            resourceId = resource.id,
                            subjectId = resource.subjectId,
                            fileName = resource.fileName,
                            subjectName = resource.subjectName,
                            unitLabel = resource.badgeText,
                            remoteUrl = resource.url,
                            localPath = targetFile.absolutePath,
                            mimeType = inferMime(resource.kind),
                            status = DownloadStatus.COMPLETED.name,
                            bytesDownloaded = totalSize,
                            totalBytes = totalSize,
                            errorMessage = null,
                            updatedAt = System.currentTimeMillis(),
                        ),
                    )
                }.onFailure { err ->
                    targetFile.delete()
                    downloadDao.upsertDownload(
                        DownloadEntity(
                            resourceId = resource.id,
                            subjectId = resource.subjectId,
                            fileName = resource.fileName,
                            subjectName = resource.subjectName,
                            unitLabel = resource.badgeText,
                            remoteUrl = resource.url,
                            localPath = "",
                            mimeType = inferMime(resource.kind),
                            status = DownloadStatus.FAILED.name,
                            bytesDownloaded = 0L,
                            totalBytes = 0L,
                            errorMessage = err.localizedMessage ?: "Download failed",
                            updatedAt = System.currentTimeMillis(),
                        ),
                    )
                }
            } finally {
                activeJobs.remove(resource.id)
            }
        }
    }

    suspend fun retryDownload(resourceId: Long) {
        val existing = downloadDao.getDownload(resourceId) ?: return
        val resEntity = academicDao.getResourceById(resourceId) ?: return
        val subEntity = academicDao.getSubjectById(resEntity.subjectId)
        val semEntity = subEntity?.let { academicDao.getSemesterById(it.semesterId) }
        val kind = DriveUrlUtils.inferResourceKind(
            resEntity.fileName,
            resEntity.url,
            resEntity.type,
            resEntity.website,
        )
        startDownload(
            AcademicResource(
                id = resEntity.id,
                subjectId = resEntity.subjectId,
                subjectCode = subEntity?.code.orEmpty(),
                subjectName = subEntity?.name ?: existing.subjectName,
                semesterId = semEntity?.id ?: 0L,
                semesterKey = semEntity?.semesterKey.orEmpty(),
                semesterName = semEntity?.name.orEmpty(),
                unit = resEntity.unit,
                type = resEntity.type,
                fileName = resEntity.fileName,
                url = resEntity.url,
                description = resEntity.description,
                website = resEntity.website,
                sourceRegulation = resEntity.sourceRegulation,
                kind = kind,
            ),
        )
    }

    suspend fun deleteDownload(resourceId: Long) = withContext(Dispatchers.IO) {
        val existing = downloadDao.getDownload(resourceId)
        if (existing != null && existing.localPath.isNotBlank()) {
            File(existing.localPath).delete()
        }
        downloadDao.deleteDownload(resourceId)
    }

    /**
     * Resolves a PDF file for the in-app PdfRenderer viewer.
     * Uses permanent offline download if present; otherwise checks/streams to preview cache.
     */
    suspend fun resolvePdfForViewing(
        resource: AcademicResource,
        onProgress: (Int) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        // 1. Check permanent offline download first
        val downloaded = downloadDao.getDownload(resource.id)
        if (downloaded?.status == DownloadStatus.COMPLETED.name && downloaded.localPath.isNotBlank()) {
            val file = File(downloaded.localPath)
            if (file.exists() && isValidPdfHeader(file)) {
                return@withContext Result.success(file)
            }
        }

        // 2. Check cached preview
        val cachedFile = File(previewCacheDir, "res_${resource.id}.pdf")
        if (cachedFile.exists() && cachedFile.length() > 0L && isValidPdfHeader(cachedFile)) {
            return@withContext Result.success(cachedFile)
        }

        // 3. Stream from validated HTTPS direct download URL
        val directUrl = DriveUrlUtils.makeDirectDownloadUrl(resource.url)
            ?: return@withContext Result.failure(IllegalArgumentException("Invalid resource URL"))

        val result = streamToFile(directUrl, cachedFile, expectPdf = true) { bytes, total ->
            if (total > 0L) {
                onProgress(((bytes * 100L) / total).toInt().coerceIn(0, 100))
            }
        }
        result.map { cachedFile }.onFailure { cachedFile.delete() }
    }

    suspend fun getStorageStats(): StorageStats = withContext(Dispatchers.IO) {
        val dlFiles = downloadsDir.listFiles()?.toList().orEmpty()
        val cacheFiles = previewCacheDir.listFiles()?.toList().orEmpty()
        StorageStats(
            downloadedCount = dlFiles.count { it.isFile },
            downloadedBytes = dlFiles.filter { it.isFile }.sumOf { it.length() },
            previewCacheBytes = cacheFiles.filter { it.isFile }.sumOf { it.length() },
        )
    }

    suspend fun clearPreviewCache() = withContext(Dispatchers.IO) {
        previewCacheDir.listFiles()?.forEach { it.delete() }
    }

    private suspend fun streamToFile(
        url: String,
        destFile: File,
        expectPdf: Boolean,
        onBytes: suspend (Long, Long) -> Unit,
    ): Result<Long> = runCatching {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "EduVault-Android/1.0")
            .build()

        okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("HTTP ${response.code}: Unable to fetch document.")
            }
            val body = response.body ?: error("Empty response from server.")
            val contentType = response.header("Content-Type").orEmpty().lowercase()
            if (contentType.contains("text/html")) {
                error("Google Drive returned a preview/permission page instead of raw file bytes. Try opening externally.")
            }
            val totalBytes = body.contentLength()
            val tempFile = File(destFile.parentFile, "${destFile.name}.part")
            var downloaded = 0L
            var lastReported = 0L

            body.byteStream().use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (downloaded - lastReported >= 64 * 1024 || downloaded == totalBytes) {
                            lastReported = downloaded
                            onBytes(downloaded, totalBytes)
                        }
                    }
                    output.flush()
                }
            }

            if (expectPdf && !isValidPdfHeader(tempFile)) {
                tempFile.delete()
                error("File is not a renderable PDF document. Open externally instead.")
            }
            if (destFile.exists()) destFile.delete()
            if (!tempFile.renameTo(destFile)) {
                tempFile.copyTo(destFile, overwrite = true)
                tempFile.delete()
            }
            destFile.length()
        }
    }

    private fun isValidPdfHeader(file: File): Boolean {
        if (!file.exists() || file.length() < 4L) return false
        return runCatching {
            file.inputStream().use { stream ->
                val header = ByteArray(5)
                val read = stream.read(header)
                read >= 4 && String(header, 0, 4, Charsets.US_ASCII) == "%PDF"
            }
        }.getOrDefault(false)
    }

    private fun inferMime(kind: ResourceKind): String = when (kind) {
        ResourceKind.PDF -> "application/pdf"
        ResourceKind.SLIDES -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        ResourceKind.DOCUMENT -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        else -> "application/octet-stream"
    }
}
