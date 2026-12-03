@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.StatsSnapshot
import com.github.adriianh.core.domain.model.currentStatsDate
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_back
import com.github.adriianh.melo.resources.stats_card_genres
import com.github.adriianh.melo.resources.stats_card_heatmap
import com.github.adriianh.melo.resources.stats_card_monthly_time
import com.github.adriianh.melo.resources.stats_card_top_artists
import com.github.adriianh.melo.resources.stats_chart_empty
import com.github.adriianh.melo.resources.stats_favorite_hour
import com.github.adriianh.melo.resources.stats_genre_other
import com.github.adriianh.melo.resources.stats_kpi_artists
import com.github.adriianh.melo.resources.stats_kpi_artists_new
import com.github.adriianh.melo.resources.stats_kpi_distinct_songs
import com.github.adriianh.melo.resources.stats_kpi_minutes_subtitle
import com.github.adriianh.melo.resources.stats_kpi_plays_subtitle
import com.github.adriianh.melo.resources.stats_kpi_streak
import com.github.adriianh.melo.resources.stats_kpi_streak_days
import com.github.adriianh.melo.resources.stats_kpi_streak_short
import com.github.adriianh.melo.resources.stats_kpi_time
import com.github.adriianh.melo.resources.stats_months_initials
import com.github.adriianh.melo.resources.stats_summary_bar_peak
import com.github.adriianh.melo.resources.stats_summary_donut_top
import com.github.adriianh.melo.resources.stats_summary_heatmap_peak
import com.github.adriianh.melo.resources.stats_summary_top_artist
import com.github.adriianh.melo.resources.stats_title
import com.github.adriianh.melo.resources.stats_unit_days
import com.github.adriianh.melo.resources.stats_unit_hours
import com.github.adriianh.melo.resources.stats_unit_minutes
import com.github.adriianh.melo.resources.stats_view_all
import com.github.adriianh.melo.resources.stats_weekdays_short
import com.github.adriianh.melo.ui.stats.charts.BarChart
import com.github.adriianh.melo.ui.stats.charts.BarDatum
import com.github.adriianh.melo.ui.stats.charts.DonutChart
import com.github.adriianh.melo.ui.stats.charts.DonutSlice
import com.github.adriianh.melo.ui.stats.charts.HeatmapDatum
import com.github.adriianh.melo.ui.stats.charts.HeatmapGrid
import com.github.adriianh.melo.ui.stats.charts.HorizontalBarDatum
import com.github.adriianh.melo.ui.stats.charts.HorizontalBars
import com.github.adriianh.melo.ui.stats.charts.buildBarChartSummary
import com.github.adriianh.melo.ui.stats.charts.buildDonutChartSummary
import com.github.adriianh.melo.ui.stats.charts.buildHeatmapSummary
import com.github.adriianh.melo.ui.stats.charts.buildHorizontalBarsSummary
import com.github.adriianh.melo.ui.stats.charts.statsChartPalette
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt

private val DesktopBreakpoint = 840.dp
private const val MS_PER_MINUTE = 60_000L

