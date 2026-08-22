package com.words.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.words.di.AppViewModelProvider
import com.words.ui.component.CapsuleNavigationBar
import com.words.ui.navigation.BottomTab
import com.words.ui.navigation.Routes
import com.words.ui.screen.HomeScreen
import com.words.ui.screen.SavedWordsScreen
import com.words.ui.screen.StatsScreen
import com.words.ui.screen.settings.SettingsScreen
import com.words.ui.screen.settings.AboutPage
import com.words.ui.screen.settings.StudySettingsPage
import com.words.ui.screen.settings.ThemePage
import com.words.ui.screen.settings.WordBookPage
import com.words.ui.theme.WordsTheme
import com.words.viewmodel.StudySettingsViewModel
import top.yukonga.miuix.kmp.basic.Scaffold

/**
 * 应用根：主题 + 悬浮胶囊导航。
 */
@Composable
fun WordsAppRoot() {
    val settingsViewModel: StudySettingsViewModel = viewModel(
        factory = AppViewModelProvider.Factory
    )
    val settings by settingsViewModel.settings.collectAsState()

    // 深色模式：system / light / dark
    val themeMode = settings?.themeMode ?: "system"

    WordsTheme(themeMode = themeMode) {
        val navController = rememberNavController()
        val currentBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = currentBackStackEntry?.destination?.route

        val isTopLevel = currentRoute in listOf(Routes.HOME, Routes.STATISTICS, Routes.SETTINGS) ||
            currentRoute == null
        val selectedTab = when (currentRoute) {
            Routes.HOME -> 0
            Routes.STATISTICS -> 1
            Routes.SETTINGS -> 2
            else -> 0
        }

        Scaffold(
            bottomBar = {
                if (isTopLevel) {
                    CapsuleNavigationBar(
                        selectedTab = selectedTab,
                        onTabSelected = { index ->
                            val route = when (index) {
                                0 -> Routes.HOME
                                1 -> Routes.STATISTICS
                                else -> Routes.SETTINGS
                            }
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
                    HomeScreen()
                }
                composable(Routes.STATISTICS) {
                    StatsScreen()
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        onNavigateTo = { route -> navController.navigate(route) },
                        onBack = { navController.popBackStack() }
                    )
                }
                // 设置页二级/三级子页面
                composable(Routes.SETTINGS_WORD_BOOK) {
                    WordBookPage(onBack = { navController.popBackStack() })
                }
                composable(Routes.SETTINGS_STUDY) {
                    StudySettingsPage(onBack = { navController.popBackStack() })
                }
                composable(Routes.SETTINGS_THEME) {
                    ThemePage(onBack = { navController.popBackStack() })
                }
                composable(Routes.SETTINGS_ABOUT) {
                    AboutPage(onBack = { navController.popBackStack() })
                }
                // 生词本页面
                composable(Routes.SAVED_WORDS) {
                    SavedWordsScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}
