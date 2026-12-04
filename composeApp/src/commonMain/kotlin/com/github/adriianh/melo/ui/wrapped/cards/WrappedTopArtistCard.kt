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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.github.adriianh.core.domain.model.RankDelta
import com.github.adriianh.core.domain.model.WrappedSummary
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.wrapped_artist_delta_down
import com.github.adriianh.melo.resources.wrapped_artist_delta_new
import com.github.adriianh.melo.resources.wrapped_artist_delta_same
import com.github.adriianh.melo.resources.wrapped_artist_delta_up
import com.github.adriianh.melo.resources.wrapped_artist_eyebrow
import com.github.adriianh.melo.resources.wrapped_artist_first_time
import com.github.adriianh.melo.resources.wrapped_artist_first_track
import com.github.adriianh.melo.resources.wrapped_artist_record_day
import com.github.adriianh.melo.resources.wrapped_artist_streak_days
import com.github.adriianh.melo.resources.wrapped_artist_streak_label
import com.github.adriianh.melo.resources.wrapped_artist_year_share
import com.github.adriianh.melo.resources.wrapped_months_full
import com.github.adriianh.melo.resources.wrapped_share_this_card_cta
import com.github.adriianh.melo.ui.wrapped.WrappedArtworkFrame
import com.github.adriianh.melo.ui.wrapped.WrappedColors
import com.github.adriianh.melo.ui.wrapped.WrappedSurfaceCard
import com.github.adriianh.melo.ui.wrapped.formatEpochUtcReadable
import com.github.adriianh.melo.ui.wrapped.formatIsoDateReadable
import com.github.adriianh.melo.ui.wrapped.formatSpaceGroupedInt
import com.github.adriianh.melo.ui.wrapped.tabular
import com.github.adriianh.melo.ui.wrapped.wrappedMobileBackgroundBrush
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val MS_PER_MINUTE = 60_000L

