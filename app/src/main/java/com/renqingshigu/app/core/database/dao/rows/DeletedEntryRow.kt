package com.renqingshigu.app.core.database.dao.rows

import androidx.room.ColumnInfo
import androidx.room.Embedded
import com.renqingshigu.app.core.database.entity.EntryEntity

data class DeletedEntryRow(
    @Embedded val entry: EntryEntity,
    @ColumnInfo(name = "person_name") val personName: String?,
    @ColumnInfo(name = "event_title") val eventTitle: String?,
    @ColumnInfo(name = "event_deleted_at") val eventDeletedAt: Long?
)
