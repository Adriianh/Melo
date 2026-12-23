@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.share.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.CurrentStatsDate
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.ShareCardFormat
import com.github.adriianh.core.domain.model.ShareEntityField
import com.github.adriianh.core.domain.model.SongStatsDetail
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.share_card_hours_listened_suffix
import com.github.adriianh.melo.resources.share_card_song_eyebrow
import com.github.adriianh.melo.resources.share_card_song_times_unit
import com.github.adriianh.melo.ui.share.ShareCardArtworkTile
import com.github.adriianh.melo.ui.share.ShareCardMeloFooter
import com.github.adriianh.melo.ui.share.ShareCardTheme
import com.github.adriianh.melo.ui.share.formatShareHours
import com.github.adriianh.melo.ui.stats.formatGroupedInt
import com.github.adriianh.melo.ui.wrapped.tabular
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SongShareCard(
    detail: SongStatsDetail,
    period: StatsPeriod,
    currentDate: CurrentStatsDate,
    useUtcDates: Boolean,
    rank: Int?,
    fields: Set<ShareEntityField>,
    format: ShareCardFormat,
    theme: ShareCardTheme,
    artwork: ImageBitmap?,
    username: String?,
) {
    val eyebrow = stringResource(Res.string.share_card_song_eyebrow).uppercase()

    when (format) {
        ShareCardFormat.STORY_9_16 ->
            SongCardStory(
                detail = detail,
                eyebrow = eyebrow,
                period = period,
                currentDate = currentDate,
                useUtcDates = useUtcDates,
                rank = rank,
                fields = fields,
                theme = theme,
                artwork = artwork,
                username = username,
            )

        ShareCardFormat.SQUARE_1_1 ->
            SongCardSquare(
                detail = detail,
                eyebrow = eyebrow,
                period = period,
                currentDate = currentDate,
                rank = rank,
                fields = fields,
                theme = theme,
                artwork = artwork,
                username = username,
            )

        ShareCardFormat.LANDSCAPE_16_9 ->
            SongCardLandscape(
                detail = detail,
                eyebrow = eyebrow,
                period = period,
                currentDate = currentDate,
                useUtcDates = useUtcDates,
                rank = rank,
                fields = fields,
                theme = theme,
                artwork = artwork,
                username = username,
            )
    }
}

@Composable
private fun SongCardStory(
    detail: SongStatsDetail,
    eyebrow: String,
    period: StatsPeriod,
    currentDate: CurrentStatsDate,
    useUtcDates: Boolean,
    rank: Int?,
    fields: Set<ShareEntityField>,
    theme: ShareCardTheme,
    artwork: ImageBitmap?,
    username: String?,
) {
    val showPlays = ShareEntityField.PLAYS in fields
    val showHours = ShareEntityField.HOURS in fields
    val showRank = ShareEntityField.RANK_POSITION in fields && rank != null
    val showMonthly = ShareEntityField.MONTHLY_CHART in fields && detail.timeByMonth.any { it.totalMs > 0L }
    val sincePill = resolveSinceDateLabel(detail.firstPlayedUtc, fields, useUtcDates)

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = eyebrow,
            style = MeloType.labelSmall.copy(letterSpacing = 1.3.sp, fontSize = 10.sp),
            fontWeight = FontWeight.SemiBold,
            color = theme.onSurfaceSecondary,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ShareCardArtworkTile(
                bitmap = artwork,
                title = detail.title,
                theme = theme,
                size = 152.dp,
                shape = RoundedCornerShape(18.dp),
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = detail.title,
                    style = MeloType.titleLarge.copy(fontSize = 22.sp),
                    fontWeight = FontWeight.Black,
                    color = theme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                if (detail.artistName.isNotBlank()) {
                    Text(
                        text = detail.artistName,
                        style = MeloType.body.copy(fontSize = 13.sp),
                        color = theme.onSurfaceSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            SongHeroMetric(
                playCount = detail.playCount,
                totalMs = detail.totalMs,
                showPlays = showPlays,
                showHours = showHours,
                theme = theme,
                centered = true,
            )

            if (showMonthly) {
                EntityMonthlyMiniBars(
                    period = period,
                    timeByMonth = detail.timeByMonth,
                    currentDate = currentDate,
                    theme = theme,
                    showHeading = false,
                    showMonthLetters = false,
                    barHeight = 38.dp,
                )
            }

            if (showRank || sincePill != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (showRank) {
                        EntityRankPill(tab = RankingTab.SONGS, rank = rank, theme = theme)
                    }
                    if (sincePill != null) {
                        EntityMutedPill(text = sincePill, theme = theme)
                    }
                }
            }

            EntityPersonalLines(
                sinceEpochMs = detail.firstPlayedUtc,
                recordDay = detail.recordDay,
                peakHour = detail.peakHour,
                fields = fields,
                useUtcDates = useUtcDates,
                theme = theme,
                includeSinceLine = false,
            )
        }

        ShareCardMeloFooter(theme = theme, username = username)
    }
}

