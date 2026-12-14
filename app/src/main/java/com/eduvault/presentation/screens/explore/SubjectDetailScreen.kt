package com.eduvault.presentation.screens.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eduvault.presentation.components.EduVaultCard
import com.eduvault.presentation.components.EmptyStateView
import com.eduvault.presentation.components.PillBadge
import com.eduvault.presentation.components.SectionHeader
import com.eduvault.presentation.theme.LocalEduVaultColors
import com.eduvault.utils.DriveUrlUtils
import com.eduvault.viewmodel.ExploreViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectDetailScreen(
    subjectId: Long,
    viewModel: ExploreViewModel,
    onBack: () -> Unit,
    onUnitClick: (Long, String) -> Unit,
    onCreateSubjectNote: (Long, Long) -> Unit,
    onOpenNote: (Long) -> Unit,
) {
    val subjectFlow = remember(subjectId) { viewModel.observeSubject(subjectId) }
    val unitsFlow = remember(subjectId) { viewModel.observeUnitsForSubject(subjectId) }
    val notesFlow = remember(subjectId) { viewModel.observeNotesForSubject(subjectId) }

    val subject by subjectFlow.collectAsStateWithLifecycle()
    val units by unitsFlow.collectAsStateWithLifecycle()
    val notes by notesFlow.collectAsStateWithLifecycle()
    val extColors = LocalEduVaultColors.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = subject?.code ?: "Subject",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                actions = {
                    subject?.let { sub ->
                        IconButton(onClick = { viewModel.toggleSubjectBookmark(sub) }) {
                            Icon(
                                imageVector = if (sub.isBookmarked) {
                                    Icons.Filled.Bookmark
                                } else {
                                    Icons.Outlined.BookmarkBorder
                                },
                                contentDescription = "Bookmark subject",
                                tint = if (sub.isBookmarked) extColors.bookmark else MaterialTheme.colorScheme.onSurfaceVariant,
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            subject?.let { sub ->
                item {
                    EduVaultCard {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PillBadge(text = sub.semesterName)
                            PillBadge(
                                text = if (sub.isTheory) "Theory" else "Lab / Practical",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = sub.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${units.size} unit sections · ${sub.resourceCount} resources · ${sub.completedResourceCount} studied",
                            style = MaterialTheme.typography.bodySmall,
                            color = extColors.mutedText,
                        )
                        if (sub.mappingNote.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.tertiaryContainer)
                                    .padding(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = sub.mappingNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { onCreateSubjectNote(sub.semesterId, sub.id) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EditNote,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "Create Note for ${sub.code}")
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = "Units & Study Sections",
                    subtitle = "Tap a unit to open, download, bookmark, or share resources",
                )
            }

            if (units.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Outlined.Inbox,
                        title = "No resources uploaded yet",
                        subtitle = "This R25 course does not have uploaded PDFs in the repository yet. You can still attach your own personal notes above.",
                    )
                }
            } else {
                items(units, key = { it.key }) { unit ->
                    EduVaultCard(onClick = { onUnitClick(unit.subjectId, unit.key) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FolderOpen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = unit.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${unit.resources.size} file(s) · ${unit.completedCount} studied",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extColors.mutedText,
                                )
                            }
                            IconButton(onClick = { viewModel.toggleUnitBookmark(unit) }) {
                                Icon(
                                    imageVector = if (unit.isBookmarked) {
                                        Icons.Filled.Bookmark
                                    } else {
                                        Icons.Outlined.BookmarkBorder
                                    },
                                    contentDescription = "Bookmark unit",
                                    tint = if (unit.isBookmarked) extColors.bookmark else extColors.mutedText,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = null,
                                tint = extColors.mutedText,
                            )
                        }
                    }
                }
            }

            if (notes.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Subject Notes (${notes.size})",
                        subtitle = "Your local notes linked to this course",
                    )
                }
                items(notes, key = { it.id }) { note ->
                    EduVaultCard(onClick = { onOpenNote(note.id) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = note.title,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = DriveUrlUtils.formatRelativeTime(note.updatedAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = extColors.mutedText,
                            )
                        }
                        if (!note.unitTitle.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            PillBadge(text = note.unitTitle)
                        }
                        if (note.content.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = note.content,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
