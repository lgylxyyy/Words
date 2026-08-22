package com.words.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

/**
 * Words 主题。
 *
 * @param themeMode system / light / dark —— 对应设置页「深色模式」三档
 * @param content 应用内容
 */
@Composable
fun WordsTheme(
    themeMode: String,
    content: @Composable () -> Unit
) {
    val controller = remember(themeMode) {
        ThemeController(
            colorSchemeMode = when (themeMode) {
                "dark" -> ColorSchemeMode.Dark
                "light" -> ColorSchemeMode.Light
                else -> ColorSchemeMode.System
            }
        )
    }
    MiuixTheme(controller = controller) {
        content()
    }
}
