package com.words.ui.screen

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.words.di.AppViewModelProvider
import com.words.viewmodel.StudyUiState
import com.words.viewmodel.StudyViewModel
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/**
 * 学习页（Phase 2 阅读模式）：
 * - 顶部大标题 + 关闭按钮
 * - 进度指示（当前 / 总数）
 * - 单词卡片（单词 / 音标 / 释义）
 * - 「认识」「不认识」两个大按钮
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
        else -> StudyQuizScreen(state, viewModel, onClose)
    }
}

@Composable
private fun StudyScaffold(
    onClose: () -> Unit,
    title: String,
    content: @Composable (androidx.compose.foundation.layout.ColumnScope) -> Unit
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
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("正在加载…", color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
        }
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
private fun StudyQuizScreen(
    state: StudyUiState,
    viewModel: StudyViewModel,
    onClose: () -> Unit
) {
    val card = state.cards.getOrNull(state.currentIndex)
    StudyScaffold(onClose, "学习") {
        if (card != null) {
            // 进度指示
            Text(
                text = "${state.currentIndex + 1} / ${state.cards.size}",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))

            // 单词卡片
            Card(
                cornerRadius = androidx.compose.ui.unit.Dp(20f),
                insideMargin = PaddingValues(horizontal = 24.dp, vertical = 40.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (!card.isMainWord) {
                        Text(
                            text = "派生词",
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Text(
                        text = card.word,
                        style = MiuixTheme.textStyles.title1,
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    if (card.phonetic.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = card.phonetic,
                            style = MiuixTheme.textStyles.body1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = card.definition,
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 认识 / 不认识
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                StudyActionButton(
                    label = "不认识",
                    color = MiuixTheme.colorScheme.surfaceVariant,
                    contentColor = MiuixTheme.colorScheme.onSurface,
                    onClick = { viewModel.answerUnknown() },
                    modifier = Modifier.weight(1f)
                )
                StudyActionButton(
                    label = "认识",
                    color = MiuixTheme.colorScheme.primary,
                    contentColor = MiuixTheme.colorScheme.onPrimary,
                    onClick = { viewModel.answerKnown() },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun StudyActionButton(
    label: String,
    color: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(56.dp),
        cornerRadius = androidx.compose.ui.unit.Dp(16f),
        colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(
            color = color,
            contentColor = contentColor
        )
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.body1,
            color = contentColor
        )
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
            text = "认识 ${state.knownCount} · 不认识 ${state.unknownCount}",
            style = MiuixTheme.textStyles.body1,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(40.dp))
        StudyActionButton(
            label = "完成",
            color = MiuixTheme.colorScheme.primary,
            contentColor = MiuixTheme.colorScheme.onPrimary,
            onClick = onClose,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
