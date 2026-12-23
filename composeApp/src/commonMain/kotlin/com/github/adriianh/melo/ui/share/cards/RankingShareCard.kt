@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.share.cards

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.RankDelta
import com.github.adriianh.core.domain.model.RankingEntry
import com.github.adriianh.core.domain.model.RankingPageData
import com.github.adriianh.core.domain.model.RankingSort
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.ShareCardFormat
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.share_card_plays_short
import com.github.adriianh.melo.resources.share_ranking_cat_albums
import com.github.adriianh.melo.resources.share_ranking_cat_artists
import com.github.adriianh.melo.resources.share_ranking_cat_playlists
import com.github.adriianh.melo.resources.share_ranking_cat_songs
import com.github.adriianh.melo.resources.share_ranking_delta_new
import com.github.adriianh.melo.resources.share_ranking_empty_body
import com.github.adriianh.melo.resources.share_ranking_empty_title
import com.github.adriianh.melo.resources.share_ranking_eyebrow
import com.github.adriianh.melo.resources.share_ranking_number_one
import com.github.adriianh.melo.resources.share_ranking_totals_summary
import com.github.adriianh.melo.ui.share.ShareCardTheme
import com.github.adriianh.melo.ui.share.formatShareHours
import com.github.adriianh.melo.ui.share.sharePeriodDisplayLabel
import com.github.adriianh.melo.ui.stats.formatGroupedInt
import com.github.adriianh.melo.ui.wrapped.tabular
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun RankingShareCard(
    tab: RankingTab,
    period: StatsPeriod,
    page: RankingPageData?,
    topCount: Int,
    sort: RankingSort,
    format: ShareCardFormat,
    theme: ShareCardTheme,
    artworks: Map<String, ImageBitmap>,
    username: String?,
    modifier: Modifier = Modifier,
) {
    val entries = page?.entries?.take(topCount).orEmpty()
    val categoryName = rankingCategoryPlural(tab)
    val periodLabel = sharePeriodDisplayLabel(period)
    val eyebrow = stringResource(Res.string.share_ranking_eyebrow, topCount, categoryName, periodLabel).uppercase()
    val periodTotals =
        page
            ?.takeIf { it.periodTotalPlays > 0 }
            ?.let {
                stringResource(
                    Res.string.share_ranking_totals_summary,
                    formatShareHours(it.periodTotalMs),
                    formatGroupedInt(it.periodTotalPlays),
                )
            }

    ShareCardAtmosphereBackground(
        theme = theme,
        glowCenterXFraction = 0.25f,
        glowCenterYFraction = 0.20f,
        modifier = modifier,
    ) {
        if (entries.isEmpty()) {
            EmptyRankingCardBody(
                eyebrow = eyebrow,
                periodLabel = periodLabel,
                theme = theme,
                username = username,
            )
        } else {
            when (format) {
                ShareCardFormat.STORY_9_16 ->
                    RankingCardStory(
                        tab = tab,
                        eyebrow = eyebrow,
                        periodLabel = periodLabel,
                        periodTotals = periodTotals,
                        entries = entries,
                        sort = sort,
                        theme = theme,
                        artworks = artworks,
                        username = username,
                    )

                ShareCardFormat.SQUARE_1_1 ->
                    RankingCardSquare(
                        tab = tab,
                        eyebrow = eyebrow,
                        periodLabel = periodLabel,
                        periodTotals = periodTotals,
                        entries = entries,
                        sort = sort,
                        theme = theme,
                        artworks = artworks,
                        username = username,
                    )

                ShareCardFormat.LANDSCAPE_16_9 ->
                    RankingCardLandscape(
                        tab = tab,
                        eyebrow = eyebrow,
                        periodTotals = periodTotals,
                        entries = entries,
                        sort = sort,
                        theme = theme,
                        artworks = artworks,
                        username = username,
                    )
            }
        }
    }
}

@Composable
private fun EmptyRankingCardBody(
    eyebrow: String,
    periodLabel: String,
    theme: ShareCardTheme,
    username: String?,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = eyebrow,
            style = MeloType.labelSmall.copy(letterSpacing = 1.4.sp, fontSize = 10.sp),
            fontWeight = FontWeight.Bold,
            color = theme.onSurfaceSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(Res.string.share_ranking_empty_title),
                style = MeloType.titleMedium.copy(fontSize = 18.sp),
                fontWeight = FontWeight.Bold,
                color = theme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(Res.string.share_ranking_empty_body),
                style = MeloType.body.copy(fontSize = 12.sp),
                color = theme.onSurfaceSecondary,
                textAlign = TextAlign.Center,
            )
        }
        ShareCardMeloFooter(theme = theme, username = username, periodBadge = periodLabel)
    }
}

