package com.github.adriianh.melo.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.adriianh.core.domain.model.CurrentStatsDate
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.StatsSnapshot
import com.github.adriianh.core.domain.model.currentStatsDate
import com.github.adriianh.core.domain.usecase.stats.GetStatsSnapshotUseCase
import com.github.adriianh.core.domain.usecase.stats.GetWrappedSummaryUseCase
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StatsTimeUnit {
    AUTO,
    MINUTES,
    HOURS,
    DAYS,
}

data class StatisticsUiState(
    val selectedPeriod: StatsPeriod,
    val availablePeriods: List<StatsPeriod>,
    val selectedTimeUnit: StatsTimeUnit = StatsTimeUnit.AUTO,
    val snapshot: StatsSnapshot? = null,
    val artistAvatars: Map<String, String> = emptyMap(),
    val isLoading: Boolean = true,
    val isLowData: Boolean = false,
    val wrappedYear: Int,
    val isWrappedProminent: Boolean = false,
    val isWrappedAvailable: Boolean = false,
)

class StatisticsViewModel(
    private val getStatsSnapshotUseCase: GetStatsSnapshotUseCase,
    private val getWrappedSummaryUseCase: GetWrappedSummaryUseCase,
    dateProvider: () -> CurrentStatsDate = { currentStatsDate() },
) : ViewModel() {
    private val currentDate = dateProvider()
    private val currentYear = currentDate.year
    private val defaultPeriods = StatsPeriod.defaultTabs(currentYear)

    private val _uiState =
        MutableStateFlow(
            StatisticsUiState(
                selectedPeriod = StatsPeriod.Year(currentYear),
                availablePeriods = defaultPeriods,
                wrappedYear = currentYear,
                isWrappedProminent = currentDate.isDecember,
            ),
        )
    val uiState: StateFlow<StatisticsUiState> = _uiState.asStateFlow()

    init {
        loadPeriod(StatsPeriod.Year(currentYear), showLoading = true)
        refreshWrappedAvailability()
        observePlayEventUpdates()
    }

    fun selectPeriod(period: StatsPeriod) {
        if (_uiState.value.selectedPeriod == period && _uiState.value.snapshot != null) return
        loadPeriod(period, showLoading = true)
    }

    fun selectTimeUnit(unit: StatsTimeUnit) {
        if (_uiState.value.selectedTimeUnit == unit) return
        _uiState.update { it.copy(selectedTimeUnit = unit) }
    }

    fun refresh() {
        loadPeriod(_uiState.value.selectedPeriod, showLoading = true)
        refreshWrappedAvailability()
    }

    private fun observePlayEventUpdates() {
        viewModelScope.launch {
            getStatsSnapshotUseCase
                .observeUpdates()
                .drop(1)
                .collect {
                    loadPeriod(_uiState.value.selectedPeriod, showLoading = false)
                    refreshWrappedAvailability()
                }
        }
    }

    private fun loadPeriod(
        period: StatsPeriod,
        showLoading: Boolean,
    ) {
        _uiState.update {
            it.copy(
                selectedPeriod = period,
                isLoading = if (showLoading) true else it.isLoading,
            )
        }
        viewModelScope.launch {
            val snapshot = runCatching { getStatsSnapshotUseCase(period, topLimit = TOP_LIMIT) }.getOrNull()
            _uiState.update { state ->
                state.copy(
                    snapshot = snapshot,
                    isLoading = false,
                    isLowData = (snapshot?.playCount ?: 0) < MIN_STATS_PLAYS,
                )
            }
            if (snapshot != null) {
                resolveMissingArtistAvatars(snapshot.topArtistsByMinutes.take(TOP_LIMIT).map { it.artist })
            }
        }
    }

    private fun resolveMissingArtistAvatars(artistNames: List<String>) {
        val existing = _uiState.value.artistAvatars
        val missing = artistNames.filter { it.isNotBlank() && !existing.containsKey(it) }.distinct()
        if (missing.isEmpty()) return
        viewModelScope.launch {
            val resolved =
                missing
                    .map { name ->
                        async {
                            val url = runCatching { getStatsSnapshotUseCase.resolveArtistAvatar(name) }.getOrNull()
                            if (!url.isNullOrBlank()) name to url else null
                        }
                    }.awaitAll()
                    .filterNotNull()
                    .toMap()
            if (resolved.isNotEmpty()) {
                _uiState.update { state ->
                    state.copy(artistAvatars = state.artistAvatars + resolved)
                }
            }
        }
    }

    private fun refreshWrappedAvailability() {
        viewModelScope.launch {
            val currentSummary = runCatching { getWrappedSummaryUseCase(currentYear) }.getOrNull()
            val (year, available) =
                if (currentSummary != null) {
                    currentYear to true
                } else {
                    val prevYear = currentYear - 1
                    val prevSummary = runCatching { getWrappedSummaryUseCase(prevYear) }.getOrNull()
                    if (prevSummary != null) prevYear to true else currentYear to false
                }
            _uiState.update { it.copy(wrappedYear = year, isWrappedAvailable = available) }
        }
    }

    companion object {
        const val MIN_STATS_PLAYS: Int = 20
        private const val TOP_LIMIT = 5
    }
}
