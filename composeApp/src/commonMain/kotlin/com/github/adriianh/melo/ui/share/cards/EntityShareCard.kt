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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.github.adriianh.core.domain.model.ShareCardLinkOverlay
import com.github.adriianh.core.domain.model.ShareEntityField
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.StreakStat
import com.github.adriianh.core.domain.model.TimeBucketStat
import com.github.adriianh.core.domain.model.TrackStat
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.share_card_by_month
import com.github.adriianh.melo.resources.share_card_peak_hour_chip
import com.github.adriianh.melo.resources.share_card_peak_month_badge
import com.github.adriianh.melo.resources.share_card_playlist_peak_days_chip
import com.github.adriianh.melo.resources.share_card_plays_short
import com.github.adriianh.melo.resources.share_card_rank_albums
import com.github.adriianh.melo.resources.share_card_rank_artists
import com.github.adriianh.melo.resources.share_card_rank_playlists
import com.github.adriianh.melo.resources.share_card_rank_songs
import com.github.adriianh.melo.resources.share_card_record_day_chip
import com.github.adriianh.melo.resources.share_card_since_exact
import com.github.adriianh.melo.resources.share_card_since_month
import com.github.adriianh.melo.resources.share_card_streak_chip
import com.github.adriianh.melo.resources.share_zero_fields_hint
import com.github.adriianh.melo.resources.stats_months_initials
import com.github.adriianh.melo.resources.stats_months_short
import com.github.adriianh.melo.resources.stats_weekdays_short
import com.github.adriianh.melo.ui.share.ShareCardTheme
import com.github.adriianh.melo.ui.share.ShareEntityDetail
import com.github.adriianh.melo.ui.share.formatShareExactDate
import com.github.adriianh.melo.ui.share.formatShareRecordDayDate
import com.github.adriianh.melo.ui.share.formatShareSinceMonth
import com.github.adriianh.melo.ui.stats.buildMonthlyTimeline
import com.github.adriianh.melo.ui.stats.formatGroupedInt
import com.github.adriianh.melo.ui.stats.formatHour12
import com.github.adriianh.melo.ui.wrapped.formatWeekdayList
import com.github.adriianh.melo.ui.wrapped.tabular
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun EntityShareCard(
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
    publicUrl: String? = null,
    linkOverlay: ShareCardLinkOverlay = ShareCardLinkOverlay.NONE,
    modifier: Modifier = Modifier,
) {
    val username = if (ShareEntityField.USERNAME in fields) accountHandle else null
    val isSong = detail is ShareEntityDetail.Song
    val linkBadge =
        if (!publicUrl.isNullOrBlank() && linkOverlay != ShareCardLinkOverlay.NONE) {
            ShareCardLinkBadge(url = publicUrl, mode = linkOverlay)
        } else {
            null
        }

    ShareCardAtmosphereBackground(
        theme = theme,
        glowCenterXFraction = if (isSong) 0.50f else 0.80f,
        glowCenterYFraction = if (isSong) 0.24f else 0.14f,
        modifier = modifier,
    ) {
        if (detail == null || fields.isEmpty()) {
            EntityCardEmptyState(
                title = detail?.title ?: fallbackTitle,
                theme = theme,
                username = username,
                linkBadge = linkBadge,
            )
        } else {
            EntityShareCardBody(
                detail = detail,
                period = period,
                currentDate = currentDate,
                useUtcDates = useUtcDates,
                rank = rank,
                fields = fields,
                format = format,
                theme = theme,
                artwork = detail.artworkUrl?.let { artworks[it] },
                username = username,
                linkBadge = linkBadge,
            )
        }
    }
}

@Composable
private fun EntityShareCardBody(
    detail: ShareEntityDetail,
    period: StatsPeriod,
    currentDate: CurrentStatsDate,
    useUtcDates: Boolean,
    rank: Int?,
    fields: Set<ShareEntityField>,
    format: ShareCardFormat,
    theme: ShareCardTheme,
    artwork: ImageBitmap?,
    username: String?,
    linkBadge: ShareCardLinkBadge?,
) {
    when (detail) {
        is ShareEntityDetail.Artist ->
            ArtistShareCard(
                detail = detail.detail,
                period = period,
                currentDate = currentDate,
                useUtcDates = useUtcDates,
                rank = rank,
                fields = fields,
                format = format,
                theme = theme,
                artwork = artwork,
                username = username,
                linkBadge = linkBadge,
            )

        is ShareEntityDetail.Album ->
            AlbumShareCard(
                detail = detail.detail,
                period = period,
                useUtcDates = useUtcDates,
                rank = rank,
                fields = fields,
                format = format,
                theme = theme,
                artwork = artwork,
                username = username,
                linkBadge = linkBadge,
            )

        is ShareEntityDetail.Song ->
            SongShareCard(
                detail = detail.detail,
                period = period,
                currentDate = currentDate,
                useUtcDates = useUtcDates,
                rank = rank,
                fields = fields,
                format = format,
                theme = theme,
                artwork = artwork,
                username = username,
                linkBadge = linkBadge,
            )

        is ShareEntityDetail.Playlist ->
            PlaylistShareCard(
                detail = detail.detail,
                title = detail.title,
                period = period,
                rank = rank,
                fields = fields,
                format = format,
                theme = theme,
                artwork = artwork,
                username = username,
                linkBadge = linkBadge,
            )
    }
}

