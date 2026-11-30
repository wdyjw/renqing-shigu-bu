package com.renqingshigu.app.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "event_types")
data class EventTypeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val builtin: Boolean = false,
    val hidden: Boolean = false,
    val sort: Int = 0
)