@Composable
internal fun WrappedTopArtistCard(
    modifier: Modifier = Modifier,
    summary: WrappedSummary,
    isActive: Boolean = true,
    reduceMotion: Boolean = false,
    onShareCard: () -> Unit = {},
) {
    val highlight = summary.topArtistHighlight
    val fallbackArtist = summary.topArtists.firstOrNull()
    val artistName = highlight?.artistName ?: fallbackArtist?.artist ?: ""
    val artworkUrl = highlight?.artworkUrl ?: fallbackArtist?.artworkUrl
    val sharePct = ((highlight?.shareFraction ?: 0f) * 100f).roundToInt().coerceIn(0, 100)
    val monthNames = stringResource(Res.string.wrapped_months_full).split(",")
    val shareCta = stringResource(Res.string.wrapped_share_this_card_cta)
    val reveal = rememberWrappedRevealProgress(isActive = isActive, reduceMotion = reduceMotion, key = summary.year)

    val deltaText = highlight?.rankDelta?.let { formatRankDeltaLabel(it, summary.year) }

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
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .wrappedStaggeredReveal(reveal, startFraction = 0f, endFraction = 0.52f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(Res.string.wrapped_artist_eyebrow),
                    style = MeloType.labelMedium,
                    color = WrappedColors.TextSecondary,
                )
                Box(contentAlignment = Alignment.BottomCenter) {
                    WrappedArtworkFrame(
                        url = artworkUrl,
                        size = 136.dp,
                        shape = CircleShape,
                        borderColor = WrappedColors.AccentYellow,
                        borderWidth = 2.dp,
                    )
                    if (!deltaText.isNullOrBlank()) {
                        Row(
                            modifier =
                                Modifier
                                    .offset(y = 10.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(WrappedColors.AccentYellow)
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.TrendingUp,
                                contentDescription = null,
                                tint = WrappedColors.OnAccent,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = deltaText,
                                style = MeloType.labelSmall.tabular(),
                                fontWeight = FontWeight.Bold,
                                color = WrappedColors.OnAccent,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = artistName,
                    style = MeloType.titleLarge.copy(fontSize = 30.sp, lineHeight = 34.sp),
                    fontWeight = FontWeight.Black,
                    color = WrappedColors.TextPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(Res.string.wrapped_artist_year_share, sharePct),
                    style = MeloType.body.tabular(),
                    color = WrappedColors.TextSecondary,
                    textAlign = TextAlign.Center,
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = 0.22f, endFraction = 0.82f),
            ) {
                val streak = highlight?.longestStreak
                WrappedSurfaceCard(cornerRadius = 20.dp, contentPadding = 16.dp) {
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
                                text = stringResource(Res.string.wrapped_artist_streak_label),
                                style = MeloType.labelSmall,
                                color = WrappedColors.TextTertiary,
                            )
                            Text(
                                text =
                                    stringResource(
                                        Res.string.wrapped_artist_streak_days,
                                        (streak?.days ?: 0).coerceAtLeast(1),
                                    ),
                                style = MeloType.titleLarge.copy(fontSize = 24.sp).tabular(),
                                fontWeight = FontWeight.Bold,
                                color = WrappedColors.AccentYellow,
                            )
                            val startIso = formatIsoDateReadable(streak?.startDateIso, monthNames, shortMonth = true)
                            val endIso = formatIsoDateReadable(streak?.endDateIso, monthNames, shortMonth = true)
                            if (startIso.isNotBlank() && endIso.isNotBlank()) {
                                Text(
                                    text = "$startIso al $endIso",
                                    style = MeloType.labelMedium,
                                    color = WrappedColors.TextSecondary,
                                )
                            }
                        }
                        Box(
                            modifier =
                                Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(WrappedColors.AccentYellow.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocalFireDepartment,
                                contentDescription = null,
                                tint = WrappedColors.AccentYellow,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val firstDate = formatEpochUtcReadable(highlight?.firstPlayedUtc, monthNames, shortMonth = true)
                    WrappedSurfaceCard(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        cornerRadius = 20.dp,
                        contentPadding = 14.dp,
                    ) {
                        Column(
                            modifier = Modifier.fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = WrappedColors.TextTertiary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = stringResource(Res.string.wrapped_artist_first_time),
                                    style = MeloType.labelSmall,
                                    color = WrappedColors.TextTertiary,
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = firstDate.ifBlank { "—" },
                                    style = MeloType.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = WrappedColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                highlight?.firstTrackTitle?.takeIf { it.isNotBlank() }?.let { firstTitle ->
                                    Text(
                                        text = stringResource(Res.string.wrapped_artist_first_track, firstTitle),
                                        style = MeloType.labelSmall,
                                        color = WrappedColors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    val record = highlight?.recordDay
                    val recordMins = ((record?.totalMs ?: 0L) / MS_PER_MINUTE).toInt()
                    val recordDate = formatIsoDateReadable(record?.localDateIso, monthNames)
                    WrappedSurfaceCard(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        cornerRadius = 20.dp,
                        contentPadding = 14.dp,
                    ) {
                        Column(
                            modifier = Modifier.fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Bolt,
                                    contentDescription = null,
                                    tint = WrappedColors.TextTertiary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = stringResource(Res.string.wrapped_artist_record_day),
                                    style = MeloType.labelSmall,
                                    color = WrappedColors.TextTertiary,
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (recordMins > 0) "${formatSpaceGroupedInt(recordMins)} min" else "—",
                                    style = MeloType.titleSmall.tabular(),
                                    fontWeight = FontWeight.Bold,
                                    color = WrappedColors.TextPrimary,
                                    maxLines = 1,
                                )
                                Text(
                                    text = recordDate.ifBlank { "—" },
                                    style = MeloType.labelSmall,
                                    color = WrappedColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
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
                        .wrappedStaggeredReveal(reveal, startFraction = 0.50f, endFraction = 1f),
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
internal fun formatRankDeltaLabel(
    delta: RankDelta,
    year: Int,
): String? {
    val prevYear = year - 1
    return when (delta) {
        is RankDelta.Up -> stringResource(Res.string.wrapped_artist_delta_up, delta.positions, prevYear)
        is RankDelta.Down -> stringResource(Res.string.wrapped_artist_delta_down, delta.positions, prevYear)
        RankDelta.Same -> stringResource(Res.string.wrapped_artist_delta_same, prevYear)
        RankDelta.New -> stringResource(Res.string.wrapped_artist_delta_new, year)
        RankDelta.None -> null
    }
}
