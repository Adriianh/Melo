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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.ArtistStatsDetail
import com.github.adriianh.core.domain.model.CurrentStatsDate
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.ShareCardFormat
import com.github.adriianh.core.domain.model.ShareEntityField
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.share_card_artist_distinct_tracks
import com.github.adriianh.melo.resources.share_card_artist_eyebrow_period
import com.github.adriianh.melo.resources.share_card_artist_eyebrow_year
import com.github.adriianh.melo.resources.share_card_artist_share_of_total
import com.github.adriianh.melo.resources.share_card_hours_listened_suffix
import com.github.adriianh.melo.resources.share_card_plays_unit
import com.github.adriianh.melo.resources.share_card_streak_chip
import com.github.adriianh.melo.resources.share_card_top_tracks_heading
import com.github.adriianh.melo.ui.share.ShareCardTheme
import com.github.adriianh.melo.ui.share.formatShareHours
import com.github.adriianh.melo.ui.share.sharePeriodDisplayLabel
import com.github.adriianh.melo.ui.stats.formatGroupedInt
import com.github.adriianh.melo.ui.wrapped.formatPercentSpaced
import com.github.adriianh.melo.ui.wrapped.tabular
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ArtistShareCard(
    detail: ArtistStatsDetail,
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
    val eyebrow =
        if (period is StatsPeriod.Year) {
            stringResource(Res.string.share_card_artist_eyebrow_year)
        } else {
            stringResource(Res.string.share_card_artist_eyebrow_period, sharePeriodDisplayLabel(period))
        }.uppercase()

    when (format) {
        ShareCardFormat.STORY_9_16 ->
            ArtistCardStory(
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
            ArtistCardSquare(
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

        ShareCardFormat.LANDSCAPE_16_9 ->
            ArtistCardLandscape(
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

@Composable
private fun ArtistCardStory(
    detail: ArtistStatsDetail,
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
    val showTopTracks = ShareEntityField.TOP_TRACKS in fields && detail.topTracks.isNotEmpty()
    val showMonthly = ShareEntityField.MONTHLY_CHART in fields && detail.timeByMonth.any { it.totalMs > 0L }
    val hasPersonalDetails = hasArtistPersonalDetails(detail, fields)
    val isMinimal = !showTopTracks && !showMonthly && !hasPersonalDetails

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 22.dp),
    ) {
        ArtistStoryHeader(
            eyebrow = eyebrow,
            artistName = detail.artistName,
            artwork = artwork,
            theme = theme,
        )

        Spacer(modifier = Modifier.height(if (isMinimal) 20.dp else 14.dp))

        ArtistStoryBody(
            detail = detail,
            period = period,
            currentDate = currentDate,
            useUtcDates = useUtcDates,
            rank = rank,
            fields = fields,
            showTopTracks = showTopTracks,
            showMonthly = showMonthly,
            hasPersonalDetails = hasPersonalDetails,
            isMinimal = isMinimal,
            theme = theme,
            modifier = Modifier.weight(1f),
        )

        Spacer(modifier = Modifier.height(12.dp))

        ShareCardMeloFooter(
            theme = theme,
            username = username,
            periodBadge = sharePeriodDisplayLabel(period),
            linkBadge = linkBadge,
            qrSize = 58.dp,
        )
    }
}

private fun hasArtistPersonalDetails(
    detail: ArtistStatsDetail,
    fields: Set<ShareEntityField>,
): Boolean =
    (ShareEntityField.RECORD_DAY in fields && detail.recordDay != null) ||
        (ShareEntityField.PEAK_HOUR in fields && detail.peakHour != null) ||
        (ShareEntityField.EXACT_DATE in fields && detail.discoveryDateUtc != null) ||
        (ShareEntityField.ARTIST_STREAK in fields && detail.longestStreak.days >= 2)

@Composable
private fun ArtistStoryHeader(
    eyebrow: String,
    artistName: String,
    artwork: ImageBitmap?,
    theme: ShareCardTheme,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = eyebrow,
                style = MeloType.labelSmall.copy(letterSpacing = 1.3.sp, fontSize = 10.sp),
                fontWeight = FontWeight.SemiBold,
                color = theme.onSurfaceSecondary,
                maxLines = 1,
            )
            Text(
                text = artistName,
                style = MeloType.titleLarge.copy(fontSize = 24.sp, lineHeight = 27.sp),
                fontWeight = FontWeight.Black,
                color = theme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        ShareCardArtworkTile(
            bitmap = artwork,
            title = artistName,
            theme = theme,
            size = 74.dp,
            shape = CircleShape,
            showGlow = true,
        )
    }
}

@Composable
private fun ArtistStoryBody(
    detail: ArtistStatsDetail,
    period: StatsPeriod,
    currentDate: CurrentStatsDate,
    useUtcDates: Boolean,
    rank: Int?,
    fields: Set<ShareEntityField>,
    showTopTracks: Boolean,
    showMonthly: Boolean,
    hasPersonalDetails: Boolean,
    isMinimal: Boolean,
    theme: ShareCardTheme,
    modifier: Modifier = Modifier,
) {
    val showPlays = ShareEntityField.PLAYS in fields
    val showHours = ShareEntityField.HOURS in fields
    val showRank = ShareEntityField.RANK_POSITION in fields && rank != null
    val contextCaption = buildArtistContextCaption(detail)
    val hasBreakdown = showTopTracks || showMonthly || hasPersonalDetails

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = if (isMinimal) Arrangement.Center else Arrangement.Top,
    ) {
        ArtistHeroMetrics(
            playCount = detail.playCount,
            totalMs = detail.totalMs,
            showPlays = showPlays,
            showHours = showHours,
            contextCaption = contextCaption.takeIf { showPlays || showHours },
            theme = theme,
            oversized = isMinimal,
        )
        if (showRank) {
            Spacer(modifier = Modifier.height(10.dp))
            EntityRankPill(tab = RankingTab.ARTISTS, rank = rank, theme = theme)
        }
        if (hasBreakdown) {
            ArtistStoryBreakdown(
                detail = detail,
                period = period,
                currentDate = currentDate,
                useUtcDates = useUtcDates,
                fields = fields,
                showTopTracks = showTopTracks,
                showMonthly = showMonthly,
                hasPersonalDetails = hasPersonalDetails,
                theme = theme,
            )
        }
    }
}

@Composable
private fun ArtistStoryBreakdown(
    detail: ArtistStatsDetail,
    period: StatsPeriod,
    currentDate: CurrentStatsDate,
    useUtcDates: Boolean,
    fields: Set<ShareEntityField>,
    showTopTracks: Boolean,
    showMonthly: Boolean,
    hasPersonalDetails: Boolean,
    theme: ShareCardTheme,
) {
    Spacer(modifier = Modifier.height(if (hasPersonalDetails) 18.dp else 22.dp))
    if (theme.isLight && (showTopTracks || showMonthly)) {
        ShareCardHairlineDivider(theme = theme)
        Spacer(modifier = Modifier.height(14.dp))
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (hasPersonalDetails) 12.dp else 16.dp),
    ) {
        if (showTopTracks) {
            EntityTopTracksBlock(
                heading = stringResource(Res.string.share_card_top_tracks_heading),
                tracks = detail.topTracks,
                maxItems = 3,
                theme = theme,
                compact = hasPersonalDetails,
            )
        }
        if (showMonthly) {
            EntityMonthlyMiniBars(
                period = period,
                timeByMonth = detail.timeByMonth,
                currentDate = currentDate,
                theme = theme,
                barHeight = if (hasPersonalDetails) 30.dp else 40.dp,
            )
        }
        EntityPersonalLines(
            sinceEpochMs = detail.discoveryDateUtc,
            recordDay = detail.recordDay,
            peakHour = detail.peakHour,
            streak = detail.longestStreak,
            fields = fields,
            useUtcDates = useUtcDates,
            theme = theme,
        )
    }
}