@Composable
private fun SongCardSquare(
    detail: SongStatsDetail,
    eyebrow: String,
    period: StatsPeriod,
    currentDate: CurrentStatsDate,
    rank: Int?,
    fields: Set<ShareEntityField>,
    theme: ShareCardTheme,
    artwork: ImageBitmap?,
    username: String?,
) {
    val showPlays = ShareEntityField.PLAYS in fields
    val showHours = ShareEntityField.HOURS in fields
    val showRank = ShareEntityField.RANK_POSITION in fields && rank != null
    val showMonthly = ShareEntityField.MONTHLY_CHART in fields && detail.timeByMonth.any { it.totalMs > 0L }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ShareCardArtworkTile(
                bitmap = artwork,
                title = detail.title,
                theme = theme,
                size = 82.dp,
                shape = RoundedCornerShape(14.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = eyebrow,
                    style = MeloType.labelSmall.copy(letterSpacing = 1.1.sp, fontSize = 9.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = theme.onSurfaceSecondary,
                    maxLines = 1,
                )
                Text(
                    text = detail.title,
                    style = MeloType.titleMedium.copy(fontSize = 18.sp),
                    fontWeight = FontWeight.Black,
                    color = theme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (detail.artistName.isNotBlank()) {
                    Text(
                        text = detail.artistName,
                        style = MeloType.body.copy(fontSize = 12.sp),
                        color = theme.onSurfaceSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SongHeroMetric(
                playCount = detail.playCount,
                totalMs = detail.totalMs,
                showPlays = showPlays,
                showHours = showHours,
                theme = theme,
                centered = false,
            )
            if (showMonthly) {
                EntityMonthlyMiniBars(
                    period = period,
                    timeByMonth = detail.timeByMonth,
                    currentDate = currentDate,
                    theme = theme,
                    showHeading = false,
                    showMonthLetters = false,
                    barHeight = 32.dp,
                )
            }
        }

        ShareCardMeloFooter(
            theme = theme,
            username = username,
            trailing =
                if (showRank) {
                    { EntityRankPill(tab = RankingTab.SONGS, rank = rank, theme = theme) }
                } else {
                    null
                },
        )
    }
}

@Composable
private fun SongCardLandscape(
    detail: SongStatsDetail,
    eyebrow: String,
    period: StatsPeriod,
    currentDate: CurrentStatsDate,
    useUtcDates: Boolean,
    rank: Int?,
    fields: Set<ShareEntityField>,
    theme: ShareCardTheme,
    artwork: ImageBitmap?,
    username: String?,
) {
    val showPlays = ShareEntityField.PLAYS in fields
    val showHours = ShareEntityField.HOURS in fields
    val showRank = ShareEntityField.RANK_POSITION in fields && rank != null
    val showMonthly = ShareEntityField.MONTHLY_CHART in fields && detail.timeByMonth.any { it.totalMs > 0L }
    val sincePill = resolveSinceDateLabel(detail.firstPlayedUtc, fields, useUtcDates)

    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        Column(
            modifier = Modifier.width(214.dp).fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            ShareCardArtworkTile(
                bitmap = artwork,
                title = detail.title,
                theme = theme,
                size = 196.dp,
                shape = RoundedCornerShape(18.dp),
            )
            ShareCardMeloFooter(theme = theme, username = username)
        }

        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = eyebrow,
                    style = MeloType.labelSmall.copy(letterSpacing = 1.3.sp, fontSize = 10.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = theme.onSurfaceSecondary,
                    maxLines = 1,
                )
                Text(
                    text = detail.title,
                    style = MeloType.titleLarge.copy(fontSize = 25.sp),
                    fontWeight = FontWeight.Black,
                    color = theme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (detail.artistName.isNotBlank()) {
                    Text(
                        text = detail.artistName,
                        style = MeloType.body.copy(fontSize = 13.sp),
                        color = theme.onSurfaceSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            SongHeroMetric(
                playCount = detail.playCount,
                totalMs = detail.totalMs,
                showPlays = showPlays,
                showHours = showHours,
                theme = theme,
                centered = false,
            )

            if (showMonthly) {
                EntityMonthlyMiniBars(
                    period = period,
                    timeByMonth = detail.timeByMonth,
                    currentDate = currentDate,
                    theme = theme,
                    showHeading = false,
                    showMonthLetters = false,
                    barHeight = 36.dp,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showRank) {
                    EntityRankPill(tab = RankingTab.SONGS, rank = rank, theme = theme)
                }
                if (sincePill != null) {
                    EntityMutedPill(text = sincePill, theme = theme)
                }
            }
        }
    }
}

@Composable
private fun SongHeroMetric(
    playCount: Int,
    totalMs: Long,
    showPlays: Boolean,
    showHours: Boolean,
    theme: ShareCardTheme,
    centered: Boolean,
) {
    if (!showPlays && !showHours) return
    val alignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    Column(
        horizontalAlignment = alignment,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (showPlays) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = formatGroupedInt(playCount),
                    style = MeloType.titleLarge.tabular().copy(fontSize = 48.sp, lineHeight = 50.sp),
                    fontWeight = FontWeight.Black,
                    color = theme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(Res.string.share_card_song_times_unit),
                    style = MeloType.body.copy(fontSize = 14.sp),
                    color = theme.onSurfaceSecondary,
                    modifier = Modifier.padding(bottom = 7.dp),
                )
            }
            if (showHours) {
                Text(
                    text =
                        "${formatShareHours(totalMs)} " +
                            stringResource(Res.string.share_card_hours_listened_suffix),
                    style = MeloType.labelSmall.tabular().copy(fontSize = 11.5.sp),
                    color = theme.onSurfaceSecondary,
                )
            }
        } else {
            Text(
                text = formatShareHours(totalMs),
                style = MeloType.titleLarge.tabular().copy(fontSize = 46.sp, lineHeight = 48.sp),
                fontWeight = FontWeight.Black,
                color = theme.onSurface,
                maxLines = 1,
            )
        }
    }
}
