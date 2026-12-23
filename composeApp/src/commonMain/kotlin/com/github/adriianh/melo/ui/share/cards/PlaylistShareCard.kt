@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.share.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Event
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.PlaylistStatsDetail
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.ShareCardFormat
import com.github.adriianh.core.domain.model.ShareEntityField
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.share_card_hours_listened_suffix
import com.github.adriianh.melo.resources.share_card_playlist_eyebrow
import com.github.adriianh.melo.resources.share_card_playlist_peak_days_chip
import com.github.adriianh.melo.resources.share_card_playlist_share_label
import com.github.adriianh.melo.resources.share_card_playlist_top_heading
import com.github.adriianh.melo.resources.share_card_playlist_tracks_count
import com.github.adriianh.melo.resources.share_card_playlist_tracks_listened
import com.github.adriianh.melo.resources.share_card_plays_unit
import com.github.adriianh.melo.resources.stats_weekdays_short
import com.github.adriianh.melo.ui.share.ShareCardTheme
import com.github.adriianh.melo.ui.share.formatShareHours
import com.github.adriianh.melo.ui.share.sharePeriodDisplayLabel
import com.github.adriianh.melo.ui.stats.formatGroupedInt
import com.github.adriianh.melo.ui.wrapped.formatPercentSpaced
import com.github.adriianh.melo.ui.wrapped.formatWeekdayList
import com.github.adriianh.melo.ui.wrapped.tabular
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PlaylistShareCard(
    detail: PlaylistStatsDetail,
    title: String,
    period: StatsPeriod,
    rank: Int?,
    fields: Set<ShareEntityField>,
    format: ShareCardFormat,
    theme: ShareCardTheme,
    artwork: ImageBitmap?,
    username: String?,
    linkBadge: ShareCardLinkBadge? = null,
) {
    val eyebrow = stringResource(Res.string.share_card_playlist_eyebrow).uppercase()
    val periodLabel = sharePeriodDisplayLabel(period)
    val trackCountSubtitle = resolvePlaylistTrackCountLabel(detail, fields)

    when (format) {
        ShareCardFormat.STORY_9_16 ->
            PlaylistCardStory(
                detail = detail,
                title = title,
                eyebrow = eyebrow,
                periodLabel = periodLabel,
                trackCountSubtitle = trackCountSubtitle,
                rank = rank,
                fields = fields,
                theme = theme,
                artwork = artwork,
                username = username,
                linkBadge = linkBadge,
            )

        ShareCardFormat.SQUARE_1_1 ->
            PlaylistCardSquare(
                detail = detail,
                title = title,
                eyebrow = eyebrow,
                trackCountSubtitle = trackCountSubtitle,
                rank = rank,
                fields = fields,
                theme = theme,
                artwork = artwork,
                username = username,
                linkBadge = linkBadge,
            )

        ShareCardFormat.LANDSCAPE_16_9 ->
            PlaylistCardLandscape(
                detail = detail,
                title = title,
                eyebrow = eyebrow,
                trackCountSubtitle = trackCountSubtitle,
                rank = rank,
                fields = fields,
                theme = theme,
                artwork = artwork,
                username = username,
                linkBadge = linkBadge,
            )
    }
}

