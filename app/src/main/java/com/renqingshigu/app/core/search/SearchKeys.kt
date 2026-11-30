package com.renqingshigu.app.core.search

import com.github.promeg.pinyinhelper.Pinyin
import com.renqingshigu.app.core.model.Person

/**
 * 人员检索键：原文 + 全拼 + 首字母，统一小写。
 *
 * 例：张伟（别名 小伟）→ "张伟 小伟 zhangwei xiaowei zw xw"
 * 这样输入"张"、"zhangwei"、"zw" 都能命中。
 */
object SearchKeys {

    fun build(name: String, aliases: List<String>): String =
        (listOf(name) + aliases)
            .flatMap { raw ->
                val text = raw.trim()
                if (text.isEmpty()) {
                    emptyList()
                } else {
                    listOfNotNull(
                        text.lowercase(),
                        fullPinyin(text).takeIf { it.isNotBlank() },
                        initials(text).takeIf { it.isNotBlank() }
                    )
                }
            }
            .distinct()
            .joinToString(" ")

    /** 内存过滤用；兼容 M5 之前保存、searchKey 里还没有拼音的旧人员。 */
    fun matches(person: Person, rawQuery: String): Boolean {
        val query = rawQuery.trim().lowercase()
        if (query.isEmpty()) return true

        if (person.searchKey.contains(query)) return true

        val computed = build(person.name, person.aliases)
        if (computed.contains(query)) return true

        // 允许输入带空格的拼音，如 "zhang wei"。
        val compact = query.filterNot { it.isWhitespace() }
        return compact.isNotEmpty() &&
            (person.searchKey.replace(" ", "") + computed.replace(" ", "")).contains(compact)
    }

    private fun fullPinyin(text: String): String =
        runCatching { Pinyin.toPinyin(text, "").lowercase() }.getOrDefault("")

    private fun initials(text: String): String = buildString {
        text.forEach { char ->
            when {
                Pinyin.isChinese(char) -> {
                    runCatching { Pinyin.toPinyin(char) }
                        .getOrNull()
                        ?.firstOrNull()
                        ?.let { append(it.lowercaseChar()) }
                }

                char.isLetterOrDigit() -> append(char.lowercaseChar())
            }
        }
    }
}
