package com.words.ui.screen.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.words.di.AppViewModelProvider
import com.words.viewmodel.WordBookViewModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ConvertFile
import top.yukonga.miuix.kmp.icon.extended.Notes
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 词书管理三级页面：词书列表 + 导入按钮。
 */
@Composable
fun WordBookPage(
    onBack: () -> Unit
) {
    val viewModel: WordBookViewModel = viewModel(factory = AppViewModelProvider.Factory)
    val books by viewModel.books.collectAsState()

    SettingsSubPage(title = "词书管理", onBack = onBack) {
        Spacer(modifier = Modifier.height(4.dp))

        Card {
            if (books.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "还没有词书",
                        style = MiuixTheme.textStyles.body1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                    Text(
                        text = "点击下方按钮导入 Excel 词书",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
            } else {
                books.forEach { book ->
                    ArrowPreference(
                        title = book.name,
                        summary = "${book.totalGroups} 组",
                        startAction = {
                            Icon(MiuixIcons.Notes, null, Modifier.padding(end = 16.dp))
                        },
                        onClick = { /* Phase 4：进入词书学习/管理 */ }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 导入按钮
        Card {
            ArrowPreference(
                title = "导入词书",
                summary = "支持 .xlsx / .xls 格式",
                startAction = {
                    Icon(MiuixIcons.ConvertFile, null, Modifier.padding(end = 16.dp))
                },
                onClick = { viewModel.importFromFile() }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
