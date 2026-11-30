package com.renqingshigu.app.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.renqingshigu.app.core.database.entity.EventReminderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {

    @Query("SELECT * FROM event_reminders WHERE event_id = :eventId ORDER BY trigger_at ASC")
    suspend fun forEvent(eventId: String): List<EventReminderEntity>

    @Query("SELECT * FROM event_reminders WHERE event_id = :eventId ORDER BY trigger_at ASC")
    fun observeForEvent(eventId: String): Flow<List<EventReminderEntity>>

    @Query(
        """
        SELECT * FROM event_reminders
        WHERE enabled = 1 AND trigger_at BETWEEN :from AND :to
        ORDER BY trigger_at ASC
        """
    )
    suspend fun upcoming(from: Long, to: Long): List<EventReminderEntity>

    @Query("SELECT * FROM event_reminders WHERE enabled = 1 ORDER BY trigger_at ASC")
    suspend fun allEnabled(): List<EventReminderEntity>

    @Upsert
    suspend fun upsertAll(items: List<EventReminderEntity>)

    @Query("UPDATE event_reminders SET trigger_at = :triggerAt WHERE id = :id")
    suspend fun updateTriggerAt(id: String, triggerAt: Long)

    @Query("DELETE FROM event_reminders WHERE event_id = :eventId")
    suspend fun deleteForEvent(eventId: String)

    @Query("DELETE FROM event_reminders WHERE id = :id")
    suspend fun deleteById(id: String)
}
