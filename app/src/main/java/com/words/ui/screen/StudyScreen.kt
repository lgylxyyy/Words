package com.words.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import com.words.viewmodel.StudyPhase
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

private const val MODE_READING = 0
private const val MODE_CHOICE = 1
private const val MODE_SPELLING = 2

private data class StudyMode(val id: Int, val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)
private val studyModes = listOf(
    StudyMode(MODE_READING, "阅读", MiuixIcons.Notes),
    StudyMode(MODE_CHOICE, "选义", MiuixIcons.SelectAll),
    StudyMode(MODE_SPELLING, "拼写", MiuixIcons.Rename)
)

@Composable
fun StudyScreen(
    onClose: () -> Unit, backdrop: Backdrop,
    viewModel: StudyViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.state.collectAsState()
    val selectedMode = state.selectedMode
    val currentTitle = studyModes[selectedMode].title

    // 模式切换（用户点击导航栏）
    var userSwitchedMode by remember { mutableStateOf(false) }
    LaunchedEffect(selectedMode) {
        if (userSwitchedMode) {
            when (selectedMode) {
                MODE_CHOICE -> viewModel.enterChoiceMode()
                MODE_SPELLING -> viewModel.enterSpellingMode()
            }
            userSwitchedMode = false
        }
    }

    // 每次进入学习页重新加载（删进度/改设置后能生效；有会话则恢复）
    LaunchedEffect(Unit) { viewModel.loadSession() }

    when {
        state.isLoading -> LoadingScreen(onClose, currentTitle)
        state.noBook -> NoBookScreen(onClose, currentTitle)
        state.isFinished -> FinishedScreen(state, onClose, currentTitle)
        else -> StudyGroupScreen(state, viewModel, onClose, currentTitle, backdrop, selectedMode) {
            userSwitchedMode = true
            viewModel.switchMode(it)
        }
    }
}

@Composable
private fun StudyScaffold(onClose: () -> Unit, title: String, actions: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {}, content: @Composable () -> Unit) {
    val scrollBehavior = MiuixScrollBehavior(state = rememberTopAppBarState())
    Scaffold(topBar = { TopAppBar(title = title, largeTitle = title, scrollBehavior = scrollBehavior,
        navigationIcon = { IconButton(onClick = { onClose(); }) { Icon(MiuixIcons.ChevronBackward, contentDescription = "返回") } },
        actions = { actions() }) }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding).nestedScroll(scrollBehavior.nestedScrollConnection)) {
            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) { content() }
            bottomBar()
        }
    }
}

@Composable private fun LoadingScreen(onClose: () -> Unit, title: String) {
    StudyScaffold(onClose, title) { Spacer(modifier = Modifier.height(64.dp)); Text("正在加载…", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) }
}
@Composable private fun NoBookScreen(onClose: () -> Unit, title: String) {
    StudyScaffold(onClose, title) { Spacer(modifier = Modifier.height(64.dp)); Text("还没有词书", style = MiuixTheme.textStyles.title3, color = MiuixTheme.colorScheme.onSurface, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center); Spacer(modifier = Modifier.height(8.dp)); Text("请先在「设置 → 词书管理」导入词书", style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) }
}

// ===== 3点进度（竖排，仅选义模式）=====
@Composable
private fun DotsProgress(dots: Int, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        for (i in 2 downTo 0) {
            Box(modifier = Modifier.size(6.dp).clip(RoundedCornerShape(3.dp))
                .background(if (i < dots) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurface.copy(alpha = 0.2f)))
        }
    }
}

