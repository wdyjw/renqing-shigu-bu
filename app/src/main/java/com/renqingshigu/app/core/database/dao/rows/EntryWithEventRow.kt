package com.renqingshigu.app.core.database.dao.rows

import androidx.room.ColumnInfo
import androidx.room.Embedded
import com.renqingshigu.app.core.database.entity.EntryEntity

data class EntryWithEventRow(
    @Embedded val entry: EntryEntity,
    @ColumnInfo(name = "event_title") val eventTitle: String,
    @ColumnInfo(name = "event_type_name") val eventTypeName: String?
)
