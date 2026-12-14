package com.eduvault.presentation.screens.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eduvault.domain.model.AcademicResource
import com.eduvault.domain.model.SearchCategory
import com.eduvault.presentation.components.EduVaultCard
import com.eduvault.presentation.components.EmptyStateView
import com.eduvault.presentation.components.PillBadge
import com.eduvault.presentation.components.ResourceCard
import com.eduvault.presentation.components.SectionHeader
import com.eduvault.presentation.theme.LocalEduVaultColors
import com.eduvault.utils.ShareUtils
import com.eduvault.viewmodel.SearchViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onOpenSemester: (Long) -> Unit,
    onOpenSubject: (Long) -> Unit,
    onOpenUnit: (Long, String) -> Unit,
    onOpenResource: (AcademicResource) -> Unit,
    onResourceDetails: (Long) -> Unit,
    onOpenNote: (Long) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val extColors = LocalEduVaultColors.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Global Search",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Search across semesters, subjects, units, PDFs & your notes",
                    style = MaterialTheme.typography.bodySmall,
                    color = extColors.mutedText,
                )
            }
        }

        item {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text("Try \"Matrices\", \"25PC1CS205\", \"Syllabus\", or a note…")
                },
                leadingIcon = {
                    Icon(Icons.Outlined.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = viewModel::clearQuery) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        viewModel.submitSearch()
                        focusManager.clearFocus()
                    },
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = extColors.border,
                ),
            )
        }

        // Semester Scope Filter
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = state.selectedSemesterId == null,
                        onClick = { viewModel.selectSemester(null) },
                        label = { Text("All Semesters") },
                    )
                }
                items(state.semesters, key = { it.id }) { sem ->
                    FilterChip(
                        selected = state.selectedSemesterId == sem.id,
                        onClick = { viewModel.selectSemester(sem.id) },
                        label = { Text(sem.name) },
                    )
                }
            }
        }

        // Category Filters when searching
        if (state.query.isNotBlank()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SearchCategory.entries) { cat ->
                        val countSuffix = when (cat) {
                            SearchCategory.ALL -> " (${state.results.totalCount})"
                            SearchCategory.SUBJECTS -> " (${state.results.subjects.size})"
                            SearchCategory.UNITS -> " (${state.results.units.size})"
                            SearchCategory.RESOURCES -> " (${state.results.resources.size})"
                            SearchCategory.NOTES -> " (${state.results.notes.size})"
                        }
                        FilterChip(
                            selected = state.selectedCategory == cat,
                            onClick = { viewModel.selectCategory(cat) },
                            label = { Text("${cat.label}$countSuffix") },
                        )
                    }
                }
            }
        }

        // Empty query -> Recent searches + Suggestions
        if (state.query.isBlank()) {
            if (state.recentSearches.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader(
                            title = "Recent Searches",
                            actionLabel = "Clear all",
                            onActionClick = viewModel::clearHistory,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            state.recentSearches.forEach { term ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, extColors.border),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clickable { viewModel.submitSearch(term) }
                                            .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.History,
                                            contentDescription = null,
                                            tint = extColors.mutedText,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = term,
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                        IconButton(
                                            onClick = { viewModel.removeHistoryItem(term) },
                                            modifier = Modifier.size(24.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "Remove",
                                                modifier = Modifier.size(14.dp),
                                                tint = extColors.mutedText,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(
                        title = "Popular Topics",
                        subtitle = "Tap any keyword to search instantly",
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        state.suggestions.forEach { chip ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.submitSearch(chip) },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = chip,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                }
            }
        } else {
            val res = state.results
            val showAll = state.selectedCategory == SearchCategory.ALL

            val hasVisibleResults = when (state.selectedCategory) {
                SearchCategory.ALL -> res.totalCount > 0
                SearchCategory.SUBJECTS -> res.subjects.isNotEmpty()
                SearchCategory.UNITS -> res.units.isNotEmpty()
                SearchCategory.RESOURCES -> res.resources.isNotEmpty()
                SearchCategory.NOTES -> res.notes.isNotEmpty()
            }

            if (!hasVisibleResults) {
                item {
                    EmptyStateView(
                        icon = Icons.Outlined.SearchOff,
                        title = "No matches for \"${state.query}\"",
                        subtitle = "Try a shorter keyword, subject code, or switch semester scope.",
                        actionLabel = "Clear search",
                        onActionClick = viewModel::clearQuery,
                    )
                }
            } else {
                // Semesters
                if (showAll && res.semesters.isNotEmpty()) {
                    item { SectionHeader(title = "Semesters (${res.semesters.size})") }
                    items(res.semesters, key = { "sem_${it.id}" }) { sem ->
                        EduVaultCard(onClick = {
                            viewModel.submitSearch()
                            onOpenSemester(sem.id)
                        }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.School,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(sem.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${sem.subjectCount} subjects · ${sem.resourceCount} resources",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extColors.mutedText,
                                    )
                                }
                            }
                        }
                    }
                }

                // Subjects
                if ((showAll || state.selectedCategory == SearchCategory.SUBJECTS) && res.subjects.isNotEmpty()) {
                    item { SectionHeader(title = "Subjects (${res.subjects.size})") }
                    items(res.subjects, key = { "sub_${it.id}" }) { subject ->
                        EduVaultCard(onClick = {
                            viewModel.submitSearch()
                            onOpenSubject(subject.id)
                        }) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PillBadge(text = subject.code, monospace = true)
                                PillBadge(
                                    text = subject.semesterName,
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(subject.name, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                "${subject.resourceCount} resources",
                                style = MaterialTheme.typography.bodySmall,
                                color = extColors.mutedText,
                            )
                        }
                    }
                }

                // Units
                if ((showAll || state.selectedCategory == SearchCategory.UNITS) && res.units.isNotEmpty()) {
                    item { SectionHeader(title = "Units (${res.units.size})") }
                    items(res.units, key = { "unit_${it.subjectId}_${it.key}" }) { unit ->
                        EduVaultCard(onClick = {
                            viewModel.submitSearch()
                            onOpenUnit(unit.subjectId, unit.key)
                        }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.FolderOpen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${unit.title} — ${unit.subjectName}",
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${unit.semesterName} · ${unit.resources.size} file(s)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extColors.mutedText,
                                    )
                                }
                            }
                        }
                    }
                }

                // Resources
                if ((showAll || state.selectedCategory == SearchCategory.RESOURCES) && res.resources.isNotEmpty()) {
                    item { SectionHeader(title = "Resources & PDFs (${res.resources.size})") }
                    items(res.resources, key = { "res_${it.id}" }) { resource ->
                        ResourceCard(
                            resource = resource,
                            showSubjectSubtitle = true,
                            onOpenClick = {
                                viewModel.submitSearch()
                                viewModel.recordResourceOpened(resource)
                                onOpenResource(resource)
                            },
                            onDetailsClick = {
                                viewModel.submitSearch()
                                onResourceDetails(resource.id)
                            },
                            onDownloadClick = { viewModel.downloadResource(resource) },
                            onBookmarkClick = { viewModel.toggleResourceBookmark(resource) },
                            onShareClick = { ShareUtils.shareResource(context, resource) },
                        )
                    }
                }

                // Personal Notes
                if ((showAll || state.selectedCategory == SearchCategory.NOTES) && res.notes.isNotEmpty()) {
                    item { SectionHeader(title = "My Notes (${res.notes.size})") }
                    items(res.notes, key = { "note_${it.id}" }) { note ->
                        EduVaultCard(onClick = {
                            viewModel.submitSearch()
                            onOpenNote(note.id)
                        }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.StickyNote2,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = note.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (note.content.isNotBlank()) {
                                        Text(
                                            text = note.content,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = extColors.mutedText,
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
        }
    }
}
