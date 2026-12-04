@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.wrapped.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.WrappedSummary
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.wrapped_albums_discovery_label
import com.github.adriianh.melo.resources.wrapped_albums_empty
import com.github.adriianh.melo.resources.wrapped_albums_eyebrow
import com.github.adriianh.melo.resources.wrapped_albums_new_artists
import com.github.adriianh.melo.resources.wrapped_albums_repeat_artists
import com.github.adriianh.melo.resources.wrapped_albums_title
import com.github.adriianh.melo.resources.wrapped_bookends_avg_duration
import com.github.adriianh.melo.resources.wrapped_bookends_eyebrow
import com.github.adriianh.melo.resources.wrapped_bookends_first_track
import com.github.adriianh.melo.resources.wrapped_bookends_last_track
import com.github.adriianh.melo.resources.wrapped_bookends_loop_count
import com.github.adriianh.melo.resources.wrapped_bookends_loop_label
import com.github.adriianh.melo.resources.wrapped_bookends_most_musical_day
import com.github.adriianh.melo.resources.wrapped_bookends_title
import com.github.adriianh.melo.resources.wrapped_bookends_typical_skip
import com.github.adriianh.melo.resources.wrapped_habits_eyebrow
import com.github.adriianh.melo.resources.wrapped_habits_heatmap_label
import com.github.adriianh.melo.resources.wrapped_habits_offline_hours
import com.github.adriianh.melo.resources.wrapped_habits_offline_label
import com.github.adriianh.melo.resources.wrapped_habits_skip_curious
import com.github.adriianh.melo.resources.wrapped_habits_skip_label
import com.github.adriianh.melo.resources.wrapped_habits_skip_loyal
import com.github.adriianh.melo.resources.wrapped_months_full
import com.github.adriianh.melo.resources.wrapped_playlists_empty
import com.github.adriianh.melo.resources.wrapped_playlists_rank_one
import com.github.adriianh.melo.resources.wrapped_stat_artists
import com.github.adriianh.melo.resources.wrapped_weekdays_full
import com.github.adriianh.melo.resources.wrapped_weekdays_initials
import com.github.adriianh.melo.ui.wrapped.WrappedArtworkFrame
import com.github.adriianh.melo.ui.wrapped.WrappedCardTheme
import com.github.adriianh.melo.ui.wrapped.WrappedColors
import com.github.adriianh.melo.ui.wrapped.WrappedDiscoveryBar
import com.github.adriianh.melo.ui.wrapped.WrappedPalette
import com.github.adriianh.melo.ui.wrapped.WrappedSummaryConfig
import com.github.adriianh.melo.ui.wrapped.WrappedSummaryPreset
import com.github.adriianh.melo.ui.wrapped.WrappedSurfaceCard
import com.github.adriianh.melo.ui.wrapped.WrappedWeeklyHeatmap
import com.github.adriianh.melo.ui.wrapped.archetypeLabelResource
import com.github.adriianh.melo.ui.wrapped.cards.WrappedAlbumProgressRow
import com.github.adriianh.melo.ui.wrapped.cards.WrappedSummaryColorBar
import com.github.adriianh.melo.ui.wrapped.cards.WrappedSummaryVisualCard
import com.github.adriianh.melo.ui.wrapped.cards.rememberWrappedRevealProgress
import com.github.adriianh.melo.ui.wrapped.cards.wrappedStaggeredReveal
import com.github.adriianh.melo.ui.wrapped.formatClockSeconds
import com.github.adriianh.melo.ui.wrapped.formatHoursMinutesShort
import com.github.adriianh.melo.ui.wrapped.formatIsoDateReadable
import com.github.adriianh.melo.ui.wrapped.formatMinutesSeconds
import com.github.adriianh.melo.ui.wrapped.formatPercentSpaced
import com.github.adriianh.melo.ui.wrapped.formatSpaceGroupedInt
import com.github.adriianh.melo.ui.wrapped.formatWeekdayList
import com.github.adriianh.melo.ui.wrapped.tabular
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val MS_PER_HOUR = 3_600_000L

