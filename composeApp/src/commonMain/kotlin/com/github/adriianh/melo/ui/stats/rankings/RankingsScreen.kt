@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.stats.rankings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.RankingEntry
import com.github.adriianh.core.domain.model.RankingSort
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_back
import com.github.adriianh.melo.resources.rankings_empty_tab
import com.github.adriianh.melo.resources.rankings_search_clear
import com.github.adriianh.melo.resources.rankings_search_empty
import com.github.adriianh.melo.resources.rankings_search_results_count
import com.github.adriianh.melo.resources.rankings_title
import com.github.adriianh.melo.resources.share_action_share
import com.github.adriianh.melo.shortcuts.RegisterSearchFocusTarget
import com.github.adriianh.melo.ui.share.LocalOnOpenShare
import com.github.adriianh.melo.ui.share.ShareDialogRequest
import com.github.adriianh.melo.ui.stats.CompactPeriodMenuChip
import com.github.adriianh.melo.ui.stats.StatisticsViewModel
import com.github.adriianh.melo.ui.stats.StatsEmptyPeriodCard
import com.github.adriianh.melo.ui.stats.StatsLowDataCard
import com.github.adriianh.melo.ui.stats.statsCardContainerColor
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloMotion
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val CompactBreakpoint = 700.dp
private val ExpandedBreakpoint = 840.dp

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
    onSaveSnapshot: (
        (
            tab: RankingTab,
            period: StatsPeriod,
            sort: RankingSort,
            searchQuery: String,
            firstVisibleIndex: Int,
            firstVisibleOffset: Int,
            selectedEntityId: String?,
        ) -> Unit
    )? = null,
    openDetailByDefault: Boolean = true,
    useDynamicPaneColor: Boolean = true,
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

    val openEntryDetail: (RankingEntry) -> Unit = { entry ->
        viewModel.selectEntity(entry.entityId)
        onSaveSnapshot?.invoke(
            state.selectedTab,
            state.selectedPeriod,
            state.selectedSort,
            state.searchQuery,
            listState.firstVisibleItemIndex,
            listState.firstVisibleItemScrollOffset,
            entry.entityId,
        )
        onOpenDetail(state.selectedTab, entry, state.selectedPeriod)
    }

    var isDetailPaneOpen by remember(openDetailByDefault) {
        mutableStateOf(openDetailByDefault || initialSelectedEntityId != null)
    }
    var isSearchExpanded by remember { mutableStateOf(initialSearchQuery.isNotBlank()) }

    BoxWithConstraints(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(paddingValues),
    ) {
        val isExpanded = maxWidth >= ExpandedBreakpoint
        val selectedEntry =
            remember(state.filteredEntries, state.selectedEntityId) {
                state.filteredEntries.firstOrNull { it.entityId == state.selectedEntityId }
                    ?: state.filteredEntries.firstOrNull()
            }
        val showDetailPane = isExpanded && isDetailPaneOpen && selectedEntry != null
        val detailPaneWidth = (maxWidth * 0.40f).coerceIn(320.dp, 440.dp)
        val listPaneWidth = if (showDetailPane) maxWidth - detailPaneWidth else maxWidth
        val isListCompact = listPaneWidth < CompactBreakpoint
        val horizontalPad = if (isListCompact) 16.dp else 24.dp

        val handleEntryClick: (RankingEntry) -> Unit = { entry ->
            if (isExpanded) {
                if (isDetailPaneOpen && entry.entityId == selectedEntry?.entityId) {
                    isDetailPaneOpen = false
                } else {
                    viewModel.selectEntity(entry.entityId)
                    isDetailPaneOpen = true
                }
            } else {
                openEntryDetail(entry)
            }
        }

        Row(
            modifier = Modifier.fillMaxSize(),
        ) {
            RankingsListPane(
                state = state,
                listState = listState,
                isCompact = isListCompact,
                showSelection = showDetailPane,
                isSearchExpanded = isSearchExpanded,
                onSearchExpandedChange = { expanded ->
                    isSearchExpanded = expanded
                    if (!expanded && state.searchQuery.isNotBlank()) {
                        viewModel.updateSearchQuery("")
                    }
                },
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
                onSelectEntry = handleEntryClick,
                modifier = Modifier.weight(1f).focusGroup(),
            )
            AnimatedVisibility(
                visible = showDetailPane,
                enter =
                    if (reduceMotion) {
                        fadeIn()
                    } else {
                        expandHorizontally(
                            expandFrom = Alignment.End,
                            animationSpec = MeloMotion.medium(),
                        ) + fadeIn(animationSpec = MeloMotion.fast())
                    },
                exit =
                    if (reduceMotion) {
                        fadeOut()
                    } else {
                        shrinkHorizontally(
                            shrinkTowards = Alignment.End,
                            animationSpec = MeloMotion.medium(),
                        ) + fadeOut(animationSpec = MeloMotion.fast())
                    },
                modifier = Modifier.fillMaxHeight(),
            ) {
                RankingsDetailPane(
                    tab = state.selectedTab,
                    entry = selectedEntry,
                    period = state.selectedPeriod,
                    artistAvatars = state.artistAvatars,
                    useDynamicColor = useDynamicPaneColor,
                    reduceMotion = reduceMotion,
                    onOpenFullSheet = openEntryDetail,
                    onClose = { isDetailPaneOpen = false },
                    modifier =
                        Modifier
                            .width(detailPaneWidth)
                            .fillMaxHeight()
                            .focusGroup()
                            .padding(top = 18.dp, bottom = 18.dp, end = 24.dp),
                )
            }
        }
    }
}

