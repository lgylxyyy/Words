package com.words.ui.screen.settings

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.words.di.AppViewModelProvider
import com.words.viewmodel.StudySettingsViewModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun StudySettingsPage(
    onBack: () -> Unit,
    viewModel: StudySettingsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val settings by viewModel.settings.collectAsState()
    val current = settings
    val isByGroup = (current?.studyUnit ?: "group") == "group"

    SettingsSubPage(title = "学习设置", onBack = onBack) {
        Spacer(modifier = Modifier.height(4.dp))

        // ── 学习单位 ──
        SmallTitle(text = "学习单位", insideMargin = PaddingValues(start = 14.dp, top = 16.dp, bottom = 8.dp))
        Card {
            RadioButtonPreference(
                title = "按组",
                summary = "每次学习一组单词（主词+派生词）",
                selected = isByGroup,
                onClick = { viewModel.setStudyUnit("group") }
            )
            RadioButtonPreference(
                title = "按词",
                summary = "每次学习指定数量的单词",
                selected = !isByGroup,
                onClick = { viewModel.setStudyUnit("word") }
            )
        }

        // ── 阅读设置（共用一个卡片，按组显示主词突出，按词显示随机阅读）──
        SmallTitle(text = "阅读设置", insideMargin = PaddingValues(start = 14.dp, top = 16.dp, bottom = 8.dp))
        Card {
            if (isByGroup) {
                SwitchPreference(
                    title = "主词突出显示",
                    summary = "按组阅读时主词加粗显示",
                    checked = current?.highlightMainWord ?: true,
                    onCheckedChange = { viewModel.setHighlightMainWord(it) }
                )
            } else {
                SwitchPreference(
                    title = "随机阅读",
                    summary = "按词阅读时打乱单词顺序",
                    checked = current?.shuffleReading ?: false,
                    onCheckedChange = { viewModel.setShuffleReading(it) }
                )
            }
        }

        // ── 选义设置 ──
        SmallTitle(text = "选义设置", insideMargin = PaddingValues(start = 14.dp, top = 16.dp, bottom = 8.dp))
        Card {
            SwitchPreference(
                title = "同组派生词优先",
                summary = "选义干扰项优先用同组（主词+派生词）的释义，不够再从词书补充",
                checked = current?.preferSynonym ?: false,
                onCheckedChange = { viewModel.setPreferSynonym(it) }
            )
        }

        // ── 学习数量 ──
        // 复习点：原"学习设置"小标题与页面标题同名为用户，改为"学习数量"以区分类别
        SmallTitle(text = "学习数量", insideMargin = PaddingValues(start = 14.dp, top = 16.dp, bottom = 8.dp))
        Card {
            SliderPreference(
                title = if (isByGroup) "每次学习组数" else "每次学习单词量",
                value = (current?.groupsPerSession ?: 20).toFloat(),
                onValueChange = { viewModel.setGroupsPerSession(it.toInt()) },
                valueRange = 1f..50f,
                steps = 49,
                valueText = "当前：${current?.groupsPerSession ?: 20} ${if (isByGroup) "组/次" else "词/次"}"
            )
            SliderPreference(
                title = if (isByGroup) "每次复习组数" else "每次复习单词量",
                value = (current?.reviewCount ?: 20).toFloat(),
                onValueChange = { viewModel.setReviewCount(it.toInt()) },
                valueRange = 1f..50f,
                steps = 49,
                valueText = "当前：${current?.reviewCount ?: 20} ${if (isByGroup) "组/次" else "词/次"}"
            )
            Text(
                text = "若当前已有学习进度，调节后可能会导致进度消失",
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        // ── 发音设置 ──
        SmallTitle(text = "发音设置", insideMargin = PaddingValues(start = 14.dp, top = 16.dp, bottom = 8.dp))
        Card {
            RadioButtonPreference(
                title = "美式发音",
                selected = (current?.accent ?: "american") == "american",
                onClick = { viewModel.setAccent("american") }
            )
            RadioButtonPreference(
                title = "英式发音",
                selected = (current?.accent ?: "american") == "british",
                onClick = { viewModel.setAccent("british") }
            )
        }

        // ── 每日学习计划（v1.9.5 按星期自动推进）──
        SmallTitle(text = "每日计划", insideMargin = PaddingValues(start = 14.dp, top = 16.dp, bottom = 8.dp))
        Card {
            SwitchPreference(
                title = "启用每日计划",
                summary = "开启后每天自动推进学习范围，按星期安排背诵与休息",
                checked = current?.weeklyPlanEnabled ?: false,
                onCheckedChange = { viewModel.setWeeklyPlanEnabled(it) }
            )
        }
        if (current?.weeklyPlanEnabled == true) {
            Card {
                RadioButtonPreference(
                    title = "周一至周五",
                    summary = "周一~周五背诵，周六日休息",
                    selected = (current.studyWeekdayStart == 1 && current.studyWeekdayEnd == 5),
                    onClick = { viewModel.setStudyWeekday(1, 5) }
                )
                RadioButtonPreference(
                    title = "周一至周日",
                    summary = "每天背诵，无休息日",
                    selected = (current.studyWeekdayStart == 1 && current.studyWeekdayEnd == 7),
                    onClick = { viewModel.setStudyWeekday(1, 7) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Card {
            SwitchPreference(
                title = "拼写自动朗读",
                summary = "拼写模式下输入前自动朗读要拼写的单词",
                checked = current?.autoPronounce ?: true,
                onCheckedChange = { viewModel.setAutoPronounce(it) }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
