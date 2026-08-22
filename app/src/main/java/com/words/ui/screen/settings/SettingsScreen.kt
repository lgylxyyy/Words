package com.words.ui.screen.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Favorites
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Playlist
import top.yukonga.miuix.kmp.icon.extended.Theme
import top.yukonga.miuix.kmp.icon.extended.Translate
import top.yukonga.miuix.kmp.icon.extended.Tune
import top.yukonga.miuix.kmp.icon.extended.VolumeUp
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 设置页（底部导航 Tab 3）：5 张卡片。
 *
 * 卡片结构（与 icon-preview.html 一致）：
 * 1. 词书管理（Translate）→ 三级页面
 * 2. 学习设置（Playlist/Tune/VolumeUp）→ 二级页面
 * 3. 生词本（Favorites）→ 直接跳转生词本
 * 4. 深色模式（Theme）→ 二级页面
 * 5. 关于（Info）→ 二级页面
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
    val groups = current?.groupsPerSession?.let { "$it 组/次" } ?: "20 组/次"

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

            // 卡片 1：词书管理
            Card {
                ArrowPreference(
                    title = "词书管理",
                    summary = "导入和管理背诵词书",
                    startAction = { Icon(MiuixIcons.Translate, null, Modifier.padding(end = 16.dp)) },
                    onClick = { onNavigateTo(Routes.SETTINGS_WORD_BOOK) }
                )
            }

            // 卡片 2：学习设置（含三行）
            Card {
                ArrowPreference(
                    title = "每次学习组数",
                    summary = "当前：$groups",
                    startAction = { Icon(MiuixIcons.Playlist, null, Modifier.padding(end = 16.dp)) },
                    onClick = { onNavigateTo(Routes.SETTINGS_STUDY) }
                )
                ArrowPreference(
                    title = "默认学习模式",
                    summary = "当前：$mode",
                    startAction = { Icon(MiuixIcons.Tune, null, Modifier.padding(end = 16.dp)) },
                    onClick = { onNavigateTo(Routes.SETTINGS_STUDY) }
                )
                ArrowPreference(
                    title = "发音设置",
                    summary = "当前：$accent",
                    startAction = { Icon(MiuixIcons.VolumeUp, null, Modifier.padding(end = 16.dp)) },
                    onClick = { onNavigateTo(Routes.SETTINGS_STUDY) }
                )
            }

            // 卡片 3：生词本
            Card {
                ArrowPreference(
                    title = "生词本",
                    summary = "管理和背诵收藏的单词",
                    startAction = { Icon(MiuixIcons.Favorites, null, Modifier.padding(end = 16.dp)) },
                    onClick = { onNavigateTo(Routes.SAVED_WORDS) }
                )
            }

            // 卡片 4：深色模式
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

            // 卡片 5：关于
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
