package com.example.smartnote.ui.navigation

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.example.smartnote.ui.common.PlaceholderScreen
import com.example.smartnote.ui.common.ViewModelFactory
import com.example.smartnote.ui.components.BottomNavBar
import com.example.smartnote.ui.screens.allnotes.AllNotesScreen
import com.example.smartnote.ui.screens.allnotes.AllNotesViewModel
import com.example.smartnote.ui.screens.categories.CategoriesScreen
import com.example.smartnote.ui.screens.categories.CategoriesViewModel
import com.example.smartnote.ui.screens.dashboard.DashboardScreen
import com.example.smartnote.ui.screens.dashboard.DashboardViewModel
import com.example.smartnote.ui.screens.detail.NoteDetailScreen
import com.example.smartnote.ui.screens.detail.NoteDetailViewModel
import com.example.smartnote.ui.screens.editor.EditorScreen
import com.example.smartnote.ui.screens.editor.EditorViewModel
import com.example.smartnote.ui.screens.search.SearchScreen
import com.example.smartnote.ui.screens.search.SearchViewModel
import com.example.smartnote.ui.screens.settings.SettingsScreen
import com.example.smartnote.ui.screens.settings.SettingsViewModel
import com.example.smartnote.ui.screens.trash.TrashScreen
import com.example.smartnote.ui.screens.trash.TrashViewModel

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun AppNavHost(factory: ViewModelFactory) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val rawRoute = backStackEntry?.destination?.route?.substringBefore('?')
    // Đang ở Thùng rác thì tab Home vẫn sáng
    val currentRoute = if (rawRoute == Routes.TRASH) Routes.HOME else rawRoute
    // Editor và Detail là màn toàn khung hình: ẩn bottom nav
    val hideBottomBar = currentRoute == Routes.EDITOR || currentRoute == Routes.DETAIL_PATTERN

    Scaffold(
        bottomBar = {
            if (!hideBottomBar) {
                BottomNavBar(
                    items = bottomNavItems,
                    currentRoute = currentRoute,
                    onItemClick = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Routes.HOME) {
                val vm: DashboardViewModel = viewModel(factory = factory)
                DashboardScreen(
                    viewModel = vm,
                    onOpenNotes = { scope -> navController.navigate(Routes.notesRoute(scope)) },
                    onOpenTrash = { navController.navigate(Routes.TRASH) },
                    onCreateNote = { navController.navigate(Routes.editorRoute()) },
                    onNoteClick = { id -> navController.navigate(Routes.detailRoute(id)) },
                    onSearchClick = {
                        navController.navigate(Routes.SEARCH) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
            composable(
                route = Routes.NOTES_PATTERN,
                arguments = listOf(navArgument("scope") {
                    type = NavType.StringType
                    defaultValue = "ALL"
                })
            ) { entry ->
                val vm: AllNotesViewModel = viewModel(factory = factory)
                val scopeArg = entry.arguments?.getString("scope")
                LaunchedEffect(scopeArg) { vm.setScope(scopeArg) }
                AllNotesScreen(
                    vm,
                    onNoteClick = { id -> navController.navigate(Routes.detailRoute(id)) }
                )
            }

            composable(Routes.TRASH) {
                val vm: TrashViewModel = viewModel(factory = factory)
                TrashScreen(viewModel = vm, onBack = { navController.popBackStack() })
            }

            composable(
                route = Routes.DETAIL_PATTERN,
                arguments = listOf(navArgument("noteId") { type = NavType.LongType })
            ) { entry ->
                val id = entry.arguments?.getLong("noteId") ?: return@composable
                val vm: NoteDetailViewModel = viewModel(factory = factory)
                NoteDetailScreen(
                    viewModel = vm,
                    noteId = id,
                    onBack = { navController.popBackStack() },
                    onEdit = { noteId -> navController.navigate(Routes.editorRoute(noteId)) }
                )
            }

            composable(
                route = Routes.EDITOR_PATTERN,
                arguments = listOf(navArgument("noteId") {
                    type = NavType.LongType
                    defaultValue = -1L
                })
            ) { entry ->
                val id = entry.arguments?.getLong("noteId")?.takeIf { it != -1L }
                val vm: EditorViewModel = viewModel(factory = factory)
                EditorScreen(
                    viewModel = vm,
                    noteId = id,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.SEARCH) {
                val vm: SearchViewModel = viewModel(factory = factory)
                SearchScreen(
                    viewModel = vm,
                    onNoteClick = { navController.navigate(Routes.detailRoute(it)) }
                )
            }
            composable(Routes.CATEGORIES) {
                val vm: CategoriesViewModel = viewModel(factory = factory)
                CategoriesScreen(viewModel = vm)
            }
            composable(Routes.SETTINGS) {
                val vm: SettingsViewModel = viewModel(factory = factory)
                SettingsScreen(viewModel = vm)
            }
        }
    }
}