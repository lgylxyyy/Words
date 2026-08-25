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
import com.words.ui.component.LargeTitleSubPage
import com.words.ui.navigation.Routes
import com.words.viewmodel.StudySettingsViewModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Favorites
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Reply
import top.yukonga.miuix.kmp.icon.extended.Theme
import top.yukonga.miuix.kmp.icon.extended.Translate
import top.yukonga.miuix.kmp.icon.extended.Tune
import top.yukonga.miuix.kmp.preference.ArrowPreference

/**
 * 设置页（底部导航 Tab 3）：所有条目独立卡片，无分组小标题。
 *
 * 条目列表：
 * 1. 词书管理（Translate）
 * 2. 学习设置（Tune，合并条目）
 * 3. 生词本（Favorites）
 * 4. 深色模式（Theme）
 * 5. 关于（Info）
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

    LargeTitleSubPage(title = "设置", onBack = onBack, showBackButton = false) {
        Spacer(modifier = Modifier.height(4.dp))

        // 词书管理
        Card {
            ArrowPreference(
                title = "词书管理",
                summary = "导入和管理背诵词书",
                startAction = { Icon(MiuixIcons.Translate, null, Modifier.padding(end = 16.dp)) },
                onClick = { onNavigateTo(Routes.SETTINGS_WORD_BOOK) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 学习设置（合并条目：组数 / 模式 / 发音，Tune 图标）
        Card {
            ArrowPreference(
                title = "学习设置",
                summary = "$groups · $mode · $accent",
                startAction = { Icon(MiuixIcons.Tune, null, Modifier.padding(end = 16.dp)) },
                onClick = { onNavigateTo(Routes.SETTINGS_STUDY) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 生词本
        Card {
            ArrowPreference(
                title = "生词本",
                summary = "管理和背诵收藏的单词",
                startAction = { Icon(MiuixIcons.Favorites, null, Modifier.padding(end = 16.dp)) },
                onClick = { onNavigateTo(Routes.SAVED_WORDS) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 通知管理
        Card {
            ArrowPreference(
                title = "通知管理",
                summary = "学习提醒通知与每日提醒时间",
                startAction = { Icon(MiuixIcons.Reply, null, Modifier.padding(end = 16.dp)) },
                onClick = { onNavigateTo(Routes.SETTINGS_NOTIFICATION) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 深色模式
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

        Spacer(modifier = Modifier.height(12.dp))

        // 关于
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
