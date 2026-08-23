package com.words.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.words.di.AppViewModelProvider
import com.words.data.local.entity.WordEntryEntity
import com.words.data.repository.StudyGroup
import com.words.ui.tts.rememberWordTts
import com.words.viewmodel.StudyUiState
import com.words.viewmodel.StudyViewModel
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Favorites
import top.yukonga.miuix.kmp.icon.extended.FavoritesFill
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.basic.TextField
import androidx.compose.foundation.text.input.TextFieldState
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 学习页（按组展示 + 点击发音 + 收藏 + 上一词/下一词导航）。
 */
@Composable
fun StudyScreen(
    onClose: () -> Unit,
    viewModel: StudyViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.state.collectAsState()

    when {
        state.isLoading -> LoadingScreen(onClose)
        state.noBook -> NoBookScreen(onClose)
        state.isFinished -> FinishedScreen(state, onClose)
        else -> StudyGroupScreen(state, viewModel, onClose)
    }
}

@Composable
private fun StudyScaffold(
    onClose: () -> Unit,
    title: String,
    content: @Composable (ColumnScope) -> Unit
) {
    val scrollBehavior = MiuixScrollBehavior(state = rememberTopAppBarState())
    Scaffold(
        topBar = {
            TopAppBar(
                title = title,
                largeTitle = title,
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(MiuixIcons.Close, contentDescription = "关闭")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            content(this)
        }
    }
}

@Composable
private fun LoadingScreen(onClose: () -> Unit) {
    StudyScaffold(onClose, "学习") {
        Spacer(modifier = Modifier.height(64.dp))
        Text(
            text = "正在加载…",
            style = MiuixTheme.textStyles.body1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun NoBookScreen(onClose: () -> Unit) {
    StudyScaffold(onClose, "学习") {
        Spacer(modifier = Modifier.height(64.dp))
        Text(
            text = "还没有词书",
            style = MiuixTheme.textStyles.title3,
            color = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "请先在「设置 → 词书管理」导入词书",
            style = MiuixTheme.textStyles.footnote1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun StudyGroupScreen(
    state: StudyUiState,
    viewModel: StudyViewModel,
    onClose: () -> Unit
) {
    val speak = rememberWordTts()
    val group = state.groups.getOrNull(state.currentGroupIndex)
    val isFirst = viewModel.isFirstGroup
    val isLast = viewModel.isLastGroup

    // 起止组显示范围（1-based）
    val displayStart = state.startGroup + 1
    val displayEnd = state.startGroup + state.groups.size

    // 范围编辑对话框
    var showRangeDialog by remember { mutableStateOf(false) }
    var rangeStartValue by remember { mutableStateOf("") }
    var rangeEndValue by remember { mutableStateOf("") }

    // 不用 Scaffold（会 fillMaxSize 把按钮挤出去），手动布局
    Column(modifier = Modifier.fillMaxSize()) {
        // 顶部标题栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(MiuixIcons.Close, contentDescription = "关闭")
            }
            Text(
                text = "学习",
                style = MiuixTheme.textStyles.title1,
                color = MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 4.dp)
            )
        }

        // 中间可滚动内容
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            if (group != null) {
                Spacer(modifier = Modifier.height(8.dp))
                // 进度指示（可点击弹出范围编辑）
                Text(
                    text = "${displayStart}组~${displayEnd}组",
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            rangeStartValue = displayStart.toString()
                        rangeEndValue = displayEnd.toString()
                            showRangeDialog = true
                        },
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))

                // 单词组卡片
                StudyGroupCard(
                    group = group,
                    onSpeak = speak,
                    favoriteWordIds = state.favoriteWordIds,
                    onToggleFavorite = { entry ->
                        viewModel.toggleFavorite(entry.id, entry.word, entry.phonetic, entry.definition)
                    }
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // 底部固定按钮区域（留出底部导航栏空间）
        if (group != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .padding(bottom = 72.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (!isFirst) {
                    Button(
                        onClick = { viewModel.prevGroup() },
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        cornerRadius = androidx.compose.ui.unit.Dp(16f),
                        colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(
                            color = MiuixTheme.colorScheme.surfaceVariant,
                            contentColor = MiuixTheme.colorScheme.onSurface
                        )
                    ) {
                        Text(
                            text = "上一词",
                            style = MiuixTheme.textStyles.body1,
                            color = MiuixTheme.colorScheme.onSurface
                        )
                    }
                }

                Button(
                    onClick = { viewModel.nextGroup() },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    cornerRadius = androidx.compose.ui.unit.Dp(16f),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(
                        color = MiuixTheme.colorScheme.primary,
                        contentColor = MiuixTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = if (isLast) "重新开始" else "下一词",
                        style = MiuixTheme.textStyles.body1,
                        color = MiuixTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }

    // 范围编辑对话框
    OverlayDialog(
        show = showRangeDialog,
        title = "学习范围",
        onDismissRequest = { showRangeDialog = false }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "共 ${state.totalGroupsInBook} 组，输入起始和终止组数",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "起始组",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
            Spacer(modifier = Modifier.height(4.dp))
            androidx.compose.foundation.text.BasicTextField(
                value = rangeStartValue,
                onValueChange = { rangeStartValue = it.filter { c -> c.isDigit() } },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp, horizontal = 16.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                textStyle = MiuixTheme.textStyles.body1.copy(color = MiuixTheme.colorScheme.onSurface)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "终止组",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
            Spacer(modifier = Modifier.height(4.dp))
            androidx.compose.foundation.text.BasicTextField(
                value = rangeEndValue,
                onValueChange = { rangeEndValue = it.filter { c -> c.isDigit() } },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp, horizontal = 16.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                textStyle = MiuixTheme.textStyles.body1.copy(color = MiuixTheme.colorScheme.onSurface)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row {
                Button(
                    onClick = { showRangeDialog = false },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    cornerRadius = androidx.compose.ui.unit.Dp(14f),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(
                        color = MiuixTheme.colorScheme.surfaceVariant,
                        contentColor = MiuixTheme.colorScheme.onSurface
                    )
                ) {
                    Text(text = "取消", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurface)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Button(
                    onClick = {
                        val s = rangeStartValue.toIntOrNull() ?: displayStart
                        val e = rangeEndValue.toIntOrNull() ?: displayEnd
                        viewModel.reloadRange(s, e)
                        showRangeDialog = false
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    cornerRadius = androidx.compose.ui.unit.Dp(14f),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(
                        color = MiuixTheme.colorScheme.primary,
                        contentColor = MiuixTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(text = "确定", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onPrimary)
                }
            }
        }
    }
}

/**
 * 学习模式单词组卡片：显示整组所有单词。
 */
@Composable
private fun StudyGroupCard(
    group: StudyGroup,
    onSpeak: (String) -> Unit,
    favoriteWordIds: Set<Long>,
    onToggleFavorite: (com.words.data.local.entity.WordEntryEntity) -> Unit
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
                StudyWordItem(
                    entry = entry,
                    onSpeak = onSpeak,
                    isFavorite = entry.id in favoriteWordIds,
                    onToggleFavorite = { onToggleFavorite(entry) }
                )
            }
        }
    }
}

/**
 * 学习模式单词行：点击单词播放发音，音标+释义合并一行。
 */
@Composable
private fun StudyWordItem(
    entry: WordEntryEntity,
    onSpeak: (String) -> Unit,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            // 单词行：单词（可点击发音）+ 派生标签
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
            // 音标 + 释义合并一行
            val detailLine = listOf(entry.phonetic, entry.definition)
                .filter { it.isNotBlank() }
                .joinToString("  ")
            if (detailLine.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = detailLine,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
        }
        // 收藏按钮
        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (isFavorite) MiuixIcons.FavoritesFill else MiuixIcons.Favorites,
                contentDescription = if (isFavorite) "取消收藏" else "收藏",
                modifier = Modifier.size(20.dp),
                tint = if (isFavorite) MiuixTheme.colorScheme.onSurface
                else MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
        }
    }
}

@Composable
private fun FinishedScreen(
    state: StudyUiState,
    onClose: () -> Unit
) {
    StudyScaffold(onClose, "学习完成") {
        Spacer(modifier = Modifier.height(64.dp))
        Text(
            text = "本组学习完成！",
            style = MiuixTheme.textStyles.title1,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "共 ${state.groups.size} 组 · ${state.groups.sumOf { it.entries.size }} 词",
            style = MiuixTheme.textStyles.body1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(40.dp))
        Button(
            onClick = onClose,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            cornerRadius = androidx.compose.ui.unit.Dp(16f),
            colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(
                color = MiuixTheme.colorScheme.primary,
                contentColor = MiuixTheme.colorScheme.onPrimary
            )
        ) {
            Text(
                text = "完成",
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onPrimary
            )
        }
    }
}
