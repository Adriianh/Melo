@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "CyclomaticComplexMethod",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.playlist.merge

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.github.adriianh.core.domain.model.MergeDurationFilter
import com.github.adriianh.core.domain.model.MergeFilters
import com.github.adriianh.core.domain.model.MergeOrder
import com.github.adriianh.core.domain.model.MergeSourcePlaylist
import com.github.adriianh.core.domain.model.Playlist
import com.github.adriianh.core.domain.model.PlaylistDestination
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.common_action_cancel
import com.github.adriianh.melo.resources.merge_review_a11y_remove_source
import com.github.adriianh.melo.resources.merge_review_add_playlist
import com.github.adriianh.melo.resources.merge_review_add_to_source
import com.github.adriianh.melo.resources.merge_review_create_playlist
import com.github.adriianh.melo.resources.merge_review_destination_local
import com.github.adriianh.melo.resources.merge_review_destination_remote
import com.github.adriianh.melo.resources.merge_review_discard_confirm
import com.github.adriianh.melo.resources.merge_review_discard_message
import com.github.adriianh.melo.resources.merge_review_discard_title
import com.github.adriianh.melo.resources.merge_review_duplicates_banner
import com.github.adriianh.melo.resources.merge_review_duplicates_banner_compact
import com.github.adriianh.melo.resources.merge_review_duplicates_section
import com.github.adriianh.melo.resources.merge_review_duration_3_to_5
import com.github.adriianh.melo.resources.merge_review_duration_over_5
import com.github.adriianh.melo.resources.merge_review_duration_under_3
import com.github.adriianh.melo.resources.merge_review_exclude_duplicates
import com.github.adriianh.melo.resources.merge_review_filter_all
import com.github.adriianh.melo.resources.merge_review_filter_artist
import com.github.adriianh.melo.resources.merge_review_filter_downloaded
import com.github.adriianh.melo.resources.merge_review_filter_duplicates
import com.github.adriianh.melo.resources.merge_review_filter_duplicates_count
import com.github.adriianh.melo.resources.merge_review_filter_duration
import com.github.adriianh.melo.resources.merge_review_filter_genre
import com.github.adriianh.melo.resources.merge_review_filter_section
import com.github.adriianh.melo.resources.merge_review_footer_counts
import com.github.adriianh.melo.resources.merge_review_footer_excluded
import com.github.adriianh.melo.resources.merge_review_name_placeholder
import com.github.adriianh.melo.resources.merge_review_no_playlists_to_add
import com.github.adriianh.melo.resources.merge_review_order_date
import com.github.adriianh.melo.resources.merge_review_order_interleave
import com.github.adriianh.melo.resources.merge_review_order_section
import com.github.adriianh.melo.resources.merge_review_order_sequential
import com.github.adriianh.melo.resources.merge_review_order_shuffle
import com.github.adriianh.melo.resources.merge_review_remove_duplicates
import com.github.adriianh.melo.resources.merge_review_search_placeholder
import com.github.adriianh.melo.resources.merge_review_toggle_before_merge
import com.github.adriianh.melo.ui.playlist.editor.PLAYLIST_ACCENT_PRESETS
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.formatCollectionDuration
import org.jetbrains.compose.resources.stringResource

fun resolveMergeSourceColor(
    colorIndex: Int,
    fallback: Color,
): Color {
    if (PLAYLIST_ACCENT_PRESETS.isEmpty()) return fallback
    return PLAYLIST_ACCENT_PRESETS[colorIndex.mod(PLAYLIST_ACCENT_PRESETS.size)].color
}