@Composable
private fun EntityCardEmptyState(
    title: String,
    theme: ShareCardTheme,
    username: String?,
    linkBadge: ShareCardLinkBadge? = null,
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
        ShareCardMeloFooter(theme = theme, username = username, linkBadge = linkBadge)
    }
}

@Composable
internal fun EntityRankPill(
    tab: RankingTab,
    rank: Int,
    theme: ShareCardTheme,
    modifier: Modifier = Modifier,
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
    text: String,
    theme: ShareCardTheme,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .clip(RoundedCornerShape(999.dp))
                .background(theme.cardSurface)
                .border(1.dp, theme.border, RoundedCornerShape(999.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = theme.accent,
                modifier = Modifier.size(12.dp),
            )
        }
        Text(
            text = text,
            style = MeloType.labelSmall.copy(fontSize = 10.5.sp),
            fontWeight = FontWeight.Medium,
            color = theme.onSurfaceSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun EntityStatChip(
    icon: ImageVector,
    text: String,
    theme: ShareCardTheme,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .clip(RoundedCornerShape(10.dp))
                .background(theme.cardSurface)
                .border(1.dp, theme.border, RoundedCornerShape(10.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = theme.accent,
            modifier = Modifier.size(12.dp),
        )
        Text(
            text = text,
            style = MeloType.labelSmall.tabular().copy(fontSize = 10.sp),
            fontWeight = FontWeight.SemiBold,
            color = theme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun EntityTopTracksBlock(
    heading: String,
    tracks: List<TrackStat>,
    maxItems: Int,
    theme: ShareCardTheme,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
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
                            color = if (idx == 0) theme.accent else theme.onSurfaceMuted,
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
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(theme.accent.copy(alpha = 0.72f), theme.accent),
                                    ),
                                ),
                    )
                }
            }
        }
    }
}

