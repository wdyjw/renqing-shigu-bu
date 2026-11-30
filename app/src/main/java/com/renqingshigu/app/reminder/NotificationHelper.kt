package com.renqingshigu.app.reminder

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.renqingshigu.app.MainActivity
import com.renqingshigu.app.R

object NotificationHelper {

    const val CHANNEL_ID = "event_reminders"
    const val EXTRA_OPEN_EVENT_ID = "open_event_id"
    const val ACTION_OPEN_EVENT = "com.renqingshigu.app.OPEN_EVENT"
    private const val TEST_NOTIFICATION_ID = 999_001

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_reminders),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notification_channel_reminders_desc)
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun canPostNotifications(context: Context): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission") // canPostNotifications 已检查权限与通知开关
    fun showReminder(
        context: Context,
        eventTitle: String,
        eventId: String
    ) {
        ensureChannel(context)
        if (!canPostNotifications(context)) return

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(eventTitle)
            .setContentText("别忘了这场酒席，点开看看准备多少")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("别忘了这场酒席，点开看看准备多少。日期与往来记录都在应用里。")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openEventIntent(context, eventId))
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(eventId.hashCode(), notification)
        }
    }

    /** 设置页的测试通知；有事件时顺便验证通知点击跳转。 */
    @SuppressLint("MissingPermission") // canPostNotifications 已检查权限与通知开关
    fun showTest(
        context: Context,
        eventId: String?,
        eventTitle: String?
    ) {
        ensureChannel(context)
        if (!canPostNotifications(context)) return

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("测试通知")
            .setContentText(
                if (eventTitle != null) {
                    "通知正常。点击可打开「$eventTitle」"
                } else {
                    "通知权限与提醒通道正常"
                }
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        if (eventId != null) {
            builder.setContentIntent(openEventIntent(context, eventId))
        } else {
            builder.setContentIntent(launchAppIntent(context))
        }

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(TEST_NOTIFICATION_ID, builder.build())
        }
    }

    private fun openEventIntent(context: Context, eventId: String): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN_EVENT
            putExtra(EXTRA_OPEN_EVENT_ID, eventId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            eventId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun launchAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            TEST_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
