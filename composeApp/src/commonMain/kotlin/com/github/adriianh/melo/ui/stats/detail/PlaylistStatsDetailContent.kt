@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "MagicNumber",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.stats.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.NeverListenedTrackStat
import com.github.adriianh.core.domain.model.PlaylistStatsDetail
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.stats_chart_empty
import com.github.adriianh.melo.resources.stats_detail_action_open_playlist
import com.github.adriianh.melo.resources.stats_detail_artist_distinct_tracks
import com.github.adriianh.melo.resources.stats_detail_artist_time_share
import com.github.adriianh.melo.resources.stats_detail_playlist_added_in
import com.github.adriianh.melo.resources.stats_detail_playlist_coverage_title
import com.github.adriianh.melo.resources.stats_detail_playlist_deleted_banner
import com.github.adriianh.melo.resources.stats_detail_playlist_distinct_of
import com.github.adriianh.melo.resources.stats_detail_playlist_empty_body
import com.github.adriianh.melo.resources.stats_detail_playlist_empty_title
import com.github.adriianh.melo.resources.stats_detail_playlist_from_here
import com.github.adriianh.melo.resources.stats_detail_playlist_last_played
import com.github.adriianh.melo.resources.stats_detail_playlist_listened_count
import com.github.adriianh.melo.resources.stats_detail_playlist_never_count
import com.github.adriianh.melo.resources.stats_detail_playlist_never_title
import com.github.adriianh.melo.resources.stats_detail_playlist_peak_one_day
import com.github.adriianh.melo.resources.stats_detail_playlist_peak_two_days
import com.github.adriianh.melo.resources.stats_detail_playlist_plays_started
import com.github.adriianh.melo.resources.stats_detail_playlist_review_remove
import com.github.adriianh.melo.resources.stats_detail_playlist_see_all
import com.github.adriianh.melo.resources.stats_detail_playlist_see_less
import com.github.adriianh.melo.resources.stats_detail_playlist_skipped_ratio
import com.github.adriianh.melo.resources.stats_detail_playlist_top_tracks
import com.github.adriianh.melo.resources.stats_detail_playlist_zero_plays
import com.github.adriianh.melo.resources.stats_detail_weekday_friday
import com.github.adriianh.melo.resources.stats_detail_weekday_monday
import com.github.adriianh.melo.resources.stats_detail_weekday_saturday
import com.github.adriianh.melo.resources.stats_detail_weekday_sunday
import com.github.adriianh.melo.resources.stats_detail_weekday_thursday
import com.github.adriianh.melo.resources.stats_detail_weekday_tuesday
import com.github.adriianh.melo.resources.stats_detail_weekday_wednesday
import com.github.adriianh.melo.resources.stats_kpi_time
import com.github.adriianh.melo.resources.stats_summary_top_artist
import com.github.adriianh.melo.ui.stats.StatsTimeUnit
import com.github.adriianh.melo.ui.stats.charts.DonutChart
import com.github.adriianh.melo.ui.stats.charts.DonutSlice
import com.github.adriianh.melo.ui.stats.charts.HorizontalBarDatum
import com.github.adriianh.melo.ui.stats.charts.HorizontalBars
import com.github.adriianh.melo.ui.stats.charts.buildDonutChartSummary
import com.github.adriianh.melo.ui.stats.charts.buildHorizontalBarsSummary
import com.github.adriianh.melo.ui.stats.charts.statsChartPalette
import com.github.adriianh.melo.ui.stats.formatDurationForUnit
import com.github.adriianh.melo.ui.stats.formatGroupedInt
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val NEVER_LISTENED_PREVIEW_LIMIT = 5
private const val NEVER_LISTENED_MIN_COVERAGE = 0.35f
private val NeverListenedCoral = Color(0xFFF87171)

