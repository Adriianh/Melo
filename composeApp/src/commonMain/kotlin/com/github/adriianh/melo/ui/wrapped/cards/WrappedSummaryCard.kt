@file:Suppress(
    "CyclomaticComplexMethod",
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.wrapped.cards

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.WrappedSummary
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.stats_genre_other
import com.github.adriianh.melo.resources.stats_wrapped_badge
import com.github.adriianh.melo.resources.wrapped_summary_artists_header
import com.github.adriianh.melo.resources.wrapped_summary_genre_header
import com.github.adriianh.melo.resources.wrapped_summary_hour_header
import com.github.adriianh.melo.resources.wrapped_summary_minutes_header
import com.github.adriianh.melo.resources.wrapped_summary_save_action
import com.github.adriianh.melo.resources.wrapped_summary_share_action
import com.github.adriianh.melo.resources.wrapped_summary_songs_header
import com.github.adriianh.melo.ui.stats.charts.statsChartPalette
import com.github.adriianh.melo.ui.stats.formatHour12
import com.github.adriianh.melo.ui.wrapped.WrappedCardTheme
import com.github.adriianh.melo.ui.wrapped.WrappedColors
import com.github.adriianh.melo.ui.wrapped.WrappedPalette
import com.github.adriianh.melo.ui.wrapped.WrappedSummaryConfig
import com.github.adriianh.melo.ui.wrapped.WrappedSummaryPreset
import com.github.adriianh.melo.ui.wrapped.formatSpaceGroupedInt
import com.github.adriianh.melo.ui.wrapped.wrappedMobileBackgroundBrush
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

private const val MS_PER_MINUTE = 60_000L

@Composable
internal fun WrappedSummaryCard(
    modifier: Modifier = Modifier,
    summary: WrappedSummary,
    theme: WrappedCardTheme,
    isExporting: Boolean,
    onShareImage: () -> Unit,
    onSaveImage: () -> Unit,
    palette: WrappedPalette = WrappedPalette.default,
    selectedPreset: WrappedSummaryPreset = WrappedSummaryPreset.AUTO,
    customHue: Float = 260f,
    customDark: Boolean = false,
    config: WrappedSummaryConfig = WrappedSummaryConfig(),
    onSelectPreset: (WrappedSummaryPreset) -> Unit = {},
    onOpenCustomizer: () -> Unit = {},
    isActive: Boolean = true,
    reduceMotion: Boolean = false,
) {
    val shareLabel = stringResource(Res.string.wrapped_summary_share_action)
    val saveLabel = stringResource(Res.string.wrapped_summary_save_action)
    val reveal = rememberWrappedRevealProgress(isActive = isActive, reduceMotion = reduceMotion, key = summary.year)

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(
                    wrappedMobileBackgroundBrush(
                        topAccent = WrappedColors.AccentYellow,
                        bottomAccent = WrappedColors.AccentPink,
                    ),
                ).statusBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 96.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        WrappedSummaryVisualCard(
            summary = summary,
            theme = theme,
            config = config,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .wrappedStaggeredReveal(reveal, startFraction = 0f, endFraction = 0.65f),
        )

        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .wrappedStaggeredReveal(reveal, startFraction = 0.30f, endFraction = 0.95f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            WrappedSummaryColorBar(
                palette = palette,
                selectedPreset = selectedPreset,
                customHue = customHue,
                customDark = customDark,
                onSelectPreset = onSelectPreset,
                onOpenCustomizer = onOpenCustomizer,
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onShareImage,
                    enabled = !isExporting,
                    shape = RoundedCornerShape(999.dp),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = WrappedColors.AccentYellow,
                            contentColor = WrappedColors.OnAccent,
                        ),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = WrappedColors.OnAccent,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = shareLabel, style = MeloType.body, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onSaveImage,
                    enabled = !isExporting,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, WrappedColors.BorderDialog),
                    colors =
                        ButtonDefaults.outlinedButtonColors(
                            containerColor = WrappedColors.SurfaceCard,
                            contentColor = WrappedColors.TextPrimary,
                        ),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text(text = saveLabel, style = MeloType.body, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

/**
 * Pure visual summary card (no PII, no interactive buttons) shared between the on-screen Story
 * card and the fixed 1080×1920 GraphicsLayer PNG exporter.
 */
@Composable
internal fun WrappedSummaryVisualCard(
    modifier: Modifier = Modifier,
    summary: WrappedSummary,
    theme: WrappedCardTheme,
    config: WrappedSummaryConfig = WrappedSummaryConfig(),
) {
    val badge = stringResource(Res.string.stats_wrapped_badge, summary.year)
    val artistsHeader = stringResource(Res.string.wrapped_summary_artists_header)
    val songsHeader = stringResource(Res.string.wrapped_summary_songs_header)
    val minutesHeader = stringResource(Res.string.wrapped_summary_minutes_header)
    val genreHeader = stringResource(Res.string.wrapped_summary_genre_header)
    val hourHeader = stringResource(Res.string.wrapped_summary_hour_header)
    val otherLabel = stringResource(Res.string.stats_genre_other)

    val totalMinutes = (summary.totalMs / MS_PER_MINUTE).toInt()
    val topGenre = summary.genres.firstOrNull()?.let { if (it.isOther) otherLabel else it.genre } ?: otherLabel
    val peakHour = formatHour12(summary.peakHour)
    val palette = remember(theme.accent) { statsChartPalette(theme.accent) }
    val topTrack = summary.topTracks.firstOrNull()

    val formattedMinutes = formatSpaceGroupedInt(totalMinutes)
    val cardDescription =
        "$badge. $minutesHeader: $formattedMinutes. $genreHeader: $topGenre. $hourHeader: $peakHour."
    val posterShape = RoundedCornerShape(26.dp)

    Box(
        modifier =
            modifier
                .clip(posterShape)
                .background(Brush.verticalGradient(listOf(theme.gradientTop, theme.gradientBottom)))
                .border(1.5.dp, theme.onSurface.copy(alpha = 0.22f), posterShape)
                .semantics(mergeDescendants = true) { contentDescription = cardDescription },
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val orbCenter = Offset(size.width * 0.88f, size.height * 0.14f)
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                        center = orbCenter,
                        radius = size.minDimension * 0.60f,
                    ),
                radius = size.minDimension * 0.60f,
                center = orbCenter,
            )
            val ringStroke = Stroke(width = 1.dp.toPx())
            repeat(3) { idx ->
                drawCircle(
                    color = theme.onSurface.copy(alpha = 0.08f - idx * 0.02f),
                    radius = size.minDimension * (0.30f + idx * 0.14f),
                    center = orbCenter,
                    style = ringStroke,
                )
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (config.showCoverArt && topTrack != null) {
                        val fallback = palette.first()
                        Box(
                            modifier =
                                Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.linearGradient(listOf(fallback, fallback.copy(alpha = 0.55f))))
                                    .border(1.dp, theme.onSurface.copy(alpha = 0.26f), RoundedCornerShape(12.dp)),
                        ) {
                            if (!topTrack.track.artworkUrl.isNullOrBlank()) {
                                MeloAsyncImage(
                                    url = topTrack.track.artworkUrl,
                                    contentDescription = null,
                                    size = 48.dp,
                                    shape = RoundedCornerShape(12.dp),
                                )
                            }
                        }
                    }
                    Column {
                        Text(
                            text = badge,
                            style = MeloType.labelSmall.copy(letterSpacing = 1.6.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = theme.onSurfaceSecondary,
                        )
                        Text(
                            text = summary.year.toString(),
                            style = MeloType.titleLarge.copy(fontSize = 26.sp, lineHeight = 28.sp),
                            fontWeight = FontWeight.Black,
                            color = theme.onSurface,
                        )
                    }
                }
                Text(
                    text = "Melo",
                    style = MeloType.titleSmall,
                    fontWeight = FontWeight.Black,
                    color = theme.onSurface,
                )
            }

            if (config.hasAnyLists) {
                HorizontalDivider(color = theme.onSurface.copy(alpha = 0.16f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (config.showTopArtists) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = artistsHeader,
                                style = MeloType.labelSmall.copy(letterSpacing = 0.8.sp),
                                fontWeight = FontWeight.Bold,
                                color = theme.onSurfaceSecondary,
                            )
                            summary.topArtists.take(5).forEachIndexed { i, artist ->
                                Text(
                                    text = "${i + 1}. ${artist.artist}",
                                    style = MeloType.body,
                                    fontWeight = if (i == 0) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = theme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    if (config.showTopSongs) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = songsHeader,
                                style = MeloType.labelSmall.copy(letterSpacing = 0.8.sp),
                                fontWeight = FontWeight.Bold,
                                color = theme.onSurfaceSecondary,
                            )
                            summary.topTracks.take(5).forEachIndexed { i, track ->
                                Text(
                                    text = "${i + 1}. ${track.track.title}",
                                    style = MeloType.body,
                                    fontWeight = if (i == 0) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = theme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            if (config.hasAnyMetrics) {
                HorizontalDivider(color = theme.onSurface.copy(alpha = 0.16f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (config.showMinutes) {
                        SummaryMetricColumn(
                            label = minutesHeader,
                            value = formatSpaceGroupedInt(totalMinutes),
                            theme = theme,
                        )
                    }
                    if (config.showTopGenre) {
                        SummaryMetricColumn(label = genreHeader, value = topGenre, theme = theme)
                    }
                    if (config.showPeakHour) {
                        SummaryMetricColumn(label = hourHeader, value = peakHour, theme = theme)
                    }
                }
            }

            if (config.showMonthlyChart) {
                Canvas(modifier = Modifier.fillMaxWidth().height(54.dp)) {
                    val values = summary.monthlyTotalsMs
                    if (values.isEmpty()) return@Canvas
                    val maxVal = values.maxOrNull()?.coerceAtLeast(1L) ?: 1L
                    val peakIdx = values.indices.maxByOrNull { values[it] }
                    val gap = 4.dp.toPx()
                    val barW = ((size.width - gap * (values.size - 1)) / values.size).coerceAtLeast(3f)
                    val radius = (barW * 0.30f).coerceAtMost(5.dp.toPx())
                    values.forEachIndexed { idx, value ->
                        val frac = (value.toFloat() / maxVal.toFloat()).coerceIn(0.22f, 1f)
                        val barH = size.height * frac
                        val isPeak = idx == peakIdx && value > 0L
                        drawRoundRect(
                            color = if (isPeak) theme.onSurface else theme.onSurface.copy(alpha = 0.42f),
                            topLeft = Offset(idx * (barW + gap), size.height - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(radius, radius),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricColumn(
    label: String,
    value: String,
    theme: WrappedCardTheme,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MeloType.labelSmall.copy(letterSpacing = 0.8.sp),
            fontWeight = FontWeight.Bold,
            color = theme.onSurfaceSecondary,
        )
        Text(
            text = value,
            style = MeloType.titleMedium.copy(fontSize = 19.sp),
            fontWeight = FontWeight.Black,
            color = theme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
