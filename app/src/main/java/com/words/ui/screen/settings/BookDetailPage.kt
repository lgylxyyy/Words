package com.words.ui.screen.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.words.di.AppViewModelProvider
import com.words.data.local.entity.GroupWithEntries
import com.words.data.local.entity.WordEntryEntity
import com.words.ui.component.LargeTitleSubPage
import com.words.viewmodel.BookDetailViewModel
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Favorites
import top.yukonga.miuix.kmp.icon.extended.FavoritesFill
import top.yukonga.miuix.kmp.icon.extended.More
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 词书详情页：
 * - 标题 = 词书名（右上角三个点菜单：重命名/设为当前/导出/删除进度/删除）
 * - 内容 = 书内全部单词卡片（主词+派生词同卡），每个单词可单独收藏
 */
@Composable
fun BookDetailPage(
    bookId: Long,
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    viewModel: BookDetailViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(bookId) { viewModel.load(bookId) }
    LaunchedEffect(state.isDeleted) {
        if (state.isDeleted) onDeleted()
    }

    var showMenu by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showDeleteProgress by remember { mutableStateOf(false) }
    var showDeleteBook by remember { mutableStateOf(false) }
    val renameState = remember { TextFieldState() }

    // 导出：SAF 选择保存位置
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        )
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.exportBook { bytes ->
                context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
            }
        }
    }

    LargeTitleSubPage(
        title = state.bookName,
        onBack = onBack,
        actions = {
            IconButton(onClick = { showMenu = true }) {
                Icon(
                    MiuixIcons.More,
                    contentDescription = "更多",
                    modifier = Modifier.size(22.dp),
                    tint = MiuixTheme.colorScheme.onSurface
                )
            }
        }
    ) {
        Spacer(modifier = Modifier.height(4.dp))

        if (state.isLoading) {
            Text(
                text = "正在加载…",
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
        } else {
            state.groups.forEach { group ->
                WordGroupCard(
                    group = group,
                    isFavorite = { wordId -> wordId in state.favoriteWordIds },
                    onToggleFavorite = { viewModel.toggleFavorite(it) }
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }

    // === 三个点菜单（底部弹层） ===
    OverlayBottomSheet(
        show = showMenu,
        title = state.bookName,
        onDismissRequest = { showMenu = false }
    ) {
        Column {
            MenuRow("重命名") { showMenu = false; showRename = true }
            MenuRow("设为当前") { viewModel.setCurrent(); showMenu = false }
            MenuRow("导出") {
                showMenu = false
                exportLauncher.launch("${state.bookName}.xlsx")
            }
            MenuRow("删除进度") { showMenu = false; showDeleteProgress = true }
            MenuRow("删除词书", color = MiuixTheme.colorScheme.error) {
                showMenu = false
                showDeleteBook = true
            }
        }
    }

    // === 重命名对话框（≤10 字符） ===
    OverlayDialog(
        show = showRename,
        title = "重命名",
        onDismissRequest = { showRename = false }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            TextField(
                state = renameState,
                label = "词书名（最多 10 字）",
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row {
                DialogButton(
                    "取消",
                    color = MiuixTheme.colorScheme.secondaryVariant,
                    onClick = { showRename = false },
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(12.dp))
                DialogButton(
                    "确定",
                    color = MiuixTheme.colorScheme.primary,
                    onClick = {
                        viewModel.rename(renameState.text.toString().trim().take(10))
                        showRename = false
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    // === 删除进度确认 ===
    OverlayDialog(
        show = showDeleteProgress,
        title = "删除进度",
        summary = "将清空该词书的学习进度，词书本身保留。",
        onDismissRequest = { showDeleteProgress = false }
    ) {
        Row {
            DialogButton(
                "取消",
                color = MiuixTheme.colorScheme.secondaryVariant,
                onClick = { showDeleteProgress = false },
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(12.dp))
            DialogButton(
                "删除",
                color = MiuixTheme.colorScheme.error,
                onClick = {
                    viewModel.deleteProgress()
                    showDeleteProgress = false
                },
                modifier = Modifier.weight(1f)
            )
        }
    }

    // === 删除词书确认 ===
    OverlayDialog(
        show = showDeleteBook,
        title = "删除词书",
        summary = "将删除该书全部单词、进度与生词，且无法恢复。",
        onDismissRequest = { showDeleteBook = false }
    ) {
        Row {
            DialogButton(
                "取消",
                color = MiuixTheme.colorScheme.secondaryVariant,
                onClick = { showDeleteBook = false },
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(12.dp))
            DialogButton(
                "删除",
                color = MiuixTheme.colorScheme.error,
                onClick = {
                    viewModel.deleteBook()
                    showDeleteBook = false
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MenuRow(text: String, color: Color = MiuixTheme.colorScheme.onSurface, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.body1,
            color = color
        )
    }
}

@Composable
private fun DialogButton(
    label: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        cornerRadius = androidx.compose.ui.unit.Dp(14f),
        colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(
            color = color,
            contentColor = MiuixTheme.colorScheme.onPrimary
        )
    ) {
        Text(text = label, style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onPrimary)
    }
}

@Composable
private fun WordGroupCard(
    group: GroupWithEntries,
    isFavorite: (Long) -> Boolean,
    onToggleFavorite: (WordEntryEntity) -> Unit
) {
    Card(
        cornerRadius = androidx.compose.ui.unit.Dp(16f),
        insideMargin = PaddingValues(horizontal = 20.dp, vertical = 4.dp)
    ) {
        Column {
            group.entries.forEachIndexed { index, entry ->
                if (index > 0) {
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.5.dp)
                            .background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.12f))
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = entry.word,
                                style = MiuixTheme.textStyles.body1,
                                fontWeight = if (entry.isMainWord) FontWeight.Bold else FontWeight.Normal,
                                color = MiuixTheme.colorScheme.onSurface
                            )
                            if (!entry.isMainWord) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "派生",
                                    fontSize = 10.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                                )
                            }
                        }
                        if (entry.phonetic.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = entry.phonetic,
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = entry.definition,
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { onToggleFavorite(entry) }) {
                        Icon(
                            imageVector = if (isFavorite(entry.id)) MiuixIcons.FavoritesFill else MiuixIcons.Favorites,
                            contentDescription = if (isFavorite(entry.id)) "取消收藏" else "收藏",
                            modifier = Modifier.size(20.dp),
                            tint = if (isFavorite(entry.id)) {
                                MiuixTheme.colorScheme.primary
                            } else {
                                MiuixTheme.colorScheme.onSurfaceVariantSummary
                            }
                        )
                    }
                }
            }
        }
    }
}