@Composable
fun MergeSourceRow(
    source: MergeSourcePlaylist,
    color: Color,
    canRemove: Boolean,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(
            text = source.name,
            style = MeloType.body,
            color = MeloColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = source.trackCount.toString(),
            style = MeloType.labelSmall,
            color = MeloColors.textMuted,
        )
        if (canRemove) {
            IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(Res.string.merge_review_a11y_remove_source, source.name),
                    tint = MeloColors.textMuted,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
fun MergeSourceChip(
    source: MergeSourcePlaylist,
    color: Color,
    canRemove: Boolean,
    onRemove: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(start = 10.dp, end = if (canRemove) 4.dp else 10.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
            Text(
                text = "${source.name} · ${source.trackCount}",
                style = MeloType.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = MeloColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (canRemove) {
                IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(Res.string.merge_review_a11y_remove_source, source.name),
                        tint = MeloColors.textSecondary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun AddSourcePlaylistButton(
    availableLocal: List<Playlist>,
    availableRemote: List<SearchResult.Playlist>,
    selectedIds: Set<String>,
    onAddLocal: (Playlist) -> Unit,
    onAddRemote: (SearchResult.Playlist) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPicker by remember { mutableStateOf(false) }
    val localOptions =
        remember(availableLocal, selectedIds) {
            availableLocal.filter { "local:${it.id}" !in selectedIds }
        }
    val remoteOptions =
        remember(availableRemote, selectedIds) {
            availableRemote.filter { it.id !in selectedIds }
        }

    Box(modifier = modifier) {
        Surface(
            onClick = { showPicker = true },
            shape = RoundedCornerShape(999.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, MeloColors.borderStrong),
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = MeloColors.textSecondary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(Res.string.merge_review_add_playlist),
                    style = MeloType.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = MeloColors.textSecondary,
                )
            }
        }

        if (showPicker) {
            MeloPopoverMenu(onDismiss = { showPicker = false }) {
                if (localOptions.isEmpty() && remoteOptions.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.merge_review_no_playlists_to_add),
                        style = MeloType.labelSmall,
                        color = MeloColors.textMuted,
                        modifier = Modifier.padding(12.dp),
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        items(localOptions, key = { "add_local_${it.id}" }) { pl ->
                            PopoverMenuRow(
                                label = "${pl.name} (${pl.trackCount})",
                                onClick = {
                                    showPicker = false
                                    onAddLocal(pl)
                                },
                            )
                        }
                        items(remoteOptions, key = { "add_remote_${it.id}" }) { pl ->
                            PopoverMenuRow(
                                label = pl.title,
                                onClick = {
                                    showPicker = false
                                    onAddRemote(pl)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MergeFilterControls(
    state: MergeReviewUiState,
    onUpdateFilters: ((MergeFilters) -> MergeFilters) -> Unit,
    onToggleRemoveDuplicates: (Boolean) -> Unit,
    onSelectOrder: (MergeOrder) -> Unit,
    onSelectDestination: (PlaylistDestination) -> Unit,
    onToggleReviewBeforeMerging: (Boolean) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    var showArtistMenu by remember { mutableStateOf(false) }
    var showGenreMenu by remember { mutableStateOf(false) }
    var showDurationMenu by remember { mutableStateOf(false) }
    var showOrderMenu by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = stringResource(Res.string.merge_review_filter_section),
            style = MeloType.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MeloColors.textMuted,
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterToggleChip(
                label =
                    if (state.totalDuplicateCount > 0) {
                        stringResource(Res.string.merge_review_filter_duplicates_count, state.totalDuplicateCount)
                    } else {
                        stringResource(Res.string.merge_review_filter_duplicates)
                    },
                selected = state.filters.onlyDuplicates,
                accent = accent,
                onClick = { onUpdateFilters { it.copy(onlyDuplicates = !it.onlyDuplicates) } },
            )
            FilterToggleChip(
                label = stringResource(Res.string.merge_review_filter_downloaded),
                selected = state.filters.onlyDownloaded,
                accent = accent,
                onClick = { onUpdateFilters { it.copy(onlyDownloaded = !it.onlyDownloaded) } },
            )
            Box {
                FilterToggleChip(
                    label = state.filters.artist ?: stringResource(Res.string.merge_review_filter_artist),
                    selected = !state.filters.artist.isNullOrBlank(),
                    accent = accent,
                    onClick = { showArtistMenu = true },
                )
                if (showArtistMenu) {
                    MeloPopoverMenu(onDismiss = { showArtistMenu = false }) {
                        LazyColumn(modifier = Modifier.heightIn(max = 220.dp)) {
                            item {
                                PopoverMenuRow(stringResource(Res.string.merge_review_filter_all)) {
                                    showArtistMenu = false
                                    onUpdateFilters { it.copy(artist = null) }
                                }
                            }
                            items(state.availableArtists) { artist ->
                                PopoverMenuRow(artist) {
                                    showArtistMenu = false
                                    onUpdateFilters { it.copy(artist = artist) }
                                }
                            }
                        }
                    }
                }
            }
            Box {
                FilterToggleChip(
                    label = state.filters.genreOrTag ?: stringResource(Res.string.merge_review_filter_genre),
                    selected = !state.filters.genreOrTag.isNullOrBlank(),
                    accent = accent,
                    onClick = { showGenreMenu = true },
                )
                if (showGenreMenu) {
                    MeloPopoverMenu(onDismiss = { showGenreMenu = false }) {
                        LazyColumn(modifier = Modifier.heightIn(max = 220.dp)) {
                            item {
                                PopoverMenuRow(stringResource(Res.string.merge_review_filter_all)) {
                                    showGenreMenu = false
                                    onUpdateFilters { it.copy(genreOrTag = null) }
                                }
                            }
                            items(state.availableGenresOrTags) { genre ->
                                PopoverMenuRow(genre) {
                                    showGenreMenu = false
                                    onUpdateFilters { it.copy(genreOrTag = genre) }
                                }
                            }
                        }
                    }
                }
            }
            Box {
                val durLabel =
                    when (state.filters.duration) {
                        MergeDurationFilter.ANY ->
                            stringResource(Res.string.merge_review_filter_duration)
                        MergeDurationFilter.UNDER_3_MIN ->
                            stringResource(Res.string.merge_review_duration_under_3)
                        MergeDurationFilter.BETWEEN_3_AND_5_MIN ->
                            stringResource(Res.string.merge_review_duration_3_to_5)
                        MergeDurationFilter.OVER_5_MIN ->
                            stringResource(Res.string.merge_review_duration_over_5)
                    }
                FilterToggleChip(
                    label = durLabel,
                    selected = state.filters.duration != MergeDurationFilter.ANY,
                    accent = accent,
                    onClick = { showDurationMenu = true },
                )
                if (showDurationMenu) {
                    MeloPopoverMenu(onDismiss = { showDurationMenu = false }) {
                        MergeDurationFilter.entries.forEach { opt ->
                            val text =
                                when (opt) {
                                    MergeDurationFilter.ANY ->
                                        stringResource(Res.string.merge_review_filter_all)
                                    MergeDurationFilter.UNDER_3_MIN ->
                                        stringResource(Res.string.merge_review_duration_under_3)
                                    MergeDurationFilter.BETWEEN_3_AND_5_MIN ->
                                        stringResource(Res.string.merge_review_duration_3_to_5)
                                    MergeDurationFilter.OVER_5_MIN ->
                                        stringResource(Res.string.merge_review_duration_over_5)
                                }
                            PopoverMenuRow(text) {
                                showDurationMenu = false
                                onUpdateFilters { it.copy(duration = opt) }
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MeloColors.border.copy(alpha = 0.25f))

        Text(
            text = stringResource(Res.string.merge_review_duplicates_section),
            style = MeloType.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MeloColors.textMuted,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(Res.string.merge_review_remove_duplicates),
                style = MeloType.body,
                color = MeloColors.textPrimary,
            )
            Switch(
                checked = state.removeDuplicates,
                onCheckedChange = onToggleRemoveDuplicates,
                colors =
                    SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = accent,
                    ),
            )
        }

        Text(
            text = stringResource(Res.string.merge_review_order_section),
            style = MeloType.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MeloColors.textMuted,
        )
        Box {
            Surface(
                onClick = { showOrderMenu = true },
                shape = RoundedCornerShape(10.dp),
                color = MeloColors.pillSurface,
                border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.pillBorder),
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 44.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = mergeOrderLabel(state.order),
                        style = MeloType.body,
                        color = MeloColors.textPrimary,
                    )
                    Icon(Icons.Default.ExpandMore, contentDescription = null, tint = MeloColors.textSecondary)
                }
            }
            if (showOrderMenu) {
                MeloPopoverMenu(onDismiss = { showOrderMenu = false }) {
                    MergeOrder.entries.forEach { orderOpt ->
                        PopoverMenuRow(mergeOrderLabel(orderOpt)) {
                            showOrderMenu = false
                            onSelectOrder(orderOpt)
                        }
                    }
                }
            }
        }

        if (state.canCreateRemote) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterToggleChip(
                    label = stringResource(Res.string.merge_review_destination_local),
                    selected = state.destination == PlaylistDestination.LOCAL,
                    accent = accent,
                    onClick = { onSelectDestination(PlaylistDestination.LOCAL) },
                )
                FilterToggleChip(
                    label = stringResource(Res.string.merge_review_destination_remote),
                    selected = state.destination == PlaylistDestination.YOUTUBE_MUSIC,
                    accent = accent,
                    onClick = { onSelectDestination(PlaylistDestination.YOUTUBE_MUSIC) },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(Res.string.merge_review_toggle_before_merge),
                style = MeloType.labelSmall,
                color = MeloColors.textSecondary,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = state.reviewBeforeMerging,
                onCheckedChange = onToggleReviewBeforeMerging,
                colors =
                    SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = accent,
                    ),
            )
        }
    }
}

@Composable
fun MergeSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MeloColors.textMuted,
                modifier = Modifier.size(18.dp),
            )
        },
        placeholder = {
            Text(
                text = stringResource(Res.string.merge_review_search_placeholder),
                style = MeloType.body,
                color = MeloColors.textMuted,
            )
        },
        shape = RoundedCornerShape(999.dp),
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MeloColors.pillBorder,
                focusedContainerColor = MeloColors.pillElevatedSurface,
                unfocusedContainerColor = MeloColors.pillSurface,
                focusedTextColor = MeloColors.textPrimary,
                unfocusedTextColor = MeloColors.textPrimary,
            ),
        modifier = modifier,
    )
}

@Composable
fun MergeDuplicatesBanner(
    visibleDuplicateCount: Int,
    compact: Boolean,
    onExcludeVisibleDuplicates: () -> Unit,
) {
    if (visibleDuplicateCount <= 0) return
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text =
                    if (compact) {
                        stringResource(Res.string.merge_review_duplicates_banner_compact, visibleDuplicateCount)
                    } else {
                        stringResource(Res.string.merge_review_duplicates_banner, visibleDuplicateCount)
                    },
                style = MeloType.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = accent,
            )
            TextButton(onClick = onExcludeVisibleDuplicates) {
                Text(
                    text = stringResource(Res.string.merge_review_exclude_duplicates, visibleDuplicateCount),
                    style = MeloType.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MeloColors.textPrimary,
                )
            }
        }
    }
}

