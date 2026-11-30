package com.renqingshigu.app.core.backup

import kotlinx.serialization.Serializable

/** 与数据库结构解耦的备份 DTO；字段保持稳定，便于未来迁移。 */
@Serializable
data class BackupFile(
    val schema: Int = SCHEMA,
    val appVersion: String,
    val exportedAt: String,
    val checksum: String,
    val data: BackupData
) {
    companion object {
        const val SCHEMA = 1
    }
}

@Serializable
data class BackupData(
    val relationTags: List<RelationTagBackup> = emptyList(),
    val people: List<PersonBackup> = emptyList(),
    val personAliases: List<PersonAliasBackup> = emptyList(),
    val personRelations: List<PersonRelationBackup> = emptyList(),
    val eventTypes: List<EventTypeBackup> = emptyList(),
    val events: List<EventBackup> = emptyList(),
    val eventReminders: List<EventReminderBackup> = emptyList(),
    val entries: List<EntryBackup> = emptyList(),
    val settings: Map<String, String> = emptyMap()
)

@Serializable
data class RelationTagBackup(
    val id: String,
    val name: String,
    val color: Int = 0,
    val sort: Int = 0,
    val builtin: Boolean = false,
    val createdAt: Long
)

@Serializable
data class PersonBackup(
    val id: String,
    val name: String,
    val note: String? = null,
    val searchKey: String = "",
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null
)

@Serializable
data class PersonAliasBackup(
    val id: String,
    val personId: String,
    val alias: String
)

@Serializable
data class PersonRelationBackup(
    val personId: String,
    val tagId: String
)

@Serializable
data class EventTypeBackup(
    val id: String,
    val name: String,
    val builtin: Boolean = false,
    val hidden: Boolean = false,
    val sort: Int = 0
)

@Serializable
data class EventBackup(
    val id: String,
    val title: String,
    val typeId: String? = null,
    val eventDate: Long,
    val location: String? = null,
    val direction: String,
    val note: String? = null,
    val status: String = "active",
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null
)

@Serializable
data class EntryBackup(
    val id: String,
    val eventId: String,
    val personId: String,
    val direction: String,
    val amountCents: Long,
    val item: String? = null,
    val note: String? = null,
    val recorder: String? = null,
    val occurredAt: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long? = null
)

@Serializable
data class EventReminderBackup(
    val id: String,
    val eventId: String,
    val triggerAt: Long,
    val offsetDays: Int,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean = true,
    val createdAt: Long
)

data class BackupPreview(
    val schema: Int,
    val appVersion: String,
    val exportedAt: String,
    val checksumValid: Boolean,
    val peopleCount: Int,
    val eventCount: Int,
    val entryCount: Int,
    val reminderCount: Int
)

enum class ImportMode {
    OVERWRITE,
    MERGE
}

data class ImportResult(
    val mode: ImportMode,
    val people: Int,
    val events: Int,
    val entries: Int,
    val reminders: Int,
    val snapshotName: String?
)

data class SnapshotInfo(
    val fileName: String,
    val sizeBytes: Long,
    val createdAt: Long,
    val preImport: Boolean
)

class BackupException(message: String) : Exception(message)
