package com.renqingshigu.app.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "people",
    indices = [Index("search_key"), Index("name")]
)
data class PersonEntity(
    @PrimaryKey val id: String,
    val name: String,
    val note: String? = null,
    /** 姓名 + 别名 + 拼音（M5 接入拼音），统一小写，用于 LIKE 搜索。 */
    @ColumnInfo(name = "search_key") val searchKey: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null
)