@Composable
private fun RankingEyebrowHeader(
    eyebrow: String,
    periodTotals: String?,
    theme: ShareCardTheme,
    compact: Boolean = false,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = eyebrow,
            style = MeloType.labelSmall.copy(letterSpacing = 1.3.sp, fontSize = if (compact) 9.5.sp else 10.sp),
            fontWeight = FontWeight.Bold,
            color = theme.onSurfaceSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!periodTotals.isNullOrBlank()) {
            Text(
                text = periodTotals,
                style = MeloType.labelSmall.tabular().copy(fontSize = if (compact) 10.sp else 11.sp),
                color = theme.onSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun RankingCardStory(
    tab: RankingTab,
    eyebrow: String,
    periodLabel: String,
    periodTotals: String?,
    entries: List<RankingEntry>,
    sort: RankingSort,
    theme: ShareCardTheme,
    artworks: Map<String, ImageBitmap>,
    username: String?,
) {
    val leader = entries.first()
    val maxMetric = entryMetricValue(leader, sort).coerceAtLeast(1L)
    val rest = entries.drop(1)

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 26.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            RankingEyebrowHeader(eyebrow = eyebrow, periodTotals = periodTotals, theme = theme)

            // #1 Spotlight card
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(theme.cardSurface)
                        .border(1.dp, theme.border, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ShareCardArtworkTile(
                    bitmap = leader.artworkUrl?.let { artworks[it] },
                    title = leader.title,
                    theme = theme,
                    size = 84.dp,
                    shape = rankingCategoryShape(tab),
                    showGlow = true,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(theme.accent)
                                        .padding(horizontal = 9.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = stringResource(Res.string.share_ranking_number_one),
                                    style = MeloType.labelSmall.copy(fontSize = 10.sp),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = theme.onAccent,
                                )
                            }
                            RankingDeltaBadge(delta = leader.delta, theme = theme)
                        }
                        Text(
                            text = "01",
                            style = MeloType.titleMedium.tabular().copy(fontSize = 18.sp),
                            fontWeight = FontWeight.Black,
                            color = theme.accent.copy(alpha = 0.35f),
                        )
                    }
                    Text(
                        text = leader.title,
                        style = MeloType.titleLarge.copy(fontSize = 20.sp, lineHeight = 23.sp),
                        fontWeight = FontWeight.Black,
                        color = theme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (leader.subtitle.isNotBlank()) {
                        Text(
                            text = leader.subtitle,
                            style = MeloType.body.copy(fontSize = 12.sp),
                            color = theme.onSurfaceSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = formatRankingMetric(leader, sort),
                        style = MeloType.labelMedium.tabular().copy(fontSize = 13.sp),
                        fontWeight = FontWeight.Bold,
                        color = theme.accent,
                    )
                }
            }

            if (theme.isLight && rest.isNotEmpty()) {
                ShareCardHairlineDivider(theme = theme)
            }

            if (rest.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(if (rest.size <= 2) 18.dp else 14.dp)) {
                    rest.forEach { entry ->
                        RankingRowItem(
                            tab = tab,
                            entry = entry,
                            maxMetric = maxMetric,
                            sort = sort,
                            theme = theme,
                            artwork = entry.artworkUrl?.let { artworks[it] },
                            compact = false,
                        )
                    }
                }
            }
        }

        ShareCardMeloFooter(theme = theme, username = username, periodBadge = periodLabel)
    }
}

@Composable
private fun RankingCardSquare(
    tab: RankingTab,
    eyebrow: String,
    periodLabel: String,
    periodTotals: String?,
    entries: List<RankingEntry>,
    sort: RankingSort,
    theme: ShareCardTheme,
    artworks: Map<String, ImageBitmap>,
    username: String?,
) {
    val maxMetric = entryMetricValue(entries.first(), sort).coerceAtLeast(1L)
    val compactRows = entries.size >= 5

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        RankingEyebrowHeader(
            eyebrow = eyebrow,
            periodTotals = periodTotals,
            theme = theme,
            compact = true,
        )

        Column(verticalArrangement = Arrangement.spacedBy(if (compactRows) 9.dp else 16.dp)) {
            entries.forEach { entry ->
                RankingRowItem(
                    tab = tab,
                    entry = entry,
                    maxMetric = maxMetric,
                    sort = sort,
                    theme = theme,
                    artwork = entry.artworkUrl?.let { artworks[it] },
                    compact = compactRows,
                    highlightLeader = entry.rank == 1,
                )
            }
        }

        ShareCardMeloFooter(theme = theme, username = username, periodBadge = periodLabel)
    }
}

