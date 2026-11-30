package com.renqingshigu.app.feature.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.renqingshigu.app.core.data.LedgerRepository
import com.renqingshigu.app.core.model.YearStats
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class StatsUiState(
    val year: Int = LocalDate.now().year,
    val stats: YearStats = YearStats(LocalDate.now().year),
    val years: List<Int> = emptyList(),
    val loading: Boolean = true,
    val showTable: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class StatsViewModel(repository: LedgerRepository) : ViewModel() {

    private val currentYear = LocalDate.now().year
    private val year = MutableStateFlow(currentYear)
    private val showTable = MutableStateFlow(false)

    val uiState: StateFlow<StatsUiState> = combine(
        year.flatMapLatest { repository.observeYearStats(it) },
        year,
        showTable
    ) { stats, selectedYear, table ->
        StatsUiState(
            year = selectedYear,
            stats = stats,
            years = (MIN_YEAR..currentYear).reversed().toList(),
            loading = false,
            showTable = table
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatsUiState()
    )

    fun selectYear(value: Int) {
        year.value = value.coerceIn(MIN_YEAR, currentYear)
    }

    fun previousYear() = selectYear(year.value - 1)

    fun nextYear() = selectYear(year.value + 1)

    fun toggleTable() {
        showTable.value = !showTable.value
    }

    private companion object {
        const val MIN_YEAR = 2000
    }
}