@Composable
internal fun WrappedDesktopHabitsView(
    summary: WrappedSummary,
    reduceMotion: Boolean = false,
) {
    val archetypeTitle = stringResource(archetypeLabelResource(summary.archetype))
    val weekdayInitials = stringResource(Res.string.wrapped_weekdays_initials).split(",")
    val offlineFrac =
        if (summary.totalMs > 0L) (summary.offlineMs.toFloat() / summary.totalMs.toFloat()).coerceIn(0f, 1f) else 0f
    val discovery = summary.newVsRepeatArtists
    val reveal = rememberWrappedRevealProgress(isActive = true, reduceMotion = reduceMotion, key = summary.year)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(28.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .wrappedStaggeredReveal(reveal, startFraction = 0f, endFraction = 0.58f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(Res.string.wrapped_habits_eyebrow),
                    style = MeloType.labelMedium,
                    color = WrappedColors.AccentSky,
                )
                Text(
                    text = archetypeTitle,
                    style = MeloType.titleLarge.copy(fontSize = 28.sp, lineHeight = 34.sp),
                    fontWeight = FontWeight.Bold,
                    color = WrappedColors.TextPrimary,
                )
                Text(
                    text = "Con ${formatPercentSpaced(
                        offlineFrac,
                    )} de escucha sin conexión y ${formatPercentSpaced(summary.skipRate)} de saltos.",
                    style = MeloType.body.tabular(),
                    color = WrappedColors.TextSecondary,
                )
            }

            WrappedSurfaceCard(
                containerColor = WrappedColors.Background.copy(alpha = 0.70f),
                cornerRadius = 18.dp,
                contentPadding = 16.dp,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(Res.string.wrapped_habits_heatmap_label),
                            style = MeloType.labelSmall,
                            color = WrappedColors.TextSecondary,
                        )
                        Text(
                            text = "0h → 22h",
                            style = MeloType.labelSmall.tabular(),
                            color = WrappedColors.TextTertiary,
                        )
                    }
                    WrappedWeeklyHeatmap(
                        heatmap = summary.heatmap,
                        accent = WrappedColors.AccentSky,
                        weekdayInitials = weekdayInitials,
                        cellHeight = 16.dp,
                        animationProgress = reveal,
                    )
                }
            }
        }

        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .wrappedStaggeredReveal(reveal, startFraction = 0.18f, endFraction = 0.85f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Top 3 álbumes y cobertura",
                style = MeloType.labelMedium,
                color = WrappedColors.AccentPink,
            )
            if (summary.topAlbums.isEmpty()) {
                WrappedSurfaceCard(
                    containerColor = WrappedColors.Background.copy(alpha = 0.70f),
                    cornerRadius = 18.dp,
                    contentPadding = 16.dp,
                ) {
                    Text(
                        text = stringResource(Res.string.wrapped_albums_empty),
                        style = MeloType.body,
                        color = WrappedColors.TextSecondary,
                    )
                }
            } else {
                summary.topAlbums.take(3).forEachIndexed { idx, album ->
                    WrappedAlbumProgressRow(
                        rank = idx + 1,
                        album = album,
                        isFirst = idx == 0,
                        darkBackdrop = true,
                    )
                }
            }

            WrappedSurfaceCard(
                containerColor = WrappedColors.Background.copy(alpha = 0.70f),
                cornerRadius = 18.dp,
                contentPadding = 16.dp,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(Res.string.wrapped_albums_discovery_label),
                            style = MeloType.labelSmall,
                            color = WrappedColors.TextSecondary,
                        )
                        Text(
                            text = "${formatSpaceGroupedInt(
                                discovery.newArtists,
                            )} nuevos · ${formatSpaceGroupedInt(discovery.repeatArtists)} favoritos",
                            style = MeloType.labelSmall.tabular(),
                            color = WrappedColors.TextTertiary,
                        )
                    }
                    WrappedDiscoveryBar(
                        newArtists = discovery.newArtists,
                        repeatArtists = discovery.repeatArtists,
                        barHeight = 10.dp,
                        animationProgress = reveal,
                    )
                }
            }
        }
    }
}

