package com.renqingshigu.app.core.database

import androidx.room.TypeConverter
import com.renqingshigu.app.core.model.Direction
import com.renqingshigu.app.core.model.EventStatus

class Converters {

    @TypeConverter
    fun directionToString(value: Direction): String = value.wire

    @TypeConverter
    fun stringToDirection(value: String): Direction = Direction.fromWire(value)

    @TypeConverter
    fun statusToString(value: EventStatus): String = value.wire

    @TypeConverter
    fun stringToStatus(value: String): EventStatus = EventStatus.fromWire(value)
}
