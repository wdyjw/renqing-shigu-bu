package com.renqingshigu.app.core.reminder

import java.time.LocalDate
import java.time.ZoneId

/**
 * 提醒时间统一由「事件日期 + 提前天数 + 本地时刻」计算，
 * 这样时区或夏令时变化后可以重新推导，不依赖保存时的绝对时间。
 */
object ReminderTimes {

    fun triggerAt(
        eventEpochDay: Long,
        offsetDays: Int,
        hour: Int,
        minute: Int,
        zone: ZoneId = ZoneId.systemDefault()
    ): Long {
        val day = LocalDate.ofEpochDay(eventEpochDay).minusDays(offsetDays.toLong())
        return day
            .atTime(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
    }

    fun isFuture(triggerAt: Long, now: Long = System.currentTimeMillis()): Boolean =
        triggerAt > now

    /** “当天 / 提前 1 天 / 提前 3 天 …” */
    fun offsetLabel(offsetDays: Int): String = when {
        offsetDays == 0 -> "当天"
        offsetDays > 0 -> "提前 $offsetDays 天"
        else -> "延后 ${-offsetDays} 天"
    }

    fun timeLabel(hour: Int, minute: Int): String =
        "%02d:%02d".format(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
}
