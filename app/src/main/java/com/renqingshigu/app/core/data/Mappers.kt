package com.renqingshigu.app.core.data

import com.renqingshigu.app.core.database.dao.rows.DeletedEntryRow
import com.renqingshigu.app.core.database.dao.rows.EntryWithContextRow
import com.renqingshigu.app.core.database.dao.rows.EntryWithEventRow
import com.renqingshigu.app.core.database.dao.rows.EntryWithPersonRow
import com.renqingshigu.app.core.database.dao.rows.EventWithTotalsRow
import com.renqingshigu.app.core.database.entity.EntryEntity
import com.renqingshigu.app.core.database.entity.EventEntity
import com.renqingshigu.app.core.database.entity.EventReminderEntity
import com.renqingshigu.app.core.database.entity.EventTypeEntity
import com.renqingshigu.app.core.database.entity.PersonEntity
import com.renqingshigu.app.core.database.entity.RelationTagEntity
import com.renqingshigu.app.core.model.DeletedEntry
import com.renqingshigu.app.core.model.Entry
import com.renqingshigu.app.core.model.EntryWithContext
import com.renqingshigu.app.core.model.EntryWithEvent
import com.renqingshigu.app.core.model.EntryWithPerson
import com.renqingshigu.app.core.model.Event
import com.renqingshigu.app.core.model.EventReminder
import com.renqingshigu.app.core.model.EventSummary
import com.renqingshigu.app.core.model.EventTotals
import com.renqingshigu.app.core.model.EventType
import com.renqingshigu.app.core.model.Person
import com.renqingshigu.app.core.model.RelationTag
import com.renqingshigu.app.core.search.SearchKeys

fun RelationTagEntity.toDomain(): RelationTag = RelationTag(
    id = id,
    name = name,
    color = color,
    sort = sort,
    builtin = builtin
)

fun RelationTag.toEntity(createdAt: Long = System.currentTimeMillis()): RelationTagEntity =
    RelationTagEntity(
        id = id,
        name = name,
        color = color,
        sort = sort,
        builtin = builtin,
        createdAt = createdAt
    )

fun EventTypeEntity.toDomain(): EventType = EventType(
    id = id,
    name = name,
    builtin = builtin,
    hidden = hidden,
    sort = sort
)

fun EventType.toEntity(): EventTypeEntity = EventTypeEntity(
    id = id,
    name = name,
    builtin = builtin,
    hidden = hidden,
    sort = sort
)

fun PersonEntity.toDomain(
    aliases: List<String>,
    tags: List<RelationTag>
): Person = Person(
    id = id,
    name = name,
    aliases = aliases,
    note = note,
    tags = tags,
    searchKey = searchKey,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt
)

fun Person.toEntity(searchKey: String): PersonEntity = PersonEntity(
    id = id,
    name = name,
    note = note,
    searchKey = searchKey,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt
)

fun EventEntity.toDomain(type: EventType?): Event = Event(
    id = id,
    title = title,
    type = type,
    date = eventDate,
    location = location,
    direction = direction,
    note = note,
    status = status,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt
)

fun Event.toEntity(): EventEntity = EventEntity(
    id = id,
    title = title,
    typeId = type?.id,
    eventDate = date,
    location = location,
    direction = direction,
    note = note,
    status = status,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt
)

fun EntryEntity.toDomain(): Entry = Entry(
    id = id,
    eventId = eventId,
    personId = personId,
    direction = direction,
    amountCents = amountCents,
    item = item,
    note = note,
    recorder = recorder,
    occurredAt = occurredAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt
)

fun EventWithTotalsRow.toSummary(type: EventType?): EventSummary = EventSummary(
    event = event.toDomain(type),
    totals = EventTotals(
        totalCents = totalCents,
        entryCount = entryCount,
        personCount = personCount
    )
)

fun EntryWithEventRow.toDomain(): EntryWithEvent = EntryWithEvent(
    entry = entry.toDomain(),
    eventTitle = eventTitle,
    eventTypeName = eventTypeName
)

fun EntryWithPersonRow.toDomain(): EntryWithPerson = EntryWithPerson(
    entry = entry.toDomain(),
    personName = personName
)

fun EntryWithContextRow.toDomain(): EntryWithContext = EntryWithContext(
    entry = entry.toDomain(),
    personName = personName,
    eventTitle = eventTitle,
    eventTypeName = eventTypeName
)

fun DeletedEntryRow.toDomain(): DeletedEntry = DeletedEntry(
    entry = entry.toDomain(),
    personName = personName,
    eventTitle = eventTitle,
    eventDeletedAt = eventDeletedAt
)

fun EventReminderEntity.toDomain(): EventReminder = EventReminder(
    id = id,
    eventId = eventId,
    triggerAt = triggerAt,
    offsetDays = offsetDays,
    hour = hour,
    minute = minute,
    enabled = enabled
)

fun EventReminder.toEntity(createdAt: Long = System.currentTimeMillis()): EventReminderEntity =
    EventReminderEntity(
        id = id,
        eventId = eventId,
        triggerAt = triggerAt,
        offsetDays = offsetDays,
        hour = hour,
        minute = minute,
        enabled = enabled,
        createdAt = createdAt
    )

fun Entry.toEntity(): EntryEntity = EntryEntity(
    id = id,
    eventId = eventId,
    personId = personId,
    direction = direction,
    amountCents = amountCents,
    item = item,
    note = note,
    recorder = recorder,
    occurredAt = occurredAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt
)

/** 姓名 + 别名 + 全拼 + 首字母；保存人员时重建。 */
fun buildSearchKey(name: String, aliases: List<String>): String =
    SearchKeys.build(name, aliases)
