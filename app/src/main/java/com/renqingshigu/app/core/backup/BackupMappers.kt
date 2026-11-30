package com.renqingshigu.app.core.backup

import com.renqingshigu.app.core.database.entity.EntryEntity
import com.renqingshigu.app.core.database.entity.EventEntity
import com.renqingshigu.app.core.database.entity.EventReminderEntity
import com.renqingshigu.app.core.database.entity.EventTypeEntity
import com.renqingshigu.app.core.database.entity.PersonAliasEntity
import com.renqingshigu.app.core.database.entity.PersonEntity
import com.renqingshigu.app.core.database.entity.PersonRelationEntity
import com.renqingshigu.app.core.database.entity.RelationTagEntity
import com.renqingshigu.app.core.model.Direction
import com.renqingshigu.app.core.model.EventStatus

fun RelationTagEntity.toBackup(): RelationTagBackup = RelationTagBackup(
    id = id,
    name = name,
    color = color,
    sort = sort,
    builtin = builtin,
    createdAt = createdAt
)

fun RelationTagBackup.toEntity(): RelationTagEntity = RelationTagEntity(
    id = id,
    name = name,
    color = color,
    sort = sort,
    builtin = builtin,
    createdAt = createdAt
)

fun PersonEntity.toBackup(): PersonBackup = PersonBackup(
    id = id,
    name = name,
    note = note,
    searchKey = searchKey,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt
)

fun PersonBackup.toEntity(): PersonEntity = PersonEntity(
    id = id,
    name = name,
    note = note,
    searchKey = searchKey,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt
)

fun PersonAliasEntity.toBackup(): PersonAliasBackup = PersonAliasBackup(
    id = id,
    personId = personId,
    alias = alias
)

fun PersonAliasBackup.toEntity(): PersonAliasEntity = PersonAliasEntity(
    id = id,
    personId = personId,
    alias = alias
)

fun PersonRelationEntity.toBackup(): PersonRelationBackup = PersonRelationBackup(
    personId = personId,
    tagId = tagId
)

fun PersonRelationBackup.toEntity(): PersonRelationEntity = PersonRelationEntity(
    personId = personId,
    tagId = tagId
)

fun EventTypeEntity.toBackup(): EventTypeBackup = EventTypeBackup(
    id = id,
    name = name,
    builtin = builtin,
    hidden = hidden,
    sort = sort
)

fun EventTypeBackup.toEntity(): EventTypeEntity = EventTypeEntity(
    id = id,
    name = name,
    builtin = builtin,
    hidden = hidden,
    sort = sort
)

fun EventEntity.toBackup(): EventBackup = EventBackup(
    id = id,
    title = title,
    typeId = typeId,
    eventDate = eventDate,
    location = location,
    direction = direction.wire,
    note = note,
    status = status.wire,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt
)

fun EventBackup.toEntity(): EventEntity = EventEntity(
    id = id,
    title = title,
    typeId = typeId,
    eventDate = eventDate,
    location = location,
    direction = Direction.fromWire(direction),
    note = note,
    status = EventStatus.fromWire(status),
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt
)

fun EntryEntity.toBackup(): EntryBackup = EntryBackup(
    id = id,
    eventId = eventId,
    personId = personId,
    direction = direction.wire,
    amountCents = amountCents,
    item = item,
    note = note,
    recorder = recorder,
    occurredAt = occurredAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt
)

fun EntryBackup.toEntity(): EntryEntity = EntryEntity(
    id = id,
    eventId = eventId,
    personId = personId,
    direction = Direction.fromWire(direction),
    amountCents = amountCents,
    item = item,
    note = note,
    recorder = recorder,
    occurredAt = occurredAt,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt
)

fun EventReminderEntity.toBackup(): EventReminderBackup = EventReminderBackup(
    id = id,
    eventId = eventId,
    triggerAt = triggerAt,
    offsetDays = offsetDays,
    hour = hour,
    minute = minute,
    enabled = enabled,
    createdAt = createdAt
)

fun EventReminderBackup.toEntity(): EventReminderEntity = EventReminderEntity(
    id = id,
    eventId = eventId,
    triggerAt = triggerAt,
    offsetDays = offsetDays,
    hour = hour,
    minute = minute,
    enabled = enabled,
    createdAt = createdAt
)
