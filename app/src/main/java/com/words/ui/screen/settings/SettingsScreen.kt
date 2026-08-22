package com.words.ui.screen.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.words.di.AppViewModelProvider
import com.words.ui.navigation.Routes
import com.words.viewmodel.StudySettingsViewModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Favorites
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Theme
import top.yukonga.miuix.kmp.icon.extended.Translate
import top.yukonga.miuix.kmp.icon.extended.Tune
import top.yukonga.miuix.kmp.preference.ArrowPreference

/**
 * 设置页（澎湃OS 设置范式）：
 * 分组小标题（SmallTitle）在卡片外，同一分组所有条目放在同一个 Card。
 *
 * 分组结构：
 * 词书 → 词书管理
 * 学习 → 学习设置（合并条目，Tune 图标）、生词本
 * 个性化 → 深色模式
 * 关于 → 关于
 */
@Composable
fun SettingsScreen(
    onNavigateTo: (String) -> Unit,
    onBack: () -> Unit
) {
    val settingsViewModel: StudySettingsViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val settings by settingsViewModel.settings.collectAsState()
    val current = settings

    val accent = current?.accent?.let { if (it == "british") "英式发音" else "美式发音" } ?: "美式发音"
    val mode = current?.studyMode?.let {
        when (it) {
            "choice" -> "选义"
            "spelling" -> "拼写"
            else -> "阅读"
        }
    } ?: "阅读"
    val groups = current?.groupsPerSession?.let { "$it 组" } ?: "20 组"

    Scaffold(
        topBar = {
            SmallTopAppBar(title = "设置")
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // ── 分组：词书 ──
            SmallTitle(text = "词书")
            Card {
                ArrowPreference(
                    title = "词书管理",
                    summary = "导入和管理背诵词书",
                    startAction = { Icon(MiuixIcons.Translate, null, Modifier.padding(end = 16.dp)) },
                    onClick = { onNavigateTo(Routes.SETTINGS_WORD_BOOK) }
                )
            }

            // ── 分组：学习 ──
            SmallTitle(text = "学习")
            Card {
                // 学习设置（合并条目：组数 / 模式 / 发音，Tune 图标）
                ArrowPreference(
                    title = "学习设置",
                    summary = "$groups · $mode · $accent",
                    startAction = { Icon(MiuixIcons.Tune, null, Modifier.padding(end = 16.dp)) },
                    onClick = { onNavigateTo(Routes.SETTINGS_STUDY) }
                )
                // 生词本
                ArrowPreference(
                    title = "生词本",
                    summary = "管理和背诵收藏的单词",
                    startAction = { Icon(MiuixIcons.Favorites, null, Modifier.padding(end = 16.dp)) },
                    onClick = { onNavigateTo(Routes.SAVED_WORDS) }
                )
            }

            // ── 分组：个性化 ──
            SmallTitle(text = "个性化")
            Card {
                ArrowPreference(
                    title = "深色模式",
                    summary = when (current?.themeMode ?: "system") {
                        "dark" -> "开启"
                        "light" -> "关闭"
                        else -> "跟随系统"
                    },
                    startAction = { Icon(MiuixIcons.Theme, null, Modifier.padding(end = 16.dp)) },
                    onClick = { onNavigateTo(Routes.SETTINGS_THEME) }
                )
            }

            // ── 分组：关于 ──
            SmallTitle(text = "关于")
            Card {
                ArrowPreference(
                    title = "关于",
                    summary = "Words · 安遥 Justup No.",
                    startAction = { Icon(MiuixIcons.Info, null, Modifier.padding(end = 16.dp)) },
                    onClick = { onNavigateTo(Routes.SETTINGS_ABOUT) }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
