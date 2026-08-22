package com.words.ui.screen.settings

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.words.di.AppViewModelProvider
import com.words.viewmodel.StudySettingsViewModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 学习设置二级页面：
 * - 每次学习组数（Slider 5/10/15/20/25/30）
 * - 默认学习模式（Radio：阅读/选义/拼写）
 * - 发音口音（Radio：美式/英式）
 * - 自动发音（Switch）
 */
@Composable
fun StudySettingsPage(
    onBack: () -> Unit,
    viewModel: StudySettingsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val settings by viewModel.settings.collectAsState()
    val current = settings

    SettingsSubPage(title = "学习设置", onBack = onBack) {
        Spacer(modifier = Modifier.height(4.dp))

        // 每次学习组数
        Card {
            SliderPreference(
                title = "每次学习组数",
                summary = "当前：${current?.groupsPerSession ?: 20} 组/次",
                value = (current?.groupsPerSession ?: 20).toFloat(),
                onValueChange = { viewModel.setGroupsPerSession(it.toInt()) },
                valueRange = 5f..30f,
                steps = 5, // 5/10/15/20/25/30
                valueText = "${current?.groupsPerSession ?: 20} 组"
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 默认学习模式
        Card {
            RadioButtonPreference(
                title = "阅读",
                selected = (current?.studyMode ?: "reading") == "reading",
                onClick = { viewModel.setStudyMode("reading") }
            )
            RadioButtonPreference(
                title = "选义",
                selected = (current?.studyMode ?: "reading") == "choice",
                onClick = { viewModel.setStudyMode("choice") }
            )
            RadioButtonPreference(
                title = "拼写",
                selected = (current?.studyMode ?: "reading") == "spelling",
                onClick = { viewModel.setStudyMode("spelling") }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 发音口音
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

        Spacer(modifier = Modifier.height(12.dp))

        // 自动发音
        Card {
            SwitchPreference(
                title = "自动发音",
                summary = "学习时自动朗读单词",
                checked = current?.autoPronounce ?: true,
                onCheckedChange = { viewModel.setAutoPronounce(it) }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