@Composable
private fun PlaylistCardStory(
    detail: PlaylistStatsDetail,
    title: String,
    eyebrow: String,
    periodLabel: String,
    trackCountSubtitle: String?,
    rank: Int?,
    fields: Set<ShareEntityField>,
    theme: ShareCardTheme,
    artwork: ImageBitmap?,
    username: String?,
    linkBadge: ShareCardLinkBadge?,
) {
    val showHours = ShareEntityField.HOURS in fields
    val showShare = ShareEntityField.PLAYLIST_SHARE_PERCENT in fields
    val showTopTracks = ShareEntityField.TOP_TRACKS in fields && detail.topTracks.isNotEmpty()
    val showRank = ShareEntityField.RANK_POSITION in fields && rank != null

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = eyebrow,
                    style = MeloType.labelSmall.copy(letterSpacing = 1.3.sp, fontSize = 10.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = theme.onSurfaceSecondary,
                    maxLines = 1,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    ShareCardArtworkTile(
                        bitmap = artwork,
                        title = title,
                        theme = theme,
                        size = 78.dp,
                        shape = RoundedCornerShape(15.dp),
                        showGlow = true,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = title,
                            style = MeloType.titleLarge.copy(fontSize = 22.sp, lineHeight = 25.sp),
                            fontWeight = FontWeight.Black,
                            color = theme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (trackCountSubtitle != null) {
                            Text(
                                text = trackCountSubtitle,
                                style = MeloType.body.tabular().copy(fontSize = 12.sp),
                                color = theme.onSurfaceSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            if (showHours) {
                val hoursSuffix =
                    if (detail.playCount > 0) {
                        "${stringResource(Res.string.share_card_hours_listened_suffix)} · " +
                            "${formatGroupedInt(detail.playCount)} ${stringResource(Res.string.share_card_plays_unit)}"
                    } else {
                        stringResource(Res.string.share_card_hours_listened_suffix)
                    }
                Column {
                    Text(
                        text = formatShareHours(detail.totalMs),
                        style = MeloType.titleLarge.tabular().copy(fontSize = 48.sp, lineHeight = 46.sp),
                        fontWeight = FontWeight.Black,
                        color = theme.onSurface,
                        maxLines = 1,
                    )
                    Text(
                        text = hoursSuffix,
                        style = MeloType.body.tabular().copy(fontSize = 12.5.sp),
                        color = theme.onSurfaceSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 1.dp),
                    )
                }
            }

            if (showShare) {
                PlaylistListeningShareBar(
                    shareFraction = detail.shareOfTotalTime,
                    theme = theme,
                )
            }

            if (theme.isLight && showTopTracks) {
                ShareCardHairlineDivider(theme = theme)
            }

            if (showTopTracks) {
                EntityTopTracksBlock(
                    heading = stringResource(Res.string.share_card_playlist_top_heading),
                    tracks = detail.topTracks,
                    maxItems = 4,
                    theme = theme,
                    compact = true,
                )
            }

            EntityPersonalLines(
                sinceEpochMs = null,
                recordDay = null,
                peakHour = null,
                peakWeekdays = detail.peakWeekdays,
                fields = fields,
                useUtcDates = true,
                theme = theme,
                includeSinceLine = false,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (showRank) {
                EntityRankPill(tab = RankingTab.PLAYLISTS, rank = rank, theme = theme)
            }
            ShareCardMeloFooter(
                theme = theme,
                username = username,
                periodBadge = periodLabel,
                linkBadge = linkBadge,
                qrSize = 58.dp,
            )
        }
    }
}

@Composable
private fun PlaylistCardSquare(
    detail: PlaylistStatsDetail,
    title: String,
    eyebrow: String,
    trackCountSubtitle: String?,
    rank: Int?,
    fields: Set<ShareEntityField>,
    theme: ShareCardTheme,
    artwork: ImageBitmap?,
    username: String?,
    linkBadge: ShareCardLinkBadge?,
) {
    val showHours = ShareEntityField.HOURS in fields
    val showShare = ShareEntityField.PLAYLIST_SHARE_PERCENT in fields
    val showTopTracks = ShareEntityField.TOP_TRACKS in fields && detail.topTracks.isNotEmpty()
    val showRank = ShareEntityField.RANK_POSITION in fields && rank != null

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ShareCardArtworkTile(
                bitmap = artwork,
                title = title,
                theme = theme,
                size = 68.dp,
                shape = RoundedCornerShape(14.dp),
                showGlow = true,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = eyebrow,
                    style = MeloType.labelSmall.copy(letterSpacing = 1.1.sp, fontSize = 9.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = theme.onSurfaceSecondary,
                )
                Text(
                    text = title,
                    style = MeloType.titleMedium.copy(fontSize = 19.sp),
                    fontWeight = FontWeight.Black,
                    color = theme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (trackCountSubtitle != null) {
                    Text(
                        text = trackCountSubtitle,
                        style = MeloType.labelSmall.tabular().copy(fontSize = 11.sp),
                        color = theme.onSurfaceSecondary,
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (showHours) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = formatShareHours(detail.totalMs),
                        style = MeloType.titleLarge.tabular().copy(fontSize = 34.sp, lineHeight = 36.sp),
                        fontWeight = FontWeight.Black,
                        color = theme.onSurface,
                    )
                    Text(
                        text = stringResource(Res.string.share_card_hours_listened_suffix),
                        style = MeloType.body.copy(fontSize = 12.sp),
                        color = theme.onSurfaceSecondary,
                        modifier = Modifier.padding(bottom = 5.dp),
                    )
                }
            }
            if (showShare) {
                PlaylistListeningShareBar(shareFraction = detail.shareOfTotalTime, theme = theme)
            }
            if (showTopTracks) {
                EntityTopTracksBlock(
                    heading = "",
                    tracks = detail.topTracks,
                    maxItems = 3,
                    theme = theme,
                    compact = true,
                )
            } else {
                EntityPersonalLines(
                    sinceEpochMs = null,
                    recordDay = null,
                    peakHour = null,
                    peakWeekdays = detail.peakWeekdays,
                    fields = fields,
                    useUtcDates = true,
                    theme = theme,
                    includeSinceLine = false,
                )
            }
        }

        ShareCardMeloFooter(
            theme = theme,
            username = username,
            linkBadge = linkBadge,
            qrSize = 50.dp,
            trailing =
                if (showRank) {
                    { EntityRankPill(tab = RankingTab.PLAYLISTS, rank = rank, theme = theme) }
                } else {
                    null
                },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaylistCardLandscape(
    detail: PlaylistStatsDetail,
    title: String,
    eyebrow: String,
    trackCountSubtitle: String?,
    rank: Int?,
    fields: Set<ShareEntityField>,
    theme: ShareCardTheme,
    artwork: ImageBitmap?,
    username: String?,
    linkBadge: ShareCardLinkBadge?,
) {
    val showHours = ShareEntityField.HOURS in fields
    val showShare = ShareEntityField.PLAYLIST_SHARE_PERCENT in fields
    val showTopTracks = ShareEntityField.TOP_TRACKS in fields && detail.topTracks.isNotEmpty()
    val showRank = ShareEntityField.RANK_POSITION in fields && rank != null
    val weekdaysShort = stringResource(Res.string.stats_weekdays_short).split(",")
    val peakDaysLabel =
        if (ShareEntityField.PLAYLIST_PEAK_DAYS in fields && detail.peakWeekdays.isNotEmpty()) {
            formatWeekdayList(detail.peakWeekdays, weekdaysShort)
                .takeIf { it.isNotBlank() }
                ?.let { stringResource(Res.string.share_card_playlist_peak_days_chip, it) }
        } else {
            null
        }

    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        Column(
            modifier = Modifier.width(210.dp).fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            ShareCardArtworkTile(
                bitmap = artwork,
                title = title,
                theme = theme,
                size = 188.dp,
                shape = RoundedCornerShape(18.dp),
                showGlow = true,
            )
            ShareCardMeloFooter(
                theme = theme,
                username = username,
                linkBadge = linkBadge,
                qrSize = 50.dp,
            )
        }

        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = eyebrow,
                    style = MeloType.labelSmall.copy(letterSpacing = 1.3.sp, fontSize = 10.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = theme.onSurfaceSecondary,
                )
                Text(
                    text = title,
                    style = MeloType.titleLarge.copy(fontSize = 23.sp),
                    fontWeight = FontWeight.Black,
                    color = theme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (trackCountSubtitle != null) {
                    Text(
                        text = trackCountSubtitle,
                        style = MeloType.body.tabular().copy(fontSize = 12.sp),
                        color = theme.onSurfaceSecondary,
                    )
                }
            }

            if (showHours) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = formatShareHours(detail.totalMs),
                        style = MeloType.titleLarge.tabular().copy(fontSize = 34.sp, lineHeight = 36.sp),
                        fontWeight = FontWeight.Black,
                        color = theme.onSurface,
                    )
                    Text(
                        text = stringResource(Res.string.share_card_hours_listened_suffix),
                        style = MeloType.body.copy(fontSize = 12.sp),
                        color = theme.onSurfaceSecondary,
                        modifier = Modifier.padding(bottom = 5.dp),
                    )
                }
            }

            if (showShare) {
                PlaylistListeningShareBar(shareFraction = detail.shareOfTotalTime, theme = theme)
            }

            if (showTopTracks) {
                EntityTopTracksBlock(
                    heading = "",
                    tracks = detail.topTracks,
                    maxItems = 3,
                    theme = theme,
                    compact = true,
                )
            }

            if (showRank || peakDaysLabel != null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (showRank) {
                        EntityRankPill(tab = RankingTab.PLAYLISTS, rank = rank, theme = theme)
                    }
                    if (peakDaysLabel != null) {
                        EntityMutedPill(
                            text = peakDaysLabel,
                            theme = theme,
                            icon = Icons.Default.Event,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistListeningShareBar(
    shareFraction: Float,
    theme: ShareCardTheme,
) {
    val clamped = shareFraction.coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.share_card_playlist_share_label),
                style = MeloType.labelSmall.copy(fontSize = 11.sp),
                color = theme.onSurfaceSecondary,
            )
            Text(
                text = formatPercentSpaced(clamped),
                style = MeloType.labelSmall.tabular().copy(fontSize = 11.sp),
                fontWeight = FontWeight.Bold,
                color = theme.onSurface,
            )
        }
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(theme.barTrack),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(clamped.coerceAtLeast(0.04f))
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

@Composable
private fun resolvePlaylistTrackCountLabel(
    detail: PlaylistStatsDetail,
    fields: Set<ShareEntityField>,
): String? {
    if (ShareEntityField.PLAYLIST_TRACK_COUNT !in fields) return null
    return when {
        detail.totalPlaylistTracks > 0 ->
            stringResource(Res.string.share_card_playlist_tracks_count, formatGroupedInt(detail.totalPlaylistTracks))

        detail.distinctTracksPlayed > 0 ->
            stringResource(
                Res.string.share_card_playlist_tracks_listened,
                formatGroupedInt(detail.distinctTracksPlayed),
            )

        else -> null
    }
}