@Composable
private fun StudyGroupScreen(
    state: StudyUiState, viewModel: StudyViewModel, onClose: () -> Unit,
    title: String, backdrop: Backdrop, selectedMode: Int, onModeSelected: (Int) -> Unit
) {
    val speak = rememberWordTts()
    val byWord = state.studyUnit == "word"

    // 按词模式阅读：一次一个单词（主词+派生词同级）
    var readingWordIndex by remember { mutableIntStateOf(0) }
    val readingWords = remember(state.groups, state.shuffleReading) {
        val words = state.groups.flatMap { it.entries }
        if (state.shuffleReading) words.shuffled() else words
    }
    if (byWord && readingWordIndex >= readingWords.size) readingWordIndex = 0

    // 按组显示组数，按词显示词数
    val displayStart: Int
    val displayEnd: Int
    val displayCurrent: Int
    if (byWord) {
        displayStart = 1
        displayEnd = readingWords.size
        displayCurrent = readingWordIndex + 1
    } else {
        displayStart = state.startGroup + 1
        displayEnd = state.startGroup + state.groups.size
        displayCurrent = state.currentGroupIndex + 1
    }
    var showRangeDialog by remember { mutableStateOf(false) }
    var rangeStartValue by remember { mutableStateOf("") }
    var rangeEndValue by remember { mutableStateOf("") }
    val showFavButton = selectedMode != MODE_READING
    val currentWord = viewModel.currentWord
    val isFav = currentWord?.id?.let { it in state.favoriteWordIds } ?: false

    // 拼写输入框状态（提升到屏幕级，让底部按钮能读取）
    val spellingInput = remember { TextFieldState("") }

    // 自动发音
    LaunchedEffect(currentWord?.id, state.spellingResult) {
        if (selectedMode == MODE_SPELLING && state.spellingResult == SpellingResult.NONE && currentWord != null) {
            speak(currentWord.word)
        }
    }

    // 进度文字的单位
    val unitLabel = if (byWord) "词" else "组"

    StudyScaffold(
        onClose = {
            viewModel.saveProgress()
            onClose()
        },
        title = title,
        actions = {
            if (showFavButton && currentWord != null) {
                IconButton(onClick = { viewModel.toggleFavoriteFromTitleBar() }) {
                    Icon(imageVector = if (isFav) MiuixIcons.FavoritesFill else MiuixIcons.Favorites,
                        contentDescription = if (isFav) "取消收藏" else "收藏", modifier = Modifier.size(22.dp),
                        tint = if (isFav) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary)
                }
            }
        },
        bottomBar = {
            when (selectedMode) {
                MODE_READING -> {
                    if (byWord) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            if (readingWordIndex > 0) {
                                Button(onClick = { readingWordIndex-- }, modifier = Modifier.weight(1f).height(56.dp), cornerRadius = 16.dp,
                                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.surfaceVariant, contentColor = MiuixTheme.colorScheme.onSurface)) {
                                    Text("上一词", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurface)
                                }
                            }
                            Button(onClick = { readingWordIndex = (readingWordIndex + 1) % readingWords.size }, modifier = Modifier.weight(1f).height(56.dp), cornerRadius = 16.dp,
                                colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.primary, contentColor = MiuixTheme.colorScheme.onPrimary)) {
                                Text(if (readingWordIndex >= readingWords.size - 1) "重新开始" else "下一词", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onPrimary)
                            }
                        }
                    } else {
                        val group = state.groups.getOrNull(state.currentGroupIndex)
                        if (group != null) {
                            val isFirst = viewModel.isFirstGroup; val isLast = viewModel.isLastGroup
                            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                if (!isFirst) Button(onClick = { viewModel.prevGroup() }, modifier = Modifier.weight(1f).height(56.dp), cornerRadius = 16.dp,
                                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.surfaceVariant, contentColor = MiuixTheme.colorScheme.onSurface)) { Text("上一组", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurface) }
                                Button(onClick = { viewModel.nextGroup() }, modifier = Modifier.weight(1f).height(56.dp), cornerRadius = 16.dp,
                                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.primary, contentColor = MiuixTheme.colorScheme.onPrimary)) { Text(if (isLast) "重新开始" else "下一组", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onPrimary) }
                            }
                        }
                    }
                }
                MODE_CHOICE -> {
                    if (state.currentPhase == StudyPhase.KNOW) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Button(onClick = { viewModel.judgeUnknown() }, modifier = Modifier.weight(1f).height(56.dp), cornerRadius = 16.dp,
                                colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.surfaceVariant, contentColor = MiuixTheme.colorScheme.onSurface)) {
                                Text("不认识", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurface)
                            }
                            Button(onClick = { viewModel.judgeKnown() }, modifier = Modifier.weight(1f).height(56.dp), cornerRadius = 16.dp,
                                colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.primary, contentColor = MiuixTheme.colorScheme.onPrimary)) {
                                Text("认识", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onPrimary)
                            }
                        }
                    } else if (state.choiceWords.isEmpty() && state.spellingWords.isNotEmpty()) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Button(onClick = { onModeSelected(MODE_SPELLING) }, modifier = Modifier.fillMaxWidth().height(56.dp), cornerRadius = 16.dp,
                                colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.primary, contentColor = MiuixTheme.colorScheme.onPrimary)) {
                                Text("去拼写", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onPrimary)
                            }
                        }
                    } else if (state.choiceWords.isNotEmpty()) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Button(onClick = { viewModel.choiceNext() }, modifier = Modifier.fillMaxWidth().height(56.dp), cornerRadius = 16.dp,
                                colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.primary, contentColor = MiuixTheme.colorScheme.onPrimary)) {
                                Text("下一词", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                }
                MODE_SPELLING -> {
                    if (state.spellingWords.isEmpty() && state.choiceWords.isNotEmpty()) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Button(onClick = { onModeSelected(MODE_CHOICE) }, modifier = Modifier.fillMaxWidth().height(56.dp), cornerRadius = 16.dp,
                                colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.primary, contentColor = MiuixTheme.colorScheme.onPrimary)) {
                                Text("去选义", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onPrimary)
                            }
                        }
                    } else if (state.spellingWords.isNotEmpty()) {
                        Row(modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.ime).padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Button(onClick = {
                                val text = spellingInput.text.toString()
                                // 先清空输入再提交，避免提交后 TextField 被销毁时再编辑 state
                                spellingInput.edit { replace(0, length, "") }
                                viewModel.spellingSubmit(text)
                            }, modifier = Modifier.fillMaxWidth().height(56.dp), cornerRadius = 16.dp,
                                colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.primary, contentColor = MiuixTheme.colorScheme.onPrimary)) {
                                Text("下一词", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                }
            }
            // 底部胶囊导航栏（始终显示，拼写时键盘弹出会覆盖它）
            Box(modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp), contentAlignment = Alignment.BottomCenter) {
                StudyModeNavigationBar(backdrop = backdrop, selectedTab = selectedMode, onTabSelected = onModeSelected)
            }
        }
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        // 进度文字：按词时显示"词"，按组时显示"组"
        val progressText = if (selectedMode == MODE_READING) {
            "${displayStart}${unitLabel}~${displayEnd}${unitLabel} · 第${displayCurrent}${unitLabel}"
        } else {
            "${displayStart}${unitLabel}~${displayEnd}${unitLabel}"
        }
        Text(progressText, style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.fillMaxWidth().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                rangeStartValue = displayStart.toString(); rangeEndValue = displayEnd.toString(); showRangeDialog = true }, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(20.dp))
        when (selectedMode) {
            MODE_READING -> {
                if (byWord) {
                    val word = readingWords.getOrNull(readingWordIndex)
                    if (word != null) StudyReadingWordCardByWord(word, speak)
                } else {
                    val group = state.groups.getOrNull(state.currentGroupIndex)
                    if (group != null) {
                        if (state.highlightMainWord) {
                            // 主词突出显示：主词大字号居中 + 派生词列表
                            StudyHighlightMainWordCard(group, speak)
                        } else {
                            // 紧凑列表：所有词等宽显示
                            StudyGroupCard(group, speak, state.favoriteWordIds) { viewModel.toggleFavorite(it.id, it.word, it.phonetic, it.definition) }
                        }
                    }
                }
            }
            MODE_CHOICE -> {
                if (state.currentPhase == StudyPhase.KNOW) {
                    val word = viewModel.currentKnowWord
                    if (word != null) StudyKnowCard(word, speak)
                } else {
                    val word = viewModel.currentWord
                    if (word != null) StudyChoiceCard(word, state.choiceOptions, state.choiceCorrectIndex, state.choiceResult, state.choiceSelectedIndex, viewModel.wordDots(word.id), speak) { viewModel.chooseAnswer(it) }
                    else if (state.choiceWords.isEmpty() && state.spellingWords.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(32.dp))
                        Text("选义完成！共 ${state.passedCount} 词通过", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    }
                }
            }
            MODE_SPELLING -> {
                val word = viewModel.currentWord
                if (word != null) StudySpellingCard(word, state.spellingResult, state.spellingConsecutiveWrong, spellingInput, speak) { viewModel.spellingSubmit(it) }
                else if (state.spellingWords.isEmpty() && state.choiceWords.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(32.dp))
                    Text("拼写完成！还有 ${state.choiceWords.size} 词需要选义", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }

    // 范围编辑对话框（按词/按组自适应标题）
    OverlayDialog(show = showRangeDialog, title = "学习范围", onDismissRequest = { showRangeDialog = false }) {
        val startState = remember { TextFieldState(displayStart.toString()) }; val endState = remember { TextFieldState(displayEnd.toString()) }
        Column(modifier = Modifier.fillMaxWidth()) {
            Text("共 ${if (byWord) state.groups.sumOf { it.entries.size } else state.totalGroupsInBook} ${unitLabel}，输入起始和终止${unitLabel}数", style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            Spacer(modifier = Modifier.height(16.dp)); Text("起始${unitLabel}", style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary); Spacer(modifier = Modifier.height(4.dp)); TextField(startState, Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(12.dp)); Text("终止${unitLabel}", style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary); Spacer(modifier = Modifier.height(4.dp)); TextField(endState, Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(16.dp))
            Row {
                Button(onClick = { showRangeDialog = false }, modifier = Modifier.weight(1f).height(48.dp), cornerRadius = 14.dp, colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.surfaceVariant, contentColor = MiuixTheme.colorScheme.onSurface)) { Text("取消", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurface) }
                Spacer(modifier = Modifier.width(12.dp))
                Button(onClick = { viewModel.reloadRange(startState.text.toString().toIntOrNull() ?: displayStart, endState.text.toString().toIntOrNull() ?: displayEnd); showRangeDialog = false }, modifier = Modifier.weight(1f).height(48.dp), cornerRadius = 14.dp, colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.primary, contentColor = MiuixTheme.colorScheme.onPrimary)) { Text("确定", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onPrimary) }
            }
        }
    }
}

