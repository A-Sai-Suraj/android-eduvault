package com.eduvault.presentation.screens.notes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.eduvault.presentation.components.PillBadge
import com.eduvault.presentation.theme.LocalEduVaultColors
import com.eduvault.utils.DriveUrlUtils
import com.eduvault.viewmodel.NoteEditorViewModel
import com.eduvault.viewmodel.SaveState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteEditorScreen(
    viewModel: NoteEditorViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val semesters by viewModel.semesters.collectAsStateWithLifecycle()
    val allSubjects by viewModel.allSubjects.collectAsStateWithLifecycle()
    val extColors = LocalEduVaultColors.current
    val scope = rememberCoroutineScope()

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showTagDialog by remember { mutableStateOf(false) }
    var showLinkDialog by remember { mutableStateOf(false) }
    var newTagInput by remember { mutableStateOf("") }

    val handleExit: () -> Unit = {
        scope.launch {
            viewModel.persistNow()
            withContext(Dispatchers.Main.immediate) {
                onBack()
            }
        }
    }

    BackHandler(onBack = handleExit)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    val statusLabel = when (state.saveState) {
                        SaveState.SAVING -> "Saving…"
                        SaveState.SAVED -> "Saved"
                        SaveState.IDLE -> "New Note"
                    }
                    PillBadge(
                        text = statusLabel,
                        containerColor = if (state.saveState == SaveState.SAVED) {
                            extColors.successContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        contentColor = if (state.saveState == SaveState.SAVED) {
                            extColors.success
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                },
                navigationIcon = {
                    IconButton(onClick = handleExit) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Save and go back",
                        )
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::togglePreviewMode) {
                        Icon(
                            imageVector = if (state.isPreviewMode) Icons.Outlined.Edit else Icons.Outlined.Visibility,
                            contentDescription = if (state.isPreviewMode) "Edit mode" else "Preview & checklist mode",
                        )
                    }
                    IconButton(onClick = viewModel::togglePinned) {
                        Icon(
                            imageVector = if (state.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = "Pin note",
                            tint = if (state.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { showLinkDialog = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Link,
                            contentDescription = "Link subject or unit",
                        )
                    }
                    if (state.noteId > 0L) {
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete note",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    IconButton(onClick = viewModel::saveExplicitly) {
                        Icon(
                            imageVector = Icons.Outlined.Done,
                            contentDescription = "Save now",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        bottomBar = {
            if (!state.isPreviewMode) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, extColors.border),
                    modifier = Modifier.imePadding(),
                ) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        item {
                            FormatToolButton(
                                icon = Icons.Outlined.Title,
                                label = "H1",
                                onClick = { viewModel.insertFormattingLine("# ") },
                            )
                        }
                        item {
                            FormatToolButton(
                                icon = Icons.Outlined.Title,
                                label = "H2",
                                onClick = { viewModel.insertFormattingLine("## ") },
                            )
                        }
                        item {
                            FormatToolButton(
                                icon = Icons.AutoMirrored.Outlined.FormatListBulleted,
                                label = "Bullet",
                                onClick = { viewModel.insertFormattingLine("- ") },
                            )
                        }
                        item {
                            FormatToolButton(
                                icon = Icons.Outlined.FormatListNumbered,
                                label = "1. List",
                                onClick = { viewModel.insertFormattingLine("1. ") },
                            )
                        }
                        item {
                            FormatToolButton(
                                icon = Icons.Outlined.CheckBox,
                                label = "Checklist",
                                onClick = { viewModel.insertFormattingLine("- [ ] ") },
                            )
                        }
                        item {
                            FormatToolButton(
                                icon = Icons.Outlined.Code,
                                label = "Code",
                                onClick = { viewModel.insertFormattingLine("`code`") },
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Academic Context & Tags Bar
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!state.semesterName.isNullOrBlank()) {
                    PillBadge(
                        text = state.semesterName!!,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!state.subjectName.isNullOrBlank()) {
                    PillBadge(text = "${state.subjectCode ?: ""} · ${state.subjectName}".trim(' ', '·'))
                }
                if (!state.unitTitle.isNullOrBlank()) {
                    PillBadge(
                        text = state.unitTitle!!,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                state.tags.forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Remove tag",
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { viewModel.removeTag(tag) },
                                tint = extColors.mutedText,
                            )
                        }
                    }
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showTagDialog = true },
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, extColors.border),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Tag",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // Title input
            BasicTextField(
                value = state.title,
                onValueChange = viewModel::onTitleChange,
                readOnly = state.isPreviewMode,
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    color = MaterialTheme.colorScheme.onBackground,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorationBox = { inner ->
                    Box {
                        if (state.title.isEmpty()) {
                            Text(
                                text = "Note title…",
                                style = MaterialTheme.typography.headlineMedium,
                                color = extColors.mutedText.copy(alpha = 0.6f),
                            )
                        }
                        inner()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            // Timestamps
            Text(
                text = "Created ${DriveUrlUtils.formatDateTime(state.createdAt)} · Modified ${DriveUrlUtils.formatRelativeTime(state.updatedAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = extColors.mutedText,
            )

            HorizontalDivider(color = extColors.border)

            if (state.isPreviewMode) {
                FormattedNotePreview(
                    content = state.content,
                    onToggleChecklist = viewModel::toggleChecklistLine,
                )
            } else {
                BasicTextField(
                    value = state.content,
                    onValueChange = viewModel::onContentChange,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onBackground,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    decorationBox = { inner ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (state.content.isEmpty()) {
                                Text(
                                    text = "Start writing lecture notes, key derivations, or checklists…\nTip: Use the toolbar below for # Headings, bullets, 1. lists, and - [ ] checklists.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = extColors.mutedText.copy(alpha = 0.6f),
                                )
                            }
                            inner()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp),
                )
            }
        }
    }

    if (showTagDialog) {
        AlertDialog(
            onDismissRequest = { showTagDialog = false },
            title = { Text("Add Tag") },
            text = {
                OutlinedTextField(
                    value = newTagInput,
                    onValueChange = { newTagInput = it },
                    label = { Text("Tag name (e.g. exam, unit2, formula)") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.addTag(newTagInput)
                        newTagInput = ""
                        showTagDialog = false
                    },
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTagDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showLinkDialog) {
        var semDropdownOpen by remember { mutableStateOf(false) }
        var subDropdownOpen by remember { mutableStateOf(false) }
        var unitField by remember(state.unitTitle) { mutableStateOf(state.unitTitle.orEmpty()) }
        val filteredSubjects = if (state.semesterId != null) {
            allSubjects.filter { it.semesterId == state.semesterId }
        } else {
            allSubjects
        }

        AlertDialog(
            onDismissRequest = { showLinkDialog = false },
            title = { Text("Link Academic Context") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { semDropdownOpen = true },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, extColors.border),
                        ) {
                            Text(
                                text = state.semesterName ?: "Select Semester (Optional)",
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        DropdownMenu(
                            expanded = semDropdownOpen,
                            onDismissRequest = { semDropdownOpen = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("None") },
                                onClick = {
                                    viewModel.selectSemester(null)
                                    semDropdownOpen = false
                                },
                            )
                            semesters.forEach { sem ->
                                DropdownMenuItem(
                                    text = { Text(sem.name) },
                                    onClick = {
                                        viewModel.selectSemester(sem)
                                        semDropdownOpen = false
                                    },
                                )
                            }
                        }
                    }

                    Box {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { subDropdownOpen = true },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, extColors.border),
                        ) {
                            Text(
                                text = state.subjectName?.let { "${state.subjectCode} · $it" }
                                    ?: "Select Subject (Optional)",
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        DropdownMenu(
                            expanded = subDropdownOpen,
                            onDismissRequest = { subDropdownOpen = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("None") },
                                onClick = {
                                    viewModel.selectSubject(null)
                                    subDropdownOpen = false
                                },
                            )
                            filteredSubjects.forEach { sub ->
                                DropdownMenuItem(
                                    text = { Text("${sub.code} · ${sub.name}") },
                                    onClick = {
                                        viewModel.selectSubject(sub)
                                        subDropdownOpen = false
                                    },
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = unitField,
                        onValueChange = { unitField = it },
                        label = { Text("Unit (e.g. Unit 1, Syllabus)") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.setUnitTitle(unitField)
                        showLinkDialog = false
                    },
                ) {
                    Text("Done")
                }
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete this note?") },
            text = { Text("This note will be permanently deleted.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteCurrentNote(onBack)
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun FormatToolButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FormattedNotePreview(
    content: String,
    onToggleChecklist: (Int) -> Unit,
) {
    val extColors = LocalEduVaultColors.current
    if (content.isBlank()) {
        Text(
            text = "Nothing written yet.",
            style = MaterialTheme.typography.bodyMedium,
            color = extColors.mutedText,
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        content.lines().forEachIndexed { index, rawLine ->
            val trimmed = rawLine.trimStart()
            when {
                trimmed.startsWith("# ") -> Text(
                    text = trimmed.removePrefix("# "),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                trimmed.startsWith("## ") -> Text(
                    text = trimmed.removePrefix("## "),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                trimmed.startsWith("- [ ] ") || trimmed.startsWith("- [x] ", ignoreCase = true) -> {
                    val checked = trimmed.startsWith("- [x] ", ignoreCase = true)
                    val label = trimmed.replaceFirst(Regex("""^-\s*\[[xX ]]\s*"""), "")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleChecklist(index) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { onToggleChecklist(index) },
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                            ),
                            color = if (checked) extColors.mutedText else MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
                trimmed.startsWith("- ") -> Text(
                    text = "•  ${trimmed.removePrefix("- ")}",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(start = 6.dp),
                )
                trimmed.startsWith("`") && trimmed.endsWith("`") && trimmed.length >= 2 -> Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = trimmed.removeSurrounding("`"),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
                else -> Text(
                    text = rawLine,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}
