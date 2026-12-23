@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.share.cards

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.AlbumStatsDetail
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.ShareCardFormat
import com.github.adriianh.core.domain.model.ShareEntityField
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.share_card_album_complete_badge
import com.github.adriianh.melo.resources.share_card_album_coverage_fraction
import com.github.adriianh.melo.resources.share_card_album_coverage_listened_only
import com.github.adriianh.melo.resources.share_card_album_coverage_short
import com.github.adriianh.melo.resources.share_card_album_eyebrow_period
import com.github.adriianh.melo.resources.share_card_album_eyebrow_year
import com.github.adriianh.melo.resources.share_card_album_top_tracks_heading
import com.github.adriianh.melo.resources.share_card_plays_unit
import com.github.adriianh.melo.ui.share.ShareCardTheme
import com.github.adriianh.melo.ui.share.formatShareHours
import com.github.adriianh.melo.ui.share.sharePeriodDisplayLabel
import com.github.adriianh.melo.ui.stats.formatGroupedInt
import com.github.adriianh.melo.ui.wrapped.tabular
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AlbumShareCard(
    detail: AlbumStatsDetail,
    period: StatsPeriod,
    useUtcDates: Boolean,
    rank: Int?,
    fields: Set<ShareEntityField>,
    format: ShareCardFormat,
    theme: ShareCardTheme,
    artwork: ImageBitmap?,
    username: String?,
    linkBadge: ShareCardLinkBadge? = null,
) {
    val eyebrow =
        if (period is StatsPeriod.Year) {
            stringResource(Res.string.share_card_album_eyebrow_year)
        } else {
            stringResource(Res.string.share_card_album_eyebrow_period, sharePeriodDisplayLabel(period))
        }.uppercase()

    when (format) {
        ShareCardFormat.STORY_9_16 ->
            AlbumCardStory(
                detail = detail,
                eyebrow = eyebrow,
                periodLabel = sharePeriodDisplayLabel(period),
                useUtcDates = useUtcDates,
                rank = rank,
                fields = fields,
                theme = theme,
                artwork = artwork,
                username = username,
                linkBadge = linkBadge,
            )

        ShareCardFormat.SQUARE_1_1 ->
            AlbumCardSquare(
                detail = detail,
                eyebrow = eyebrow,
                rank = rank,
                fields = fields,
                theme = theme,
                artwork = artwork,
                username = username,
                linkBadge = linkBadge,
            )

        ShareCardFormat.LANDSCAPE_16_9 ->
            AlbumCardLandscape(
                detail = detail,
                eyebrow = eyebrow,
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

@Composable
private fun AlbumCardStory(
    detail: AlbumStatsDetail,
    eyebrow: String,
    periodLabel: String,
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
    val showCoverage = ShareEntityField.ALBUM_COVERAGE in fields && detail.listenedTrackCount > 0
    val showTopTracks = ShareEntityField.TOP_TRACKS in fields && detail.topTracks.isNotEmpty()
    val showRank = ShareEntityField.RANK_POSITION in fields && rank != null

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = eyebrow,
                    style = MeloType.labelSmall.copy(letterSpacing = 1.3.sp, fontSize = 10.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = theme.onSurfaceSecondary,
                    maxLines = 1,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    ShareCardArtworkTile(
                        bitmap = artwork,
                        title = detail.title,
                        theme = theme,
                        size = 100.dp,
                        shape = RoundedCornerShape(16.dp),
                        showGlow = true,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = detail.title,
                            style = MeloType.titleLarge.copy(fontSize = 22.sp, lineHeight = 25.sp),
                            fontWeight = FontWeight.Black,
                            color = theme.onSurface,
                            maxLines = 2,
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
                }
            }

            if (showCoverage || showPlays || showHours) {
                AlbumCoverageSummaryCard(
                    detail = detail,
                    showCoverage = showCoverage,
                    showPlays = showPlays,
                    showHours = showHours,
                    compact = false,
                    theme = theme,
                )
            }

            if (theme.isLight && showTopTracks) {
                ShareCardHairlineDivider(theme = theme)
            }

            if (showTopTracks) {
                EntityTopTracksBlock(
                    heading = stringResource(Res.string.share_card_album_top_tracks_heading),
                    tracks = detail.topTracks,
                    maxItems = 3,
                    theme = theme,
                )
            }

            EntityPersonalLines(
                sinceEpochMs = detail.firstPlayedUtc,
                recordDay = detail.recordDay,
                peakHour = null,
                fields = fields,
                useUtcDates = useUtcDates,
                theme = theme,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (showRank) {
                EntityRankPill(tab = RankingTab.ALBUMS, rank = rank, theme = theme)
            }
            ShareCardMeloFooter(
                theme = theme,
                username = username,
                periodBadge = periodLabel,
                linkBadge = linkBadge,
                qrSize = 58.dp,
            )
        }
    }
}

@Composable
private fun AlbumCardSquare(
    detail: AlbumStatsDetail,
    eyebrow: String,
    rank: Int?,
    fields: Set<ShareEntityField>,
    theme: ShareCardTheme,
    artwork: ImageBitmap?,
    username: String?,
    linkBadge: ShareCardLinkBadge?,
) {
    val showPlays = ShareEntityField.PLAYS in fields
    val showHours = ShareEntityField.HOURS in fields
    val showCoverage = ShareEntityField.ALBUM_COVERAGE in fields && detail.listenedTrackCount > 0
    val showTopTracks = ShareEntityField.TOP_TRACKS in fields && detail.topTracks.isNotEmpty()
    val showRank = ShareEntityField.RANK_POSITION in fields && rank != null

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ShareCardArtworkTile(
                bitmap = artwork,
                title = detail.title,
                theme = theme,
                size = 100.dp,
                shape = RoundedCornerShape(16.dp),
                showGlow = true,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = eyebrow,
                    style = MeloType.labelSmall.copy(letterSpacing = 1.2.sp, fontSize = 9.5.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = theme.onSurfaceSecondary,
                    maxLines = 1,
                )
                Text(
                    text = detail.title,
                    style = MeloType.titleLarge.copy(fontSize = 21.sp, lineHeight = 24.sp),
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

        if (showCoverage || showPlays || showHours) {
            AlbumCoverageSummaryCard(
                detail = detail,
                showCoverage = showCoverage,
                showPlays = showPlays,
                showHours = showHours,
                compact = true,
                theme = theme,
            )
        } else if (showTopTracks) {
            EntityTopTracksBlock(
                heading = "",
                tracks = detail.topTracks,
                maxItems = 3,
                theme = theme,
                compact = true,
            )
        }

        ShareCardMeloFooter(
            theme = theme,
            username = username,
            linkBadge = linkBadge,
            qrSize = 50.dp,
            trailing =
                if (showRank) {
                    { EntityRankPill(tab = RankingTab.ALBUMS, rank = rank, theme = theme) }
                } else {
                    null
                },
        )
    }
}

@Composable
private fun AlbumCardLandscape(
    detail: AlbumStatsDetail,
    eyebrow: String,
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
    val showCoverage = ShareEntityField.ALBUM_COVERAGE in fields && detail.listenedTrackCount > 0
    val showTopTracks = ShareEntityField.TOP_TRACKS in fields && detail.topTracks.isNotEmpty()
    val showRank = ShareEntityField.RANK_POSITION in fields && rank != null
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
                size = 192.dp,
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
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = eyebrow,
                    style = MeloType.labelSmall.copy(letterSpacing = 1.3.sp, fontSize = 10.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = theme.onSurfaceSecondary,
                    maxLines = 1,
                )
                Text(
                    text = detail.title,
                    style = MeloType.titleLarge.copy(fontSize = 23.sp),
                    fontWeight = FontWeight.Black,
                    color = theme.onSurface,
                    maxLines = 1,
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

            if (showCoverage || showPlays || showHours) {
                AlbumCoverageSummaryCard(
                    detail = detail,
                    showCoverage = showCoverage,
                    showPlays = showPlays,
                    showHours = showHours,
                    compact = true,
                    theme = theme,
                )
            } else if (showTopTracks) {
                EntityTopTracksBlock(
                    heading = "",
                    tracks = detail.topTracks,
                    maxItems = 3,
                    theme = theme,
                    compact = true,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showRank) {
                    EntityRankPill(tab = RankingTab.ALBUMS, rank = rank, theme = theme)
                }
                if (sincePill != null) {
                    EntityMutedPill(text = sincePill, theme = theme)
                }
            }
        }
    }
}

@Composable
private fun AlbumCoverageSummaryCard(
    detail: AlbumStatsDetail,
    showCoverage: Boolean,
    showPlays: Boolean,
    showHours: Boolean,
    compact: Boolean,
    theme: ShareCardTheme,
) {
    val totalTracks = detail.totalAlbumTracks?.takeIf { it > 0 }
    val isAlbumComplete = showCoverage && totalTracks != null && detail.listenedTrackCount >= totalTracks
    val secondaryLine = buildAlbumSecondaryLine(detail, showPlays, showHours)

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(theme.cardSurface)
                .border(1.dp, theme.border, RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = if (compact) 14.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (showCoverage && totalTracks != null) {
            AlbumProgressRing(
                listened = detail.listenedTrackCount,
                total = totalTracks,
                theme = theme,
                size = if (compact) 54.dp else 62.dp,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (showCoverage) {
                Text(
                    text = albumCoverageHeadline(detail.listenedTrackCount, totalTracks, compact),
                    style = MeloType.titleSmall.tabular().copy(fontSize = if (compact) 13.sp else 14.sp),
                    fontWeight = FontWeight.Bold,
                    color = theme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (secondaryLine.isNotBlank()) {
                Text(
                    text = secondaryLine,
                    style =
                        MeloType.body.tabular().copy(
                            fontSize = if (showCoverage) 11.5.sp else 16.sp,
                        ),
                    fontWeight = if (showCoverage) FontWeight.Normal else FontWeight.Bold,
                    color = if (showCoverage) theme.onSurfaceSecondary else theme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isAlbumComplete) {
                AlbumCompleteBadge(theme = theme)
            }
        }
    }
}

@Composable
private fun buildAlbumSecondaryLine(
    detail: AlbumStatsDetail,
    showPlays: Boolean,
    showHours: Boolean,
): String {
    val playsPart =
        if (showPlays) {
            "${formatGroupedInt(detail.playCount)} ${stringResource(Res.string.share_card_plays_unit)}"
        } else {
            null
        }
    val hoursPart = if (showHours) formatShareHours(detail.totalMs) else null
    return listOfNotNull(playsPart, hoursPart).joinToString(" · ")
}

@Composable
private fun AlbumCompleteBadge(theme: ShareCardTheme) {
    Row(
        modifier =
            Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(theme.accent.copy(alpha = 0.16f))
                .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = null,
            tint = theme.accent,
            modifier = Modifier.size(11.dp),
        )
        Text(
            text = stringResource(Res.string.share_card_album_complete_badge),
            style = MeloType.labelSmall.copy(fontSize = 9.5.sp),
            fontWeight = FontWeight.Bold,
            color = theme.accent,
            maxLines = 1,
        )
    }
}

@Composable
private fun albumCoverageHeadline(
    listenedCount: Int,
    totalTracks: Int?,
    compact: Boolean,
): String =
    when {
        totalTracks != null && compact ->
            stringResource(Res.string.share_card_album_coverage_short, listenedCount, totalTracks)

        totalTracks != null ->
            stringResource(Res.string.share_card_album_coverage_fraction, listenedCount, totalTracks)

        else ->
            stringResource(Res.string.share_card_album_coverage_listened_only, listenedCount)
    }

@Composable
private fun AlbumProgressRing(
    listened: Int,
    total: Int,
    theme: ShareCardTheme,
    size: Dp,
) {
    val progress = (listened.toFloat() / total.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    Box(
        modifier = Modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 6.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = theme.barTrack,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            drawArc(
                color = theme.accent,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }
        Text(
            text = "$listened/$total",
            style = MeloType.labelMedium.tabular().copy(fontSize = 13.sp),
            fontWeight = FontWeight.ExtraBold,
            color = theme.onSurface,
            maxLines = 1,
        )
    }
}
