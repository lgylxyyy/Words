package com.words.ui.screen.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.words.di.AppViewModelProvider
import com.words.viewmodel.WordBookViewModel
import com.words.viewmodel.WordBookViewModel.ImportState
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ConvertFile
import top.yukonga.miuix.kmp.icon.extended.Notes
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 查询 SAF 文件的显示名称（DISPLAY_NAME），回退到文档 ID。
 */
private fun queryDisplayName(context: android.content.Context, uri: Uri): String {
    return try {
        context.contentResolver.query(
            uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getString(0) ?: "词书"
            } else {
                "词书"
            }
        } ?: "词书"
    } catch (_: Exception) {
        "词书"
    }
}

/**
 * 词书管理三级页面：
 * - 顶部：导入词书（无小标题）
 * - 下方：选择词书（SmallTitle 小标题）+ 词书列表
 */
@Composable
fun WordBookPage(
    onBack: () -> Unit,
    viewModel: WordBookViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val books by viewModel.books.collectAsState()
    val importState by viewModel.importState.collectAsState()
    val context = LocalContext.current

    // 文件选择器（SAF，支持 .xlsx / .xls）
    val fileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            // 同步读完字节后再关流，避免异步解析时流已关闭（Stream Closed Bug）
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val bytes = stream.readBytes()
                viewModel.importExcel(bytes, queryDisplayName(context, uri))
            }
        }
    }

    // 导入成功后重置状态
    LaunchedEffect(importState) {
        if (importState is ImportState.Success) {
            kotlinx.coroutines.delay(1500)
            viewModel.resetImportState()
        }
    }

    SettingsSubPage(title = "词书管理", onBack = onBack) {
        Spacer(modifier = Modifier.height(4.dp))

        // ── 导入词书（顶部，无小标题）──
        Card {
            ArrowPreference(
                title = "导入词书",
                summary = when (importState) {
                    is ImportState.Importing -> "正在解析…"
                    is ImportState.Success -> "✓ ${(importState as ImportState.Success).bookName} 导入成功"
                    is ImportState.Error -> "解析失败，请检查文件格式后重试"
                    else -> "支持 .xlsx / .xls 格式"
                },
                startAction = {
                    Icon(MiuixIcons.ConvertFile, null, Modifier.padding(end = 16.dp))
                },
                onClick = {
                    if (importState !is ImportState.Importing) {
                        fileLauncher.launch(
                            arrayOf(
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                "application/vnd.ms-excel"
                            )
                        )
                    }
                }
            )
        }

        // ── 选择词书（小标题）──
        SmallTitle(text = "选择词书")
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
                        text = "点击上方按钮导入 Excel 词书",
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

        Spacer(modifier = Modifier.height(16.dp))
    }
}
