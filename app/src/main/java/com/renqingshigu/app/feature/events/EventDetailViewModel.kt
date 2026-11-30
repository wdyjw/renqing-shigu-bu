package com.renqingshigu.app.feature.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.renqingshigu.app.core.data.LedgerRepository
import com.renqingshigu.app.core.model.EntryWithPerson
import com.renqingshigu.app.core.model.Event
import com.renqingshigu.app.core.model.EventReminder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class EventDetailUiState(
    val event: Event? = null,
    val entries: List<EntryWithPerson> = emptyList(),
    val reminders: List<EventReminder> = emptyList(),
    val totalCents: Long = 0,
    val personCount: Int = 0,
    val loading: Boolean = true
)

class EventDetailViewModel(
    repository: LedgerRepository,
    eventId: String
) : ViewModel() {

    private val event = MutableStateFlow<Event?>(null)
    private val loaded = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            event.value = repository.event(eventId)
            loaded.value = true
        }
    }

    val uiState: StateFlow<EventDetailUiState> = combine(
        event,
        repository.observeEventEntries(eventId),
        repository.observeReminders(eventId),
        loaded
    ) { currentEvent, entries, reminders, isLoaded ->
        EventDetailUiState(
            event = currentEvent,
            entries = entries,
            reminders = reminders,
            totalCents = entries.sumOf { it.entry.amountCents },
            personCount = entries.map { it.entry.personId }.distinct().size,
            loading = !isLoaded
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EventDetailUiState()
    )
}
