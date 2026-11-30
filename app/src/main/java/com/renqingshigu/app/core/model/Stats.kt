package com.renqingshigu.app.core.model

/** 单个自然月的收 / 送合计。month 为 1..12。 */
data class MonthTotals(
    val month: Int,
    val inCents: Long = 0,
    val outCents: Long = 0,
    val count: Int = 0
) {
    val totalCents: Long get() = inCents + outCents
    val netCents: Long get() = inCents - outCents
}

/** 按事件类型的收 / 送合计。 */
data class TypeTotals(
    val typeName: String,
    val inCents: Long = 0,
    val outCents: Long = 0,
    val count: Int = 0
) {
    val totalCents: Long get() = inCents + outCents
    val netCents: Long get() = inCents - outCents
}

/** 年度统计快照；months 固定 12 项，便于图表直接布局。 */
data class YearStats(
    val year: Int,
    val totalInCents: Long = 0,
    val totalOutCents: Long = 0,
    val entryCount: Int = 0,
    val months: List<MonthTotals> = emptyList(),
    val types: List<TypeTotals> = emptyList()
) {
    val netCents: Long get() = totalInCents - totalOutCents
    val isEmpty: Boolean get() = entryCount == 0
}
