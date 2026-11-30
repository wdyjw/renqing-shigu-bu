package com.renqingshigu.app.feature.people

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.renqingshigu.app.core.data.LedgerRepository
import com.renqingshigu.app.core.model.Direction
import com.renqingshigu.app.core.model.EntryWithEvent
import com.renqingshigu.app.core.model.Person
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class EntryFilter {
    ALL,
    IN,
    OUT
}

data class PersonDetailUiState(
    val person: Person? = null,
    val entries: List<EntryWithEvent> = emptyList(),
    val totalCount: Int = 0,
    val visibleCount: Int = 0,
    val totalInCents: Long = 0,
    val totalOutCents: Long = 0,
    val lastIn: EntryWithEvent? = null,
    val lastOut: EntryWithEvent? = null,
    val filter: EntryFilter = EntryFilter.ALL,
    val hasMore: Boolean = false,
    val loading: Boolean = true
)

class PersonDetailViewModel(
    repository: LedgerRepository,
    personId: String
) : ViewModel() {

    private val person = MutableStateFlow<Person?>(null)
    private val loaded = MutableStateFlow(false)
    private val filter = MutableStateFlow(EntryFilter.ALL)
    private val page = MutableStateFlow(1)

    init {
        viewModelScope.launch {
            person.value = repository.person(personId)
            loaded.value = true
        }
    }

    val uiState: StateFlow<PersonDetailUiState> = combine(
        person,
        repository.observePersonEntries(personId),
        filter,
        page,
        loaded
    ) { currentPerson, allEntries, currentFilter, currentPage, isLoaded ->
        val filtered = when (currentFilter) {
            EntryFilter.ALL -> allEntries
            EntryFilter.IN -> allEntries.filter { it.entry.direction == Direction.IN }
            EntryFilter.OUT -> allEntries.filter { it.entry.direction == Direction.OUT }
        }
        val visible = filtered.take(currentPage * PAGE_SIZE)

        PersonDetailUiState(
            person = currentPerson,
            entries = visible,
            totalCount = filtered.size,
            visibleCount = visible.size,
            totalInCents = allEntries
                .filter { it.entry.direction == Direction.IN }
                .sumOf { it.entry.amountCents },
            totalOutCents = allEntries
                .filter { it.entry.direction == Direction.OUT }
                .sumOf { it.entry.amountCents },
            lastIn = allEntries.firstOrNull { it.entry.direction == Direction.IN },
            lastOut = allEntries.firstOrNull { it.entry.direction == Direction.OUT },
            filter = currentFilter,
            hasMore = filtered.size > visible.size,
            loading = !isLoaded
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PersonDetailUiState()
    )

    fun setFilter(value: EntryFilter) {
        filter.value = value
        page.value = 1
    }

    fun loadMore() {
        page.value += 1
    }

    private companion object {
        const val PAGE_SIZE = 5
    }
}
