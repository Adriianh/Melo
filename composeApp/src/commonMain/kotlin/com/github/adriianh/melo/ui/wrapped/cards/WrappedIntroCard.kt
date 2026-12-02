@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.wrapped.cards

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.TrackStat
import com.github.adriianh.core.domain.model.WrappedSummary
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.stats_wrapped_badge
import com.github.adriianh.melo.resources.wrapped_intro_subtitle
import com.github.adriianh.melo.resources.wrapped_intro_tap_hint
import com.github.adriianh.melo.resources.wrapped_intro_title
import com.github.adriianh.melo.ui.stats.charts.statsChartPalette
import com.github.adriianh.melo.ui.stats.formatGroupedInt
import com.github.adriianh.melo.ui.wrapped.WrappedCardTheme
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

private const val MS_PER_HOUR = 3_600_000L

@Composable
internal fun WrappedIntroCard(
    modifier: Modifier = Modifier,
    summary: WrappedSummary,
    theme: WrappedCardTheme,
    isActive: Boolean = true,
    reduceMotion: Boolean = false,
) {
    val hours = (summary.totalMs / MS_PER_HOUR).toInt()
    val badge = stringResource(Res.string.stats_wrapped_badge, summary.year)
    val title = stringResource(Res.string.wrapped_intro_title)
    val subtitle =
        stringResource(
            Res.string.wrapped_intro_subtitle,
            formatGroupedInt(hours),
            formatGroupedInt(summary.distinctTracks),
        )
    val tapHint = stringResource(Res.string.wrapped_intro_tap_hint)
    val reveal = rememberWrappedRevealProgress(isActive = isActive, reduceMotion = reduceMotion, key = summary.year)
    val palette = remember(theme.accent) { statsChartPalette(theme.accent) }

    val arrowNudge =
        if (reduceMotion) {
            0f
        } else {
            val transition = rememberInfiniteTransition(label = "intro-arrow-nudge")
            val x by transition.animateFloat(
                initialValue = 0f,
                targetValue = 6f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                label = "intro-arrow-x",
            )
            x
        }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .semantics(mergeDescendants = true) { contentDescription = "$badge. $title. $subtitle" },
    ) {
        WrappedAnimatedBackground(
            theme = theme,
            pattern = WrappedBackgroundPattern.VINYL_RINGS,
            reduceMotion = reduceMotion,
        )

        Text(
            text = summary.year.toString(),
            style = MeloType.titleLarge.copy(fontSize = 148.sp, lineHeight = 148.sp, letterSpacing = (-6).sp),
            fontWeight = FontWeight.Black,
            color = theme.onSurface.copy(alpha = 0.08f),
            maxLines = 1,
            softWrap = false,
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 88.dp)
                    .graphicsLayer {
                        rotationZ = -7f
                        translationX = 36f
                    },
        )

        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(modifier = Modifier.height(68.dp))

            Column {
                if (summary.topTracks.isNotEmpty()) {
                    WrappedCoverCollage(
                        tracks = summary.topTracks.take(3),
                        palette = palette,
                        borderColor = theme.onSurface.copy(alpha = 0.28f),
                        modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = 0f, endFraction = 0.50f),
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }

                WrappedGlassPill(
                    text = badge,
                    theme = theme,
                    modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = 0.12f, endFraction = 0.56f),
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = title,
                    style = MeloType.titleLarge.copy(fontSize = 48.sp, lineHeight = 52.sp),
                    fontWeight = FontWeight.Black,
                    color = theme.onSurface,
                    modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = 0.22f, endFraction = 0.68f),
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = subtitle,
                    style = MeloType.titleSmall.copy(fontSize = 18.sp, lineHeight = 26.sp),
                    color = theme.onSurfaceSecondary,
                    modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = 0.36f, endFraction = 0.82f),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = 0.50f, endFraction = 1f),
            ) {
                Text(
                    text = tapHint,
                    style = MeloType.body,
                    fontWeight = FontWeight.SemiBold,
                    color = theme.onSurface,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = theme.onSurface,
                    modifier =
                        Modifier
                            .size(20.dp)
                            .graphicsLayer { translationX = arrowNudge },
                )
            }
        }
    }
}

@Composable
private fun WrappedCoverCollage(
    modifier: Modifier = Modifier,
    tracks: List<TrackStat>,
    palette: List<Color>,
    borderColor: Color,
) {
    val coverSize = 68.dp
    Box(
        modifier = modifier.height(82.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        tracks.forEachIndexed { idx, stat ->
            val rotation =
                when (idx) {
                    0 -> -8f
                    1 -> 4f
                    else -> 12f
                }
            val xOffset = (idx * 44).dp
            val yOffset = if (idx == 1) (-4).dp else 4.dp
            val fallback = palette[idx % palette.size]
            Box(
                modifier =
                    Modifier
                        .offset(x = xOffset, y = yOffset)
                        .graphicsLayer { rotationZ = rotation }
                        .size(coverSize)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(fallback, fallback.copy(alpha = 0.55f))))
                        .border(width = 1.5.dp, color = borderColor, shape = RoundedCornerShape(14.dp)),
            ) {
                if (!stat.track.artworkUrl.isNullOrBlank()) {
                    MeloAsyncImage(
                        url = stat.track.artworkUrl,
                        contentDescription = null,
                        size = coverSize,
                        shape = RoundedCornerShape(14.dp),
                    )
                }
            }
        }
    }
}
