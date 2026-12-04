@file:Suppress(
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.github.adriianh.melo.ui.wrapped.WrappedColors
import com.github.adriianh.melo.ui.wrapped.WrappedHourlyBarChart
import com.github.adriianh.melo.ui.wrapped.WrappedSurfaceCard
import com.github.adriianh.melo.ui.wrapped.formatPercentSpaced
import com.github.adriianh.melo.ui.wrapped.tabular
import com.github.adriianh.melo.ui.wrapped.wrappedMobileBackgroundBrush
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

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
    val formattedPeak = formatHour12(peakHour)
    val formattedNext = formatHour12(nextHour)
    val eyebrow = stringResource(Res.string.wrapped_peak_hour_eyebrow)
    val moodCopy =
        stringResource(
            when (peakHour) {
                in 5..11 -> Res.string.wrapped_peak_hour_morning
                in 12..17 -> Res.string.wrapped_peak_hour_afternoon
                in 18..20 -> Res.string.wrapped_peak_hour_evening
                else -> Res.string.wrapped_peak_hour_night
            },
        )
    val shareText = formatPercentSpaced(summary.peakHourShareFraction)
    val callout = stringResource(Res.string.wrapped_peak_hour_callout, formattedPeak, formattedNext)
    val reveal = rememberWrappedRevealProgress(isActive = isActive, reduceMotion = reduceMotion, key = summary.year)

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(wrappedMobileBackgroundBrush(topAccent = WrappedColors.AccentYellow))
                .semantics(mergeDescendants = true) {
                    contentDescription = "$eyebrow $formattedPeak. $moodCopy $shareText $callout"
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
                modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = 0f, endFraction = 0.50f),
            ) {
                Text(
                    text = eyebrow,
                    style = MeloType.labelMedium,
                    color = WrappedColors.AccentYellow,
                )
                Text(
                    text = formattedPeak,
                    style =
                        MeloType.titleLarge
                            .copy(fontSize = 36.sp, lineHeight = 40.sp, letterSpacing = (-0.75).sp)
                            .tabular(),
                    fontWeight = FontWeight.Black,
                    color = WrappedColors.AccentYellow,
                )
                Text(
                    text = moodCopy,
                    style = MeloType.body.copy(fontSize = 15.sp, lineHeight = 22.sp),
                    color = WrappedColors.TextSecondary,
                )
            }

            WrappedSurfaceCard(
                cornerRadius = 20.dp,
                contentPadding = 16.dp,
                modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = 0.16f, endFraction = 0.72f),
            ) {
                WrappedHourlyBarChart(
                    hourlyDistribution = summary.hourlyDistribution,
                    peakHour = peakHour,
                    accent = WrappedColors.AccentYellow,
                    barHeight = 168.dp,
                    animationProgress = reveal,
                )
            }

            WrappedSurfaceCard(
                cornerRadius = 20.dp,
                contentPadding = 20.dp,
                modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = 0.44f, endFraction = 1f),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = shareText,
                        style = MeloType.titleLarge.copy(fontSize = 28.sp).tabular(),
                        fontWeight = FontWeight.Bold,
                        color = WrappedColors.AccentYellow,
                    )
                    Text(
                        text = callout,
                        style = MeloType.body,
                        color = WrappedColors.TextSecondary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
