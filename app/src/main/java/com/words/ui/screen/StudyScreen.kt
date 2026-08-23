package com.words.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import com.words.viewmodel.ChoiceResult
import com.words.viewmodel.SpellingResult
import com.words.viewmodel.StudyUiState
import com.words.viewmodel.StudyViewModel
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.icon.extended.Favorites
import top.yukonga.miuix.kmp.icon.extended.FavoritesFill
import top.yukonga.miuix.kmp.icon.extended.Notes
import top.yukonga.miuix.kmp.icon.extended.Rename
import top.yukonga.miuix.kmp.icon.extended.SelectAll
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.blur.Backdrop

// 三种学习模式
private const val MODE_READING = 0
private const val MODE_CHOICE = 1
private const val MODE_SPELLING = 2

private data class StudyMode(val id: Int, val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val studyModes = listOf(
    StudyMode(MODE_READING, "阅读", MiuixIcons.Notes),
    StudyMode(MODE_CHOICE, "选义", MiuixIcons.SelectAll),
    StudyMode(MODE_SPELLING, "拼写", MiuixIcons.Rename)
)

/**
 * 学习页（三种模式 + 点击发音 + 收藏 + 上一词/下一词导航）。
 */
@Composable
fun StudyScreen(
    onClose: () -> Unit,
    backdrop: Backdrop,
    viewModel: StudyViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.state.collectAsState()
    var selectedMode by remember { mutableIntStateOf(MODE_READING) }
    val currentTitle = studyModes[selectedMode].title

    // 切换模式时重新初始化
    LaunchedEffect(selectedMode) {
        if (selectedMode == MODE_CHOICE) {
            viewModel.initChoiceOptions()
        }
    }

    when {
        state.isLoading -> LoadingScreen(onClose, currentTitle)
        state.noBook -> NoBookScreen(onClose, currentTitle)
        state.isFinished -> FinishedScreen(state, onClose, currentTitle)
        else -> StudyGroupScreen(state, viewModel, onClose, currentTitle, backdrop, selectedMode) { selectedMode = it }
    }
}

/**
 * 与 LargeTitleSubPage 相同样式：Scaffold + TopAppBar（大标题 + 返回箭头）。
 * 特殊之处：底部有固定按钮，content 用 weight(1f)。
 */
@Composable
private fun StudyScaffold(
    onClose: () -> Unit,
    title: String,
    bottomBar: @Composable () -> Unit = {},
    content: @Composable () -> Unit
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
                        Icon(MiuixIcons.ChevronBackward, contentDescription = "返回")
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
        ) {
            // 内容区（weight(1f) 占满剩余空间）
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                content()
            }
            // 底部固定区域
            bottomBar()
        }
    }
}

