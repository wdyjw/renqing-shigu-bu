package com.renqingshigu.app.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.renqingshigu.app.core.database.dao.rows.EntryWithContextRow
import com.renqingshigu.app.core.database.dao.rows.EntryWithEventRow
import com.renqingshigu.app.core.database.dao.rows.EntryWithPersonRow
import com.renqingshigu.app.core.database.dao.rows.MonthDirectionTotalRow
import com.renqingshigu.app.core.database.dao.rows.TypeDirectionTotalRow
import com.renqingshigu.app.core.database.entity.EntryEntity
import com.renqingshigu.app.core.model.Direction
import kotlinx.coroutines.flow.Flow

@Dao
interface EntryDao {

    @Query(
        """
        SELECT e.* FROM entries e
        INNER JOIN events ev ON ev.id = e.event_id AND ev.deleted_at IS NULL
        WHERE e.event_id = :eventId AND e.deleted_at IS NULL
        ORDER BY e.occurred_at DESC, e.created_at DESC
        """
    )
    fun observeForEvent(eventId: String): Flow<List<EntryEntity>>

    @Query(
        """
        SELECT e.* FROM entries e
        INNER JOIN events ev ON ev.id = e.event_id AND ev.deleted_at IS NULL
        WHERE e.person_id = :personId AND e.deleted_at IS NULL
        ORDER BY e.occurred_at DESC, e.created_at DESC
        """
    )
    fun observeForPerson(personId: String): Flow<List<EntryEntity>>

    @Query(
        """
        SELECT en.*,
               ev.title AS event_title,
               et.name AS event_type_name
        FROM entries en
        INNER JOIN events ev ON ev.id = en.event_id AND ev.deleted_at IS NULL
        LEFT JOIN event_types et ON et.id = ev.type_id
        WHERE en.person_id = :personId AND en.deleted_at IS NULL
        ORDER BY en.occurred_at DESC, en.created_at DESC
        """
    )
    fun observeForPersonWithEvent(personId: String): Flow<List<EntryWithEventRow>>

    @Query(
        """
        SELECT en.*,
               p.name AS person_name
        FROM entries en
        INNER JOIN people p ON p.id = en.person_id AND p.deleted_at IS NULL
        WHERE en.event_id = :eventId AND en.deleted_at IS NULL
        ORDER BY en.occurred_at DESC, en.created_at DESC
        """
    )
    fun observeForEventWithPerson(eventId: String): Flow<List<EntryWithPersonRow>>

    @Query(
        """
        SELECT en.*,
               p.name AS person_name,
               ev.title AS event_title,
               et.name AS event_type_name
        FROM entries en
        INNER JOIN events ev ON ev.id = en.event_id AND ev.deleted_at IS NULL
        INNER JOIN people p ON p.id = en.person_id AND p.deleted_at IS NULL
        LEFT JOIN event_types et ON et.id = ev.type_id
        WHERE en.deleted_at IS NULL
        ORDER BY en.occurred_at DESC, en.created_at DESC
        LIMIT :limit
        """
    )
    fun observeRecentWithContext(limit: Int): Flow<List<EntryWithContextRow>>

    @Query(
        """
        SELECT en.*,
               p.name AS person_name,
               ev.title AS event_title,
               et.name AS event_type_name
        FROM entries en
        INNER JOIN events ev ON ev.id = en.event_id AND ev.deleted_at IS NULL
        INNER JOIN people p ON p.id = en.person_id AND p.deleted_at IS NULL
        LEFT JOIN event_types et ON et.id = ev.type_id
        WHERE en.deleted_at IS NULL
        ORDER BY en.occurred_at DESC, en.created_at DESC
        """
    )
    fun observeAllWithContext(): Flow<List<EntryWithContextRow>>

