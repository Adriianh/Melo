@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "MagicNumber",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.stats.rankings

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.AlbumStatsDetail
import com.github.adriianh.core.domain.model.ArtistStatsDetail
import com.github.adriianh.core.domain.model.PlaylistStatsDetail
import com.github.adriianh.core.domain.model.RankingEntry
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.SongStatsDetail
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_close_panel
import com.github.adriianh.melo.resources.rankings_rank_badge
import com.github.adriianh.melo.resources.rankings_select_item_hint
import com.github.adriianh.melo.resources.rankings_view_full_sheet
import com.github.adriianh.melo.resources.share_action_share
import com.github.adriianh.melo.resources.stats_detail_album_coverage
import com.github.adriianh.melo.resources.stats_detail_artist_distinct_tracks
import com.github.adriianh.melo.resources.stats_detail_by_month
import com.github.adriianh.melo.resources.stats_detail_completion_rate
import com.github.adriianh.melo.resources.stats_detail_completion_times
import com.github.adriianh.melo.resources.stats_detail_first_time
import com.github.adriianh.melo.resources.stats_detail_playlist_last_played
import com.github.adriianh.melo.resources.stats_detail_plays
import com.github.adriianh.melo.resources.stats_detail_record_day
import com.github.adriianh.melo.resources.stats_detail_record_day_plays
import com.github.adriianh.melo.resources.stats_detail_total_time
import com.github.adriianh.melo.resources.stats_detail_typical_hour
import com.github.adriianh.melo.resources.stats_kpi_streak_days
import com.github.adriianh.melo.resources.stats_kpi_streak_short
import com.github.adriianh.melo.ui.components.cards.PlaylistIdentityCover
import com.github.adriianh.melo.ui.share.LocalOnOpenShare
import com.github.adriianh.melo.ui.share.ShareDialogRequest
import com.github.adriianh.melo.ui.stats.StatsTimeUnit
import com.github.adriianh.melo.ui.stats.detail.DetailKpiTile
import com.github.adriianh.melo.ui.stats.detail.DetailMonthlyBarCard
import com.github.adriianh.melo.ui.stats.detail.StatsDetailContent
import com.github.adriianh.melo.ui.stats.detail.StatsDetailViewModel
import com.github.adriianh.melo.ui.stats.detail.formatEpochDateLong
import com.github.adriianh.melo.ui.stats.detail.formatEpochLastPlayed
import com.github.adriianh.melo.ui.stats.detail.formatIsoDateShort
import com.github.adriianh.melo.ui.stats.formatDurationForUnit
import com.github.adriianh.melo.ui.stats.formatGroupedInt
import com.github.adriianh.melo.ui.stats.formatHour12
import com.github.adriianh.melo.ui.stats.statsCardContainerColor
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.buildStatsEntityShareUrl
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.roundToInt

