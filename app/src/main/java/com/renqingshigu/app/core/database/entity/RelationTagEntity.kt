package com.renqingshigu.app.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "relation_tags",
    indices = [Index(value = ["name"], unique = true)]
)
data class RelationTagEntity(
    @PrimaryKey val id: String,
    val name: String,
    val color: Int = 0,
    val sort: Int = 0,
    val builtin: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long
)
