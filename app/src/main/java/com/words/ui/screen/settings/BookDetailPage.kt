package com.words.ui.screen.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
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
import top.yukonga.miuix.kmp.basic.DropdownDefaults
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Favorites
import top.yukonga.miuix.kmp.icon.extended.FavoritesFill
import top.yukonga.miuix.kmp.icon.extended.More
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.words.ui.tts.rememberWordTts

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
    val speak = rememberWordTts()

    // 预热弹窗测量：ListPopupLayout 的 parentBounds/尺寸首次打开才测量（晚一帧），
    // 动画已启动导致首次弹出闪烁。这里把弹窗渲染到屏外完成一次测量（不可见），
    // 之后每次弹出都平滑、无闪烁。
    var menuWarmup by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        menuWarmup = true
        showMenu = true
        kotlinx.coroutines.delay(50)
        showMenu = false
        menuWarmup = false
    }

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
            // 三个点按钮 + 下拉菜单。菜单放在同一 Box 内，使 parentBounds=按钮本身，
            // 动画从顶部展开（右上角弹出），位置对齐按钮右上角。
            Box {
                IconButton(onClick = { showMenu = !showMenu }) {
                    Icon(
                        MiuixIcons.More,
                        contentDescription = "更多",
                        modifier = Modifier.size(22.dp),
                        tint = MiuixTheme.colorScheme.onSurface
                    )
                }
                OverlayListPopup(
                    show = showMenu,
                    enableWindowDim = false,
                    onDismissRequest = { showMenu = false },
                    renderInRootScaffold = true,
                    popupPositionProvider = remember {
                        object : PopupPositionProvider {
                            override fun calculatePosition(
                                anchorBounds: IntRect,
                                windowBounds: IntRect,
                                layoutDirection: LayoutDirection,
                                popupContentSize: IntSize,
                                popupMargin: IntRect,
                                alignment: PopupPositionProvider.Align,
                            ): IntOffset {
                                // 预热阶段渲染到屏外（不可见），只完成测量
                                if (menuWarmup) {
                                    return IntOffset(100000, 100000)
                                }
                                // 菜单右上角对齐三个点按钮右上角（"在三个点上"）
                                return IntOffset(
                                    x = anchorBounds.right - popupContentSize.width - popupMargin.right,
                                    y = anchorBounds.top + popupMargin.top
                                )
                            }

                            override fun getMargins(): PaddingValues = PaddingValues(8.dp)
                        }
                    }
                ) {
                    BookMenuItems(
                        onRename = { showMenu = false; showRename = true },
                        onSetCurrent = { showMenu = false; viewModel.setCurrent() },
                        onExport = {
                            showMenu = false
                            exportLauncher.launch("${state.bookName}.xlsx")
                        },
                        onDeleteProgress = { showMenu = false; showDeleteProgress = true },
                        onDeleteBook = { showMenu = false; showDeleteBook = true }
                    )
                }
            }
        },
        // 长列表懒加载：1287 组不一次性渲染，滚动时才组合（LazyColumn + 稳定 key）
        lazyContent = {
            item { Spacer(modifier = Modifier.height(4.dp)) }
            if (state.isLoading) {
                item {
                    Text(
                        text = "正在加载…",
                        style = MiuixTheme.textStyles.body1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
            } else {
                items(state.groups, key = { it.group.groupId }) { group ->
                    Column {
                        WordGroupCard(
                            group = group,
                            isFavorite = { wordId -> wordId in state.favoriteWordIds },
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            onSpeak = speak
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    )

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
                useLabelAsPlaceholder = true, // 输入时提示词不上浮，空时显示灰色提示
                inputTransformation = remember {
                    // 最多 10 字符：超过时拒绝该次输入（与 InputTransformation.maxLength 同款实现）
                    InputTransformation { if (length > 10) revertAllChanges() }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row {
                DialogButton(
                    "取消",
                    color = MiuixTheme.colorScheme.secondaryVariant,
                    contentColor = MiuixTheme.colorScheme.onSurface,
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
                contentColor = MiuixTheme.colorScheme.onSurface,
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
                contentColor = MiuixTheme.colorScheme.onSurface,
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

/**
 * 三个点下拉菜单内容（MIUIX 原生 DropdownImpl 样式）。
 */
@Composable
private fun BookMenuItems(
    onRename: () -> Unit,
    onSetCurrent: () -> Unit,
    onExport: () -> Unit,
    onDeleteProgress: () -> Unit,
    onDeleteBook: () -> Unit,
) {
    val menuColors = top.yukonga.miuix.kmp.basic.DropdownDefaults.dropdownColors()
    val menuItems = listOf(
        DropdownItem(text = "重命名", onClick = onRename),
        DropdownItem(text = "设为当前", onClick = onSetCurrent),
        DropdownItem(text = "导出", onClick = onExport),
        DropdownItem(text = "删除进度", onClick = onDeleteProgress),
        DropdownItem(text = "删除词书", onClick = onDeleteBook),
    )
    ListPopupColumn {
        menuItems.forEachIndexed { index, item ->
            DropdownImpl(
                item = item,
                optionSize = menuItems.size,
                isSelected = false,
                index = index,
                dropdownColors = menuColors,
                isFirst = index == 0,
                isLast = index == menuItems.lastIndex,
                onSelectedIndexChange = { item.onClick?.invoke() }
            )
        }
    }
}

@Composable
private fun DialogButton(
    label: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentColor: Color = MiuixTheme.colorScheme.onPrimary
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        cornerRadius = androidx.compose.ui.unit.Dp(14f),
        colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(
            color = color,
            contentColor = contentColor
        )
    ) {
        Text(text = label, style = MiuixTheme.textStyles.body1, color = contentColor)
    }
}

@Composable
private fun WordGroupCard(
    group: GroupWithEntries,
    isFavorite: (Long) -> Boolean,
    onToggleFavorite: (WordEntryEntity) -> Unit,
    onSpeak: (String) -> Unit = {}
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
                                color = MiuixTheme.colorScheme.onSurface,
                                modifier = Modifier.clickable { onSpeak(entry.word) }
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
                        // 音标 + 释义合并为一行，超长省略
                        val detailLine = listOf(entry.phonetic, entry.definition)
                            .filter { it.isNotBlank() }
                            .joinToString("  ")
                        if (detailLine.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = detailLine,
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = { onToggleFavorite(entry) }) {
                        Icon(
                            imageVector = if (isFavorite(entry.id)) MiuixIcons.FavoritesFill else MiuixIcons.Favorites,
                            contentDescription = if (isFavorite(entry.id)) "取消收藏" else "收藏",
                            modifier = Modifier.size(20.dp),
                            tint = if (isFavorite(entry.id)) {
                                // 收藏态用纯黑/纯白，与全应用图标配色一致（亮色=黑、暗色=白）
                                MiuixTheme.colorScheme.onSurface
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
