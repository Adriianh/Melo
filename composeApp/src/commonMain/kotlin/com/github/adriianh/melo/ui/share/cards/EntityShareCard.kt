@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.share.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.CurrentStatsDate
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.RecordDayStat
import com.github.adriianh.core.domain.model.ShareCardFormat
import com.github.adriianh.core.domain.model.ShareEntityField
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.TimeBucketStat
import com.github.adriianh.core.domain.model.TrackStat
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.share_card_by_month
import com.github.adriianh.melo.resources.share_card_peak_hour
import com.github.adriianh.melo.resources.share_card_plays_short
import com.github.adriianh.melo.resources.share_card_rank_albums
import com.github.adriianh.melo.resources.share_card_rank_artists
import com.github.adriianh.melo.resources.share_card_rank_playlists
import com.github.adriianh.melo.resources.share_card_rank_songs
import com.github.adriianh.melo.resources.share_card_record_day
import com.github.adriianh.melo.resources.share_card_since_exact
import com.github.adriianh.melo.resources.share_card_since_month
import com.github.adriianh.melo.resources.share_zero_fields_hint
import com.github.adriianh.melo.resources.stats_months_initials
import com.github.adriianh.melo.resources.stats_months_short
import com.github.adriianh.melo.ui.share.ShareCardMeloFooter
import com.github.adriianh.melo.ui.share.ShareCardTheme
import com.github.adriianh.melo.ui.share.ShareEntityDetail
import com.github.adriianh.melo.ui.share.formatShareExactDate
import com.github.adriianh.melo.ui.share.formatShareRecordDayDate
import com.github.adriianh.melo.ui.share.formatShareSinceMonth
import com.github.adriianh.melo.ui.stats.buildMonthlyTimeline
import com.github.adriianh.melo.ui.stats.formatGroupedInt
import com.github.adriianh.melo.ui.stats.formatHour12
import com.github.adriianh.melo.ui.wrapped.tabular
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun EntityShareCard(
    modifier: Modifier = Modifier,
    detail: ShareEntityDetail?,
    fallbackTitle: String,
    period: StatsPeriod,
    currentDate: CurrentStatsDate,
    useUtcDates: Boolean,
    rank: Int?,
    fields: Set<ShareEntityField>,
    format: ShareCardFormat,
    theme: ShareCardTheme,
    artworks: Map<String, ImageBitmap>,
    accountHandle: String?,
) {
    val username = if (ShareEntityField.USERNAME in fields) accountHandle else null

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(theme.gradientTop, theme.gradientBottom),
                    ),
                ),
    ) {
        when {
            detail == null || fields.isEmpty() ->
                EntityCardEmptyState(
                    title = detail?.title ?: fallbackTitle,
                    theme = theme,
                    username = username,
                )

            detail is ShareEntityDetail.Artist ->
                ArtistShareCard(
                    detail = detail.detail,
                    period = period,
                    currentDate = currentDate,
                    useUtcDates = useUtcDates,
                    rank = rank,
                    fields = fields,
                    format = format,
                    theme = theme,
                    artwork = detail.artworkUrl?.let { artworks[it] },
                    username = username,
                )

            detail is ShareEntityDetail.Album ->
                AlbumShareCard(
                    detail = detail.detail,
                    period = period,
                    useUtcDates = useUtcDates,
                    rank = rank,
                    fields = fields,
                    format = format,
                    theme = theme,
                    artwork = detail.artworkUrl?.let { artworks[it] },
                    username = username,
                )

            detail is ShareEntityDetail.Song ->
                SongShareCard(
                    detail = detail.detail,
                    period = period,
                    currentDate = currentDate,
                    useUtcDates = useUtcDates,
                    rank = rank,
                    fields = fields,
                    format = format,
                    theme = theme,
                    artwork = detail.artworkUrl?.let { artworks[it] },
                    username = username,
                )

            detail is ShareEntityDetail.Playlist ->
                PlaylistShareCard(
                    detail = detail.detail,
                    title = detail.title,
                    rank = rank,
                    fields = fields,
                    format = format,
                    theme = theme,
                    artwork = detail.artworkUrl?.let { artworks[it] },
                    username = username,
                )
        }
    }
}

