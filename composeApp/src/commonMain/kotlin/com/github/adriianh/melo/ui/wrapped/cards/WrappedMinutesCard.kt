@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "UnusedParameter",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.wrapped.cards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.WrappedSummary
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.wrapped_minutes_daily_avg
import com.github.adriianh.melo.resources.wrapped_minutes_daily_avg_value
import com.github.adriianh.melo.resources.wrapped_minutes_days_only
import com.github.adriianh.melo.resources.wrapped_minutes_days_with_peak
import com.github.adriianh.melo.resources.wrapped_minutes_evolution
import com.github.adriianh.melo.resources.wrapped_minutes_eyebrow
import com.github.adriianh.melo.resources.wrapped_minutes_peak_chip
import com.github.adriianh.melo.resources.wrapped_minutes_unit
import com.github.adriianh.melo.resources.wrapped_months_full
import com.github.adriianh.melo.resources.wrapped_months_initials
import com.github.adriianh.melo.ui.wrapped.WrappedCardTheme
import com.github.adriianh.melo.ui.wrapped.WrappedColors
import com.github.adriianh.melo.ui.wrapped.WrappedMonthlyBarChart
import com.github.adriianh.melo.ui.wrapped.WrappedSurfaceCard
import com.github.adriianh.melo.ui.wrapped.formatHoursMinutesShort
import com.github.adriianh.melo.ui.wrapped.formatSpaceGroupedInt
import com.github.adriianh.melo.ui.wrapped.tabular
import com.github.adriianh.melo.ui.wrapped.wrappedMobileBackgroundBrush
import com.github.adriianh.melo.util.MeloMotion
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val MS_PER_MINUTE = 60_000L
private const val MS_PER_HOUR = 3_600_000L
private const val MINUTES_PER_DAY = 1440
private const val DAYS_PER_YEAR = 365L
private const val COUNT_UP_MS = 720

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
    val monthInitials = stringResource(Res.string.wrapped_months_initials).split(",")
    val peakMonthIdx =
        summary.peakMonthKey
            ?.substringAfter("-", "")
            ?.toIntOrNull()
            ?.minus(1)
    val peakMonthName = peakMonthIdx?.let { monthNames.getOrNull(it) }
    val peakMonthShort = peakMonthName?.take(3)
    val peakHours = (summary.peakMonthMs / MS_PER_HOUR).toInt()

    val eyebrow = stringResource(Res.string.wrapped_minutes_eyebrow)
    val unitLabel = stringResource(Res.string.wrapped_minutes_unit)
    val evolutionLabel = stringResource(Res.string.wrapped_minutes_evolution)
    val dailyAvgLabel = stringResource(Res.string.wrapped_minutes_daily_avg)
    val dailyAvgMs = summary.totalMs / DAYS_PER_YEAR
    val dailyAvgFormatted =
        stringResource(Res.string.wrapped_minutes_daily_avg_value, formatHoursMinutesShort(dailyAvgMs))
    val peakBadge =
        if (peakMonthShort != null && peakHours > 0) {
            stringResource(Res.string.wrapped_minutes_peak_chip, peakMonthShort, peakHours)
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
    val displayedMinutes = (totalMinutes * anim.value).roundToInt()

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(wrappedMobileBackgroundBrush(topAccent = WrappedColors.AccentSky))
                .semantics(mergeDescendants = true) {
                    contentDescription = "$eyebrow ${formatSpaceGroupedInt(totalMinutes)} $unitLabel. $bodyCopy"
                },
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
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.wrappedStaggeredReveal(anim.value, startFraction = 0f, endFraction = 0.50f),
            ) {
                Text(
                    text = eyebrow,
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = WrappedColors.AccentSky,
                )
                Text(
                    text = "${formatSpaceGroupedInt(displayedMinutes)} $unitLabel",
                    style =
                        MeloType.titleLarge
                            .copy(fontSize = 32.sp, lineHeight = 36.sp, letterSpacing = (-0.75).sp)
                            .tabular(),
                    fontWeight = FontWeight.Black,
                    color = WrappedColors.TextPrimary,
                )
                Text(
                    text = bodyCopy,
                    style = MeloType.body.copy(fontSize = 15.sp, lineHeight = 22.sp).tabular(),
                    color = WrappedColors.TextSecondary,
                )
            }

            WrappedSurfaceCard(
                cornerRadius = 20.dp,
                contentPadding = 16.dp,
                modifier = Modifier.wrappedStaggeredReveal(anim.value, startFraction = 0.16f, endFraction = 0.72f),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = evolutionLabel,
                            style = MeloType.labelMedium,
                            color = WrappedColors.TextSecondary,
                        )
                        if (peakBadge != null) {
                            Text(
                                text = peakBadge,
                                style = MeloType.labelMedium.tabular(),
                                fontWeight = FontWeight.SemiBold,
                                color = WrappedColors.AccentSky,
                            )
                        }
                    }
                    WrappedMonthlyBarChart(
                        monthlyTotalsMs = summary.monthlyTotalsMs,
                        peakMonthIndex = peakMonthIdx,
                        accent = WrappedColors.AccentSky,
                        monthInitials = monthInitials,
                        barHeight = 168.dp,
                        animationProgress = anim.value,
                    )
                }
            }

            WrappedSurfaceCard(
                cornerRadius = 20.dp,
                contentPadding = 16.dp,
                modifier = Modifier.wrappedStaggeredReveal(anim.value, startFraction = 0.42f, endFraction = 1f),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Headphones,
                            contentDescription = null,
                            tint = WrappedColors.AccentSky,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = dailyAvgLabel,
                            style = MeloType.body,
                            color = WrappedColors.TextSecondary,
                        )
                    }
                    Text(
                        text = dailyAvgFormatted,
                        style = MeloType.titleSmall.tabular(),
                        fontWeight = FontWeight.Bold,
                        color = WrappedColors.TextPrimary,
                    )
                }
            }
        }
    }
}
