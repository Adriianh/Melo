@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "MagicNumber",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.stats.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.SongStatsDetail
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.stats_detail_by_month
import com.github.adriianh.melo.resources.stats_detail_first_time
import com.github.adriianh.melo.resources.stats_detail_moments_first_played
import com.github.adriianh.melo.resources.stats_detail_moments_record_day
import com.github.adriianh.melo.resources.stats_detail_playlist_last_played
import com.github.adriianh.melo.resources.stats_detail_plays
import com.github.adriianh.melo.resources.stats_detail_song_hourly
import com.github.adriianh.melo.resources.stats_detail_sources_song
import com.github.adriianh.melo.resources.stats_detail_total_time
import com.github.adriianh.melo.ui.stats.StatsTimeUnit
import com.github.adriianh.melo.ui.stats.formatDurationForUnit
import com.github.adriianh.melo.ui.stats.formatGroupedInt
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SongStatsDetailContent(
    detail: SongStatsDetail,
    isDesktop: Boolean,
    reduceMotion: Boolean,
    accent: Color,
) {
    val firstPlayedText = formatEpochDateLong(detail.firstPlayedUtc)
    val (lastDay, lastTime) = formatEpochLastPlayed(detail.lastPlayedUtc)
    val hasHourly = detail.hourlyDistribution.any { it.totalMs > 0L }
    val moments =
        buildList {
            if (detail.firstPlayedUtc != null) {
                add(firstPlayedText to stringResource(Res.string.stats_detail_moments_first_played))
            }
            detail.recordDay?.let { rec ->
                add(
                    formatIsoDateLong(rec.localDateIso) to
                        stringResource(Res.string.stats_detail_moments_record_day, rec.playCount),
                )
            }
        }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SongKpiGrid(
            detail = detail,
            isDesktop = isDesktop,
            accent = accent,
            firstPlayedText = firstPlayedText,
            lastDay = lastDay,
            lastTime = lastTime,
        )

        if (isDesktop) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1.15f),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    DetailMonthlyBarCard(
                        title = stringResource(Res.string.stats_detail_by_month),
                        period = detail.period,
                        timeByMonth = detail.timeByMonth,
                        accent = accent,
                        reduceMotion = reduceMotion,
                    )
                    if (hasHourly) {
                        DetailHourlyBarCard(
                            title = stringResource(Res.string.stats_detail_song_hourly),
                            hourly = detail.hourlyDistribution,
                            accent = accent,
                            reduceMotion = reduceMotion,
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(0.85f),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    PlaybackSourcesCard(
                        title = stringResource(Res.string.stats_detail_sources_song),
                        sources = detail.sources,
                        accent = accent,
                    )
                    CompletionRateCard(
                        completionRate = detail.completionRate,
                        accent = accent,
                    )
                    DetailMomentsCard(
                        moments = moments,
                        accent = accent,
                    )
                }
            }
        } else {
            DetailMonthlyBarCard(
                title = stringResource(Res.string.stats_detail_by_month),
                period = detail.period,
                timeByMonth = detail.timeByMonth,
                accent = accent,
                reduceMotion = reduceMotion,
            )
            if (hasHourly) {
                DetailHourlyBarCard(
                    title = stringResource(Res.string.stats_detail_song_hourly),
                    hourly = detail.hourlyDistribution,
                    accent = accent,
                    reduceMotion = reduceMotion,
                )
            }
            PlaybackSourcesCard(
                title = stringResource(Res.string.stats_detail_sources_song),
                sources = detail.sources,
                accent = accent,
            )
            CompletionRateCard(
                completionRate = detail.completionRate,
                accent = accent,
            )
            DetailMomentsCard(
                moments = moments,
                accent = accent,
            )
        }
    }
}

@Composable
private fun SongKpiGrid(
    detail: SongStatsDetail,
    isDesktop: Boolean,
    accent: Color,
    firstPlayedText: String,
    lastDay: String,
    lastTime: String,
) {
    if (isDesktop) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DetailKpiTile(
                label = stringResource(Res.string.stats_detail_plays),
                value = formatGroupedInt(detail.playCount),
                subtitle = "",
                accent = accent,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            DetailKpiTile(
                label = stringResource(Res.string.stats_detail_total_time),
                value = formatDurationForUnit(detail.totalMs, StatsTimeUnit.AUTO),
                subtitle = "",
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            DetailKpiTile(
                label = stringResource(Res.string.stats_detail_first_time),
                value = firstPlayedText,
                subtitle = "",
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            DetailKpiTile(
                label = stringResource(Res.string.stats_detail_playlist_last_played),
                value = lastDay,
                subtitle = lastTime,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DetailKpiTile(
                label = stringResource(Res.string.stats_detail_plays),
                value = formatGroupedInt(detail.playCount),
                subtitle = "",
                accent = accent,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            DetailKpiTile(
                label = stringResource(Res.string.stats_detail_total_time),
                value = formatDurationForUnit(detail.totalMs, StatsTimeUnit.AUTO),
                subtitle = "",
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DetailKpiTile(
                label = stringResource(Res.string.stats_detail_first_time),
                value = firstPlayedText,
                subtitle = "",
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            DetailKpiTile(
                label = stringResource(Res.string.stats_detail_playlist_last_played),
                value = lastDay,
                subtitle = lastTime,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}