@Composable
internal fun RankingsDetailPane(
    modifier: Modifier = Modifier,
    tab: RankingTab,
    entry: RankingEntry?,
    period: StatsPeriod,
    artistAvatars: Map<String, String>,
    useDynamicColor: Boolean = true,
    reduceMotion: Boolean,
    onOpenFullSheet: (RankingEntry) -> Unit,
    onClose: (() -> Unit)? = null,
    viewModel: StatsDetailViewModel = koinViewModel(key = "rankings_inline_detail"),
) {
    if (entry == null) {
        Box(
            modifier =
                modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(statsCardContainerColor())
                    .border(1.dp, MeloColors.glassBorder, RoundedCornerShape(20.dp))
                    .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(Res.string.rankings_select_item_hint),
                style = MeloType.body,
                color = MeloColors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
        return
    }

    val resolvedEntryArtwork =
        if (tab == RankingTab.ARTISTS) {
            artistAvatars[entry.title] ?: entry.artworkUrl
        } else {
            entry.artworkUrl
        }

    LaunchedEffect(tab, entry.entityId, period) {
        viewModel.load(
            type = tab,
            entityId = entry.entityId,
            title = entry.title,
            subtitle = entry.subtitle,
            artworkUrl = resolvedEntryArtwork,
            period = period,
        )
    }

    val detailState by viewModel.uiState.collectAsState()
    val accent =
        if (useDynamicColor) {
            detailState.headerTintColor ?: MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.primary
        }
    val paneGradient =
        Brush.verticalGradient(
            colors = listOf(accent.copy(alpha = 0.28f), statsCardContainerColor(alpha = 0.65f)),
            endY = 480f,
        )

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(20.dp))
                .background(paneGradient)
                .border(1.dp, MeloColors.glassBorder, RoundedCornerShape(20.dp))
                .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val onOpenShare = LocalOnOpenShare.current
        val localPlaylist = (detailState.content as? StatsDetailContent.Playlist)?.localPlaylist
        val resolvedArt = detailState.fallbackArtworkUrl ?: resolvedEntryArtwork
        InlinePaneHeader(
            tab = tab,
            rank = entry.rank,
            title = entry.title,
            subtitle = entry.subtitle,
            artworkUrl = resolvedArt,
            localPlaylist = localPlaylist,
            accent = accent,
            onShare =
                onOpenShare?.let { openShare ->
                    {
                        val albumTotal =
                            (detailState.content as? StatsDetailContent.Album)?.detail?.totalAlbumTracks
                        val playlistTotal =
                            (detailState.content as? StatsDetailContent.Playlist)
                                ?.detail
                                ?.totalPlaylistTracks
                                ?.takeIf { it > 0 }
                        openShare(
                            ShareDialogRequest.Entity(
                                tab = tab,
                                entityId = entry.entityId,
                                title = entry.title,
                                subtitle = entry.subtitle,
                                artworkUrl = resolvedArt,
                                period = period,
                                rank = entry.rank,
                                totalAlbumTracks = albumTotal,
                                totalPlaylistTracks = playlistTotal,
                                publicUrl = buildStatsEntityShareUrl(tab, entry.entityId, localPlaylist?.remoteId),
                                preferLinkTab = false,
                            ),
                        )
                    }
                },
            onClose = onClose,
        )

        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (val content = detailState.content) {
                null ->
                    if (detailState.isLoading) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(160.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = accent, modifier = Modifier.size(28.dp))
                        }
                    }

                is StatsDetailContent.Song ->
                    InlineSongSummary(
                        detail = content.detail,
                        accent = accent,
                        reduceMotion = reduceMotion,
                    )

                is StatsDetailContent.Album ->
                    InlineAlbumSummary(
                        detail = content.detail,
                        accent = accent,
                        reduceMotion = reduceMotion,
                    )

                is StatsDetailContent.Artist ->
                    InlineArtistSummary(
                        detail = content.detail,
                        accent = accent,
                        reduceMotion = reduceMotion,
                    )

                is StatsDetailContent.Playlist ->
                    InlinePlaylistSummary(
                        detail = content.detail,
                        accent = accent,
                    )
            }
        }

        OutlinedButton(
            onClick = { onOpenFullSheet(entry) },
            shape = CircleShape,
            border = BorderStroke(1.dp, MeloColors.glassBorder),
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 46.dp),
        ) {
            Text(
                text = stringResource(Res.string.rankings_view_full_sheet),
                style = MeloType.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MeloColors.textPrimary,
            )
        }
    }
}