@Composable
private fun RankingCardLandscape(
    tab: RankingTab,
    eyebrow: String,
    periodTotals: String?,
    entries: List<RankingEntry>,
    sort: RankingSort,
    theme: ShareCardTheme,
    artworks: Map<String, ImageBitmap>,
    username: String?,
) {
    val leader = entries.first()
    val maxMetric = entryMetricValue(leader, sort).coerceAtLeast(1L)
    val rest = entries.drop(1)

    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        // Left column: #1 hero artwork + footer
        Column(
            modifier = Modifier.width(214.dp).fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ShareCardArtworkTile(
                    bitmap = leader.artworkUrl?.let { artworks[it] },
                    title = leader.title,
                    theme = theme,
                    size = 168.dp,
                    shape = if (tab == RankingTab.ARTISTS) CircleShape else RoundedCornerShape(18.dp),
                    showGlow = true,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(theme.accent)
                                .padding(horizontal = 9.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.share_ranking_number_one),
                            style = MeloType.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = theme.onAccent,
                        )
                    }
                    RankingDeltaBadge(delta = leader.delta, theme = theme)
                }
                Text(
                    text = leader.title,
                    style = MeloType.titleMedium.copy(fontSize = 17.sp),
                    fontWeight = FontWeight.Black,
                    color = theme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = formatRankingMetric(leader, sort),
                    style = MeloType.labelMedium.tabular().copy(fontSize = 12.sp),
                    fontWeight = FontWeight.Bold,
                    color = theme.accent,
                )
            }
            ShareCardMeloFooter(theme = theme, username = username)
        }

        // Right column: Eyebrow + ranked list
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RankingEyebrowHeader(eyebrow = eyebrow, periodTotals = periodTotals, theme = theme)
                if (theme.isLight) {
                    ShareCardHairlineDivider(theme = theme)
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            ) {
                (if (rest.isNotEmpty()) rest else entries).forEach { entry ->
                    RankingRowItem(
                        tab = tab,
                        entry = entry,
                        maxMetric = maxMetric,
                        sort = sort,
                        theme = theme,
                        artwork = entry.artworkUrl?.let { artworks[it] },
                        compact = false,
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun RankingDeltaBadge(
    delta: RankDelta,
    theme: ShareCardTheme,
) {
    val label =
        when (delta) {
            is RankDelta.Up -> if (delta.positions > 0) "▲${delta.positions}" else null
            RankDelta.New -> stringResource(Res.string.share_ranking_delta_new)
            else -> null
        } ?: return

    Box(
        modifier =
            Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(theme.accent.copy(alpha = 0.18f))
                .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Text(
            text = label,
            style = MeloType.labelSmall.tabular().copy(fontSize = 9.sp),
            fontWeight = FontWeight.ExtraBold,
            color = theme.accent,
            maxLines = 1,
        )
    }
}

@Composable
private fun RankingRowItem(
    tab: RankingTab,
    entry: RankingEntry,
    maxMetric: Long,
    sort: RankingSort,
    theme: ShareCardTheme,
    artwork: ImageBitmap?,
    compact: Boolean,
    highlightLeader: Boolean = false,
) {
    val ratio = (entryMetricValue(entry, sort).toFloat() / maxMetric.toFloat()).coerceIn(0.08f, 1f)
    val tileSize = if (compact) 35.dp else 42.dp

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = entry.rank.toString(),
            style = MeloType.labelMedium.tabular().copy(fontSize = if (compact) 12.sp else 13.sp),
            fontWeight = FontWeight.ExtraBold,
            color = if (highlightLeader) theme.accent else theme.onSurfaceSecondary,
            modifier = Modifier.width(16.dp),
            textAlign = TextAlign.Center,
        )
        ShareCardArtworkTile(
            bitmap = artwork,
            title = entry.title,
            theme = theme,
            size = tileSize,
            shape = rankingCategoryShape(tab),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = entry.title,
                        style = MeloType.labelMedium.copy(fontSize = if (compact) 12.sp else 13.sp),
                        fontWeight = if (highlightLeader) FontWeight.Bold else FontWeight.SemiBold,
                        color = theme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    RankingDeltaBadge(delta = entry.delta, theme = theme)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatRankingMetric(entry, sort),
                    style = MeloType.labelSmall.tabular().copy(fontSize = 11.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = if (highlightLeader) theme.accent else theme.onSurfaceSecondary,
                    maxLines = 1,
                )
            }
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(theme.barTrack),
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth(ratio)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors =
                                        if (highlightLeader) {
                                            listOf(theme.accent.copy(alpha = 0.78f), theme.accent)
                                        } else {
                                            listOf(theme.accent.copy(alpha = 0.56f), theme.accent.copy(alpha = 0.84f))
                                        },
                                ),
                            ),
                )
            }
        }
    }
}

private fun entryMetricValue(
    entry: RankingEntry,
    sort: RankingSort,
): Long =
    when (sort) {
        RankingSort.MINUTES -> entry.totalMs
        RankingSort.PLAYS -> entry.playCount.toLong()
    }

@Composable
private fun formatRankingMetric(
    entry: RankingEntry,
    sort: RankingSort,
): String =
    when (sort) {
        RankingSort.MINUTES -> formatShareHours(entry.totalMs)
        RankingSort.PLAYS -> stringResource(Res.string.share_card_plays_short, formatGroupedInt(entry.playCount))
    }

@Composable
private fun rankingCategoryPlural(tab: RankingTab): String =
    when (tab) {
        RankingTab.SONGS -> stringResource(Res.string.share_ranking_cat_songs)
        RankingTab.ALBUMS -> stringResource(Res.string.share_ranking_cat_albums)
        RankingTab.ARTISTS -> stringResource(Res.string.share_ranking_cat_artists)
        RankingTab.PLAYLISTS -> stringResource(Res.string.share_ranking_cat_playlists)
    }
