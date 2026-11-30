package com.renqingshigu.app.feature.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.renqingshigu.app.core.data.LedgerRepository
import com.renqingshigu.app.core.model.Direction
import com.renqingshigu.app.core.model.EventSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class EventsUiState(
    val events: List<EventSummary> = emptyList(),
    val filter: Direction? = null,
    val loading: Boolean = true
)

class EventsViewModel(repository: LedgerRepository) : ViewModel() {

    private val filter = MutableStateFlow<Direction?>(null)

    val uiState: StateFlow<EventsUiState> = combine(
        repository.observeEventSummaries(),
        filter
    ) { events, currentFilter ->
        EventsUiState(
            events = if (currentFilter == null) {
                events
            } else {
                events.filter { it.event.direction == currentFilter }
            },
            filter = currentFilter,
            loading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EventsUiState()
    )

    fun setFilter(direction: Direction?) {
        filter.value = direction
    }
}
