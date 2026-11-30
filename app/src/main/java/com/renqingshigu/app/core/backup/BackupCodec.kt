package com.renqingshigu.app.core.backup

import java.security.MessageDigest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object BackupCodec {

    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
        explicitNulls = true
        ignoreUnknownKeys = true
    }

    fun encode(
        data: BackupData,
        appVersion: String,
        exportedAt: String
    ): String {
        val file = BackupFile(
            schema = BackupFile.SCHEMA,
            appVersion = appVersion,
            exportedAt = exportedAt,
            checksum = checksum(data),
            data = data
        )
        return json.encodeToString(BackupFile.serializer(), file)
    }

    fun decode(text: String): BackupFile {
        val file = runCatching {
            json.decodeFromString(BackupFile.serializer(), text)
        }.getOrElse { error ->
            throw BackupException("备份文件不是有效的 JSON：${error.message ?: "解析失败"}")
        }
        if (file.schema != BackupFile.SCHEMA) {
            throw BackupException("备份版本 ${file.schema} 不受支持（当前支持 ${BackupFile.SCHEMA}）")
        }
        return file
    }

    fun verify(file: BackupFile): Boolean = file.checksum == checksum(file.data)

    fun preview(file: BackupFile): BackupPreview = BackupPreview(
        schema = file.schema,
        appVersion = file.appVersion,
        exportedAt = file.exportedAt,
        checksumValid = verify(file),
        peopleCount = file.data.people.size,
        eventCount = file.data.events.size,
        entryCount = file.data.entries.size,
        reminderCount = file.data.eventReminders.size
    )

    fun checksum(data: BackupData): String {
        val canonical = json.encodeToString(BackupData.serializer(), data)
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(canonical.toByteArray(Charsets.UTF_8))
        return "sha256:" + digest.joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }
}
