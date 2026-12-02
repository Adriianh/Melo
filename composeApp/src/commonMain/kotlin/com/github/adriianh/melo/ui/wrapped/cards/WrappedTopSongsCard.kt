@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.wrapped.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.TrackStat
import com.github.adriianh.core.domain.model.WrappedSummary
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.wrapped_top_songs_eyebrow
import com.github.adriianh.melo.resources.wrapped_top_songs_number_one_badge
import com.github.adriianh.melo.resources.wrapped_top_songs_times
import com.github.adriianh.melo.resources.wrapped_top_songs_title
import com.github.adriianh.melo.ui.stats.charts.statsChartPalette
import com.github.adriianh.melo.ui.wrapped.WrappedCardTheme
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun WrappedTopSongsCard(
    modifier: Modifier = Modifier,
    summary: WrappedSummary,
    theme: WrappedCardTheme,
    isActive: Boolean = true,
    reduceMotion: Boolean = false,
) {
    val eyebrow = stringResource(Res.string.wrapped_top_songs_eyebrow)
    val title = stringResource(Res.string.wrapped_top_songs_title)
    val numberOneBadge = stringResource(Res.string.wrapped_top_songs_number_one_badge)
    val timesLabel = stringResource(Res.string.wrapped_top_songs_times)
    val palette = remember(theme.accent) { statsChartPalette(theme.accent) }
    val topFive = summary.topTracks.take(5)
    val maxPlays = topFive.maxOfOrNull { it.playCount }?.coerceAtLeast(1) ?: 1
    val reveal =
        rememberWrappedRevealProgress(
            isActive = isActive,
            reduceMotion = reduceMotion,
            durationMs = 880,
            key = summary.year,
        )
    val summaryText =
        buildString {
            append("$eyebrow. $title. ")
            topFive.forEachIndexed { idx, stat ->
                append("${idx + 1}: ${stat.track.title} - ${stat.track.artist} (${stat.playCount} $timesLabel). ")
            }
        }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .semantics(mergeDescendants = true) { contentDescription = summaryText },
    ) {
        WrappedAnimatedBackground(
            theme = theme,
            pattern = WrappedBackgroundPattern.DOT_GRID,
            reduceMotion = reduceMotion,
        )

        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 28.dp),
        ) {
            Spacer(modifier = Modifier.height(74.dp))
            Text(
                text = eyebrow,
                style = MeloType.titleSmall,
                color = theme.onSurfaceSecondary,
                modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = 0f, endFraction = 0.35f),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MeloType.titleLarge.copy(fontSize = 32.sp, lineHeight = 36.sp),
                fontWeight = FontWeight.Black,
                color = theme.onSurface,
                modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = 0.08f, endFraction = 0.45f),
            )
            Spacer(modifier = Modifier.height(18.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                topFive.forEachIndexed { index, stat ->
                    val startFrac = 0.16f + index * 0.11f
                    val endFrac = (startFrac + 0.38f).coerceAtMost(1f)
                    val ratio = (stat.playCount.toFloat() / maxPlays.toFloat()).coerceIn(0.12f, 1f)
                    WrappedSongRow(
                        rank = index + 1,
                        stat = stat,
                        ratio = ratio,
                        timesLabel = timesLabel,
                        numberOneBadge = if (index == 0) numberOneBadge else null,
                        fallbackColor = palette[index % palette.size],
                        theme = theme,
                        isFirst = index == 0,
                        modifier =
                            Modifier.wrappedStaggeredReveal(
                                reveal,
                                startFraction = startFrac,
                                endFraction = endFrac,
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun WrappedSongRow(
    modifier: Modifier = Modifier,
    rank: Int,
    stat: TrackStat,
    ratio: Float,
    timesLabel: String,
    numberOneBadge: String?,
    fallbackColor: Color,
    theme: WrappedCardTheme,
    isFirst: Boolean,
) {
    val artSize = if (isFirst) 58.dp else 44.dp
    val rowBg = if (isFirst) theme.accent.copy(alpha = 0.16f) else theme.cardSurface
    val shape = RoundedCornerShape(16.dp)
    val borderModifier =
        if (isFirst) {
            Modifier.border(
                width = 1.25.dp,
                brush =
                    Brush.linearGradient(
                        listOf(theme.accent.copy(alpha = 0.70f), theme.onSurface.copy(alpha = 0.18f)),
                    ),
                shape = shape,
            )
        } else {
            Modifier.border(
                width = 1.dp,
                color = theme.onSurface.copy(alpha = 0.08f),
                shape = shape,
            )
        }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(rowBg)
                .then(borderModifier),
    ) {
        // Subtle proportional play-count bar along the bottom edge
        Box(
            modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(ratio)
                    .height(if (isFirst) 3.dp else 2.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors =
                                listOf(
                                    theme.accent.copy(alpha = if (isFirst) 0.90f else 0.55f),
                                    theme.accent.copy(alpha = 0.15f),
                                ),
                        ),
                    ),
        )

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = if (isFirst) 13.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (numberOneBadge != null) {
                Text(
                    text = numberOneBadge,
                    style = MeloType.labelSmall.copy(letterSpacing = 1.1.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = theme.accent,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = rank.toString(),
                    style = MeloType.titleMedium.copy(fontSize = if (isFirst) 22.sp else 17.sp),
                    fontWeight = FontWeight.Black,
                    color = if (isFirst) theme.accent else theme.onSurfaceSecondary,
                    modifier = Modifier.width(26.dp),
                )
                Box(
                    modifier =
                        Modifier
                            .size(artSize)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(fallbackColor, fallbackColor.copy(alpha = 0.55f)))),
                ) {
                    if (!stat.track.artworkUrl.isNullOrBlank()) {
                        MeloAsyncImage(
                            url = stat.track.artworkUrl,
                            contentDescription = null,
                            size = artSize,
                            shape = RoundedCornerShape(12.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stat.track.title,
                        style = MeloType.titleSmall.copy(fontSize = if (isFirst) 17.sp else 15.sp),
                        fontWeight = FontWeight.Bold,
                        color = theme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stat.track.artist,
                        style = MeloType.labelMedium,
                        color = theme.onSurfaceSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stat.playCount.toString(),
                        style = MeloType.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isFirst) theme.accent else theme.onSurface,
                    )
                    Text(
                        text = timesLabel,
                        style = MeloType.labelSmall,
                        color = theme.onSurfaceSecondary,
                    )
                }
            }
        }
    }
}
