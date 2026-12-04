@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.wrapped.cards

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.WrappedPlaylistStat
import com.github.adriianh.core.domain.model.WrappedSummary
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.wrapped_playlists_coverage_label
import com.github.adriianh.melo.resources.wrapped_playlists_coverage_ratio
import com.github.adriianh.melo.resources.wrapped_playlists_days_label
import com.github.adriianh.melo.resources.wrapped_playlists_empty
import com.github.adriianh.melo.resources.wrapped_playlists_eyebrow
import com.github.adriianh.melo.resources.wrapped_playlists_rank_one
import com.github.adriianh.melo.resources.wrapped_playlists_title
import com.github.adriianh.melo.resources.wrapped_playlists_tracks_heard
import com.github.adriianh.melo.resources.wrapped_share_this_card_cta
import com.github.adriianh.melo.resources.wrapped_stat_plays
import com.github.adriianh.melo.resources.wrapped_weekdays_full
import com.github.adriianh.melo.ui.wrapped.WrappedArtworkFrame
import com.github.adriianh.melo.ui.wrapped.WrappedColors
import com.github.adriianh.melo.ui.wrapped.WrappedSurfaceCard
import com.github.adriianh.melo.ui.wrapped.formatHoursMinutesShort
import com.github.adriianh.melo.ui.wrapped.formatSpaceGroupedInt
import com.github.adriianh.melo.ui.wrapped.formatWeekdayList
import com.github.adriianh.melo.ui.wrapped.tabular
import com.github.adriianh.melo.ui.wrapped.wrappedMobileBackgroundBrush
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val MS_PER_HOUR = 3_600_000L

