package com.words.ui.screen.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.words.di.AppViewModelProvider
import com.words.viewmodel.WordBookViewModel
import com.words.viewmodel.WordBookViewModel.ImportState
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.ArrowRight
import top.yukonga.miuix.kmp.icon.extended.ConvertFile
import top.yukonga.miuix.kmp.icon.extended.Notes
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 词书管理三级页面：
 * - 顶部：导入词书（无小标题）
 * - 下方：选择词书（SmallTitle 小标题）+ 词书列表
 *
 * 词书卡片：点卡片=设为当前，点三角=进入详情。
 * 统计显示：组数==词数只显示词数，否则"组 · 词"。
 */
@Composable
fun WordBookPage(
    onBack: () -> Unit,
    onOpenDetail: (Long) -> Unit,
    viewModel: WordBookViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val books by viewModel.books.collectAsState()
    val bookStats by viewModel.bookStats.collectAsState()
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
                viewModel.importExcel(bytes)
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
        SmallTitle(text = "选择词书", insideMargin = PaddingValues(start = 14.dp, top = 16.dp, bottom = 8.dp))
        if (books.isEmpty()) {
            Card {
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
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                books.forEach { book ->
                    val stat = bookStats[book.id]
                    val statsText = when {
                        stat == null -> "${book.totalGroups} 组"
                        stat.groups == stat.words -> "${stat.words} 词"
                        else -> "${stat.groups} 组 · ${stat.words} 词"
                    }
                    BookCard(
                        name = book.name,
                        statsText = statsText,
                        isCurrent = book.isCurrent,
                        onSetCurrent = { viewModel.setCurrent(book.id) },
                        onOpenDetail = { onOpenDetail(book.id) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun BookCard(
    name: String,
    statsText: String,
    isCurrent: Boolean,
    onSetCurrent: () -> Unit,
    onOpenDetail: () -> Unit
) {
    Card(
        cornerRadius = androidx.compose.ui.unit.Dp(16f),
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onSetCurrent
                )
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                MiuixIcons.Notes,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = name,
                        style = MiuixTheme.textStyles.body1,
                        color = MiuixTheme.colorScheme.onSurface
                    )
                    if (isCurrent) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.12f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "当前",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MiuixTheme.colorScheme.primary
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = statsText,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
            // 与设置页 ArrowPreference 的三角一致：细箭头 10×16dp，右边缘距卡片 16dp
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onOpenDetail
                    )
            ) {
                Icon(
                    MiuixIcons.Basic.ArrowRight,
                    contentDescription = "详情",
                    modifier = Modifier
                        .size(width = 10.dp, height = 16.dp)
                        .align(Alignment.CenterEnd),
                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions
                )
            }
        }
    }
}
