package com.words.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.words.di.AppViewModelProvider
import com.words.ui.tts.rememberWordTts
import com.words.viewmodel.ReviewUiState
import com.words.viewmodel.ReviewViewModel
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.rememberTopAppBarState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 复习页（艾宾浩斯到期复习）。
 *
 * 流程：单词大字居中（点击发音）→ 点「显示释义」→ 认识 / 不认识。
 * 认识：stage+1、间隔拉长；不认识：stage 归零、错误+1、间隔缩短。
 */
@Composable
fun ReviewScreen(
    onClose: () -> Unit,
    viewModel: ReviewViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) { viewModel.loadReview() }

    when {
        state.isLoading -> LoadingState(onClose)
        state.isEmpty -> {
            EmptyState(onClose) { viewModel.loadReview() }
        }
        state.isFinished -> FinishedState(state, onClose)
        else -> {
            val item = state.current
            if (item == null) { EmptyState(onClose) { viewModel.loadReview() }; return }
            ReviewScaffold(onClose, "复习", "已复习 ${state.reviewedCount}/${state.dueCount}") {
                Spacer(modifier = Modifier.height(24.dp))
                val speak = rememberWordTts()
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        item.word,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.clickable { speak(item.word) }
                    )
                    if (item.phonetic.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(item.phonetic, style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, textAlign = TextAlign.Center)
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    if (state.revealDefinition) {
                        // 已揭示释义 → 认识/不认识按钮
                        Text(item.definition, style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(32.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = { viewModel.rateUnknown() },
                                modifier = Modifier.weight(1f).height(52.dp),
                                cornerRadius = 14.dp,
                                colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(
                                    color = MiuixTheme.colorScheme.surfaceVariant,
                                    contentColor = MiuixTheme.colorScheme.onSurface
                                )
                            ) { Text("不认识", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurface) }
                            Button(
                                onClick = { viewModel.rateKnown() },
                                modifier = Modifier.weight(1f).height(52.dp),
                                cornerRadius = 14.dp,
                                colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(
                                    color = MiuixTheme.colorScheme.primary,
                                    contentColor = MiuixTheme.colorScheme.onPrimary
                                )
                            ) { Text("认识", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onPrimary) }
                        }
                    } else {
                        // 未揭示 → 显示释义按钮
                        Spacer(modifier = Modifier.height(32.dp))
                        Text("还记得这个单词的意思吗？", style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = { viewModel.reveal() },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            cornerRadius = 14.dp,
                            colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(
                                color = MiuixTheme.colorScheme.primary,
                                contentColor = MiuixTheme.colorScheme.onPrimary
                            )
                        ) { Text("显示释义", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onPrimary) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewScaffold(
    onClose: () -> Unit,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    val scrollBehavior = MiuixScrollBehavior(state = rememberTopAppBarState())
    Scaffold(
        topBar = {
            TopAppBar(
                title = title,
                largeTitle = title,
                scrollBehavior = scrollBehavior,
                navigationIcon = { IconButton(onClick = onClose) { Icon(MiuixIcons.ChevronBackward, contentDescription = "返回") } },
                actions = {}
            )
        }
    ) { inner ->
        Column(modifier = Modifier.fillMaxSize().padding(inner).nestedScroll(scrollBehavior.nestedScrollConnection)) {
            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) { content() }
            // 底部进度
            Text(
                subtitle,
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun LoadingState(onClose: () -> Unit) {
    ReviewScaffold(onClose, "复习", "加载中") { Text("正在加载复习队列…", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) }
}

@Composable
private fun EmptyState(onClose: () -> Unit, onReload: () -> Unit) {
    ReviewScaffold(onClose, "复习", "暂无到期复习") {
        Spacer(modifier = Modifier.height(64.dp))
        Text("目前没有到复习时间的单词", style = MiuixTheme.textStyles.title3, color = MiuixTheme.colorScheme.onSurface, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(8.dp))
        Text("先把生词「选义+拼写」都通过，到时间后会自动出现在这里", style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(40.dp))
        Button(onClick = onReload, modifier = Modifier.fillMaxWidth().height(56.dp), cornerRadius = 16.dp,
            colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.primary, contentColor = MiuixTheme.colorScheme.onPrimary)) { Text("刷新", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onPrimary) }
    }
}

@Composable
private fun FinishedState(state: ReviewUiState, onClose: () -> Unit) {
    ReviewScaffold(onClose, "复习", "完成") {
        Spacer(modifier = Modifier.height(64.dp))
        Text("本次复习完成！", style = MiuixTheme.textStyles.title1, fontWeight = FontWeight.Bold, color = MiuixTheme.colorScheme.onSurface, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(16.dp))
        Text("已复习 ${state.reviewedCount} / ${state.dueCount} 个单词", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(40.dp))
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth().height(56.dp), cornerRadius = 16.dp,
            colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColors(color = MiuixTheme.colorScheme.primary, contentColor = MiuixTheme.colorScheme.onPrimary)) { Text("退出", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onPrimary) }
    }
}