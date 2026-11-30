package com.renqingshigu.app.core.backup

import androidx.room.withTransaction
import com.renqingshigu.app.core.database.AppDatabase
import com.renqingshigu.app.reminder.ReminderService
import java.time.Instant

/**
 * JSON 备份、恢复与自动快照。
 *
 * 导入规则：
 * - 覆盖：清空业务表后写入备份（设置不覆盖，保留本机）。
 * - 合并：按 id 匹配；人员 / 事件 / 记录取 updatedAt 较新者，提醒取 createdAt 较新者；
 *   仅一方存在则保留；人员胜出时其别名与关系一并采用备份版本。
 */
class BackupService(
    private val database: AppDatabase,
    private val storage: BackupStorage,
    private val appVersion: String = "0.1.0",
    private val reminderService: ReminderService? = null
) {

    private val dao = database.backupDao()

    /** 在一个读事务里取全量数据，避免导出过程中并发写入造成外键悬空。 */
    suspend fun exportData(): BackupData = database.withTransaction {
        BackupData(
            relationTags = dao.relationTags().map { it.toBackup() }.sortedBy { it.id },
            people = dao.people().map { it.toBackup() }.sortedBy { it.id },
            personAliases = dao.personAliases().map { it.toBackup() }.sortedBy { it.id },
            personRelations = dao.personRelations().map { it.toBackup() }
                .sortedWith(compareBy({ it.personId }, { it.tagId })),
            eventTypes = dao.eventTypes().map { it.toBackup() }.sortedBy { it.id },
            events = dao.events().map { it.toBackup() }.sortedBy { it.id },
            eventReminders = dao.reminders().map { it.toBackup() }.sortedBy { it.id },
            entries = dao.entries().map { it.toBackup() }.sortedBy { it.id },
            settings = dao.settings()
                .associate { it.key to it.value }
                .toSortedMap()
        )
    }

    suspend fun exportJson(): String = BackupCodec.encode(
        data = exportData(),
        appVersion = appVersion,
        exportedAt = Instant.now().toString()
    )

    fun preview(json: String): BackupPreview = BackupCodec.preview(BackupCodec.decode(json))

    suspend fun import(json: String, mode: ImportMode): ImportResult {
        val file = BackupCodec.decode(json)
        if (!BackupCodec.verify(file)) {
            throw BackupException("备份校验和不匹配，文件可能已损坏")
        }

        val oldReminderIds = dao.reminders().map { it.id }
        // 导入前快照；写不出来就不继续，保证有回滚点。
        val snapshot = storage.writeSnapshot(exportJson(), preImport = true)

        val counts = try {
            database.withTransaction {
                when (mode) {
                    ImportMode.OVERWRITE -> overwrite(file.data)
                    ImportMode.MERGE -> merge(file.data)
                }
            }
        } catch (error: Exception) {
            throw BackupException(
                "导入失败，现有数据未改动：${error.message ?: "数据库异常"}"
            )
        }

        // 导入已经提交；闹钟重排失败不应把成功误报成失败。
        runCatching {
            if (oldReminderIds.isNotEmpty()) {
                reminderService?.cancelScheduled(oldReminderIds)
            }
            reminderService?.rescheduleAll()
        }

        return ImportResult(
            mode = mode,
            people = counts.people,
            events = counts.events,
            entries = counts.entries,
            reminders = counts.reminders,
            snapshotName = snapshot.fileName
        )
    }

    suspend fun createSnapshot(preImport: Boolean = false): SnapshotInfo =
        storage.writeSnapshot(exportJson(), preImport = preImport)

    fun snapshots(): List<SnapshotInfo> = storage.list()

    fun readSnapshot(fileName: String): String = storage.read(fileName)

    private suspend fun overwrite(data: BackupData): Counts {
        dao.clearEntries()
        dao.clearReminders()
        dao.clearPersonRelations()
        dao.clearPersonAliases()
        dao.clearPeople()
        dao.clearEvents()
        dao.clearEventTypes()
        dao.clearRelationTags()

        dao.insertRelationTags(data.relationTags.map { it.toEntity() })
        dao.insertEventTypes(data.eventTypes.map { it.toEntity() })
        dao.insertPeople(data.people.map { it.toEntity() })
        dao.insertEvents(data.events.map { it.toEntity() })
        dao.insertPersonAliases(data.personAliases.map { it.toEntity() })
        dao.insertPersonRelations(data.personRelations.map { it.toEntity() })
        dao.insertEntries(data.entries.map { it.toEntity() })
        dao.insertReminders(data.eventReminders.map { it.toEntity() })

        return Counts(
            people = data.people.size,
            events = data.events.size,
            entries = data.entries.size,
            reminders = data.eventReminders.size
        )
    }

    private suspend fun merge(data: BackupData): Counts {
        // 标签 / 类型没有 updatedAt：缺失才补，避免覆盖本机的名称与排序。
        // 标签 name 有唯一索引：跨设备同名但 id 不同的标签要映射到本机 id。
        val localTags = dao.relationTags()
        val localTagById = localTags.associateBy { it.id }
        val localTagByName = localTags.associateBy { it.name }
        val tagIdMap = mutableMapOf<String, String>()
        val tagsToInsert = mutableListOf<RelationTagBackup>()

        data.relationTags.forEach { backup ->
            val matched = localTagById[backup.id] ?: localTagByName[backup.name]
            if (matched != null) {
                tagIdMap[backup.id] = matched.id
            } else {
                tagIdMap[backup.id] = backup.id
                tagsToInsert += backup
            }
        }
        if (tagsToInsert.isNotEmpty()) {
            dao.insertRelationTags(tagsToInsert.map { it.toEntity() })
        }

        val existingTypeIds = dao.eventTypes().map { it.id }.toSet()
        val newTypes = data.eventTypes.filter { it.id !in existingTypeIds }
        if (newTypes.isNotEmpty()) {
            dao.insertEventTypes(newTypes.map { it.toEntity() })
        }

        val aliasesByPerson = data.personAliases.groupBy { it.personId }
        val relationsByPerson = data.personRelations.groupBy { it.personId }
        val currentPeople = dao.people().associateBy { it.id }
        var peopleCount = 0

        data.people.forEach { backup ->
            val current = currentPeople[backup.id]
            if (current == null || backup.updatedAt > current.updatedAt) {
                dao.insertPeople(listOf(backup.toEntity()))
                dao.deleteAliasesForPerson(backup.id)
                dao.deleteRelationsForPerson(backup.id)
                aliasesByPerson[backup.id]?.let { aliases ->
                    if (aliases.isNotEmpty()) {
                        dao.insertPersonAliases(aliases.map { it.toEntity() })
                    }
                }
                relationsByPerson[backup.id]?.let { relations ->
                    val mapped = relations.mapNotNull { relation ->
                        tagIdMap[relation.tagId]?.let { localTagId ->
                            PersonRelationBackup(
                                personId = relation.personId,
                                tagId = localTagId
                            )
                        }
                    }
                    if (mapped.isNotEmpty()) {
                        dao.insertPersonRelations(mapped.map { it.toEntity() })
                    }
                }
                peopleCount++
            }
        }

        val currentEvents = dao.events().associateBy { it.id }
        var eventsCount = 0
        data.events.forEach { backup ->
            val current = currentEvents[backup.id]
            if (current == null || backup.updatedAt > current.updatedAt) {
                dao.insertEvents(listOf(backup.toEntity()))
                eventsCount++
            }
        }

        val currentEntries = dao.entries().associateBy { it.id }
        var entriesCount = 0
        data.entries.forEach { backup ->
            val current = currentEntries[backup.id]
            if (current == null || backup.updatedAt > current.updatedAt) {
                dao.insertEntries(listOf(backup.toEntity()))
                entriesCount++
            }
        }

        val currentReminders = dao.reminders().associateBy { it.id }
        val reminderWinners = data.eventReminders.filter { backup ->
            val current = currentReminders[backup.id]
            current == null || backup.createdAt > current.createdAt
        }
        if (reminderWinners.isNotEmpty()) {
            dao.insertReminders(reminderWinners.map { it.toEntity() })
        }

        return Counts(
            people = peopleCount,
            events = eventsCount,
            entries = entriesCount,
            reminders = reminderWinners.size
        )
    }

    private data class Counts(
        val people: Int,
        val events: Int,
        val entries: Int,
        val reminders: Int
    )
}
