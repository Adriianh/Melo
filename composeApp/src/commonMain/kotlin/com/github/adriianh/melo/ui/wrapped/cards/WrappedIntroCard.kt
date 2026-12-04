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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import com.github.adriianh.melo.resources.stats_wrapped_badge
import com.github.adriianh.melo.resources.wrapped_intro_subtitle
import com.github.adriianh.melo.resources.wrapped_intro_title
import com.github.adriianh.melo.resources.wrapped_start_cta
import com.github.adriianh.melo.resources.wrapped_stat_artists
import com.github.adriianh.melo.resources.wrapped_stat_hours_listened
import com.github.adriianh.melo.resources.wrapped_stat_songs
import com.github.adriianh.melo.ui.wrapped.WrappedArtworkFrame
import com.github.adriianh.melo.ui.wrapped.WrappedCardTheme
import com.github.adriianh.melo.ui.wrapped.WrappedColors
import com.github.adriianh.melo.ui.wrapped.WrappedSurfaceCard
import com.github.adriianh.melo.ui.wrapped.formatSpaceGroupedInt
import com.github.adriianh.melo.ui.wrapped.tabular
import com.github.adriianh.melo.ui.wrapped.wrappedMobileBackgroundBrush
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
    onStart: () -> Unit = {},
) {
    val hours = (summary.totalMs / MS_PER_HOUR).toInt()
    val badge = stringResource(Res.string.stats_wrapped_badge, summary.year)
    val title = stringResource(Res.string.wrapped_intro_title).replace("\n", " ")
    val subtitle =
        stringResource(
            Res.string.wrapped_intro_subtitle,
            formatSpaceGroupedInt(hours),
            formatSpaceGroupedInt(summary.distinctTracks),
        )
    val startCta = stringResource(Res.string.wrapped_start_cta)
    val hoursLabel = stringResource(Res.string.wrapped_stat_hours_listened)
    val songsLabel = stringResource(Res.string.wrapped_stat_songs)
    val artistsLabel = stringResource(Res.string.wrapped_stat_artists)
    val reveal = rememberWrappedRevealProgress(isActive = isActive, reduceMotion = reduceMotion, key = summary.year)

    val artLeft =
        summary.topTracks
            .getOrNull(0)
            ?.track
            ?.artworkUrl ?: summary.heroArtworkUrl
    val artCenter = summary.topArtistHighlight?.artworkUrl ?: summary.topArtists.firstOrNull()?.artworkUrl
    val artRight =
        summary.topTracks
            .getOrNull(1)
            ?.track
            ?.artworkUrl
            ?: summary.topAlbums.firstOrNull()?.artworkUrl

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(
                    wrappedMobileBackgroundBrush(
                        topAccent = WrappedColors.AccentYellow,
                        bottomAccent = WrappedColors.AccentPink,
                    ),
                ).semantics(mergeDescendants = true) { contentDescription = "$badge. $title. $subtitle" },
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
            Spacer(modifier = Modifier.height(4.dp))

            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .wrappedStaggeredReveal(reveal, startFraction = 0f, endFraction = 0.50f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WrappedArtworkFrame(
                        url = artLeft,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).aspectRatio(1f),
                    )
                    WrappedArtworkFrame(
                        url = artCenter,
                        shape = CircleShape,
                        borderColor = WrappedColors.AccentYellow,
                        borderWidth = 1.5.dp,
                        modifier = Modifier.weight(1f).aspectRatio(1f),
                    )
                    WrappedArtworkFrame(
                        url = artRight,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).aspectRatio(1f),
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = 0.14f, endFraction = 0.65f),
                ) {
                    Text(
                        text = badge,
                        style = MeloType.labelSmall.copy(letterSpacing = 1.2.sp),
                        fontWeight = FontWeight.Bold,
                        color = WrappedColors.AccentYellow,
                    )
                    Text(
                        text = title,
                        style =
                            MeloType.titleLarge.copy(
                                fontSize = 32.sp,
                                lineHeight = 36.sp,
                                letterSpacing = (-0.75).sp,
                            ),
                        fontWeight = FontWeight.Black,
                        color = WrappedColors.TextPrimary,
                    )
                    Text(
                        text = subtitle,
                        style = MeloType.body.copy(fontSize = 15.sp, lineHeight = 22.sp).tabular(),
                        color = WrappedColors.TextSecondary,
                    )
                }

                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .wrappedStaggeredReveal(reveal, startFraction = 0.28f, endFraction = 0.80f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IntroStatTile(
                        value = "${formatSpaceGroupedInt(hours)} h",
                        label = hoursLabel,
                        modifier = Modifier.weight(1f),
                    )
                    IntroStatTile(
                        value = formatSpaceGroupedInt(summary.distinctTracks),
                        label = songsLabel,
                        modifier = Modifier.weight(1f),
                    )
                    IntroStatTile(
                        value = formatSpaceGroupedInt(summary.distinctArtists),
                        label = artistsLabel,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Button(
                onClick = onStart,
                shape = RoundedCornerShape(999.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = WrappedColors.AccentYellow,
                        contentColor = WrappedColors.OnAccent,
                    ),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .wrappedStaggeredReveal(reveal, startFraction = 0.42f, endFraction = 1f),
            ) {
                Text(
                    text = startCta,
                    style = MeloType.body,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun IntroStatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    WrappedSurfaceCard(
        modifier = modifier,
        cornerRadius = 12.dp,
        contentPadding = 12.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = value,
                style = MeloType.titleMedium.copy(fontSize = 18.sp).tabular(),
                fontWeight = FontWeight.Bold,
                color = WrappedColors.TextPrimary,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MeloType.labelSmall,
                color = WrappedColors.TextTertiary,
                maxLines = 1,
            )
        }
    }
}
