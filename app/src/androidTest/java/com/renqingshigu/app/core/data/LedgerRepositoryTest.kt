package com.renqingshigu.app.core.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.renqingshigu.app.core.database.AppDatabase
import com.renqingshigu.app.core.model.Direction
import com.renqingshigu.app.core.model.Entry
import com.renqingshigu.app.core.model.Event
import com.renqingshigu.app.core.model.EventReminder
import com.renqingshigu.app.core.model.Person
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LedgerRepositoryTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: LedgerRepository

    private val now = 1_700_000_000_000L

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = AppDatabase.buildInMemory(context)
        repository = DefaultLedgerRepository(database)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun seedsDefaultTagsAndTypes() = runTest {
        val tags = repository.observeRelationTags().first()
        val types = repository.observeEventTypes().first()

        assertThat(tags.map { it.name })
            .containsExactly("亲戚", "朋友", "同事", "邻居", "同学")
            .inOrder()
        assertThat(types.map { it.name })
            .containsExactly("婚嫁", "满月", "升学", "乔迁", "寿宴", "白事", "其他")
            .inOrder()
    }

    @Test
    fun personSummaryAndEventTotals() = runTest {
        val (person, event) = seedPersonAndEvent()

        repository.saveEntry(entry("x1", event.id, person.id, Direction.IN, 60_000))
        repository.saveEntry(entry("x2", event.id, person.id, Direction.OUT, 20_000))

        val summary = repository.personSummary(person.id)!!
        assertThat(summary.person.aliases).containsExactly("小伟")
        assertThat(summary.person.tags.map { it.name }).containsExactly("亲戚")
        assertThat(summary.totalInCents).isEqualTo(60_000)
        assertThat(summary.totalOutCents).isEqualTo(20_000)
        assertThat(summary.netCents).isEqualTo(40_000)
        assertThat(summary.lastIn?.id).isEqualTo("x1")

        val totals = repository.eventTotals(event.id)
        assertThat(totals.totalCents).isEqualTo(80_000)
        assertThat(totals.entryCount).isEqualTo(2)
        assertThat(totals.personCount).isEqualTo(1)
    }

    @Test
    fun softDeletedEventIsExcludedFromPersonSummary() = runTest {
        val (person, event) = seedPersonAndEvent()
        repository.saveEntry(entry("x1", event.id, person.id, Direction.IN, 60_000))

        repository.softDeleteEvent(event.id, now + 1)

        val summary = repository.personSummary(person.id)!!
        assertThat(summary.totalInCents).isEqualTo(0)
        assertThat(summary.lastIn).isNull()
        assertThat(repository.eventTotals(event.id).entryCount).isEqualTo(0)
    }

    @Test
    fun softDeletedEntryIsExcludedFromPersonSummary() = runTest {
        val (person, event) = seedPersonAndEvent()
        repository.saveEntry(entry("x1", event.id, person.id, Direction.IN, 60_000))

        repository.softDeleteEntry("x1", now + 1)

        val summary = repository.personSummary(person.id)!!
        assertThat(summary.totalInCents).isEqualTo(0)
        assertThat(repository.entryCountForPerson(person.id)).isEqualTo(0)
    }

    @Test
    fun personWithEntriesCannotBeDeleted() = runTest {
        val (person, event) = seedPersonAndEvent()
        repository.saveEntry(entry("x1", event.id, person.id, Direction.IN, 60_000))

        val result = runCatching { repository.softDeletePerson(person.id, now + 1) }

        assertThat(result.isFailure).isTrue()
        assertThat(result.exceptionOrNull()).isInstanceOf(IllegalStateException::class.java)
    }

    @Test
    fun paginationOrdersByTimeDescendingAndSearchFindsAlias() = runTest {
        val (person, event) = seedPersonAndEvent()

        repeat(7) { index ->
            repository.saveEntry(
                entry(
                    id = "x$index",
                    eventId = event.id,
                    personId = person.id,
                    direction = Direction.IN,
                    amountCents = 10_000,
                    occurredAt = now + index
                )
            )
        }

        assertThat(repository.entryCountForPerson(person.id)).isEqualTo(7)

        val firstPage = repository.entriesForPersonPage(person.id, limit = 5, offset = 0)
        val secondPage = repository.entriesForPersonPage(person.id, limit = 5, offset = 5)

        assertThat(firstPage).hasSize(5)
        assertThat(firstPage.first().id).isEqualTo("x6")
        assertThat(secondPage).hasSize(2)

        assertThat(repository.searchPeople("小伟").map { it.id }).containsExactly(person.id)
        assertThat(repository.searchPeople("张伟").map { it.id }).containsExactly(person.id)
        assertThat(repository.searchPeople("zw").map { it.id }).containsExactly(person.id)
        assertThat(repository.searchPeople("zhangwei").map { it.id }).containsExactly(person.id)
        assertThat(repository.searchPeople("xiaowei").map { it.id }).containsExactly(person.id)
    }

    @Test
    fun yearStatsAggregatesByMonthAndType() = runTest {
        val (person, event) = seedPersonAndEvent()

        repository.saveEntry(
            entry("x1", event.id, person.id, Direction.IN, 60_000, at(2026, 3, 10))
        )
        repository.saveEntry(
            entry("x2", event.id, person.id, Direction.OUT, 20_000, at(2026, 3, 20))
        )
        repository.saveEntry(
            entry("x3", event.id, person.id, Direction.IN, 50_000, at(2026, 8, 1))
        )
        repository.saveEntry(
            entry("x4", event.id, person.id, Direction.IN, 10_000, at(2025, 12, 31))
        )

        val stats = repository.observeYearStats(2026).first()

        assertThat(stats.totalInCents).isEqualTo(110_000)
        assertThat(stats.totalOutCents).isEqualTo(20_000)
        assertThat(stats.entryCount).isEqualTo(3)
        assertThat(stats.months).hasSize(12)
        assertThat(stats.months[2].inCents).isEqualTo(60_000)
        assertThat(stats.months[2].outCents).isEqualTo(20_000)
        assertThat(stats.months[2].count).isEqualTo(2)
        assertThat(stats.months[7].inCents).isEqualTo(50_000)
        assertThat(stats.types).hasSize(1)
        assertThat(stats.types.first().typeName).isEqualTo("满月")
        assertThat(stats.types.first().totalCents).isEqualTo(130_000)

        repository.softDeleteEntry("x3", now + 1)
        val afterDelete = repository.observeYearStats(2026).first()
        assertThat(afterDelete.entryCount).isEqualTo(2)
        assertThat(afterDelete.totalInCents).isEqualTo(60_000)
    }

    @Test
    fun recentEntriesCarryContextAndSkipDeleted() = runTest {
        val (person, event) = seedPersonAndEvent()
        repository.saveEntry(
            entry("x1", event.id, person.id, Direction.IN, 60_000, at(2026, 3, 10))
        )
        repository.saveEntry(
            entry("x2", event.id, person.id, Direction.IN, 50_000, at(2026, 4, 10))
        )

        val recent = repository.observeRecentEntries(limit = 5).first()
        assertThat(recent.map { it.entry.id }).containsExactly("x2", "x1").inOrder()
        assertThat(recent.first().personName).isEqualTo("张伟")
        assertThat(recent.first().eventTitle).isEqualTo("王家满月")
        assertThat(recent.first().eventTypeName).isEqualTo("满月")

        repository.softDeleteEntry("x2", now + 1)
        val afterDelete = repository.observeRecentEntries(limit = 5).first()
        assertThat(afterDelete.map { it.entry.id }).containsExactly("x1")
    }

    @Test
    fun trashRestoresEntriesAndEvents() = runTest {
        val (person, event) = seedPersonAndEvent()
        repository.saveEntry(entry("x1", event.id, person.id, Direction.IN, 60_000))

        repository.softDeleteEntry("x1", now)
        val deletedEntries = repository.observeDeletedEntries().first()
        assertThat(deletedEntries).hasSize(1)
        assertThat(deletedEntries.first().personName).isEqualTo("张伟")
        assertThat(deletedEntries.first().eventTitle).isEqualTo("王家满月")
        assertThat(deletedEntries.first().eventDeletedAt).isNull()

        assertThat(repository.restoreEntry("x1", now + 1)).isTrue()
        assertThat(repository.personSummary(person.id)!!.totalInCents).isEqualTo(60_000)

        repository.softDeleteEvent(event.id, now + 2)
        assertThat(repository.observeDeletedEvents().first().map { it.id })
            .containsExactly(event.id)
        assertThat(repository.restoreEvent(event.id, now + 3)).isTrue()
        assertThat(repository.observeDeletedEvents().first()).isEmpty()
    }

    @Test
    fun purgeRemovesExpiredTrash() = runTest {
        val (person, event) = seedPersonAndEvent()
        repository.saveEntry(entry("x1", event.id, person.id, Direction.IN, 60_000))
        repository.softDeleteEntry("x1", now - 31L * 24 * 60 * 60 * 1000)

        repository.purgeTrash(now - 30L * 24 * 60 * 60 * 1000)

        assertThat(repository.observeDeletedEntries().first()).isEmpty()
        assertThat(repository.restoreEntry("x1", now)).isFalse()

        repository.softDeleteEvent(event.id, now - 31L * 24 * 60 * 60 * 1000)
        repository.purgeTrash(now - 30L * 24 * 60 * 60 * 1000)
        assertThat(repository.restoreEvent(event.id, now)).isFalse()
    }

    @Test
    fun remindersPersistReplaceAndDelete() = runTest {
        val (_, event) = seedPersonAndEvent()
        val first = EventReminder(
            id = "r1",
            eventId = event.id,
            triggerAt = now + 86_400_000,
            offsetDays = 1,
            hour = 9,
            minute = 0
        )
        val second = first.copy(id = "r2", offsetDays = 3, triggerAt = now + 2 * 86_400_000)

        repository.replaceReminders(event.id, listOf(first, second))

        assertThat(repository.remindersForEvent(event.id).map { it.id })
            .containsExactly("r1", "r2")
            .inOrder()
        assertThat(repository.observeReminders(event.id).first().map { it.id })
            .containsExactly("r1", "r2")
            .inOrder()
        assertThat(repository.allEnabledReminders().map { it.id })
            .containsExactly("r1", "r2")

        repository.updateReminderTriggerAt("r1", 42L)
        assertThat(repository.remindersForEvent(event.id).first { it.id == "r1" }.triggerAt)
            .isEqualTo(42L)

        repository.replaceReminders(event.id, listOf(second))
        assertThat(repository.remindersForEvent(event.id).map { it.id })
            .containsExactly("r2")

        repository.deleteReminder("r2")
        assertThat(repository.remindersForEvent(event.id)).isEmpty()
    }

    private fun at(year: Int, month: Int, day: Int): Long =
        LocalDate.of(year, month, day)
            .atTime(12, 0)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

    private suspend fun seedPersonAndEvent(): Pair<Person, Event> {
        val tag = repository.observeRelationTags().first().first { it.name == "亲戚" }
        val type = repository.observeEventTypes().first().first { it.name == "满月" }

        val person = Person(
            id = "p1",
            name = "张伟",
            aliases = listOf("小伟"),
            tags = listOf(tag),
            createdAt = now,
            updatedAt = now
        )
        repository.savePerson(person)

        val event = Event(
            id = "e1",
            title = "王家满月",
            type = type,
            date = 20_000L,
            direction = Direction.IN,
            createdAt = now,
            updatedAt = now
        )
        repository.saveEvent(event)

        return person to event
    }

    private fun entry(
        id: String,
        eventId: String,
        personId: String,
        direction: Direction,
        amountCents: Long,
        occurredAt: Long = now
    ) = Entry(
        id = id,
        eventId = eventId,
        personId = personId,
        direction = direction,
        amountCents = amountCents,
        occurredAt = occurredAt,
        createdAt = occurredAt,
        updatedAt = occurredAt
    )
}
