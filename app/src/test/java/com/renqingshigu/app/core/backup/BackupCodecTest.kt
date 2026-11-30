package com.renqingshigu.app.core.backup

import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupCodecTest {

    private val data = BackupData(
        relationTags = listOf(
            RelationTagBackup(
                id = "tag1",
                name = "亲戚",
                sort = 0,
                builtin = true,
                createdAt = 100L
            )
        ),
        people = listOf(
            PersonBackup(
                id = "p1",
                name = "张伟",
                createdAt = 100L,
                updatedAt = 200L
            )
        ),
        personAliases = listOf(
            PersonAliasBackup(id = "a1", personId = "p1", alias = "小伟")
        ),
        eventTypes = listOf(
            EventTypeBackup(id = "type1", name = "满月", sort = 0)
        ),
        events = listOf(
            EventBackup(
                id = "e1",
                title = "王家满月",
                typeId = "type1",
                eventDate = 20_000L,
                direction = "in",
                createdAt = 100L,
                updatedAt = 200L
            )
        ),
        entries = listOf(
            EntryBackup(
                id = "x1",
                eventId = "e1",
                personId = "p1",
                direction = "in",
                amountCents = 60_000,
                occurredAt = 300L,
                createdAt = 300L,
                updatedAt = 300L
            )
        ),
        settings = mapOf("font_scale" to "1.0")
    )

    @Test
    fun encodeDecodeRoundTrip() {
        val json = BackupCodec.encode(data, appVersion = "test", exportedAt = "2026-11-28T00:00:00Z")
        val file = BackupCodec.decode(json)

        assertThat(file.schema).isEqualTo(1)
        assertThat(file.appVersion).isEqualTo("test")
        assertThat(file.data.people).hasSize(1)
        assertThat(file.data.entries.first().amountCents).isEqualTo(60_000)
        assertThat(BackupCodec.verify(file)).isTrue()

        val preview = BackupCodec.preview(file)
        assertThat(preview.checksumValid).isTrue()
        assertThat(preview.peopleCount).isEqualTo(1)
        assertThat(preview.entryCount).isEqualTo(1)
    }

    @Test
    fun tamperedChecksumIsDetected() {
        val json = BackupCodec.encode(data, appVersion = "test", exportedAt = "now")
        val checksum = BackupCodec.decode(json).checksum
        val tampered = json.replace(checksum, "sha256:deadbeef")

        val file = BackupCodec.decode(tampered)
        assertThat(BackupCodec.verify(file)).isFalse()
        assertThat(BackupCodec.preview(file).checksumValid).isFalse()
    }

    @Test
    fun unsupportedSchemaIsRejected() {
        val json = BackupCodec.encode(data, appVersion = "test", exportedAt = "now")
            .replace("\"schema\": 1", "\"schema\": 99")

        assertThrows(BackupException::class.java) {
            BackupCodec.decode(json)
        }
    }
}
