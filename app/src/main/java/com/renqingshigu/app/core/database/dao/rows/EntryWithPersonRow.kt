package com.renqingshigu.app.core.database.dao.rows

import androidx.room.ColumnInfo
import androidx.room.Embedded
import com.renqingshigu.app.core.database.entity.EntryEntity

data class EntryWithPersonRow(
    @Embedded val entry: EntryEntity,
    @ColumnInfo(name = "person_name") val personName: String
)
