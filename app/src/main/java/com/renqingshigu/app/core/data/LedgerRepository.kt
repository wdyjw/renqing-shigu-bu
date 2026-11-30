package com.renqingshigu.app.core.data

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
import com.renqingshigu.app.core.model.PersonSummary
import com.renqingshigu.app.core.model.RelationTag
import com.renqingshigu.app.core.model.YearStats
import kotlinx.coroutines.flow.Flow

interface LedgerRepository {

    fun observePeople(): Flow<List<Person>>
    fun observeEvents(): Flow<List<Event>>
    fun observeEventSummaries(): Flow<List<EventSummary>>
    fun observeEventTypes(): Flow<List<EventType>>
    fun observeRelationTags(): Flow<List<RelationTag>>

    fun observeEntriesForEvent(eventId: String): Flow<List<Entry>>
    fun observeEntriesForPerson(personId: String): Flow<List<Entry>>
    fun observeEventEntries(eventId: String): Flow<List<EntryWithPerson>>
    fun observePersonEntries(personId: String): Flow<List<EntryWithEvent>>
    fun observeRecentEntries(limit: Int): Flow<List<EntryWithContext>>
    fun observeAllEntriesWithContext(): Flow<List<EntryWithContext>>

    /** 按记录时刻（occurredAt）归入自然年。 */
    fun observeYearStats(year: Int): Flow<YearStats>

    fun observeReminders(eventId: String): Flow<List<EventReminder>>
    suspend fun remindersForEvent(eventId: String): List<EventReminder>
    suspend fun allEnabledReminders(): List<EventReminder>
    suspend fun replaceReminders(eventId: String, reminders: List<EventReminder>)
    suspend fun updateReminderTriggerAt(reminderId: String, triggerAt: Long)
    suspend fun deleteReminder(reminderId: String)

    fun observeDeletedEvents(): Flow<List<Event>>
    fun observeDeletedEntries(): Flow<List<DeletedEntry>>
    suspend fun restoreEvent(eventId: String, at: Long): Boolean
    suspend fun restoreEntry(entryId: String, at: Long): Boolean
    suspend fun purgeTrash(olderThan: Long)

    suspend fun person(id: String): Person?
    suspend fun event(id: String): Event?
    suspend fun entry(id: String): Entry?

    suspend fun searchPeople(query: String): List<Person>

    suspend fun personSummary(personId: String): PersonSummary?
    suspend fun entriesForPersonPage(personId: String, limit: Int, offset: Int): List<Entry>
    suspend fun entryCountForPerson(personId: String): Int
    suspend fun eventTotals(eventId: String): EventTotals

    suspend fun savePerson(person: Person)

    /** 有往来记录时抛出 IllegalStateException。 */
    suspend fun softDeletePerson(personId: String, at: Long)

    suspend fun saveEvent(event: Event)
    suspend fun softDeleteEvent(eventId: String, at: Long)

    suspend fun saveEntry(entry: Entry)
    suspend fun softDeleteEntry(entryId: String, at: Long)

    suspend fun saveEventType(type: EventType)
    suspend fun saveRelationTag(tag: RelationTag)
}
