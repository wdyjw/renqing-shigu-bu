package com.renqingshigu.app.core.model

enum class EventStatus(val wire: String) {
    ACTIVE("active"),
    ARCHIVED("archived");

    companion object {
        fun fromWire(value: String): EventStatus =
            entries.firstOrNull { it.wire == value } ?: ACTIVE
    }
}
