package com.renqingshigu.app.core.model

/** 人员还礼参考所需的聚合数据。 */
data class PersonSummary(
    val person: Person,
    val totalInCents: Long,
    val totalOutCents: Long,
    val lastIn: Entry?,
    val lastOut: Entry?
) {
    val netCents: Long get() = totalInCents - totalOutCents
}

/** 事件维度的合计。 */
data class EventTotals(
    val totalCents: Long,
    val entryCount: Int,
    val personCount: Int
)

/** 事件列表卡片：事件 + 合计。 */
data class EventSummary(
    val event: Event,
    val totals: EventTotals
)

/** 人员时间线：记录 + 所属事件信息。 */
data class EntryWithEvent(
    val entry: Entry,
    val eventTitle: String,
    val eventTypeName: String?
)

/** 事件详情列表：记录 + 人员姓名。 */
data class EntryWithPerson(
    val entry: Entry,
    val personName: String
)

/** 首页 / 搜索用：记录 + 人员 + 事件信息。 */
data class EntryWithContext(
    val entry: Entry,
    val personName: String,
    val eventTitle: String,
    val eventTypeName: String?
)

/** 回收站里的往来记录；所属事件本身可能也已删除。 */
data class DeletedEntry(
    val entry: Entry,
    val personName: String?,
    val eventTitle: String?,
    val eventDeletedAt: Long?
) {
    val eventDeleted: Boolean get() = eventDeletedAt != null
}
