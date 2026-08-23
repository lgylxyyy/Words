package com.words.ui

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.words.ui.screen.StudyScreen
import com.words.ui.screen.settings.AboutPage
import com.words.ui.screen.settings.BookDetailPage
import com.words.ui.screen.settings.SettingsScreen
import com.words.ui.screen.settings.StudySettingsPage
import com.words.ui.screen.settings.ThemePage
import com.words.ui.screen.settings.WordBookPage
import com.words.ui.theme.WordsTheme
import com.words.viewmodel.StudySettingsViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 应用根：主题 + HorizontalPager(Tab) + 子页面覆盖层 + 胶囊导航（高斯模糊）。
 *
 * 子页面动画：
 * - 打开：从右滑入，底部主画面被向左推开一小段（异步）
 * - 返回：预见式手势跟手滑出，主画面推回
 * - 全程无闪屏（进度先置1再显示）
 */
@Composable
fun WordsAppRoot() {
    val settingsViewModel: StudySettingsViewModel = viewModel(
        factory = AppViewModelProvider.Factory
    )
    val settings by settingsViewModel.settings.collectAsState()
    val themeMode = settings?.themeMode ?: "system"

    WordsTheme(themeMode = themeMode) {
        val scope = rememberCoroutineScope()
        val pagerState = rememberPagerState(pageCount = { 3 })

        // 高斯模糊捕获层
        val graphicsLayer = rememberGraphicsLayer()
        val backdrop = rememberLayerBackdrop(graphicsLayer)

        // 子页面状态
        var subPage by remember { mutableStateOf<String?>(null) }
        // 词书详情页选中的词书 id
        var detailBookId by remember { mutableStateOf<Long?>(null) }
        // 退场期间保持渲染的子页面
        var renderedSubPage by remember { mutableStateOf<String?>(null) }
        if (subPage != null) renderedSubPage = subPage
        // 子页面进度：0=展开，1=完全在屏外
        var subPageProgress by remember { mutableFloatStateOf(0f) }

        val showCapsule = subPage == null
        val showSubPage = subPage != null || subPageProgress > 0f

        // 打开子页面：先同步置屏外，避免闪屏
        fun openSubPage(route: String) {
            subPageProgress = 1f
            subPage = route
        }

        // 关闭子页面（顶部返回按钮）：滑出动画后移除
        fun closeSubPage() {
            scope.launch {
                animate(subPageProgress, 1f, animationSpec = tween(250)) { value, _ ->
                    subPageProgress = value
                }
                subPage = null
                subPageProgress = 0f
            }
        }

        // 打开动画：从屏外滑入
        LaunchedEffect(subPage) {
            if (subPage != null) {
                subPageProgress = 1f
                animate(subPageProgress, 0f, animationSpec = tween(350)) { value, _ ->
                    subPageProgress = value
                }
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            // === 主内容（捕获进 GraphicsLayer，背景统一为 surface） ===
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // 打开子页面时，主画面被向左推开一小段（异步）
                        val pushPx = 20.dp.toPx()
                        translationX = if (showSubPage) -(1f - subPageProgress) * pushPx else 0f
                    }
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
                        0 -> HomeScreen(onNavigateTo = { route -> openSubPage(route) })
                        1 -> StatsScreen()
                        2 -> SettingsScreen(
                            onNavigateTo = { route -> openSubPage(route) },
                            onBack = {}
                        )
                    }
                }
            }

            // === 子页面覆盖层（不受主画面推开影响，独立全屏） ===
            if (showSubPage) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            translationX = subPageProgress * size.width
                        }
                ) {
                    when (renderedSubPage) {
                        Routes.SAVED_WORDS -> SavedWordsScreen(onBack = { closeSubPage() })
                        Routes.STUDY -> StudyScreen(onClose = { closeSubPage() })
                        Routes.SETTINGS_WORD_BOOK -> WordBookPage(
                            onBack = { closeSubPage() },
                            onOpenDetail = { id ->
                                detailBookId = id
                                openSubPage(Routes.BOOK_DETAIL)
                            }
                        )
                        Routes.BOOK_DETAIL -> {
                            val id = detailBookId
                            if (id != null) {
                                BookDetailPage(
                                    bookId = id,
                                    onBack = { closeSubPage() },
                                    onDeleted = { closeSubPage() }
                                )
                            }
                        }
                        Routes.SETTINGS_STUDY -> StudySettingsPage(onBack = { closeSubPage() })
                        Routes.SETTINGS_THEME -> ThemePage(onBack = { closeSubPage() })
                        Routes.SETTINGS_ABOUT -> AboutPage(onBack = { closeSubPage() })
                        else -> {}
                    }
                }
            }

            // === 返回：系统手势预见式跟手 ===
            PredictiveBackHandler(enabled = subPage != null) { progress ->
                try {
                    // 手势进行中：跟手平移
                    progress.collect { event ->
                        subPageProgress = event.progress
                    }
                    // 完成：从当前位置滑出后移除
                    animate(subPageProgress, 1f, animationSpec = tween(250)) { value, _ ->
                        subPageProgress = value
                    }
                    subPage = null
                    subPageProgress = 0f
                } catch (_: CancellationException) {
                    // 取消：滑回原位
                    animate(subPageProgress, 0f, animationSpec = tween(250)) { value, _ ->
                        subPageProgress = value
                    }
                }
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
                            scope.launch {
                                pagerState.animateScrollToPage(page)
                            }
                        }
                    )
                }
            }
        }
    }
}
