@file:Suppress(
    "CyclomaticComplexMethod",
    "FunctionNaming",
    "LongMethod",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.wrapped.desktop

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.WrappedSummary
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.stats_genre_other
import com.github.adriianh.melo.resources.stats_wrapped_badge
import com.github.adriianh.melo.resources.wrapped_artist_eyebrow
import com.github.adriianh.melo.resources.wrapped_artist_first_time
import com.github.adriianh.melo.resources.wrapped_artist_first_track
import com.github.adriianh.melo.resources.wrapped_artist_record_day
import com.github.adriianh.melo.resources.wrapped_artist_streak_days
import com.github.adriianh.melo.resources.wrapped_artist_streak_label
import com.github.adriianh.melo.resources.wrapped_artist_year_share
import com.github.adriianh.melo.resources.wrapped_genres_eyebrow
import com.github.adriianh.melo.resources.wrapped_intro_subtitle
import com.github.adriianh.melo.resources.wrapped_intro_title
import com.github.adriianh.melo.resources.wrapped_minutes_eyebrow
import com.github.adriianh.melo.resources.wrapped_months_full
import com.github.adriianh.melo.resources.wrapped_months_initials
import com.github.adriianh.melo.resources.wrapped_peak_hour_callout
import com.github.adriianh.melo.resources.wrapped_peak_hour_eyebrow
import com.github.adriianh.melo.resources.wrapped_stat_artists
import com.github.adriianh.melo.resources.wrapped_stat_hours_listened
import com.github.adriianh.melo.resources.wrapped_stat_plays
import com.github.adriianh.melo.resources.wrapped_stat_songs
import com.github.adriianh.melo.resources.wrapped_top_songs_completion
import com.github.adriianh.melo.resources.wrapped_top_songs_times
import com.github.adriianh.melo.resources.wrapped_top_songs_title
import com.github.adriianh.melo.resources.wrapped_weekdays_full
import com.github.adriianh.melo.ui.stats.formatHour12
import com.github.adriianh.melo.ui.wrapped.WrappedArtworkFrame
import com.github.adriianh.melo.ui.wrapped.WrappedColors
import com.github.adriianh.melo.ui.wrapped.WrappedGenresDonut
import com.github.adriianh.melo.ui.wrapped.WrappedGenresLegend
import com.github.adriianh.melo.ui.wrapped.WrappedHourlyBarChart
import com.github.adriianh.melo.ui.wrapped.WrappedMonthlyBarChart
import com.github.adriianh.melo.ui.wrapped.WrappedSurfaceCard
import com.github.adriianh.melo.ui.wrapped.cards.WrappedSongRow
import com.github.adriianh.melo.ui.wrapped.cards.formatRankDeltaLabel
import com.github.adriianh.melo.ui.wrapped.cards.rememberWrappedRevealProgress
import com.github.adriianh.melo.ui.wrapped.cards.wrappedStaggeredReveal
import com.github.adriianh.melo.ui.wrapped.formatEpochUtcReadable
import com.github.adriianh.melo.ui.wrapped.formatIsoDateReadable
import com.github.adriianh.melo.ui.wrapped.formatPercentSpaced
import com.github.adriianh.melo.ui.wrapped.formatSpaceGroupedInt
import com.github.adriianh.melo.ui.wrapped.tabular
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val MS_PER_MINUTE = 60_000L
private const val MS_PER_HOUR = 3_600_000L

@Composable
internal fun WrappedDesktopCoverView(
    summary: WrappedSummary,
    reduceMotion: Boolean = false,
) {
    val hours = (summary.totalMs / MS_PER_HOUR).toInt()
    val art1 =
        summary.topTracks
            .getOrNull(0)
            ?.track
            ?.artworkUrl ?: summary.heroArtworkUrl
    val art2 = summary.topArtistHighlight?.artworkUrl ?: summary.topArtists.firstOrNull()?.artworkUrl
    val art3 =
        summary.topTracks
            .getOrNull(1)
            ?.track
            ?.artworkUrl
    val art4 = summary.topPlaylists.firstOrNull()?.artworkUrl ?: summary.topAlbums.firstOrNull()?.artworkUrl
    val reveal = rememberWrappedRevealProgress(isActive = true, reduceMotion = reduceMotion, key = summary.year)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(28.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(7f),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = 0f, endFraction = 0.50f),
            ) {
                Text(
                    text = stringResource(Res.string.stats_wrapped_badge, summary.year),
                    style = MeloType.labelSmall.copy(letterSpacing = 1.2.sp),
                    fontWeight = FontWeight.Bold,
                    color = WrappedColors.AccentYellow,
                )
                Text(
                    text = stringResource(Res.string.wrapped_intro_title).replace("\n", " "),
                    style =
                        MeloType.titleLarge.copy(
                            fontSize = 48.sp,
                            lineHeight = 52.sp,
                            letterSpacing = (-1.2).sp,
                        ),
                    fontWeight = FontWeight.Black,
                    color = WrappedColors.TextPrimary,
                )
                Text(
                    text =
                        stringResource(
                            Res.string.wrapped_intro_subtitle,
                            formatSpaceGroupedInt(hours),
                            formatSpaceGroupedInt(summary.distinctTracks),
                        ),
                    style = MeloType.body.copy(fontSize = 15.sp, lineHeight = 22.sp),
                    color = WrappedColors.TextSecondary,
                )
            }

            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .wrappedStaggeredReveal(reveal, startFraction = 0.24f, endFraction = 0.80f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                DesktopStatTile(
                    value = "${formatSpaceGroupedInt(hours)} h",
                    label = stringResource(Res.string.wrapped_stat_hours_listened),
                    valueColor = WrappedColors.AccentYellow,
                    modifier = Modifier.weight(1f),
                )
                DesktopStatTile(
                    value = formatSpaceGroupedInt(summary.playCount),
                    label = stringResource(Res.string.wrapped_stat_plays),
                    modifier = Modifier.weight(1f),
                )
                DesktopStatTile(
                    value = formatSpaceGroupedInt(summary.distinctTracks),
                    label = stringResource(Res.string.wrapped_stat_songs),
                    modifier = Modifier.weight(1f),
                )
                DesktopStatTile(
                    value = formatSpaceGroupedInt(summary.distinctArtists),
                    label = stringResource(Res.string.wrapped_stat_artists),
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Column(
            modifier =
                Modifier
                    .weight(5f)
                    .wrappedStaggeredReveal(reveal, startFraction = 0.16f, endFraction = 0.85f),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                WrappedArtworkFrame(
                    url = art1,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f).aspectRatio(1f),
                )
                WrappedArtworkFrame(
                    url = art2,
                    shape = CircleShape,
                    borderColor = WrappedColors.AccentYellow,
                    borderWidth = 2.dp,
                    modifier = Modifier.weight(1f).aspectRatio(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                WrappedArtworkFrame(
                    url = art3,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f).aspectRatio(1f),
                )
                WrappedArtworkFrame(
                    url = art4,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f).aspectRatio(1f),
                )
            }
        }
    }
}

