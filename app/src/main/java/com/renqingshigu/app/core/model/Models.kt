package com.renqingshigu.app.core.model

/** 关系标签，例如：亲戚、朋友、同事。 */
data class RelationTag(
    val id: String,
    val name: String,
    val color: Int = 0,
    val sort: Int = 0,
    val builtin: Boolean = false
)

/** 人员。别名与标签在仓库层装配。 */
data class Person(
    val id: String,
    val name: String,
    val aliases: List<String> = emptyList(),
    val note: String? = null,
    val tags: List<RelationTag> = emptyList(),
    /** 姓名 + 别名 + 全拼 + 首字母，小写；由仓库层维护。 */
    val searchKey: String = "",
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null
)

/** 事件类型，例如：婚嫁、满月、乔迁。 */
data class EventType(
    val id: String,
    val name: String,
    val builtin: Boolean = false,
    val hidden: Boolean = false,
    val sort: Int = 0
)

/** 事件（一次办事 / 酒席）。date 为 epochDay。 */
data class Event(
    val id: String,
    val title: String,
    val type: EventType? = null,
    val date: Long,
    val location: String? = null,
    val direction: Direction,
    val note: String? = null,
    val status: EventStatus = EventStatus.ACTIVE,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null
)

/** 一笔往来记录。金额单位：分。 */
data class Entry(
    val id: String,
    val eventId: String,
    val personId: String,
    val direction: Direction,
    val amountCents: Long,
    val item: String? = null,
    val note: String? = null,
    val recorder: String? = null,
    val occurredAt: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null
)

/** 事件提醒。triggerAt 为 epochMillis，落库前算好。 */
data class EventReminder(
    val id: String,
    val eventId: String,
    val triggerAt: Long,
    val offsetDays: Int,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean = true
)
