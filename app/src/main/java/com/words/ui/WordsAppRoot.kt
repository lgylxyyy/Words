package com.words.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.words.di.AppViewModelProvider
import com.words.ui.component.CapsuleNavigationBar
import com.words.ui.navigation.Routes
import com.words.ui.screen.HomeScreen
import com.words.ui.screen.SavedWordsScreen
import com.words.ui.screen.StatsScreen
import com.words.ui.screen.settings.AboutPage
import com.words.ui.screen.settings.SettingsScreen
import com.words.ui.screen.settings.StudySettingsPage
import com.words.ui.screen.settings.ThemePage
import com.words.ui.screen.settings.WordBookPage
import com.words.ui.theme.WordsTheme
import com.words.viewmodel.StudySettingsViewModel
import kotlinx.coroutines.launch

/**
 * 应用根：主题 + HorizontalPager(Tab) + 子页面覆盖层 + 胶囊导航。
 *
 * Tab 切换：HorizontalPager 跟手滑动，无淡出/堆叠。
 * 子页面：从右侧划入覆盖，返回时向右划出。
 */
@Composable
fun WordsAppRoot() {
    val settingsViewModel: StudySettingsViewModel = viewModel(
        factory = AppViewModelProvider.Factory
    )
    val settings by settingsViewModel.settings.collectAsState()
    val themeMode = settings?.themeMode ?: "system"

    WordsTheme(themeMode = themeMode) {
        val coroutineScope = rememberCoroutineScope()

        // Tab Pager（3页：首页/统计/设置）
        val pagerState = rememberPagerState(pageCount = { 3 })

        // 子页面导航状态
        var subPage by remember { mutableStateOf<String?>(null) }

        val showCapsule = subPage == null

        Box(modifier = Modifier.fillMaxSize()) {
            // === 主内容：HorizontalPager（跟手滑动，无淡出） ===
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = subPage == null,
                verticalAlignment = Alignment.Top
            ) { page ->
                when (page) {
                    0 -> HomeScreen(
                        onNavigateTo = { route -> subPage = route }
                    )
                    1 -> StatsScreen()
                    2 -> SettingsScreen(
                        onNavigateTo = { route -> subPage = route },
                        onBack = { /* 主页面无返回 */ }
                    )
                }
            }

            // === 子页面覆盖层（从右侧划入） ===
            AnimatedVisibility(
                visible = subPage != null,
                enter = slideInHorizontally(tween(350)) { fullWidth -> fullWidth },
                exit = slideOutHorizontally(tween(350)) { fullWidth -> fullWidth },
                modifier = Modifier.fillMaxSize()
            ) {
                when (subPage) {
                    Routes.SAVED_WORDS -> SavedWordsScreen(onBack = { subPage = null })
                    Routes.SETTINGS_WORD_BOOK -> WordBookPage(onBack = { subPage = null })
                    Routes.SETTINGS_STUDY -> StudySettingsPage(onBack = { subPage = null })
                    Routes.SETTINGS_THEME -> ThemePage(onBack = { subPage = null })
                    Routes.SETTINGS_ABOUT -> AboutPage(onBack = { subPage = null })
                    else -> {}
                }
            }

            // 返回键拦截：子页面打开时，先关闭子页面
            BackHandler(enabled = subPage != null) {
                subPage = null
            }

            // === 胶囊导航栏（底部居中） ===
            if (showCapsule) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 20.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    CapsuleNavigationBar(
                        selectedTab = pagerState.currentPage,
                        onTabSelected = { page ->
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(page)
                            }
                        }
                    )
                }
            }
        }
    }
}
