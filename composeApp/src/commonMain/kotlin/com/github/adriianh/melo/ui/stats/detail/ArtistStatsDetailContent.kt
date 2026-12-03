@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "MagicNumber",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.stats.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.ArtistAlbumStat
import com.github.adriianh.core.domain.model.ArtistStatsDetail
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.stats_chart_empty
import com.github.adriianh.melo.resources.stats_detail_artist_albums
import com.github.adriianh.melo.resources.stats_detail_artist_distinct_tracks
import com.github.adriianh.melo.resources.stats_detail_artist_first_song_prefix
import com.github.adriianh.melo.resources.stats_detail_artist_hourly
import com.github.adriianh.melo.resources.stats_detail_artist_library_subtitle
import com.github.adriianh.melo.resources.stats_detail_artist_moments
import com.github.adriianh.melo.resources.stats_detail_artist_monthly
import com.github.adriianh.melo.resources.stats_detail_artist_record_day_body
import com.github.adriianh.melo.resources.stats_detail_artist_time_share
import com.github.adriianh.melo.resources.stats_detail_artist_top_songs
import com.github.adriianh.melo.resources.stats_detail_plays
import com.github.adriianh.melo.resources.stats_kpi_streak_days
import com.github.adriianh.melo.resources.stats_kpi_streak_short
import com.github.adriianh.melo.resources.stats_kpi_time
import com.github.adriianh.melo.resources.stats_summary_top_artist
import com.github.adriianh.melo.ui.stats.StatsTimeUnit
import com.github.adriianh.melo.ui.stats.charts.HorizontalBarDatum
import com.github.adriianh.melo.ui.stats.charts.HorizontalBars
import com.github.adriianh.melo.ui.stats.charts.buildHorizontalBarsSummary
import com.github.adriianh.melo.ui.stats.charts.statsChartPalette
import com.github.adriianh.melo.ui.stats.formatDurationForUnit
import com.github.adriianh.melo.ui.stats.formatGroupedInt
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@Composable
internal fun ArtistStatsDetailContent(
    detail: ArtistStatsDetail,
    isDesktop: Boolean,
    reduceMotion: Boolean,
    accent: Color,
    onPlayTrack: ((Track) -> Unit)? = null,
    onOpenTrackStats: ((Track) -> Unit)? = null,
    onOpenAlbumStats: ((ArtistAlbumStat) -> Unit)? = null,
) {
    val sharePct = (detail.shareOfTotalTime * 100f).roundToInt().coerceIn(0, 100)
    val shareSubtitle = stringResource(Res.string.stats_detail_artist_time_share, sharePct)
    val distinctSubtitle =
        if (detail.libraryTrackCount > 0) {
            stringResource(Res.string.stats_detail_artist_library_subtitle, detail.libraryTrackCount)
        } else {
            ""
        }
    val streakValue = stringResource(Res.string.stats_kpi_streak_days, detail.longestStreak.days)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (isDesktop) {
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DetailKpiTile(
                    label = stringResource(Res.string.stats_kpi_time),
                    value = formatDurationForUnit(detail.totalMs, StatsTimeUnit.AUTO),
                    subtitle = shareSubtitle,
                    accent = accent,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                DetailKpiTile(
                    label = stringResource(Res.string.stats_detail_plays),
                    value = formatGroupedInt(detail.playCount),
                    subtitle = "",
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                DetailKpiTile(
                    label = stringResource(Res.string.stats_detail_artist_distinct_tracks),
                    value = formatGroupedInt(detail.distinctTracksPlayed),
                    subtitle = distinctSubtitle,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                DetailKpiTile(
                    label = stringResource(Res.string.stats_kpi_streak_short),
                    value = streakValue,
                    subtitle = "",
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1.1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    DetailMonthlyBarCard(
                        title = stringResource(Res.string.stats_detail_artist_monthly),
                        period = detail.period,
                        timeByMonth = detail.timeByMonth,
                        accent = accent,
                        reduceMotion = reduceMotion,
                    )
                    ArtistTopSongsCard(
                        detail = detail,
                        accent = accent,
                        reduceMotion = reduceMotion,
                        onPlayTrack = onPlayTrack,
                        onOpenTrackStats = onOpenTrackStats,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    DetailHourlyBarCard(
                        title = stringResource(Res.string.stats_detail_artist_hourly),
                        hourly = detail.hourlyDistribution,
                        accent = accent,
                        reduceMotion = reduceMotion,
                        chartHeight = 96.dp,
                    )
                    if (detail.topAlbums.isNotEmpty()) {
                        ArtistTopAlbumsCard(
                            detail = detail,
                            accent = accent,
                            reduceMotion = reduceMotion,
                            onOpenAlbumStats = onOpenAlbumStats,
                        )
                    }
                    ArtistMomentsCard(detail = detail, accent = accent)
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DetailKpiTile(
                    label = stringResource(Res.string.stats_kpi_time),
                    value = formatDurationForUnit(detail.totalMs, StatsTimeUnit.AUTO),
                    subtitle = shareSubtitle,
                    accent = accent,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                DetailKpiTile(
                    label = stringResource(Res.string.stats_detail_plays),
                    value = formatGroupedInt(detail.playCount),
                    subtitle = "",
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DetailKpiTile(
                    label = stringResource(Res.string.stats_detail_artist_distinct_tracks),
                    value = formatGroupedInt(detail.distinctTracksPlayed),
                    subtitle = distinctSubtitle,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                DetailKpiTile(
                    label = stringResource(Res.string.stats_kpi_streak_short),
                    value = streakValue,
                    subtitle = "",
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
            DetailMonthlyBarCard(
                title = stringResource(Res.string.stats_detail_artist_monthly),
                period = detail.period,
                timeByMonth = detail.timeByMonth,
                accent = accent,
                reduceMotion = reduceMotion,
            )
            DetailHourlyBarCard(
                title = stringResource(Res.string.stats_detail_artist_hourly),
                hourly = detail.hourlyDistribution,
                accent = accent,
                reduceMotion = reduceMotion,
                chartHeight = 96.dp,
            )
            ArtistTopSongsCard(
                detail = detail,
                accent = accent,
                reduceMotion = reduceMotion,
                onPlayTrack = onPlayTrack,
                onOpenTrackStats = onOpenTrackStats,
            )
            if (detail.topAlbums.isNotEmpty()) {
                ArtistTopAlbumsCard(
                    detail = detail,
                    accent = accent,
                    reduceMotion = reduceMotion,
                    onOpenAlbumStats = onOpenAlbumStats,
                )
            }
            ArtistMomentsCard(detail = detail, accent = accent)
        }
    }
}

@Composable
private fun ArtistTopSongsCard(
    modifier: Modifier = Modifier,
    detail: ArtistStatsDetail,
    accent: Color,
    reduceMotion: Boolean,
    onPlayTrack: ((Track) -> Unit)? = null,
    onOpenTrackStats: ((Track) -> Unit)? = null,
) {
    var showTable by remember { mutableStateOf(false) }
    val palette = remember(accent) { statsChartPalette(accent) }
    val emptyText = stringResource(Res.string.stats_chart_empty)
    val topTemplate = stringResource(Res.string.stats_summary_top_artist, "__T__", "__V__", 0)
    val topFive = remember(detail.topTracks) { detail.topTracks.take(5) }

    val items =
        remember(topFive, palette) {
            val maxMs = topFive.maxOfOrNull { it.totalMs }?.coerceAtLeast(1L) ?: 1L
            topFive.mapIndexed { index, stat ->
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
        title = stringResource(Res.string.stats_detail_artist_top_songs),
        accent = accent,
        showDataTable = showTable,
        onToggleDataTable = { showTable = !showTable },
        modifier = modifier,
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
                tracks = topFive,
                accent = accent,
                onPlayTrack = onPlayTrack,
                onOpenTrackStats = onOpenTrackStats,
            )
        }
    }
}

@Composable
private fun ArtistTopAlbumsCard(
    modifier: Modifier = Modifier,
    detail: ArtistStatsDetail,
    accent: Color,
    reduceMotion: Boolean,
    onOpenAlbumStats: ((ArtistAlbumStat) -> Unit)? = null,
) {
    var showTable by remember { mutableStateOf(false) }
    val palette = remember(accent) { statsChartPalette(accent) }
    val emptyText = stringResource(Res.string.stats_chart_empty)
    val topTemplate = stringResource(Res.string.stats_summary_top_artist, "__T__", "__V__", 0)
    val topFive = remember(detail.topAlbums) { detail.topAlbums.take(5) }

    val items =
        remember(topFive, palette) {
            val maxMs = topFive.maxOfOrNull { it.totalMs }?.coerceAtLeast(1L) ?: 1L
            topFive.mapIndexed { index, album ->
                HorizontalBarDatum(
                    rank = index + 1,
                    title = album.title,
                    valueLabel = formatDurationForUnit(album.totalMs, StatsTimeUnit.AUTO),
                    fraction = album.totalMs.toFloat() / maxMs.toFloat(),
                    artworkUrl = album.artworkUrl,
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
        title = stringResource(Res.string.stats_detail_artist_albums),
        accent = accent,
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
            showRank = false,
            artworkShape = RoundedCornerShape(8.dp),
            onItemClick =
                onOpenAlbumStats?.let { handler ->
                    { index -> topFive.getOrNull(index)?.let(handler) }
                },
            reduceMotion = reduceMotion,
            showDataTableFallback = showTable,
        )
    }
}

@Composable
private fun ArtistMomentsCard(
    detail: ArtistStatsDetail,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val firstDate = formatEpochDateLong(detail.discoveryDateUtc)
    val firstSong = detail.firstTrackTitle
    val recordDay = detail.recordDay
    if (firstSong.isNullOrBlank() && recordDay == null) return

    val firstSongPrefix = stringResource(Res.string.stats_detail_artist_first_song_prefix)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(Res.string.stats_detail_artist_moments),
                style = MeloType.titleMedium.copy(fontSize = 18.sp),
                fontWeight = FontWeight.Bold,
                color = accent,
            )
            if (!firstSong.isNullOrBlank()) {
                val firstLine =
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MeloColors.textPrimary)) {
                            append("$firstDate: ")
                        }
                        withStyle(SpanStyle(color = MeloColors.textSecondary)) {
                            append(firstSongPrefix)
                        }
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = MeloColors.textPrimary)) {
                            append(firstSong)
                        }
                        withStyle(SpanStyle(color = MeloColors.textSecondary)) {
                            append(".")
                        }
                    }
                Text(
                    text = firstLine,
                    style = MeloType.body,
                )
            }
            if (recordDay != null) {
                val recordDate = formatIsoDateLong(recordDay.localDateIso)
                val recordBody =
                    stringResource(
                        Res.string.stats_detail_artist_record_day_body,
                        formatDurationForUnit(recordDay.totalMs, StatsTimeUnit.AUTO),
                    )
                val recordLine =
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MeloColors.textPrimary)) {
                            append("$recordDate: ")
                        }
                        withStyle(SpanStyle(color = MeloColors.textSecondary)) {
                            append(recordBody)
                        }
                    }
                Text(
                    text = recordLine,
                    style = MeloType.body,
                )
            }
        }
    }
}