@Composable
private fun InlinePaneHeader(
    tab: RankingTab,
    rank: Int,
    title: String,
    subtitle: String,
    artworkUrl: String?,
    localPlaylist: com.github.adriianh.core.domain.model.Playlist?,
    accent: Color,
    onShare: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
) {
    val artShape = if (tab == RankingTab.ARTISTS) CircleShape else RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (localPlaylist != null) {
            PlaylistIdentityCover(
                title = title,
                artworks = localPlaylist.artworks,
                coverMode = localPlaylist.coverMode,
                coverUri = localPlaylist.coverUri,
                accent = localPlaylist.accent,
                icon = localPlaylist.icon,
                shape = RoundedCornerShape(14.dp),
                glyphSize = 30.dp,
                modifier = Modifier.size(68.dp),
            )
        } else {
            Box(
                modifier =
                    Modifier
                        .size(68.dp)
                        .clip(artShape)
                        .background(Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.55f)))),
                contentAlignment = Alignment.Center,
            ) {
                if (!artworkUrl.isNullOrBlank()) {
                    MeloAsyncImage(
                        url = artworkUrl,
                        contentDescription = title,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(
                        text = title.take(1).uppercase(),
                        style = MeloType.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = stringResource(Res.string.rankings_rank_badge, rank),
                style = MeloType.labelSmall,
                color = accent,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = title,
                style = MeloType.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MeloColors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MeloType.labelSmall,
                    color = MeloColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (onShare != null) {
            IconButton(
                onClick = onShare,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = stringResource(Res.string.share_action_share),
                    tint = MeloColors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        if (onClose != null) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.size(36.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(Res.string.a11y_close_panel),
                    tint = MeloColors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun InlineSongSummary(
    detail: SongStatsDetail,
    accent: Color,
    reduceMotion: Boolean,
) {
    val (lastDay, lastTime) = formatEpochLastPlayed(detail.lastPlayedUtc)
    InlineKpiPair(
        leftLabel = stringResource(Res.string.stats_detail_plays),
        leftValue = formatGroupedInt(detail.playCount),
        rightLabel = stringResource(Res.string.stats_detail_total_time),
        rightValue = formatDurationForUnit(detail.totalMs, StatsTimeUnit.AUTO),
        accent = accent,
    )
    InlineKpiPair(
        leftLabel = stringResource(Res.string.stats_detail_first_time),
        leftValue = formatEpochDateLong(detail.firstPlayedUtc),
        rightLabel = stringResource(Res.string.stats_detail_playlist_last_played),
        rightValue = lastDay,
        rightSubtitle = lastTime,
        accent = null,
    )
    DetailMonthlyBarCard(
        title = stringResource(Res.string.stats_detail_by_month),
        period = detail.period,
        timeByMonth = detail.timeByMonth,
        accent = accent,
        reduceMotion = reduceMotion,
        chartHeight = 76.dp,
    )
    InlineHighlights(
        recordDayText =
            detail.recordDay?.let { rec ->
                stringResource(
                    Res.string.stats_detail_record_day_plays,
                    formatIsoDateShort(rec.localDateIso),
                    rec.playCount,
                )
            },
        completionPct = (detail.completionRate * 100f).roundToInt().coerceIn(0, 100),
        peakHour = detail.peakHour,
    )
}

@Composable
private fun InlineAlbumSummary(
    detail: AlbumStatsDetail,
    accent: Color,
    reduceMotion: Boolean,
) {
    val (lastDay, lastTime) = formatEpochLastPlayed(detail.lastPlayedUtc)
    InlineKpiPair(
        leftLabel = stringResource(Res.string.stats_detail_plays),
        leftValue = formatGroupedInt(detail.playCount),
        rightLabel = stringResource(Res.string.stats_detail_total_time),
        rightValue = formatDurationForUnit(detail.totalMs, StatsTimeUnit.AUTO),
        accent = accent,
    )
    InlineKpiPair(
        leftLabel = stringResource(Res.string.stats_detail_album_coverage),
        leftValue = detail.listenedTrackCount.toString(),
        rightLabel = stringResource(Res.string.stats_detail_playlist_last_played),
        rightValue = lastDay,
        rightSubtitle = lastTime,
        accent = null,
    )
    DetailMonthlyBarCard(
        title = stringResource(Res.string.stats_detail_by_month),
        period = detail.period,
        timeByMonth = detail.timeByMonth,
        accent = accent,
        reduceMotion = reduceMotion,
        chartHeight = 76.dp,
    )
    InlineHighlights(
        recordDayText =
            detail.recordDay?.let { rec ->
                stringResource(
                    Res.string.stats_detail_record_day_plays,
                    formatIsoDateShort(rec.localDateIso),
                    rec.playCount,
                )
            },
        completionPct = (detail.completionRate * 100f).roundToInt().coerceIn(0, 100),
        peakHour = detail.peakHour,
    )
}

@Composable
private fun InlineArtistSummary(
    detail: ArtistStatsDetail,
    accent: Color,
    reduceMotion: Boolean,
) {
    InlineKpiPair(
        leftLabel = stringResource(Res.string.stats_detail_plays),
        leftValue = formatGroupedInt(detail.playCount),
        rightLabel = stringResource(Res.string.stats_detail_total_time),
        rightValue = formatDurationForUnit(detail.totalMs, StatsTimeUnit.AUTO),
        accent = accent,
    )
    InlineKpiPair(
        leftLabel = stringResource(Res.string.stats_detail_artist_distinct_tracks),
        leftValue = detail.distinctTracksPlayed.toString(),
        rightLabel = stringResource(Res.string.stats_kpi_streak_short),
        rightValue = stringResource(Res.string.stats_kpi_streak_days, detail.longestStreak.days),
        accent = null,
    )
    DetailMonthlyBarCard(
        title = stringResource(Res.string.stats_detail_by_month),
        period = detail.period,
        timeByMonth = detail.timeByMonth,
        accent = accent,
        reduceMotion = reduceMotion,
        chartHeight = 76.dp,
    )
    InlineHighlights(
        recordDayText =
            detail.recordDay?.let { rec ->
                stringResource(
                    Res.string.stats_detail_record_day_plays,
                    formatIsoDateShort(rec.localDateIso),
                    rec.playCount,
                )
            },
        completionPct = null,
        peakHour = detail.peakHour,
    )
}

@Composable
private fun InlinePlaylistSummary(
    detail: PlaylistStatsDetail,
    accent: Color,
) {
    val coveragePct = (detail.coverageFraction * 100f).roundToInt().coerceIn(0, 100)
    val (lastDay, lastTime) = formatEpochLastPlayed(detail.lastPlayedUtc)
    InlineKpiPair(
        leftLabel = stringResource(Res.string.stats_detail_plays),
        leftValue = formatGroupedInt(detail.playCount),
        rightLabel = stringResource(Res.string.stats_detail_total_time),
        rightValue = formatDurationForUnit(detail.totalMs, StatsTimeUnit.AUTO),
        accent = accent,
    )
    InlineKpiPair(
        leftLabel = stringResource(Res.string.stats_detail_artist_distinct_tracks),
        leftValue =
            if (detail.totalPlaylistTracks > 0) {
                "${detail.distinctTracksPlayed}/${detail.totalPlaylistTracks} ($coveragePct %)"
            } else {
                detail.distinctTracksPlayed.toString()
            },
        rightLabel = stringResource(Res.string.stats_detail_playlist_last_played),
        rightValue = lastDay,
        rightSubtitle = lastTime,
        accent = null,
    )
}

@Composable
private fun InlineKpiPair(
    leftLabel: String,
    leftValue: String,
    rightLabel: String,
    rightValue: String,
    accent: Color?,
    leftSubtitle: String = "",
    rightSubtitle: String = "",
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        DetailKpiTile(
            label = leftLabel,
            value = leftValue,
            subtitle = leftSubtitle,
            accent = accent,
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
        DetailKpiTile(
            label = rightLabel,
            value = rightValue,
            subtitle = rightSubtitle,
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )
    }
}

@Composable
private fun InlineHighlights(
    recordDayText: String?,
    completionPct: Int?,
    peakHour: Int?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (recordDayText != null) {
            InlineMetricRow(
                label = stringResource(Res.string.stats_detail_record_day),
                value = recordDayText,
            )
        }
        if (completionPct != null) {
            InlineMetricRow(
                label = stringResource(Res.string.stats_detail_completion_rate),
                value = stringResource(Res.string.stats_detail_completion_times, completionPct),
            )
        }
        if (peakHour != null) {
            InlineMetricRow(
                label = stringResource(Res.string.stats_detail_typical_hour),
                value = formatHour12(peakHour),
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
    }
}

@Composable
private fun InlineMetricRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MeloType.labelSmall,
            color = MeloColors.textSecondary,
        )
        Text(
            text = value,
            style = MeloType.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MeloColors.textPrimary,
        )
    }
}
