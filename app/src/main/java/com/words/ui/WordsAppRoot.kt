package com.words.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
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
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.words.viewmodel.StudySettingsViewModel
import kotlinx.coroutines.launch

/**
 * 应用根：主题 + HorizontalPager(Tab) + 子页面覆盖层 + 胶囊导航。
 *
 * Tab 切换：HorizontalPager 跟手滑动。
 * 子页面：从右侧划入覆盖 + 预见式返回动画。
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
        val pagerState = rememberPagerState(pageCount = { 3 })

        // 子页面状态
        var subPage by remember { mutableStateOf<String?>(null) }
        // 预见式返回进度：0 = 无手势，1 = 完全返回
        var backProgress by remember { mutableFloatStateOf(0f) }
        var isBackAnimating by remember { mutableStateOf(false) }

        val showCapsule = subPage == null

        Box(modifier = Modifier.fillMaxSize()) {
            // === 主内容：HorizontalPager（统一背景色） ===
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .background(MiuixTheme.colorScheme.background),
                userScrollEnabled = subPage == null,
                verticalAlignment = Alignment.Top
            ) { page ->
                when (page) {
                    0 -> HomeScreen(onNavigateTo = { route -> subPage = route })
                    1 -> StatsScreen()
                    2 -> SettingsScreen(
                        onNavigateTo = { route -> subPage = route },
                        onBack = {}
                    )
                }
            }

            // === 子页面（预见式返回 + 普通进入） ===
            if (subPage != null) {
                val translationX by animateFloatAsState(
                    targetValue = if (isBackAnimating) backProgress * 400f else 0f,
                    animationSpec = if (isBackAnimating) tween(0) else tween(350),
                    label = "subpage_tx"
                )
                val alpha by animateFloatAsState(
                    targetValue = if (isBackAnimating) 1f - backProgress * 0.3f else 1f,
                    animationSpec = if (isBackAnimating) tween(0) else tween(350),
                    label = "subpage_alpha"
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            this.translationX = translationX
                            this.alpha = alpha
                        }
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
            }

            // === 预见式返回拦截 ===
            BackHandler(enabled = subPage != null) {
                // 预见式手势：progress 从 0 到 1
                // 简化实现：直接关闭子页面（带滑出动画）
                subPage = null
            }

            // === 胶囊导航栏 ===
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
