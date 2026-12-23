@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.share.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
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
import com.github.adriianh.melo.resources.share_card_song_completion_chip
import com.github.adriianh.melo.resources.share_card_song_eyebrow
import com.github.adriianh.melo.resources.share_card_song_times_unit
import com.github.adriianh.melo.ui.share.ShareCardTheme
import com.github.adriianh.melo.ui.share.formatShareHours
import com.github.adriianh.melo.ui.share.sharePeriodDisplayLabel
import com.github.adriianh.melo.ui.stats.formatGroupedInt
import com.github.adriianh.melo.ui.wrapped.formatPercentSpaced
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
    linkBadge: ShareCardLinkBadge? = null,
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
                linkBadge = linkBadge,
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
                linkBadge = linkBadge,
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
                linkBadge = linkBadge,
            )
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
    linkBadge: ShareCardLinkBadge?,
) {
    val showPlays = ShareEntityField.PLAYS in fields
    val showHours = ShareEntityField.HOURS in fields
    val showRank = ShareEntityField.RANK_POSITION in fields && rank != null
    val showMonthly = ShareEntityField.MONTHLY_CHART in fields && detail.timeByMonth.any { it.totalMs > 0L }
    val sincePill = resolveSinceDateLabel(detail.firstPlayedUtc, fields, useUtcDates)
    val completionPill = resolveSongCompletionLabel(detail, fields)
    val subtitle = resolveSongSubtitle(detail)

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 22.dp),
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
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ShareCardArtworkTile(
                bitmap = artwork,
                title = detail.title,
                theme = theme,
                size = 164.dp,
                shape = RoundedCornerShape(18.dp),
                showGlow = true,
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
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MeloType.body.copy(fontSize = 12.5.sp),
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
                    barHeight = 36.dp,
                )
            }

            if (showRank || sincePill != null || completionPill != null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (showRank) {
                        EntityRankPill(tab = RankingTab.SONGS, rank = rank, theme = theme)
                    }
                    if (completionPill != null) {
                        EntityMutedPill(
                            text = completionPill,
                            theme = theme,
                            icon = Icons.Default.CheckCircle,
                        )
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
                centered = true,
            )
        }

        ShareCardMeloFooter(
            theme = theme,
            username = username,
            periodBadge = sharePeriodDisplayLabel(period),
            linkBadge = linkBadge,
            qrSize = 58.dp,
        )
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
    linkBadge: ShareCardLinkBadge?,
) {
    val showPlays = ShareEntityField.PLAYS in fields
    val showHours = ShareEntityField.HOURS in fields
    val showRank = ShareEntityField.RANK_POSITION in fields && rank != null
    val showMonthly = ShareEntityField.MONTHLY_CHART in fields && detail.timeByMonth.any { it.totalMs > 0L }
    val completionPill = resolveSongCompletionLabel(detail, fields)
    val subtitle = resolveSongSubtitle(detail)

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
                size = 90.dp,
                shape = RoundedCornerShape(14.dp),
                showGlow = true,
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
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MeloType.body.copy(fontSize = 12.sp),
                        color = theme.onSurfaceSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SongHeroMetric(
                playCount = detail.playCount,
                totalMs = detail.totalMs,
                showPlays = showPlays,
                showHours = showHours,
                completionSuffix = completionPill,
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
            linkBadge = linkBadge,
            qrSize = 50.dp,
            trailing =
                if (showRank) {
                    { EntityRankPill(tab = RankingTab.SONGS, rank = rank, theme = theme) }
                } else {
                    null
                },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
    linkBadge: ShareCardLinkBadge?,
) {
    val showPlays = ShareEntityField.PLAYS in fields
    val showHours = ShareEntityField.HOURS in fields
    val showRank = ShareEntityField.RANK_POSITION in fields && rank != null
    val showMonthly = ShareEntityField.MONTHLY_CHART in fields && detail.timeByMonth.any { it.totalMs > 0L }
    val sincePill = resolveSinceDateLabel(detail.firstPlayedUtc, fields, useUtcDates)
    val completionPill = resolveSongCompletionLabel(detail, fields)
    val subtitle = resolveSongSubtitle(detail)

    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(26.dp),
    ) {
        Column(
            modifier = Modifier.width(218.dp).fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            ShareCardArtworkTile(
                bitmap = artwork,
                title = detail.title,
                theme = theme,
                size = 198.dp,
                shape = RoundedCornerShape(18.dp),
                showGlow = true,
            )
            ShareCardMeloFooter(
                theme = theme,
                username = username,
                linkBadge = linkBadge,
                qrSize = 50.dp,
            )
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
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MeloType.body.copy(fontSize = 12.5.sp),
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

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (showRank) {
                    EntityRankPill(tab = RankingTab.SONGS, rank = rank, theme = theme)
                }
                if (completionPill != null) {
                    EntityMutedPill(
                        text = completionPill,
                        theme = theme,
                        icon = Icons.Default.CheckCircle,
                    )
                }
                if (sincePill != null) {
                    EntityMutedPill(text = sincePill, theme = theme)
                }
            }
        }
    }
}

