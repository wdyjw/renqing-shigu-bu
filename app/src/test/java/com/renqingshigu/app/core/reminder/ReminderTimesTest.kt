package com.renqingshigu.app.core.reminder

import com.google.common.truth.Truth.assertThat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Test

class ReminderTimesTest {

    private val zone = ZoneId.of("Asia/Shanghai")
    private val eventDay = LocalDate.of(2026, 12, 6).toEpochDay()

    @Test
    fun computesOneDayBeforeAtLocalTime() {
        val millis = ReminderTimes.triggerAt(eventDay, offsetDays = 1, hour = 9, minute = 30, zone = zone)

        val local = Instant.ofEpochMilli(millis).atZone(zone).toLocalDateTime()
        assertThat(local).isEqualTo(LocalDateTime.of(2026, 12, 5, 9, 30))
    }

    @Test
    fun computesSameDayAndSevenDaysBefore() {
        val sameDay = ReminderTimes.triggerAt(eventDay, 0, 8, 0, zone)
        val weekBefore = ReminderTimes.triggerAt(eventDay, 7, 18, 5, zone)

        assertThat(Instant.ofEpochMilli(sameDay).atZone(zone).toLocalDateTime())
            .isEqualTo(LocalDateTime.of(2026, 12, 6, 8, 0))
        assertThat(Instant.ofEpochMilli(weekBefore).atZone(zone).toLocalDateTime())
            .isEqualTo(LocalDateTime.of(2026, 11, 29, 18, 5))
    }

    @Test
    fun isFutureComparesWithNow() {
        assertThat(ReminderTimes.isFuture(2_000L, now = 1_000L)).isTrue()
        assertThat(ReminderTimes.isFuture(1_000L, now = 1_000L)).isFalse()
    }

    @Test
    fun labelsReadNaturally() {
        assertThat(ReminderTimes.offsetLabel(0)).isEqualTo("当天")
        assertThat(ReminderTimes.offsetLabel(3)).isEqualTo("提前 3 天")
        assertThat(ReminderTimes.timeLabel(9, 5)).isEqualTo("09:05")
    }
}
