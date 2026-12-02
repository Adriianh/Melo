@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.ArtistStat
import com.github.adriianh.core.domain.model.GenreStat
import com.github.adriianh.core.domain.model.HeatmapCell
import com.github.adriianh.core.domain.model.NewVsRepeatArtistsStat
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.StatsSnapshot
import com.github.adriianh.core.domain.model.StreakStat
import com.github.adriianh.core.domain.model.TimeBucketStat
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType

private val samplePeriods =
    listOf(
        StatsPeriod.Last4Weeks,
        StatsPeriod.Last6Months,
        StatsPeriod.Year(2025),
        StatsPeriod.AllTime,
    )

private val sampleSnapshot =
    StatsSnapshot(
        period = StatsPeriod.Last4Weeks,
        totalMs = 18_400_000L, // ~5.1 hrs
        offlineMs = 3_600_000L,
        playCount = 142,
        distinctTracks = 98,
        distinctArtists = 45,
        longestStreak = StreakStat(days = 12, startDateIso = "2025-02-01", endDateIso = "2025-02-12"),
        newVsRepeatArtists = NewVsRepeatArtistsStat(newArtists = 15, repeatArtists = 30),
        skipRate = 0.12f,
        timeByMonth =
            listOf(
                TimeBucketStat(bucketKey = "2025-01", totalMs = 3_600_000L * 4, playCount = 30),
                TimeBucketStat(bucketKey = "2025-02", totalMs = 3_600_000L * 8, playCount = 60),
            ),
        timeByWeek = emptyList(),
        timeByDay = emptyList(),
        topTracksByMinutes = emptyList(),
        topTracksByPlays = emptyList(),
        topArtistsByMinutes =
            listOf(
                ArtistStat(artist = "Radiohead", playCount = 45, totalMs = 5_400_000L),
                ArtistStat(artist = "The Beatles", playCount = 32, totalMs = 3_600_000L),
                ArtistStat(artist = "Pink Floyd", playCount = 20, totalMs = 2_800_000L),
                ArtistStat(artist = "Daft Punk", playCount = 18, totalMs = 1_800_000L),
                ArtistStat(artist = "Arctic Monkeys", playCount = 12, totalMs = 1_200_000L),
            ),
        topArtistsByPlays = emptyList(),
        topAlbumsByMinutes = emptyList(),
        topAlbumsByPlays = emptyList(),
        heatmap =
            buildList {
                for (day in 0..6) {
                    for (bucket in 0..11) {
                        val ms = if ((day in 1..5) && (bucket in 6..10)) 900_000L * ((day + bucket) % 4 + 1) else 0L
                        add(
                            HeatmapCell(
                                weekday = day,
                                twoHourBucket = bucket,
                                totalMs = ms,
                                playCount = (ms / 180_000L).toInt(),
                            ),
                        )
                    }
                }
            },
        hourlyDistribution = emptyList(),
        peakHour = 20,
        peakHourShareFraction = 0.28f,
        genres =
            listOf(
                GenreStat(genre = "Alternative Rock", totalMs = 7_200_000L, playCount = 50, shareFraction = 0.45f),
                GenreStat(genre = "Pop", totalMs = 4_800_000L, playCount = 35, shareFraction = 0.30f),
                GenreStat(genre = "Electronic", totalMs = 2_400_000L, playCount = 20, shareFraction = 0.15f),
                GenreStat(genre = "Otros", totalMs = 1_600_000L, playCount = 10, shareFraction = 0.10f, isOther = true),
            ),
        sources = emptyList(),
    )

@Preview(widthDp = 500)
@Composable
private fun PeriodSelectorBarPreview() {
    Surface(color = MeloColors.surface1) {
        Column(modifier = Modifier.padding(16.dp)) {
            PeriodSelectorBar(
                periods = samplePeriods,
                selected = StatsPeriod.Last4Weeks,
                compact = false,
                onSelect = {},
            )
        }
    }
}