@Composable
internal fun PlaylistStatsDetailContent(
    detail: PlaylistStatsDetail,
    isDesktop: Boolean,
    reduceMotion: Boolean,
    accent: Color,
    onPlayTrack: ((Track) -> Unit)? = null,
    onOpenTrackStats: ((Track) -> Unit)? = null,
    onOpenPlaylist: ((playlistId: String, title: String, artworkUrl: String?) -> Unit)? = null,
    onReviewNeverListened: (
        (playlistId: String, title: String, artworkUrl: String?, trackIds: Set<String>) -> Unit
    )? = null,
) {
    val sharePct = (detail.shareOfTotalTime * 100f).roundToInt().coerceIn(0, 100)
    val shareSubtitle = stringResource(Res.string.stats_detail_artist_time_share, sharePct)
    val distinctSubtitle =
        if (detail.totalPlaylistTracks > 0) {
            stringResource(Res.string.stats_detail_playlist_distinct_of, detail.totalPlaylistTracks)
        } else {
            ""
        }
    val (lastPlayedDay, lastPlayedTime) = formatEpochLastPlayed(detail.lastPlayedUtc)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (detail.isDeleted) {
            PlaylistDeletedBanner()
        }

        if (detail.playCount == 0) {
            PlaylistEmptyStatsCard(
                accent = accent,
                canOpenPlaylist = !detail.isDeleted && onOpenPlaylist != null,
                onOpenPlaylist = {
                    onOpenPlaylist?.invoke(detail.playlistId, detail.playlistName.orEmpty(), detail.artworkUrl)
                },
            )
            return
        }

        PlaylistKpiGrid(
            detail = detail,
            isDesktop = isDesktop,
            accent = accent,
            shareSubtitle = shareSubtitle,
            distinctSubtitle = distinctSubtitle,
            lastPlayedDay = lastPlayedDay,
            lastPlayedTime = lastPlayedTime,
        )

        PlaylistMainSections(
            detail = detail,
            isDesktop = isDesktop,
            reduceMotion = reduceMotion,
            accent = accent,
            onPlayTrack = onPlayTrack,
            onOpenTrackStats = onOpenTrackStats,
            onReviewNeverListened = onReviewNeverListened,
        )
    }
}

@Composable
private fun PlaylistMainSections(
    detail: PlaylistStatsDetail,
    isDesktop: Boolean,
    reduceMotion: Boolean,
    accent: Color,
    onPlayTrack: ((Track) -> Unit)?,
    onOpenTrackStats: ((Track) -> Unit)?,
    onReviewNeverListened: (
        (playlistId: String, title: String, artworkUrl: String?, trackIds: Set<String>) -> Unit
    )?,
) {
    val hasTopTracks = detail.topTracks.isNotEmpty()
    val hasCoverage = detail.totalPlaylistTracks > 0
    val hasNeverListened =
        detail.neverListenedTracks.isNotEmpty() && detail.coverageFraction >= NEVER_LISTENED_MIN_COVERAGE
    val hasRightColumn = hasCoverage || hasNeverListened

    if (isDesktop && hasTopTracks && hasRightColumn) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(modifier = Modifier.weight(1.15f)) {
                PlaylistTopTracksCard(
                    detail = detail,
                    accent = accent,
                    reduceMotion = reduceMotion,
                    onPlayTrack = onPlayTrack,
                    onOpenTrackStats = onOpenTrackStats,
                )
            }
            Column(
                modifier = Modifier.weight(0.85f),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (hasCoverage) {
                    PlaylistCoverageCard(
                        detail = detail,
                        accent = accent,
                        reduceMotion = reduceMotion,
                    )
                }
                if (hasNeverListened) {
                    PlaylistNeverListenedCard(
                        detail = detail,
                        accent = accent,
                        onReviewNeverListened = onReviewNeverListened,
                    )
                }
            }
        }
    } else {
        if (hasTopTracks) {
            PlaylistTopTracksCard(
                detail = detail,
                accent = accent,
                reduceMotion = reduceMotion,
                onPlayTrack = onPlayTrack,
                onOpenTrackStats = onOpenTrackStats,
            )
        }
        if (hasCoverage) {
            PlaylistCoverageCard(
                detail = detail,
                accent = accent,
                reduceMotion = reduceMotion,
            )
        }
        if (hasNeverListened) {
            PlaylistNeverListenedCard(
                detail = detail,
                accent = accent,
                onReviewNeverListened = onReviewNeverListened,
            )
        }
    }
}

