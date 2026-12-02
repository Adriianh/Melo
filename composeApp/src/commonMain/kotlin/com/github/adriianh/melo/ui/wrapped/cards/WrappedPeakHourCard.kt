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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.WrappedSummary
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.wrapped_peak_hour_afternoon
import com.github.adriianh.melo.resources.wrapped_peak_hour_callout
import com.github.adriianh.melo.resources.wrapped_peak_hour_evening
import com.github.adriianh.melo.resources.wrapped_peak_hour_eyebrow
import com.github.adriianh.melo.resources.wrapped_peak_hour_morning
import com.github.adriianh.melo.resources.wrapped_peak_hour_night
import com.github.adriianh.melo.ui.stats.formatHour12
import com.github.adriianh.melo.ui.wrapped.WrappedCardTheme
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
internal fun WrappedPeakHourCard(
    modifier: Modifier = Modifier,
    summary: WrappedSummary,
    theme: WrappedCardTheme,
    isActive: Boolean = true,
    reduceMotion: Boolean = false,
) {
    val peakHour = summary.peakHour.coerceIn(0, 23)
    val nextHour = (peakHour + 1) % 24
    val hourText = formatHour12(peakHour)
    val nextHourText = formatHour12(nextHour)
    val pct = (summary.peakHourShareFraction * 100f).roundToInt()

    val eyebrow = stringResource(Res.string.wrapped_peak_hour_eyebrow)
    val flavorCopy =
        stringResource(
            when (peakHour) {
                in 5..11 -> Res.string.wrapped_peak_hour_morning
                in 12..17 -> Res.string.wrapped_peak_hour_afternoon
                in 18..20 -> Res.string.wrapped_peak_hour_evening
                else -> Res.string.wrapped_peak_hour_night
            },
        )
    val calloutCopy = stringResource(Res.string.wrapped_peak_hour_callout, hourText, nextHourText)
    val reveal =
        rememberWrappedRevealProgress(
            isActive = isActive,
            reduceMotion = reduceMotion,
            durationMs = 860,
            key = summary.year,
        )

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .semantics(mergeDescendants = true) {
                    contentDescription = "$eyebrow $hourText. $flavorCopy $pct % $calloutCopy"
                },
    ) {
        WrappedAnimatedBackground(
            theme = theme,
            pattern = WrappedBackgroundPattern.VINYL_RINGS,
            reduceMotion = reduceMotion,
        )

        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 26.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Spacer(modifier = Modifier.height(74.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = eyebrow,
                            style = MeloType.titleSmall,
                            color = theme.onSurfaceSecondary,
                            modifier = Modifier.wrappedStaggeredReveal(reveal, 0f, 0.38f),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = hourText,
                            style = MeloType.titleLarge.copy(fontSize = 54.sp, lineHeight = 58.sp),
                            fontWeight = FontWeight.Black,
                            color = theme.accent,
                            modifier = Modifier.wrappedStaggeredReveal(reveal, 0.08f, 0.50f),
                        )
                    }
                    PeakTimeEmblem(
                        peakHour = peakHour,
                        accent = theme.accent,
                        surfaceTint = theme.gradientTop,
                        modifier =
                            Modifier
                                .size(64.dp)
                                .wrappedStaggeredReveal(reveal, 0.14f, 0.58f),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = flavorCopy,
                    style = MeloType.body.copy(fontSize = 16.sp, lineHeight = 23.sp),
                    color = theme.onSurfaceSecondary,
                    modifier = Modifier.wrappedStaggeredReveal(reveal, 0.18f, 0.62f),
                )
            }

            Column {
                Canvas(modifier = Modifier.fillMaxWidth().height(184.dp)) {
                    val hourly = summary.hourlyDistribution
                    if (hourly.isEmpty()) return@Canvas
                    val maxMs = hourly.maxOfOrNull { it.totalMs }?.coerceAtLeast(1L) ?: 1L
                    val gap = 3.dp.toPx()
                    val barW = ((size.width - gap * (hourly.size - 1)) / hourly.size).coerceAtLeast(2f)
                    val radius = (barW * 0.38f).coerceAtMost(6.dp.toPx())
                    val usableH = size.height - 16.dp.toPx()
                    hourly.forEachIndexed { idx, stat ->
                        val staggerStart = (idx.toFloat() / hourly.size) * 0.35f
                        val localT = ((reveal - staggerStart) / (1f - staggerStart)).coerceIn(0f, 1f)
                        val frac =
                            if (stat.totalMs > 0L) {
                                (stat.totalMs.toFloat() / maxMs).coerceIn(0.06f, 1f)
                            } else {
                                0.04f
                            }
                        val barH = usableH * frac * localT
                        val left = idx * (barW + gap)
                        val top = size.height - barH
                        val isPeak = stat.hour == peakHour

                        if (isPeak && localT > 0.2f) {
                            val beaconCenter = Offset(left + barW / 2f, top)
                            drawCircle(
                                brush =
                                    Brush.radialGradient(
                                        colors = listOf(theme.accent.copy(alpha = 0.55f * localT), Color.Transparent),
                                        center = beaconCenter,
                                        radius = 24.dp.toPx(),
                                    ),
                                radius = 24.dp.toPx(),
                                center = beaconCenter,
                            )
                        }

                        drawRoundRect(
                            brush =
                                if (isPeak) {
                                    Brush.verticalGradient(
                                        colors = listOf(theme.accent, theme.accent.copy(alpha = 0.55f)),
                                        startY = top,
                                        endY = size.height,
                                    )
                                } else {
                                    Brush.verticalGradient(
                                        colors =
                                            listOf(
                                                theme.onSurfaceSecondary.copy(alpha = 0.42f),
                                                theme.onSurfaceSecondary.copy(alpha = 0.14f),
                                            ),
                                        startY = top,
                                        endY = size.height,
                                    )
                                },
                            topLeft = Offset(left, top),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(radius, radius),
                        )

                        if (isPeak && localT > 0.6f) {
                            drawCircle(
                                color = theme.accent,
                                radius = 3.5.dp.toPx(),
                                center = Offset(left + barW / 2f, (top - 8.dp.toPx()).coerceAtLeast(4.dp.toPx())),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    listOf("0 h", "6 h", "12 h", "18 h", "23 h").forEach { label ->
                        Text(text = label, style = MeloType.labelSmall, color = theme.onSurfaceSecondary)
                    }
                }
            }

            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .wrappedStaggeredReveal(reveal, 0.35f, 0.90f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(theme.cardSurface)
                        .border(1.dp, theme.onSurface.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 18.dp, vertical = 16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(60.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 5.dp.toPx()
                            val inset = strokeW / 2f
                            val arcSize = Size(size.width - strokeW, size.height - strokeW)
                            drawArc(
                                color = theme.onSurface.copy(alpha = 0.14f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeW),
                            )
                            val sweep = (summary.peakHourShareFraction.coerceIn(0f, 1f) * 360f * reveal)
                            drawArc(
                                color = theme.accent,
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round),
                            )
                        }
                        Text(
                            text = "$pct%",
                            style = MeloType.titleSmall.copy(fontSize = 15.sp),
                            fontWeight = FontWeight.Black,
                            color = theme.accent,
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = calloutCopy,
                        style = MeloType.body,
                        color = theme.onSurfaceSecondary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun PeakTimeEmblem(
    peakHour: Int,
    accent: Color,
    surfaceTint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.28f
        val haloRadius = size.minDimension * 0.55f
        drawCircle(
            brush = Brush.radialGradient(listOf(accent.copy(alpha = 0.30f), Color.Transparent), c, haloRadius),
            radius = haloRadius,
            center = c,
        )
        when (peakHour) {
            in 5..17 -> {
                drawCircle(color = accent, radius = r, center = c)
                val rayStroke = 2.dp.toPx()
                repeat(8) { i ->
                    val angle = (i * 45.0) * PI / 180.0
                    val inner = r * 1.35f
                    val outer = r * 1.75f
                    drawLine(
                        color = accent.copy(alpha = 0.85f),
                        start = Offset(c.x + (cos(angle) * inner).toFloat(), c.y + (sin(angle) * inner).toFloat()),
                        end = Offset(c.x + (cos(angle) * outer).toFloat(), c.y + (sin(angle) * outer).toFloat()),
                        strokeWidth = rayStroke,
                        cap = StrokeCap.Round,
                    )
                }
            }

            in 18..20 -> {
                // Sunset horizon + half sun
                drawCircle(color = accent, radius = r * 1.05f, center = Offset(c.x, c.y + r * 0.15f))
                drawLine(
                    color = accent.copy(alpha = 0.90f),
                    start = Offset(size.width * 0.14f, c.y + r * 0.65f),
                    end = Offset(size.width * 0.86f, c.y + r * 0.65f),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            else -> {
                drawCircle(color = accent, radius = r * 1.15f, center = c)
                drawCircle(color = surfaceTint, radius = r * 0.96f, center = Offset(c.x + r * 0.55f, c.y - r * 0.25f))
                drawCircle(
                    color = accent.copy(alpha = 0.9f),
                    radius = 2.2.dp.toPx(),
                    center = Offset(c.x + r * 1.35f, c.y - r * 1.05f),
                )
                drawCircle(
                    color = accent.copy(alpha = 0.7f),
                    radius = 1.6.dp.toPx(),
                    center = Offset(c.x - r * 1.25f, c.y - r * 0.85f),
                )
                drawCircle(
                    color = accent.copy(alpha = 0.7f),
                    radius = 1.8.dp.toPx(),
                    center = Offset(c.x + r * 1.15f, c.y + r * 0.95f),
                )
            }
        }
    }
}