@Composable
private fun LoadingScreen(onClose: () -> Unit, title: String) {
    StudyScaffold(onClose, title) {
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
private fun NoBookScreen(onClose: () -> Unit, title: String) {
    StudyScaffold(onClose, title) {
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
    onClose: () -> Unit,
    title: String,
    backdrop: Backdrop,
    selectedMode: Int,
    onModeSelected: (Int) -> Unit
) {
    val speak = rememberWordTts()
    val group = state.groups.getOrNull(state.currentGroupIndex)
    val isFirst = viewModel.isFirstGroup
    val isLast = viewModel.isLastGroup
    val displayStart = state.startGroup + 1
    val displayEnd = state.startGroup + state.groups.size

    var showRangeDialog by remember { mutableStateOf(false) }
    var rangeStartValue by remember { mutableStateOf("") }
    var rangeEndValue by remember { mutableStateOf("") }

    StudyScaffold(
        onClose = onClose,
        title = title,
        bottomBar = {
            // 底部：操作按钮 + 胶囊导航栏
            if (group != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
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
            // 底部胶囊导航栏（学习模式切换）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                StudyModeNavigationBar(
                    backdrop = backdrop,
                    selectedTab = selectedMode,
                    onTabSelected = onModeSelected
                )
            }
        }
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
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        rangeStartValue = displayStart.toString()
                        rangeEndValue = displayEnd.toString()
                        showRangeDialog = true
                    },
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(20.dp))

            // 根据模式显示不同内容
            when (selectedMode) {
                MODE_READING -> {
                    // 阅读模式：显示整组单词
                    StudyGroupCard(
                        group = group,
                        onSpeak = speak,
                        favoriteWordIds = state.favoriteWordIds,
                        onToggleFavorite = { entry ->
                            viewModel.toggleFavorite(entry.id, entry.word, entry.phonetic, entry.definition)
                        }
                    )
                }
                MODE_CHOICE -> {
                    // 选义模式：显示单词 + 4个选项
                    val word = viewModel.currentWord
                    if (word != null) {
                        StudyChoiceCard(
                            word = word,
                            options = state.choiceOptions,
                            correctIndex = state.choiceCorrectIndex,
                            result = state.choiceResult,
                            onSpeak = speak,
                            onChoose = { viewModel.chooseAnswer(it) },
                            onNext = { viewModel.choiceNext() }
                        )
                    }
                }
                MODE_SPELLING -> {
                    // 拼写模式：显示释义 + 输入框
                    val word = viewModel.currentWord
                    if (word != null) {
                        StudySpellingCard(
                            word = word,
                            input = state.spellingInput,
                            result = state.spellingResult,
                            onSpeak = speak,
                            onInputChange = { viewModel.updateSpellingInput(it) },
                            onSubmit = { viewModel.submitSpelling() },
                            onNext = { viewModel.spellingNext() }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // 范围编辑对话框
    OverlayDialog(
        show = showRangeDialog,
        title = "学习范围",
        onDismissRequest = { showRangeDialog = false }
    ) {
        val startState = remember { TextFieldState(displayStart.toString()) }
        val endState = remember { TextFieldState(displayEnd.toString()) }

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
            TextField(
                state = startState,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "终止组",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
            Spacer(modifier = Modifier.height(4.dp))
            TextField(
                state = endState,
                modifier = Modifier.fillMaxWidth()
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
                        val s = startState.text.toString().toIntOrNull() ?: displayStart
                        val e = endState.text.toString().toIntOrNull() ?: displayEnd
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

@Composable
private fun StudyGroupCard(
    group: StudyGroup,
    onSpeak: (String) -> Unit,
    favoriteWordIds: Set<Long>,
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

/**
 * 选义模式卡片：显示单词，从4个释义中选正确答案。
 */
@Composable
private fun StudyChoiceCard(
    word: WordEntryEntity,
    options: List<String>,
    correctIndex: Int,
    result: ChoiceResult,
    onSpeak: (String) -> Unit,
    onChoose: (Int) -> Unit,
    onNext: () -> Unit
) {
    Card(
        cornerRadius = androidx.compose.ui.unit.Dp(16f),
        insideMargin = PaddingValues(horizontal = 20.dp, vertical = 24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 单词 + 音标（点击发音）
            Text(
                text = word.word,
                style = MiuixTheme.textStyles.title1,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.clickable { onSpeak(word.word) }
            )
            if (word.phonetic.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = word.phonetic,
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
            Spacer(modifier = Modifier.height(24.dp))

            // 4个选项
            options.forEachIndexed { index, option ->
                val bgColor = when {
                    result != ChoiceResult.NONE && index == correctIndex -> MiuixTheme.colorScheme.primary.copy(alpha = 0.15f)
                    result == ChoiceResult.WRONG && index == correctIndex -> MiuixTheme.colorScheme.primary.copy(alpha = 0.15f)
                    else -> MiuixTheme.colorScheme.surfaceVariant
                }
                val textColor = when {
                    result != ChoiceResult.NONE && index == correctIndex -> MiuixTheme.colorScheme.primary
                    result == ChoiceResult.WRONG && index == correctIndex -> MiuixTheme.colorScheme.primary
                    else -> MiuixTheme.colorScheme.onSurface
                }
                Card(
                    cornerRadius = androidx.compose.ui.unit.Dp(12f),
                    insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .then(
                            if (result == ChoiceResult.NONE) {
                                Modifier.clickable { onChoose(index) }
                            } else {
                                Modifier
                            }
                        ),
                    colors = top.yukonga.miuix.kmp.basic.CardDefaults.defaultColors(
                        color = bgColor
                    )
                ) {
                    Text(
                        text = option,
                        style = MiuixTheme.textStyles.body1,
                        color = textColor
                    )
                }
            }

            // 结果反馈 + 下一词按钮
            if (result != ChoiceResult.NONE) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = if (result == ChoiceResult.CORRECT) "✓ 正确" else "✗ 错误",
                    style = MiuixTheme.textStyles.body1,
                    color = if (result == ChoiceResult.CORRECT) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onNext,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    cornerRadius = androidx.compose.ui.unit.Dp(14f),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(
                        color = MiuixTheme.colorScheme.primary,
                        contentColor = MiuixTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(text = "下一词", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onPrimary)
                }
            }
        }
    }
}

/**
 * 拼写模式卡片：显示释义+音标，输入框拼写单词。
 */
@Composable
private fun StudySpellingCard(
    word: WordEntryEntity,
    input: String,
    result: SpellingResult,
    onSpeak: (String) -> Unit,
    onInputChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onNext: () -> Unit
) {
    val inputState = remember { TextFieldState("") }

    Card(
        cornerRadius = androidx.compose.ui.unit.Dp(16f),
        insideMargin = PaddingValues(horizontal = 20.dp, vertical = 24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 释义（提示）
            Text(
                text = word.definition,
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            if (word.phonetic.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = word.phonetic,
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
            Spacer(modifier = Modifier.height(24.dp))

            // 输入框
            TextField(
                state = inputState,
                label = "输入单词",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 提交/下一词
            if (result == SpellingResult.NONE) {
                Button(
                    onClick = {
                        onInputChange(inputState.text.toString())
                        onSubmit()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    cornerRadius = androidx.compose.ui.unit.Dp(14f),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(
                        color = MiuixTheme.colorScheme.primary,
                        contentColor = MiuixTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(text = "提交", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onPrimary)
                }
            } else {
                Text(
                    text = if (result == SpellingResult.CORRECT) "✓ 正确" else "✗ 正确答案：${word.word}",
                    style = MiuixTheme.textStyles.body1,
                    color = if (result == SpellingResult.CORRECT) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onNext,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    cornerRadius = androidx.compose.ui.unit.Dp(14f),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(
                        color = MiuixTheme.colorScheme.primary,
                        contentColor = MiuixTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(text = "下一词", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onPrimary)
                }
            }
        }
    }
}

@Composable
private fun FinishedScreen(
    state: StudyUiState,
    onClose: () -> Unit,
    title: String
) {
    StudyScaffold(onClose, title) {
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
