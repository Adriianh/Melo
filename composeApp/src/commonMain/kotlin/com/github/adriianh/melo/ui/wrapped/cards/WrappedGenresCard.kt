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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import com.github.adriianh.melo.resources.stats_genre_other
import com.github.adriianh.melo.resources.wrapped_genres_center_subtitle
import com.github.adriianh.melo.resources.wrapped_genres_eyebrow
import com.github.adriianh.melo.resources.wrapped_genres_share_only
import com.github.adriianh.melo.resources.wrapped_genres_share_with_weekday
import com.github.adriianh.melo.resources.wrapped_genres_weekday_label
import com.github.adriianh.melo.resources.wrapped_genres_weekday_share
import com.github.adriianh.melo.resources.wrapped_weekdays_full
import com.github.adriianh.melo.ui.wrapped.WrappedColors
import com.github.adriianh.melo.ui.wrapped.WrappedGenresDonut
import com.github.adriianh.melo.ui.wrapped.WrappedGenresLegend
import com.github.adriianh.melo.ui.wrapped.WrappedSurfaceCard
import com.github.adriianh.melo.ui.wrapped.tabular
import com.github.adriianh.melo.ui.wrapped.wrappedMobileBackgroundBrush
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@Composable
internal fun WrappedGenresCard(
    modifier: Modifier = Modifier,
    summary: WrappedSummary,
    isActive: Boolean = true,
    reduceMotion: Boolean = false,
) {
    val eyebrow = stringResource(Res.string.wrapped_genres_eyebrow)
    val otherLabel = stringResource(Res.string.stats_genre_other)
    val centerSubtitle = stringResource(Res.string.wrapped_genres_center_subtitle)
    val weekdays = stringResource(Res.string.wrapped_weekdays_full).split(",")

    val topGenreStat = summary.genres.firstOrNull()
    val topGenreName = topGenreStat?.let { if (it.isOther) otherLabel else it.genre } ?: otherLabel
    val topGenrePct = ((topGenreStat?.shareFraction ?: 0f) * 100f).roundToInt()

    val secondary = summary.secondaryWeekdayGenre
    val weekdayName = secondary?.let { weekdays.getOrNull(it.weekday) }
    val reveal = rememberWrappedRevealProgress(isActive = isActive, reduceMotion = reduceMotion, key = summary.year)
    val subtitle =
        if (secondary != null && !weekdayName.isNullOrBlank()) {
            stringResource(
                Res.string.wrapped_genres_share_with_weekday,
                topGenrePct,
                secondary.genre,
                weekdayName,
            )
        } else {
            stringResource(Res.string.wrapped_genres_share_only, topGenrePct)
        }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(wrappedMobileBackgroundBrush(topAccent = WrappedColors.AccentPink))
                .semantics(mergeDescendants = true) {
                    contentDescription = "$eyebrow $topGenreName. $subtitle"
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
                modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = 0f, endFraction = 0.48f),
            ) {
                Text(
                    text = eyebrow,
                    style = MeloType.labelMedium,
                    color = WrappedColors.AccentPink,
                )
                Text(
                    text = topGenreName,
                    style = MeloType.titleLarge.copy(fontSize = 32.sp, lineHeight = 36.sp),
                    fontWeight = FontWeight.Black,
                    color = WrappedColors.TextPrimary,
                )
                Text(
                    text = subtitle,
                    style = MeloType.body.copy(fontSize = 15.sp, lineHeight = 22.sp).tabular(),
                    color = WrappedColors.TextSecondary,
                )
            }

            WrappedSurfaceCard(
                cornerRadius = 20.dp,
                contentPadding = 20.dp,
                modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = 0.16f, endFraction = 0.72f),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    WrappedGenresDonut(
                        genres = summary.genres,
                        size = 176.dp,
                        strokeWidth = 22.dp,
                        centerCount = summary.genres.size.coerceAtMost(5),
                        centerSubtitle = centerSubtitle.substringBefore(" "),
                        animationProgress = reveal,
                    )
                    WrappedGenresLegend(
                        genres = summary.genres,
                        otherLabel = otherLabel,
                        twoColumns = true,
                    )
                }
            }

            if (secondary != null && !weekdayName.isNullOrBlank()) {
                val secondaryPct = (secondary.shareFraction * 100f).roundToInt()
                val rightText =
                    if (secondaryPct > 0) {
                        stringResource(Res.string.wrapped_genres_weekday_share, secondary.genre, secondaryPct)
                    } else {
                        secondary.genre
                    }
                WrappedSurfaceCard(
                    cornerRadius = 20.dp,
                    contentPadding = 16.dp,
                    modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = 0.46f, endFraction = 1f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(Res.string.wrapped_genres_weekday_label, weekdayName),
                            style = MeloType.labelMedium,
                            color = WrappedColors.TextSecondary,
                        )
                        Text(
                            text = rightText,
                            style = MeloType.body.tabular(),
                            fontWeight = FontWeight.Bold,
                            color = WrappedColors.AccentPink,
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
