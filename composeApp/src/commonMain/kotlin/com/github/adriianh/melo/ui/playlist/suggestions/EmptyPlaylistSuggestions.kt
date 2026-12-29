@file:Suppress("FunctionNaming", "LongMethod", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.playlist.suggestions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.Suggestion
import com.github.adriianh.core.domain.model.SuggestionSeed
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.playlist_suggestions_a11y_added
import com.github.adriianh.melo.resources.playlist_suggestions_empty_result
import com.github.adriianh.melo.resources.playlist_suggestions_empty_subtitle
import com.github.adriianh.melo.resources.playlist_suggestions_empty_title
import com.github.adriianh.melo.resources.playlist_suggestions_refresh
import com.github.adriianh.melo.resources.playlist_suggestions_seed_likes
import com.github.adriianh.melo.resources.playlist_suggestions_seed_most_played
import com.github.adriianh.melo.resources.playlist_suggestions_seed_online
import com.github.adriianh.melo.resources.playlist_suggestions_seed_tags
import com.github.adriianh.melo.ui.components.picker.SuggestTrackPickerRow
import com.github.adriianh.melo.ui.components.picker.SuggestionPickerItem
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.rememberMeloWindowSizeClass
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmptyPlaylistSuggestionsSection(
    state: PlaylistSuggestionsUiState,
    playingTrackId: String?,
    onSelectSeed: (SuggestionSeed) -> Unit,
    onRefresh: () -> Unit,
    onPreviewTrack: (Track) -> Unit,
    onAddSuggestion: (Suggestion) -> Unit,
    onUndoAdd: (Suggestion) -> Unit,
    onDismissSuggestion: (Suggestion) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val isCompact = rememberMeloWindowSizeClass().isCompact

    Column(
        modifier = modifier.fillMaxWidth().padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.lastAddedTitle != null) {
            Text(
                text = stringResource(Res.string.playlist_suggestions_a11y_added, state.lastAddedTitle),
                style = MeloType.labelSmall,
                color = accent,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(Res.string.playlist_suggestions_empty_title),
                    style = MeloType.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MeloColors.textPrimary,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(Res.string.playlist_suggestions_empty_subtitle),
                    style = MeloType.labelSmall,
                    color = MeloColors.textSecondary,
                )
            }
            RefreshPillButton(onClick = onRefresh)
        }

        val seedOptions =
            listOf(
                SuggestionSeed.TAGS to stringResource(Res.string.playlist_suggestions_seed_tags),
                SuggestionSeed.LIKES to stringResource(Res.string.playlist_suggestions_seed_likes),
                SuggestionSeed.MOST_PLAYED to stringResource(Res.string.playlist_suggestions_seed_most_played),
                SuggestionSeed.ONLINE to stringResource(Res.string.playlist_suggestions_seed_online),
            )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            seedOptions.forEach { (seed, label) ->
                val selected = state.selectedSeed == seed
                Surface(
                    onClick = { onSelectSeed(seed) },
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) accent.copy(alpha = 0.16f) else MeloColors.pillSurface,
                    border =
                        BorderStroke(
                            width = MeloColors.surfaceBorderWidth,
                            color = if (selected) accent else MeloColors.pillBorder,
                        ),
                    modifier = Modifier.defaultMinSize(minHeight = 40.dp),
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style =
                                MeloType.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                ),
                            color = if (selected) accent else MeloColors.textSecondary,
                        )
                    }
                }
            }
        }

        when {
            state.isLoading && state.suggestions.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = accent, modifier = Modifier.size(28.dp))
                }
            }

            state.suggestions.isEmpty() -> {
                Text(
                    text = stringResource(Res.string.playlist_suggestions_empty_result),
                    style = MeloType.body,
                    color = MeloColors.textMuted,
                    modifier = Modifier.padding(vertical = 16.dp),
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
                            showReasonAsChip = !isCompact,
                            showDuration = !isCompact,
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

@Composable
private fun RefreshPillButton(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = MeloColors.pillSurface,
        border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.pillBorder),
        modifier = Modifier.defaultMinSize(minHeight = 44.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = null,
                tint = MeloColors.textPrimary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(Res.string.playlist_suggestions_refresh),
                style = MeloType.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = MeloColors.textPrimary,
            )
        }
    }
}
