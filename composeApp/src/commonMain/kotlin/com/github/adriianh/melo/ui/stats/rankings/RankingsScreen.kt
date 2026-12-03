@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.stats.rankings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.RankingEntry
import com.github.adriianh.core.domain.model.RankingSort
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_back
import com.github.adriianh.melo.resources.rankings_empty_tab
import com.github.adriianh.melo.resources.rankings_header_total
import com.github.adriianh.melo.resources.rankings_search_empty
import com.github.adriianh.melo.resources.rankings_title
import com.github.adriianh.melo.ui.stats.DateRangeStepper
import com.github.adriianh.melo.ui.stats.PeriodSelectorBar
import com.github.adriianh.melo.ui.stats.StatisticsViewModel
import com.github.adriianh.melo.ui.stats.StatsEmptyPeriodCard
import com.github.adriianh.melo.ui.stats.StatsLowDataCard
import com.github.adriianh.melo.ui.stats.StatsTimeUnit
import com.github.adriianh.melo.ui.stats.formatDurationForUnit
import com.github.adriianh.melo.ui.stats.formatGroupedInt
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val CompactBreakpoint = 700.dp

@Composable
fun RankingsScreen(
    initialTab: RankingTab,
    initialPeriod: StatsPeriod?,
    onBack: () -> Unit,
    onOpenDetail: (tab: RankingTab, entry: RankingEntry, period: StatsPeriod) -> Unit,
    initialSort: RankingSort = RankingSort.MINUTES,
    initialSearchQuery: String = "",
    initialSelectedEntityId: String? = null,
    initialFirstVisibleIndex: Int = 0,
    initialFirstVisibleOffset: Int = 0,
    reduceMotion: Boolean = false,
    paddingValues: PaddingValues = PaddingValues(),
    viewModel: RankingsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val listState =
        rememberLazyListState(
            initialFirstVisibleItemIndex = initialFirstVisibleIndex,
            initialFirstVisibleItemScrollOffset = initialFirstVisibleOffset,
        )

    LaunchedEffect(initialTab, initialPeriod) {
        viewModel.initialize(
            tab = initialTab,
            period = initialPeriod,
            sort = initialSort,
            searchQuery = initialSearchQuery,
            selectedEntityId = initialSelectedEntityId,
        )
    }

    BoxWithConstraints(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(paddingValues),
    ) {
        val isCompact = maxWidth < CompactBreakpoint
        val horizontalPad = if (isCompact) 16.dp else 28.dp

        RankingsListPane(
            state = state,
            listState = listState,
            isCompact = isCompact,
            horizontalPad = horizontalPad,
            reduceMotion = reduceMotion,
            onBack = onBack,
            onSelectTab = viewModel::selectTab,
            onSelectPeriod = viewModel::selectPeriod,
            onStepPeriod = viewModel::stepPeriod,
            onSelectCustomRange = viewModel::selectCustomDateRange,
            onResetPeriod = viewModel::resetPeriod,
            onSelectSort = viewModel::selectSort,
            onSearchQueryChange = viewModel::updateSearchQuery,
            onSelectEntry = { entry ->
                viewModel.selectEntity(entry.entityId)
                onOpenDetail(state.selectedTab, entry, state.selectedPeriod)
            },
        )
    }
}

