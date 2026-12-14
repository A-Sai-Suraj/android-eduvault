package com.eduvault.presentation.navigation

import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.eduvault.di.AppContainer
import com.eduvault.domain.model.AcademicResource
import com.eduvault.domain.model.LibraryTab
import com.eduvault.domain.model.ResourceKind
import com.eduvault.presentation.screens.explore.ExploreScreen
import com.eduvault.presentation.screens.explore.ResourceDetailScreen
import com.eduvault.presentation.screens.explore.SemesterDetailScreen
import com.eduvault.presentation.screens.explore.SubjectDetailScreen
import com.eduvault.presentation.screens.explore.UnitDetailScreen
import com.eduvault.presentation.screens.home.HomeScreen
import com.eduvault.presentation.screens.library.LibraryScreen
import com.eduvault.presentation.screens.notes.NoteEditorScreen
import com.eduvault.presentation.screens.notes.NotesScreen
import com.eduvault.presentation.screens.pdf.PdfViewerScreen
import com.eduvault.presentation.screens.search.SearchScreen
import com.eduvault.presentation.screens.settings.SettingsScreen
import com.eduvault.utils.ShareUtils
import com.eduvault.viewmodel.ExploreViewModel
import com.eduvault.viewmodel.HomeViewModel
import com.eduvault.viewmodel.LibraryViewModel
import com.eduvault.viewmodel.NoteEditorViewModel
import com.eduvault.viewmodel.NotesViewModel
import com.eduvault.viewmodel.PdfViewerViewModel
import com.eduvault.viewmodel.SearchViewModel
import com.eduvault.viewmodel.SettingsViewModel
import com.eduvault.viewmodel.viewModelFactory
import java.io.File

