@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "MagicNumber",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.stats.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.AlbumStatsDetail
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.stats_chart_empty
import com.github.adriianh.melo.resources.stats_detail_album_coverage
import com.github.adriianh.melo.resources.stats_detail_album_coverage_known
import com.github.adriianh.melo.resources.stats_detail_album_coverage_unknown
import com.github.adriianh.melo.resources.stats_detail_album_hourly
import com.github.adriianh.melo.resources.stats_detail_album_top_tracks
import com.github.adriianh.melo.resources.stats_detail_by_month
import com.github.adriianh.melo.resources.stats_detail_moments_first_played_album
import com.github.adriianh.melo.resources.stats_detail_moments_record_day
import com.github.adriianh.melo.resources.stats_detail_playlist_last_played
import com.github.adriianh.melo.resources.stats_detail_plays
import com.github.adriianh.melo.resources.stats_detail_sources_album
import com.github.adriianh.melo.resources.stats_detail_total_time
import com.github.adriianh.melo.resources.stats_summary_top_artist
import com.github.adriianh.melo.ui.stats.StatsTimeUnit
import com.github.adriianh.melo.ui.stats.charts.HorizontalBarDatum
import com.github.adriianh.melo.ui.stats.charts.HorizontalBars
import com.github.adriianh.melo.ui.stats.charts.buildHorizontalBarsSummary
import com.github.adriianh.melo.ui.stats.charts.statsChartPalette
import com.github.adriianh.melo.ui.stats.formatDurationForUnit
import com.github.adriianh.melo.ui.stats.formatGroupedInt
import com.github.adriianh.melo.util.MeloColors
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AlbumStatsDetailContent(
    detail: AlbumStatsDetail,
    isDesktop: Boolean,
    reduceMotion: Boolean,
    accent: Color,
    onPlayTrack: ((Track) -> Unit)? = null,
    onOpenTrackStats: ((Track) -> Unit)? = null,
) {
    val coverageText =
        if (detail.totalAlbumTracks != null && detail.totalAlbumTracks!! > 0) {
            stringResource(
                Res.string.stats_detail_album_coverage_known,
                detail.listenedTrackCount,
                detail.totalAlbumTracks!!,
            )
        } else {
            stringResource(Res.string.stats_detail_album_coverage_unknown, detail.listenedTrackCount)
        }
    val (lastDay, lastTime) = formatEpochLastPlayed(detail.lastPlayedUtc)
    val hasHourly = detail.hourlyDistribution.any { it.totalMs > 0L }
    val moments =
        buildList {
            if (detail.firstPlayedUtc != null) {
                add(
                    formatEpochDateLong(detail.firstPlayedUtc) to
                        stringResource(Res.string.stats_detail_moments_first_played_album),
                )
            }
            detail.recordDay?.let { rec ->
                add(
                    formatIsoDateLong(rec.localDateIso) to
                        stringResource(Res.string.stats_detail_moments_record_day, rec.playCount),
                )
            }
        }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AlbumKpiGrid(
            detail = detail,
            isDesktop = isDesktop,
            accent = accent,
            coverageText = coverageText,
            lastDay = lastDay,
            lastTime = lastTime,
        )

        if (isDesktop) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1.15f),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    DetailMonthlyBarCard(
                        title = stringResource(Res.string.stats_detail_by_month),
                        period = detail.period,
                        timeByMonth = detail.timeByMonth,
                        accent = accent,
                        reduceMotion = reduceMotion,
                    )
                    if (detail.topTracks.isNotEmpty()) {
                        AlbumTopTracksCard(
                            detail = detail,
                            accent = accent,
                            reduceMotion = reduceMotion,
                            onPlayTrack = onPlayTrack,
                            onOpenTrackStats = onOpenTrackStats,
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(0.85f),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (hasHourly) {
                        DetailHourlyBarCard(
                            title = stringResource(Res.string.stats_detail_album_hourly),
                            hourly = detail.hourlyDistribution,
                            accent = accent,
                            reduceMotion = reduceMotion,
                        )
                    }
                    PlaybackSourcesCard(
                        title = stringResource(Res.string.stats_detail_sources_album),
                        sources = detail.sources,
                        accent = accent,
                    )
                    CompletionRateCard(
                        completionRate = detail.completionRate,
                        accent = accent,
                    )
                    DetailMomentsCard(
                        moments = moments,
                        accent = accent,
                    )
                }
            }
        } else {
            DetailMonthlyBarCard(
                title = stringResource(Res.string.stats_detail_by_month),
                period = detail.period,
                timeByMonth = detail.timeByMonth,
                accent = accent,
                reduceMotion = reduceMotion,
            )
            if (hasHourly) {
                DetailHourlyBarCard(
                    title = stringResource(Res.string.stats_detail_album_hourly),
                    hourly = detail.hourlyDistribution,
                    accent = accent,
                    reduceMotion = reduceMotion,
                )
            }
            if (detail.topTracks.isNotEmpty()) {
                AlbumTopTracksCard(
                    detail = detail,
                    accent = accent,
                    reduceMotion = reduceMotion,
                    onPlayTrack = onPlayTrack,
                    onOpenTrackStats = onOpenTrackStats,
                )
            }
            PlaybackSourcesCard(
                title = stringResource(Res.string.stats_detail_sources_album),
                sources = detail.sources,
                accent = accent,
            )
            CompletionRateCard(
                completionRate = detail.completionRate,
                accent = accent,
            )
            DetailMomentsCard(
                moments = moments,
                accent = accent,
            )
        }
    }
}

