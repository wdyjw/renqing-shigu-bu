package com.renqingshigu.app.core.data

import com.renqingshigu.app.core.model.Direction
import com.renqingshigu.app.core.model.Entry
import com.renqingshigu.app.core.model.Event
import com.renqingshigu.app.core.model.Person
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.first

/**
 * 开发 / 验收用的示例数据。仅在数据库中还没有事件时加载，避免重复。
 */
object SampleData {

    private data class HistoryItem(
        val title: String,
        val typeName: String,
        val date: LocalDate,
        val direction: Direction,
        val yuan: Long
    )

    suspend fun load(repository: LedgerRepository): Boolean {
        if (repository.observeEvents().first().isNotEmpty()) return false

        val tags = repository.observeRelationTags().first().associateBy { it.name }
        val types = repository.observeEventTypes().first().associateBy { it.name }
        val now = System.currentTimeMillis()

        fun at(date: LocalDate, minuteOffset: Int = 0): Long =
            date.atTime(12, 0)
                .plusMinutes(minuteOffset.toLong())
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()

        fun person(
            id: String,
            name: String,
            tagNames: List<String>,
            aliases: List<String> = emptyList()
        ) = Person(
            id = id,
            name = name,
            aliases = aliases,
            tags = tagNames.mapNotNull { tags[it] },
            createdAt = now,
            updatedAt = now
        )

        fun event(
            id: String,
            title: String,
            typeName: String,
            date: LocalDate,
            direction: Direction
        ) = Event(
            id = id,
            title = title,
            type = types[typeName],
            date = date.toEpochDay(),
            direction = direction,
            createdAt = now,
            updatedAt = now
        )

        fun entry(
            id: String,
            eventId: String,
            personId: String,
            direction: Direction,
            yuan: Long,
            date: LocalDate,
            minuteOffset: Int = 0
        ): Entry {
            val occurred = at(date, minuteOffset)
            return Entry(
                id = id,
                eventId = eventId,
                personId = personId,
                direction = direction,
                amountCents = yuan * 100,
                occurredAt = occurred,
                createdAt = occurred,
                updatedAt = occurred
            )
        }

        val people = listOf(
            person("sample_p1", "张伟", listOf("亲戚", "同事"), listOf("小伟")),
            person("sample_p2", "李娜", listOf("同事")),
            person("sample_p3", "王强", listOf("邻居")),
            person("sample_p4", "赵敏", listOf("同学")),
            person("sample_p5", "陈静", listOf("朋友")),
            person("sample_p6", "刘洋", listOf("亲戚")),
            person("sample_p7", "周涛", listOf("同事")),
            person("sample_p8", "孙丽", listOf("亲戚")),
            person("sample_p9", "陈叔", listOf("邻居")),
            person("sample_p10", "赵大山", listOf("亲戚")),
            person("sample_p11", "钱秀英", listOf("亲戚")),
            person("sample_p12", "孙德福", listOf("邻居")),
            person("sample_p13", "李桂兰", listOf("亲戚")),
            person("sample_p14", "周建国", listOf("同事")),
            person("sample_p15", "吴春梅", listOf("朋友")),
            person("sample_p16", "郑海涛", listOf("同学")),
            person("sample_p17", "王丽华", listOf("亲戚")),
            person("sample_p18", "冯志强", listOf("同事")),
            person("sample_p19", "陈玉珍", listOf("亲戚")),
            person("sample_p20", "褚明亮", listOf("朋友")),
            person("sample_p21", "卫小燕", listOf("邻居"))
        )
        people.forEach { repository.savePerson(it) }

        val e1 = event("sample_e1", "老李家嫁女", "婚嫁", LocalDate.of(2026, 12, 6), Direction.OUT)
        val e2 = event("sample_e2", "王家满月", "满月", LocalDate.of(2026, 11, 2), Direction.IN)
        val e3 = event("sample_e3", "陈叔乔迁", "乔迁", LocalDate.of(2026, 10, 12), Direction.OUT)
        val e4 = event("sample_e4", "赵家寿宴", "寿宴", LocalDate.of(2026, 9, 20), Direction.IN)
        listOf(e1, e2, e3, e4).forEach { repository.saveEvent(it) }

        val e2People = listOf(
            "sample_p1" to 600L,
            "sample_p2" to 500L,
            "sample_p3" to 400L,
            "sample_p4" to 300L,
            "sample_p5" to 200L,
            "sample_p6" to 400L,
            "sample_p7" to 300L,
            "sample_p8" to 500L
        )
        e2People.forEachIndexed { index, (personId, yuan) ->
            repository.saveEntry(
                entry(
                    id = "sample_x_e2_$index",
                    eventId = e2.id,
                    personId = personId,
                    direction = Direction.IN,
                    yuan = yuan,
                    date = LocalDate.of(2026, 11, 2),
                    minuteOffset = index
                )
            )
        }

        repository.saveEntry(
            entry(
                id = "sample_x_e3_0",
                eventId = e3.id,
                personId = "sample_p9",
                direction = Direction.OUT,
                yuan = 600,
                date = LocalDate.of(2026, 10, 12)
            )
        )

        val e4People = listOf(
            "sample_p10" to 600L,
            "sample_p11" to 500L,
            "sample_p12" to 500L,
            "sample_p13" to 400L,
            "sample_p14" to 400L,
            "sample_p15" to 400L,
            "sample_p16" to 400L,
            "sample_p17" to 400L,
            "sample_p18" to 400L,
            "sample_p19" to 300L,
            "sample_p20" to 300L,
            "sample_p21" to 200L
        )
        e4People.forEachIndexed { index, (personId, yuan) ->
            repository.saveEntry(
                entry(
                    id = "sample_x_e4_$index",
                    eventId = e4.id,
                    personId = personId,
                    direction = Direction.IN,
                    yuan = yuan,
                    date = LocalDate.of(2026, 9, 20),
                    minuteOffset = index
                )
            )
        }

        val history = listOf(
            HistoryItem("李家满月", "满月", LocalDate.of(2024, 10, 2), Direction.IN, 400),
            HistoryItem("张家婚宴", "婚嫁", LocalDate.of(2023, 5, 1), Direction.OUT, 500),
            HistoryItem("陈家升学", "升学", LocalDate.of(2021, 9, 10), Direction.IN, 400),
            HistoryItem("王家满月", "满月", LocalDate.of(2019, 2, 16), Direction.OUT, 300),
            HistoryItem("赵家婚宴", "婚嫁", LocalDate.of(2018, 11, 3), Direction.IN, 200),
            HistoryItem("刘家乔迁", "乔迁", LocalDate.of(2017, 6, 8), Direction.OUT, 200),
            HistoryItem("孙家寿宴", "寿宴", LocalDate.of(2016, 10, 1), Direction.IN, 300),
            HistoryItem("周家婚宴", "婚嫁", LocalDate.of(2015, 5, 20), Direction.OUT, 200),
            HistoryItem("吴家满月", "满月", LocalDate.of(2014, 12, 12), Direction.IN, 100),
            HistoryItem("郑家升学", "升学", LocalDate.of(2013, 9, 9), Direction.OUT, 200),
            HistoryItem("冯家乔迁", "乔迁", LocalDate.of(2012, 3, 3), Direction.IN, 100)
        )
        history.forEachIndexed { index, item ->
            val historicalEvent = event(
                id = "sample_hist_e_$index",
                title = item.title,
                typeName = item.typeName,
                date = item.date,
                direction = item.direction
            )
            repository.saveEvent(historicalEvent)
            repository.saveEntry(
                entry(
                    id = "sample_hist_x_$index",
                    eventId = historicalEvent.id,
                    personId = "sample_p1",
                    direction = item.direction,
                    yuan = item.yuan,
                    date = item.date
                )
            )
        }

        return true
    }
}
