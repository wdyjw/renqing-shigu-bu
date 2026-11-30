package com.renqingshigu.app.core.database.dao.rows

import androidx.room.ColumnInfo
import androidx.room.Embedded
import com.renqingshigu.app.core.database.entity.EventEntity

data class EventWithTotalsRow(
    @Embedded val event: EventEntity,
    @ColumnInfo(name = "total_cents") val totalCents: Long,
    @ColumnInfo(name = "entry_count") val entryCount: Int,
    @ColumnInfo(name = "person_count") val personCount: Int
)