@Composable
fun StatisticsScreen(
    onBack: () -> Unit,
    onOpenWrapped: (Int) -> Unit,
    onOpenRankings: (RankingTab, StatsPeriod) -> Unit = { _, _ -> },
    showBackButton: Boolean = true,
    reduceMotion: Boolean = false,
    paddingValues: PaddingValues = PaddingValues(),
    viewModel: StatisticsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsState()

    BoxWithConstraints(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(paddingValues),
    ) {
        val isDesktop = maxWidth >= DesktopBreakpoint
        val horizontalPad = if (isDesktop) 28.dp else 16.dp

        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = horizontalPad, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            StatisticsHeader(
                state = state,
                isDesktop = isDesktop,
                showBackButton = showBackButton,
                onBack = onBack,
                onSelectPeriod = viewModel::selectPeriod,
                onStepPeriod = viewModel::stepPeriod,
                onSelectCustomRange = viewModel::selectCustomDateRange,
                onResetPeriod = viewModel::resetPeriod,
            )

            if (state.isWrappedAvailable) {
                WrappedEntryBanner(
                    year = state.wrappedYear,
                    prominent = state.isWrappedProminent,
                    onOpenWrapped = { onOpenWrapped(state.wrappedYear) },
                )
            }

            when {
                state.isLoading && state.snapshot == null -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(240.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }

                state.isEmptyPeriod -> {
                    StatsEmptyPeriodCard(
                        range = state.displayedDateRange,
                        onResetPeriod = viewModel::resetPeriod,
                    )
                }

                state.isLowData || state.snapshot == null -> {
                    StatsLowDataCard(
                        playCount = state.snapshot?.playCount ?: 0,
                        requiredPlays = StatisticsViewModel.MIN_STATS_PLAYS,
                    )
                }

                else -> {
                    StatisticsDashboardContent(
                        snapshot = state.snapshot!!,
                        isDesktop = isDesktop,
                        reduceMotion = reduceMotion,
                        timeUnit = state.selectedTimeUnit,
                        onSelectTimeUnit = viewModel::selectTimeUnit,
                        artistAvatars = state.artistAvatars,
                        onOpenRankings = onOpenRankings,
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
internal fun StatisticsHeader(
    state: StatisticsUiState,
    isDesktop: Boolean,
    onBack: () -> Unit,
    onSelectPeriod: (StatsPeriod) -> Unit,
    onStepPeriod: (Int) -> Unit = {},
    onSelectCustomRange: (startDateIso: String, endDateIso: String) -> Unit = { _, _ -> },
    onResetPeriod: () -> Unit = {},
    showBackButton: Boolean = true,
) {
    val isCustom = state.selectedPeriod is StatsPeriod.Custom
    if (isDesktop) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (showBackButton) {
                        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(Res.string.a11y_back),
                                tint = MeloColors.textPrimary,
                            )
                        }
                    }
                    Text(
                        text = stringResource(Res.string.stats_title),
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
            }
            PeriodSelectorBar(
                periods = state.availablePeriods,
                selected = state.selectedPeriod,
                compact = false,
                onSelect = onSelectPeriod,
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (showBackButton) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Res.string.a11y_back),
                            tint = MeloColors.textPrimary,
                        )
                    }
                }
                Text(
                    text = stringResource(Res.string.stats_title),
                    style = MeloType.titleLarge.copy(fontSize = 24.sp),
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
internal fun StatisticsDashboardContent(
    snapshot: StatsSnapshot,
    isDesktop: Boolean,
    reduceMotion: Boolean,
    timeUnit: StatsTimeUnit = StatsTimeUnit.AUTO,
    onSelectTimeUnit: (StatsTimeUnit) -> Unit = {},
    artistAvatars: Map<String, String> = emptyMap(),
    onOpenRankings: (RankingTab, StatsPeriod) -> Unit = { _, _ -> },
) {
    KpiTilesSection(
        snapshot = snapshot,
        isDesktop = isDesktop,
        reduceMotion = reduceMotion,
        timeUnit = timeUnit,
    )

    if (isDesktop) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MonthlyBarsCard(
                snapshot = snapshot,
                timeUnit = timeUnit,
                onSelectTimeUnit = onSelectTimeUnit,
                showValueLabels = true,
                fillAvailableHeight = true,
                reduceMotion = reduceMotion,
                modifier = Modifier.weight(1.25f).fillMaxHeight(),
            )
            TopArtistsCard(
                snapshot = snapshot,
                timeUnit = timeUnit,
                onSelectTimeUnit = onSelectTimeUnit,
                artistAvatars = artistAvatars,
                showRank = true,
                reduceMotion = reduceMotion,
                onViewAll = { onOpenRankings(RankingTab.ARTISTS, snapshot.period) },
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            HeatmapCard(
                snapshot = snapshot,
                timeUnit = timeUnit,
                onSelectTimeUnit = onSelectTimeUnit,
                compact = false,
                reduceMotion = reduceMotion,
                modifier = Modifier.weight(1.25f).fillMaxHeight(),
            )
            GenresCard(
                snapshot = snapshot,
                horizontalLayout = true,
                reduceMotion = reduceMotion,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    } else {
        MonthlyBarsCard(
            snapshot = snapshot,
            timeUnit = timeUnit,
            onSelectTimeUnit = onSelectTimeUnit,
            showValueLabels = false,
            reduceMotion = reduceMotion,
        )
        TopArtistsCard(
            snapshot = snapshot,
            timeUnit = timeUnit,
            onSelectTimeUnit = onSelectTimeUnit,
            artistAvatars = artistAvatars,
            showRank = false,
            reduceMotion = reduceMotion,
            onViewAll = { onOpenRankings(RankingTab.ARTISTS, snapshot.period) },
        )
        HeatmapCard(
            snapshot = snapshot,
            timeUnit = timeUnit,
            onSelectTimeUnit = onSelectTimeUnit,
            compact = true,
            reduceMotion = reduceMotion,
        )
        GenresCard(snapshot = snapshot, horizontalLayout = false, reduceMotion = reduceMotion)
    }
}

@Composable
private fun KpiTilesSection(
    snapshot: StatsSnapshot,
    isDesktop: Boolean,
    reduceMotion: Boolean,
    timeUnit: StatsTimeUnit,
) {
    val totalMinutes = (snapshot.totalMs / MS_PER_MINUTE).toInt()
    val streakDaysTemplate = stringResource(Res.string.stats_kpi_streak_days, 0)
    val streakRange =
        if (snapshot.longestStreak.startDateIso != null && snapshot.longestStreak.endDateIso != null) {
            "${snapshot.longestStreak.startDateIso} – ${snapshot.longestStreak.endDateIso}"
        } else {
            null
        }

    val tile1: @Composable (Modifier) -> Unit = { mod ->
        val minSub =
            if (isDesktop && timeUnit != StatsTimeUnit.MINUTES) {
                stringResource(Res.string.stats_kpi_minutes_subtitle, formatGroupedInt(totalMinutes))
            } else {
                null
            }
        StatsKpiTile(
            label = stringResource(Res.string.stats_kpi_time),
            targetValue = totalMinutes,
            valueFormatter = { animatedMinutes ->
                val animatedMs =
                    if (totalMinutes > 0) {
                        (snapshot.totalMs.toDouble() * (animatedMinutes.toDouble() / totalMinutes)).toLong()
                    } else {
                        0L
                    }
                formatDurationForUnit(animatedMs, timeUnit)
            },
            subtitle = minSub,
            highlightValue = true,
            reduceMotion = reduceMotion,
            modifier = mod,
        )
    }
    val tile2: @Composable (Modifier) -> Unit = { mod ->
        val playsSub =
            if (isDesktop) {
                stringResource(Res.string.stats_kpi_plays_subtitle, formatGroupedInt(snapshot.playCount))
            } else {
                null
            }
        StatsKpiTile(
            label = stringResource(Res.string.stats_kpi_distinct_songs),
            targetValue = snapshot.distinctTracks,
            valueFormatter = ::formatGroupedInt,
            subtitle = playsSub,
            highlightValue = false,
            reduceMotion = reduceMotion,
            modifier = mod,
        )
    }
    val tile3: @Composable (Modifier) -> Unit = { mod ->
        StatsKpiTile(
            label = stringResource(Res.string.stats_kpi_artists),
            targetValue = snapshot.distinctArtists,
            valueFormatter = ::formatGroupedInt,
            subtitle =
                if (isDesktop && snapshot.newVsRepeatArtists.newArtists > 0) {
                    stringResource(Res.string.stats_kpi_artists_new, snapshot.newVsRepeatArtists.newArtists)
                } else {
                    null
                },
            highlightValue = false,
            reduceMotion = reduceMotion,
            modifier = mod,
        )
    }
    val tile4: @Composable (Modifier) -> Unit = { mod ->
        StatsKpiTile(
            label = stringResource(if (isDesktop) Res.string.stats_kpi_streak else Res.string.stats_kpi_streak_short),
            targetValue = snapshot.longestStreak.days,
            valueFormatter = { v -> streakDaysTemplate.replace("0", v.toString()) },
            subtitle = if (isDesktop) streakRange else null,
            highlightValue = false,
            reduceMotion = reduceMotion,
            modifier = mod,
        )
    }

    if (isDesktop) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            tile1(Modifier.weight(1f))
            tile2(Modifier.weight(1f))
            tile3(Modifier.weight(1f))
            tile4(Modifier.weight(1f))
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                tile1(Modifier.weight(1f))
                tile2(Modifier.weight(1f))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                tile3(Modifier.weight(1f))
                tile4(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MonthlyBarsCard(
    snapshot: StatsSnapshot,
    timeUnit: StatsTimeUnit,
    onSelectTimeUnit: (StatsTimeUnit) -> Unit,
    showValueLabels: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    fillAvailableHeight: Boolean = false,
) {
    var showTable by remember { mutableStateOf(false) }
    val accent = MaterialTheme.colorScheme.primary
    val monthInitials = stringResource(Res.string.stats_months_initials).split(",")
    val emptyText = stringResource(Res.string.stats_chart_empty)
    val peakTemplate = stringResource(Res.string.stats_summary_bar_peak, "__L__", "__V__")
    val currentDate = remember { currentStatsDate() }

    val timeline =
        remember(snapshot.period, snapshot.timeByMonth, currentDate) {
            buildMonthlyTimeline(snapshot.period, snapshot.timeByMonth, currentDate)
        }
    val maxMs = remember(timeline) { timeline.maxOfOrNull { it.totalMs } ?: 0L }
    val resolvedBarUnit =
        if (timeUnit == StatsTimeUnit.AUTO) {
            when {
                maxMs < 3_600_000L -> StatsTimeUnit.MINUTES
                maxMs < 48L * 3_600_000L -> StatsTimeUnit.HOURS
                else -> StatsTimeUnit.DAYS
            }
        } else {
            timeUnit
        }
    val unitSubtitle =
        when (resolvedBarUnit) {
            StatsTimeUnit.MINUTES -> stringResource(Res.string.stats_unit_minutes)
            StatsTimeUnit.DAYS -> stringResource(Res.string.stats_unit_days)
            StatsTimeUnit.HOURS, StatsTimeUnit.AUTO -> stringResource(Res.string.stats_unit_hours)
        }

    val bars =
        remember(timeline, monthInitials, resolvedBarUnit, maxMs) {
            timeline.map { bucket ->
                val monthIdx =
                    bucket.bucketKey
                        .substringAfter("-", "")
                        .toIntOrNull()
                        ?.minus(1)
                        ?.coerceIn(0, monthInitials.lastIndex)
                val label = monthIdx?.let { monthInitials[it] } ?: bucket.bucketKey.takeLast(2)
                BarDatum(
                    label = label,
                    value = bucket.totalMs.toFloat(),
                    valueLabel = formatCompactBarValue(bucket.totalMs, resolvedBarUnit),
                    isHighlighted = maxMs > 0L && bucket.totalMs == maxMs,
                )
            }
        }
    val summary =
        remember(bars, emptyText, peakTemplate) {
            buildBarChartSummary(bars, emptyText) { l, v ->
                peakTemplate.replace("__L__", l).replace("__V__", v)
            }
        }

    StatsChartCard(
        title = stringResource(Res.string.stats_card_monthly_time),
        trailingText = unitSubtitle,
        headerAction = {
            TimeUnitSelectorDropdown(
                selected = timeUnit,
                onSelect = onSelectTimeUnit,
            )
        },
        showDataTable = showTable,
        onToggleDataTable = { showTable = !showTable },
        modifier = modifier,
    ) {
        BarChart(
            bars = bars,
            barColor = accent.copy(alpha = 0.35f),
            highlightColor = accent,
            labelColor = MeloColors.textMuted,
            summaryDescription = summary,
            modifier = if (fillAvailableHeight) Modifier.weight(1f) else Modifier,
            fillAvailableHeight = fillAvailableHeight,
            showValueLabels = showValueLabels,
            reduceMotion = reduceMotion,
            showDataTableFallback = showTable,
        )
    }
}

@Composable
private fun TopArtistsCard(
    snapshot: StatsSnapshot,
    timeUnit: StatsTimeUnit,
    onSelectTimeUnit: (StatsTimeUnit) -> Unit,
    artistAvatars: Map<String, String>,
    showRank: Boolean,
    reduceMotion: Boolean,
    onViewAll: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var showTable by remember { mutableStateOf(false) }
    val accent = MaterialTheme.colorScheme.primary
    val palette = remember(accent) { statsChartPalette(accent) }
    val emptyText = stringResource(Res.string.stats_chart_empty)
    val topTemplate = stringResource(Res.string.stats_summary_top_artist, "__T__", "__V__", 0)

    val items =
        remember(snapshot.topArtistsByMinutes, palette, timeUnit, artistAvatars) {
            val maxMs = snapshot.topArtistsByMinutes.maxOfOrNull { it.totalMs }?.coerceAtLeast(1L) ?: 1L
            snapshot.topArtistsByMinutes.take(5).mapIndexed { index, artist ->
                HorizontalBarDatum(
                    rank = index + 1,
                    title = artist.artist,
                    valueLabel = formatDurationForUnit(artist.totalMs, timeUnit),
                    fraction = artist.totalMs.toFloat() / maxMs.toFloat(),
                    artworkUrl = artistAvatars[artist.artist] ?: artist.artworkUrl,
                    fallbackColor = palette[index % palette.size],
                )
            }
        }
    val summary =
        remember(items, emptyText, topTemplate) {
            buildHorizontalBarsSummary(items, emptyText) { t, v, c ->
                topTemplate.replace("__T__", t).replace("__V__", v).replace("0", c.toString())
            }
        }

    StatsChartCard(
        title = stringResource(Res.string.stats_card_top_artists),
        headerAction = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                TextButton(
                    onClick = onViewAll,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.stats_view_all),
                        style = MeloType.labelMedium,
                        color = accent,
                    )
                }
                TimeUnitSelectorDropdown(
                    selected = timeUnit,
                    onSelect = onSelectTimeUnit,
                )
            }
        },
        showDataTable = showTable,
        onToggleDataTable = { showTable = !showTable },
        modifier = modifier,
    ) {
        HorizontalBars(
            items = items,
            barTrackColor = MeloColors.surface2,
            barFillColor = accent,
            titleColor = MeloColors.textPrimary,
            valueColor = MeloColors.textSecondary,
            summaryDescription = summary,
            showRank = showRank,
            reduceMotion = reduceMotion,
            showDataTableFallback = showTable,
        )
    }
}

@Composable
private fun HeatmapCard(
    snapshot: StatsSnapshot,
    timeUnit: StatsTimeUnit,
    onSelectTimeUnit: (StatsTimeUnit) -> Unit,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    var showTable by remember { mutableStateOf(false) }
    val accent = MaterialTheme.colorScheme.primary
    val weekdays = stringResource(Res.string.stats_weekdays_short).split(",")
    val emptyText = stringResource(Res.string.stats_chart_empty)
    val peakTemplate = stringResource(Res.string.stats_summary_heatmap_peak, "__D__", "__H__", "__V__")
    val favoriteHourText =
        snapshot.peakHour?.let { hour ->
            stringResource(Res.string.stats_favorite_hour, formatHour12(hour))
        }

    val cells =
        remember(snapshot.heatmap, timeUnit) {
            val maxMs = snapshot.heatmap.maxOfOrNull { it.totalMs }?.coerceAtLeast(1L) ?: 1L
            snapshot.heatmap.map { cell ->
                HeatmapDatum(
                    weekday = cell.weekday,
                    twoHourBucket = cell.twoHourBucket,
                    intensity = if (cell.totalMs > 0L) cell.totalMs.toFloat() / maxMs.toFloat() else 0f,
                    valueLabel = formatDurationForUnit(cell.totalMs, timeUnit),
                )
            }
        }
    val summary =
        remember(cells, weekdays, emptyText, peakTemplate) {
            buildHeatmapSummary(cells, weekdays, emptyText) { d, h, v ->
                peakTemplate.replace("__D__", d).replace("__H__", h).replace("__V__", v)
            }
        }

    StatsChartCard(
        title = stringResource(Res.string.stats_card_heatmap),
        trailingText = favoriteHourText,
        trailingHighlight = true,
        headerAction = {
            TimeUnitSelectorDropdown(
                selected = timeUnit,
                onSelect = onSelectTimeUnit,
            )
        },
        showDataTable = showTable,
        onToggleDataTable = { showTable = !showTable },
        modifier = modifier,
    ) {
        HeatmapGrid(
            cells = cells,
            weekdayLabels = weekdays,
            hourAxisLabels = listOf("0 h", "6 h", "12 h", "24 h"),
            baseCellColor = MeloColors.surface2,
            activeColor = accent,
            labelColor = MeloColors.textMuted,
            summaryDescription = summary,
            compact = compact,
            reduceMotion = reduceMotion,
            showDataTableFallback = showTable,
        )
    }
}

@Composable
private fun GenresCard(
    snapshot: StatsSnapshot,
    horizontalLayout: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    var showTable by remember { mutableStateOf(false) }
    val accent = MaterialTheme.colorScheme.primary
    val palette = remember(accent) { statsChartPalette(accent) }
    val otherLabel = stringResource(Res.string.stats_genre_other)
    val emptyText = stringResource(Res.string.stats_chart_empty)
    val topTemplate = stringResource(Res.string.stats_summary_donut_top, "__G__", "__P__", 0)

    val slices =
        remember(snapshot.genres, palette, otherLabel) {
            snapshot.genres.mapIndexed { index, genre ->
                val pct = (genre.shareFraction * 100f).roundToInt()
                DonutSlice(
                    label = if (genre.isOther) otherLabel else genre.genre,
                    valueLabel = "$pct %",
                    fraction = genre.shareFraction,
                    color = palette[index % palette.size],
                )
            }
        }
    val topSlice = slices.firstOrNull()
    val summary =
        remember(slices, emptyText, topTemplate) {
            buildDonutChartSummary(slices, emptyText) { g, p, c ->
                topTemplate.replace("__G__", g).replace("__P__", p).replace("0", c.toString())
            }
        }

    StatsChartCard(
        title = stringResource(Res.string.stats_card_genres),
        showDataTable = showTable,
        onToggleDataTable = { showTable = !showTable },
        modifier = modifier,
    ) {
        if (slices.isEmpty()) {
            Text(
                text = emptyText,
                style = MeloType.body,
                color = MeloColors.textMuted,
            )
        } else {
            DonutChart(
                slices = slices,
                centerTitle = topSlice?.label.orEmpty(),
                centerSubtitle = topSlice?.valueLabel.orEmpty(),
                labelColor = MeloColors.textPrimary,
                secondaryLabelColor = MeloColors.textSecondary,
                summaryDescription = summary,
                horizontalLayout = horizontalLayout,
                reduceMotion = reduceMotion,
                showDataTableFallback = showTable,
            )
        }
    }
}
