package com.renqingshigu.app.core.search

import com.google.common.truth.Truth.assertThat
import com.renqingshigu.app.core.model.Person
import org.junit.Test

class SearchKeysTest {

    private val person = Person(
        id = "p1",
        name = "张伟",
        aliases = listOf("小伟"),
        createdAt = 0L,
        updatedAt = 0L
    )

    @Test
    fun buildIncludesNameAliasFullPinyinAndInitials() {
        val key = SearchKeys.build("张伟", listOf("小伟"))

        assertThat(key).contains("张伟")
        assertThat(key).contains("小伟")
        assertThat(key).contains("zhangwei")
        assertThat(key).contains("xiaowei")
        assertThat(key).contains("zw")
        assertThat(key).contains("xw")
    }

    @Test
    fun matchesNameAliasPinyinAndInitials() {
        assertThat(SearchKeys.matches(person, "张")).isTrue()
        assertThat(SearchKeys.matches(person, "小伟")).isTrue()
        assertThat(SearchKeys.matches(person, "zhangwei")).isTrue()
        assertThat(SearchKeys.matches(person, "ZhangWei")).isTrue()
        assertThat(SearchKeys.matches(person, "zw")).isTrue()
        assertThat(SearchKeys.matches(person, "zhang wei")).isTrue()
        assertThat(SearchKeys.matches(person, "li")).isFalse()
    }
}