@Composable
private fun DesktopStatTile(
    modifier: Modifier = Modifier,
    value: String,
    label: String,
    valueColor: Color = WrappedColors.TextPrimary,
) {
    WrappedSurfaceCard(
        modifier = modifier,
        containerColor = WrappedColors.Background.copy(alpha = 0.70f),
        cornerRadius = 18.dp,
        contentPadding = 14.dp,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = value,
                style = MeloType.titleLarge.copy(fontSize = 22.sp).tabular(),
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MeloType.labelSmall,
                color = WrappedColors.TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun WrappedDesktopSongsView(
    summary: WrappedSummary,
    reduceMotion: Boolean = false,
) {
    val totalMinutes = (summary.totalMs / MS_PER_MINUTE).toInt()
    val totalHours = (summary.totalMs / MS_PER_HOUR).toInt()
    val monthNames = stringResource(Res.string.wrapped_months_full).split(",")
    val monthInitials = stringResource(Res.string.wrapped_months_initials).split(",")
    val weekdays = stringResource(Res.string.wrapped_weekdays_full).split(",")
    val peakMonthIdx =
        summary.peakMonthKey
            ?.substringAfter("-", "")
            ?.toIntOrNull()
            ?.minus(1)
    val peakMonthName = peakMonthIdx?.let { monthNames.getOrNull(it) }
    val peakHours = (summary.peakMonthMs / MS_PER_HOUR).toInt()
    val otherLabel = stringResource(Res.string.stats_genre_other)
    val topGenre = summary.genres.firstOrNull()
    val topGenreName = topGenre?.let { if (it.isOther) otherLabel else it.genre } ?: otherLabel
    val completionPct = summary.topTrackCompletionRate?.let { (it * 100f).roundToInt().coerceIn(0, 100) }
    val completionSuffix = completionPct?.let { stringResource(Res.string.wrapped_top_songs_completion, it) }
    val timesLabel = stringResource(Res.string.wrapped_top_songs_times)
    val reveal = rememberWrappedRevealProgress(isActive = true, reduceMotion = reduceMotion, key = summary.year)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(28.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.wrappedStaggeredReveal(reveal, startFraction = 0f, endFraction = 0.45f),
            ) {
                Text(
                    text = stringResource(Res.string.wrapped_minutes_eyebrow),
                    style = MeloType.labelMedium,
                    color = WrappedColors.AccentSky,
                )
                Text(
                    text = "${formatSpaceGroupedInt(totalMinutes)} min",
                    style =
                        MeloType.titleLarge
                            .copy(fontSize = 48.sp, lineHeight = 52.sp, letterSpacing = (-1.2).sp)
                            .tabular(),
                    fontWeight = FontWeight.Black,
                    color = WrappedColors.TextPrimary,
                )
                val peakCopy =
                    if (peakMonthName != null && peakHours > 0) {
                        "${formatSpaceGroupedInt(totalHours)} horas totales · $peakMonthName fue tu mes más intenso con $peakHours horas."
                    } else {
                        "${formatSpaceGroupedInt(totalHours)} horas totales escuchadas este año."
                    }
                Text(
                    text = peakCopy,
                    style = MeloType.body.tabular(),
                    color = WrappedColors.TextSecondary,
                )
            }

            WrappedSurfaceCard(
                containerColor = WrappedColors.Background.copy(alpha = 0.70f),
                cornerRadius = 18.dp,
                contentPadding = 16.dp,
            ) {
                WrappedMonthlyBarChart(
                    monthlyTotalsMs = summary.monthlyTotalsMs,
                    peakMonthIndex = peakMonthIdx,
                    accent = WrappedColors.AccentSky,
                    monthInitials = monthInitials,
                    barHeight = 112.dp,
                    animationProgress = reveal,
                )
            }

            WrappedSurfaceCard(
                containerColor = WrappedColors.Background.copy(alpha = 0.70f),
                cornerRadius = 18.dp,
                contentPadding = 16.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        val genreLine =
                            "Tu género #1: $topGenreName " +
                                "(${formatPercentSpaced(topGenre?.shareFraction ?: 0f)})"
                        Text(
                            text = genreLine,
                            style = MeloType.labelMedium.tabular(),
                            color = WrappedColors.AccentPink,
                        )
                        val sec = summary.secondaryWeekdayGenre
                        val day = sec?.let { weekdays.getOrNull(it.weekday) }
                        if (sec != null && !day.isNullOrBlank()) {
                            val secLine =
                                "Los $day sonaste más a ${sec.genre} " +
                                    "(${formatPercentSpaced(sec.shareFraction)})"
                            Text(
                                text = secLine,
                                style = MeloType.body.tabular(),
                                color = WrappedColors.TextSecondary,
                            )
                        }
                    }
                    Text(
                        text = formatHour12(summary.peakHour),
                        style = MeloType.titleLarge.copy(fontSize = 24.sp).tabular(),
                        fontWeight = FontWeight.Bold,
                        color = WrappedColors.TextPrimary,
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(Res.string.wrapped_top_songs_title),
                style = MeloType.labelMedium,
                color = WrappedColors.AccentYellow,
            )
            summary.topTracks.take(5).forEachIndexed { idx, stat ->
                val start = (0.10f + idx * 0.10f).coerceAtMost(0.50f)
                WrappedSongRow(
                    rank = idx + 1,
                    stat = stat,
                    isHero = idx == 0,
                    subtitleOverride =
                        if (idx == 0 && completionSuffix != null) {
                            "${stat.track.artist} · $completionSuffix"
                        } else {
                            stat.track.artist
                        },
                    timesLabel = timesLabel,
                    compact = true,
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
}

@Composable
internal fun WrappedDesktopPeakHourAndGenresView(
    summary: WrappedSummary,
    reduceMotion: Boolean = false,
) {
    val peakHour = summary.peakHour.coerceIn(0, 23)
    val nextHour = (peakHour + 1) % 24
    val formattedPeak = formatHour12(peakHour)
    val formattedNext = formatHour12(nextHour)
    val otherLabel = stringResource(Res.string.stats_genre_other)
    val weekdays = stringResource(Res.string.wrapped_weekdays_full).split(",")
    val topGenre = summary.genres.firstOrNull()
    val topGenreName = topGenre?.let { if (it.isOther) otherLabel else it.genre } ?: otherLabel
    val reveal = rememberWrappedRevealProgress(isActive = true, reduceMotion = reduceMotion, key = summary.year)

    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        WrappedSurfaceCard(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .wrappedStaggeredReveal(reveal, startFraction = 0f, endFraction = 0.60f),
            containerColor = WrappedColors.Background.copy(alpha = 0.70f),
            cornerRadius = 20.dp,
            contentPadding = 22.dp,
        ) {
            Column(
                modifier = Modifier.fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(Res.string.wrapped_peak_hour_eyebrow),
                        style = MeloType.labelMedium,
                        color = WrappedColors.AccentYellow,
                    )
                    Text(
                        text = formattedPeak,
                        style = MeloType.titleLarge.copy(fontSize = 40.sp, lineHeight = 44.sp).tabular(),
                        fontWeight = FontWeight.ExtraBold,
                        color = WrappedColors.AccentYellow,
                    )
                    Text(
                        text = "${formatPercentSpaced(
                            summary.peakHourShareFraction,
                        )} ${stringResource(Res.string.wrapped_peak_hour_callout, formattedPeak, formattedNext)}",
                        style = MeloType.body.tabular(),
                        color = WrappedColors.TextSecondary,
                    )
                }

                WrappedHourlyBarChart(
                    hourlyDistribution = summary.hourlyDistribution,
                    peakHour = peakHour,
                    accent = WrappedColors.AccentYellow,
                    barHeight = 148.dp,
                    animationProgress = reveal,
                )
            }
        }

        WrappedSurfaceCard(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .wrappedStaggeredReveal(reveal, startFraction = 0.18f, endFraction = 0.78f),
            containerColor = WrappedColors.Background.copy(alpha = 0.70f),
            cornerRadius = 20.dp,
            contentPadding = 22.dp,
        ) {
            Column(
                modifier = Modifier.fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(Res.string.wrapped_genres_eyebrow),
                        style = MeloType.labelMedium,
                        color = WrappedColors.AccentPink,
                    )
                    Text(
                        text = "$topGenreName · ${formatPercentSpaced(topGenre?.shareFraction ?: 0f)}",
                        style = MeloType.titleLarge.copy(fontSize = 36.sp, lineHeight = 40.sp).tabular(),
                        fontWeight = FontWeight.ExtraBold,
                        color = WrappedColors.TextPrimary,
                    )
                    val sec = summary.secondaryWeekdayGenre
                    val day = sec?.let { weekdays.getOrNull(it.weekday) }
                    if (sec != null && !day.isNullOrBlank()) {
                        val secDesc =
                            "Y sonaste a ${sec.genre} cada vez que llegaba el $day " +
                                "(${formatPercentSpaced(sec.shareFraction)})."
                        Text(
                            text = secDesc,
                            style = MeloType.body.tabular(),
                            color = WrappedColors.TextSecondary,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    WrappedGenresDonut(
                        genres = summary.genres,
                        size = 132.dp,
                        strokeWidth = 18.dp,
                        centerCount = summary.genres.size.coerceAtMost(5),
                        animationProgress = reveal,
                    )
                    WrappedGenresLegend(
                        genres = summary.genres,
                        otherLabel = otherLabel,
                        twoColumns = false,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
internal fun WrappedDesktopTopArtistView(
    summary: WrappedSummary,
    reduceMotion: Boolean = false,
) {
    val highlight = summary.topArtistHighlight
    val fallback = summary.topArtists.firstOrNull()
    val artistName = highlight?.artistName ?: fallback?.artist ?: ""
    val artworkUrl = highlight?.artworkUrl ?: fallback?.artworkUrl
    val sharePct = ((highlight?.shareFraction ?: 0f) * 100f).roundToInt().coerceIn(0, 100)
    val artistHours = ((highlight?.totalMs ?: fallback?.totalMs ?: 0L) / MS_PER_HOUR).toInt()
    val monthNames = stringResource(Res.string.wrapped_months_full).split(",")
    val deltaText = highlight?.rankDelta?.let { formatRankDeltaLabel(it, summary.year) }
    val reveal = rememberWrappedRevealProgress(isActive = true, reduceMotion = reduceMotion, key = summary.year)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(28.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier =
                Modifier
                    .weight(5f)
                    .wrappedStaggeredReveal(reveal, startFraction = 0f, endFraction = 0.58f),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(Res.string.wrapped_artist_eyebrow),
                style = MeloType.labelMedium,
                color = WrappedColors.AccentYellow,
            )
            Box(contentAlignment = Alignment.BottomStart) {
                WrappedArtworkFrame(
                    url = artworkUrl,
                    size = 168.dp,
                    shape = CircleShape,
                    borderColor = WrappedColors.AccentYellow,
                    borderWidth = 2.dp,
                )
                if (!deltaText.isNullOrBlank()) {
                    Row(
                        modifier =
                            Modifier
                                .offset(x = 12.dp, y = 10.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(WrappedColors.AccentYellow)
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.TrendingUp,
                            contentDescription = null,
                            tint = WrappedColors.OnAccent,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = deltaText,
                            style = MeloType.labelSmall.tabular(),
                            fontWeight = FontWeight.Bold,
                            color = WrappedColors.OnAccent,
                        )
                    }
                }
            }
            Text(
                text = artistName,
                style = MeloType.titleLarge.copy(fontSize = 44.sp, lineHeight = 48.sp, letterSpacing = (-1).sp),
                fontWeight = FontWeight.Black,
                color = WrappedColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val shareCopy =
                "${stringResource(Res.string.wrapped_artist_year_share, sharePct)} " +
                    "(${formatSpaceGroupedInt(artistHours)} h)."
            Text(
                text = shareCopy,
                style = MeloType.body.copy(fontSize = 15.sp).tabular(),
                color = WrappedColors.TextSecondary,
            )
        }

        Column(
            modifier =
                Modifier
                    .weight(7f)
                    .wrappedStaggeredReveal(reveal, startFraction = 0.20f, endFraction = 0.88f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val streak = highlight?.longestStreak
            WrappedSurfaceCard(
                containerColor = WrappedColors.Background.copy(alpha = 0.70f),
                cornerRadius = 20.dp,
                contentPadding = 22.dp,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.wrapped_artist_streak_label),
                            style = MeloType.labelMedium,
                            color = WrappedColors.TextTertiary,
                        )
                        Text(
                            text =
                                stringResource(
                                    Res.string.wrapped_artist_streak_days,
                                    (streak?.days ?: 0).coerceAtLeast(1),
                                ),
                            style = MeloType.titleLarge.copy(fontSize = 36.sp, lineHeight = 40.sp).tabular(),
                            fontWeight = FontWeight.ExtraBold,
                            color = WrappedColors.AccentYellow,
                        )
                        val startIso = formatIsoDateReadable(streak?.startDateIso, monthNames)
                        val endIso = formatIsoDateReadable(streak?.endDateIso, monthNames)
                        if (startIso.isNotBlank() && endIso.isNotBlank()) {
                            Text(
                                text = "Del $startIso al $endIso sin faltar un día.",
                                style = MeloType.body,
                                color = WrappedColors.TextSecondary,
                            )
                        }
                    }
                    Box(
                        modifier =
                            Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(WrappedColors.AccentYellow.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocalFireDepartment,
                            contentDescription = null,
                            tint = WrappedColors.AccentYellow,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                WrappedSurfaceCard(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    containerColor = WrappedColors.Background.copy(alpha = 0.70f),
                    cornerRadius = 20.dp,
                    contentPadding = 20.dp,
                ) {
                    Column(
                        modifier = Modifier.fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = WrappedColors.TextTertiary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(Res.string.wrapped_artist_first_time),
                                style = MeloType.labelMedium,
                                color = WrappedColors.TextTertiary,
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = formatEpochUtcReadable(highlight?.firstPlayedUtc, monthNames).ifBlank { "—" },
                                style = MeloType.titleLarge.copy(fontSize = 24.sp),
                                fontWeight = FontWeight.Bold,
                                color = WrappedColors.TextPrimary,
                            )
                            highlight?.firstTrackTitle?.takeIf { it.isNotBlank() }?.let { firstTitle ->
                                Text(
                                    text = stringResource(Res.string.wrapped_artist_first_track, firstTitle),
                                    style = MeloType.body,
                                    color = WrappedColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                val record = highlight?.recordDay
                val recordMins = ((record?.totalMs ?: 0L) / MS_PER_MINUTE).toInt()
                WrappedSurfaceCard(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    containerColor = WrappedColors.Background.copy(alpha = 0.70f),
                    cornerRadius = 20.dp,
                    contentPadding = 20.dp,
                ) {
                    Column(
                        modifier = Modifier.fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Bolt,
                                contentDescription = null,
                                tint = WrappedColors.TextTertiary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(Res.string.wrapped_artist_record_day),
                                style = MeloType.labelMedium,
                                color = WrappedColors.TextTertiary,
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (recordMins > 0) "${formatSpaceGroupedInt(recordMins)} min" else "—",
                                style = MeloType.titleLarge.copy(fontSize = 24.sp).tabular(),
                                fontWeight = FontWeight.Bold,
                                color = WrappedColors.TextPrimary,
                            )
                            val dateStr = formatIsoDateReadable(record?.localDateIso, monthNames)
                            val playsStr = record?.playCount?.let { " · $it reproducciones" }.orEmpty()
                            Text(
                                text = if (dateStr.isNotBlank()) "$dateStr$playsStr" else "—",
                                style = MeloType.body.tabular(),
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
}
