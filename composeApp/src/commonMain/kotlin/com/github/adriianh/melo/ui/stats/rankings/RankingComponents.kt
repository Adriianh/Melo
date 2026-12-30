@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "MagicNumber",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.stats.rankings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.RankDelta
import com.github.adriianh.core.domain.model.RankingEntry
import com.github.adriianh.core.domain.model.RankingSort
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.palette_clear_a11y
import com.github.adriianh.melo.resources.rankings_deleted_badge
import com.github.adriianh.melo.resources.rankings_deleted_playlist
import com.github.adriianh.melo.resources.rankings_delta_down_a11y
import com.github.adriianh.melo.resources.rankings_delta_new
import com.github.adriianh.melo.resources.rankings_delta_new_a11y
import com.github.adriianh.melo.resources.rankings_delta_same_a11y
import com.github.adriianh.melo.resources.rankings_delta_up_a11y
import com.github.adriianh.melo.resources.rankings_plays_count
import com.github.adriianh.melo.resources.rankings_plays_short
import com.github.adriianh.melo.resources.rankings_podium_a11y
import com.github.adriianh.melo.resources.rankings_search_albums
import com.github.adriianh.melo.resources.rankings_search_artists
import com.github.adriianh.melo.resources.rankings_search_playlists
import com.github.adriianh.melo.resources.rankings_search_songs
import com.github.adriianh.melo.resources.rankings_sort_minutes
import com.github.adriianh.melo.resources.rankings_sort_plays
import com.github.adriianh.melo.resources.rankings_tab_albums
import com.github.adriianh.melo.resources.rankings_tab_artists
import com.github.adriianh.melo.resources.rankings_tab_playlists
import com.github.adriianh.melo.resources.rankings_tab_songs
import com.github.adriianh.melo.shortcuts.trackTextInputFocus
import com.github.adriianh.melo.ui.stats.StatsTimeUnit
import com.github.adriianh.melo.ui.stats.charts.statsChartPalette
import com.github.adriianh.melo.ui.stats.formatDurationForUnit
import com.github.adriianh.melo.ui.stats.statsCardContainerColor
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val DeltaUpColor = Color(0xFF4ADE80)
private val DeltaDownColor = Color(0xFFF87171)

@Composable
internal fun RankingTabsRow(
    selectedTab: RankingTab,
    onSelectTab: (RankingTab) -> Unit,
    modifier: Modifier = Modifier,
    equalWidth: Boolean = false,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier =
                    if (equalWidth) {
                        Modifier.weight(1f)
                    } else {
                        Modifier.weight(1f).horizontalScroll(rememberScrollState())
                    },
                horizontalArrangement = Arrangement.spacedBy(if (equalWidth) 0.dp else 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RankingTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val label = rankingTabLabel(tab)
                    Column(
                        modifier =
                            Modifier
                                .let { if (equalWidth) it.weight(1f) else it.width(IntrinsicSize.Max) }
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                .semantics {
                                    role = Role.Tab
                                    selected = isSelected
                                }.clickable { onSelectTab(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = if (equalWidth) 4.dp else 12.dp, vertical = 11.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MeloType.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) accent else MeloColors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .background(if (isSelected) accent else Color.Transparent),
                        )
                    }
                }
            }
            if (trailingContent != null) {
                Box(modifier = Modifier.padding(start = 12.dp)) {
                    trailingContent()
                }
            }
        }
        HorizontalDivider(color = MeloColors.surface2)
    }
}

