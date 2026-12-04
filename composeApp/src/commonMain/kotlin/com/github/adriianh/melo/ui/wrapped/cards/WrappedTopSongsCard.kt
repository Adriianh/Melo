@file:Suppress(
    "CyclomaticComplexMethod",
    "FunctionNaming",
    "LongMethod",
    "UnusedParameter",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.wrapped.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.TrackStat
import com.github.adriianh.core.domain.model.WrappedSummary
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.wrapped_share_this_card_cta
import com.github.adriianh.melo.resources.wrapped_top_songs_completion
import com.github.adriianh.melo.resources.wrapped_top_songs_eyebrow
import com.github.adriianh.melo.resources.wrapped_top_songs_times
import com.github.adriianh.melo.resources.wrapped_top_songs_title
import com.github.adriianh.melo.ui.wrapped.WrappedArtworkFrame
import com.github.adriianh.melo.ui.wrapped.WrappedCardTheme
import com.github.adriianh.melo.ui.wrapped.WrappedColors
import com.github.adriianh.melo.ui.wrapped.WrappedSurfaceCard
import com.github.adriianh.melo.ui.wrapped.formatSpaceGroupedInt
import com.github.adriianh.melo.ui.wrapped.tabular
import com.github.adriianh.melo.ui.wrapped.wrappedMobileBackgroundBrush
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@Composable
internal fun WrappedTopSongsCard(
    modifier: Modifier = Modifier,
    summary: WrappedSummary,
    theme: WrappedCardTheme,
    isActive: Boolean = true,
    reduceMotion: Boolean = false,
    onShareCard: () -> Unit = {},
) {
    val eyebrow = stringResource(Res.string.wrapped_top_songs_eyebrow)
    val title = stringResource(Res.string.wrapped_top_songs_title)
    val timesLabel = stringResource(Res.string.wrapped_top_songs_times)
    val shareCta = stringResource(Res.string.wrapped_share_this_card_cta)
    val completionPct = summary.topTrackCompletionRate?.let { (it * 100f).roundToInt().coerceIn(0, 100) }
    val completionSuffix =
        completionPct?.let { stringResource(Res.string.wrapped_top_songs_completion, it) }
    val reveal = rememberWrappedRevealProgress(isActive = isActive, reduceMotion = reduceMotion, key = summary.year)

    val tracks = summary.topTracks.take(5)
    val summaryDescription =
        buildString {
            append("$eyebrow. $title. ")
            tracks.forEachIndexed { idx, stat ->
                append("${idx + 1}. ${stat.track.title}, ${stat.track.artist}, ${stat.playCount} $timesLabel. ")
            }
        }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(wrappedMobileBackgroundBrush(topAccent = WrappedColors.AccentYellow))
                .semantics(mergeDescendants = true) { contentDescription = summaryDescription },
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
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tracks.forEachIndexed { idx, stat ->
                    val start = (idx * 0.10f).coerceAtMost(0.45f)
                    val end = (start + 0.45f).coerceAtMost(1f)
                    WrappedSongRow(
                        rank = idx + 1,
                        stat = stat,
                        isHero = idx == 0,
                        subtitleOverride =
                            if (idx == 0 && completionSuffix != null) {
                                "${stat.track.artist} · $completionSuffix"
                            } else {
                                stat.track.artist
                            },
                        timesLabel = timesLabel,
                        modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = start, endFraction = end),
                    )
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
                modifier = Modifier.fillMaxWidth().height(48.dp),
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
internal fun WrappedSongRow(
    rank: Int,
    stat: TrackStat,
    isHero: Boolean,
    subtitleOverride: String,
    timesLabel: String,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    WrappedSurfaceCard(
        modifier = modifier,
        containerColor = if (compact) WrappedColors.Background.copy(alpha = 0.70f) else WrappedColors.SurfaceCard,
        borderColor = if (isHero) WrappedColors.AccentYellow.copy(alpha = 0.55f) else WrappedColors.BorderSubtle,
        cornerRadius = if (isHero && !compact) 18.dp else 12.dp,
        contentPadding = if (isHero && !compact) 14.dp else 10.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = rank.toString(),
                style = (if (isHero) MeloType.titleMedium else MeloType.titleSmall).tabular(),
                fontWeight = FontWeight.Bold,
                color = if (isHero) WrappedColors.AccentYellow else WrappedColors.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(20.dp),
            )
            WrappedArtworkFrame(
                url = stat.track.artworkUrl,
                size = if (isHero && !compact) 52.dp else 44.dp,
                shape = RoundedCornerShape(8.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stat.track.title,
                    style = if (isHero && !compact) MeloType.body.copy(fontSize = 15.sp) else MeloType.body,
                    fontWeight = FontWeight.Bold,
                    color = WrappedColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitleOverride,
                    style = MeloType.labelMedium,
                    color = WrappedColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatSpaceGroupedInt(stat.playCount),
                    style = (if (isHero) MeloType.titleSmall else MeloType.body).tabular(),
                    fontWeight = if (isHero) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isHero) WrappedColors.TextPrimary else WrappedColors.TextSecondary,
                )
                if (!compact) {
                    Text(
                        text = timesLabel,
                        style = MeloType.labelSmall,
                        color = WrappedColors.TextTertiary,
                    )
                }
            }
        }
    }
}