@Composable
fun MergeFooterBar(
    state: MergeReviewUiState,
    compact: Boolean,
    onNameChange: (String) -> Unit,
    onAppendToSource: () -> Unit,
    onCreatePlaylist: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val durationText = formatCollectionDuration(state.totalIncludedDurationMs)
    val countText = stringResource(Res.string.merge_review_footer_counts, state.includedCount, state.totalCount)
    val excludedText = stringResource(Res.string.merge_review_footer_excluded, state.excludedCount)
    val primaryTarget = state.primaryEditableSource
    val canSubmit = state.includedCount > 0 && !state.isSubmitting

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(MeloColors.cardSurface)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (compact) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = countText,
                    style = MeloType.body.copy(fontWeight = FontWeight.SemiBold),
                    color = MeloColors.textPrimary,
                )
                if (durationText.isNotBlank()) {
                    Text(text = durationText, style = MeloType.labelSmall, color = MeloColors.textSecondary)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (primaryTarget != null) {
                    OutlinedButton(
                        onClick = onAppendToSource,
                        enabled = canSubmit,
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 46.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.merge_review_add_to_source, primaryTarget.name),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Button(
                    onClick = onCreatePlaylist,
                    enabled = canSubmit,
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 46.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.merge_review_create_playlist),
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column {
                    Text(
                        text = countText,
                        style = MeloType.body.copy(fontWeight = FontWeight.SemiBold),
                        color = MeloColors.textPrimary,
                    )
                    Text(
                        text = listOfNotNull(durationText.takeIf { it.isNotBlank() }, excludedText).joinToString(" · "),
                        style = MeloType.labelSmall,
                        color = MeloColors.textSecondary,
                    )
                }
                OutlinedTextField(
                    value = state.mergedName,
                    onValueChange = onNameChange,
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = stringResource(Res.string.merge_review_name_placeholder),
                            style = MeloType.body,
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f),
                )
                if (primaryTarget != null) {
                    OutlinedButton(
                        onClick = onAppendToSource,
                        enabled = canSubmit,
                        modifier = Modifier.defaultMinSize(minHeight = 46.dp),
                    ) {
                        Text(
                            text = stringResource(Res.string.merge_review_add_to_source, primaryTarget.name),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Button(
                    onClick = onCreatePlaylist,
                    enabled = canSubmit,
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    modifier = Modifier.defaultMinSize(minHeight = 46.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.merge_review_create_playlist),
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
    }
}

@Composable
fun MergeDiscardConfirmDialog(
    onDismiss: () -> Unit,
    onConfirmDiscard: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.merge_review_discard_title), style = MeloType.titleMedium) },
        text = { Text(stringResource(Res.string.merge_review_discard_message), style = MeloType.body) },
        confirmButton = {
            TextButton(onClick = onConfirmDiscard) {
                Text(stringResource(Res.string.merge_review_discard_confirm), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.common_action_cancel), color = MeloColors.textSecondary)
            }
        },
        containerColor = MeloColors.modalSurface,
    )
}