@Composable
private fun PlaylistEmptyStatsCard(
    accent: Color,
    canOpenPlaylist: Boolean,
    onOpenPlaylist: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(detailCardContainerColor())
                .border(1.dp, MeloColors.glassBorder, RoundedCornerShape(16.dp))
                .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(26.dp),
            )
        }
        Text(
            text = stringResource(Res.string.stats_detail_playlist_empty_title),
            style = MeloType.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MeloColors.textPrimary,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(Res.string.stats_detail_playlist_empty_body),
            style = MeloType.body,
            color = MeloColors.textSecondary,
            textAlign = TextAlign.Center,
        )
        if (canOpenPlaylist) {
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onOpenPlaylist,
                shape = CircleShape,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = detailPrimaryButtonContentColor(accent),
                    ),
                modifier = Modifier.defaultMinSize(minHeight = 46.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(Res.string.stats_detail_action_open_playlist),
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun PlaylistDeletedBanner() {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(NeverListenedCoral.copy(alpha = 0.14f))
                .border(1.dp, NeverListenedCoral.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Default.WarningAmber,
            contentDescription = null,
            tint = NeverListenedCoral,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = stringResource(Res.string.stats_detail_playlist_deleted_banner),
            style = MeloType.labelSmall,
            color = MeloColors.textPrimary,
        )
    }
}

