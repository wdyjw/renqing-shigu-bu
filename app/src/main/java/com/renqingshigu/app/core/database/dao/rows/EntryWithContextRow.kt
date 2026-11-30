package com.renqingshigu.app.core.database.dao.rows

import androidx.room.ColumnInfo
import androidx.room.Embedded
import com.renqingshigu.app.core.database.entity.EntryEntity

/** 首页最近记录 / 全局搜索：一笔记录带人员与事件上下文。 */
data class EntryWithContextRow(
    @Embedded val entry: EntryEntity,
    @ColumnInfo(name = "person_name") val personName: String,
    @ColumnInfo(name = "event_title") val eventTitle: String,
    @ColumnInfo(name = "event_type_name") val eventTypeName: String?
)
