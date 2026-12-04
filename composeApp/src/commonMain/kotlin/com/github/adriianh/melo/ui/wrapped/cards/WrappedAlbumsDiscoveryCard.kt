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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.WrappedAlbumStat
import com.github.adriianh.core.domain.model.WrappedSummary
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.wrapped_albums_discovery_label
import com.github.adriianh.melo.resources.wrapped_albums_empty
import com.github.adriianh.melo.resources.wrapped_albums_eyebrow
import com.github.adriianh.melo.resources.wrapped_albums_new_artists
import com.github.adriianh.melo.resources.wrapped_albums_repeat_artists
import com.github.adriianh.melo.resources.wrapped_albums_title
import com.github.adriianh.melo.resources.wrapped_stat_artists
import com.github.adriianh.melo.ui.wrapped.WrappedArtworkFrame
import com.github.adriianh.melo.ui.wrapped.WrappedColors
import com.github.adriianh.melo.ui.wrapped.WrappedDiscoveryBar
import com.github.adriianh.melo.ui.wrapped.WrappedSurfaceCard
import com.github.adriianh.melo.ui.wrapped.formatPercentSpaced
import com.github.adriianh.melo.ui.wrapped.formatSpaceGroupedInt
import com.github.adriianh.melo.ui.wrapped.tabular
import com.github.adriianh.melo.ui.wrapped.wrappedMobileBackgroundBrush
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun WrappedAlbumsDiscoveryCard(
    modifier: Modifier = Modifier,
    summary: WrappedSummary,
    isActive: Boolean = true,
    reduceMotion: Boolean = false,
) {
    val albums = summary.topAlbums.take(3)
    val discovery = summary.newVsRepeatArtists
    val reveal = rememberWrappedRevealProgress(isActive = isActive, reduceMotion = reduceMotion, key = summary.year)

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(wrappedMobileBackgroundBrush(topAccent = WrappedColors.AccentPink)),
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
                    text = stringResource(Res.string.wrapped_albums_eyebrow),
                    style = MeloType.labelMedium,
                    color = WrappedColors.AccentPink,
                )
                Text(
                    text = stringResource(Res.string.wrapped_albums_title),
                    style = MeloType.titleLarge.copy(fontSize = 26.sp, lineHeight = 32.sp),
                    fontWeight = FontWeight.Bold,
                    color = WrappedColors.TextPrimary,
                )
            }

            if (albums.isEmpty()) {
                WrappedSurfaceCard(cornerRadius = 20.dp, contentPadding = 20.dp) {
                    Text(
                        text = stringResource(Res.string.wrapped_albums_empty),
                        style = MeloType.body,
                        color = WrappedColors.TextSecondary,
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    albums.forEachIndexed { idx, album ->
                        val start = (0.12f + idx * 0.12f).coerceAtMost(0.45f)
                        WrappedAlbumProgressRow(
                            rank = idx + 1,
                            album = album,
                            isFirst = idx == 0,
                            modifier =
                                Modifier.wrappedStaggeredReveal(
                                    progress = reveal,
                                    startFraction = start,
                                    endFraction = start + 0.45f,
                                ),
                        )
                    }
                }
            }

            WrappedSurfaceCard(
                cornerRadius = 20.dp,
                contentPadding = 16.dp,
                modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = 0.44f, endFraction = 1f),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(Res.string.wrapped_albums_discovery_label),
                            style = MeloType.labelSmall,
                            color = WrappedColors.TextSecondary,
                        )
                        Text(
                            text = "${formatSpaceGroupedInt(
                                summary.distinctArtists,
                            )} ${stringResource(Res.string.wrapped_stat_artists).lowercase()}",
                            style = MeloType.labelSmall.tabular(),
                            color = WrappedColors.TextTertiary,
                        )
                    }
                    WrappedDiscoveryBar(
                        newArtists = discovery.newArtists,
                        repeatArtists = discovery.repeatArtists,
                        barHeight = 10.dp,
                        animationProgress = reveal,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = formatSpaceGroupedInt(discovery.newArtists),
                                style = MeloType.titleLarge.copy(fontSize = 28.sp).tabular(),
                                fontWeight = FontWeight.ExtraBold,
                                color = WrappedColors.AccentPink,
                            )
                            Text(
                                text = stringResource(Res.string.wrapped_albums_new_artists),
                                style = MeloType.labelSmall,
                                color = WrappedColors.TextSecondary,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formatSpaceGroupedInt(discovery.repeatArtists),
                                style = MeloType.titleLarge.copy(fontSize = 28.sp).tabular(),
                                fontWeight = FontWeight.ExtraBold,
                                color = WrappedColors.AccentYellow,
                            )
                            Text(
                                text = stringResource(Res.string.wrapped_albums_repeat_artists),
                                style = MeloType.labelSmall,
                                color = WrappedColors.TextSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun WrappedAlbumProgressRow(
    rank: Int,
    album: WrappedAlbumStat,
    isFirst: Boolean,
    darkBackdrop: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val coverageText =
        if (album.totalAlbumTracks != null && album.totalAlbumTracks!! > 0) {
            "${album.distinctTracksPlayed}/${album.totalAlbumTracks} · ${formatPercentSpaced(album.completionRate)}"
        } else {
            "${album.distinctTracksPlayed} temas · ${formatPercentSpaced(album.completionRate)}"
        }

    WrappedSurfaceCard(
        modifier = modifier,
        containerColor = if (darkBackdrop) WrappedColors.Background.copy(alpha = 0.70f) else WrappedColors.SurfaceCard,
        borderColor = if (isFirst) WrappedColors.AccentPink.copy(alpha = 0.50f) else WrappedColors.BorderSubtle,
        cornerRadius = 18.dp,
        contentPadding = 12.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = rank.toString(),
                style = MeloType.titleMedium.tabular(),
                fontWeight = FontWeight.Bold,
                color = if (isFirst) WrappedColors.AccentPink else WrappedColors.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(20.dp),
            )
            WrappedArtworkFrame(
                url = album.artworkUrl,
                size = 52.dp,
                shape = RoundedCornerShape(8.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val titleLine = if (album.artist.isNotBlank()) "${album.title} — ${album.artist}" else album.title
                Text(
                    text = titleLine,
                    style = MeloType.body,
                    fontWeight = FontWeight.Bold,
                    color = WrappedColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(WrappedColors.Background),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth(album.completionRate.coerceIn(0.05f, 1f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (isFirst) {
                                            WrappedColors.AccentPink
                                        } else {
                                            WrappedColors.TextPrimary.copy(alpha = 0.55f)
                                        },
                                    ),
                        )
                    }
                    Text(
                        text = coverageText,
                        style = MeloType.labelSmall.tabular(),
                        color = if (isFirst) WrappedColors.AccentPink else WrappedColors.TextSecondary,
                    )
                }
            }
        }
    }
}
