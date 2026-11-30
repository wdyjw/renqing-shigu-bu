package com.renqingshigu.app.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.renqingshigu.app.core.data.LedgerRepository
import com.renqingshigu.app.core.model.EntryWithContext
import com.renqingshigu.app.core.model.EventSummary
import com.renqingshigu.app.core.model.Person
import com.renqingshigu.app.core.search.SearchKeys
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val people: List<Person> = emptyList(),
    val events: List<EventSummary> = emptyList(),
    val entries: List<EntryWithContext> = emptyList(),
    val loading: Boolean = true
) {
    val hasQuery: Boolean get() = query.isNotBlank()
    val hasResults: Boolean
        get() = people.isNotEmpty() || events.isNotEmpty() || entries.isNotEmpty()
    val isEmptyResult: Boolean get() = hasQuery && !hasResults
}

class SearchViewModel(repository: LedgerRepository) : ViewModel() {

    private val query = MutableStateFlow("")
    private val debouncedQuery = MutableStateFlow("")
    private var debounceJob: Job? = null

    val uiState: StateFlow<SearchUiState> = combine(
        repository.observePeople(),
        repository.observeEventSummaries(),
        repository.observeAllEntriesWithContext(),
        query,
        debouncedQuery
    ) { people, events, entries, rawQuery, searchQuery ->
        if (rawQuery.isBlank()) {
            SearchUiState(query = rawQuery, loading = false)
        } else {
            val keyword = searchQuery.trim().ifBlank { rawQuery.trim() }
            val matchedPeople = people.filter { SearchKeys.matches(it, keyword) }
            val matchedPersonIds = matchedPeople.map { it.id }.toSet()

            SearchUiState(
                query = rawQuery,
                people = matchedPeople.take(MAX_PER_SECTION),
                events = events
                    .filter { summary ->
                        summary.event.title.contains(keyword, ignoreCase = true) ||
                            summary.event.type?.name?.contains(keyword, ignoreCase = true) == true ||
                            summary.event.location?.contains(keyword, ignoreCase = true) == true ||
                            summary.event.note?.contains(keyword, ignoreCase = true) == true
                    }
                    .take(MAX_PER_SECTION),
                entries = entries
                    .filter { item ->
                        item.entry.personId in matchedPersonIds ||
                            item.personName.contains(keyword, ignoreCase = true) ||
                            item.eventTitle.contains(keyword, ignoreCase = true) ||
                            item.eventTypeName?.contains(keyword, ignoreCase = true) == true ||
                            item.entry.item?.contains(keyword, ignoreCase = true) == true ||
                            item.entry.note?.contains(keyword, ignoreCase = true) == true ||
                            item.entry.recorder?.contains(keyword, ignoreCase = true) == true
                    }
                    .take(MAX_PER_SECTION),
                loading = false
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SearchUiState()
    )

    fun setQuery(value: String) {
        query.value = value
        if (value.isBlank()) {
            debouncedQuery.value = ""
            return
        }
        debounceJob?.cancel()
        debounceJob = viewModelScope.launch {
            delay(DEBOUNCE_MS)
            debouncedQuery.value = value
        }
    }

    private companion object {
        const val MAX_PER_SECTION = 20
        const val DEBOUNCE_MS = 150L
    }
}
