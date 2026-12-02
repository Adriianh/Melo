@file:Suppress(
    "CyclomaticComplexMethod",
    "FunctionNaming",
    "LongMethod",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.wrapped.cards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.WrappedSummary
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.wrapped_minutes_days_chip
import com.github.adriianh.melo.resources.wrapped_minutes_days_only
import com.github.adriianh.melo.resources.wrapped_minutes_days_with_peak
import com.github.adriianh.melo.resources.wrapped_minutes_eyebrow
import com.github.adriianh.melo.resources.wrapped_minutes_peak_chip
import com.github.adriianh.melo.resources.wrapped_minutes_unit
import com.github.adriianh.melo.resources.wrapped_months_full
import com.github.adriianh.melo.ui.stats.formatGroupedInt
import com.github.adriianh.melo.ui.wrapped.WrappedCardTheme
import com.github.adriianh.melo.util.MeloMotion
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val MS_PER_MINUTE = 60_000L
private const val MS_PER_HOUR = 3_600_000L
private const val MINUTES_PER_DAY = 1440
private const val COUNT_UP_MS = 820

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WrappedMinutesCard(
    modifier: Modifier = Modifier,
    summary: WrappedSummary,
    theme: WrappedCardTheme,
    isActive: Boolean = true,
    reduceMotion: Boolean = false,
) {
    val totalMinutes = (summary.totalMs / MS_PER_MINUTE).toInt()
    val daysEquivalent = (totalMinutes / MINUTES_PER_DAY).coerceAtLeast(1)
    val monthNames = stringResource(Res.string.wrapped_months_full).split(",")
    val peakMonthIdx =
        summary.peakMonthKey
            ?.substringAfter("-", "")
            ?.toIntOrNull()
            ?.minus(1)
    val peakMonthName = peakMonthIdx?.let { monthNames.getOrNull(it) }
    val peakHours = (summary.peakMonthMs / MS_PER_HOUR).toInt()

    val eyebrow = stringResource(Res.string.wrapped_minutes_eyebrow)
    val unitLabel = stringResource(Res.string.wrapped_minutes_unit)
    val daysChip = stringResource(Res.string.wrapped_minutes_days_chip, daysEquivalent)
    val peakChip =
        if (peakMonthName != null && peakHours > 0) {
            stringResource(Res.string.wrapped_minutes_peak_chip, peakMonthName, peakHours)
        } else {
            null
        }
    val bodyCopy =
        if (peakMonthName != null && peakHours > 0) {
            stringResource(Res.string.wrapped_minutes_days_with_peak, daysEquivalent, peakMonthName, peakHours)
        } else {
            stringResource(Res.string.wrapped_minutes_days_only, daysEquivalent)
        }

    val anim = remember(summary.totalMs, reduceMotion) { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(isActive, summary.totalMs, reduceMotion) {
        if (reduceMotion) {
            anim.snapTo(1f)
        } else if (isActive) {
            anim.snapTo(0f)
            anim.animateTo(1f, tween(COUNT_UP_MS, easing = MeloMotion.EmphasizedDecelerateEasing))
        }
    }
    val progress = anim.value
    val displayedMinutes = (totalMinutes * progress).roundToInt()

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .semantics(mergeDescendants = true) {
                    contentDescription = "$eyebrow ${formatGroupedInt(totalMinutes)} $unitLabel. $bodyCopy"
                },
    ) {
        WrappedAnimatedBackground(
            theme = theme,
            pattern = WrappedBackgroundPattern.DIAGONAL_WAVES,
            reduceMotion = reduceMotion,
        )

        Canvas(
            modifier = Modifier.fillMaxWidth().height(250.dp).align(Alignment.BottomCenter),
        ) {
            val values = summary.monthlyTotalsMs
            if (values.isEmpty()) return@Canvas
            val maxVal = values.maxOrNull()?.coerceAtLeast(1L) ?: 1L
            val inferredPeakIdx =
                peakMonthIdx?.takeIf { it in values.indices }
                    ?: values.indices.maxByOrNull { values[it] }
            val gap = 6.dp.toPx()
            val barWidth = ((size.width - gap * (values.size - 1)) / values.size).coerceAtLeast(4f)
            val corner = (barWidth * 0.30f).coerceAtMost(10.dp.toPx())
            values.forEachIndexed { idx, value ->
                val staggerStart = (idx.toFloat() / values.size) * 0.35f
                val localT = ((progress - staggerStart) / (1f - staggerStart)).coerceIn(0f, 1f)
                val ratio = (value.toFloat() / maxVal.toFloat()).coerceIn(0.14f, 1f)
                val barH = size.height * 0.84f * ratio * localT
                val left = idx * (barWidth + gap)
                val top = size.height - barH
                val isPeak = idx == inferredPeakIdx && value > 0L

                if (isPeak && localT > 0.2f) {
                    val glowCenter = Offset(left + barWidth / 2f, top)
                    drawCircle(
                        brush =
                            Brush.radialGradient(
                                colors = listOf(theme.accent.copy(alpha = 0.45f * localT), Color.Transparent),
                                center = glowCenter,
                                radius = barWidth * 2.4f,
                            ),
                        radius = barWidth * 2.4f,
                        center = glowCenter,
                    )
                }

                drawRoundRect(
                    brush =
                        if (isPeak) {
                            Brush.verticalGradient(
                                colors = listOf(theme.accent, theme.accent.copy(alpha = 0.40f)),
                                startY = top,
                                endY = size.height,
                            )
                        } else {
                            Brush.verticalGradient(
                                colors =
                                    listOf(
                                        theme.accent.copy(alpha = 0.28f),
                                        theme.accent.copy(alpha = 0.08f),
                                    ),
                                startY = top,
                                endY = size.height,
                            )
                        },
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(corner, corner),
                )

                if (isPeak && localT > 0.5f) {
                    drawCircle(
                        color = theme.accent,
                        radius = 4.dp.toPx(),
                        center = Offset(left + barWidth / 2f, (top - 10.dp.toPx()).coerceAtLeast(6.dp.toPx())),
                    )
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.Top,
        ) {
            Spacer(modifier = Modifier.height(84.dp))
            Text(
                text = eyebrow,
                style = MeloType.titleSmall.copy(fontSize = 18.sp),
                color = theme.onSurfaceSecondary,
                modifier = Modifier.wrappedStaggeredReveal(progress, startFraction = 0f, endFraction = 0.45f),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = formatGroupedInt(displayedMinutes),
                style = MeloType.titleLarge.copy(fontSize = 66.sp, lineHeight = 70.sp, letterSpacing = (-2).sp),
                fontWeight = FontWeight.Black,
                color = theme.accent,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = unitLabel,
                style = MeloType.titleLarge.copy(fontSize = 26.sp, lineHeight = 32.sp),
                fontWeight = FontWeight.ExtraBold,
                color = theme.onSurface,
                modifier = Modifier.wrappedStaggeredReveal(progress, startFraction = 0.12f, endFraction = 0.60f),
            )
            Spacer(modifier = Modifier.height(18.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.wrappedStaggeredReveal(progress, startFraction = 0.26f, endFraction = 0.78f),
            ) {
                WrappedGlassPill(text = daysChip, theme = theme)
                if (peakChip != null) {
                    WrappedGlassPill(text = peakChip, theme = theme, highlightAccent = true)
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = bodyCopy,
                style = MeloType.body.copy(fontSize = 15.sp, lineHeight = 22.sp),
                color = theme.onSurfaceSecondary,
                modifier = Modifier.wrappedStaggeredReveal(progress, startFraction = 0.40f, endFraction = 0.92f),
            )
        }
    }
}
