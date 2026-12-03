@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "MagicNumber",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.stats

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.RankingEntry
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.StatsSnapshot
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.stats_a11y_next_period
import com.github.adriianh.melo.resources.stats_a11y_prev_period
import com.github.adriianh.melo.resources.stats_most_listened_subtitle
import com.github.adriianh.melo.resources.stats_most_listened_title
import com.github.adriianh.melo.resources.stats_top_albums_title
import com.github.adriianh.melo.resources.stats_top_artists_title
import com.github.adriianh.melo.resources.stats_top_card_empty
import com.github.adriianh.melo.resources.stats_top_playlists_title
import com.github.adriianh.melo.resources.stats_top_songs_title
import com.github.adriianh.melo.resources.stats_view_all
import com.github.adriianh.melo.ui.stats.charts.statsChartPalette
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.PlatformType
import com.github.adriianh.melo.util.getPlatform
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private const val MOST_LISTENED_LIMIT = 3

private data class MostListenedItem(
    val rank: Int,
    val entityId: String,
    val title: String,
    val subtitle: String,
    val artworkUrl: String?,
    val metricLabel: String,
)

@Composable
internal fun MostListenedSection(
    snapshot: StatsSnapshot,
    topPlaylists: List<RankingEntry>,
    artistAvatars: Map<String, String>,
    timeUnit: StatsTimeUnit = StatsTimeUnit.AUTO,
    isDesktop: Boolean,
    onOpenRankings: (RankingTab, StatsPeriod) -> Unit,
    onOpenDetail: (
        tab: RankingTab,
        entityId: String,
        title: String,
        subtitle: String,
        artworkUrl: String?,
        period: StatsPeriod,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val songItems =
        snapshot.topTracksByMinutes.take(MOST_LISTENED_LIMIT).mapIndexed { index, stat ->
            MostListenedItem(
                rank = index + 1,
                entityId = stat.track.id,
                title = stat.track.title,
                subtitle = stat.track.artist,
                artworkUrl = stat.track.artworkUrl,
                metricLabel = formatDurationForUnit(stat.totalMs, timeUnit),
            )
        }
    val artistItems =
        snapshot.topArtistsByMinutes.take(MOST_LISTENED_LIMIT).mapIndexed { index, stat ->
            MostListenedItem(
                rank = index + 1,
                entityId = stat.artistId,
                title = stat.artist,
                subtitle = "",
                artworkUrl = artistAvatars[stat.artist] ?: stat.artworkUrl,
                metricLabel = formatDurationForUnit(stat.totalMs, timeUnit),
            )
        }
    val albumItems =
        snapshot.topAlbumsByMinutes.take(MOST_LISTENED_LIMIT).mapIndexed { index, stat ->
            MostListenedItem(
                rank = index + 1,
                entityId = stat.albumId,
                title = stat.title,
                subtitle = stat.artist,
                artworkUrl = stat.artworkUrl,
                metricLabel = formatDurationForUnit(stat.totalMs, timeUnit),
            )
        }
    val playlistItems =
        topPlaylists.take(MOST_LISTENED_LIMIT).mapIndexed { index, entry ->
            MostListenedItem(
                rank = index + 1,
                entityId = entry.entityId,
                title = entry.title,
                subtitle = entry.subtitle,
                artworkUrl = entry.artworkUrl,
                metricLabel = formatDurationForUnit(entry.totalMs, timeUnit),
            )
        }

    val cards =
        listOf(
            Triple(RankingTab.SONGS, stringResource(Res.string.stats_top_songs_title), songItems),
            Triple(RankingTab.ARTISTS, stringResource(Res.string.stats_top_artists_title), artistItems),
            Triple(RankingTab.ALBUMS, stringResource(Res.string.stats_top_albums_title), albumItems),
            Triple(RankingTab.PLAYLISTS, stringResource(Res.string.stats_top_playlists_title), playlistItems),
        )
    val carouselState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val isDesktopPlatform = remember { getPlatform().type == PlatformType.DESKTOP }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(Res.string.stats_most_listened_title),
                    style = MeloType.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MeloColors.textPrimary,
                )
                Text(
                    text = stringResource(Res.string.stats_most_listened_subtitle),
                    style = MeloType.labelMedium,
                    color = MeloColors.textMuted,
                )
            }
            if (!isDesktop && isDesktopPlatform) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = statsCardContainerColor(),
                        border = BorderStroke(1.dp, MeloColors.glassBorder),
                    ) {
                        IconButton(
                            onClick = {
                                val prev = (carouselState.firstVisibleItemIndex - 1).coerceAtLeast(0)
                                coroutineScope.launch { carouselState.animateScrollToItem(prev) }
                            },
                            enabled = carouselState.canScrollBackward,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = stringResource(Res.string.stats_a11y_prev_period),
                                tint =
                                    if (carouselState.canScrollBackward) {
                                        MeloColors.textPrimary
                                    } else {
                                        MeloColors.textMuted.copy(alpha = 0.35f)
                                    },
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = statsCardContainerColor(),
                        border = BorderStroke(1.dp, MeloColors.glassBorder),
                    ) {
                        IconButton(
                            onClick = {
                                val next =
                                    (carouselState.firstVisibleItemIndex + 1).coerceAtMost(cards.lastIndex)
                                coroutineScope.launch { carouselState.animateScrollToItem(next) }
                            },
                            enabled = carouselState.canScrollForward,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = stringResource(Res.string.stats_a11y_next_period),
                                tint =
                                    if (carouselState.canScrollForward) {
                                        MeloColors.textPrimary
                                    } else {
                                        MeloColors.textMuted.copy(alpha = 0.35f)
                                    },
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        if (isDesktop) {
            cards.chunked(2).forEach { rowCards ->
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    rowCards.forEach { (tab, title, items) ->
                        MostListenedCategoryCard(
                            tab = tab,
                            title = title,
                            items = items,
                            onViewAll = { onOpenRankings(tab, snapshot.period) },
                            onItemClick = { item ->
                                onOpenDetail(
                                    tab,
                                    item.entityId,
                                    item.title,
                                    item.subtitle,
                                    item.artworkUrl,
                                    snapshot.period,
                                )
                            },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        } else {
            LazyRow(
                state = carouselState,
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(cards.size) { index ->
                    val (tab, title, items) = cards[index]
                    MostListenedCategoryCard(
                        tab = tab,
                        title = title,
                        items = items,
                        onViewAll = { onOpenRankings(tab, snapshot.period) },
                        onItemClick = { item ->
                            onOpenDetail(
                                tab,
                                item.entityId,
                                item.title,
                                item.subtitle,
                                item.artworkUrl,
                                snapshot.period,
                            )
                        },
                        modifier = Modifier.width(276.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MostListenedCategoryCard(
    tab: RankingTab,
    title: String,
    items: List<MostListenedItem>,
    onViewAll: () -> Unit,
    onItemClick: (MostListenedItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val palette = statsChartPalette(accent)
    val artShape = if (tab == RankingTab.ARTISTS) CircleShape else RoundedCornerShape(8.dp)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = statsCardContainerColor(),
        border = BorderStroke(1.dp, MeloColors.glassBorder),
        onClick = onViewAll,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    style = MeloType.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MeloColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.stats_view_all),
                        style = MeloType.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            if (items.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(Res.string.stats_top_card_empty),
                        style = MeloType.body,
                        color = MeloColors.textMuted,
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items.forEachIndexed { idx, item ->
                        Row(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onItemClick(item) }
                                    .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = item.rank.toString(),
                                style = MeloType.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (item.rank == 1) accent else MeloColors.textMuted,
                                modifier = Modifier.width(14.dp),
                            )
                            val fallbackTint = palette[idx % palette.size]
                            Box(
                                modifier =
                                    Modifier
                                        .size(34.dp)
                                        .clip(artShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(fallbackTint, fallbackTint.copy(alpha = 0.55f)),
                                            ),
                                        ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (!item.artworkUrl.isNullOrBlank()) {
                                    MeloAsyncImage(
                                        url = item.artworkUrl,
                                        contentDescription = item.title,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Text(
                                        text = item.title.take(1).uppercase(),
                                        style = MeloType.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                    )
                                }
                            }
                            Text(
                                text = item.title,
                                style = MeloType.body,
                                fontWeight = FontWeight.Medium,
                                color = MeloColors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = item.metricLabel,
                                style = MeloType.labelMedium,
                                color = MeloColors.textMuted,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
