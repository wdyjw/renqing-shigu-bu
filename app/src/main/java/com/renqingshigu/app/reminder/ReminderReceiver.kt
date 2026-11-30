package com.renqingshigu.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** AlarmManager 到点后在这里发通知；没有通知权限时静默跳过，应用内事项仍可用。 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REMIND) return

        val eventId = intent.getStringExtra(EXTRA_EVENT_ID) ?: return
        val eventTitle = intent.getStringExtra(EXTRA_EVENT_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: "人情世故簿"

        NotificationHelper.showReminder(
            context = context.applicationContext,
            eventTitle = eventTitle,
            eventId = eventId
        )
    }

    companion object {
        const val ACTION_REMIND = "com.renqingshigu.app.REMIND"
        const val EXTRA_EVENT_ID = "event_id"
        const val EXTRA_EVENT_TITLE = "event_title"
    }
}
