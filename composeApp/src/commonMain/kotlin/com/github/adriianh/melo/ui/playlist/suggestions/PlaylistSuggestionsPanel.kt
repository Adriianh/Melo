@file:Suppress("FunctionNaming", "LongMethod", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.playlist.suggestions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.Suggestion
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.playlist_suggestions_a11y_added
import com.github.adriianh.melo.resources.playlist_suggestions_a11y_close
import com.github.adriianh.melo.resources.playlist_suggestions_a11y_collapse
import com.github.adriianh.melo.resources.playlist_suggestions_a11y_expand
import com.github.adriianh.melo.resources.playlist_suggestions_empty_result
import com.github.adriianh.melo.resources.playlist_suggestions_panel_subtitle
import com.github.adriianh.melo.resources.playlist_suggestions_panel_title
import com.github.adriianh.melo.resources.playlist_suggestions_refresh
import com.github.adriianh.melo.resources.playlist_suggestions_title
import com.github.adriianh.melo.ui.components.picker.SuggestTrackPickerRow
import com.github.adriianh.melo.ui.components.picker.SuggestionPickerItem
import com.github.adriianh.melo.ui.components.picker.TrackPickerList
import com.github.adriianh.melo.ui.components.picker.TrackPickerMode
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
fun SuggestionsToggleButton(
    isOpen: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (isOpen) accent.copy(alpha = 0.16f) else MeloColors.surface1,
        border =
            BorderStroke(
                width = 1.dp,
                color = if (isOpen) accent else MeloColors.borderStrong,
            ),
        modifier = modifier.defaultMinSize(minHeight = 44.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = if (isOpen) accent else MeloColors.textPrimary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(Res.string.playlist_suggestions_title),
                style = MeloType.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (isOpen) accent else MeloColors.textPrimary,
            )
        }
    }
}

@Composable
fun PlaylistSuggestionsSidePanel(
    state: PlaylistSuggestionsUiState,
    playingTrackId: String?,
    reduceMotion: Boolean,
    onRefresh: () -> Unit,
    onClose: () -> Unit,
    onPreviewTrack: (Track) -> Unit,
    onAddSuggestion: (Suggestion) -> Unit,
    onUndoAdd: (Suggestion) -> Unit,
    onDismissSuggestion: (Suggestion) -> Unit,
    modifier: Modifier = Modifier,
    panelWidth: Dp = 360.dp,
) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(16.dp)
    val bgColor =
        if (MeloColors.reduceTransparency) {
            MeloColors.surface1
        } else {
            MeloColors.glassSurface.copy(alpha = 0.92f)
        }

    Column(
        modifier =
            modifier
                .width(panelWidth)
                .fillMaxHeight()
                .clip(shape)
                .background(bgColor)
                .border(1.dp, MeloColors.border.copy(alpha = 0.35f), shape)
                .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(Res.string.playlist_suggestions_panel_title),
                style = MeloType.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MeloColors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onRefresh, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(Res.string.playlist_suggestions_refresh),
                    tint = MeloColors.textSecondary,
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(Res.string.playlist_suggestions_a11y_close),
                    tint = MeloColors.textSecondary,
                )
            }
        }

        Text(
            text = stringResource(Res.string.playlist_suggestions_panel_subtitle),
            style = MeloType.labelSmall,
            color = MeloColors.textSecondary,
        )

        if (state.lastAddedTitle != null) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(Res.string.playlist_suggestions_a11y_added, state.lastAddedTitle),
                style = MeloType.labelSmall,
                color = accent,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }

        Spacer(Modifier.height(12.dp))

        when {
            state.isLoading && state.suggestions.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = accent, modifier = Modifier.size(28.dp))
                }
            }

            state.suggestions.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(Res.string.playlist_suggestions_empty_result),
                        style = MeloType.body,
                        color = MeloColors.textMuted,
                    )
                }
            }

            else -> {
                val items =
                    state.suggestions.map { suggestion ->
                        SuggestionPickerItem(
                            suggestion = suggestion,
                            formattedReason = formatSuggestionReason(suggestion),
                            isAddedUndo = suggestion.track.id in state.addedUndoTrackIds,
                        )
                    }
                TrackPickerList(
                    mode =
                        TrackPickerMode.Suggest(
                            items = items,
                            playingTrackId = playingTrackId,
                            onPreviewClick = onPreviewTrack,
                            onAddClick = onAddSuggestion,
                            onUndoAddClick = onUndoAdd,
                            onDismissClick = onDismissSuggestion,
                            showReasonAsChip = false,
                            showDuration = false,
                        ),
                    reduceMotion = reduceMotion,
                    contentPadding = PaddingValues(bottom = 16.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
fun PlaylistSuggestionsCollapsibleSection(
    state: PlaylistSuggestionsUiState,
    playingTrackId: String?,
    onToggleExpanded: () -> Unit,
    onRefresh: () -> Unit,
    onPreviewTrack: (Track) -> Unit,
    onAddSuggestion: (Suggestion) -> Unit,
    onUndoAdd: (Suggestion) -> Unit,
    onDismissSuggestion: (Suggestion) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        modifier = modifier.fillMaxWidth().padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(Res.string.playlist_suggestions_title),
                style = MeloType.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MeloColors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onRefresh, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = stringResource(Res.string.playlist_suggestions_refresh),
                    tint = MeloColors.textSecondary,
                )
            }
            IconButton(onClick = onToggleExpanded, modifier = Modifier.size(44.dp)) {
                Icon(
                    imageVector = if (state.isCompactExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription =
                        stringResource(
                            if (state.isCompactExpanded) {
                                Res.string.playlist_suggestions_a11y_collapse
                            } else {
                                Res.string.playlist_suggestions_a11y_expand
                            },
                        ),
                    tint = MeloColors.textSecondary,
                )
            }
        }

        if (state.lastAddedTitle != null) {
            Text(
                text = stringResource(Res.string.playlist_suggestions_a11y_added, state.lastAddedTitle),
                style = MeloType.labelSmall,
                color = accent,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }

        if (state.isCompactExpanded) {
            when {
                state.isLoading && state.suggestions.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = accent, modifier = Modifier.size(24.dp))
                    }
                }

                state.suggestions.isEmpty() -> {
                    Text(
                        text = stringResource(Res.string.playlist_suggestions_empty_result),
                        style = MeloType.labelSmall,
                        color = MeloColors.textMuted,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }

                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        state.suggestions.forEach { suggestion ->
                            val reasonText = formatSuggestionReason(suggestion)
                            SuggestTrackPickerRow(
                                item =
                                    SuggestionPickerItem(
                                        suggestion = suggestion,
                                        formattedReason = reasonText,
                                        isAddedUndo = suggestion.track.id in state.addedUndoTrackIds,
                                    ),
                                isPlaying = playingTrackId == suggestion.track.id,
                                showReasonAsChip = false,
                                showDuration = false,
                                onPreviewClick = { onPreviewTrack(suggestion.track) },
                                onAddClick = { onAddSuggestion(suggestion) },
                                onUndoAddClick = { onUndoAdd(suggestion) },
                                onDismissClick = { onDismissSuggestion(suggestion) },
                            )
                        }
                    }
                }
            }
        }
    }
}