// ===== 阅读模式（按词）：卡片居中，大小固定，只改变内容，主词派生词同级无标签 =====
@Composable
private fun StudyReadingWordCardByWord(word: WordEntryEntity, onSpeak: (String) -> Unit) {
    Card(cornerRadius = 16.dp, insideMargin = PaddingValues(horizontal = 24.dp, vertical = 32.dp)) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(word.word, fontSize = 34.sp, fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onSurface, textAlign = TextAlign.Center,
                modifier = Modifier.clickable { onSpeak(word.word) })
            if (word.phonetic.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(word.phonetic, style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, textAlign = TextAlign.Center)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(word.definition, style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
        }
    }
}

// ===== 阅读模式（按组 + 主词突出关闭）：紧凑列表 =====
@Composable
private fun StudyGroupCard(group: StudyGroup, onSpeak: (String) -> Unit, favoriteWordIds: Set<Long>, onToggleFavorite: (WordEntryEntity) -> Unit) {
    Card(cornerRadius = 16.dp, insideMargin = PaddingValues(horizontal = 20.dp, vertical = 4.dp)) {
        Column { group.entries.forEachIndexed { i, entry ->
            if (i > 0) Spacer(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.12f)))
            StudyWordItem(entry, onSpeak, entry.id in favoriteWordIds) { onToggleFavorite(entry) }
        } }
    }
}
@Composable
private fun StudyWordItem(entry: WordEntryEntity, onSpeak: (String) -> Unit, isFavorite: Boolean, onToggleFavorite: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(entry.word, style = MiuixTheme.textStyles.body1, fontWeight = if (entry.isMainWord) FontWeight.Bold else FontWeight.Normal, color = MiuixTheme.colorScheme.onSurface, modifier = Modifier.clickable { onSpeak(entry.word) })
                if (!entry.isMainWord) { Spacer(modifier = Modifier.width(6.dp)); Text("派生", fontSize = 10.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary) }
            }
            val detailLine = listOf(entry.phonetic, entry.definition).filter { it.isNotBlank() }.joinToString("  ")
            if (detailLine.isNotEmpty()) { Spacer(modifier = Modifier.height(2.dp)); Text(detailLine, style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary) }
        }
        IconButton(onClick = onToggleFavorite) { Icon(if (isFavorite) MiuixIcons.FavoritesFill else MiuixIcons.Favorites, contentDescription = if (isFavorite) "取消收藏" else "收藏", modifier = Modifier.size(20.dp), tint = if (isFavorite) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.onSurfaceVariantSummary) }
    }
}

