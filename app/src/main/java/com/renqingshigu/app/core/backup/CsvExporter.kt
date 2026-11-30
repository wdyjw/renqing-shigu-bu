package com.renqingshigu.app.core.backup

import com.renqingshigu.app.core.database.dao.BackupDao
import com.renqingshigu.app.core.model.Direction
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** 表格导出：UTF-8 BOM + RFC 4180 转义，Excel 直接打开不乱码。 */
class CsvExporter(
    private val dao: BackupDao
) {

    suspend fun export(): String {
        val people = dao.people().associateBy { it.id }
        val events = dao.events().associateBy { it.id }
        val types = dao.eventTypes().associateBy { it.id }
        val tags = dao.relationTags().associateBy { it.id }
        val relationsByPerson = dao.personRelations()
            .groupBy { it.personId }
            .mapValues { (_, relations) ->
                relations.mapNotNull { tags[it.tagId]?.name }
            }

        val rows = dao.entries()
            .asSequence()
            .filter { it.deletedAt == null }
            .mapNotNull { entry ->
                val event = events[entry.eventId]?.takeIf { it.deletedAt == null } ?: return@mapNotNull null
                val person = people[entry.personId]?.takeIf { it.deletedAt == null } ?: return@mapNotNull null
                listOf(
                    LocalDate.ofEpochDay(event.eventDate).toString(),
                    event.title,
                    event.typeId?.let { types[it]?.name }.orEmpty(),
                    if (entry.direction == Direction.IN) "收礼" else "送礼",
                    person.name,
                    relationsByPerson[person.id].orEmpty().joinToString("、"),
                    centsToYuan(entry.amountCents),
                    entry.item.orEmpty(),
                    entry.note.orEmpty(),
                    entry.recorder.orEmpty(),
                    formatMillis(entry.occurredAt)
                )
            }
            .sortedBy { it.last() }
            .toList()

        return buildString {
            append('\uFEFF')
            append(HEADERS.joinToString(",") { csvEscape(it) })
            append("\r\n")
            rows.forEach { row ->
                append(row.joinToString(",") { csvEscape(it) })
                append("\r\n")
            }
        }
    }

    private fun formatMillis(millis: Long): String =
        Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .format(DATE_TIME_FORMAT)

    private companion object {
        val HEADERS = listOf(
            "事件日期", "事件", "类型", "方向", "姓名", "关系",
            "金额(元)", "实物", "备注", "记账人", "记录时间"
        )
        val DATE_TIME_FORMAT: DateTimeFormatter =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    }
}

internal fun centsToYuan(cents: Long): String {
    val sign = if (cents < 0) "-" else ""
    val abs = if (cents < 0) -cents else cents
    return "%s%d.%02d".format(sign, abs / 100, abs % 100)
}

internal fun csvEscape(value: String): String = "\"" + value.replace("\"", "\"\"") + "\""
