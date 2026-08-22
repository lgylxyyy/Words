package com.words.ui.screen.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.words.BuildConfig
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 关于二级页面：应用名 + 版本号、GitHub 仓库、作者、开源许可。
 */
@Composable
fun AboutPage(
    onBack: () -> Unit
) {
    SettingsSubPage(title = "关于", onBack = onBack) {
        Spacer(modifier = Modifier.height(8.dp))

        // 应用名称 + 版本号
        Card {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Words",
                    style = MiuixTheme.textStyles.title1,
                    color = MiuixTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // GitHub 仓库 + 作者 + 开源许可
        Card {
            ArrowPreference(
                title = "GitHub 仓库",
                summary = "lgylxyyy/Words",
                onClick = { /* Phase 8：打开浏览器 */ }
            )
            ArrowPreference(
                title = "作者",
                summary = "安遥 Justup No.",
                onClick = { /* 暂无操作 */ }
            )
            ArrowPreference(
                title = "开源许可",
                summary = "查看本项目使用的开源库",
                onClick = { /* Phase 8：开源许可列表 */ }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