@Composable
internal fun RankingsListPane(
    state: RankingsUiState,
    listState: LazyListState,
    isCompact: Boolean,
    horizontalPad: androidx.compose.ui.unit.Dp,
    reduceMotion: Boolean,
    onBack: () -> Unit,
    onSelectTab: (RankingTab) -> Unit,
    onSelectPeriod: (StatsPeriod) -> Unit,
    onStepPeriod: (Int) -> Unit,
    onSelectCustomRange: (String, String) -> Unit,
    onResetPeriod: () -> Unit,
    onSelectSort: (RankingSort) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectEntry: (RankingEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val maxShare = remember(state.allEntries) { state.allEntries.maxOfOrNull { it.shareFraction } ?: 0f }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = horizontalPad, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "rankings_header") {
            RankingsHeader(
                state = state,
                isCompact = isCompact,
                onBack = onBack,
                onSelectPeriod = onSelectPeriod,
                onStepPeriod = onStepPeriod,
                onSelectCustomRange = onSelectCustomRange,
                onResetPeriod = onResetPeriod,
            )
        }

        item(key = "rankings_controls") {
            RankingsControlsRow(
                selectedTab = state.selectedTab,
                selectedSort = state.selectedSort,
                searchQuery = state.searchQuery,
                isCompact = isCompact,
                onSelectTab = onSelectTab,
                onSelectSort = onSelectSort,
                onSearchQueryChange = onSearchQueryChange,
            )
        }

        when {
            state.isLoading && state.allEntries.isEmpty() -> {
                item(key = "rankings_loading") {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(240.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            state.isEmptyPeriod -> {
                item(key = "rankings_empty_period") {
                    StatsEmptyPeriodCard(
                        range = state.displayedDateRange,
                        onResetPeriod = onResetPeriod,
                    )
                }
            }

            state.isLowData -> {
                item(key = "rankings_low_data") {
                    StatsLowDataCard(
                        playCount = state.periodTotalPlays,
                        requiredPlays = StatisticsViewModel.MIN_STATS_PLAYS,
                    )
                }
            }

            state.filteredEntries.isEmpty() -> {
                item(key = "rankings_empty_list") {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text =
                                if (state.searchQuery.isNotBlank()) {
                                    stringResource(Res.string.rankings_search_empty, state.searchQuery.trim())
                                } else {
                                    stringResource(Res.string.rankings_empty_tab)
                                },
                            style = MeloType.body,
                            color = MeloColors.textSecondary,
                        )
                    }
                }
            }

            else -> {
                if (state.showPodium) {
                    item(key = "rankings_podium") {
                        RankingPodium(
                            topThree = state.podiumEntries,
                            tab = state.selectedTab,
                            artistAvatars = state.artistAvatars,
                            selectedEntityId = if (isCompact) null else state.selectedEntityId,
                            compact = isCompact,
                            onSelect = onSelectEntry,
                        )
                    }
                }
                items(
                    items = state.listEntries,
                    key = { entry -> "${state.selectedTab.name}_${entry.entityId}" },
                ) { entry ->
                    RankingListRow(
                        entry = entry,
                        tab = state.selectedTab,
                        artworkUrl = resolveEntryArtwork(entry, state.selectedTab, state.artistAvatars),
                        maxShareFraction = maxShare,
                        isSelected = !isCompact && entry.entityId == state.selectedEntityId,
                        compact = isCompact,
                        reduceMotion = reduceMotion,
                        onClick = { onSelectEntry(entry) },
                    )
                }
                item(key = "rankings_bottom_spacer") {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun RankingsHeader(
    state: RankingsUiState,
    isCompact: Boolean,
    onBack: () -> Unit,
    onSelectPeriod: (StatsPeriod) -> Unit,
    onStepPeriod: (Int) -> Unit,
    onSelectCustomRange: (String, String) -> Unit,
    onResetPeriod: () -> Unit,
) {
    val isCustom = state.selectedPeriod is StatsPeriod.Custom
    val totalSummary =
        if (state.periodTotalPlays > 0) {
            stringResource(
                Res.string.rankings_header_total,
                formatDurationForUnit(state.periodTotalMs, StatsTimeUnit.AUTO),
                formatGroupedInt(state.periodTotalPlays),
            )
        } else {
            null
        }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!isCompact) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(Res.string.a11y_back),
                                tint = MeloColors.textPrimary,
                            )
                        }
                        Text(
                            text = stringResource(Res.string.rankings_title),
                            style = MeloType.titleLarge.copy(fontSize = 26.sp),
                            fontWeight = FontWeight.Bold,
                            color = MeloColors.textPrimary,
                        )
                    }
                    DateRangeStepper(
                        range = state.displayedDateRange,
                        todayIso = state.currentDateIso,
                        isCustom = isCustom,
                        canStepBackward = state.canStepBackward,
                        canStepForward = state.canStepForward,
                        onStepBackward = { onStepPeriod(-1) },
                        onStepForward = { onStepPeriod(1) },
                        onSelectCustomRange = onSelectCustomRange,
                        onResetPeriod = onResetPeriod,
                    )
                    if (totalSummary != null) {
                        Text(
                            text = totalSummary,
                            style = MeloType.labelMedium,
                            color = MeloColors.textSecondary,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                }
                PeriodSelectorBar(
                    periods = state.availablePeriods,
                    selected = state.selectedPeriod,
                    compact = false,
                    onSelect = onSelectPeriod,
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(Res.string.a11y_back),
                        tint = MeloColors.textPrimary,
                    )
                }
                Column {
                    Text(
                        text = stringResource(Res.string.rankings_title),
                        style = MeloType.titleLarge.copy(fontSize = 22.sp),
                        fontWeight = FontWeight.Bold,
                        color = MeloColors.textPrimary,
                    )
                    if (totalSummary != null) {
                        Text(
                            text = totalSummary,
                            style = MeloType.labelSmall,
                            color = MeloColors.textSecondary,
                        )
                    }
                }
            }
            DateRangeStepper(
                range = state.displayedDateRange,
                todayIso = state.currentDateIso,
                isCustom = isCustom,
                canStepBackward = state.canStepBackward,
                canStepForward = state.canStepForward,
                onStepBackward = { onStepPeriod(-1) },
                onStepForward = { onStepPeriod(1) },
                onSelectCustomRange = onSelectCustomRange,
                onResetPeriod = onResetPeriod,
            )
            PeriodSelectorBar(
                periods = state.availablePeriods,
                selected = state.selectedPeriod,
                compact = true,
                onSelect = onSelectPeriod,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun RankingsControlsRow(
    selectedTab: RankingTab,
    selectedSort: RankingSort,
    searchQuery: String,
    isCompact: Boolean,
    onSelectTab: (RankingTab) -> Unit,
    onSelectSort: (RankingSort) -> Unit,
    onSearchQueryChange: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!isCompact) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                RankingTabsRow(
                    selectedTab = selectedTab,
                    onSelectTab = onSelectTab,
                    modifier = Modifier.weight(1f),
                )
                RankingSortToggle(
                    selectedSort = selectedSort,
                    onSelectSort = onSelectSort,
                    compact = false,
                )
            }
            RankingSearchBar(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
            )
        } else {
            RankingTabsRow(
                selectedTab = selectedTab,
                onSelectTab = onSelectTab,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RankingSearchBar(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    modifier = Modifier.weight(1f),
                )
                RankingSortToggle(
                    selectedSort = selectedSort,
                    onSelectSort = onSelectSort,
                    compact = true,
                )
            }
        }
    }
}
