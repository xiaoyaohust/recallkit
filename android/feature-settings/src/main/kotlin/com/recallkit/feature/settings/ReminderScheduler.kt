package com.recallkit.feature.settings

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.recallkit.core.model.AppLanguage
import com.recallkit.core.model.localizedText
import java.util.Calendar

object ReminderScheduler {
    private const val ReminderAction = "com.recallkit.action.DAILY_REMINDER"
    private const val ReminderRequestCode = 4201

    fun scheduleDailyReminder(
        context: Context,
        hour: Int,
        minute: Int,
        language: AppLanguage,
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.setRepeating(
            AlarmManager.RTC_WAKEUP,
            nextTriggerAtMillis(hour = hour, minute = minute),
            AlarmManager.INTERVAL_DAY,
            pendingIntent(context, language),
        )
    }

    fun cancelDailyReminder(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent(context, AppLanguage.ENGLISH))
    }

    private fun pendingIntent(context: Context, language: AppLanguage): PendingIntent {
        val intent = Intent(context, ReminderNotificationReceiver::class.java)
            .setAction(ReminderAction)
            .putExtra(LanguageCodeExtra, language.code)

        return PendingIntent.getBroadcast(
            context,
            ReminderRequestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun nextTriggerAtMillis(hour: Int, minute: Int): Long {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (calendar.timeInMillis <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }

        return calendar.timeInMillis
    }

    const val LanguageCodeExtra = "recallkit.extra.LANGUAGE_CODE"
}

class ReminderNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != "com.recallkit.action.DAILY_REMINDER") {
            return
        }

        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val language = AppLanguage.fromCode(intent.getStringExtra(ReminderScheduler.LanguageCodeExtra))

        ensureChannel(context, language)

        val notification = NotificationCompat.Builder(context, ChannelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("RecallKit")
            .setContentText(localizedText(language, "A small review session is ready when you are.", "一小轮复习已经准备好了，随时可以开始。"))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NotificationId, notification)
    }

    private fun ensureChannel(context: Context, language: AppLanguage) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return
        }

        val channel = NotificationChannel(
            ChannelId,
            localizedText(language, "Study reminders", "学习提醒"),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = localizedText(language, "Daily offline study and review reminders.", "每日离线学习和复习提醒。")
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    private companion object {
        const val ChannelId = "recallkit_study_reminders"
        const val NotificationId = 4210
    }
}