@Composable
internal fun WrappedTopPlaylistsCard(
    modifier: Modifier = Modifier,
    summary: WrappedSummary,
    isActive: Boolean = true,
    reduceMotion: Boolean = false,
    onShareCard: () -> Unit = {},
) {
    val eyebrow = stringResource(Res.string.wrapped_playlists_eyebrow)
    val title = stringResource(Res.string.wrapped_playlists_title)
    val shareCta = stringResource(Res.string.wrapped_share_this_card_cta)
    val weekdays = stringResource(Res.string.wrapped_weekdays_full).split(",")
    val playlists = summary.topPlaylists.take(3)
    val reveal = rememberWrappedRevealProgress(isActive = isActive, reduceMotion = reduceMotion, key = summary.year)

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(wrappedMobileBackgroundBrush(topAccent = WrappedColors.AccentYellow)),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(top = 96.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = 0f, endFraction = 0.45f),
            ) {
                Text(
                    text = eyebrow,
                    style = MeloType.labelMedium,
                    color = WrappedColors.AccentYellow,
                )
                Text(
                    text = title,
                    style = MeloType.titleLarge.copy(fontSize = 26.sp, lineHeight = 32.sp),
                    fontWeight = FontWeight.Bold,
                    color = WrappedColors.TextPrimary,
                )
            }

            if (playlists.isEmpty()) {
                WrappedSurfaceCard(cornerRadius = 20.dp, contentPadding = 20.dp) {
                    Text(
                        text = stringResource(Res.string.wrapped_playlists_empty),
                        style = MeloType.body,
                        color = WrappedColors.TextSecondary,
                    )
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = 0.16f, endFraction = 0.80f),
                ) {
                    HeroPlaylistCard(
                        playlist = playlists.first(),
                        weekdays = weekdays,
                    )
                    playlists.drop(1).forEachIndexed { idx, playlist ->
                        SecondaryPlaylistRow(
                            rank = idx + 2,
                            playlist = playlist,
                            weekdays = weekdays,
                        )
                    }
                }
            }

            Button(
                onClick = onShareCard,
                shape = RoundedCornerShape(999.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = WrappedColors.AccentYellow,
                        contentColor = WrappedColors.OnAccent,
                    ),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .wrappedStaggeredReveal(reveal, startFraction = 0.48f, endFraction = 1f),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = shareCta, style = MeloType.body, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun HeroPlaylistCard(
    playlist: WrappedPlaylistStat,
    weekdays: List<String>,
) {
    val sharePct = (playlist.shareFraction * 100f).roundToInt().coerceIn(0, 100)
    val playsLabel = stringResource(Res.string.wrapped_stat_plays).lowercase()
    val totalTracks = playlist.totalPlaylistTracks
    val coverageFraction =
        if (totalTracks != null && totalTracks > 0) {
            (playlist.distinctTracksPlayed.toFloat() / totalTracks.toFloat()).coerceIn(0f, 1f)
        } else {
            null
        }
    val daysText = formatWeekdayList(playlist.peakWeekdays, weekdays)

    WrappedSurfaceCard(
        borderColor = WrappedColors.AccentYellow.copy(alpha = 0.55f),
        cornerRadius = 20.dp,
        contentPadding = 16.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                WrappedArtworkFrame(
                    url = playlist.artworkUrl,
                    size = 76.dp,
                    shape = RoundedCornerShape(10.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.wrapped_playlists_rank_one, sharePct),
                        style = MeloType.labelSmall.tabular(),
                        fontWeight = FontWeight.SemiBold,
                        color = WrappedColors.AccentYellow,
                    )
                    Text(
                        text = playlist.name,
                        style = MeloType.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = WrappedColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val metaText =
                        "${formatHoursMinutesShort(playlist.totalMs)} · " +
                            "${formatSpaceGroupedInt(playlist.playCount)} $playsLabel"
                    Text(
                        text = metaText,
                        style = MeloType.labelMedium.tabular(),
                        color = WrappedColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(Res.string.wrapped_playlists_coverage_label),
                        style = MeloType.labelSmall,
                        color = WrappedColors.TextSecondary,
                    )
                    val rightLabel =
                        if (coverageFraction != null && totalTracks != null) {
                            stringResource(
                                Res.string.wrapped_playlists_coverage_ratio,
                                (coverageFraction * 100f).roundToInt(),
                                playlist.distinctTracksPlayed,
                                totalTracks,
                            )
                        } else {
                            stringResource(Res.string.wrapped_playlists_tracks_heard, playlist.distinctTracksPlayed)
                        }
                    Text(
                        text = rightLabel,
                        style = MeloType.labelSmall.tabular(),
                        fontWeight = FontWeight.SemiBold,
                        color = WrappedColors.AccentYellow,
                    )
                }
                if (coverageFraction != null) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(WrappedColors.Background),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth(coverageFraction.coerceAtLeast(0.04f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(WrappedColors.AccentYellow),
                        )
                    }
                }
            }

            if (daysText.isNotBlank()) {
                HorizontalDivider(color = WrappedColors.BorderSubtle)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.wrapped_playlists_days_label),
                        style = MeloType.labelMedium,
                        color = WrappedColors.TextSecondary,
                    )
                    Text(
                        text = daysText,
                        style = MeloType.body,
                        fontWeight = FontWeight.Bold,
                        color = WrappedColors.TextPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun SecondaryPlaylistRow(
    rank: Int,
    playlist: WrappedPlaylistStat,
    weekdays: List<String>,
) {
    val hours = (playlist.totalMs / MS_PER_HOUR).toInt().coerceAtLeast(1)
    val days = formatWeekdayList(playlist.peakWeekdays, weekdays)
    val totalTracks = playlist.totalPlaylistTracks
    val coverageText =
        if (totalTracks != null && totalTracks > 0) {
            val pct = ((playlist.distinctTracksPlayed.toFloat() / totalTracks.toFloat()) * 100f).roundToInt()
            "$pct % cobertura"
        } else {
            stringResource(Res.string.wrapped_playlists_tracks_heard, playlist.distinctTracksPlayed)
        }
    val subLine = if (days.isNotBlank()) "$days · $coverageText" else coverageText

    WrappedSurfaceCard(cornerRadius = 12.dp, contentPadding = 12.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = rank.toString(),
                style = MeloType.titleSmall.tabular(),
                fontWeight = FontWeight.Bold,
                color = WrappedColors.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = playlist.name,
                    style = MeloType.body,
                    fontWeight = FontWeight.Bold,
                    color = WrappedColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subLine,
                    style = MeloType.labelMedium,
                    color = WrappedColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "$hours h",
                style = MeloType.body.tabular(),
                color = WrappedColors.TextSecondary,
            )
        }
    }
}