@Composable
private fun EntityCardEmptyState(
    title: String,
    theme: ShareCardTheme,
    username: String?,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MeloType.titleMedium.copy(fontSize = 18.sp),
            fontWeight = FontWeight.Bold,
            color = theme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stringResource(Res.string.share_zero_fields_hint),
            style = MeloType.body.copy(fontSize = 13.sp),
            color = theme.onSurfaceSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        ShareCardMeloFooter(theme = theme, username = username)
    }
}

@Composable
internal fun EntityRankPill(
    modifier: Modifier = Modifier,
    tab: RankingTab,
    rank: Int,
    theme: ShareCardTheme,
) {
    val label =
        when (tab) {
            RankingTab.ARTISTS -> stringResource(Res.string.share_card_rank_artists, rank)
            RankingTab.ALBUMS -> stringResource(Res.string.share_card_rank_albums, rank)
            RankingTab.SONGS -> stringResource(Res.string.share_card_rank_songs, rank)
            RankingTab.PLAYLISTS -> stringResource(Res.string.share_card_rank_playlists, rank)
        }
    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(999.dp))
                .background(theme.accent)
                .padding(horizontal = 12.dp, vertical = 5.dp),
    ) {
        Text(
            text = label,
            style = MeloType.labelSmall.tabular().copy(fontSize = 11.sp),
            fontWeight = FontWeight.Bold,
            color = theme.onAccent,
            maxLines = 1,
        )
    }
}

@Composable
internal fun EntityMutedPill(
    modifier: Modifier = Modifier,
    text: String,
    theme: ShareCardTheme,
) {
    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(999.dp))
                .background(theme.cardSurface)
                .border(1.dp, theme.border, RoundedCornerShape(999.dp))
                .padding(horizontal = 11.dp, vertical = 5.dp),
    ) {
        Text(
            text = text,
            style = MeloType.labelSmall.copy(fontSize = 11.sp),
            fontWeight = FontWeight.Medium,
            color = theme.onSurfaceSecondary,
            maxLines = 1,
        )
    }
}

@Composable
internal fun EntityTopTracksBlock(
    modifier: Modifier = Modifier,
    heading: String,
    tracks: List<TrackStat>,
    maxItems: Int,
    theme: ShareCardTheme,
    compact: Boolean = false,
) {
    val visible = tracks.take(maxItems)
    if (visible.isEmpty()) return
    val maxPlays = visible.maxOf { it.playCount }.coerceAtLeast(1)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 9.dp),
    ) {
        if (heading.isNotBlank()) {
            Text(
                text = heading.uppercase(),
                style = MeloType.labelSmall.copy(letterSpacing = 1.1.sp, fontSize = 9.5.sp),
                fontWeight = FontWeight.SemiBold,
                color = theme.onSurfaceMuted,
                maxLines = 1,
            )
        }
        visible.forEachIndexed { idx, stat ->
            val ratio = (stat.playCount.toFloat() / maxPlays.toFloat()).coerceIn(0.10f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "${idx + 1}",
                            style = MeloType.labelSmall.tabular().copy(fontSize = 11.sp),
                            fontWeight = FontWeight.Bold,
                            color = theme.onSurfaceMuted,
                            modifier = Modifier.width(12.dp),
                        )
                        Text(
                            text = stat.track.title,
                            style = MeloType.labelMedium.copy(fontSize = if (compact) 11.5.sp else 12.5.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = theme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(Res.string.share_card_plays_short, formatGroupedInt(stat.playCount)),
                        style = MeloType.labelSmall.tabular().copy(fontSize = 10.5.sp),
                        color = theme.onSurfaceSecondary,
                        maxLines = 1,
                    )
                }
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(theme.barTrack),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth(ratio)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(theme.accent),
                    )
                }
            }
        }
    }
}

