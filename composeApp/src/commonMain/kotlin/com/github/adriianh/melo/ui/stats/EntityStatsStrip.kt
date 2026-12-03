@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "MagicNumber",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.stats

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.RankingEntry
import com.github.adriianh.core.domain.model.RankingSort
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.currentStatsDate
import com.github.adriianh.core.domain.usecase.settings.GetSettingsUseCase
import com.github.adriianh.core.domain.usecase.stats.GetRankingUseCase
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.stats_strip_plays_and_time
import com.github.adriianh.melo.resources.stats_strip_rank_albums
import com.github.adriianh.melo.resources.stats_strip_rank_artists
import com.github.adriianh.melo.resources.stats_strip_rank_playlists
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import kotlinx.coroutines.flow.first
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@Composable
internal fun EntityStatsStrip(
    tab: RankingTab,
    entityId: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (entityId.isBlank()) return
    val getRankingUseCase: GetRankingUseCase = koinInject()
    val getSettingsUseCase: GetSettingsUseCase = koinInject()
    var matchedEntry by remember(tab, entityId) { mutableStateOf<RankingEntry?>(null) }

    LaunchedEffect(tab, entityId) {
        val settings = runCatching { getSettingsUseCase().first() }.getOrNull()
        val currentYear = currentStatsDate().year
        val period =
            settings?.statsDefaultPeriod?.toStatsPeriod(currentYear)
                ?: StatsPeriod.Year(currentYear)
        val sort = settings?.rankingsDefaultSort ?: RankingSort.MINUTES
        val page =
            runCatching {
                getRankingUseCase(
                    tab = tab,
                    period = period,
                    sort = sort,
                )
            }.getOrNull()
        matchedEntry =
            page?.entries?.firstOrNull { entry ->
                entry.entityId.equals(entityId, ignoreCase = true) && entry.playCount > 0
            }
    }

    val entry = matchedEntry
    AnimatedVisibility(
        visible = entry != null,
        enter = fadeIn() + expandVertically(),
    ) {
        if (entry != null) {
            val playsText = formatGroupedInt(entry.playCount)
            val durationText = formatDurationForUnit(entry.totalMs, StatsTimeUnit.AUTO)
            val summaryText = stringResource(Res.string.stats_strip_plays_and_time, playsText, durationText)
            val rankBadgeText =
                when (tab) {
                    RankingTab.ARTISTS -> stringResource(Res.string.stats_strip_rank_artists, entry.rank)
                    RankingTab.ALBUMS -> stringResource(Res.string.stats_strip_rank_albums, entry.rank)
                    RankingTab.PLAYLISTS -> stringResource(Res.string.stats_strip_rank_playlists, entry.rank)
                    RankingTab.SONGS -> null
                }

            Surface(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = statsCardContainerColor(),
                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
                onClick = onClick,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        text = summaryText,
                        style = MeloType.body,
                        fontWeight = FontWeight.Medium,
                        color = MeloColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (rankBadgeText != null) {
                        Surface(
                            shape = CircleShape,
                            color = accentColor.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = rankBadgeText,
                                style = MeloType.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = accentColor,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MeloColors.textMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
