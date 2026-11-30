package com.renqingshigu.app.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.renqingshigu.app.core.database.dao.rows.EventWithTotalsRow
import com.renqingshigu.app.core.database.entity.EventEntity
import com.renqingshigu.app.core.database.entity.EventTypeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EventDao {

    @Query("SELECT * FROM events WHERE deleted_at IS NULL ORDER BY event_date DESC, created_at DESC")
    fun observeAll(): Flow<List<EventEntity>>

    @Query(
        """
        SELECT e.*,
               COALESCE(SUM(en.amount_cents), 0) AS total_cents,
               COUNT(en.id) AS entry_count,
               COUNT(DISTINCT en.person_id) AS person_count
        FROM events e
        LEFT JOIN entries en ON en.event_id = e.id AND en.deleted_at IS NULL
        WHERE e.deleted_at IS NULL
        GROUP BY e.id
        ORDER BY e.event_date DESC, e.created_at DESC
        """
    )
    fun observeSummaries(): Flow<List<EventWithTotalsRow>>

    @Query("SELECT * FROM events WHERE id = :id AND deleted_at IS NULL")
    suspend fun getById(id: String): EventEntity?

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun getByIdIncludingDeleted(id: String): EventEntity?

    @Upsert
    suspend fun upsert(event: EventEntity)

    @Query("UPDATE events SET deleted_at = :deletedAt, updated_at = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: String, deletedAt: Long, updatedAt: Long)

    @Query("SELECT * FROM event_types ORDER BY sort ASC, name ASC")
    fun observeTypes(): Flow<List<EventTypeEntity>>

    @Query("SELECT * FROM event_types ORDER BY sort ASC, name ASC")
    suspend fun allTypes(): List<EventTypeEntity>

    @Query("SELECT * FROM event_types WHERE id = :id")
    suspend fun typeById(id: String): EventTypeEntity?

    @Upsert
    suspend fun upsertType(type: EventTypeEntity)

    @Query("UPDATE event_types SET hidden = :hidden WHERE id = :id")
    suspend fun setTypeHidden(id: String, hidden: Boolean)
}