@Composable
private fun buildArtistContextCaption(detail: ArtistStatsDetail): String? {
    val parts =
        buildList {
            if (detail.distinctTracksPlayed > 0) {
                add(stringResource(Res.string.share_card_artist_distinct_tracks, detail.distinctTracksPlayed))
            }
            if (detail.shareOfTotalTime >= 0.01f) {
                add(
                    stringResource(
                        Res.string.share_card_artist_share_of_total,
                        formatPercentSpaced(detail.shareOfTotalTime),
                    ),
                )
            }
        }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

@Composable
private fun ArtistCardSquare(
    detail: ArtistStatsDetail,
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
    val showTopTracks = ShareEntityField.TOP_TRACKS in fields && detail.topTracks.isNotEmpty()
    val showMonthly = ShareEntityField.MONTHLY_CHART in fields && detail.timeByMonth.any { it.totalMs > 0L }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = eyebrow,
                    style = MeloType.labelSmall.copy(letterSpacing = 1.2.sp, fontSize = 9.5.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = theme.onSurfaceSecondary,
                    maxLines = 1,
                )
                Text(
                    text = detail.artistName,
                    style = MeloType.titleLarge.copy(fontSize = 21.sp),
                    fontWeight = FontWeight.Black,
                    color = theme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            ShareCardArtworkTile(
                bitmap = artwork,
                title = detail.artistName,
                theme = theme,
                size = 62.dp,
                shape = CircleShape,
                showGlow = true,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ArtistInlineHero(
                playCount = detail.playCount,
                totalMs = detail.totalMs,
                showPlays = showPlays,
                showHours = showHours,
                theme = theme,
            )
            if (showTopTracks) {
                EntityTopTracksBlock(
                    heading = "",
                    tracks = detail.topTracks,
                    maxItems = 3,
                    theme = theme,
                    compact = true,
                )
            }
            if (showMonthly && !showTopTracks) {
                EntityMonthlyMiniBars(
                    period = period,
                    timeByMonth = detail.timeByMonth,
                    currentDate = currentDate,
                    theme = theme,
                    showHeading = false,
                    barHeight = 36.dp,
                )
            } else if (!showTopTracks) {
                EntityPersonalLines(
                    sinceEpochMs = detail.discoveryDateUtc,
                    recordDay = detail.recordDay,
                    peakHour = detail.peakHour,
                    streak = detail.longestStreak,
                    fields = fields,
                    useUtcDates = useUtcDates,
                    theme = theme,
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
                    { EntityRankPill(tab = RankingTab.ARTISTS, rank = rank, theme = theme) }
                } else {
                    null
                },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArtistCardLandscape(
    detail: ArtistStatsDetail,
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
    val showTopTracks = ShareEntityField.TOP_TRACKS in fields && detail.topTracks.isNotEmpty()
    val showMonthly = ShareEntityField.MONTHLY_CHART in fields && detail.timeByMonth.any { it.totalMs > 0L }
    val sincePill = resolveSinceDateLabel(detail.discoveryDateUtc, fields, useUtcDates)
    val streakLabel =
        if (ShareEntityField.ARTIST_STREAK in fields && detail.longestStreak.days >= 2) {
            stringResource(Res.string.share_card_streak_chip, detail.longestStreak.days)
        } else {
            null
        }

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
                title = detail.artistName,
                theme = theme,
                size = 184.dp,
                shape = CircleShape,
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
                    text = detail.artistName,
                    style = MeloType.titleLarge.copy(fontSize = 24.sp),
                    fontWeight = FontWeight.Black,
                    color = theme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            ArtistInlineHero(
                playCount = detail.playCount,
                totalMs = detail.totalMs,
                showPlays = showPlays,
                showHours = showHours,
                theme = theme,
            )

            when {
                showTopTracks ->
                    EntityTopTracksBlock(
                        heading = "",
                        tracks = detail.topTracks,
                        maxItems = 3,
                        theme = theme,
                        compact = true,
                    )

                showMonthly ->
                    EntityMonthlyMiniBars(
                        period = period,
                        timeByMonth = detail.timeByMonth,
                        currentDate = currentDate,
                        theme = theme,
                        showHeading = false,
                        barHeight = 36.dp,
                    )

                else -> Spacer(modifier = Modifier.height(4.dp))
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (showRank) {
                    EntityRankPill(tab = RankingTab.ARTISTS, rank = rank, theme = theme)
                }
                if (sincePill != null) {
                    EntityMutedPill(text = sincePill, theme = theme)
                }
                if (streakLabel != null) {
                    EntityMutedPill(
                        text = streakLabel,
                        theme = theme,
                        icon = Icons.Default.LocalFireDepartment,
                    )
                }
            }
        }
    }
}

@Composable
private fun ArtistHeroMetrics(
    playCount: Int,
    totalMs: Long,
    showPlays: Boolean,
    showHours: Boolean,
    contextCaption: String?,
    theme: ShareCardTheme,
    oversized: Boolean,
) {
    Column {
        if (showPlays) {
            Text(
                text = formatGroupedInt(playCount),
                style =
                    MeloType.titleLarge.tabular().copy(
                        fontSize = if (oversized) 58.sp else 48.sp,
                        lineHeight = if (oversized) 56.sp else 46.sp,
                    ),
                fontWeight = FontWeight.Black,
                color = theme.onSurface,
                maxLines = 1,
            )
            Text(
                text = stringResource(Res.string.share_card_plays_unit),
                style = MeloType.body.copy(fontSize = if (oversized) 14.sp else 12.5.sp),
                color = theme.onSurfaceSecondary,
                modifier = Modifier.padding(top = 1.dp),
            )
        }
        if (showHours) {
            if (showPlays) {
                Spacer(modifier = Modifier.height(if (oversized) 14.dp else 11.dp))
                Text(
                    text =
                        buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = theme.onSurface)) {
                                append(formatShareHours(totalMs))
                            }
                            append(" ")
                            withStyle(SpanStyle(color = theme.onSurfaceSecondary)) {
                                append(stringResource(Res.string.share_card_hours_listened_suffix))
                            }
                        },
                    style = MeloType.body.tabular().copy(fontSize = 14.sp),
                )
            } else {
                Text(
                    text = formatShareHours(totalMs),
                    style =
                        MeloType.titleLarge.tabular().copy(
                            fontSize = if (oversized) 56.sp else 46.sp,
                            lineHeight = if (oversized) 54.sp else 44.sp,
                        ),
                    fontWeight = FontWeight.Black,
                    color = theme.onSurface,
                )
                Text(
                    text = stringResource(Res.string.share_card_hours_listened_suffix),
                    style = MeloType.body.copy(fontSize = 13.sp),
                    color = theme.onSurfaceSecondary,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
        }
        if (!contextCaption.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(if (showPlays && !showHours) 8.dp else 3.dp))
            Text(
                text = contextCaption,
                style = MeloType.labelSmall.tabular().copy(fontSize = 11.sp),
                color = theme.onSurfaceMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ArtistInlineHero(
    playCount: Int,
    totalMs: Long,
    showPlays: Boolean,
    showHours: Boolean,
    theme: ShareCardTheme,
) {
    if (!showPlays && !showHours) return
    val playsUnit = stringResource(Res.string.share_card_plays_unit)
    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (showPlays) {
            Text(
                text = formatGroupedInt(playCount),
                style = MeloType.titleLarge.tabular().copy(fontSize = 36.sp, lineHeight = 38.sp),
                fontWeight = FontWeight.Black,
                color = theme.onSurface,
                maxLines = 1,
            )
            val suffix =
                if (showHours) {
                    "$playsUnit · ${formatShareHours(totalMs)}"
                } else {
                    playsUnit
                }
            Text(
                text = suffix,
                style = MeloType.body.tabular().copy(fontSize = 12.sp),
                color = theme.onSurfaceSecondary,
                maxLines = 1,
                modifier = Modifier.padding(bottom = 5.dp),
            )
        } else {
            Text(
                text = formatShareHours(totalMs),
                style = MeloType.titleLarge.tabular().copy(fontSize = 36.sp, lineHeight = 38.sp),
                fontWeight = FontWeight.Black,
                color = theme.onSurface,
                maxLines = 1,
            )
        }
    }
}