@Composable
private fun FilterToggleChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accent.copy(alpha = 0.16f) else MeloColors.pillSurface,
        border = BorderStroke(MeloColors.surfaceBorderWidth, if (selected) accent else MeloColors.pillBorder),
        modifier = Modifier.defaultMinSize(minHeight = 36.dp),
    ) {
        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MeloType.labelSmall.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal),
                color = if (selected) accent else MeloColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MeloPopoverMenu(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    Popup(
        alignment = Alignment.TopStart,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MeloColors.popupSurface,
            tonalElevation = 6.dp,
            shadowElevation = 10.dp,
            border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.popupBorder),
            modifier = Modifier.width(240.dp).padding(vertical = 4.dp),
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun PopoverMenuRow(
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 40.dp)
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MeloType.body,
            color = MeloColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun mergeOrderLabel(order: MergeOrder): String =
    when (order) {
        MergeOrder.SEQUENTIAL -> stringResource(Res.string.merge_review_order_sequential)
        MergeOrder.INTERLEAVE -> stringResource(Res.string.merge_review_order_interleave)
        MergeOrder.BY_DATE_ADDED -> stringResource(Res.string.merge_review_order_date)
        MergeOrder.SHUFFLE -> stringResource(Res.string.merge_review_order_shuffle)
    }
