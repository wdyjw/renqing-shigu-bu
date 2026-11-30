package com.renqingshigu.app.reminder

import com.renqingshigu.app.core.data.LedgerRepository
import com.renqingshigu.app.core.model.EventReminder
import com.renqingshigu.app.core.reminder.ReminderTimes
import kotlinx.coroutines.flow.first

/**
 * 提醒的保存、取消与重新排期。
 * 提醒时间始终由事件日期重新计算，避免时区变化后沿用旧绝对时间。
 */
class ReminderService(
    private val repository: LedgerRepository,
    private val scheduler: ReminderScheduler
) {

    suspend fun saveReminders(eventId: String, reminders: List<EventReminder>) {
        val event = repository.event(eventId) ?: return
        val now = System.currentTimeMillis()
        val normalized = reminders.map { reminder ->
            reminder.copy(
                eventId = eventId,
                triggerAt = ReminderTimes.triggerAt(
                    eventEpochDay = event.date,
                    offsetDays = reminder.offsetDays,
                    hour = reminder.hour,
                    minute = reminder.minute
                )
            )
        }

        val previous = repository.remindersForEvent(eventId)
        repository.replaceReminders(eventId, normalized)
        previous.forEach { scheduler.cancel(it.id) }
        normalized
            .filter { it.enabled && it.triggerAt > now }
            .forEach { scheduler.schedule(it, event.title) }
    }

    suspend fun clearReminders(eventId: String) {
        val previous = repository.remindersForEvent(eventId)
        repository.replaceReminders(eventId, emptyList())
        previous.forEach { scheduler.cancel(it.id) }
    }

    suspend fun cancelReminder(reminderId: String) {
        repository.deleteReminder(reminderId)
        scheduler.cancel(reminderId)
    }

    /** 导入备份后取消旧数据的闹钟；随后调用 [rescheduleAll] 重建新数据的闹钟。 */
    fun cancelScheduled(reminderIds: List<String>) {
        reminderIds.forEach { scheduler.cancel(it) }
    }

    /** 冷启动 / 开机 / 时区变化后重建所有未来闹钟。 */
    suspend fun rescheduleAll() {
        val events = repository.observeEvents().first().associateBy { it.id }
        val now = System.currentTimeMillis()

        repository.allEnabledReminders().forEach { reminder ->
            val event = events[reminder.eventId]
            if (event == null) {
                scheduler.cancel(reminder.id)
                return@forEach
            }

            val triggerAt = ReminderTimes.triggerAt(
                eventEpochDay = event.date,
                offsetDays = reminder.offsetDays,
                hour = reminder.hour,
                minute = reminder.minute
            )
            if (triggerAt != reminder.triggerAt) {
                repository.updateReminderTriggerAt(reminder.id, triggerAt)
            }

            if (triggerAt > now) {
                scheduler.schedule(reminder.copy(triggerAt = triggerAt), event.title)
            } else {
                scheduler.cancel(reminder.id)
            }
        }
    }
}