@Preview(widthDp = 360)
@Composable
private fun PeriodSelectorBarCompactPreview() {
    Surface(color = MeloColors.surface1) {
        Column(modifier = Modifier.padding(16.dp)) {
            PeriodSelectorBar(
                periods = samplePeriods,
                selected = StatsPeriod.Last4Weeks,
                compact = true,
                onSelect = {},
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Preview(widthDp = 400)
@Composable
private fun WrappedEntryBannerProminentPreview() {
    Surface(color = MeloColors.surface1) {
        Column(modifier = Modifier.padding(16.dp)) {
            WrappedEntryBanner(
                year = 2025,
                prominent = true,
                onOpenWrapped = {},
            )
        }
    }
}

@Preview(widthDp = 400)
@Composable
private fun WrappedEntryBannerCompactPreview() {
    Surface(color = MeloColors.surface1) {
        Column(modifier = Modifier.padding(16.dp)) {
            WrappedEntryBanner(
                year = 2025,
                prominent = false,
                onOpenWrapped = {},
            )
        }
    }
}

@Preview(widthDp = 200)
@Composable
private fun StatsKpiTileHighlightedPreview() {
    Surface(color = MeloColors.surface1) {
        Column(modifier = Modifier.padding(16.dp)) {
            StatsKpiTile(
                label = "Tiempo total",
                targetValue = 18,
                valueFormatter = { "$it h" },
                subtitle = "1 080 min",
                highlightValue = true,
                reduceMotion = true,
            )
        }
    }
}

@Preview(widthDp = 200)
@Composable
private fun StatsKpiTileNormalPreview() {
    Surface(color = MeloColors.surface1) {
        Column(modifier = Modifier.padding(16.dp)) {
            StatsKpiTile(
                label = "Canciones distintas",
                targetValue = 98,
                valueFormatter = ::formatGroupedInt,
                subtitle = "142 reproducciones",
                highlightValue = false,
                reduceMotion = true,
            )
        }
    }
}

@Preview(widthDp = 400)
@Composable
private fun StatsChartCardPreview() {
    Surface(color = MeloColors.surface1) {
        Column(modifier = Modifier.padding(16.dp)) {
            StatsChartCard(
                title = "Tiempo mensual",
                trailingText = "Horas",
                trailingHighlight = false,
                showDataTable = false,
                onToggleDataTable = {},
            ) {
                Text(
                    text = "Contenido de gráfico",
                    style = MeloType.body,
                    color = MeloColors.textSecondary,
                )
            }
        }
    }
}

@Preview(widthDp = 400)
@Composable
private fun StatsLowDataCardPreview() {
    Surface(color = MeloColors.surface1) {
        Column(modifier = Modifier.padding(16.dp)) {
            StatsLowDataCard(
                playCount = 18,
                requiredPlays = 50,
            )
        }
    }
}

@Preview(widthDp = 900, heightDp = 920)
@Composable
private fun StatisticsDashboardDesktopPreview() {
    Surface(color = MeloColors.surface0) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            StatisticsHeader(
                state =
                    StatisticsUiState(
                        selectedPeriod = StatsPeriod.Last4Weeks,
                        availablePeriods = samplePeriods,
                        snapshot = sampleSnapshot,
                        wrappedYear = 2025,
                    ),
                isDesktop = true,
                onBack = {},
                onSelectPeriod = {},
            )
            StatisticsDashboardContent(
                snapshot = sampleSnapshot,
                isDesktop = true,
                reduceMotion = true,
            )
        }
    }
}

@Preview(widthDp = 390, heightDp = 1280)
@Composable
private fun StatisticsDashboardMobilePreview() {
    Surface(color = MeloColors.surface0) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StatisticsHeader(
                state =
                    StatisticsUiState(
                        selectedPeriod = StatsPeriod.Last4Weeks,
                        availablePeriods = samplePeriods,
                        snapshot = sampleSnapshot,
                        wrappedYear = 2025,
                    ),
                isDesktop = false,
                onBack = {},
                onSelectPeriod = {},
            )
            StatisticsDashboardContent(
                snapshot = sampleSnapshot,
                isDesktop = false,
                reduceMotion = true,
            )
        }
    }
}