// ===== 阅读模式（按组 + 主词突出开启）：主词大字号居中 + 派生词列表 =====
@Composable
private fun StudyHighlightMainWordCard(group: StudyGroup, onSpeak: (String) -> Unit) {
    val mainWord = group.entries.firstOrNull { it.isMainWord }
    val derivatives = group.entries.filter { !it.isMainWord }
    Card(cornerRadius = 16.dp, insideMargin = PaddingValues(horizontal = 24.dp, vertical = 32.dp)) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (mainWord != null) {
                // 主词大字号居中
                Text(mainWord.word, fontSize = 34.sp, fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onSurface, textAlign = TextAlign.Center,
                    modifier = Modifier.clickable { onSpeak(mainWord.word) })
                if (mainWord.phonetic.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(mainWord.phonetic, style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, textAlign = TextAlign.Center)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(mainWord.definition, style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
            }
            // 派生词列表
            if (derivatives.isNotEmpty()) {
                Spacer(modifier = Modifier.height(20.dp))
                Box(modifier = Modifier.fillMaxWidth().height(0.5.dp).background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.12f)))
                derivatives.forEach { d ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(d.word, style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurface, modifier = Modifier.clickable { onSpeak(d.word) })
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("派生", fontSize = 10.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                            }
                            val detailLine = listOf(d.phonetic, d.definition).filter { it.isNotBlank() }.joinToString("  ")
                            if (detailLine.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(detailLine, style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ===== 认识/不认识预判卡片 =====
@Composable
private fun StudyKnowCard(word: WordEntryEntity, onSpeak: (String) -> Unit) {
    Card(cornerRadius = 16.dp, insideMargin = PaddingValues(horizontal = 24.dp, vertical = 48.dp)) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(word.word, fontSize = 34.sp, fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onSurface, textAlign = TextAlign.Center,
                modifier = Modifier.clickable { onSpeak(word.word) })
            if (word.phonetic.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(word.phonetic, style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, textAlign = TextAlign.Center)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text("认识这个单词吗？", style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, textAlign = TextAlign.Center)
        }
    }
}

// ===== 选义模式 =====
@Composable
private fun StudyChoiceCard(word: WordEntryEntity, options: List<String>, correctIndex: Int,
    result: ChoiceResult, selectedIndex: Int, dots: Int, onSpeak: (String) -> Unit, onChoose: (Int) -> Unit) {
    Card(cornerRadius = 16.dp, insideMargin = PaddingValues(horizontal = 20.dp, vertical = 24.dp)) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Text(word.word, style = MiuixTheme.textStyles.title1, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurface, modifier = Modifier.clickable { onSpeak(word.word) })
                Spacer(modifier = Modifier.width(8.dp)); DotsProgress(dots)
            }
            if (word.phonetic.isNotBlank()) { Spacer(modifier = Modifier.height(4.dp)); Text(word.phonetic, style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary) }
            Spacer(modifier = Modifier.height(24.dp))
            options.forEachIndexed { index, option ->
                val isCorrect = index == correctIndex
                val isWrongSelected = result == ChoiceResult.WRONG && index == selectedIndex && !isCorrect
                val bg = when { result != ChoiceResult.NONE && isCorrect -> MiuixTheme.colorScheme.primary.copy(alpha = 0.15f); isWrongSelected -> MiuixTheme.colorScheme.error.copy(alpha = 0.1f); else -> MiuixTheme.colorScheme.surfaceVariant }
                val tc = when { result != ChoiceResult.NONE && isCorrect -> MiuixTheme.colorScheme.primary; isWrongSelected -> MiuixTheme.colorScheme.error; else -> MiuixTheme.colorScheme.onSurface }
                Card(cornerRadius = 12.dp, insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).then(if (result == ChoiceResult.NONE) Modifier.clickable { onChoose(index) } else Modifier),
                    colors = top.yukonga.miuix.kmp.basic.CardDefaults.defaultColors(color = bg)) { Text(option, style = MiuixTheme.textStyles.body1, color = tc) }
            }
        }
    }
}