@Composable
internal fun EntityMonthlyMiniBars(
    period: StatsPeriod,
    timeByMonth: List<TimeBucketStat>,
    currentDate: CurrentStatsDate,
    theme: ShareCardTheme,
    showHeading: Boolean = true,
    showMonthLetters: Boolean = true,
    barHeight: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val timeline = buildMonthlyTimeline(period = period, timeByMonth = timeByMonth, currentDate = currentDate)
    if (timeline.isEmpty()) return
    val maxMs = timeline.maxOf { it.totalMs }.coerceAtLeast(1L)
    val peakIndex = timeline.indices.maxByOrNull { timeline[it].totalMs } ?: -1
    val initials = stringResource(Res.string.stats_months_initials).split(",")
    val shortMonths = stringResource(Res.string.stats_months_short).split(",")
    val peakMonthLabel =
        timeline
            .getOrNull(peakIndex)
            ?.takeIf { it.totalMs > 0L }
            ?.bucketKey
            ?.substringAfter("-", "")
            ?.toIntOrNull()
            ?.let { monthNum -> shortMonths.getOrNull(monthNum - 1)?.lowercase() }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (showHeading) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.share_card_by_month).uppercase(),
                    style = MeloType.labelSmall.copy(letterSpacing = 1.1.sp, fontSize = 9.5.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = theme.onSurfaceMuted,
                )
                if (!peakMonthLabel.isNullOrBlank()) {
                    Text(
                        text = stringResource(Res.string.share_card_peak_month_badge, peakMonthLabel),
                        style = MeloType.labelSmall.copy(fontSize = 9.5.sp),
                        fontWeight = FontWeight.Bold,
                        color = theme.accent,
                    )
                }
            }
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
                            .then(
                                if (isPeak) {
                                    Modifier.background(
                                        Brush.verticalGradient(
                                            colors = listOf(theme.accent, theme.accent.copy(alpha = 0.62f)),
                                        ),
                                    )
                                } else {
                                    Modifier.background(theme.barTrack)
                                },
                            ),
                )
            }
        }
        if (showMonthLetters) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                timeline.forEachIndexed { idx, bucket ->
                    val monthNum = bucket.bucketKey.substringAfter("-", "").toIntOrNull() ?: 1
                    val letter = initials.getOrNull(monthNum - 1).orEmpty()
                    val isPeak = idx == peakIndex && bucket.totalMs > 0L
                    Text(
                        text = letter,
                        style = MeloType.labelSmall.copy(fontSize = 8.5.sp),
                        fontWeight = if (isPeak) FontWeight.Bold else FontWeight.Normal,
                        color = if (isPeak) theme.accent else theme.onSurfaceMuted,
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

private data class PersonalStatItem(
    val icon: ImageVector,
    val label: String,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EntityPersonalLines(
    sinceEpochMs: Long?,
    recordDay: RecordDayStat?,
    peakHour: Int?,
    fields: Set<ShareEntityField>,
    useUtcDates: Boolean,
    theme: ShareCardTheme,
    streak: StreakStat? = null,
    peakWeekdays: List<Int> = emptyList(),
    includeSinceLine: Boolean = true,
    centered: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val items =
        buildPersonalStatItems(
            sinceEpochMs = sinceEpochMs,
            recordDay = recordDay,
            peakHour = peakHour,
            fields = fields,
            useUtcDates = useUtcDates,
            streak = streak,
            peakWeekdays = peakWeekdays,
            includeSinceLine = includeSinceLine,
        )
    if (items.isEmpty()) return

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement =
            if (centered) {
                Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
            } else {
                Arrangement.spacedBy(6.dp)
            },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items.forEach { item ->
            EntityStatChip(
                icon = item.icon,
                text = item.label,
                theme = theme,
            )
        }
    }
}

@Composable
private fun buildPersonalStatItems(
    sinceEpochMs: Long?,
    recordDay: RecordDayStat?,
    peakHour: Int?,
    fields: Set<ShareEntityField>,
    useUtcDates: Boolean,
    streak: StreakStat?,
    peakWeekdays: List<Int>,
    includeSinceLine: Boolean,
): List<PersonalStatItem> {
    val sinceText =
        if (includeSinceLine) resolveSinceDateLabel(sinceEpochMs, fields, useUtcDates) else null
    val recordText = resolveRecordDayChipLabel(recordDay, fields)
    val peakHourText = resolvePeakHourChipLabel(peakHour, fields)
    val streakText = resolveStreakChipLabel(streak, fields)
    val weekdaysText = resolvePeakWeekdaysChipLabel(peakWeekdays, fields)
    return buildList {
        sinceText?.let { add(PersonalStatItem(Icons.Default.CalendarToday, it)) }
        recordText?.let { add(PersonalStatItem(Icons.Default.Bolt, it)) }
        peakHourText?.let { add(PersonalStatItem(Icons.Default.Schedule, it)) }
        streakText?.let { add(PersonalStatItem(Icons.Default.LocalFireDepartment, it)) }
        weekdaysText?.let { add(PersonalStatItem(Icons.Default.Event, it)) }
    }
}

@Composable
private fun resolveRecordDayChipLabel(
    recordDay: RecordDayStat?,
    fields: Set<ShareEntityField>,
): String? {
    if (ShareEntityField.RECORD_DAY !in fields || recordDay == null) return null
    val shortMonths = stringResource(Res.string.stats_months_short).split(",")
    return stringResource(
        Res.string.share_card_record_day_chip,
        formatShareRecordDayDate(recordDay, shortMonths),
        formatGroupedInt(recordDay.playCount),
    )
}

@Composable
private fun resolvePeakHourChipLabel(
    peakHour: Int?,
    fields: Set<ShareEntityField>,
): String? =
    if (ShareEntityField.PEAK_HOUR in fields && peakHour != null) {
        stringResource(Res.string.share_card_peak_hour_chip, formatHour12(peakHour))
    } else {
        null
    }

@Composable
private fun resolveStreakChipLabel(
    streak: StreakStat?,
    fields: Set<ShareEntityField>,
): String? =
    if (ShareEntityField.ARTIST_STREAK in fields && streak != null && streak.days >= 2) {
        stringResource(Res.string.share_card_streak_chip, streak.days)
    } else {
        null
    }

@Composable
private fun resolvePeakWeekdaysChipLabel(
    peakWeekdays: List<Int>,
    fields: Set<ShareEntityField>,
): String? {
    if (ShareEntityField.PLAYLIST_PEAK_DAYS !in fields || peakWeekdays.isEmpty()) return null
    val weekdaysShort = stringResource(Res.string.stats_weekdays_short).split(",")
    val formattedDays = formatWeekdayList(peakWeekdays, weekdaysShort)
    return formattedDays.takeIf { it.isNotBlank() }?.let {
        stringResource(Res.string.share_card_playlist_peak_days_chip, it)
    }
}
