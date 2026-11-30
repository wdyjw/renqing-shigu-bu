package com.renqingshigu.app.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.renqingshigu.app.core.model.Direction
import com.renqingshigu.app.core.model.EventStatus

@Entity(
    tableName = "events",
    foreignKeys = [
        ForeignKey(
            entity = EventTypeEntity::class,
            parentColumns = ["id"],
            childColumns = ["type_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("event_date"),
        Index("deleted_at"),
        Index("type_id")
    ]
)
data class EventEntity(
    @PrimaryKey val id: String,
    val title: String,
    @ColumnInfo(name = "type_id") val typeId: String? = null,
    /** epochDay，本地日期，避免时区漂移。 */
    @ColumnInfo(name = "event_date") val eventDate: Long,
    val location: String? = null,
    val direction: Direction,
    val note: String? = null,
    val status: EventStatus = EventStatus.ACTIVE,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null
)