@Composable
private fun PlaylistKpiGrid(
    detail: PlaylistStatsDetail,
    isDesktop: Boolean,
    accent: Color,
    shareSubtitle: String,
    distinctSubtitle: String,
    lastPlayedDay: String,
    lastPlayedTime: String,
) {
    if (isDesktop) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DetailKpiTile(
                label = stringResource(Res.string.stats_detail_playlist_plays_started),
                value = formatGroupedInt(detail.playCount),
                subtitle = stringResource(Res.string.stats_detail_playlist_from_here),
                accent = accent,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            DetailKpiTile(
                label = stringResource(Res.string.stats_kpi_time),
                value = formatDurationForUnit(detail.totalMs, StatsTimeUnit.AUTO),
                subtitle = shareSubtitle,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            DetailKpiTile(
                label = stringResource(Res.string.stats_detail_artist_distinct_tracks),
                value = detail.distinctTracksPlayed.toString(),
                subtitle = distinctSubtitle,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            DetailKpiTile(
                label = stringResource(Res.string.stats_detail_playlist_last_played),
                value = lastPlayedDay,
                subtitle = lastPlayedTime,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DetailKpiTile(
                label = stringResource(Res.string.stats_detail_playlist_plays_started),
                value = formatGroupedInt(detail.playCount),
                subtitle = stringResource(Res.string.stats_detail_playlist_from_here),
                accent = accent,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            DetailKpiTile(
                label = stringResource(Res.string.stats_kpi_time),
                value = formatDurationForUnit(detail.totalMs, StatsTimeUnit.AUTO),
                subtitle = shareSubtitle,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DetailKpiTile(
                label = stringResource(Res.string.stats_detail_artist_distinct_tracks),
                value = detail.distinctTracksPlayed.toString(),
                subtitle = distinctSubtitle,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            DetailKpiTile(
                label = stringResource(Res.string.stats_detail_playlist_last_played),
                value = lastPlayedDay,
                subtitle = lastPlayedTime,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun PlaylistTopTracksCard(
    detail: PlaylistStatsDetail,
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
        title = stringResource(Res.string.stats_detail_playlist_top_tracks),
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

@Composable
private fun PlaylistCoverageCard(
    detail: PlaylistStatsDetail,
    accent: Color,
    reduceMotion: Boolean,
) {
    var showTable by remember { mutableStateOf(false) }
    val coveragePct = (detail.coverageFraction * 100f).roundToInt().coerceIn(0, 100)
    val listenedCount = detail.distinctTracksPlayed.coerceAtLeast(0)
    val neverCount = (detail.totalPlaylistTracks - listenedCount).coerceAtLeast(0)
    val listenedFraction = detail.coverageFraction.coerceIn(0f, 1f)
    val neverFraction = (1f - listenedFraction).coerceIn(0f, 1f)

    val listenedLabel = stringResource(Res.string.stats_detail_playlist_listened_count, listenedCount)
    val neverLabel = stringResource(Res.string.stats_detail_playlist_never_count, neverCount)
    val emptyText = stringResource(Res.string.stats_chart_empty)
    val topTemplate = stringResource(Res.string.stats_summary_top_artist, "__T__", "__V__", 0)

    val trackColor = MeloColors.surface2
    val slices =
        remember(listenedFraction, neverFraction, listenedLabel, neverLabel, coveragePct, accent, trackColor) {
            listOf(
                DonutSlice(
                    label = listenedLabel,
                    valueLabel = "$coveragePct %",
                    fraction = listenedFraction,
                    color = accent,
                ),
                DonutSlice(
                    label = neverLabel,
                    valueLabel = "${100 - coveragePct} %",
                    fraction = neverFraction,
                    color = trackColor,
                ),
            )
        }
    val summary =
        remember(slices, emptyText, topTemplate) {
            buildDonutChartSummary(slices, emptyText) { label, value, count ->
                topTemplate.replace("__T__", label).replace("__V__", value).replace("0", count.toString())
            }
        }
    val peakWeekdaysText = formatPeakWeekdaysInsight(detail.peakWeekdays)

    DetailChartCard(
        title = stringResource(Res.string.stats_detail_playlist_coverage_title),
        accent = accent,
        showDataTable = showTable,
        onToggleDataTable = { showTable = !showTable },
    ) {
        if (showTable) {
            DonutChart(
                slices = slices,
                centerTitle = "$coveragePct %",
                centerSubtitle = "",
                labelColor = MeloColors.textPrimary,
                secondaryLabelColor = MeloColors.textSecondary,
                summaryDescription = summary,
                ringSize = 116.dp,
                strokeWidth = 18.dp,
                horizontalLayout = true,
                reduceMotion = reduceMotion,
                showDataTableFallback = true,
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Box(
                    modifier = Modifier.size(116.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.size(116.dp)) {
                        val strokePx = 18.dp.toPx()
                        val inset = strokePx / 2f
                        val arcSize = Size(size.width - strokePx, size.height - strokePx)
                        val topLeft = Offset(inset, inset)
                        val stroke = Stroke(width = strokePx, cap = StrokeCap.Butt)
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = stroke,
                        )
                        if (listenedFraction > 0f) {
                            drawArc(
                                color = accent,
                                startAngle = -90f,
                                sweepAngle = listenedFraction * 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = stroke,
                            )
                        }
                    }
                    Text(
                        text = "$coveragePct %",
                        style = MeloType.titleMedium.copy(fontSize = 20.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = MeloColors.textPrimary,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = listenedLabel,
                        style = MeloType.body,
                        fontWeight = FontWeight.Bold,
                        color = MeloColors.textPrimary,
                    )
                    if (neverCount > 0) {
                        Text(
                            text = neverLabel,
                            style = MeloType.body,
                            fontWeight = FontWeight.Medium,
                            color = NeverListenedCoral,
                        )
                    }
                    if (peakWeekdaysText != null) {
                        Text(
                            text = peakWeekdaysText,
                            style = MeloType.labelSmall,
                            color = MeloColors.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistNeverListenedCard(
    detail: PlaylistStatsDetail,
    accent: Color,
    onReviewNeverListened: (
        (playlistId: String, title: String, artworkUrl: String?, trackIds: Set<String>) -> Unit
    )?,
) {
    var expanded by remember(detail.playlistId) { mutableStateOf(false) }
    val allNever = detail.neverListenedTracks
    val visibleTracks =
        remember(allNever, expanded) {
            if (expanded) allNever else allNever.take(NEVER_LISTENED_PREVIEW_LIMIT)
        }
    val palette = remember(accent) { statsChartPalette(accent) }
    val canReviewAndRemove = !detail.isDeleted && detail.isLocalEditable && onReviewNeverListened != null

    val cardBackground =
        Brush.verticalGradient(
            listOf(
                NeverListenedCoral.copy(alpha = 0.10f),
                detailCardContainerColor(),
            ),
        )

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(cardBackground)
                .border(1.dp, NeverListenedCoral.copy(alpha = 0.24f), RoundedCornerShape(16.dp))
                .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.stats_detail_playlist_never_title),
                style = MeloType.titleSmall,
                color = MeloColors.textPrimary,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = allNever.size.toString(),
                style = MeloType.labelMedium,
                color = NeverListenedCoral,
                fontWeight = FontWeight.Bold,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            visibleTracks.forEachIndexed { index, item ->
                NeverListenedRow(
                    item = item,
                    fallbackColor = palette[index % palette.size],
                )
            }
        }

        if (canReviewAndRemove || allNever.size > NEVER_LISTENED_PREVIEW_LIMIT) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (canReviewAndRemove) {
                    Button(
                        onClick = {
                            onReviewNeverListened(
                                detail.playlistId,
                                detail.playlistName.orEmpty(),
                                detail.artworkUrl,
                                allNever.map { it.track.id }.toSet(),
                            )
                        },
                        shape = CircleShape,
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = detailPrimaryButtonContentColor(accent),
                            ),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.stats_detail_playlist_review_remove),
                            style = MeloType.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                if (allNever.size > NEVER_LISTENED_PREVIEW_LIMIT) {
                    OutlinedButton(
                        onClick = { expanded = !expanded },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MeloColors.glassBorder),
                        modifier = Modifier.defaultMinSize(minHeight = 44.dp),
                    ) {
                        Text(
                            text =
                                if (expanded) {
                                    stringResource(Res.string.stats_detail_playlist_see_less)
                                } else {
                                    stringResource(Res.string.stats_detail_playlist_see_all, allNever.size)
                                },
                            style = MeloType.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MeloColors.textPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NeverListenedRow(
    item: NeverListenedTrackStat,
    fallbackColor: Color,
) {
    val addedMonth = formatEpochMonthName(item.addedAtUtc)
    val addedPrefix = addedMonth?.let { stringResource(Res.string.stats_detail_playlist_added_in, it) }
    val statusPart =
        if (item.skipCount > 0 && item.totalAttempts > 0) {
            stringResource(Res.string.stats_detail_playlist_skipped_ratio, item.skipCount, item.totalAttempts)
        } else {
            stringResource(Res.string.stats_detail_playlist_zero_plays)
        }
    val subtitle = listOfNotNull(addedPrefix, statusPart).joinToString(" · ")

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(fallbackColor.copy(alpha = 0.25f)),
            contentAlignment = Alignment.Center,
        ) {
            if (!item.track.artworkUrl.isNullOrBlank()) {
                MeloAsyncImage(
                    url = item.track.artworkUrl,
                    contentDescription = item.track.title,
                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.track.title,
                style = MeloType.body,
                fontWeight = FontWeight.Medium,
                color = MeloColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MeloType.labelSmall,
                color = MeloColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun formatPeakWeekdaysInsight(peakWeekdays: List<Int>): String? {
    val names =
        buildList {
            for (day in peakWeekdays) {
                weekdayName(day)?.let { name ->
                    if (name !in this) add(name)
                }
            }
        }
    return when (names.size) {
        0 -> null
        1 -> stringResource(Res.string.stats_detail_playlist_peak_one_day, names[0])
        else -> stringResource(Res.string.stats_detail_playlist_peak_two_days, names[0], names[1])
    }
}

@Composable
private fun weekdayName(sqliteWeekday: Int): String? =
    when (sqliteWeekday) {
        0 -> stringResource(Res.string.stats_detail_weekday_sunday)
        1 -> stringResource(Res.string.stats_detail_weekday_monday)
        2 -> stringResource(Res.string.stats_detail_weekday_tuesday)
        3 -> stringResource(Res.string.stats_detail_weekday_wednesday)
        4 -> stringResource(Res.string.stats_detail_weekday_thursday)
        5 -> stringResource(Res.string.stats_detail_weekday_friday)
        6 -> stringResource(Res.string.stats_detail_weekday_saturday)
        else -> null
    }
