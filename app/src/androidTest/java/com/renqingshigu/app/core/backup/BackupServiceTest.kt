package com.renqingshigu.app.core.backup

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.renqingshigu.app.core.data.DefaultLedgerRepository
import com.renqingshigu.app.core.data.LedgerRepository
import com.renqingshigu.app.core.database.AppDatabase
import com.renqingshigu.app.core.model.Direction
import com.renqingshigu.app.core.model.Entry
import com.renqingshigu.app.core.model.Event
import com.renqingshigu.app.core.model.EventReminder
import com.renqingshigu.app.core.model.Person
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupServiceTest {

    private lateinit var database: AppDatabase
    private lateinit var repository: LedgerRepository
    private lateinit var service: BackupService
    private lateinit var storageDir: File

    private val now = 1_700_000_000_000L

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = AppDatabase.buildInMemory(context)
        repository = DefaultLedgerRepository(database)
        storageDir = File(context.cacheDir, "backup-test-${System.nanoTime()}")
        service = BackupService(
            database = database,
            storage = BackupStorage(context, storageDir),
            appVersion = "test"
        )
    }

    @After
    fun tearDown() {
        database.close()
        storageDir.deleteRecursively()
    }

    @Test
    fun exportAndOverwriteImportRestoresEverything() = runTest {
        seed()
        val json = service.exportJson()
        val preview = service.preview(json)

        assertThat(preview.checksumValid).isTrue()
        assertThat(preview.peopleCount).isEqualTo(1)
        assertThat(preview.eventCount).isEqualTo(1)
        assertThat(preview.entryCount).isEqualTo(1)
        assertThat(preview.reminderCount).isEqualTo(1)

        repository.savePerson(
            Person(
                id = "p2",
                name = "多出来的人",
                createdAt = now,
                updatedAt = now
            )
        )

        val result = service.import(json, ImportMode.OVERWRITE)

        assertThat(result.people).isEqualTo(1)
        assertThat(repository.observePeople().first().map { it.id }).containsExactly("p1")
        assertThat(repository.person("p1")!!.aliases).containsExactly("小伟")
        assertThat(repository.person("p1")!!.tags.map { it.name }).containsExactly("亲戚")
        assertThat(repository.observeRecentEntries(5).first()).hasSize(1)
        assertThat(repository.remindersForEvent("e1")).hasSize(1)
        assertThat(service.snapshots().any { it.preImport }).isTrue()
    }

    @Test
    fun mergeKeepsNewerSide() = runTest {
        seed()
        val backup = service.exportJson()

        repository.savePerson(
            repository.person("p1")!!.copy(name = "本地较新", updatedAt = now + 500)
        )
        service.import(backup, ImportMode.MERGE)
        assertThat(repository.person("p1")!!.name).isEqualTo("本地较新")

        // 新的备份里是较新的版本；本地回退到更旧的 updatedAt，应被备份覆盖。
        val newerBackup = service.exportJson()
        repository.savePerson(
            repository.person("p1")!!.copy(name = "本地较旧", updatedAt = now - 500)
        )
        val result = service.import(newerBackup, ImportMode.MERGE)

        assertThat(result.people).isEqualTo(1)
        assertThat(repository.person("p1")!!.name).isEqualTo("本地较新")
    }

    @Test
    fun mergeMapsSameNamedTagToLocalId() = runTest {
        seed()
        val backup = service.exportJson()

        val dao = database.backupDao()
        dao.clearEntries()
        dao.clearReminders()
        dao.clearPersonRelations()
        dao.clearPersonAliases()
        dao.clearPeople()
        dao.clearEvents()
        dao.clearEventTypes()
        dao.clearRelationTags()
        dao.insertRelationTags(
            listOf(
                com.renqingshigu.app.core.database.entity.RelationTagEntity(
                    id = "local_relative",
                    name = "亲戚",
                    createdAt = now
                )
            )
        )

        service.import(backup, ImportMode.MERGE)

        assertThat(repository.person("p1")!!.tags.map { it.id })
            .containsExactly("local_relative")
    }

    @Test
    fun csvExportContainsHeaderAndRows() = runTest {
        seed()

        val csv = CsvExporter(database.backupDao()).export()

        assertThat(csv.startsWith("﻿")).isTrue()
        assertThat(csv).contains("\"事件日期\",\"事件\",\"类型\"")
        assertThat(csv).contains("\"王家满月\"")
        assertThat(csv).contains("\"张伟\"")
        assertThat(csv).contains("\"600.00\"")
    }

    private suspend fun seed() {
        val tag = repository.observeRelationTags().first().first { it.name == "亲戚" }
        val type = repository.observeEventTypes().first().first { it.name == "满月" }

        repository.savePerson(
            Person(
                id = "p1",
                name = "张伟",
                aliases = listOf("小伟"),
                tags = listOf(tag),
                createdAt = now,
                updatedAt = now
            )
        )
        repository.saveEvent(
            Event(
                id = "e1",
                title = "王家满月",
                type = type,
                date = 20_000L,
                direction = Direction.IN,
                createdAt = now,
                updatedAt = now
            )
        )
        repository.saveEntry(
            Entry(
                id = "x1",
                eventId = "e1",
                personId = "p1",
                direction = Direction.IN,
                amountCents = 60_000,
                occurredAt = now,
                createdAt = now,
                updatedAt = now
            )
        )
        repository.replaceReminders(
            "e1",
            listOf(
                EventReminder(
                    id = "r1",
                    eventId = "e1",
                    triggerAt = now + 86_400_000,
                    offsetDays = 1,
                    hour = 9,
                    minute = 0
                )
            )
        )
    }
}