@Composable
private fun AlbumKpiGrid(
    detail: AlbumStatsDetail,
    isDesktop: Boolean,
    accent: Color,
    coverageText: String,
    lastDay: String,
    lastTime: String,
) {
    if (isDesktop) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DetailKpiTile(
                label = stringResource(Res.string.stats_detail_plays),
                value = formatGroupedInt(detail.playCount),
                subtitle = "",
                accent = accent,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            DetailKpiTile(
                label = stringResource(Res.string.stats_detail_total_time),
                value = formatDurationForUnit(detail.totalMs, StatsTimeUnit.AUTO),
                subtitle = "",
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            DetailKpiTile(
                label = stringResource(Res.string.stats_detail_album_coverage),
                value = detail.listenedTrackCount.toString(),
                subtitle = coverageText,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            DetailKpiTile(
                label = stringResource(Res.string.stats_detail_playlist_last_played),
                value = lastDay,
                subtitle = lastTime,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DetailKpiTile(
                label = stringResource(Res.string.stats_detail_plays),
                value = formatGroupedInt(detail.playCount),
                subtitle = "",
                accent = accent,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            DetailKpiTile(
                label = stringResource(Res.string.stats_detail_total_time),
                value = formatDurationForUnit(detail.totalMs, StatsTimeUnit.AUTO),
                subtitle = "",
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DetailKpiTile(
                label = stringResource(Res.string.stats_detail_album_coverage),
                value = detail.listenedTrackCount.toString(),
                subtitle = coverageText,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            DetailKpiTile(
                label = stringResource(Res.string.stats_detail_playlist_last_played),
                value = lastDay,
                subtitle = lastTime,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun AlbumTopTracksCard(
    detail: AlbumStatsDetail,
    accent: Color,
    reduceMotion: Boolean,
    onPlayTrack: ((Track) -> Unit)?,
    onOpenTrackStats: ((Track) -> Unit)?,
) {
    var showTable by remember { mutableStateOf(false) }
    val palette = remember(accent) { statsChartPalette(accent) }
    val emptyText = stringResource(Res.string.stats_chart_empty)
    val topTemplate = stringResource(Res.string.stats_summary_top_artist, "__T__", "__V__", 0)

    val topTracks = remember(detail.topTracks) { detail.topTracks.take(10) }
    val items =
        remember(topTracks, palette) {
            val maxMs = topTracks.maxOfOrNull { it.totalMs }?.coerceAtLeast(1L) ?: 1L
            topTracks.mapIndexed { index, stat ->
                HorizontalBarDatum(
                    rank = index + 1,
                    title = stat.track.title,
                    valueLabel = formatDurationForUnit(stat.totalMs, StatsTimeUnit.AUTO),
                    fraction = stat.totalMs.toFloat() / maxMs.toFloat(),
                    artworkUrl = stat.track.artworkUrl,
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

    DetailChartCard(
        title = stringResource(Res.string.stats_detail_album_top_tracks),
        accent = accent,
        showDataTable = showTable,
        onToggleDataTable = { showTable = !showTable },
    ) {
        if (showTable) {
            HorizontalBars(
                items = items,
                barTrackColor = MeloColors.surface2,
                barFillColor = accent,
                titleColor = MeloColors.textPrimary,
                valueColor = MeloColors.textSecondary,
                summaryDescription = summary,
                showRank = true,
                reduceMotion = reduceMotion,
                showDataTableFallback = true,
            )
        } else {
            DetailTopTracksList(
                tracks = topTracks,
                accent = accent,
                onPlayTrack = onPlayTrack,
                onOpenTrackStats = onOpenTrackStats,
            )
        }
    }
}
