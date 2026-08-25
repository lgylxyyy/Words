package com.words.ui.screen.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.words.di.AppViewModelProvider
import com.words.notification.StudyReminder
import com.words.viewmodel.StudySettingsViewModel
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 通知管理二级页面：学习提醒开关 + 每日提醒时间（v1.9.7）。
 */
@Composable
fun NotificationSettingsPage(
    onBack: () -> Unit,
    viewModel: StudySettingsViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val settings by viewModel.settings.collectAsState()
    val current = settings
    val enabled = current?.notificationEnabled ?: false
    val hour = current?.notificationHour ?: 20
    val minute = current?.notificationMinute ?: 0
    val context = LocalContext.current

    var showTimeDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setNotificationEnabled(true)
            val h = current?.notificationHour ?: 20
            val m = current?.notificationMinute ?: 0
            StudyReminder.schedule(context, h, m)
        }
    }

    SettingsSubPage(title = "通知管理", onBack = onBack) {
        Spacer(modifier = Modifier.height(4.dp))
        Card {
            SwitchPreference(
                title = "学习提醒通知",
                summary = "每天在固定时间提醒你去学习",
                checked = enabled,
                onCheckedChange = { on ->
                    if (on) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else {
                        viewModel.setNotificationEnabled(false)
                        StudyReminder.cancel(context)
                    }
                }
            )
        }
        if (enabled) {
            Spacer(modifier = Modifier.height(12.dp))
            Card {
                ArrowPreference(
                    title = "提醒时间",
                    summary = "%02d:%02d".format(hour, minute),
                    onClick = { showTimeDialog = true }
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }

    OverlayDialog(show = showTimeDialog, title = "提醒时间", onDismissRequest = { showTimeDialog = false }) {
        val hState = remember { TextFieldState(hour.toString()) }
        val mState = remember { TextFieldState(minute.toString()) }
        Row(modifier = Modifier.fillMaxWidth()) {
            TextField(hState, modifier = Modifier.weight(1f))
            Spacer(modifier = Modifier.width(8.dp))
            TextField(mState, modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = {
                val h = hState.text.toString().toIntOrNull()?.coerceIn(0, 23)
                val m = mState.text.toString().toIntOrNull()?.coerceIn(0, 59)
                if (h != null && m != null) {
                    viewModel.setNotificationTime(h, m)
                    StudyReminder.schedule(context, h, m)
                }
                showTimeDialog = false
            },
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text("确定", style = MiuixTheme.textStyles.body1, color = MiuixTheme.colorScheme.onPrimary)
        }
    }
}