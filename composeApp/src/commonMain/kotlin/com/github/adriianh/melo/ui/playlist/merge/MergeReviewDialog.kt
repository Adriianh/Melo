@file:Suppress("FunctionNaming", "LongMethod", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.playlist.merge

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.github.adriianh.core.domain.model.MergeExecutionResult
import com.github.adriianh.core.domain.model.Playlist
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_back
import com.github.adriianh.melo.resources.merge_review_a11y_excluded
import com.github.adriianh.melo.resources.merge_review_filter_button
import com.github.adriianh.melo.resources.merge_review_filter_button_count
import com.github.adriianh.melo.resources.merge_review_invert
import com.github.adriianh.melo.resources.merge_review_non_destructive_note
import com.github.adriianh.melo.resources.merge_review_select_visible
import com.github.adriianh.melo.resources.merge_review_sources_label
import com.github.adriianh.melo.resources.merge_review_title
import com.github.adriianh.melo.shortcuts.meloModalKeyboardNavigation
import com.github.adriianh.melo.ui.components.picker.MergeReviewRowItem
import com.github.adriianh.melo.ui.components.picker.TrackPickerList
import com.github.adriianh.melo.ui.components.picker.TrackPickerMode
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MergeReviewDialog(
    state: MergeReviewUiState,
    availableLocalPlaylists: List<Playlist>,
    availableRemotePlaylists: List<SearchResult.Playlist>,
    reduceMotion: Boolean,
    viewModel: MergeReviewViewModel,
    onCreated: (MergeExecutionResult, String) -> Unit,
    onAppended: (MergeExecutionResult, String) -> Unit,
) {
    if (!state.isOpen) return

    var showDiscardDialog by remember { mutableStateOf(false) }
    var showCompactFiltersSheet by remember { mutableStateOf(false) }

    val requestClose = {
        if (state.hasModifiedExclusions) {
            showDiscardDialog = true
        } else {
            viewModel.close()
        }
    }

    if (showDiscardDialog) {
        MergeDiscardConfirmDialog(
            onDismiss = { showDiscardDialog = false },
            onConfirmDiscard = {
                showDiscardDialog = false
                viewModel.close()
            },
        )
    }

    Dialog(
        onDismissRequest = requestClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().meloModalKeyboardNavigation(),
            contentAlignment = Alignment.Center,
        ) {
            val isCompact = maxWidth < 840.dp
            if (isCompact) {
                CompactMergeReviewContent(
                    state = state,
                    reduceMotion = reduceMotion,
                    viewModel = viewModel,
                    onRequestClose = requestClose,
                    onOpenFilters = { showCompactFiltersSheet = true },
                    onCreated = onCreated,
                    onAppended = onAppended,
                )
            } else {
                ExpandedMergeReviewContent(
                    state = state,
                    availableLocalPlaylists = availableLocalPlaylists,
                    availableRemotePlaylists = availableRemotePlaylists,
                    reduceMotion = reduceMotion,
                    viewModel = viewModel,
                    onRequestClose = requestClose,
                    onCreated = onCreated,
                    onAppended = onAppended,
                )
            }
        }
    }

    if (showCompactFiltersSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCompactFiltersSheet = false },
            containerColor = MeloColors.menuSheetSurface,
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AddSourcePlaylistButton(
                    availableLocal = availableLocalPlaylists,
                    availableRemote = availableRemotePlaylists,
                    selectedIds = state.sources.map { it.id }.toSet(),
                    onAddLocal = viewModel::addLocalPlaylist,
                    onAddRemote = viewModel::addRemotePlaylist,
                )
                MergeFilterControls(
                    state = state,
                    onUpdateFilters = viewModel::updateFilters,
                    onToggleRemoveDuplicates = viewModel::setRemoveDuplicates,
                    onSelectOrder = viewModel::setOrder,
                    onSelectDestination = viewModel::setDestination,
                    onToggleReviewBeforeMerging = viewModel::setReviewBeforeMerging,
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ExpandedMergeReviewContent(
    state: MergeReviewUiState,
    availableLocalPlaylists: List<Playlist>,
    availableRemotePlaylists: List<SearchResult.Playlist>,
    reduceMotion: Boolean,
    viewModel: MergeReviewViewModel,
    onRequestClose: () -> Unit,
    onCreated: (MergeExecutionResult, String) -> Unit,
    onAppended: (MergeExecutionResult, String) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(16.dp)
    val rows = rememberMergeRows(state, accent)

    Column(
        modifier =
            Modifier
                .widthIn(max = 1020.dp)
                .heightIn(max = 700.dp)
                .fillMaxSize(0.92f)
                .clip(shape)
                .background(MeloColors.modalSurface)
                .border(MeloColors.surfaceBorderWidth, MeloColors.modalBorder, shape),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(Res.string.merge_review_title),
                style = MeloType.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MeloColors.textPrimary,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(Res.string.merge_review_non_destructive_note),
                    style = MeloType.labelSmall,
                    color = MeloColors.textMuted,
                )
                IconButton(onClick = onRequestClose, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(Res.string.a11y_back),
                        tint = MeloColors.textSecondary,
                    )
                }
            }
        }

        HorizontalDivider(color = MeloColors.border.copy(alpha = 0.25f))

        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(
                modifier =
                    Modifier
                        .width(300.dp)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = stringResource(Res.string.merge_review_sources_label),
                    style = MeloType.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MeloColors.textMuted,
                )
                state.sources.forEach { source ->
                    MergeSourceRow(
                        source = source,
                        color = resolveMergeSourceColor(source.colorIndex, accent),
                        canRemove = state.sources.size > 1,
                        onRemove = { viewModel.removeSource(source.id) },
                    )
                }
                AddSourcePlaylistButton(
                    availableLocal = availableLocalPlaylists,
                    availableRemote = availableRemotePlaylists,
                    selectedIds = state.sources.map { it.id }.toSet(),
                    onAddLocal = viewModel::addLocalPlaylist,
                    onAddRemote = viewModel::addRemotePlaylist,
                )
                HorizontalDivider(color = MeloColors.border.copy(alpha = 0.25f))
                MergeFilterControls(
                    state = state,
                    onUpdateFilters = viewModel::updateFilters,
                    onToggleRemoveDuplicates = viewModel::setRemoveDuplicates,
                    onSelectOrder = viewModel::setOrder,
                    onSelectDestination = viewModel::setDestination,
                    onToggleReviewBeforeMerging = viewModel::setReviewBeforeMerging,
                )
            }

            VerticalDivider(color = MeloColors.border.copy(alpha = 0.25f))

            Column(
                modifier = Modifier.weight(1f).fillMaxHeight().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MergeSearchField(
                        query = state.filters.query,
                        onQueryChange = { q -> viewModel.updateFilters { it.copy(query = q) } },
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = viewModel::selectAllVisible) {
                        Text(stringResource(Res.string.merge_review_select_visible), color = MeloColors.textSecondary)
                    }
                    TextButton(onClick = viewModel::invertVisibleSelection) {
                        Text(stringResource(Res.string.merge_review_invert), color = MeloColors.textSecondary)
                    }
                }

                if (state.lastExcludedCountAnnouncement != null) {
                    Text(
                        text =
                            stringResource(
                                Res.string.merge_review_a11y_excluded,
                                state.lastExcludedCountAnnouncement,
                            ),
                        style = MeloType.labelSmall,
                        color = accent,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }

                MergeDuplicatesBanner(
                    visibleDuplicateCount = state.visibleDuplicateCount,
                    compact = false,
                    onExcludeVisibleDuplicates = viewModel::excludeVisibleDuplicates,
                )

                TrackPickerList(
                    mode =
                        TrackPickerMode.Review(
                            items = rows,
                            onToggleInclude = viewModel::toggleInclude,
                            showSourceNameInline = true,
                            showDuration = true,
                        ),
                    reduceMotion = reduceMotion,
                    contentPadding = PaddingValues(bottom = 12.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
        }

        HorizontalDivider(color = MeloColors.border.copy(alpha = 0.25f))

        MergeFooterBar(
            state = state,
            compact = false,
            onNameChange = viewModel::setMergedName,
            onAppendToSource = { viewModel.appendToPrimarySource(onAppended) },
            onCreatePlaylist = { viewModel.createMergedPlaylist(onCreated) },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CompactMergeReviewContent(
    state: MergeReviewUiState,
    reduceMotion: Boolean,
    viewModel: MergeReviewViewModel,
    onRequestClose: () -> Unit,
    onOpenFilters: () -> Unit,
    onCreated: (MergeExecutionResult, String) -> Unit,
    onAppended: (MergeExecutionResult, String) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val rows = rememberMergeRows(state, accent)
    val filterCount = state.filters.activeFilterCount

    Column(
        modifier = Modifier.fillMaxSize().background(MeloColors.surface0),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(onClick = onRequestClose, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(Res.string.a11y_back),
                    tint = MeloColors.textPrimary,
                )
            }
            Text(
                text = stringResource(Res.string.merge_review_title),
                style = MeloType.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MeloColors.textPrimary,
            )
        }

        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                state.sources.forEach { source ->
                    MergeSourceChip(
                        source = source,
                        color = resolveMergeSourceColor(source.colorIndex, accent),
                        canRemove = state.sources.size > 1,
                        onRemove = { viewModel.removeSource(source.id) },
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MergeSearchField(
                    query = state.filters.query,
                    onQueryChange = { q -> viewModel.updateFilters { it.copy(query = q) } },
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    onClick = onOpenFilters,
                    shape = RoundedCornerShape(999.dp),
                    color = if (filterCount > 0) accent.copy(alpha = 0.16f) else MeloColors.pillSurface,
                    border =
                        BorderStroke(
                            MeloColors.surfaceBorderWidth,
                            if (filterCount > 0) accent else MeloColors.pillBorder,
                        ),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Default.FilterList,
                            contentDescription = null,
                            tint = if (filterCount > 0) accent else MeloColors.textPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text =
                                if (filterCount > 0) {
                                    stringResource(Res.string.merge_review_filter_button_count, filterCount)
                                } else {
                                    stringResource(Res.string.merge_review_filter_button)
                                },
                            style = MeloType.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (filterCount > 0) accent else MeloColors.textPrimary,
                        )
                    }
                }
            }

            MergeDuplicatesBanner(
                visibleDuplicateCount = state.visibleDuplicateCount,
                compact = true,
                onExcludeVisibleDuplicates = viewModel::excludeVisibleDuplicates,
            )

            TrackPickerList(
                mode =
                    TrackPickerMode.Review(
                        items = rows,
                        onToggleInclude = viewModel::toggleInclude,
                        showSourceNameInline = false,
                        showDuration = false,
                    ),
                reduceMotion = reduceMotion,
                contentPadding = PaddingValues(bottom = 12.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }

        HorizontalDivider(color = MeloColors.border.copy(alpha = 0.25f))

        MergeFooterBar(
            state = state,
            compact = true,
            onNameChange = viewModel::setMergedName,
            onAppendToSource = { viewModel.appendToPrimarySource(onAppended) },
            onCreatePlaylist = { viewModel.createMergedPlaylist(onCreated) },
        )
    }
}

@Composable
private fun rememberMergeRows(
    state: MergeReviewUiState,
    fallbackAccent: androidx.compose.ui.graphics.Color,
): List<MergeReviewRowItem> =
    remember(state.visibleEntries, state.excludedRowKeys, fallbackAccent) {
        state.visibleEntries.map { entry ->
            MergeReviewRowItem(
                entry = entry,
                isIncluded = entry.rowKey !in state.excludedRowKeys,
                sourceColor = resolveMergeSourceColor(entry.sourceColorIndex, fallbackAccent),
            )
        }
    }
