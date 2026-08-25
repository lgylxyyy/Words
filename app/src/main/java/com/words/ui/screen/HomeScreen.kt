package com.words.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.words.di.AppViewModelProvider
import com.words.viewmodel.HomeViewModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Edit
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/**
 * 首页（HomeScreen）：居中大按钮「学习」「复习」。
 *
 * 设计规范（v4.2 6.1）：
 * - 无问候语、无多余文字，内容垂直+水平居中
 * - 学习/复习两个大按钮垂直排列，间距 20dp
 * - 按钮宽 200dp 高 56dp 圆角 16dp，primary 填充 + 白色文字
 * - 点击反馈用 pressScale（无涟漪）——MIUIX Card(pressFeedbackType=Sink)
 */
@Composable
fun HomeScreen(
    onNavigateTo: (String) -> Unit = {},
    viewModel: HomeViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val books by viewModel.books.collectAsState()
    val savedCount by viewModel.savedWordCount.collectAsState()
    val activeBook = books.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // 当前词书（v4.1：仅多本书时显示，点击切换）
        if (books.size > 1) {
            Text(
                text = activeBook?.name ?: "选择词书",
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(bottom = 32.dp)
            )
        } else if (books.isEmpty()) {
            Text(
                text = "还没有词书，去设置里导入",
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(bottom = 32.dp)
            )
        }

        // 学习按钮（大，居中）
        HomeActionButton(
            icon = MiuixIcons.Edit,
            label = "学习",
            onClick = {
                onNavigateTo(com.words.ui.navigation.Routes.STUDY)
            }
        )

        Spacer(modifier = Modifier.height(20.dp))

        // 复习按钮（大，居中）
        HomeActionButton(
            icon = MiuixIcons.Refresh,
            label = "复习",
            onClick = {
                onNavigateTo(com.words.ui.navigation.Routes.REVIEW)
            }
        )

        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = "生词本：$savedCount 个单词",
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
    }
}

@Composable
private fun HomeActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        cornerRadius = androidx.compose.ui.unit.Dp(16f),
        insideMargin = PaddingValues(0.dp),
        pressFeedbackType = PressFeedbackType.Sink,
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.primary,
            contentColor = MiuixTheme.colorScheme.onPrimary
        )
    ) {
        Row(
            modifier = Modifier
                .size(width = 200.dp, height = 56.dp)
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(22.dp),
                tint = MiuixTheme.colorScheme.onPrimary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onPrimary
            )
        }
    }
}