@Composable
internal fun RankingSortToggle(
    selectedSort: RankingSort,
    onSelectSort: (RankingSort) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val timeLabel = stringResource(Res.string.rankings_sort_minutes)
    val playsLabel = stringResource(Res.string.rankings_sort_plays)

    Surface(
        shape = CircleShape,
        color = statsCardContainerColor(),
        border = BorderStroke(1.dp, MeloColors.glassBorder),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RankingSort.entries.forEach { sort ->
                val isSelected = sort == selectedSort
                val label = if (sort == RankingSort.MINUTES) timeLabel else playsLabel
                Row(
                    modifier =
                        Modifier
                            .defaultMinSize(minHeight = 38.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) accent.copy(alpha = 0.18f) else Color.Transparent)
                            .semantics { selected = isSelected }
                            .clickable { onSelectSort(sort) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Text(
                        text = label,
                        style = MeloType.labelMedium,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (isSelected) accent else MeloColors.textSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
internal fun rankingSearchPlaceholder(tab: RankingTab): String =
    when (tab) {
        RankingTab.SONGS -> stringResource(Res.string.rankings_search_songs)
        RankingTab.ALBUMS -> stringResource(Res.string.rankings_search_albums)
        RankingTab.ARTISTS -> stringResource(Res.string.rankings_search_artists)
        RankingTab.PLAYLISTS -> stringResource(Res.string.rankings_search_playlists)
    }

@Composable
internal fun RankingSearchBar(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    onCollapse: (() -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = statsCardContainerColor(),
        border = BorderStroke(1.dp, MeloColors.glassBorder),
        modifier = modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MeloColors.textMuted,
                modifier = Modifier.size(18.dp),
            )
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MeloType.body,
                        color = MeloColors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val fieldModifier =
                    Modifier
                        .fillMaxWidth()
                        .let { if (focusRequester != null) it.focusRequester(focusRequester) else it }
                        .trackTextInputFocus()
                        .semantics { contentDescription = placeholder }
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                                if (query.isNotEmpty()) onQueryChange("")
                                onCollapse?.invoke()
                                true
                            } else {
                                false
                            }
                        }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MeloType.body.copy(color = MeloColors.textPrimary),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = fieldModifier,
                )
            }
            if (query.isNotEmpty() || onCollapse != null) {
                IconButton(
                    onClick = {
                        if (query.isNotEmpty()) {
                            onQueryChange("")
                        }
                        onCollapse?.invoke()
                    },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(Res.string.palette_clear_a11y),
                        tint = MeloColors.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun RankingPodium(
    topThree: List<RankingEntry>,
    tab: RankingTab,
    sort: RankingSort,
    artistAvatars: Map<String, String>,
    selectedEntityId: String?,
    compact: Boolean,
    onSelect: (RankingEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (topThree.size < 3) return
    val first = topThree[0]
    val second = topThree[1]
    val third = topThree[2]
    val deletedFallback = stringResource(Res.string.rankings_deleted_playlist)
    val podiumSummary =
        stringResource(
            Res.string.rankings_podium_a11y,
            first.displayTitle(deletedFallback),
            second.displayTitle(deletedFallback),
            third.displayTitle(deletedFallback),
        )

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .semantics { contentDescription = podiumSummary },
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        PodiumCard(
            entry = second,
            tab = tab,
            sort = sort,
            artworkUrl = resolveEntryArtwork(second, tab, artistAvatars),
            isWinner = false,
            isSelected = second.entityId == selectedEntityId,
            compact = compact,
            onClick = { onSelect(second) },
            modifier = Modifier.weight(1f),
        )
        PodiumCard(
            entry = first,
            tab = tab,
            sort = sort,
            artworkUrl = resolveEntryArtwork(first, tab, artistAvatars),
            isWinner = true,
            isSelected = first.entityId == selectedEntityId,
            compact = compact,
            onClick = { onSelect(first) },
            modifier = Modifier.weight(1.12f),
        )
        PodiumCard(
            entry = third,
            tab = tab,
            sort = sort,
            artworkUrl = resolveEntryArtwork(third, tab, artistAvatars),
            isWinner = false,
            isSelected = third.entityId == selectedEntityId,
            compact = compact,
            onClick = { onSelect(third) },
            modifier = Modifier.weight(1f),
        )
    }
}

private data class PodiumStyle(
    val artSize: Dp,
    val horizontalPad: Dp,
    val topPad: Dp,
    val bottomPad: Dp,
    val rankFontSize: androidx.compose.ui.unit.TextUnit,
    val cardBg: Color,
    val borderWidth: Dp,
    val borderColor: Color,
    val rankColor: Color,
    val metaColor: Color,
)

@Composable
private fun rememberPodiumStyle(
    isWinner: Boolean,
    isSelected: Boolean,
    compact: Boolean,
): PodiumStyle {
    val accent = MaterialTheme.colorScheme.primary
    val hPad = if (compact) 8.dp else 12.dp
    val borderWidth = if (isSelected) 1.5.dp else 1.dp
    return if (isWinner) {
        PodiumStyle(
            artSize = if (compact) 74.dp else 92.dp,
            horizontalPad = hPad,
            topPad = 18.dp,
            bottomPad = 16.dp,
            rankFontSize = 26.sp,
            cardBg = accent.copy(alpha = 0.14f),
            borderWidth = borderWidth,
            borderColor = if (isSelected) accent else accent.copy(alpha = 0.35f),
            rankColor = accent,
            metaColor = accent,
        )
    } else {
        PodiumStyle(
            artSize = if (compact) 60.dp else 72.dp,
            horizontalPad = hPad,
            topPad = 14.dp,
            bottomPad = 12.dp,
            rankFontSize = 20.sp,
            cardBg = statsCardContainerColor(),
            borderWidth = borderWidth,
            borderColor = if (isSelected) accent else MeloColors.glassBorder,
            rankColor = MeloColors.textPrimary,
            metaColor = MeloColors.textMuted,
        )
    }
}

@Composable
private fun PodiumCard(
    entry: RankingEntry,
    tab: RankingTab,
    sort: RankingSort,
    artworkUrl: String?,
    isWinner: Boolean,
    isSelected: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = rememberPodiumStyle(isWinner = isWinner, isSelected = isSelected, compact = compact)
    val deletedFallback = stringResource(Res.string.rankings_deleted_playlist)
    val title = entry.displayTitle(deletedFallback)
    val durationText = formatDurationForUnit(entry.totalMs, StatsTimeUnit.AUTO)
    val playsText = pluralStringResource(Res.plurals.rankings_plays_count, entry.playCount, entry.playCount)
    val primaryMetric = if (sort == RankingSort.PLAYS) playsText else durationText
    val secondaryMetric = if (sort == RankingSort.PLAYS) durationText else playsText
    val metaText = if (compact) primaryMetric else "$primaryMetric · $secondaryMetric"

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = style.cardBg,
        border = BorderStroke(style.borderWidth, style.borderColor),
        modifier =
            modifier
                .clip(RoundedCornerShape(18.dp))
                .clickable(onClick = onClick),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = style.horizontalPad)
                    .padding(top = style.topPad, bottom = style.bottomPad),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            RankingArtwork(
                url = artworkUrl,
                title = title,
                rank = entry.rank,
                isCircular = tab == RankingTab.ARTISTS,
                size = style.artSize,
            )
            Text(
                text = entry.rank.toString(),
                style = MeloType.titleLarge.copy(fontSize = style.rankFontSize),
                fontWeight = FontWeight.ExtraBold,
                color = style.rankColor,
            )
            Text(
                text = title,
                style = MeloType.body,
                fontWeight = FontWeight.Bold,
                color = MeloColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            if (entry.subtitle.isNotBlank()) {
                Text(
                    text = entry.subtitle,
                    style = MeloType.labelSmall,
                    color = MeloColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
            Text(
                text = metaText,
                style = MeloType.labelSmall,
                color = style.metaColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun RankingListRow(
    entry: RankingEntry,
    tab: RankingTab,
    sort: RankingSort,
    artworkUrl: String?,
    maxShareFraction: Float,
    isSelected: Boolean,
    compact: Boolean,
    reduceMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlightQuery: String = "",
) {
    val accent = MaterialTheme.colorScheme.primary
    val deletedFallback = stringResource(Res.string.rankings_deleted_playlist)
    val title = entry.displayTitle(deletedFallback)
    val durationText = formatDurationForUnit(entry.totalMs, StatsTimeUnit.AUTO)
    val playsShort = stringResource(Res.string.rankings_plays_short, entry.playCount)
    val playsFull = pluralStringResource(Res.plurals.rankings_plays_count, entry.playCount, entry.playCount)
    val primaryMetric = if (sort == RankingSort.PLAYS) playsFull else durationText
    val secondaryMetric = if (sort == RankingSort.PLAYS) durationText else playsShort
    val highlightedTitle =
        remember(title, highlightQuery, accent) {
            buildHighlightedText(title, highlightQuery, accent)
        }
    val highlightedSubtitle =
        remember(entry.subtitle, highlightQuery, accent) {
            buildHighlightedText(entry.subtitle, highlightQuery, accent)
        }
    val barTarget =
        if (maxShareFraction > 0f) {
            (entry.shareFraction / maxShareFraction).coerceIn(0.04f, 1f)
        } else {
            0f
        }
    val barFraction by animateFloatAsState(
        targetValue = barTarget,
        animationSpec = if (reduceMotion) tween(0) else tween(320),
        label = "rankingShareBar",
    )

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 58.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (isSelected) accent.copy(alpha = 0.12f) else Color.Transparent)
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = entry.rank.toString(),
            style = MeloType.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MeloColors.textSecondary,
            textAlign = TextAlign.End,
            modifier = Modifier.width(26.dp),
        )
        if (!compact && entry.delta != RankDelta.None) {
            RankDeltaBadge(delta = entry.delta, modifier = Modifier.width(44.dp))
        }
        RankingArtwork(
            url = artworkUrl,
            title = title,
            rank = entry.rank,
            isCircular = tab == RankingTab.ARTISTS,
            size = 44.dp,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = highlightedTitle,
                        style = MeloType.body,
                        fontWeight = FontWeight.SemiBold,
                        color = MeloColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (entry.isDeleted) {
                        DeletedPlaylistChip()
                    }
                }
                if (compact && entry.delta != RankDelta.None) {
                    RankDeltaBadge(delta = entry.delta)
                }
            }
            if (entry.subtitle.isNotBlank()) {
                Text(
                    text = highlightedSubtitle,
                    style = MeloType.labelSmall,
                    color = MeloColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (compact) {
                ShareBar(fraction = barFraction, accent = accent, modifier = Modifier.fillMaxWidth().height(4.dp))
            }
        }
        if (!compact) {
            ShareBar(fraction = barFraction, accent = accent, modifier = Modifier.width(96.dp).height(5.dp))
            Text(
                text = secondaryMetric,
                style = MeloType.labelSmall,
                color = MeloColors.textMuted,
                textAlign = TextAlign.End,
                modifier = Modifier.width(56.dp),
            )
            Text(
                text = primaryMetric,
                style = MeloType.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MeloColors.textPrimary,
                textAlign = TextAlign.End,
                modifier = Modifier.width(78.dp),
            )
        } else {
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.padding(start = 4.dp),
            ) {
                Text(
                    text = primaryMetric,
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MeloColors.textPrimary,
                )
                Text(
                    text = secondaryMetric,
                    style = MeloType.labelSmall,
                    color = MeloColors.textMuted,
                )
            }
        }
    }
}

internal fun buildHighlightedText(
    text: String,
    query: String,
    highlightColor: Color,
): AnnotatedString {
    val trimmed = query.trim()
    if (trimmed.isEmpty() || text.isEmpty()) return AnnotatedString(text)
    val lowerText = text.lowercase()
    val lowerQuery = trimmed.lowercase()
    return buildAnnotatedString {
        var cursor = 0
        while (cursor < text.length) {
            val matchIndex = lowerText.indexOf(lowerQuery, startIndex = cursor)
            if (matchIndex < 0) {
                append(text.substring(cursor))
                break
            }
            if (matchIndex > cursor) {
                append(text.substring(cursor, matchIndex))
            }
            withStyle(
                SpanStyle(
                    color = highlightColor,
                    fontWeight = FontWeight.Bold,
                    background = highlightColor.copy(alpha = 0.16f),
                ),
            ) {
                append(text.substring(matchIndex, matchIndex + trimmed.length))
            }
            cursor = matchIndex + trimmed.length
        }
    }
}

@Composable
internal fun RankDeltaBadge(
    delta: RankDelta,
    modifier: Modifier = Modifier,
) {
    if (delta == RankDelta.None) return
    val accent = MaterialTheme.colorScheme.primary
    val (text, color, a11y) =
        when (delta) {
            is RankDelta.Up ->
                Triple(
                    "▲ ${delta.positions}",
                    DeltaUpColor,
                    stringResource(Res.string.rankings_delta_up_a11y, delta.positions),
                )

            is RankDelta.Down ->
                Triple(
                    "▼ ${delta.positions}",
                    DeltaDownColor,
                    stringResource(Res.string.rankings_delta_down_a11y, delta.positions),
                )

            RankDelta.Same ->
                Triple(
                    "—",
                    MeloColors.textMuted,
                    stringResource(Res.string.rankings_delta_same_a11y),
                )

            RankDelta.New ->
                Triple(
                    stringResource(Res.string.rankings_delta_new),
                    accent,
                    stringResource(Res.string.rankings_delta_new_a11y),
                )

            RankDelta.None -> return
        }
    Text(
        text = text,
        style = MeloType.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = color,
        maxLines = 1,
        modifier = modifier.semantics { contentDescription = a11y },
    )
}

@Composable
private fun DeletedPlaylistChip() {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MeloColors.surface2,
    ) {
        Text(
            text = stringResource(Res.string.rankings_deleted_badge),
            style = MeloType.labelSmall.copy(fontSize = 10.sp),
            color = MeloColors.textMuted,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun ShareBar(
    fraction: Float,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .clip(CircleShape)
                .background(MeloColors.surface2),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(accent),
        )
    }
}

@Composable
private fun RankingArtwork(
    url: String?,
    title: String,
    rank: Int,
    isCircular: Boolean,
    size: Dp,
) {
    val accent = MaterialTheme.colorScheme.primary
    val palette = remember(accent) { statsChartPalette(accent) }
    val shape: Shape = if (isCircular) CircleShape else RoundedCornerShape(if (size >= 60.dp) 14.dp else 8.dp)
    val baseColor = palette[(rank - 1).coerceAtLeast(0) % palette.size]

    Box(
        modifier =
            Modifier
                .size(size)
                .clip(shape)
                .background(
                    Brush.linearGradient(
                        listOf(baseColor, baseColor.copy(alpha = 0.55f)),
                    ),
                ),
        contentAlignment = Alignment.Center,
    ) {
        if (!url.isNullOrBlank()) {
            MeloAsyncImage(
                url = url,
                contentDescription = title,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = title.take(1).uppercase(),
                style = if (size >= 60.dp) MeloType.titleLarge else MeloType.body,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        }
    }
}

@Composable
internal fun rankingTabLabel(tab: RankingTab): String =
    when (tab) {
        RankingTab.SONGS -> stringResource(Res.string.rankings_tab_songs)
        RankingTab.ALBUMS -> stringResource(Res.string.rankings_tab_albums)
        RankingTab.ARTISTS -> stringResource(Res.string.rankings_tab_artists)
        RankingTab.PLAYLISTS -> stringResource(Res.string.rankings_tab_playlists)
    }

internal fun resolveEntryArtwork(
    entry: RankingEntry,
    tab: RankingTab,
    artistAvatars: Map<String, String>,
): String? =
    if (tab == RankingTab.ARTISTS) {
        artistAvatars[entry.title] ?: entry.artworkUrl
    } else {
        entry.artworkUrl
    }

internal fun RankingEntry.displayTitle(fallback: String): String = title.takeIf { it.isNotBlank() } ?: fallback
