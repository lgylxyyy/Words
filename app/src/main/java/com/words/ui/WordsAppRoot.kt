package com.words.ui

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.words.ui.screen.ReviewScreen
import com.words.ui.screen.SavedWordsScreen
import com.words.ui.screen.StatsScreen
import com.words.ui.screen.StudyScreen
import com.words.ui.screen.settings.AboutPage
import com.words.ui.screen.settings.BookDetailPage
import com.words.ui.screen.settings.NotificationSettingsPage
import com.words.ui.screen.settings.SettingsScreen
import com.words.ui.screen.settings.StudySettingsPage
import com.words.ui.screen.settings.ThemePage
import com.words.ui.screen.settings.WordBookPage
import com.words.ui.theme.WordsTheme
import com.words.viewmodel.StudySettingsViewModel
import top.yukonga.miuix.kmp.basic.Scaffold
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.WindowNavigationEventScope

/** 子页面栈条目。route=页面路由，bookId=词书详情页所需。 */
private data class SubPageEntry(val route: String, val bookId: Long? = null)

/**
 * 应用根：主题 + HorizontalPager(Tab) + 子页面栈 + 胶囊导航（高斯模糊）。
 *
 * 子页面为「栈」结构（底部→顶部）：
 * - 打开：新页从右侧滑入，下方所有层被向左推开一小段（异步）
 * - 返回：顶层滑出，下层随之回弹；预见式手势跟手
 * - 返回逐级退回：详情页 → 词书管理 → 设置主页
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

        // === 子页面栈 ===
        // pageStack：已打开的子页面（索引 0 为最底层）
        // pageProgress：顶层动画进度，0=完全展开，1=完全在屏外
        val pageStack = remember { mutableStateListOf<SubPageEntry>() }
        var pageProgress by remember { mutableFloatStateOf(0f) }

        // 打开子页面：先同步置屏外（避免闪屏），再滑入
        fun openSubPage(route: String, bookId: Long? = null) {
            pageProgress = 1f
            pageStack.add(SubPageEntry(route, bookId))
            scope.launch {
                animate(pageProgress, 0f, animationSpec = tween(350)) { value, _ ->
                    pageProgress = value
                }
            }
        }

        // 关闭顶层子页面：先滑出，再从栈中移除
        fun closeTopPage() {
            scope.launch {
                animate(pageProgress, 1f, animationSpec = tween(250)) { value, _ ->
                    pageProgress = value
                }
                pageStack.removeAt(pageStack.lastIndex)
                pageProgress = 0f
            }
        }

        // 根 WindowNavigationEventScope + Scaffold：
        // - WindowNavigationEventScope 提供 LocalNavigationEventDispatcherOwner（OverlayBottomSheet 的 NavigationBackHandler 需要）
        // - 根 Scaffold 托管全应用 MiuixPopupHost，弹窗在根层渲染（全屏、不受子页面位移影响）
        WindowNavigationEventScope {
        Scaffold(
            containerColor = MiuixTheme.colorScheme.surface,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // === 主内容（捕获进 GraphicsLayer，背景统一为 surface） ===
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // 打开子页面时，主画面被向左推开（每一层推开一小段）
                        val pushPx = 20.dp.toPx()
                        translationX = if (pageStack.isEmpty()) 0f
                        else -(pageStack.size.toFloat() - pageProgress) * pushPx
                    }
                    .background(MiuixTheme.colorScheme.surface)
                    .layerBackdrop(backdrop)
            ) {
                // 主 Tab 内容
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    userScrollEnabled = pageStack.isEmpty(),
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

            // === 子页面栈覆盖层（每层独立全屏，按索引自底向上堆叠） ===
            if (pageStack.isNotEmpty()) {
                Box(modifier = Modifier.fillMaxSize()) {
                    pageStack.forEachIndexed { index, entry ->
                        val isTop = index == pageStack.lastIndex
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val pushPx = 20.dp.toPx()
                                    translationX = if (isTop) {
                                        pageProgress * size.width
                                    } else {
                                        -((pageStack.lastIndex - index).toFloat() - pageProgress) * pushPx
                                    }
                                }
                        ) {
                            when (entry.route) {
                                Routes.SAVED_WORDS -> SavedWordsScreen(onBack = { closeTopPage() }, backdrop = backdrop)
                                Routes.STUDY -> StudyScreen(onClose = { closeTopPage() }, backdrop = backdrop)
                                Routes.REVIEW -> ReviewScreen(onClose = { closeTopPage() })
                                Routes.SETTINGS_WORD_BOOK -> WordBookPage(
                                    onBack = { closeTopPage() },
                                    onOpenDetail = { id -> openSubPage(Routes.BOOK_DETAIL, id) }
                                )
                                Routes.BOOK_DETAIL -> {
                                    val id = entry.bookId
                                    if (id != null) {
                                        BookDetailPage(
                                            bookId = id,
                                            onBack = { closeTopPage() },
                                            onDeleted = { closeTopPage() }
                                        )
                                    }
                                }
                                Routes.SETTINGS_STUDY -> StudySettingsPage(onBack = { closeTopPage() })
                                Routes.SETTINGS_THEME -> ThemePage(onBack = { closeTopPage() })
                                Routes.SETTINGS_NOTIFICATION -> NotificationSettingsPage(onBack = { closeTopPage() })
                                Routes.SETTINGS_ABOUT -> AboutPage(onBack = { closeTopPage() })
                                else -> {}
                            }
                        }
                    }
                }
            }

            // === 返回：系统手势预见式跟手（逐级弹出栈顶） ===
            PredictiveBackHandler(enabled = pageStack.isNotEmpty()) { progress ->
                try {
                    // 手势进行中：跟手平移
                    progress.collect { event ->
                        pageProgress = event.progress
                    }
                    // 完成：从当前位置滑出后弹出栈顶
                    animate(pageProgress, 1f, animationSpec = tween(250)) { value, _ ->
                        pageProgress = value
                    }
                    pageStack.removeAt(pageStack.lastIndex)
                    pageProgress = 0f
                } catch (_: CancellationException) {
                    // 取消：滑回原位
                    animate(pageProgress, 0f, animationSpec = tween(250)) { value, _ ->
                        pageProgress = value
                    }
                }
            }

            // === 胶囊导航栏（高斯模糊底座） ===
            if (pageStack.isEmpty()) {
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
        } // Scaffold content
        } // WindowNavigationEventScope
    }
}
