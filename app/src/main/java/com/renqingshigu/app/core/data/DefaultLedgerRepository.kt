package com.renqingshigu.app.core.data

import androidx.room.withTransaction
import com.renqingshigu.app.core.database.AppDatabase
import com.renqingshigu.app.core.database.entity.PersonAliasEntity
import com.renqingshigu.app.core.database.entity.PersonEntity
import com.renqingshigu.app.core.database.entity.PersonRelationEntity
import com.renqingshigu.app.core.model.Direction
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
import com.renqingshigu.app.core.model.MonthTotals
import com.renqingshigu.app.core.model.Person
import com.renqingshigu.app.core.model.PersonSummary
import com.renqingshigu.app.core.model.RelationTag
import com.renqingshigu.app.core.model.TypeTotals
import com.renqingshigu.app.core.model.YearStats
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class DefaultLedgerRepository(
    private val database: AppDatabase
) : LedgerRepository {

    private val personDao = database.personDao()
    private val eventDao = database.eventDao()
    private val entryDao = database.entryDao()
    private val tagDao = database.relationTagDao()
    private val reminderDao = database.reminderDao()
    private val trashDao = database.trashDao()

    override fun observePeople(): Flow<List<Person>> =
        personDao.observeAll().map { rows -> hydratePeople(rows) }

    override fun observeEvents(): Flow<List<Event>> =
        combine(eventDao.observeAll(), eventDao.observeTypes()) { events, types ->
            val typeById = types.associate { it.id to it.toDomain() }
            events.map { entity -> entity.toDomain(entity.typeId?.let(typeById::get)) }
        }

    override fun observeEventSummaries(): Flow<List<EventSummary>> =
        combine(eventDao.observeSummaries(), eventDao.observeTypes()) { rows, types ->
            val typeById = types.associate { it.id to it.toDomain() }
            rows.map { row -> row.toSummary(row.event.typeId?.let(typeById::get)) }
        }

    override fun observeEventTypes(): Flow<List<EventType>> =
        eventDao.observeTypes().map { rows -> rows.map { it.toDomain() } }

    override fun observeRelationTags(): Flow<List<RelationTag>> =
        tagDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observeEntriesForEvent(eventId: String): Flow<List<Entry>> =
        entryDao.observeForEvent(eventId).map { rows -> rows.map { it.toDomain() } }

    override fun observeEntriesForPerson(personId: String): Flow<List<Entry>> =
        entryDao.observeForPerson(personId).map { rows -> rows.map { it.toDomain() } }

    override fun observeEventEntries(eventId: String): Flow<List<EntryWithPerson>> =
        entryDao.observeForEventWithPerson(eventId).map { rows -> rows.map { it.toDomain() } }

    override fun observePersonEntries(personId: String): Flow<List<EntryWithEvent>> =
        entryDao.observeForPersonWithEvent(personId).map { rows -> rows.map { it.toDomain() } }

    override fun observeRecentEntries(limit: Int): Flow<List<EntryWithContext>> =
        entryDao.observeRecentWithContext(limit).map { rows -> rows.map { it.toDomain() } }

    override fun observeAllEntriesWithContext(): Flow<List<EntryWithContext>> =
        entryDao.observeAllWithContext().map { rows -> rows.map { it.toDomain() } }

    override fun observeReminders(eventId: String): Flow<List<EventReminder>> =
        reminderDao.observeForEvent(eventId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun remindersForEvent(eventId: String): List<EventReminder> =
        reminderDao.forEvent(eventId).map { it.toDomain() }

    override suspend fun allEnabledReminders(): List<EventReminder> =
        reminderDao.allEnabled().map { it.toDomain() }

    override suspend fun replaceReminders(eventId: String, reminders: List<EventReminder>) {
        database.withTransaction {
            reminderDao.deleteForEvent(eventId)
            if (reminders.isNotEmpty()) {
                reminderDao.upsertAll(reminders.map { it.toEntity() })
            }
        }
    }

    override suspend fun updateReminderTriggerAt(reminderId: String, triggerAt: Long) {
        reminderDao.updateTriggerAt(reminderId, triggerAt)
    }

    override suspend fun deleteReminder(reminderId: String) {
        reminderDao.deleteById(reminderId)
    }

    override fun observeDeletedEvents(): Flow<List<Event>> =
        combine(trashDao.observeDeletedEvents(), eventDao.observeTypes()) { rows, types ->
            val typeById = types.associate { it.id to it.toDomain() }
            rows.map { row -> row.toDomain(row.typeId?.let(typeById::get)) }
        }

    override fun observeDeletedEntries(): Flow<List<DeletedEntry>> =
        trashDao.observeDeletedEntries().map { rows -> rows.map { it.toDomain() } }

    override suspend fun restoreEvent(eventId: String, at: Long): Boolean =
        trashDao.restoreEvent(eventId, at) > 0

    override suspend fun restoreEntry(entryId: String, at: Long): Boolean =
        trashDao.restoreEntry(entryId, at) > 0

    override suspend fun purgeTrash(olderThan: Long) {
        database.withTransaction {
            trashDao.purgeEntriesOfOldDeletedEvents(olderThan)
            trashDao.purgeOldDeletedEntries(olderThan)
            trashDao.purgeOldDeletedEventReminders(olderThan)
            trashDao.purgeOldDeletedEvents(olderThan)
        }
    }

    override fun observeYearStats(year: Int): Flow<YearStats> {
        val zone = ZoneId.systemDefault()
        val startMillis = LocalDate.of(year, 1, 1)
            .atStartOfDay(zone)
            .toInstant()
            .toEpochMilli()
        val endMillis = LocalDate.of(year + 1, 1, 1)
            .atStartOfDay(zone)
            .toInstant()
            .toEpochMilli()

        return combine(
            entryDao.observeMonthTotals(startMillis, endMillis),
            entryDao.observeTypeTotals(startMillis, endMillis)
        ) { monthRows, typeRows ->
            val months = (1..12).map { month ->
                val rows = monthRows.filter { it.month == month }
                MonthTotals(
                    month = month,
                    inCents = rows.firstOrNull { it.direction == Direction.IN }?.totalCents ?: 0,
                    outCents = rows.firstOrNull { it.direction == Direction.OUT }?.totalCents ?: 0,
                    count = rows.sumOf { it.entryCount }
                )
            }
            val types = typeRows
                .groupBy { it.typeName }
                .map { (name, rows) ->
                    TypeTotals(
                        typeName = name,
                        inCents = rows.firstOrNull { it.direction == Direction.IN }?.totalCents ?: 0,
                        outCents = rows.firstOrNull { it.direction == Direction.OUT }?.totalCents ?: 0,
                        count = rows.sumOf { it.entryCount }
                    )
                }
                .sortedByDescending { it.totalCents }

            YearStats(
                year = year,
                totalInCents = months.sumOf { it.inCents },
                totalOutCents = months.sumOf { it.outCents },
                entryCount = months.sumOf { it.count },
                months = months,
                types = types
            )
        }
    }

    override suspend fun person(id: String): Person? {
        val row = personDao.getById(id) ?: return null
        return hydratePeople(listOf(row)).firstOrNull()
    }

    override suspend fun event(id: String): Event? {
        val row = eventDao.getById(id) ?: return null
        val type = row.typeId?.let { eventDao.typeById(it)?.toDomain() }
        return row.toDomain(type)
    }

    override suspend fun entry(id: String): Entry? =
        entryDao.getById(id)?.toDomain()

    override suspend fun searchPeople(query: String): List<Person> =
        hydratePeople(personDao.search(query.trim().lowercase()))

    override suspend fun personSummary(personId: String): PersonSummary? {
        val person = person(personId) ?: return null
        return PersonSummary(
            person = person,
            totalInCents = entryDao.sumForPerson(personId, Direction.IN),
            totalOutCents = entryDao.sumForPerson(personId, Direction.OUT),
            lastIn = entryDao.lastForPerson(personId, Direction.IN)?.toDomain(),
            lastOut = entryDao.lastForPerson(personId, Direction.OUT)?.toDomain()
        )
    }

    override suspend fun entriesForPersonPage(
        personId: String,
        limit: Int,
        offset: Int
    ): List<Entry> =
        entryDao.pageForPerson(personId, limit, offset).map { it.toDomain() }

    override suspend fun entryCountForPerson(personId: String): Int =
        entryDao.countForPerson(personId)

    override suspend fun eventTotals(eventId: String): EventTotals {
        if (eventDao.getById(eventId) == null) {
            return EventTotals(totalCents = 0, entryCount = 0, personCount = 0)
        }
        return EventTotals(
            totalCents = entryDao.sumForEvent(eventId),
            entryCount = entryDao.countForEvent(eventId),
            personCount = entryDao.distinctPeopleForEvent(eventId)
        )
    }

    override suspend fun savePerson(person: Person) {
        database.withTransaction {
            personDao.upsert(person.toEntity(buildSearchKey(person.name, person.aliases)))

            personDao.deleteAliases(person.id)
            if (person.aliases.isNotEmpty()) {
                personDao.insertAliases(
                    person.aliases.map { alias ->
                        PersonAliasEntity(
                            id = UUID.randomUUID().toString(),
                            personId = person.id,
                            alias = alias
                        )
                    }
                )
            }

            personDao.deleteRelations(person.id)
            if (person.tags.isNotEmpty()) {
                personDao.insertRelations(
                    person.tags.map { tag ->
                        PersonRelationEntity(personId = person.id, tagId = tag.id)
                    }
                )
            }
        }
    }

    override suspend fun softDeletePerson(personId: String, at: Long) {
        if (entryDao.countAnyForPerson(personId) > 0) {
            throw IllegalStateException("该人员已有往来记录，不能删除")
        }
        personDao.softDelete(personId, at, at)
    }

    override suspend fun saveEvent(event: Event) {
        eventDao.upsert(event.toEntity())
    }

    override suspend fun softDeleteEvent(eventId: String, at: Long) {
        eventDao.softDelete(eventId, at, at)
    }

    override suspend fun saveEntry(entry: Entry) {
        entryDao.upsert(entry.toEntity())
    }

    override suspend fun softDeleteEntry(entryId: String, at: Long) {
        entryDao.softDelete(entryId, at, at)
    }

    override suspend fun saveEventType(type: EventType) {
        eventDao.upsertType(type.toEntity())
    }

    override suspend fun saveRelationTag(tag: RelationTag) {
        tagDao.upsert(tag.toEntity())
    }

    private suspend fun hydratePeople(rows: List<PersonEntity>): List<Person> {
        if (rows.isEmpty()) return emptyList()
        val ids = rows.map { it.id }

        val aliasesByPerson = personDao.aliasesFor(ids)
            .groupBy { it.personId }
            .mapValues { (_, values) -> values.map { it.alias } }

        val tagIdsByPerson = personDao.relationsFor(ids)
            .groupBy { it.personId }
            .mapValues { (_, values) -> values.map { it.tagId } }

        val tagsById = tagDao.getAll().associate { it.id to it.toDomain() }

        return rows.map { row ->
            row.toDomain(
                aliases = aliasesByPerson[row.id].orEmpty(),
                tags = tagIdsByPerson[row.id].orEmpty()
                    .mapNotNull(tagsById::get)
                    .sortedBy { it.sort }
            )
        }
    }
}
