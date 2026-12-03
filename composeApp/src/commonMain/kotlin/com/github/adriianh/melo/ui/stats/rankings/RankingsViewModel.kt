package com.github.adriianh.melo.ui.stats.rankings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.adriianh.core.domain.model.CurrentStatsDate
import com.github.adriianh.core.domain.model.RankingEntry
import com.github.adriianh.core.domain.model.RankingSort
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.StatsDateRange
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.canShiftBackward
import com.github.adriianh.core.domain.model.canShiftForward
import com.github.adriianh.core.domain.model.currentStatsDate
import com.github.adriianh.core.domain.model.resolveDisplayRange
import com.github.adriianh.core.domain.model.shiftBy
import com.github.adriianh.core.domain.usecase.stats.GetRankingUseCase
import com.github.adriianh.melo.ui.stats.StatisticsViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RankingsUiState(
    val selectedTab: RankingTab = RankingTab.SONGS,
    val selectedPeriod: StatsPeriod,
    val availablePeriods: List<StatsPeriod>,
    val displayedDateRange: StatsDateRange? = null,
    val currentDateIso: String = "",
    val canStepBackward: Boolean = true,
    val canStepForward: Boolean = false,
    val selectedSort: RankingSort = RankingSort.MINUTES,
    val searchQuery: String = "",
    val periodTotalMs: Long = 0L,
    val periodTotalPlays: Int = 0,
    val allEntries: List<RankingEntry> = emptyList(),
    val artistAvatars: Map<String, String> = emptyMap(),
    val selectedEntityId: String? = null,
    val isLoading: Boolean = true,
    val isLowData: Boolean = false,
    val isEmptyPeriod: Boolean = false,
) {
    val filteredEntries: List<RankingEntry>
        get() {
            val query = searchQuery.trim()
            if (query.isEmpty()) return allEntries
            return allEntries.filter { entry ->
                entry.title.contains(query, ignoreCase = true) ||
                    entry.subtitle.contains(query, ignoreCase = true)
            }
        }

    val showPodium: Boolean
        get() = searchQuery.isBlank() && allEntries.size >= 3

    val podiumEntries: List<RankingEntry>
        get() = if (showPodium) allEntries.take(3) else emptyList()

    val listEntries: List<RankingEntry>
        get() = if (showPodium) allEntries.drop(3) else filteredEntries
}

