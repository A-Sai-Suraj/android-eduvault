package com.eduvault.presentation.screens.explore

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FolderOff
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eduvault.domain.model.AcademicResource
import com.eduvault.presentation.components.EmptyStateView
import com.eduvault.presentation.components.ResourceCard
import com.eduvault.presentation.theme.LocalEduVaultColors
import com.eduvault.utils.ShareUtils
import com.eduvault.viewmodel.ExploreViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitDetailScreen(
    subjectId: Long,
    unitKey: String,
    viewModel: ExploreViewModel,
    onBack: () -> Unit,
    onOpenResource: (AcademicResource) -> Unit,
    onResourceDetails: (Long) -> Unit,
    onCreateUnitNote: (Long, Long, String) -> Unit,
) {
    val unitFlow = remember(subjectId, unitKey) { viewModel.observeUnit(subjectId, unitKey) }
    val unit by unitFlow.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val extColors = LocalEduVaultColors.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = unit?.title ?: "Unit",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        unit?.let {
                            Text(
                                text = "${it.subjectName} · ${it.resources.size} resources",
                                style = MaterialTheme.typography.bodySmall,
                                color = extColors.mutedText,
                            )
                        }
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
                actions = {
                    unit?.let { u ->
                        IconButton(onClick = { onCreateUnitNote(u.semesterId, u.subjectId, u.title) }) {
                            Icon(
                                imageVector = Icons.Outlined.EditNote,
                                contentDescription = "Add unit note",
                            )
                        }
                        IconButton(onClick = { viewModel.toggleUnitBookmark(u) }) {
                            Icon(
                                imageVector = if (u.isBookmarked) {
                                    Icons.Filled.Bookmark
                                } else {
                                    Icons.Outlined.BookmarkBorder
                                },
                                contentDescription = "Bookmark unit",
                                tint = if (u.isBookmarked) extColors.bookmark else MaterialTheme.colorScheme.onSurfaceVariant,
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
        val resources = unit?.resources.orEmpty()
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (resources.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Outlined.FolderOff,
                        title = "No resources in this unit",
                        subtitle = "Check other units for this subject.",
                    )
                }
            } else {
                items(resources, key = { it.id }) { resource ->
                    ResourceCard(
                        resource = resource,
                        onOpenClick = {
                            viewModel.recordResourceOpened(resource)
                            onOpenResource(resource)
                        },
                        onDetailsClick = { onResourceDetails(resource.id) },
                        onDownloadClick = { viewModel.downloadResource(resource) },
                        onBookmarkClick = { viewModel.toggleResourceBookmark(resource) },
                        onShareClick = { ShareUtils.shareResource(context, resource) },
                    )
                }
            }
        }
    }
}
