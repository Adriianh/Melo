@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "MagicNumber",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.stats.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.SongStatsDetail
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.stats_detail_action_play
import com.github.adriianh.melo.resources.stats_detail_action_view_artist
import com.github.adriianh.melo.resources.stats_detail_by_month
import com.github.adriianh.melo.resources.stats_detail_first_time
import com.github.adriianh.melo.resources.stats_detail_last_time
import com.github.adriianh.melo.resources.stats_detail_plays
import com.github.adriianh.melo.resources.stats_detail_record_day
import com.github.adriianh.melo.resources.stats_detail_record_day_plays
import com.github.adriianh.melo.resources.stats_detail_total_time
import com.github.adriianh.melo.ui.stats.StatsTimeUnit
import com.github.adriianh.melo.ui.stats.formatDurationForUnit
import com.github.adriianh.melo.ui.stats.formatGroupedInt
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SongStatsDetailContent(
    detail: SongStatsDetail,
    isDesktop: Boolean,
    reduceMotion: Boolean,
    accent: Color,
    onPlayTrack: ((Track) -> Unit)? = null,
    onOpenArtist: ((String) -> Unit)? = null,
) {
    val firstPlayedText = formatEpochDateShort(detail.firstPlayedUtc)
    val lastPlayedText = formatEpochDateShort(detail.lastPlayedUtc)
    val recordDayText =
        detail.recordDay?.let { rec ->
            stringResource(
                Res.string.stats_detail_record_day_plays,
                formatIsoDateShort(rec.localDateIso),
                rec.playCount,
            )
        } ?: "—"

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                    subtitle = "${stringResource(Res.string.stats_detail_last_time)}: $lastPlayedText",
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                DetailKpiTile(
                    label = stringResource(Res.string.stats_detail_record_day),
                    value = recordDayText,
                    subtitle = "",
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
                    subtitle = "${stringResource(Res.string.stats_detail_last_time)}: $lastPlayedText",
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                DetailKpiTile(
                    label = stringResource(Res.string.stats_detail_record_day),
                    value = recordDayText,
                    subtitle = "",
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }

        DetailMonthlyBarCard(
            title = stringResource(Res.string.stats_detail_by_month),
            period = detail.period,
            timeByMonth = detail.timeByMonth,
            accent = accent,
            reduceMotion = reduceMotion,
        )

        HowYouListenCard(
            completionRate = detail.completionRate,
            sources = detail.sources,
            peakHour = detail.peakHour,
            accent = accent,
        )

        if (onPlayTrack != null || (onOpenArtist != null && detail.artistName.isNotBlank())) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (onPlayTrack != null) {
                    Button(
                        onClick = {
                            onPlayTrack(
                                Track(
                                    id = detail.trackId,
                                    title = detail.title,
                                    artist = detail.artistName,
                                    album = detail.albumTitle,
                                    durationMs = 0L,
                                    genres = emptyList(),
                                    artworkUrl = detail.artworkUrl,
                                    sourceId = detail.trackId,
                                ),
                            )
                        },
                        shape = CircleShape,
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(Res.string.stats_detail_action_play),
                            style = MeloType.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                if (onOpenArtist != null && detail.artistName.isNotBlank()) {
                    OutlinedButton(
                        onClick = { onOpenArtist(detail.artistName) },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MeloColors.glassBorder),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.stats_detail_action_view_artist),
                            style = MeloType.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MeloColors.textPrimary,
                        )
                    }
                }
            }
        }
    }
}
