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
import com.words.ui.navigation.BottomTab
import com.words.ui.navigation.Routes
import com.words.ui.screen.HomeScreen
import com.words.ui.screen.StatsScreen
import com.words.ui.screen.settings.SettingsScreen
import com.words.ui.screen.settings.AboutPage
import com.words.ui.screen.settings.StudySettingsPage
import com.words.ui.screen.settings.ThemePage
import com.words.ui.screen.settings.WordBookPage
import com.words.ui.theme.WordsTheme
import com.words.viewmodel.StudySettingsViewModel
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.icon.extended.Recent
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.words.ui.theme.SettingsFilled

/**
 * 应用根：主题 + 导航。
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

        val bottomTabs = listOf(
            Triple(BottomTab.HOME, MiuixIcons.Home, "首页"),
            Triple(BottomTab.STATISTICS, MiuixIcons.Recent, "统计"),
            Triple(BottomTab.SETTINGS, SettingsFilled, "设置")
        )

        Scaffold(
            bottomBar = {
                if (currentRoute in bottomTabs.map { it.first.route } || currentRoute == null) {
                    NavigationBar {
                        bottomTabs.forEach { (tab, icon, label) ->
                            NavigationBarItem(
                                selected = currentRoute == tab.route,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = icon,
                                label = label
                            )
                        }
                    }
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
            }
        }
    }
}