    @Query(
        """
        SELECT CAST(strftime('%m', en.occurred_at / 1000, 'unixepoch', 'localtime') AS INTEGER) AS month,
               en.direction AS direction,
               COALESCE(SUM(en.amount_cents), 0) AS total_cents,
               COUNT(*) AS entry_count
        FROM entries en
        INNER JOIN events ev ON ev.id = en.event_id AND ev.deleted_at IS NULL
        WHERE en.deleted_at IS NULL
          AND en.occurred_at >= :startMillis AND en.occurred_at < :endMillis
        GROUP BY month, en.direction
        ORDER BY month ASC
        """
    )
    fun observeMonthTotals(startMillis: Long, endMillis: Long): Flow<List<MonthDirectionTotalRow>>

    @Query(
        """
        SELECT COALESCE(et.name, '未分类') AS type_name,
               en.direction AS direction,
               COALESCE(SUM(en.amount_cents), 0) AS total_cents,
               COUNT(*) AS entry_count
        FROM entries en
        INNER JOIN events ev ON ev.id = en.event_id AND ev.deleted_at IS NULL
        LEFT JOIN event_types et ON et.id = ev.type_id
        WHERE en.deleted_at IS NULL
          AND en.occurred_at >= :startMillis AND en.occurred_at < :endMillis
        GROUP BY type_name, en.direction
        ORDER BY total_cents DESC
        """
    )
    fun observeTypeTotals(startMillis: Long, endMillis: Long): Flow<List<TypeDirectionTotalRow>>

    @Query(
        """
        SELECT e.* FROM entries e
        INNER JOIN events ev ON ev.id = e.event_id AND ev.deleted_at IS NULL
        WHERE e.person_id = :personId AND e.deleted_at IS NULL
        ORDER BY e.occurred_at DESC, e.created_at DESC
        LIMIT :limit OFFSET :offset
        """
    )
    suspend fun pageForPerson(personId: String, limit: Int, offset: Int): List<EntryEntity>

    @Query(
        """
        SELECT COUNT(*) FROM entries e
        INNER JOIN events ev ON ev.id = e.event_id AND ev.deleted_at IS NULL
        WHERE e.person_id = :personId AND e.deleted_at IS NULL
        """
    )
    suspend fun countForPerson(personId: String): Int

    /** 删除人员前的守卫：即使事件已软删，也不允许删掉有历史记录的人。 */
    @Query("SELECT COUNT(*) FROM entries WHERE person_id = :personId AND deleted_at IS NULL")
    suspend fun countAnyForPerson(personId: String): Int

    @Query(
        """
        SELECT COALESCE(SUM(e.amount_cents), 0) FROM entries e
        INNER JOIN events ev ON ev.id = e.event_id AND ev.deleted_at IS NULL
        WHERE e.person_id = :personId AND e.direction = :direction AND e.deleted_at IS NULL
        """
    )
    suspend fun sumForPerson(personId: String, direction: Direction): Long

    @Query(
        """
        SELECT e.* FROM entries e
        INNER JOIN events ev ON ev.id = e.event_id AND ev.deleted_at IS NULL
        WHERE e.person_id = :personId AND e.direction = :direction AND e.deleted_at IS NULL
        ORDER BY e.occurred_at DESC, e.created_at DESC
        LIMIT 1
        """
    )
    suspend fun lastForPerson(personId: String, direction: Direction): EntryEntity?

    @Query("SELECT COALESCE(SUM(amount_cents), 0) FROM entries WHERE event_id = :eventId AND deleted_at IS NULL")
    suspend fun sumForEvent(eventId: String): Long

    @Query("SELECT COUNT(*) FROM entries WHERE event_id = :eventId AND deleted_at IS NULL")
    suspend fun countForEvent(eventId: String): Int

    @Query("SELECT COUNT(DISTINCT person_id) FROM entries WHERE event_id = :eventId AND deleted_at IS NULL")
    suspend fun distinctPeopleForEvent(eventId: String): Int

    @Query("SELECT * FROM entries WHERE id = :id")
    suspend fun getById(id: String): EntryEntity?

    @Upsert
    suspend fun upsert(entry: EntryEntity)

    @Query("UPDATE entries SET deleted_at = :deletedAt, updated_at = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: String, deletedAt: Long, updatedAt: Long)
}
