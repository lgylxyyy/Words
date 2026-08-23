package com.words.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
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
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 应用根：主题 + HorizontalPager(Tab) + 子页面覆盖层 + 胶囊导航（高斯模糊）。
 *
 * Tab 切换：HorizontalPager 跟手滑动，页面背景统一。
 * 子页面：从右侧划入覆盖。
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

        // 高斯模糊捕获层：主内容渲染进 GraphicsLayer，供胶囊读取
        val graphicsLayer = rememberGraphicsLayer()
        val backdrop = rememberLayerBackdrop(graphicsLayer)

        // 子页面状态
        var subPage by remember { mutableStateOf<String?>(null) }
        // 预见式返回进度
        var backProgress by remember { mutableFloatStateOf(0f) }
        var isBackAnimating by remember { mutableStateOf(false) }

        val showCapsule = subPage == null

        Box(modifier = Modifier.fillMaxSize()) {
            // === 主内容（捕获进 GraphicsLayer，背景统一为 surface） ===
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MiuixTheme.colorScheme.surface)
                    .layerBackdrop(backdrop)
            ) {
                // 主 Tab 内容
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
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

                // 子页面（右侧划入覆盖）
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
            }

            // === 返回键拦截 ===
            BackHandler(enabled = subPage != null) {
                subPage = null
            }

            // === 胶囊导航栏（高斯模糊底座） ===
            if (showCapsule) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 20.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    CapsuleNavigationBar(
                        backdrop = backdrop,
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
