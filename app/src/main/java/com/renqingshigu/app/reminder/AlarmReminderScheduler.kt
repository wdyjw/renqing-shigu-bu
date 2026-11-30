package com.renqingshigu.app.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.renqingshigu.app.core.model.EventReminder

/**
 * AlarmManager 实现：
 * - 有精确闹钟权限时用 setExactAndAllowWhileIdle；
 * - 没有权限时降级为 setAndAllowWhileIdle，允许系统批量延迟；
 * - 每个提醒用稳定 requestCode + data Uri，避免互相覆盖。
 */
class AlarmReminderScheduler(
    private val context: Context
) : ReminderScheduler {

    private val alarmManager: AlarmManager =
        context.getSystemService(AlarmManager::class.java)

    override fun schedule(reminder: EventReminder, eventTitle: String) {
        if (reminder.triggerAt <= System.currentTimeMillis()) return

        val pendingIntent = pendingIntent(reminder, eventTitle)
        try {
            if (canScheduleExact()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    reminder.triggerAt,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    reminder.triggerAt,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            // 部分 ROM 在权限被回收后会抛 SecurityException；降级再试一次。
            runCatching {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    reminder.triggerAt,
                    pendingIntent
                )
            }
        }
    }

    override fun cancel(reminderId: String) {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_REMIND
            data = Uri.parse("renqing://reminder/$reminderId")
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun canScheduleExact(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    private fun pendingIntent(reminder: EventReminder, eventTitle: String): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_REMIND
            data = Uri.parse("renqing://reminder/${reminder.id}")
            putExtra(ReminderReceiver.EXTRA_EVENT_ID, reminder.eventId)
            putExtra(ReminderReceiver.EXTRA_EVENT_TITLE, eventTitle)
        }
        return PendingIntent.getBroadcast(
            context,
            reminder.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
