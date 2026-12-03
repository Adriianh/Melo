@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "MagicNumber",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.stats.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.TrackStat
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_more_options
import com.github.adriianh.melo.resources.rankings_plays_short
import com.github.adriianh.melo.resources.stats_action_view_stats
import com.github.adriianh.melo.resources.stats_detail_action_play
import com.github.adriianh.melo.ui.components.menu.MeloContextMenu
import com.github.adriianh.melo.ui.components.menu.MeloContextMenuItem
import com.github.adriianh.melo.ui.stats.StatsTimeUnit
import com.github.adriianh.melo.ui.stats.charts.statsChartPalette
import com.github.adriianh.melo.ui.stats.formatDurationForUnit
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

/**
 * Interactive ranked track list for stats detail cards.
 *
 * Tapping a row selects it instead of starting playback immediately (preventing accidental cuts).
 * Once selected, a subtle play button overlay appears over the artwork without replacing it,
 * alongside a trailing overflow menu for playing or opening the song's stats sheet.
 */
@Composable
internal fun DetailTopTracksList(
    tracks: List<TrackStat>,
    accent: Color,
    onPlayTrack: ((Track) -> Unit)?,
    onOpenTrackStats: ((Track) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var selectedTrackId by remember(tracks) { mutableStateOf<String?>(null) }
    val palette = remember(accent) { statsChartPalette(accent) }
    val maxMs = remember(tracks) { tracks.maxOfOrNull { it.totalMs }?.coerceAtLeast(1L) ?: 1L }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tracks.forEachIndexed { index, stat ->
            val isSelected = selectedTrackId == stat.track.id
            DetailSelectableTrackRow(
                rank = index + 1,
                stat = stat,
                barFraction = (stat.totalMs.toFloat() / maxMs.toFloat()).coerceIn(0.05f, 1f),
                fallbackColor = palette[index % palette.size],
                accent = accent,
                isSelected = isSelected,
                onToggleSelect = {
                    selectedTrackId = if (isSelected) null else stat.track.id
                },
                onPlay = onPlayTrack?.let { handler -> { handler(stat.track) } },
                onViewStats = onOpenTrackStats?.let { handler -> { handler(stat.track) } },
            )
        }
    }
}

@Composable
private fun DetailSelectableTrackRow(
    rank: Int,
    stat: TrackStat,
    barFraction: Float,
    fallbackColor: Color,
    accent: Color,
    isSelected: Boolean,
    onToggleSelect: () -> Unit,
    onPlay: (() -> Unit)?,
    onViewStats: (() -> Unit)?,
) {
    var showMenu by remember { mutableStateOf(false) }
    val playsText = stringResource(Res.string.rankings_plays_short, stat.playCount)
    val durationText = formatDurationForUnit(stat.totalMs, StatsTimeUnit.AUTO)

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (isSelected) accent.copy(alpha = 0.14f) else Color.Transparent)
                .clickable(onClick = onToggleSelect)
                .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = rank.toString(),
            style = MeloType.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (isSelected) accent else MeloColors.textMuted,
            textAlign = TextAlign.End,
            modifier = Modifier.width(20.dp),
        )
        Box(
            modifier =
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.linearGradient(listOf(fallbackColor, fallbackColor.copy(alpha = 0.55f))),
                    ),
            contentAlignment = Alignment.Center,
        ) {
            if (!stat.track.artworkUrl.isNullOrBlank()) {
                MeloAsyncImage(
                    url = stat.track.artworkUrl,
                    contentDescription = stat.track.title,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (isSelected && onPlay != null) {
                Box(
                    modifier =
                        Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.62f))
                            .clickable(onClick = onPlay),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = stringResource(Res.string.stats_detail_action_play),
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stat.track.title,
                style = MeloType.body,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = MeloColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MeloColors.surface2),
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth(barFraction)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(accent),
                )
            }
        }
        Text(
            text = playsText,
            style = MeloType.labelSmall,
            color = MeloColors.textMuted,
        )
        Text(
            text = durationText,
            style = MeloType.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MeloColors.textPrimary,
        )
        if (isSelected && (onPlay != null || onViewStats != null)) {
            Box {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = stringResource(Res.string.a11y_more_options),
                        tint = MeloColors.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                MeloContextMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                ) {
                    if (onPlay != null) {
                        MeloContextMenuItem(
                            text = stringResource(Res.string.stats_detail_action_play),
                            icon = Icons.Default.PlayArrow,
                            iconTint = accent,
                            onClick = {
                                showMenu = false
                                onPlay()
                            },
                        )
                    }
                    if (onViewStats != null) {
                        MeloContextMenuItem(
                            text = stringResource(Res.string.stats_action_view_stats),
                            icon = Icons.Default.BarChart,
                            onClick = {
                                showMenu = false
                                onViewStats()
                            },
                        )
                    }
                }
            }
        } else {
            Spacer(modifier = Modifier.width(0.dp))
        }
    }
}
