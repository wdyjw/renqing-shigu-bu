package com.renqingshigu.app.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.renqingshigu.app.core.model.Direction

@Entity(
    tableName = "entries",
    foreignKeys = [
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["id"],
            childColumns = ["event_id"]
        ),
        ForeignKey(
            entity = PersonEntity::class,
            parentColumns = ["id"],
            childColumns = ["person_id"]
        )
    ],
    indices = [
        Index(value = ["person_id", "occurred_at", "created_at"]),
        Index("event_id"),
        Index("deleted_at")
    ]
)
data class EntryEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "event_id") val eventId: String,
    @ColumnInfo(name = "person_id") val personId: String,
    val direction: Direction,
    /** 金额单位：分，禁止浮点。 */
    @ColumnInfo(name = "amount_cents") val amountCents: Long,
    val item: String? = null,
    val note: String? = null,
    val recorder: String? = null,
    /** epochMillis，用于同一天内的先后排序。 */
    @ColumnInfo(name = "occurred_at") val occurredAt: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null
)
