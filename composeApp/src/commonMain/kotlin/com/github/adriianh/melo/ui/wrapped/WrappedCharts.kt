@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.wrapped

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.GenreStat
import com.github.adriianh.core.domain.model.HeatmapCell
import com.github.adriianh.core.domain.model.HourStat
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloType

@Composable
internal fun WrappedMonthlyBarChart(
    modifier: Modifier = Modifier,
    monthlyTotalsMs: List<Long>,
    peakMonthIndex: Int?,
    accent: Color,
    monthInitials: List<String>,
    barHeight: Dp = 148.dp,
    animationProgress: Float = 1f,
) {
    val values = if (monthlyTotalsMs.size == 12) monthlyTotalsMs else List(12) { monthlyTotalsMs.getOrElse(it) { 0L } }
    val maxVal = values.maxOrNull()?.coerceAtLeast(1L) ?: 1L
    val inferredPeak = peakMonthIndex?.takeIf { it in 0..11 } ?: values.indices.maxByOrNull { values[it] }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(barHeight),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            values.forEachIndexed { idx, value ->
                val staggerStart = (idx / 12f) * 0.35f
                val localT = ((animationProgress - staggerStart) / (1f - staggerStart)).coerceIn(0f, 1f)
                val targetFrac = (value.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)
                val frac = (targetFrac * localT).coerceIn(0.02f, 1f)
                val isPeak = idx == inferredPeak && value > 0L
                val barColor =
                    if (isPeak) {
                        accent
                    } else {
                        accent.copy(alpha = (0.25f + targetFrac * 0.45f).coerceAtMost(0.70f))
                    }
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(frac)
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(barColor),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            repeat(12) { idx ->
                val isPeak = idx == inferredPeak
                Text(
                    text = monthInitials.getOrElse(idx) { "" },
                    style = MeloType.labelSmall.tabular(),
                    fontWeight = if (isPeak) FontWeight.Bold else FontWeight.Medium,
                    color = if (isPeak) accent else WrappedColors.TextTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
internal fun WrappedHourlyBarChart(
    modifier: Modifier = Modifier,
    hourlyDistribution: List<HourStat>,
    peakHour: Int,
    accent: Color,
    barHeight: Dp = 152.dp,
    animationProgress: Float = 1f,
) {
    val byHour = hourlyDistribution.associateBy { it.hour }
    val values = List(24) { hour -> byHour[hour]?.totalMs ?: 0L }
    val maxVal = values.maxOrNull()?.coerceAtLeast(1L) ?: 1L

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(barHeight)) {
            val gap = 3.dp.toPx()
            val barWidth = ((size.width - gap * 23) / 24f).coerceAtLeast(2f)
            val corner = (barWidth * 0.35f).coerceAtMost(4.dp.toPx())
            values.forEachIndexed { hour, ms ->
                val staggerStart = (hour / 24f) * 0.40f
                val localT = ((animationProgress - staggerStart) / (1f - staggerStart)).coerceIn(0f, 1f)
                val frac = if (ms <= 0L) 0.06f else (ms.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)
                val h = (size.height * frac * localT).coerceAtLeast(2f)
                val isPeak = hour == peakHour
                val color =
                    if (isPeak) {
                        accent
                    } else {
                        WrappedColors.TextTertiary.copy(alpha = 0.22f + frac * 0.48f)
                    }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(hour * (barWidth + gap), size.height - h),
                    size = Size(barWidth, h),
                    cornerRadius = CornerRadius(corner, corner),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            listOf(0, 6, 12, 18, 23).forEach { mark ->
                val isNearPeak = kotlin.math.abs(mark - peakHour) <= 1
                Text(
                    text = "$mark h",
                    style = MeloType.labelSmall.tabular(),
                    fontWeight = if (isNearPeak) FontWeight.Bold else FontWeight.Medium,
                    color = if (isNearPeak) accent else WrappedColors.TextTertiary,
                )
            }
        }
    }
}

@Composable
internal fun WrappedGenresDonut(
    modifier: Modifier = Modifier,
    genres: List<GenreStat>,
    size: Dp = 164.dp,
    strokeWidth: Dp = 20.dp,
    centerCount: Int = genres.size.coerceAtMost(5),
    centerSubtitle: String? = null,
    animationProgress: Float = 1f,
) {
    val slices = genres.take(5)
    val total = slices.sumOf { it.shareFraction.toDouble() }.toFloat().coerceAtLeast(0.01f)
    val progress = animationProgress.coerceIn(0f, 1f)
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)
            if (slices.isEmpty()) {
                drawArc(
                    color = WrappedColors.BorderSubtle,
                    startAngle = 0f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Butt),
                )
            } else {
                var startAngle = -90f
                val maxSweep = 360f * progress
                var drawn = 0f
                slices.forEachIndexed { idx, genre ->
                    val sweep = (genre.shareFraction / total) * 360f
                    val visibleSweep = (maxSweep - drawn).coerceIn(0f, (sweep - 2f).coerceAtLeast(1f))
                    if (visibleSweep > 0.5f) {
                        drawArc(
                            color = WrappedColors.DonutPalette[idx % WrappedColors.DonutPalette.size],
                            startAngle = startAngle,
                            sweepAngle = visibleSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Butt),
                        )
                    }
                    startAngle += sweep
                    drawn += sweep
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = centerCount.toString(),
                style = MeloType.titleLarge.copy(fontSize = 24.sp).tabular(),
                fontWeight = FontWeight.Bold,
                color = WrappedColors.TextPrimary,
            )
            if (!centerSubtitle.isNullOrBlank()) {
                Text(
                    text = centerSubtitle,
                    style = MeloType.labelSmall,
                    color = WrappedColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
internal fun WrappedGenresLegend(
    modifier: Modifier = Modifier,
    genres: List<GenreStat>,
    otherLabel: String,
    twoColumns: Boolean,
) {
    val slices = genres.take(5)
    if (twoColumns) {
        Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            slices.chunked(2).forEachIndexed { rowIdx, pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    pair.forEachIndexed { colIdx, stat ->
                        val colorIdx = rowIdx * 2 + colIdx
                        GenreLegendItem(
                            name = if (stat.isOther) otherLabel else stat.genre,
                            share = stat.shareFraction,
                            dotColor = WrappedColors.DonutPalette[colorIdx % WrappedColors.DonutPalette.size],
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) {
                        Box(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    } else {
        Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            slices.forEachIndexed { idx, stat ->
                GenreLegendItem(
                    name = if (stat.isOther) otherLabel else stat.genre,
                    share = stat.shareFraction,
                    dotColor = WrappedColors.DonutPalette[idx % WrappedColors.DonutPalette.size],
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun GenreLegendItem(
    modifier: Modifier = Modifier,
    name: String,
    share: Float,
    dotColor: Color,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(dotColor))
            Text(
                text = name,
                style = MeloType.body,
                color = WrappedColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = formatPercentSpaced(share),
            style = MeloType.body.tabular(),
            color = WrappedColors.TextSecondary,
        )
    }
}

@Composable
internal fun WrappedWeeklyHeatmap(
    modifier: Modifier = Modifier,
    heatmap: List<HeatmapCell>,
    accent: Color,
    weekdayInitials: List<String>,
    cellHeight: Dp = 14.dp,
    animationProgress: Float = 1f,
) {
    val grid = Array(7) { LongArray(12) }
    var maxMs = 1L
    heatmap.forEach { cell ->
        if (cell.weekday in 0..6 && cell.twoHourBucket in 0..11) {
            grid[cell.weekday][cell.twoHourBucket] = cell.totalMs
            if (cell.totalMs > maxMs) maxMs = cell.totalMs
        }
    }
    val dayTotals = grid.map { it.sum() }
    val peakDayThreshold = (dayTotals.maxOrNull() ?: 0L) * 0.75

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        for (day in 0..6) {
            val rowStart = (day / 7f) * 0.45f
            val rowT = ((animationProgress - rowStart) / (1f - rowStart)).coerceIn(0f, 1f)
            val isPeakDay = dayTotals[day] > 0L && dayTotals[day] >= peakDayThreshold
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = weekdayInitials.getOrElse(day) { "" },
                    style = MeloType.labelSmall.tabular(),
                    fontWeight = if (isPeakDay) FontWeight.Bold else FontWeight.Medium,
                    color = if (isPeakDay) WrappedColors.TextPrimary else WrappedColors.TextTertiary,
                    modifier = Modifier.width(16.dp),
                )
                for (bucket in 0..11) {
                    val ms = grid[day][bucket]
                    val intensity = if (ms <= 0L) 0f else (ms.toFloat() / maxMs.toFloat()).coerceIn(0.15f, 1f)
                    val color =
                        if (intensity == 0f) {
                            WrappedColors.TextPrimary.copy(alpha = 0.06f * rowT)
                        } else {
                            accent.copy(alpha = (0.16f + intensity * 0.84f) * rowT)
                        }
                    Box(
                        modifier =
                            Modifier
                                .weight(1f)
                                .height(cellHeight)
                                .clip(RoundedCornerShape(4.dp))
                                .background(color),
                    )
                }
            }
        }
    }
}

@Composable
internal fun WrappedDiscoveryBar(
    modifier: Modifier = Modifier,
    newArtists: Int,
    repeatArtists: Int,
    barHeight: Dp = 10.dp,
    animationProgress: Float = 1f,
) {
    val total = (newArtists + repeatArtists).coerceAtLeast(1)
    val newFrac = (newArtists.toFloat() / total.toFloat()).coerceIn(0.05f, 0.95f)
    val repeatFrac = (1f - newFrac).coerceAtLeast(0.05f)
    val progress = animationProgress.coerceIn(0.05f, 1f)
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(barHeight)
                .clip(RoundedCornerShape(999.dp))
                .background(WrappedColors.SurfaceCard),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(progress).fillMaxHeight(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (newArtists > 0) {
                Box(
                    modifier =
                        Modifier
                            .weight(newFrac)
                            .fillMaxHeight()
                            .background(WrappedColors.AccentPink),
                )
            }
            if (repeatArtists > 0) {
                Box(
                    modifier =
                        Modifier
                            .weight(repeatFrac)
                            .fillMaxHeight()
                            .background(WrappedColors.AccentYellow),
                )
            }
        }
    }
}

@Composable
internal fun WrappedArtworkFrame(
    modifier: Modifier = Modifier,
    url: String?,
    size: Dp? = null,
    shape: Shape = RoundedCornerShape(8.dp),
    borderColor: Color = WrappedColors.BorderSubtle,
    borderWidth: Dp = 1.dp,
    fallbackColor: Color = WrappedColors.SurfaceDialog,
) {
    val sizeMod = if (size != null) Modifier.size(size) else Modifier
    Box(
        modifier =
            modifier
                .then(sizeMod)
                .clip(shape)
                .background(fallbackColor),
    ) {
        if (!url.isNullOrBlank()) {
            MeloAsyncImage(
                url = url,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                size = null,
                shape = shape,
            )
        }
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .border(width = borderWidth, color = borderColor, shape = shape),
        )
    }
}