@Composable
internal fun EntityMonthlyMiniBars(
    modifier: Modifier = Modifier,
    period: StatsPeriod,
    timeByMonth: List<TimeBucketStat>,
    currentDate: CurrentStatsDate,
    theme: ShareCardTheme,
    showHeading: Boolean = true,
    showMonthLetters: Boolean = true,
    barHeight: Dp = 44.dp,
) {
    val timeline = buildMonthlyTimeline(period = period, timeByMonth = timeByMonth, currentDate = currentDate)
    if (timeline.isEmpty()) return
    val maxMs = timeline.maxOf { it.totalMs }.coerceAtLeast(1L)
    val peakIndex = timeline.indices.maxByOrNull { timeline[it].totalMs } ?: -1
    val initials = stringResource(Res.string.stats_months_initials).split(",")

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (showHeading) {
            Text(
                text = stringResource(Res.string.share_card_by_month).uppercase(),
                style = MeloType.labelSmall.copy(letterSpacing = 1.1.sp, fontSize = 9.5.sp),
                fontWeight = FontWeight.SemiBold,
                color = theme.onSurfaceMuted,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(barHeight),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            timeline.forEachIndexed { idx, bucket ->
                val frac =
                    if (bucket.totalMs <= 0L) {
                        0.12f
                    } else {
                        (bucket.totalMs.toFloat() / maxMs.toFloat()).coerceIn(0.18f, 1f)
                    }
                val isPeak = idx == peakIndex && bucket.totalMs > 0L
                val barShape =
                    RoundedCornerShape(
                        topStart = 4.dp,
                        topEnd = 4.dp,
                        bottomStart = 2.dp,
                        bottomEnd = 2.dp,
                    )
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(frac)
                            .clip(barShape)
                            .background(if (isPeak) theme.accent else theme.barTrack),
                )
            }
        }
        if (showMonthLetters) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                timeline.forEach { bucket ->
                    val monthNum = bucket.bucketKey.substringAfter("-", "").toIntOrNull() ?: 1
                    val letter = initials.getOrNull(monthNum - 1).orEmpty()
                    Text(
                        text = letter,
                        style = MeloType.labelSmall.copy(fontSize = 8.5.sp),
                        color = theme.onSurfaceMuted,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
internal fun resolveSinceDateLabel(
    epochMs: Long?,
    fields: Set<ShareEntityField>,
    useUtcDates: Boolean,
): String? {
    if (epochMs == null) return null
    val shortMonths = stringResource(Res.string.stats_months_short).split(",")
    return when {
        ShareEntityField.EXACT_DATE in fields ->
            stringResource(
                Res.string.share_card_since_exact,
                formatShareExactDate(epochMs, useUtcDates, shortMonths),
            )

        ShareEntityField.SINCE_MONTH in fields ->
            stringResource(
                Res.string.share_card_since_month,
                formatShareSinceMonth(epochMs, useUtcDates, shortMonths),
            )

        else -> null
    }
}

@Composable
internal fun EntityPersonalLines(
    modifier: Modifier = Modifier,
    sinceEpochMs: Long?,
    recordDay: RecordDayStat?,
    peakHour: Int?,
    fields: Set<ShareEntityField>,
    useUtcDates: Boolean,
    theme: ShareCardTheme,
    includeSinceLine: Boolean = true,
) {
    val shortMonths = stringResource(Res.string.stats_months_short).split(",")
    val sinceText =
        if (includeSinceLine) {
            resolveSinceDateLabel(sinceEpochMs, fields, useUtcDates)
        } else {
            null
        }
    val recordDayText =
        if (ShareEntityField.RECORD_DAY in fields && recordDay != null) {
            stringResource(
                Res.string.share_card_record_day,
                formatShareRecordDayDate(recordDay, shortMonths),
                formatGroupedInt(recordDay.playCount),
            )
        } else {
            null
        }
    val peakHourText =
        if (ShareEntityField.PEAK_HOUR in fields && peakHour != null) {
            stringResource(Res.string.share_card_peak_hour, formatHour12(peakHour))
        } else {
            null
        }

    val lines = listOfNotNull(sinceText, recordDayText, peakHourText)
    if (lines.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        lines.forEach { line ->
            Text(
                text = line,
                style = MeloType.labelSmall.copy(fontSize = 10.5.sp),
                color = theme.onSurfaceSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
