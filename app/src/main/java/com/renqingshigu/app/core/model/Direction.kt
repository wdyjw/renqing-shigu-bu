package com.renqingshigu.app.core.model

/** 收 / 送。落库为 "in" / "out"，避免枚举序号变化导致数据错乱。 */
enum class Direction(val wire: String) {
    IN("in"),
    OUT("out");

    companion object {
        fun fromWire(value: String): Direction =
            entries.firstOrNull { it.wire == value } ?: IN
    }
}