@Composable
internal fun WrappedDesktopAlbumsView(
    summary: WrappedSummary,
    reduceMotion: Boolean = false,
) {
    val discovery = summary.newVsRepeatArtists
    val offlineFrac =
        if (summary.totalMs > 0L) (summary.offlineMs.toFloat() / summary.totalMs.toFloat()).coerceIn(0f, 1f) else 0f
    val offlineHours = (summary.offlineMs / MS_PER_HOUR).toInt()
    val skipHint =
        stringResource(
            if (summary.skipRate <= 0.15f) {
                Res.string.wrapped_habits_skip_loyal
            } else {
                Res.string.wrapped_habits_skip_curious
            },
        )
    val reveal = rememberWrappedRevealProgress(isActive = true, reduceMotion = reduceMotion, key = summary.year)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(28.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .wrappedStaggeredReveal(reveal, startFraction = 0f, endFraction = 0.58f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(Res.string.wrapped_albums_eyebrow),
                    style = MeloType.labelMedium,
                    color = WrappedColors.AccentPink,
                )
                Text(
                    text = stringResource(Res.string.wrapped_albums_title),
                    style = MeloType.titleLarge.copy(fontSize = 28.sp, lineHeight = 34.sp),
                    fontWeight = FontWeight.Bold,
                    color = WrappedColors.TextPrimary,
                )
            }
            if (summary.topAlbums.isEmpty()) {
                WrappedSurfaceCard(
                    containerColor = WrappedColors.Background.copy(alpha = 0.70f),
                    cornerRadius = 18.dp,
                    contentPadding = 16.dp,
                ) {
                    Text(
                        text = stringResource(Res.string.wrapped_albums_empty),
                        style = MeloType.body,
                        color = WrappedColors.TextSecondary,
                    )
                }
            } else {
                summary.topAlbums.take(3).forEachIndexed { idx, album ->
                    WrappedAlbumProgressRow(
                        rank = idx + 1,
                        album = album,
                        isFirst = idx == 0,
                        darkBackdrop = true,
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            WrappedSurfaceCard(
                containerColor = WrappedColors.Background.copy(alpha = 0.70f),
                cornerRadius = 20.dp,
                contentPadding = 22.dp,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(Res.string.wrapped_albums_discovery_label),
                            style = MeloType.labelMedium,
                            color = WrappedColors.TextSecondary,
                        )
                        Text(
                            text = "${formatSpaceGroupedInt(
                                summary.distinctArtists,
                            )} ${stringResource(Res.string.wrapped_stat_artists).lowercase()}",
                            style = MeloType.labelMedium.tabular(),
                            color = WrappedColors.TextTertiary,
                        )
                    }
                    WrappedDiscoveryBar(
                        newArtists = discovery.newArtists,
                        repeatArtists = discovery.repeatArtists,
                        barHeight = 12.dp,
                        animationProgress = reveal,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = formatSpaceGroupedInt(discovery.newArtists),
                                style = MeloType.titleLarge.copy(fontSize = 40.sp, lineHeight = 44.sp).tabular(),
                                fontWeight = FontWeight.ExtraBold,
                                color = WrappedColors.AccentPink,
                            )
                            Text(
                                text = stringResource(Res.string.wrapped_albums_new_artists),
                                style = MeloType.body,
                                color = WrappedColors.TextSecondary,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formatSpaceGroupedInt(discovery.repeatArtists),
                                style = MeloType.titleLarge.copy(fontSize = 40.sp, lineHeight = 44.sp).tabular(),
                                fontWeight = FontWeight.ExtraBold,
                                color = WrappedColors.AccentYellow,
                            )
                            Text(
                                text = stringResource(Res.string.wrapped_albums_repeat_artists),
                                style = MeloType.body,
                                color = WrappedColors.TextSecondary,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                WrappedSurfaceCard(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    containerColor = WrappedColors.Background.copy(alpha = 0.70f),
                    cornerRadius = 18.dp,
                    contentPadding = 16.dp,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(Res.string.wrapped_habits_offline_label),
                            style = MeloType.labelSmall,
                            color = WrappedColors.TextTertiary,
                        )
                        Text(
                            text = formatPercentSpaced(offlineFrac),
                            style = MeloType.titleLarge.copy(fontSize = 28.sp).tabular(),
                            fontWeight = FontWeight.Bold,
                            color = WrappedColors.TextPrimary,
                        )
                        Text(
                            text =
                                stringResource(
                                    Res.string.wrapped_habits_offline_hours,
                                    formatSpaceGroupedInt(offlineHours),
                                ),
                            style = MeloType.labelMedium.tabular(),
                            color = WrappedColors.TextSecondary,
                        )
                    }
                }

                WrappedSurfaceCard(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    containerColor = WrappedColors.Background.copy(alpha = 0.70f),
                    cornerRadius = 18.dp,
                    contentPadding = 16.dp,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = stringResource(Res.string.wrapped_habits_skip_label),
                            style = MeloType.labelSmall,
                            color = WrappedColors.TextTertiary,
                        )
                        Text(
                            text = formatPercentSpaced(summary.skipRate),
                            style = MeloType.titleLarge.copy(fontSize = 28.sp).tabular(),
                            fontWeight = FontWeight.Bold,
                            color = WrappedColors.TextPrimary,
                        )
                        Text(
                            text = skipHint,
                            style = MeloType.labelMedium,
                            color = WrappedColors.TextSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun WrappedDesktopBookendsView(
    summary: WrappedSummary,
    reduceMotion: Boolean = false,
) {
    val monthNames = stringResource(Res.string.wrapped_months_full).split(",")
    val first = summary.firstTrackOfYear
    val last = summary.lastTrackOfYear
    val dayRecord = summary.mostMusicalDay
    val loop = summary.maxSingleDayLoop
    val reveal = rememberWrappedRevealProgress(isActive = true, reduceMotion = reduceMotion, key = summary.year)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(28.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .wrappedStaggeredReveal(reveal, startFraction = 0f, endFraction = 0.58f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(Res.string.wrapped_bookends_eyebrow),
                    style = MeloType.labelMedium,
                    color = WrappedColors.AccentYellow,
                )
                Text(
                    text = stringResource(Res.string.wrapped_bookends_title),
                    style = MeloType.titleLarge.copy(fontSize = 28.sp, lineHeight = 34.sp),
                    fontWeight = FontWeight.Bold,
                    color = WrappedColors.TextPrimary,
                )
            }

            WrappedSurfaceCard(
                containerColor = WrappedColors.Background.copy(alpha = 0.70f),
                cornerRadius = 20.dp,
                contentPadding = 22.dp,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(WrappedColors.QueueContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WbTwilight,
                                contentDescription = null,
                                tint = WrappedColors.OnQueueContainer,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            val d = formatIsoDateReadable(first?.localDateIso, monthNames)
                            Text(
                                text = stringResource(Res.string.wrapped_bookends_first_track, d.ifBlank { "—" }),
                                style = MeloType.labelSmall,
                                color = WrappedColors.TextTertiary,
                            )
                            Text(
                                text = first?.let { "${it.title} — ${it.artist}" } ?: "—",
                                style = MeloType.body.copy(fontSize = 15.sp),
                                fontWeight = FontWeight.Bold,
                                color = WrappedColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    HorizontalDivider(color = WrappedColors.BorderSubtle)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(WrappedColors.LikeContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NightsStay,
                                contentDescription = null,
                                tint = WrappedColors.OnLikeContainer,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            val d = formatIsoDateReadable(last?.localDateIso, monthNames)
                            Text(
                                text = stringResource(Res.string.wrapped_bookends_last_track, d.ifBlank { "—" }),
                                style = MeloType.labelSmall,
                                color = WrappedColors.TextTertiary,
                            )
                            Text(
                                text = last?.let { "${it.title} — ${it.artist}" } ?: "—",
                                style = MeloType.body.copy(fontSize = 15.sp),
                                fontWeight = FontWeight.Bold,
                                color = WrappedColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            WrappedSurfaceCard(
                containerColor = WrappedColors.Background.copy(alpha = 0.70f),
                borderColor = WrappedColors.AccentYellow.copy(alpha = 0.50f),
                cornerRadius = 20.dp,
                contentPadding = 22.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.wrapped_bookends_most_musical_day),
                            style = MeloType.labelMedium,
                            color = WrappedColors.TextTertiary,
                        )
                        val dayText =
                            if (dayRecord != null) {
                                "${formatIsoDateReadable(
                                    dayRecord.localDateIso,
                                    monthNames,
                                )} · ${formatHoursMinutesShort(dayRecord.totalMs)}"
                            } else {
                                "—"
                            }
                        Text(
                            text = dayText,
                            style = MeloType.titleLarge.copy(fontSize = 26.sp).tabular(),
                            fontWeight = FontWeight.Bold,
                            color = WrappedColors.AccentYellow,
                        )
                        summary.mostMusicalDayTopTrack?.takeIf { it.isNotBlank() }?.let { topTrack ->
                            Text(
                                text = "Sonó «$topTrack»",
                                style = MeloType.body,
                                color = WrappedColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        tint = WrappedColors.AccentYellow,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                WrappedSurfaceCard(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    containerColor = WrappedColors.Background.copy(alpha = 0.70f),
                    cornerRadius = 20.dp,
                    contentPadding = 20.dp,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(Res.string.wrapped_bookends_loop_label),
                            style = MeloType.labelMedium,
                            color = WrappedColors.TextTertiary,
                        )
                        Text(
                            text =
                                if (loop != null) {
                                    stringResource(Res.string.wrapped_bookends_loop_count, loop.playCount)
                                } else {
                                    "—"
                                },
                            style = MeloType.titleLarge.copy(fontSize = 24.sp).tabular(),
                            fontWeight = FontWeight.Bold,
                            color = WrappedColors.TextPrimary,
                        )
                        val loopSub =
                            if (loop != null) {
                                "${loop.title} (${formatIsoDateReadable(loop.localDateIso, monthNames, shortMonth = true)})"
                            } else {
                                "—"
                            }
                        Text(
                            text = loopSub,
                            style = MeloType.labelMedium,
                            color = WrappedColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                WrappedSurfaceCard(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    containerColor = WrappedColors.Background.copy(alpha = 0.70f),
                    cornerRadius = 20.dp,
                    contentPadding = 20.dp,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(Res.string.wrapped_bookends_avg_duration),
                            style = MeloType.labelMedium,
                            color = WrappedColors.TextTertiary,
                        )
                        Text(
                            text =
                                if (summary.avgTrackDurationMs > 0L) {
                                    formatMinutesSeconds(summary.avgTrackDurationMs)
                                } else {
                                    "—"
                                },
                            style = MeloType.titleLarge.copy(fontSize = 24.sp).tabular(),
                            fontWeight = FontWeight.Bold,
                            color = WrappedColors.TextPrimary,
                        )
                        val skipSub =
                            summary.typicalSkipAtMs?.let {
                                stringResource(Res.string.wrapped_bookends_typical_skip, formatClockSeconds(it))
                            } ?: "—"
                        Text(
                            text = skipSub,
                            style = MeloType.labelMedium.tabular(),
                            color = WrappedColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun WrappedDesktopPlaylistsSummaryView(
    summary: WrappedSummary,
    summaryTheme: WrappedCardTheme,
    summaryConfig: WrappedSummaryConfig,
    palette: WrappedPalette = WrappedPalette.default,
    selectedPreset: WrappedSummaryPreset = WrappedSummaryPreset.OBSIDIAN,
    customHue: Float = 260f,
    customDark: Boolean = true,
    reduceMotion: Boolean = false,
    onSelectPreset: (WrappedSummaryPreset) -> Unit = {},
    onOpenCustomizer: () -> Unit = {},
) {
    val monthNames = stringResource(Res.string.wrapped_months_full).split(",")
    val weekdays = stringResource(Res.string.wrapped_weekdays_full).split(",")
    val topPlaylist = summary.topPlaylists.firstOrNull()
    val first = summary.firstTrackOfYear
    val last = summary.lastTrackOfYear
    val dayRecord = summary.mostMusicalDay
    val reveal = rememberWrappedRevealProgress(isActive = true, reduceMotion = reduceMotion, key = summary.year)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(28.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .wrappedStaggeredReveal(reveal, startFraction = 0f, endFraction = 0.58f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (topPlaylist != null) {
                val sharePct = (topPlaylist.shareFraction * 100f).roundToInt().coerceIn(0, 100)
                val hours = (topPlaylist.totalMs / MS_PER_HOUR).toInt().coerceAtLeast(1)
                val totalTracks = topPlaylist.totalPlaylistTracks
                val covText =
                    if (totalTracks != null && totalTracks > 0) {
                        val covRatio = topPlaylist.distinctTracksPlayed.toFloat() / totalTracks.toFloat()
                        val covPct = (covRatio * 100f).roundToInt()
                        " · $covPct % cobertura"
                    } else {
                        ""
                    }
                val daysText = formatWeekdayList(topPlaylist.peakWeekdays, weekdays)
                val daysPart = if (daysText.isNotBlank()) " · $daysText" else ""

                WrappedSurfaceCard(
                    containerColor = WrappedColors.Background.copy(alpha = 0.70f),
                    borderColor = WrappedColors.AccentYellow.copy(alpha = 0.50f),
                    cornerRadius = 20.dp,
                    contentPadding = 16.dp,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        WrappedArtworkFrame(
                            url = topPlaylist.artworkUrl,
                            size = 64.dp,
                            shape = RoundedCornerShape(10.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(Res.string.wrapped_playlists_rank_one, sharePct),
                                style = MeloType.labelSmall.tabular(),
                                color = WrappedColors.AccentYellow,
                            )
                            Text(
                                text = topPlaylist.name,
                                style = MeloType.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = WrappedColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "$hours h$covText$daysPart",
                                style = MeloType.labelMedium.tabular(),
                                color = WrappedColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            } else {
                WrappedSurfaceCard(
                    containerColor = WrappedColors.Background.copy(alpha = 0.70f),
                    cornerRadius = 20.dp,
                    contentPadding = 16.dp,
                ) {
                    Text(
                        text = stringResource(Res.string.wrapped_playlists_empty),
                        style = MeloType.body,
                        color = WrappedColors.TextSecondary,
                    )
                }
            }

            WrappedSurfaceCard(
                containerColor = WrappedColors.Background.copy(alpha = 0.70f),
                cornerRadius = 20.dp,
                contentPadding = 16.dp,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(Res.string.wrapped_bookends_eyebrow),
                        style = MeloType.labelSmall,
                        color = WrappedColors.TextTertiary,
                    )
                    val firstLabel =
                        "${formatIsoDateReadable(first?.localDateIso, monthNames, shortMonth = true)} · Primer tema"
                    BookendRow(
                        label = firstLabel,
                        value = first?.let { "${it.title} — ${it.artist}" } ?: "—",
                    )
                    val lastLabel =
                        "${formatIsoDateReadable(last?.localDateIso, monthNames, shortMonth = true)} · Último tema"
                    BookendRow(
                        label = lastLabel,
                        value = last?.let { "${it.title} — ${it.artist}" } ?: "—",
                    )
                    HorizontalDivider(color = WrappedColors.BorderSubtle)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(Res.string.wrapped_bookends_most_musical_day),
                            style = MeloType.labelMedium,
                            color = WrappedColors.TextSecondary,
                        )
                        val dayValue =
                            if (dayRecord != null) {
                                "${formatIsoDateReadable(
                                    dayRecord.localDateIso,
                                    monthNames,
                                )} · ${formatHoursMinutesShort(dayRecord.totalMs)}"
                            } else {
                                "—"
                            }
                        Text(
                            text = dayValue,
                            style = MeloType.body.tabular(),
                            fontWeight = FontWeight.Bold,
                            color = WrappedColors.AccentYellow,
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            WrappedSummaryVisualCard(
                summary = summary,
                theme = summaryTheme,
                config = summaryConfig,
                modifier = Modifier.fillMaxWidth(),
            )
            WrappedSummaryColorBar(
                palette = palette,
                selectedPreset = selectedPreset,
                customHue = customHue,
                customDark = customDark,
                onSelectPreset = onSelectPreset,
                onOpenCustomizer = onOpenCustomizer,
            )
        }
    }
}

@Composable
private fun BookendRow(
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
            style = MeloType.labelMedium,
            color = WrappedColors.TextSecondary,
        )
        Text(
            text = value,
            style = MeloType.body,
            fontWeight = FontWeight.Bold,
            color = WrappedColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
