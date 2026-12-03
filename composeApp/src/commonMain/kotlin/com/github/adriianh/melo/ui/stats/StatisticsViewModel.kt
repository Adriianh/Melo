package com.github.adriianh.melo.ui.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.adriianh.core.domain.model.CurrentStatsDate
import com.github.adriianh.core.domain.model.RankingEntry
import com.github.adriianh.core.domain.model.RankingSort
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.StatsDateRange
import com.github.adriianh.core.domain.model.StatsDefaultPeriod
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.StatsSnapshot
import com.github.adriianh.core.domain.model.canShiftBackward
import com.github.adriianh.core.domain.model.canShiftForward
import com.github.adriianh.core.domain.model.currentStatsDate
import com.github.adriianh.core.domain.model.resolveDisplayRange
import com.github.adriianh.core.domain.model.shiftBy
import com.github.adriianh.core.domain.usecase.stats.GetRankingUseCase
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
    val displayedDateRange: StatsDateRange? = null,
    val currentDateIso: String = "",
    val canStepBackward: Boolean = true,
    val canStepForward: Boolean = false,
    val selectedTimeUnit: StatsTimeUnit = StatsTimeUnit.AUTO,
    val snapshot: StatsSnapshot? = null,
    val topPlaylists: List<RankingEntry> = emptyList(),
    val artistAvatars: Map<String, String> = emptyMap(),
    val isLoading: Boolean = true,
    val isLowData: Boolean = false,
    val isEmptyPeriod: Boolean = false,
    val wrappedYear: Int,
    val isWrappedProminent: Boolean = false,
    val isWrappedAvailable: Boolean = false,
)

class StatisticsViewModel(
    private val getStatsSnapshotUseCase: GetStatsSnapshotUseCase,
    private val getWrappedSummaryUseCase: GetWrappedSummaryUseCase,
    private val getRankingUseCase: GetRankingUseCase? = null,
    dateProvider: () -> CurrentStatsDate = { currentStatsDate() },
) : ViewModel() {
    private val currentDate = dateProvider()
    private val currentYear = currentDate.year
    private val defaultPeriods = StatsPeriod.defaultTabs(currentYear)
    private var defaultPeriod: StatsPeriod = StatsPeriod.Year(currentYear)
    private var defaultPeriodApplied = false

    private val _uiState =
        MutableStateFlow(
            StatisticsUiState(
                selectedPeriod = defaultPeriod,
                availablePeriods = defaultPeriods,
                displayedDateRange = defaultPeriod.resolveDisplayRange(currentDate),
                currentDateIso = currentDate.toIsoDate(),
                canStepBackward = defaultPeriod.canShiftBackward(currentDate),
                canStepForward = defaultPeriod.canShiftForward(currentDate),
                wrappedYear = currentYear,
                isWrappedProminent = currentDate.isDecember,
            ),
        )
    val uiState: StateFlow<StatisticsUiState> = _uiState.asStateFlow()

    init {
        loadPeriod(defaultPeriod, showLoading = true)
        refreshWrappedAvailability()
        observePlayEventUpdates()
    }

    fun applyDefaultPeriod(preference: StatsDefaultPeriod) {
        val target = preference.toStatsPeriod(currentYear)
        defaultPeriod = target
        if (defaultPeriodApplied) return
        defaultPeriodApplied = true
        if (_uiState.value.selectedPeriod != target) {
            loadPeriod(target, showLoading = true)
        }
    }

    fun selectPeriod(period: StatsPeriod) {
        if (_uiState.value.selectedPeriod == period && _uiState.value.snapshot != null) return
        loadPeriod(period, showLoading = true)
    }

    fun stepPeriod(direction: Int) {
        val next = _uiState.value.selectedPeriod.shiftBy(direction, currentDate) ?: return
        loadPeriod(next, showLoading = true)
    }

    fun selectCustomDateRange(
        startDateIso: String,
        endDateIso: String,
    ) {
        val (start, end) = if (startDateIso <= endDateIso) startDateIso to endDateIso else endDateIso to startDateIso
        selectPeriod(StatsPeriod.Custom(startDateIso = start, endDateIso = end))
    }

    fun resetPeriod() {
        selectPeriod(defaultPeriod)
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
                displayedDateRange = period.resolveDisplayRange(currentDate),
                canStepBackward = period.canShiftBackward(currentDate),
                canStepForward = period.canShiftForward(currentDate),
                isLoading = if (showLoading) true else it.isLoading,
            )
        }
        viewModelScope.launch {
            val snapshotDeferred =
                async { runCatching { getStatsSnapshotUseCase(period, topLimit = TOP_LIMIT) }.getOrNull() }
            val playlistsDeferred =
                async {
                    runCatching {
                        getRankingUseCase
                            ?.invoke(
                                tab = RankingTab.PLAYLISTS,
                                period = period,
                                sort = RankingSort.MINUTES,
                            )?.entries
                            ?.take(TOP_PREVIEW_LIMIT)
                            .orEmpty()
                    }.getOrDefault(emptyList())
                }
            val snapshot = snapshotDeferred.await()
            val topPlaylists = playlistsDeferred.await()
            val playCount = snapshot?.playCount ?: 0
            val isExplicitHistoricalOrCustom =
                period is StatsPeriod.Custom || (period is StatsPeriod.Year && period.year < currentYear)
            _uiState.update { state ->
                state.copy(
                    snapshot = snapshot,
                    topPlaylists = topPlaylists,
                    isLoading = false,
                    isEmptyPeriod = isExplicitHistoricalOrCustom && playCount == 0,
                    isLowData = !isExplicitHistoricalOrCustom && playCount < MIN_STATS_PLAYS,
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
        private const val TOP_PREVIEW_LIMIT = 3
    }
}