// ===== 拼写模式 =====
@Composable
private fun StudySpellingCard(word: WordEntryEntity, result: SpellingResult, consecutiveWrong: Int,
    inputState: TextFieldState, onSpeak: (String) -> Unit, onSubmit: (String) -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    val borderColor = if (result == SpellingResult.WRONG || (result == SpellingResult.NONE && consecutiveWrong > 0)) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    val showCorrectHint = consecutiveWrong >= 3 && result == SpellingResult.WRONG

    Card(cornerRadius = 16.dp, insideMargin = PaddingValues(horizontal = 20.dp, vertical = 24.dp)) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(word.definition, style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
            if (word.phonetic.isNotBlank()) { Spacer(modifier = Modifier.height(4.dp)); Text(word.phonetic, style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary) }
            Spacer(modifier = Modifier.height(20.dp))
            Box(modifier = Modifier.fillMaxWidth().border(1.5.dp, borderColor, shape).clip(shape).background(MiuixTheme.colorScheme.surface)) {
                if (inputState.text.isEmpty() && !isFocused && !showCorrectHint) {
                    Text("输入单词", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp))
                }
                if (showCorrectHint) {
                    Text(word.word, style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp))
                }
                TextField(inputState,
                    modifier = Modifier.fillMaxWidth().onFocusChanged { f ->
                        isFocused = f.isFocused
                        if (f.isFocused && showCorrectHint) inputState.edit { replace(0, length, "") }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    onKeyboardAction = {
                        val text = inputState.text.toString()
                        // 先清空再提交：提交可能触发页面切换销毁 TextField，先清避免编辑已销毁的 state
                        inputState.edit { replace(0, length, "") }
                        onSubmit(text)
                    },
                    lineLimits = androidx.compose.foundation.text.input.TextFieldLineLimits.SingleLine)
            }
        }
    }
}

@Composable
private fun FinishedScreen(state: StudyUiState, onClose: () -> Unit, title: String) {
    StudyScaffold(onClose, title) {
        Spacer(modifier = Modifier.height(64.dp))
        Text("学习完成！", style = MiuixTheme.textStyles.title1, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurface, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(16.dp))
        Text("共 ${state.passedCount}/${state.totalCount} 词已掌握", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(40.dp))
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth().height(56.dp), cornerRadius = 16.dp,
            colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.primary, contentColor = MiuixTheme.colorScheme.onPrimary)) { Text("退出", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onPrimary) }
    }
}