@Suppress("TooManyFunctions")
class RankingsViewModel(
    private val getRankingUseCase: GetRankingUseCase,
    dateProvider: () -> CurrentStatsDate = { currentStatsDate() },
) : ViewModel() {
    private val currentDate = dateProvider()
    private val currentYear = currentDate.year
    private val defaultPeriods = StatsPeriod.defaultTabs(currentYear)
    private val defaultPeriod = StatsPeriod.Year(currentYear)

    private val _uiState =
        MutableStateFlow(
            RankingsUiState(
                selectedPeriod = defaultPeriod,
                availablePeriods = defaultPeriods,
                displayedDateRange = defaultPeriod.resolveDisplayRange(currentDate),
                currentDateIso = currentDate.toIsoDate(),
                canStepBackward = defaultPeriod.canShiftBackward(currentDate),
                canStepForward = defaultPeriod.canShiftForward(currentDate),
            ),
        )
    val uiState: StateFlow<RankingsUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var initialized = false

    init {
        observePlayEventUpdates()
    }

    fun initialize(
        tab: RankingTab,
        period: StatsPeriod?,
        sort: RankingSort = RankingSort.MINUTES,
        searchQuery: String = "",
        selectedEntityId: String? = null,
    ) {
        val targetPeriod = period ?: defaultPeriod
        val current = _uiState.value
        val sameFilters =
            current.selectedTab == tab &&
                current.selectedPeriod == targetPeriod &&
                current.selectedSort == sort
        val sameContext =
            current.searchQuery == searchQuery &&
                current.selectedEntityId == selectedEntityId
        if (initialized && sameFilters && sameContext) return
        initialized = true
        _uiState.update {
            it.copy(
                selectedTab = tab,
                selectedPeriod = targetPeriod,
                selectedSort = sort,
                searchQuery = searchQuery,
                selectedEntityId = selectedEntityId,
            )
        }
        loadRanking(tab, targetPeriod, sort, showLoading = true)
    }

    fun selectTab(tab: RankingTab) {
        val state = _uiState.value
        if (state.selectedTab == tab) return
        _uiState.update { it.copy(selectedTab = tab, selectedEntityId = null) }
        loadRanking(tab, state.selectedPeriod, state.selectedSort, showLoading = true)
    }

    fun selectPeriod(period: StatsPeriod) {
        val state = _uiState.value
        if (state.selectedPeriod == period && state.allEntries.isNotEmpty()) return
        loadRanking(state.selectedTab, period, state.selectedSort, showLoading = true)
    }

    fun stepPeriod(direction: Int) {
        val state = _uiState.value
        val next = state.selectedPeriod.shiftBy(direction, currentDate) ?: return
        loadRanking(state.selectedTab, next, state.selectedSort, showLoading = true)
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

    fun selectSort(sort: RankingSort) {
        val state = _uiState.value
        if (state.selectedSort == sort) return
        _uiState.update { it.copy(selectedSort = sort) }
        loadRanking(state.selectedTab, state.selectedPeriod, sort, showLoading = true)
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectEntity(entityId: String?) {
        _uiState.update { it.copy(selectedEntityId = entityId) }
    }

    private fun observePlayEventUpdates() {
        viewModelScope.launch {
            getRankingUseCase
                .observeUpdates()
                .drop(1)
                .collect {
                    if (initialized) {
                        val state = _uiState.value
                        loadRanking(state.selectedTab, state.selectedPeriod, state.selectedSort, showLoading = false)
                    }
                }
        }
    }

    private fun loadRanking(
        tab: RankingTab,
        period: StatsPeriod,
        sort: RankingSort,
        showLoading: Boolean,
    ) {
        loadJob?.cancel()
        _uiState.update {
            it.copy(
                selectedTab = tab,
                selectedPeriod = period,
                selectedSort = sort,
                displayedDateRange = period.resolveDisplayRange(currentDate),
                canStepBackward = period.canShiftBackward(currentDate),
                canStepForward = period.canShiftForward(currentDate),
                isLoading = showLoading || it.isLoading,
            )
        }
        loadJob =
            viewModelScope.launch {
                val page = runCatching { getRankingUseCase(tab = tab, period = period, sort = sort) }.getOrNull()
                val totalPlays = page?.periodTotalPlays ?: 0
                val isExplicitHistoricalOrCustom =
                    period is StatsPeriod.Custom || (period is StatsPeriod.Year && period.year < currentYear)
                val entries = page?.entries.orEmpty()
                _uiState.update { state ->
                    val preservedSelection =
                        state.selectedEntityId?.takeIf { id -> entries.any { it.entityId == id } }
                            ?: entries.firstOrNull()?.entityId
                    state.copy(
                        periodTotalMs = page?.periodTotalMs ?: 0L,
                        periodTotalPlays = totalPlays,
                        allEntries = entries,
                        selectedEntityId = preservedSelection,
                        isLoading = false,
                        isEmptyPeriod = isExplicitHistoricalOrCustom && totalPlays == 0,
                        isLowData = !isExplicitHistoricalOrCustom && totalPlays < StatisticsViewModel.MIN_STATS_PLAYS,
                    )
                }
                if (tab == RankingTab.ARTISTS && entries.isNotEmpty()) {
                    resolveArtistAvatars(entries.take(AVATAR_PREFETCH_LIMIT).map { it.title })
                }
            }
    }

    private fun resolveArtistAvatars(artistNames: List<String>) {
        val existing = _uiState.value.artistAvatars
        val missing = artistNames.filter { it.isNotBlank() && !existing.containsKey(it) }.distinct()
        if (missing.isEmpty()) return
        viewModelScope.launch {
            val resolved =
                missing
                    .map { name ->
                        async {
                            val url = runCatching { getRankingUseCase.resolveArtistAvatar(name) }.getOrNull()
                            if (!url.isNullOrBlank()) name to url else null
                        }
                    }.awaitAll()
                    .filterNotNull()
                    .toMap()
            if (resolved.isNotEmpty()) {
                _uiState.update { it.copy(artistAvatars = it.artistAvatars + resolved) }
            }
        }
    }

    private companion object {
        private const val AVATAR_PREFETCH_LIMIT = 15
    }
}
