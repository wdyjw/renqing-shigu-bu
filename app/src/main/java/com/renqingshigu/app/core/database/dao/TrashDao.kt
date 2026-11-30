package com.renqingshigu.app.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import com.renqingshigu.app.core.database.dao.rows.DeletedEntryRow
import com.renqingshigu.app.core.database.entity.EventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TrashDao {

    @Query("SELECT * FROM events WHERE deleted_at IS NOT NULL ORDER BY deleted_at DESC")
    fun observeDeletedEvents(): Flow<List<EventEntity>>

    @Query(
        """
        SELECT en.*,
               p.name AS person_name,
               ev.title AS event_title,
               ev.deleted_at AS event_deleted_at
        FROM entries en
        LEFT JOIN events ev ON ev.id = en.event_id
        LEFT JOIN people p ON p.id = en.person_id
        WHERE en.deleted_at IS NOT NULL
        ORDER BY en.deleted_at DESC
        """
    )
    fun observeDeletedEntries(): Flow<List<DeletedEntryRow>>

    @Query(
        """
        UPDATE events
        SET deleted_at = NULL, updated_at = :now
        WHERE id = :eventId AND deleted_at IS NOT NULL
        """
    )
    suspend fun restoreEvent(eventId: String, now: Long): Int

    @Query(
        """
        UPDATE entries
        SET deleted_at = NULL, updated_at = :now
        WHERE id = :entryId AND deleted_at IS NOT NULL
        """
    )
    suspend fun restoreEntry(entryId: String, now: Long): Int

    /** 事件被永久清理前，先删掉它名下的所有记录（无论记录本身是否软删）。 */
    @Query(
        """
        DELETE FROM entries
        WHERE event_id IN (
            SELECT id FROM events WHERE deleted_at IS NOT NULL AND deleted_at < :cutoff
        )
        """
    )
    suspend fun purgeEntriesOfOldDeletedEvents(cutoff: Long): Int

    /** 先删记录，再删提醒，最后删事件，避免外键约束。 */
    @Query("DELETE FROM entries WHERE deleted_at IS NOT NULL AND deleted_at < :cutoff")
    suspend fun purgeOldDeletedEntries(cutoff: Long): Int

    @Query(
        """
        DELETE FROM event_reminders
        WHERE event_id IN (
            SELECT id FROM events WHERE deleted_at IS NOT NULL AND deleted_at < :cutoff
        )
        """
    )
    suspend fun purgeOldDeletedEventReminders(cutoff: Long): Int

    @Query("DELETE FROM events WHERE deleted_at IS NOT NULL AND deleted_at < :cutoff")
    suspend fun purgeOldDeletedEvents(cutoff: Long): Int
}