@Composable
internal fun RankingsListPane(
    state: RankingsUiState,
    listState: LazyListState,
    isCompact: Boolean,
    showSelection: Boolean,
    isSearchExpanded: Boolean,
    onSearchExpandedChange: (Boolean) -> Unit,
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

        item(key = "rankings_category_tabs") {
            RankingTabsRow(
                selectedTab = state.selectedTab,
                onSelectTab = onSelectTab,
                equalWidth = isCompact,
                modifier = Modifier.focusGroup(),
            )
        }

        item(key = "rankings_toolbar") {
            RankingsToolbarRow(
                selectedTab = state.selectedTab,
                selectedSort = state.selectedSort,
                searchQuery = state.searchQuery,
                isCompact = isCompact,
                isSearchExpanded = isSearchExpanded,
                reduceMotion = reduceMotion,
                onSearchExpandedChange = onSearchExpandedChange,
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
                    RankingsEmptyListState(
                        searchQuery = state.searchQuery,
                        onClearSearch = {
                            onSearchQueryChange("")
                            onSearchExpandedChange(false)
                        },
                    )
                }
            }

            else -> {
                if (state.searchQuery.isNotBlank()) {
                    item(key = "rankings_search_count") {
                        Text(
                            text =
                                pluralStringResource(
                                    Res.plurals.rankings_search_results_count,
                                    state.filteredEntries.size,
                                    state.filteredEntries.size,
                                ),
                            style = MeloType.labelSmall,
                            color = MeloColors.textSecondary,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }
                if (state.showPodium) {
                    item(key = "rankings_podium") {
                        RankingPodium(
                            topThree = state.podiumEntries,
                            tab = state.selectedTab,
                            sort = state.selectedSort,
                            artistAvatars = state.artistAvatars,
                            selectedEntityId = if (showSelection) state.selectedEntityId else null,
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
                        sort = state.selectedSort,
                        artworkUrl = resolveEntryArtwork(entry, state.selectedTab, state.artistAvatars),
                        maxShareFraction = maxShare,
                        isSelected = showSelection && entry.entityId == state.selectedEntityId,
                        compact = isCompact,
                        reduceMotion = reduceMotion,
                        highlightQuery = state.searchQuery,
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
private fun RankingsEmptyListState(
    searchQuery: String,
    onClearSearch: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text =
                if (searchQuery.isNotBlank()) {
                    stringResource(Res.string.rankings_search_empty, searchQuery.trim())
                } else {
                    stringResource(Res.string.rankings_empty_tab)
                },
            style = MeloType.body,
            color = MeloColors.textSecondary,
        )
        if (searchQuery.isNotBlank()) {
            TextButton(onClick = onClearSearch) {
                Text(
                    text = stringResource(Res.string.rankings_search_clear),
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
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
    val onOpenShare = LocalOnOpenShare.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
            style = MeloType.titleLarge.copy(fontSize = if (isCompact) 22.sp else 24.sp),
            fontWeight = FontWeight.Bold,
            color = MeloColors.textPrimary,
            maxLines = if (isCompact) 2 else 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (onOpenShare != null) {
            IconButton(
                onClick = {
                    onOpenShare(
                        ShareDialogRequest.Ranking(
                            tab = state.selectedTab,
                            period = state.selectedPeriod,
                            sort = state.selectedSort,
                            allowCategorySwitch = false,
                        ),
                    )
                },
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = stringResource(Res.string.share_action_share),
                    tint = MeloColors.textPrimary,
                )
            }
        }
        CompactPeriodMenuChip(
            periods = state.availablePeriods,
            selected = state.selectedPeriod,
            displayedRange = state.displayedDateRange,
            todayIso = state.currentDateIso,
            canStepBackward = state.canStepBackward,
            canStepForward = state.canStepForward,
            onSelectPeriod = onSelectPeriod,
            onStepPeriod = onStepPeriod,
            onSelectCustomRange = onSelectCustomRange,
            onResetPeriod = onResetPeriod,
        )
    }
}

@Composable
private fun RankingsToolbarRow(
    selectedTab: RankingTab,
    selectedSort: RankingSort,
    searchQuery: String,
    isCompact: Boolean,
    isSearchExpanded: Boolean,
    reduceMotion: Boolean,
    onSearchExpandedChange: (Boolean) -> Unit,
    onSelectSort: (RankingSort) -> Unit,
    onSearchQueryChange: (String) -> Unit,
) {
    val placeholder = rankingSearchPlaceholder(selectedTab)
    val isSearchActive = searchQuery.isNotBlank()
    val showExpandedCompactSearch = isCompact && (isSearchExpanded || isSearchActive)
    val focusRequester = remember { FocusRequester() }

    RegisterSearchFocusTarget(
        focusRequester = focusRequester,
        needsExpandBeforeFocus = isCompact && !showExpandedCompactSearch,
        onPrepareFocus = {
            if (isCompact && !showExpandedCompactSearch) {
                onSearchExpandedChange(true)
            }
        },
    )

    LaunchedEffect(showExpandedCompactSearch) {
        if (showExpandedCompactSearch) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    if (isCompact) {
        AnimatedContent(
            targetState = showExpandedCompactSearch,
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn() togetherWith fadeOut()
                } else {
                    (
                        expandHorizontally(
                            expandFrom = Alignment.Start,
                            animationSpec = MeloMotion.medium(),
                        ) + fadeIn(animationSpec = MeloMotion.fast())
                    ) togetherWith (
                        shrinkHorizontally(
                            shrinkTowards = Alignment.Start,
                            animationSpec = MeloMotion.medium(),
                        ) + fadeOut(animationSpec = MeloMotion.fast())
                    )
                }
            },
            label = "compactSearchToolbar",
        ) { expanded ->
            if (expanded) {
                RankingSearchBar(
                    query = searchQuery,
                    placeholder = placeholder,
                    onQueryChange = onSearchQueryChange,
                    focusRequester = focusRequester,
                    onCollapse = { onSearchExpandedChange(false) },
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = statsCardContainerColor(),
                        border = BorderStroke(1.dp, MeloColors.glassBorder),
                        modifier =
                            Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .semantics { contentDescription = placeholder }
                                .clickable { onSearchExpandedChange(true) },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = MeloColors.textSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    RankingSortToggle(
                        selectedSort = selectedSort,
                        onSelectSort = onSelectSort,
                    )
                }
            }
        }
    } else if (isSearchActive) {
        RankingSearchBar(
            query = searchQuery,
            placeholder = placeholder,
            onQueryChange = onSearchQueryChange,
            focusRequester = focusRequester,
            onCollapse = { onSearchExpandedChange(false) },
        )
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RankingSearchBar(
                query = searchQuery,
                placeholder = placeholder,
                onQueryChange = onSearchQueryChange,
                focusRequester = focusRequester,
                modifier = Modifier.weight(1f),
            )
            RankingSortToggle(
                selectedSort = selectedSort,
                onSelectSort = onSelectSort,
            )
        }
    }
}
