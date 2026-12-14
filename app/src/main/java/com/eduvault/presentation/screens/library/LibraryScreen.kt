package com.eduvault.presentation.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DownloadDone
import androidx.compose.material.icons.outlined.Downloading
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eduvault.domain.model.AcademicResource
import com.eduvault.domain.model.BookmarkType
import com.eduvault.domain.model.DownloadStatus
import com.eduvault.domain.model.LibraryTab
import com.eduvault.presentation.components.EduVaultCard
import com.eduvault.presentation.components.EmptyStateView
import com.eduvault.presentation.components.PillBadge
import com.eduvault.presentation.components.SectionHeader
import com.eduvault.presentation.theme.LocalEduVaultColors
import com.eduvault.utils.DriveUrlUtils
import com.eduvault.viewmodel.BookmarkSort
import com.eduvault.viewmodel.LibraryViewModel

@Composable
fun LibraryScreen(
    initialTab: LibraryTab,
    viewModel: LibraryViewModel,
    onOpenSubject: (Long) -> Unit,
    onOpenUnit: (Long, String) -> Unit,
    onOpenResource: (AcademicResource) -> Unit,
    onOpenResourceById: (Long) -> Unit,
) {
    LaunchedEffect(initialTab) {
        viewModel.selectTab(initialTab)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val extColors = LocalEduVaultColors.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Library",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Saved bookmarks, offline downloads & reading history",
                    style = MaterialTheme.typography.bodySmall,
                    color = extColors.mutedText,
                )
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                LibraryTab.entries.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = state.selectedTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = LibraryTab.entries.size,
                        ),
                    ) {
                        Text(tab.label)
                    }
                }
            }
        }

        when (state.selectedTab) {
            LibraryTab.BOOKMARKS -> {
                item {
                    OutlinedTextField(
                        value = state.bookmarkQuery,
                        onValueChange = viewModel::onBookmarkQueryChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search bookmarks…") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.bookmarkQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.onBookmarkQueryChange("") }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Clear")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = extColors.border,
                        ),
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = state.bookmarkFilter == null,
                                onClick = { viewModel.setBookmarkFilter(null) },
                                label = { Text("All") },
                            )
                        }
                        items(BookmarkType.entries) { type ->
                            FilterChip(
                                selected = state.bookmarkFilter == type,
                                onClick = { viewModel.setBookmarkFilter(type) },
                                label = {
                                    Text(
                                        when (type) {
                                            BookmarkType.RESOURCE -> "Resources"
                                            BookmarkType.SUBJECT -> "Subjects"
                                            BookmarkType.UNIT -> "Units"
                                        },
                                    )
                                },
                            )
                        }
                        items(BookmarkSort.entries) { sort ->
                            FilterChip(
                                selected = state.bookmarkSort == sort,
                                onClick = { viewModel.setBookmarkSort(sort) },
                                label = { Text(sort.label) },
                            )
                        }
                    }
                }

                if (state.bookmarks.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Outlined.BookmarkBorder,
                            title = "No bookmarks yet",
                            subtitle = "Tap the bookmark icon on any subject, unit, or PDF to save it here for instant access.",
                        )
                    }
                } else {
                    items(state.bookmarks, key = { it.id }) { bm ->
                        EduVaultCard(
                            onClick = {
                                when (bm.type) {
                                    BookmarkType.RESOURCE -> {
                                        val res = state.allResources.firstOrNull { it.id == bm.resourceId }
                                        if (res != null) onOpenResource(res) else onOpenResourceById(bm.resourceId)
                                    }
                                    BookmarkType.SUBJECT -> onOpenSubject(bm.subjectId)
                                    BookmarkType.UNIT -> onOpenUnit(bm.subjectId, bm.unitKey)
                                }
                            },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Bookmark,
                                    contentDescription = null,
                                    tint = extColors.bookmark,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    PillBadge(
                                        text = bm.type.name.lowercase().replaceFirstChar { it.uppercase() },
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = bm.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = bm.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extColors.mutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(onClick = { viewModel.removeBookmark(bm.id) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Remove bookmark",
                                        tint = extColors.mutedText,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            LibraryTab.DOWNLOADS -> {
                item {
                    SectionHeader(
                        title = "Downloads (${state.downloads.size})",
                        subtitle = "Offline storage used: ${DriveUrlUtils.formatBytes(state.totalDownloadedBytes)}",
                    )
                }

                if (state.downloads.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Outlined.DownloadDone,
                            title = "No offline downloads",
                            subtitle = "Save PDFs from any subject or unit to read them completely offline on campus or transit.",
                        )
                    }
                } else {
                    items(state.downloads, key = { it.resourceId }) { dl ->
                        EduVaultCard(
                            onClick = {
                                if (dl.status == DownloadStatus.COMPLETED) {
                                    val res = state.allResources.firstOrNull { it.id == dl.resourceId }
                                    if (res != null) onOpenResource(res) else onOpenResourceById(dl.resourceId)
                                }
                            },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val icon = when (dl.status) {
                                    DownloadStatus.COMPLETED -> Icons.Outlined.DownloadDone
                                    DownloadStatus.FAILED -> Icons.Outlined.ErrorOutline
                                    else -> Icons.Outlined.Downloading
                                }
                                val tint = when (dl.status) {
                                    DownloadStatus.COMPLETED -> extColors.success
                                    DownloadStatus.FAILED -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.primary
                                }
                                Icon(
                                    imageVector = icon,
                                    contentDescription = dl.status.name,
                                    tint = tint,
                                    modifier = Modifier.size(22.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = dl.fileName,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${dl.subjectName} · ${dl.unitLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extColors.mutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    when (dl.status) {
                                        DownloadStatus.COMPLETED -> Text(
                                            text = "Offline ready · ${DriveUrlUtils.formatBytes(dl.totalBytes)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extColors.success,
                                        )
                                        DownloadStatus.DOWNLOADING -> {
                                            LinearProgressIndicator(
                                                progress = { dl.progressPercent / 100f },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(4.dp)
                                                    .clip(CircleShape),
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "Downloading ${dl.progressPercent}% (${DriveUrlUtils.formatBytes(dl.bytesDownloaded)})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = extColors.mutedText,
                                            )
                                        }
                                        DownloadStatus.FAILED -> Text(
                                            text = dl.errorMessage ?: "Download failed",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                        DownloadStatus.PENDING -> Text(
                                            text = "Queued…",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extColors.mutedText,
                                        )
                                    }
                                }
                                if (dl.status == DownloadStatus.FAILED) {
                                    IconButton(onClick = { viewModel.retryDownload(dl.resourceId) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Refresh,
                                            contentDescription = "Retry download",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                IconButton(onClick = { viewModel.deleteDownload(dl.resourceId) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete download",
                                        tint = extColors.mutedText,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            LibraryTab.ACTIVITY -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SectionHeader(
                            title = "Recent Activity",
                            subtitle = "Jump right back to where you left off",
                            modifier = Modifier.weight(1f),
                        )
                        if (state.recentActivity.isNotEmpty()) {
                            TextButton(onClick = viewModel::clearRecentActivity) {
                                Text("Clear")
                            }
                        }
                    }
                }

                if (state.recentActivity.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Outlined.History,
                            title = "No recent activity",
                            subtitle = "PDFs and study materials you open will appear here with reading progress.",
                        )
                    }
                } else {
                    items(state.recentActivity, key = { it.resourceId }) { item ->
                        EduVaultCard(
                            onClick = {
                                val res = state.allResources.firstOrNull { it.id == item.resourceId }
                                if (res != null) onOpenResource(res) else onOpenResourceById(item.resourceId)
                            },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = item.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extColors.mutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (item.totalPages > 0) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        PillBadge(text = "Page ${item.lastPage + 1} of ${item.totalPages}")
                                    }
                                }
                                Text(
                                    text = DriveUrlUtils.formatRelativeTime(item.openedAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extColors.mutedText,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
