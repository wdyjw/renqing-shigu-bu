package com.renqingshigu.app.feature.trash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.renqingshigu.app.core.data.LedgerRepository
import com.renqingshigu.app.core.model.DeletedEntry
import com.renqingshigu.app.core.model.Event
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TrashUiState(
    val events: List<Event> = emptyList(),
    val entries: List<DeletedEntry> = emptyList(),
    val loading: Boolean = true
) {
    val isEmpty: Boolean get() = events.isEmpty() && entries.isEmpty()
}

class TrashViewModel(
    private val repository: LedgerRepository
) : ViewModel() {

    init {
        viewModelScope.launch {
            runCatching {
                repository.purgeTrash(System.currentTimeMillis() - TRASH_DAYS_MS)
            }
        }
    }

    val uiState: StateFlow<TrashUiState> = combine(
        repository.observeDeletedEvents(),
        repository.observeDeletedEntries()
    ) { events, entries ->
        TrashUiState(
            events = events,
            entries = entries.filter {
                it.eventDeletedAt == null && it.eventTitle != null
            },
            loading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TrashUiState()
    )

    fun restoreEvent(eventId: String) {
        viewModelScope.launch {
            repository.restoreEvent(eventId, System.currentTimeMillis())
        }
    }

    fun restoreEntry(entryId: String) {
        viewModelScope.launch {
            repository.restoreEntry(entryId, System.currentTimeMillis())
        }
    }

    private companion object {
        const val TRASH_DAYS_MS = 30L * 24 * 60 * 60 * 1000
    }
}
