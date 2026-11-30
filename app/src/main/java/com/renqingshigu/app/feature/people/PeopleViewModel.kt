package com.renqingshigu.app.feature.people

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.renqingshigu.app.core.data.LedgerRepository
import com.renqingshigu.app.core.model.Person
import com.renqingshigu.app.core.model.RelationTag
import com.renqingshigu.app.core.search.SearchKeys
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class PeopleUiState(
    val people: List<Person> = emptyList(),
    val query: String = "",
    val relationFilter: String? = null,
    val tags: List<RelationTag> = emptyList(),
    val loading: Boolean = true
)

class PeopleViewModel(repository: LedgerRepository) : ViewModel() {

    private val query = MutableStateFlow("")
    private val relationFilter = MutableStateFlow<String?>(null)

    val uiState: StateFlow<PeopleUiState> = combine(
        repository.observePeople(),
        repository.observeRelationTags(),
        query,
        relationFilter
    ) { people, tags, rawQuery, tagFilter ->
        val trimmed = rawQuery.trim()
        val filtered = people.filter { person ->
            val matchesQuery = SearchKeys.matches(person, trimmed)
            val matchesTag = tagFilter == null ||
                person.tags.any { it.name == tagFilter }
            matchesQuery && matchesTag
        }
        PeopleUiState(
            people = filtered,
            query = rawQuery,
            relationFilter = tagFilter,
            tags = tags,
            loading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PeopleUiState()
    )

    fun setQuery(value: String) {
        query.value = value
    }

    fun setRelationFilter(tagName: String?) {
        relationFilter.value = tagName
    }
}
