package com.renqingshigu.app.reminder

import com.renqingshigu.app.core.model.EventReminder

/** 把提醒交给系统闹钟；实现层负责精确 / 非精确降级。 */
interface ReminderScheduler {
    fun schedule(reminder: EventReminder, eventTitle: String)
    fun cancel(reminderId: String)
}
