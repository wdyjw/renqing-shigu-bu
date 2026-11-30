package com.renqingshigu.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.renqingshigu.app.core.data.LedgerRepository
import com.renqingshigu.app.core.model.EntryWithContext
import com.renqingshigu.app.core.model.EventSummary
import java.time.LocalDate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HomeUiState(
    val loading: Boolean = true,
    val year: Int = LocalDate.now().year,
    val totalInCents: Long = 0,
    val totalOutCents: Long = 0,
    val entryCount: Int = 0,
    /** 今天起 7 天内的事项，按日期升序。 */
    val upcoming: List<EventSummary> = emptyList(),
    /** 7 天内没有事项时，展示最近一场作为兜底。 */
    val nearestLater: EventSummary? = null,
    val recent: List<EntryWithContext> = emptyList(),
    /** 供收 / 送快捷入口筛选事件。 */
    val events: List<EventSummary> = emptyList()
) {
    val netCents: Long get() = totalInCents - totalOutCents
    val isEmpty: Boolean get() = entryCount == 0 && events.isEmpty()
}

class HomeViewModel(repository: LedgerRepository) : ViewModel() {

    private val today: LocalDate = LocalDate.now()

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeYearStats(today.year),
        repository.observeEventSummaries(),
        repository.observeRecentEntries(limit = 3)
    ) { stats, events, recent ->
        val todayEpochDay = today.toEpochDay()
        val weekEnd = today.plusDays(7).toEpochDay()

        HomeUiState(
            loading = false,
            year = stats.year,
            totalInCents = stats.totalInCents,
            totalOutCents = stats.totalOutCents,
            entryCount = stats.entryCount,
            upcoming = events
                .filter { it.event.date in todayEpochDay..weekEnd }
                .sortedBy { it.event.date }
                .take(3),
            nearestLater = events
                .filter { it.event.date > weekEnd }
                .minByOrNull { it.event.date },
            recent = recent,
            events = events
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )
}
