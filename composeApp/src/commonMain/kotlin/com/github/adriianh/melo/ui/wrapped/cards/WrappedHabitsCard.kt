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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.WrappedSummary
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.wrapped_habits_eyebrow
import com.github.adriianh.melo.resources.wrapped_habits_heatmap_label
import com.github.adriianh.melo.resources.wrapped_habits_offline_hours
import com.github.adriianh.melo.resources.wrapped_habits_offline_label
import com.github.adriianh.melo.resources.wrapped_habits_skip_curious
import com.github.adriianh.melo.resources.wrapped_habits_skip_label
import com.github.adriianh.melo.resources.wrapped_habits_skip_loyal
import com.github.adriianh.melo.resources.wrapped_habits_sources_label
import com.github.adriianh.melo.resources.wrapped_weekdays_initials
import com.github.adriianh.melo.ui.wrapped.WrappedColors
import com.github.adriianh.melo.ui.wrapped.WrappedSurfaceCard
import com.github.adriianh.melo.ui.wrapped.WrappedWeeklyHeatmap
import com.github.adriianh.melo.ui.wrapped.archetypeLabelResource
import com.github.adriianh.melo.ui.wrapped.formatPercentSpaced
import com.github.adriianh.melo.ui.wrapped.formatSpaceGroupedInt
import com.github.adriianh.melo.ui.wrapped.playSourceLabelResource
import com.github.adriianh.melo.ui.wrapped.tabular
import com.github.adriianh.melo.ui.wrapped.wrappedMobileBackgroundBrush
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

private const val MS_PER_HOUR = 3_600_000L

@Composable
internal fun WrappedHabitsCard(
    modifier: Modifier = Modifier,
    summary: WrappedSummary,
    isActive: Boolean = true,
    reduceMotion: Boolean = false,
) {
    val archetypeTitle = stringResource(archetypeLabelResource(summary.archetype))
    val weekdayInitials = stringResource(Res.string.wrapped_weekdays_initials).split(",")
    val reveal = rememberWrappedRevealProgress(isActive = isActive, reduceMotion = reduceMotion, key = summary.year)
    val offlineFraction =
        if (summary.totalMs > 0L) (summary.offlineMs.toFloat() / summary.totalMs.toFloat()).coerceIn(0f, 1f) else 0f
    val offlineHours = (summary.offlineMs / MS_PER_HOUR).toInt()
    val skipHint =
        stringResource(
            if (summary.skipRate <= 0.15f) {
                Res.string.wrapped_habits_skip_loyal
            } else {
                Res.string.wrapped_habits_skip_curious
            },
        )
    val topSources = summary.sources.take(3)

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(wrappedMobileBackgroundBrush(topAccent = WrappedColors.AccentSky)),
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
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = 0f, endFraction = 0.45f),
            ) {
                Text(
                    text = stringResource(Res.string.wrapped_habits_eyebrow),
                    style = MeloType.labelMedium,
                    color = WrappedColors.AccentSky,
                )
                Text(
                    text = archetypeTitle,
                    style = MeloType.titleLarge.copy(fontSize = 26.sp, lineHeight = 32.sp),
                    fontWeight = FontWeight.Bold,
                    color = WrappedColors.TextPrimary,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                WrappedSurfaceCard(
                    cornerRadius = 20.dp,
                    contentPadding = 16.dp,
                    modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = 0.14f, endFraction = 0.68f),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(Res.string.wrapped_habits_heatmap_label),
                                style = MeloType.labelSmall,
                                color = WrappedColors.TextSecondary,
                            )
                            Text(
                                text = "0h → 22h",
                                style = MeloType.labelSmall.tabular(),
                                color = WrappedColors.TextTertiary,
                            )
                        }
                        WrappedWeeklyHeatmap(
                            heatmap = summary.heatmap,
                            accent = WrappedColors.AccentSky,
                            weekdayInitials = weekdayInitials,
                            cellHeight = 14.dp,
                            animationProgress = reveal,
                        )
                    }
                }

                if (topSources.isNotEmpty()) {
                    WrappedSurfaceCard(
                        cornerRadius = 20.dp,
                        contentPadding = 14.dp,
                        modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = 0.28f, endFraction = 0.84f),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(Res.string.wrapped_habits_sources_label),
                                style = MeloType.labelSmall,
                                color = WrappedColors.TextTertiary,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                topSources.forEach { sourceStat ->
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = formatPercentSpaced(sourceStat.shareFraction),
                                            style = MeloType.titleSmall.tabular(),
                                            fontWeight = FontWeight.Bold,
                                            color = WrappedColors.TextPrimary,
                                        )
                                        Text(
                                            text = stringResource(playSourceLabelResource(sourceStat.source)),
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
                }

                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .wrappedStaggeredReveal(reveal, startFraction = 0.44f, endFraction = 1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    WrappedSurfaceCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 20.dp,
                        contentPadding = 14.dp,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(Res.string.wrapped_habits_offline_label),
                                style = MeloType.labelSmall,
                                color = WrappedColors.TextTertiary,
                            )
                            Text(
                                text = formatPercentSpaced(offlineFraction),
                                style = MeloType.titleLarge.copy(fontSize = 24.sp).tabular(),
                                fontWeight = FontWeight.Bold,
                                color = WrappedColors.TextPrimary,
                            )
                            Text(
                                text =
                                    stringResource(
                                        Res.string.wrapped_habits_offline_hours,
                                        formatSpaceGroupedInt(offlineHours),
                                    ),
                                style = MeloType.labelSmall.tabular(),
                                color = WrappedColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    WrappedSurfaceCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 20.dp,
                        contentPadding = 14.dp,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(Res.string.wrapped_habits_skip_label),
                                style = MeloType.labelSmall,
                                color = WrappedColors.TextTertiary,
                            )
                            Text(
                                text = formatPercentSpaced(summary.skipRate),
                                style = MeloType.titleLarge.copy(fontSize = 24.sp).tabular(),
                                fontWeight = FontWeight.Bold,
                                color = WrappedColors.TextPrimary,
                            )
                            Text(
                                text = skipHint,
                                style = MeloType.labelSmall,
                                color = WrappedColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Box(modifier = Modifier.fillMaxWidth())
        }
    }
}
