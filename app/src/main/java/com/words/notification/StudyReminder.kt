package com.words.notification

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.words.MainActivity
import java.util.Calendar

/**
 * 每日学习提醒通知：通道创建 + AlarmManager 定时 + 通知发送（v1.9.7 通知管理）。
 */
object StudyReminder {
    const val CHANNEL_ID = "study_reminder"
    const val NOTIFICATION_ID = 2001
    const val ALARM_RECEIVER_ACTION = "com.words.NOTIFY_STUDY"

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(CHANNEL_ID, "学习提醒", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "每天固定时间提醒学习"
        }
        nm.createNotificationChannel(channel)
    }

    /** 下一次触发时间：今天该时刻（若已过则明天）。 */
    fun nextFireMs(hour: Int, minute: Int): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        var fire = cal.timeInMillis
        if (fire <= System.currentTimeMillis()) fire += AlarmManager.INTERVAL_DAY
        return fire
    }

    private fun alarmIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context, 0,
            Intent(context, StudyReminderReceiver::class.java).apply { action = ALARM_RECEIVER_ACTION },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    fun schedule(context: Context, hour: Int, minute: Int) {
        ensureChannel(context)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.setRepeating(AlarmManager.RTC_WAKEUP, nextFireMs(hour, minute), AlarmManager.INTERVAL_DAY, alarmIntent(context))
    }

    fun cancel(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(alarmIntent(context))
    }
}

/** 学习提醒广播接收器：触发时发送通知，点击打开应用。 */
class StudyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != StudyReminder.ALARM_RECEIVER_ACTION) return
        StudyReminder.ensureChannel(context)
        val click = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(context, 0, click, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, StudyReminder.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("该学习啦")
            .setContentText("别忘了今天的背词任务")
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(StudyReminder.NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // 通知权限未授予，忽略
        }
    }
}