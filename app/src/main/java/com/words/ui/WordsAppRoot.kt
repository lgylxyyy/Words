package com.words.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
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

// 同级页面（Tab）切换动画：水平滑动
private val tabEnterTransition: EnterTransition =
    slideInHorizontally(tween(300)) { it / 3 } + fadeIn(tween(300))
private val tabExitTransition: ExitTransition =
    slideOutHorizontally(tween(300)) { -it / 3 } + fadeOut(tween(300))
private val tabPopEnterTransition: EnterTransition =
    slideInHorizontally(tween(300)) { -it / 3 } + fadeIn(tween(300))
private val tabPopExitTransition: ExitTransition =
    slideOutHorizontally(tween(300)) { it / 3 } + fadeOut(tween(300))

// 二级子页面动画：从右侧划入/划出
private val subpageEnterTransition: EnterTransition =
    slideInHorizontally(tween(350)) { it }
private val subpageExitTransition: ExitTransition =
    slideOutHorizontally(tween(350)) { it }
private val subpagePopEnterTransition: EnterTransition =
    slideInHorizontally(tween(350)) { -it / 4 }
private val subpagePopExitTransition: ExitTransition =
    slideOutHorizontally(tween(350)) { it }

/**
 * 应用根：主题 + 悬浮胶囊导航 + 页面切换动画。
 */
@Composable
fun WordsAppRoot() {
    val settingsViewModel: StudySettingsViewModel = viewModel(
        factory = AppViewModelProvider.Factory
    )
    val settings by settingsViewModel.settings.collectAsState()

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
                modifier = Modifier.padding(innerPadding),
                enterTransition = { tabEnterTransition },
                exitTransition = { tabExitTransition },
                popEnterTransition = { tabPopEnterTransition },
                popExitTransition = { tabPopExitTransition }
            ) {
                // 同级 Tab 页面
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

                // 二级子页面（从右侧划入）
                composable(
                    Routes.SETTINGS_WORD_BOOK,
                    enterTransition = { subpageEnterTransition },
                    exitTransition = { subpageExitTransition },
                    popEnterTransition = { subpagePopEnterTransition },
                    popExitTransition = { subpagePopExitTransition }
                ) {
                    WordBookPage(onBack = { navController.popBackStack() })
                }
                composable(
                    Routes.SETTINGS_STUDY,
                    enterTransition = { subpageEnterTransition },
                    exitTransition = { subpageExitTransition },
                    popEnterTransition = { subpagePopEnterTransition },
                    popExitTransition = { subpagePopExitTransition }
                ) {
                    StudySettingsPage(onBack = { navController.popBackStack() })
                }
                composable(
                    Routes.SETTINGS_THEME,
                    enterTransition = { subpageEnterTransition },
                    exitTransition = { subpageExitTransition },
                    popEnterTransition = { subpagePopEnterTransition },
                    popExitTransition = { subpagePopExitTransition }
                ) {
                    ThemePage(onBack = { navController.popBackStack() })
                }
                composable(
                    Routes.SETTINGS_ABOUT,
                    enterTransition = { subpageEnterTransition },
                    exitTransition = { subpageExitTransition },
                    popEnterTransition = { subpagePopEnterTransition },
                    popExitTransition = { subpagePopExitTransition }
                ) {
                    AboutPage(onBack = { navController.popBackStack() })
                }
                composable(
                    Routes.SAVED_WORDS,
                    enterTransition = { subpageEnterTransition },
                    exitTransition = { subpageExitTransition },
                    popEnterTransition = { subpagePopEnterTransition },
                    popExitTransition = { subpagePopExitTransition }
                ) {
                    SavedWordsScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}