private data class BottomNavItem(
    val route: String,
    val basePrefix: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val bottomItems = listOf(
    BottomNavItem(
        route = EduVaultRoutes.HOME,
        basePrefix = "home",
        label = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
    ),
    BottomNavItem(
        route = EduVaultRoutes.EXPLORE,
        basePrefix = "explore",
        label = "Explore",
        selectedIcon = Icons.Filled.Explore,
        unselectedIcon = Icons.Outlined.Explore,
    ),
    BottomNavItem(
        route = EduVaultRoutes.SEARCH,
        basePrefix = "search",
        label = "Search",
        selectedIcon = Icons.Filled.Search,
        unselectedIcon = Icons.Outlined.Search,
    ),
    BottomNavItem(
        route = EduVaultRoutes.NOTES,
        basePrefix = "notes",
        label = "My Notes",
        selectedIcon = Icons.AutoMirrored.Filled.StickyNote2,
        unselectedIcon = Icons.AutoMirrored.Outlined.StickyNote2,
    ),
    BottomNavItem(
        route = EduVaultRoutes.library(LibraryTab.BOOKMARKS),
        basePrefix = "library",
        label = "Library",
        selectedIcon = Icons.Filled.Bookmarks,
        unselectedIcon = Icons.Outlined.Bookmarks,
    ),
)

@Composable
fun EduVaultNavHost(
    container: AppContainer,
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route.orEmpty()

    val showBottomBar = bottomItems.any { item ->
        currentRoute == item.route || currentRoute.startsWith(item.basePrefix)
    }

    val openResourceAction: (AcademicResource) -> Unit = { res ->
        if (res.kind == ResourceKind.PDF) {
            navController.navigate(EduVaultRoutes.pdfViewer(res.id))
        } else {
            ShareUtils.openExternally(
                context = context,
                url = res.url,
                localFile = res.localFilePath?.let(::File),
            )
        }
    }

    val navigateToTopTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val exploreViewModel: ExploreViewModel = viewModel(
        factory = viewModelFactory {
            ExploreViewModel(
                academicRepository = container.academicRepository,
                libraryRepository = container.libraryRepository,
                downloadRepository = container.downloadRepository,
                notesRepository = container.notesRepository,
            )
        },
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                ) {
                    bottomItems.forEach { item ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route == item.route || it.route?.startsWith(item.basePrefix) == true
                        } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateToTopTab(item.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label,
                                )
                            },
                            label = {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = EduVaultRoutes.HOME,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(EduVaultRoutes.HOME) {
                val homeViewModel: HomeViewModel = viewModel(
                    factory = viewModelFactory {
                        HomeViewModel(
                            academicRepository = container.academicRepository,
                            notesRepository = container.notesRepository,
                            libraryRepository = container.libraryRepository,
                            downloadRepository = container.downloadRepository,
                            preferencesDataStore = container.preferencesDataStore,
                        )
                    },
                )
                HomeScreen(
                    viewModel = homeViewModel,
                    onOpenSearch = { navigateToTopTab(EduVaultRoutes.SEARCH) },
                    onOpenSettings = { navController.navigate(EduVaultRoutes.SETTINGS) },
                    onOpenExplore = { navigateToTopTab(EduVaultRoutes.EXPLORE) },
                    onOpenSemester = { semId ->
                        navController.navigate(EduVaultRoutes.semesterDetail(semId))
                    },
                    onOpenSubject = { subId ->
                        navController.navigate(EduVaultRoutes.subjectDetail(subId))
                    },
                    onOpenUnit = { subId, unitKey ->
                        navController.navigate(EduVaultRoutes.unitDetail(subId, unitKey))
                    },
                    onOpenResource = openResourceAction,
                    onOpenResourceById = { resId ->
                        navController.navigate(EduVaultRoutes.resourceDetail(resId))
                    },
                    onCreateNote = {
                        navController.navigate(EduVaultRoutes.noteEditor())
                    },
                    onOpenNote = { noteId ->
                        navController.navigate(EduVaultRoutes.noteEditor(noteId = noteId))
                    },
                    onOpenNotesTab = { navigateToTopTab(EduVaultRoutes.NOTES) },
                    onOpenLibraryTab = { tab ->
                        navController.navigate(EduVaultRoutes.library(tab)) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                        }
                    },
                )
            }

            composable(EduVaultRoutes.EXPLORE) {
                ExploreScreen(
                    viewModel = exploreViewModel,
                    onSemesterClick = { semId ->
                        navController.navigate(EduVaultRoutes.semesterDetail(semId))
                    },
                )
            }

            composable(
                route = EduVaultRoutes.SEMESTER_DETAIL,
                arguments = listOf(navArgument("semesterId") { type = NavType.LongType }),
            ) { entry ->
                val semesterId = entry.arguments?.getLong("semesterId") ?: 1L
                SemesterDetailScreen(
                    semesterId = semesterId,
                    viewModel = exploreViewModel,
                    onBack = { navController.popBackStack() },
                    onSubjectClick = { subId ->
                        navController.navigate(EduVaultRoutes.subjectDetail(subId))
                    },
                )
            }

            composable(
                route = EduVaultRoutes.SUBJECT_DETAIL,
                arguments = listOf(navArgument("subjectId") { type = NavType.LongType }),
            ) { entry ->
                val subjectId = entry.arguments?.getLong("subjectId") ?: 1L
                SubjectDetailScreen(
                    subjectId = subjectId,
                    viewModel = exploreViewModel,
                    onBack = { navController.popBackStack() },
                    onUnitClick = { subId, unitKey ->
                        navController.navigate(EduVaultRoutes.unitDetail(subId, unitKey))
                    },
                    onCreateSubjectNote = { semId, subId ->
                        navController.navigate(
                            EduVaultRoutes.noteEditor(semesterId = semId, subjectId = subId),
                        )
                    },
                    onOpenNote = { noteId ->
                        navController.navigate(EduVaultRoutes.noteEditor(noteId = noteId))
                    },
                )
            }

            composable(
                route = EduVaultRoutes.UNIT_DETAIL,
                arguments = listOf(
                    navArgument("subjectId") { type = NavType.LongType },
                    navArgument("unitKey") { type = NavType.StringType },
                ),
            ) { entry ->
                val subjectId = entry.arguments?.getLong("subjectId") ?: 1L
                val unitKey = Uri.decode(entry.arguments?.getString("unitKey").orEmpty())
                UnitDetailScreen(
                    subjectId = subjectId,
                    unitKey = unitKey,
                    viewModel = exploreViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenResource = openResourceAction,
                    onResourceDetails = { resId ->
                        navController.navigate(EduVaultRoutes.resourceDetail(resId))
                    },
                    onCreateUnitNote = { semId, subId, unitTitle ->
                        navController.navigate(
                            EduVaultRoutes.noteEditor(
                                semesterId = semId,
                                subjectId = subId,
                                unitTitle = unitTitle,
                            ),
                        )
                    },
                )
            }

            composable(
                route = EduVaultRoutes.RESOURCE_DETAIL,
                arguments = listOf(navArgument("resourceId") { type = NavType.LongType }),
            ) { entry ->
                val resourceId = entry.arguments?.getLong("resourceId") ?: 1L
                ResourceDetailScreen(
                    resourceId = resourceId,
                    viewModel = exploreViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenPdfViewer = { resId ->
                        navController.navigate(EduVaultRoutes.pdfViewer(resId))
                    },
                )
            }

            composable(
                route = EduVaultRoutes.PDF_VIEWER,
                arguments = listOf(navArgument("resourceId") { type = NavType.LongType }),
            ) { entry ->
                val resourceId = entry.arguments?.getLong("resourceId") ?: 1L
                val pdfViewModel: PdfViewerViewModel = viewModel(
                    key = "pdf_$resourceId",
                    factory = viewModelFactory {
                        PdfViewerViewModel(
                            resourceId = resourceId,
                            academicRepository = container.academicRepository,
                            downloadRepository = container.downloadRepository,
                            libraryRepository = container.libraryRepository,
                        )
                    },
                )
                PdfViewerScreen(
                    viewModel = pdfViewModel,
                    onBack = { navController.popBackStack() },
                )
            }

            composable(EduVaultRoutes.SEARCH) {
                val searchViewModel: SearchViewModel = viewModel(
                    factory = viewModelFactory {
                        SearchViewModel(
                            academicRepository = container.academicRepository,
                            libraryRepository = container.libraryRepository,
                            downloadRepository = container.downloadRepository,
                        )
                    },
                )
                SearchScreen(
                    viewModel = searchViewModel,
                    onOpenSemester = { semId ->
                        navController.navigate(EduVaultRoutes.semesterDetail(semId))
                    },
                    onOpenSubject = { subId ->
                        navController.navigate(EduVaultRoutes.subjectDetail(subId))
                    },
                    onOpenUnit = { subId, unitKey ->
                        navController.navigate(EduVaultRoutes.unitDetail(subId, unitKey))
                    },
                    onOpenResource = openResourceAction,
                    onResourceDetails = { resId ->
                        navController.navigate(EduVaultRoutes.resourceDetail(resId))
                    },
                    onOpenNote = { noteId ->
                        navController.navigate(EduVaultRoutes.noteEditor(noteId = noteId))
                    },
                )
            }

            composable(EduVaultRoutes.NOTES) {
                val notesViewModel: NotesViewModel = viewModel(
                    factory = viewModelFactory {
                        NotesViewModel(
                            notesRepository = container.notesRepository,
                            academicRepository = container.academicRepository,
                        )
                    },
                )
                NotesScreen(
                    viewModel = notesViewModel,
                    onCreateNote = { navController.navigate(EduVaultRoutes.noteEditor()) },
                    onOpenNote = { noteId ->
                        navController.navigate(EduVaultRoutes.noteEditor(noteId = noteId))
                    },
                )
            }

            composable(
                route = EduVaultRoutes.NOTE_EDITOR,
                arguments = listOf(
                    navArgument("noteId") {
                        type = NavType.LongType
                        defaultValue = 0L
                    },
                    navArgument("semesterId") {
                        type = NavType.LongType
                        defaultValue = 0L
                    },
                    navArgument("subjectId") {
                        type = NavType.LongType
                        defaultValue = 0L
                    },
                    navArgument("unitTitle") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                ),
            ) { entry ->
                val noteId = entry.arguments?.getLong("noteId") ?: 0L
                val semId = entry.arguments?.getLong("semesterId")?.takeIf { it > 0L }
                val subId = entry.arguments?.getLong("subjectId")?.takeIf { it > 0L }
                val unitTitle = Uri.decode(entry.arguments?.getString("unitTitle").orEmpty())
                    .takeIf { it.isNotBlank() }

                val editorViewModel: NoteEditorViewModel = viewModel(
                    key = "note_editor_${noteId}_${semId}_${subId}_${unitTitle}",
                    factory = viewModelFactory {
                        NoteEditorViewModel(
                            noteIdArg = noteId,
                            initialSemesterId = semId,
                            initialSubjectId = subId,
                            initialUnitTitle = unitTitle,
                            notesRepository = container.notesRepository,
                            academicRepository = container.academicRepository,
                        )
                    },
                )
                NoteEditorScreen(
                    viewModel = editorViewModel,
                    onBack = { navController.popBackStack() },
                )
            }

            composable(
                route = EduVaultRoutes.LIBRARY,
                arguments = listOf(
                    navArgument("tab") {
                        type = NavType.StringType
                        defaultValue = LibraryTab.BOOKMARKS.name
                    },
                ),
            ) { entry ->
                val tabName = entry.arguments?.getString("tab") ?: LibraryTab.BOOKMARKS.name
                val initialTab = runCatching { LibraryTab.valueOf(tabName) }
                    .getOrDefault(LibraryTab.BOOKMARKS)
                val libraryViewModel: LibraryViewModel = viewModel(
                    factory = viewModelFactory {
                        LibraryViewModel(
                            libraryRepository = container.libraryRepository,
                            downloadRepository = container.downloadRepository,
                            academicRepository = container.academicRepository,
                        )
                    },
                )
                LibraryScreen(
                    initialTab = initialTab,
                    viewModel = libraryViewModel,
                    onOpenSubject = { subId ->
                        navController.navigate(EduVaultRoutes.subjectDetail(subId))
                    },
                    onOpenUnit = { subId, unitKey ->
                        navController.navigate(EduVaultRoutes.unitDetail(subId, unitKey))
                    },
                    onOpenResource = openResourceAction,
                    onOpenResourceById = { resId ->
                        navController.navigate(EduVaultRoutes.resourceDetail(resId))
                    },
                )
            }

            composable(EduVaultRoutes.SETTINGS) {
                val settingsViewModel: SettingsViewModel = viewModel(
                    factory = viewModelFactory {
                        SettingsViewModel(
                            preferencesDataStore = container.preferencesDataStore,
                            academicRepository = container.academicRepository,
                            downloadRepository = container.downloadRepository,
                            libraryRepository = container.libraryRepository,
                        )
                    },
                )
                SettingsScreen(
                    viewModel = settingsViewModel,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
