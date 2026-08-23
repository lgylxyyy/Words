package com.words.ui.screen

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.words.di.AppViewModelProvider
import com.words.data.local.entity.SavedWordEntity
import com.words.viewmodel.SavedWordsViewModel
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
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import com.words.ui.tts.rememberWordTts

/**
 * 生词本页面（v4.2 6.9）：背诵按钮 + 单词卡片列表。
 */
@Composable
fun SavedWordsScreen(
    onBack: () -> Unit,
    backdrop: top.yukonga.miuix.kmp.blur.Backdrop? = null,
    viewModel: SavedWordsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val words by viewModel.words.collectAsState()
    val scrollBehavior = MiuixScrollBehavior(state = rememberTopAppBarState())
    val speak = rememberWordTts()

    Scaffold(
        topBar = {
            TopAppBar(
                title = "生词本",
                largeTitle = "生词本",
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    IconButton(onClick = onBack) {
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
                .padding(horizontal = 16.dp)
        ) {
            // 背诵生词按钮（顶部大按钮，主要色）
            Card(
                onClick = { /* Phase 2：进入背诵页 */ },
                cornerRadius = androidx.compose.ui.unit.Dp(16f),
                insideMargin = PaddingValues(0.dp),
                pressFeedbackType = PressFeedbackType.Sink,
                colors = CardDefaults.defaultColors(
                    color = MiuixTheme.colorScheme.primary,
                    contentColor = MiuixTheme.colorScheme.onPrimary
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "背诵生词",
                        style = MiuixTheme.textStyles.body1,
                        color = MiuixTheme.colorScheme.onPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (words.isEmpty()) {
                Spacer(modifier = Modifier.height(32.dp))
                Text(
                    text = "还没有收藏的单词",
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(words, key = { it.id }) { word ->
                        SavedWordCard(
                            word = word,
                            onDelete = { viewModel.remove(word.id) },
                            onSpeak = speak
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedWordCard(
    word: SavedWordEntity,
    onDelete: () -> Unit,
    onSpeak: (String) -> Unit = {}
) {
    Card(
        cornerRadius = androidx.compose.ui.unit.Dp(16f),
        insideMargin = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = word.word,
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.clickable { onSpeak(word.word) }
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${word.phonetic} · ${word.definition}",
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    MiuixIcons.Delete,
                    contentDescription = "删除",
                    modifier = Modifier.size(20.dp),
                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions
                )
            }
        }
    }
}
