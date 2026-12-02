@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.wrapped.cards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.WrappedSummary
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.stats_genre_other
import com.github.adriianh.melo.resources.wrapped_genres_center_subtitle
import com.github.adriianh.melo.resources.wrapped_genres_eyebrow
import com.github.adriianh.melo.resources.wrapped_genres_share_only
import com.github.adriianh.melo.resources.wrapped_genres_share_with_weekday
import com.github.adriianh.melo.resources.wrapped_genres_weekday_chip
import com.github.adriianh.melo.resources.wrapped_weekdays_full
import com.github.adriianh.melo.ui.stats.charts.DonutChart
import com.github.adriianh.melo.ui.stats.charts.DonutSlice
import com.github.adriianh.melo.ui.stats.charts.statsChartPalette
import com.github.adriianh.melo.ui.wrapped.WrappedCardTheme
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@Composable
internal fun WrappedGenresCard(
    modifier: Modifier = Modifier,
    summary: WrappedSummary,
    theme: WrappedCardTheme,
    isActive: Boolean = true,
    reduceMotion: Boolean = false,
) {
    val eyebrow = stringResource(Res.string.wrapped_genres_eyebrow)
    val otherLabel = stringResource(Res.string.stats_genre_other)
    val centerSubtitle = stringResource(Res.string.wrapped_genres_center_subtitle)
    val weekdaysFull = stringResource(Res.string.wrapped_weekdays_full).split(",")
    val palette = remember(theme.accent) { statsChartPalette(theme.accent) }

    val slices =
        remember(summary.genres, palette, otherLabel) {
            summary.genres.mapIndexed { idx, genre ->
                val pct = (genre.shareFraction * 100f).roundToInt()
                DonutSlice(
                    label = if (genre.isOther) otherLabel else genre.genre,
                    valueLabel = "$pct %",
                    fraction = genre.shareFraction,
                    color = palette[idx % palette.size],
                )
            }
        }
    val topGenre = slices.firstOrNull()
    val topPct = ((summary.genres.firstOrNull()?.shareFraction ?: 0f) * 100f).roundToInt()
    val secondary = summary.secondaryWeekdayGenre
    val secondaryDay = secondary?.weekday?.let { weekdaysFull.getOrNull(it) }
    val shareCopy = stringResource(Res.string.wrapped_genres_share_only, topPct)
    val weekdayChip =
        if (secondary != null && !secondaryDay.isNullOrBlank()) {
            stringResource(Res.string.wrapped_genres_weekday_chip, secondaryDay, secondary.genre)
        } else {
            null
        }
    val a11yCopy =
        if (secondary != null && !secondaryDay.isNullOrBlank()) {
            stringResource(Res.string.wrapped_genres_share_with_weekday, topPct, secondary.genre, secondaryDay)
        } else {
            shareCopy
        }
    val reveal = rememberWrappedRevealProgress(isActive = isActive, reduceMotion = reduceMotion, key = summary.year)

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .semantics(mergeDescendants = true) {
                    contentDescription = "$eyebrow ${topGenre?.label.orEmpty()}. $a11yCopy"
                },
    ) {
        WrappedAnimatedBackground(
            theme = theme,
            pattern = WrappedBackgroundPattern.DIAGONAL_WAVES,
            reduceMotion = reduceMotion,
        )

        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 30.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Spacer(modifier = Modifier.height(74.dp))
                Text(
                    text = eyebrow,
                    style = MeloType.titleSmall,
                    color = theme.onSurfaceSecondary,
                    modifier = Modifier.wrappedStaggeredReveal(reveal, 0f, 0.40f),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = topGenre?.label ?: otherLabel,
                    style = MeloType.titleLarge.copy(fontSize = 46.sp, lineHeight = 50.sp),
                    fontWeight = FontWeight.Black,
                    color = theme.accent,
                    modifier = Modifier.wrappedStaggeredReveal(reveal, 0.08f, 0.52f),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = shareCopy,
                    style = MeloType.body.copy(fontSize = 15.sp, lineHeight = 22.sp),
                    color = theme.onSurfaceSecondary,
                    modifier = Modifier.wrappedStaggeredReveal(reveal, 0.16f, 0.62f),
                )
                if (weekdayChip != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    WrappedGlassPill(
                        text = weekdayChip,
                        theme = theme,
                        highlightAccent = true,
                        modifier = Modifier.wrappedStaggeredReveal(reveal, 0.24f, 0.72f),
                    )
                }
            }

            if (slices.isNotEmpty()) {
                val cardShape = RoundedCornerShape(24.dp)
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .wrappedStaggeredReveal(reveal, 0.25f, 0.85f)
                            .clip(cardShape)
                            .background(theme.cardSurface)
                            .border(1.dp, theme.onSurface.copy(alpha = 0.14f), cardShape)
                            .padding(horizontal = 18.dp, vertical = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val glowCenter = Offset(size.width * 0.5f, size.height * 0.36f)
                        drawCircle(
                            brush =
                                Brush.radialGradient(
                                    colors = listOf(theme.accent.copy(alpha = 0.18f), Color.Transparent),
                                    center = glowCenter,
                                    radius = size.minDimension * 0.55f,
                                ),
                            radius = size.minDimension * 0.55f,
                            center = glowCenter,
                        )
                    }
                    DonutChart(
                        slices = slices,
                        centerTitle = slices.size.toString(),
                        centerSubtitle = centerSubtitle,
                        labelColor = theme.onSurface,
                        secondaryLabelColor = theme.onSurfaceSecondary,
                        summaryDescription = "$eyebrow ${topGenre?.label.orEmpty()}",
                        ringSize = 186.dp,
                        strokeWidth = 28.dp,
                        horizontalLayout = false,
                        reduceMotion = reduceMotion,
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
