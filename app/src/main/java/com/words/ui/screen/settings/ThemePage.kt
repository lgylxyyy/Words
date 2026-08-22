package com.words.ui.screen.settings

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.words.di.AppViewModelProvider
import com.words.viewmodel.StudySettingsViewModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.preference.RadioButtonPreference

/**
 * 深色模式二级页面：关闭 / 跟随系统 / 开启（三档单选）。
 */
@Composable
fun ThemePage(
    onBack: () -> Unit,
    viewModel: StudySettingsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val settings by viewModel.settings.collectAsState()
    val current = settings
    val mode = current?.themeMode ?: "system"

    SettingsSubPage(title = "深色模式", onBack = onBack) {
        Spacer(modifier = Modifier.height(4.dp))
        Card {
            RadioButtonPreference(
                title = "关闭",
                summary = "始终使用浅色模式",
                selected = mode == "light",
                onClick = { viewModel.setThemeMode("light") }
            )
            RadioButtonPreference(
                title = "跟随系统",
                summary = "随系统外观自动切换",
                selected = mode == "system",
                onClick = { viewModel.setThemeMode("system") }
            )
            RadioButtonPreference(
                title = "开启",
                summary = "始终使用深色模式",
                selected = mode == "dark",
                onClick = { viewModel.setThemeMode("dark") }
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}
