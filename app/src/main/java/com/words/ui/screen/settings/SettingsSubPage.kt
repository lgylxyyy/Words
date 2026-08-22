package com.words.ui.screen.settings

import androidx.compose.runtime.Composable
import com.words.ui.component.LargeTitleSubPage

/**
 * 设置二级/三级页面的通用外壳：大标题 + 返回按钮 + 内容。
 * 复用 [LargeTitleSubPage]（MIUIX TopAppBar 大标题模式 + ChevronBackward）。
 */
@Composable
fun SettingsSubPage(
    title: String,
    onBack: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    LargeTitleSubPage(title = title, onBack = onBack, content = content)
}
