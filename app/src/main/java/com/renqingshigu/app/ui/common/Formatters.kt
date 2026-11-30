package com.renqingshigu.app.ui.common

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val monthDayFormatter = DateTimeFormatter.ofPattern("MM/dd")
private val dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

/** 金额以「分」存储，展示为「¥1,234」或「¥1,234.50」。 */
fun formatMoney(cents: Long): String {
    val negative = cents < 0
    val abs = if (negative) -cents else cents
    val yuan = abs / 100
    val fen = abs % 100
    val grouped = yuan.toString()
        .reversed()
        .chunked(3)
        .joinToString(",")
        .reversed()
    val decimals = if (fen == 0L) "" else ".%02d".format(fen)
    return buildString {
        if (negative) append('-')
        append('¥')
        append(grouped)
        append(decimals)
    }
}

fun signedMoney(cents: Long): String = when {
    cents > 0 -> "+${formatMoney(cents)}"
    else -> formatMoney(cents)
}

/** 读屏用金额，例如 60000 -> “600 元”、605 -> “6.05 元”。 */
fun moneyDescription(cents: Long): String {
    val sign = if (cents < 0) "负" else ""
    val abs = if (cents < 0) -cents else cents
    val yuan = abs / 100
    val fen = abs % 100
    return if (fen == 0L) {
        "$sign$yuan 元"
    } else {
        "$sign$yuan.${fen.toString().padStart(2, '0')} 元"
    }
}

/** 录入过程中的金额文本，例如 "600" -> "600"、"1200" -> "1,200"、"600.5" -> "600.5"。 */
fun formatAmountInput(text: String): String {
    if (text.isEmpty()) return "0"
    val parts = text.split('.')
    val integerPart = parts[0].ifEmpty { "0" }
    val grouped = integerPart
        .reversed()
        .chunked(3)
        .joinToString(",")
        .reversed()
    return if (text.contains('.')) {
        "$grouped.${parts.getOrNull(1).orEmpty()}"
    } else {
        grouped
    }
}

fun formatDate(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).toString()

fun formatMonthDay(epochDay: Long): String =
    LocalDate.ofEpochDay(epochDay).format(monthDayFormatter)

fun formatMillisDate(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .toString()

fun formatMillisMonthDay(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(monthDayFormatter)

fun formatMillisDateTime(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .format(dateTimeFormatter)

/** 图表纵轴用的紧凑金额，如 6,000 / 1.2万。 */
fun formatCompactMoney(cents: Long): String {
    val yuan = cents / 100
    return when {
        yuan >= 10_000 -> {
            val wan = yuan / 10_000.0
            val text = if (wan >= 10) wan.toInt().toString() else "%.1f".format(wan).removeSuffix(".0")
            "${text}万"
        }

        else -> yuan.toString()
            .reversed()
            .chunked(3)
            .joinToString(",")
            .reversed()
    }
}

fun relativeDayLabel(epochDay: Long, today: LocalDate = LocalDate.now()): String {
    val days = epochDay - today.toEpochDay()
    return when {
        days < 0 -> "已过"
        days == 0L -> "今天"
        days == 1L -> "明天"
        days <= 7 -> "还有 $days 天"
        else -> "$days 天后"
    }
}

fun epochDayToLocalDate(epochDay: Long): LocalDate = LocalDate.ofEpochDay(epochDay)

fun todayEpochDay(): Long = LocalDate.now().toEpochDay()