private fun resolveSongSubtitle(detail: SongStatsDetail): String {
    val artist = detail.artistName.trim()
    val album = detail.albumTitle.trim()
    val showAlbum = album.isNotBlank() && !album.equals(detail.title.trim(), ignoreCase = true)
    return listOfNotNull(
        artist.takeIf { it.isNotBlank() },
        album.takeIf { showAlbum },
    ).joinToString(" · ")
}

@Composable
private fun resolveSongCompletionLabel(
    detail: SongStatsDetail,
    fields: Set<ShareEntityField>,
): String? =
    if (ShareEntityField.SONG_COMPLETION in fields && detail.completionRate > 0f) {
        stringResource(
            Res.string.share_card_song_completion_chip,
            formatPercentSpaced(detail.completionRate),
        )
    } else {
        null
    }

@Composable
private fun SongHeroMetric(
    playCount: Int,
    totalMs: Long,
    showPlays: Boolean,
    showHours: Boolean,
    theme: ShareCardTheme,
    centered: Boolean,
    completionSuffix: String? = null,
) {
    if (!showPlays && !showHours) {
        if (!completionSuffix.isNullOrBlank()) {
            EntityMutedPill(
                text = completionSuffix,
                theme = theme,
                icon = Icons.Default.CheckCircle,
            )
        }
        return
    }
    val alignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    val hoursText =
        if (showHours) {
            "${formatShareHours(totalMs)} ${stringResource(Res.string.share_card_hours_listened_suffix)}"
        } else {
            null
        }
    val detailLine = listOfNotNull(hoursText, completionSuffix).joinToString(" · ")

    Column(
        horizontalAlignment = alignment,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (showPlays) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = formatGroupedInt(playCount),
                    style = MeloType.titleLarge.tabular().copy(fontSize = 48.sp, lineHeight = 46.sp),
                    fontWeight = FontWeight.Black,
                    color = theme.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(Res.string.share_card_song_times_unit),
                    style = MeloType.body.copy(fontSize = 14.sp),
                    color = theme.onSurfaceSecondary,
                    modifier = Modifier.padding(bottom = 5.dp),
                )
            }
            if (detailLine.isNotBlank()) {
                Text(
                    text = detailLine,
                    style = MeloType.labelSmall.tabular().copy(fontSize = 11.5.sp),
                    color = theme.onSurfaceSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Text(
                text = formatShareHours(totalMs),
                style = MeloType.titleLarge.tabular().copy(fontSize = 46.sp, lineHeight = 44.sp),
                fontWeight = FontWeight.Black,
                color = theme.onSurface,
                maxLines = 1,
            )
            if (!completionSuffix.isNullOrBlank()) {
                Text(
                    text = completionSuffix,
                    style = MeloType.labelSmall.tabular().copy(fontSize = 11.5.sp),
                    color = theme.onSurfaceSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
