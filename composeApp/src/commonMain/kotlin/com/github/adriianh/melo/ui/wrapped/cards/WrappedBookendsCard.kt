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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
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
import com.github.adriianh.melo.resources.wrapped_bookends_avg_duration
import com.github.adriianh.melo.resources.wrapped_bookends_eyebrow
import com.github.adriianh.melo.resources.wrapped_bookends_first_track
import com.github.adriianh.melo.resources.wrapped_bookends_last_track
import com.github.adriianh.melo.resources.wrapped_bookends_longest_track
import com.github.adriianh.melo.resources.wrapped_bookends_loop_count
import com.github.adriianh.melo.resources.wrapped_bookends_loop_label
import com.github.adriianh.melo.resources.wrapped_bookends_most_musical_day
import com.github.adriianh.melo.resources.wrapped_bookends_title
import com.github.adriianh.melo.resources.wrapped_bookends_typical_skip
import com.github.adriianh.melo.resources.wrapped_months_full
import com.github.adriianh.melo.ui.wrapped.WrappedColors
import com.github.adriianh.melo.ui.wrapped.WrappedSurfaceCard
import com.github.adriianh.melo.ui.wrapped.formatClockSeconds
import com.github.adriianh.melo.ui.wrapped.formatHoursMinutesShort
import com.github.adriianh.melo.ui.wrapped.formatIsoDateReadable
import com.github.adriianh.melo.ui.wrapped.formatMinutesSeconds
import com.github.adriianh.melo.ui.wrapped.tabular
import com.github.adriianh.melo.ui.wrapped.wrappedMobileBackgroundBrush
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun WrappedBookendsCard(
    modifier: Modifier = Modifier,
    summary: WrappedSummary,
    isActive: Boolean = true,
    reduceMotion: Boolean = false,
) {
    val monthNames = stringResource(Res.string.wrapped_months_full).split(",")
    val first = summary.firstTrackOfYear
    val last = summary.lastTrackOfYear
    val dayRecord = summary.mostMusicalDay
    val loop = summary.maxSingleDayLoop
    val longest = summary.longestCompletedTrack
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
                    text = stringResource(Res.string.wrapped_bookends_eyebrow),
                    style = MeloType.labelMedium,
                    color = WrappedColors.AccentYellow,
                )
                Text(
                    text = stringResource(Res.string.wrapped_bookends_title),
                    style = MeloType.titleLarge.copy(fontSize = 26.sp, lineHeight = 32.sp),
                    fontWeight = FontWeight.Bold,
                    color = WrappedColors.TextPrimary,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                WrappedSurfaceCard(
                    cornerRadius = 20.dp,
                    contentPadding = 16.dp,
                    modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = 0.14f, endFraction = 0.65f),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(WrappedColors.QueueContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WbTwilight,
                                    contentDescription = null,
                                    tint = WrappedColors.OnQueueContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                val firstDate = formatIsoDateReadable(first?.localDateIso, monthNames)
                                val firstLabel =
                                    stringResource(
                                        Res.string.wrapped_bookends_first_track,
                                        firstDate.ifBlank { "—" },
                                    )
                                Text(
                                    text = firstLabel,
                                    style = MeloType.labelSmall,
                                    color = WrappedColors.TextTertiary,
                                )
                                Text(
                                    text = first?.let { "${it.title} — ${it.artist}" } ?: "—",
                                    style = MeloType.body,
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
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(WrappedColors.LikeContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.NightsStay,
                                    contentDescription = null,
                                    tint = WrappedColors.OnLikeContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                val lastDate = formatIsoDateReadable(last?.localDateIso, monthNames)
                                val lastLabel =
                                    stringResource(
                                        Res.string.wrapped_bookends_last_track,
                                        lastDate.ifBlank { "—" },
                                    )
                                Text(
                                    text = lastLabel,
                                    style = MeloType.labelSmall,
                                    color = WrappedColors.TextTertiary,
                                )
                                Text(
                                    text = last?.let { "${it.title} — ${it.artist}" } ?: "—",
                                    style = MeloType.body,
                                    fontWeight = FontWeight.Bold,
                                    color = WrappedColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                WrappedSurfaceCard(
                    borderColor = WrappedColors.AccentYellow.copy(alpha = 0.50f),
                    cornerRadius = 20.dp,
                    contentPadding = 16.dp,
                    modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = 0.28f, endFraction = 0.80f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(Res.string.wrapped_bookends_most_musical_day),
                                style = MeloType.labelSmall,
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
                                style = MeloType.titleMedium.tabular(),
                                fontWeight = FontWeight.Bold,
                                color = WrappedColors.AccentYellow,
                            )
                            summary.mostMusicalDayTopTrack?.takeIf { it.isNotBlank() }?.let { topTrack ->
                                Text(
                                    text = "Sonó «$topTrack»",
                                    style = MeloType.labelMedium,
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
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .wrappedStaggeredReveal(reveal, startFraction = 0.44f, endFraction = 1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    WrappedSurfaceCard(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        cornerRadius = 20.dp,
                        contentPadding = 14.dp,
                    ) {
                        Column(
                            modifier = Modifier.fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(Res.string.wrapped_bookends_loop_label),
                                style = MeloType.labelSmall,
                                color = WrappedColors.TextTertiary,
                            )
                            Text(
                                text =
                                    if (loop != null) {
                                        stringResource(Res.string.wrapped_bookends_loop_count, loop.playCount)
                                    } else {
                                        "—"
                                    },
                                style = MeloType.titleMedium.tabular(),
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
                                style = MeloType.labelSmall,
                                color = WrappedColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    WrappedSurfaceCard(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        cornerRadius = 20.dp,
                        contentPadding = 14.dp,
                    ) {
                        Column(
                            modifier = Modifier.fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(Res.string.wrapped_bookends_avg_duration),
                                style = MeloType.labelSmall,
                                color = WrappedColors.TextTertiary,
                            )
                            Text(
                                text =
                                    if (summary.avgTrackDurationMs > 0L) {
                                        formatMinutesSeconds(summary.avgTrackDurationMs)
                                    } else {
                                        "—"
                                    },
                                style = MeloType.titleMedium.tabular(),
                                fontWeight = FontWeight.Bold,
                                color = WrappedColors.TextPrimary,
                            )
                            val skipSub =
                                summary.typicalSkipAtMs?.let {
                                    stringResource(Res.string.wrapped_bookends_typical_skip, formatClockSeconds(it))
                                } ?: "—"
                            Text(
                                text = skipSub,
                                style = MeloType.labelSmall.tabular(),
                                color = WrappedColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            if (longest != null) {
                Text(
                    text =
                        stringResource(
                            Res.string.wrapped_bookends_longest_track,
                            longest.title,
                            formatMinutesSeconds(longest.durationMs),
                        ),
                    style = MeloType.labelMedium.tabular(),
                    color = WrappedColors.TextTertiary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
