package com.renqingshigu.app.core.database.dao.rows

import androidx.room.ColumnInfo
import com.renqingshigu.app.core.model.Direction

/** 统计查询：按自然月 + 方向聚合。 */
data class MonthDirectionTotalRow(
    @ColumnInfo(name = "month") val month: Int,
    val direction: Direction,
    @ColumnInfo(name = "total_cents") val totalCents: Long,
    @ColumnInfo(name = "entry_count") val entryCount: Int
)

/** 统计查询：按事件类型 + 方向聚合。 */
data class TypeDirectionTotalRow(
    @ColumnInfo(name = "type_name") val typeName: String,
    val direction: Direction,
    @ColumnInfo(name = "total_cents") val totalCents: Long,
    @ColumnInfo(name = "entry_count") val entryCount: Int
)
