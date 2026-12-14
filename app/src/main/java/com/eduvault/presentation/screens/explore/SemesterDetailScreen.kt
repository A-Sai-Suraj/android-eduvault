package com.eduvault.presentation.screens.explore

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eduvault.presentation.components.EduVaultCard
import com.eduvault.presentation.components.EmptyStateView
import com.eduvault.presentation.components.PillBadge
import com.eduvault.presentation.theme.LocalEduVaultColors
import com.eduvault.viewmodel.ExploreViewModel
import com.eduvault.viewmodel.SubjectFilter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SemesterDetailScreen(
    semesterId: Long,
    viewModel: ExploreViewModel,
    onBack: () -> Unit,
    onSubjectClick: (Long) -> Unit,
) {
    val semesterFlow = remember(semesterId) { viewModel.observeSemester(semesterId) }
    val subjectsFlow = remember(semesterId) { viewModel.observeSubjectsForSemester(semesterId) }
    val semester by semesterFlow.collectAsStateWithLifecycle()
    val subjects by subjectsFlow.collectAsStateWithLifecycle()
    val filter by viewModel.subjectFilter.collectAsStateWithLifecycle()
    val extColors = LocalEduVaultColors.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = semester?.name ?: "Semester",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "${subjects.size} courses shown",
                            style = MaterialTheme.typography.bodySmall,
                            color = extColors.mutedText,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                        )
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SubjectFilter.entries) { item ->
                        FilterChip(
                            selected = filter == item,
                            onClick = { viewModel.setSubjectFilter(item) },
                            label = { Text(item.label) },
                        )
                    }
                }
            }

            if (subjects.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Outlined.School,
                        title = "No matching subjects",
                        subtitle = "Try switching the subject filter above.",
                    )
                }
            } else {
                items(subjects, key = { it.id }) { subject ->
                    val progress = if (subject.resourceCount > 0) {
                        subject.completedResourceCount.toFloat() / subject.resourceCount.toFloat()
                    } else {
                        0f
                    }
                    EduVaultCard(onClick = { onSubjectClick(subject.id) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    PillBadge(text = subject.code, monospace = true)
                                    PillBadge(
                                        text = if (subject.isTheory) "Theory" else "Lab / Practical",
                                        containerColor = if (subject.isTheory) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        contentColor = if (subject.isTheory) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = subject.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = buildString {
                                        append("${subject.resourceCount} resources")
                                        if (subject.noteCount > 0) {
                                            append(" · ${subject.noteCount} notes")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extColors.mutedText,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            IconButton(onClick = { viewModel.toggleSubjectBookmark(subject) }) {
                                Icon(
                                    imageVector = if (subject.isBookmarked) {
                                        Icons.Filled.Bookmark
                                    } else {
                                        Icons.Outlined.BookmarkBorder
                                    },
                                    contentDescription = "Bookmark subject",
                                    tint = if (subject.isBookmarked) extColors.bookmark else extColors.mutedText,
                                )
                            }
                        }
                        if (subject.resourceCount > 0) {
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(CircleShape),
                            )
                        }
                    }
                }
            }
        }
    }
}
