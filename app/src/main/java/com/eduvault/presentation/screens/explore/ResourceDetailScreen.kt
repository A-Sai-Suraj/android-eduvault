package com.eduvault.presentation.screens.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eduvault.domain.model.AcademicResource
import com.eduvault.domain.model.DownloadStatus
import com.eduvault.domain.model.ResourceKind
import com.eduvault.presentation.components.EduVaultCard
import com.eduvault.presentation.components.PillBadge
import com.eduvault.presentation.components.StudiedTogglePill
import com.eduvault.presentation.theme.LocalEduVaultColors
import com.eduvault.utils.DriveUrlUtils
import com.eduvault.utils.ShareUtils
import com.eduvault.viewmodel.ExploreViewModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ResourceDetailScreen(
    resourceId: Long,
    viewModel: ExploreViewModel,
    onBack: () -> Unit,
    onOpenPdfViewer: (Long) -> Unit,
) {
    val resourceFlow = remember(resourceId) { viewModel.observeResource(resourceId) }
    val resource by resourceFlow.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val extColors = LocalEduVaultColors.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Resource Details", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                actions = {
                    resource?.let { res ->
                        IconButton(onClick = { viewModel.toggleResourceBookmark(res) }) {
                            Icon(
                                imageVector = if (res.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "Bookmark",
                                tint = if (res.isBookmarked) extColors.bookmark else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { ShareUtils.shareResource(context, res) }) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "Share",
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        val res = resource
        if (res == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
            ) {
                Text("Loading resource…", style = MaterialTheme.typography.bodyMedium)
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                EduVaultCard {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PillBadge(text = res.kind.label)
                        PillBadge(text = res.badgeText)
                        if (res.isR22) {
                            PillBadge(
                                text = "R22 Source Material",
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        } else {
                            PillBadge(
                                text = res.sourceRegulation,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = res.fileName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${res.subjectName} (${res.subjectCode}) · ${res.semesterName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extColors.mutedText,
                    )

                    if (res.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = res.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    if (res.isR22) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.tertiaryContainer)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Labelled R22 source material — verify alignment with R25 syllabus.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    StudiedTogglePill(
                        isCompleted = res.isCompleted,
                        onClick = { viewModel.toggleCompleted(res) },
                    )
                }
            }

            // Primary Actions
            item {
                EduVaultCard {
                    Text(
                        text = "Actions",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    if (res.kind == ResourceKind.PDF) {
                        Button(
                            onClick = {
                                viewModel.recordResourceOpened(res)
                                onOpenPdfViewer(res.id)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (res.downloadStatus == DownloadStatus.COMPLETED) {
                                    "Open Offline PDF Viewer"
                                } else {
                                    "Open Integrated PDF Viewer"
                                },
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    if (res.kind != ResourceKind.WEB_LINK) {
                        when (res.downloadStatus) {
                            DownloadStatus.DOWNLOADING -> {
                                LinearProgressIndicator(
                                    progress = { res.downloadProgress / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape),
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Downloading… ${res.downloadProgress}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extColors.mutedText,
                                )
                            }

                            DownloadStatus.COMPLETED -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            ShareUtils.openExternally(
                                                context,
                                                res.url,
                                                res.localFilePath?.let(::File),
                                            )
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.OpenInBrowser,
                                            contentDescription = null,
                                            modifier = Modifier.size(17.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Open External")
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.deleteDownload(res.id) },
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete download",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Saved offline · ${DriveUrlUtils.formatBytes(res.fileSizeBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extColors.success,
                                )
                            }

                            else -> {
                                OutlinedButton(
                                    onClick = { viewModel.downloadResource(res) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (res.downloadStatus == DownloadStatus.FAILED) {
                                            "Retry Offline Download"
                                        } else {
                                            "Download for Offline Access"
                                        },
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    OutlinedButton(
                        onClick = {
                            viewModel.recordResourceOpened(res)
                            ShareUtils.openUrlInBrowser(context, res.url)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.OpenInBrowser,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (res.website.isNotBlank()) {
                                "Open on ${res.website}"
                            } else {
                                "Open Original Link in Browser"
                            },
                        )
                    }
                }
            }

            // Metadata Card
            item {
                EduVaultCard {
                    Text(
                        text = "Metadata",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    MetadataRow("Unit Section", res.normalizedUnitTitle)
                    MetadataRow("Original Unit", res.unit.ifBlank { "—" })
                    MetadataRow("Type", res.type.ifBlank { res.kind.label })
                    MetadataRow("Regulation", res.sourceRegulation)
                    if (res.totalPages > 0) {
                        MetadataRow("Reading Progress", "Page ${res.lastPage + 1} of ${res.totalPages}")
                    }
                    MetadataRow("Source URL", res.url)
                }
            }
        }
    }
}

@Composable
private fun MetadataRow(label: String, value: String) {
    val extColors = LocalEduVaultColors.current
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = extColors.mutedText,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
