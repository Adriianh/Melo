@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.components.picker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.MergeTrackEntry
import com.github.adriianh.core.domain.model.Suggestion
import com.github.adriianh.core.domain.model.Track

data class SuggestionPickerItem(
    val suggestion: Suggestion,
    val formattedReason: String,
    val isAddedUndo: Boolean = false,
)

data class MergeReviewRowItem(
    val entry: MergeTrackEntry,
    val isIncluded: Boolean,
    val sourceColor: Color,
)

sealed interface TrackPickerMode {
    data class Suggest(
        val items: List<SuggestionPickerItem>,
        val playingTrackId: String?,
        val onPreviewClick: (Track) -> Unit,
        val onAddClick: (Suggestion) -> Unit,
        val onUndoAddClick: (Suggestion) -> Unit,
        val onDismissClick: (Suggestion) -> Unit,
        val showReasonAsChip: Boolean = false,
        val showDuration: Boolean = false,
    ) : TrackPickerMode

    data class Review(
        val items: List<MergeReviewRowItem>,
        val onToggleInclude: (rowKey: String) -> Unit,
        val showSourceNameInline: Boolean = true,
        val showDuration: Boolean = true,
    ) : TrackPickerMode
}

@Composable
fun TrackPickerList(
    mode: TrackPickerMode,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    reduceMotion: Boolean = false,
    headerContent: (LazyListScope.() -> Unit)? = null,
    footerContent: (LazyListScope.() -> Unit)? = null,
) {
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        headerContent?.invoke(this)
        when (mode) {
            is TrackPickerMode.Suggest -> {
                items(
                    items = mode.items,
                    key = { "suggest_${it.suggestion.track.id}" },
                ) { item ->
                    val itemMod = if (reduceMotion) Modifier else Modifier.animateItem()
                    SuggestTrackPickerRow(
                        item = item,
                        isPlaying = mode.playingTrackId == item.suggestion.track.id,
                        showReasonAsChip = mode.showReasonAsChip,
                        showDuration = mode.showDuration,
                        onPreviewClick = { mode.onPreviewClick(item.suggestion.track) },
                        onAddClick = { mode.onAddClick(item.suggestion) },
                        onUndoAddClick = { mode.onUndoAddClick(item.suggestion) },
                        onDismissClick = { mode.onDismissClick(item.suggestion) },
                        modifier = itemMod,
                    )
                }
            }

            is TrackPickerMode.Review -> {
                items(
                    items = mode.items,
                    key = { it.entry.rowKey },
                ) { item ->
                    val itemMod = if (reduceMotion) Modifier else Modifier.animateItem()
                    ReviewTrackPickerRow(
                        item = item,
                        showSourceNameInline = mode.showSourceNameInline,
                        showDuration = mode.showDuration,
                        onToggleInclude = { mode.onToggleInclude(item.entry.rowKey) },
                        modifier = itemMod,
                    )
                }
            }
        }
        footerContent?.invoke(this)
    }
}
