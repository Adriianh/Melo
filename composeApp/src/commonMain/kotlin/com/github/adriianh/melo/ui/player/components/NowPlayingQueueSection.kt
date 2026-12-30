@file:Suppress("FunctionNaming", "LongMethod", "CyclomaticComplexMethod", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.player.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_more_options
import com.github.adriianh.melo.resources.a11y_refresh_suggestions
import com.github.adriianh.melo.resources.a11y_reorder
import com.github.adriianh.melo.resources.player_section_now_playing
import com.github.adriianh.melo.resources.player_section_suggestions
import com.github.adriianh.melo.resources.player_section_up_next
import com.github.adriianh.melo.resources.player_suggestions_empty
import com.github.adriianh.melo.ui.components.cards.SuggestionSkeletonCard
import com.github.adriianh.melo.ui.components.cards.SuggestionTrackCard
import com.github.adriianh.melo.ui.components.controls.LocalSwipeRevealGroup
import com.github.adriianh.melo.ui.components.controls.MeloSwipeActions
import com.github.adriianh.melo.ui.components.controls.MeloSwipeableItem
import com.github.adriianh.melo.ui.components.controls.rememberSwipeRevealGroup
import com.github.adriianh.melo.ui.components.track.SongMenuAnchor
import com.github.adriianh.melo.ui.components.track.songMenuRightClick
import com.github.adriianh.melo.ui.player.QueueViewModel
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.PlayerUiState
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingQueueSection(
    state: PlayerUiState,
    activeAccent: Color,
    modifier: Modifier = Modifier,
    queueViewModel: QueueViewModel = koinViewModel(),
    onMoreClick: (Track, Boolean) -> Unit = { _, _ -> },
    onOpenContextMenu: ((Track, Boolean, SongMenuAnchor?) -> Unit)? = null,
    onSwipeQueueItem: (Int) -> Unit = {},
    onSwipeSuggestionItem: (Track) -> Unit = {},
    onPlayNextSuggestionItem: ((Track) -> Unit)? = null,
    onSwipeRight: (Track) -> Unit = {},
    isLiked: (Track) -> Boolean = { false },
) {
    val queueState by queueViewModel.queueState.collectAsState()
    val suggestions by queueViewModel.suggestions.collectAsState()
    val isLoadingSuggestions by queueViewModel.isLoadingSuggestions.collectAsState()

    val upNextTracks =
        remember(queueState.tracks, queueState.currentIndex) {
            if (queueState.currentIndex >= 0 && queueState.currentIndex < queueState.tracks.size) {
                queueState.tracks.drop(queueState.currentIndex + 1)
            } else {
                emptyList()
            }
        }

    val upNextKeys =
        remember(upNextTracks) {
            val counts = mutableMapOf<String, Int>()
            upNextTracks.map { track ->
                val count = counts.getOrPut(track.id) { 0 }
                counts[track.id] = count + 1
                "screen_q_${track.id}_$count"
            }
        }

    val suggestionKeys =
        remember(suggestions) {
            val counts = mutableMapOf<String, Int>()
            suggestions.map { track ->
                val count = counts.getOrPut(track.id) { 0 }
                counts[track.id] = count + 1
                "screen_sugg_${track.id}_$count"
            }
        }

    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    val reorderState =
        rememberReorderableLazyListState(listState) { from, to ->
            val fromRel = upNextKeys.indexOf(from.key)
            val toRel = upNextKeys.indexOf(to.key)
            if (fromRel != -1 && toRel != -1 && fromRel != toRel) {
                val fromAbs = queueState.currentIndex + 1 + fromRel
                val toAbs = queueState.currentIndex + 1 + toRel
                queueViewModel.moveTrack(fromAbs, toAbs)
            }
        }

    val revealGroup = rememberSwipeRevealGroup()
    CompositionLocalProvider(LocalSwipeRevealGroup provides revealGroup) {
        LazyColumn(
            state = listState,
            modifier = modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(
                    stringResource(Res.string.player_section_now_playing).uppercase(),
                    style = MeloType.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = activeAccent,
                    letterSpacing = 1.sp,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(activeAccent.copy(alpha = 0.15f))
                            .border(0.5.dp, activeAccent.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier.size(42.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        MeloAsyncImage(
                            url = state.albumArt,
                            contentDescription = state.title,
                            size = 42.dp,
                            shape = RoundedCornerShape(6.dp),
                        )
                        if (state.isBuffering) {
                            Box(
                                modifier =
                                    Modifier
                                        .matchParentSize()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color.Black.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            state.title,
                            style = MeloType.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MeloColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            state.artist,
                            style = MeloType.labelSmall,
                            color = MeloColors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (upNextTracks.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        stringResource(Res.string.player_section_up_next).uppercase(),
                        style = MeloType.labelSmall,
                        letterSpacing = 1.2.sp,
                        color = MeloColors.textMuted,
                    )
                }

                itemsIndexed(
                    upNextTracks,
                    key = { index, _ -> upNextKeys.getOrElse(index) { "screen_q_$index" } },
                ) { index, track ->
                    val itemKey = upNextKeys.getOrElse(index) { "screen_q_$index" }
                    ReorderableItem(
                        state = reorderState,
                        key = itemKey,
                    ) { isDragging ->
                        MeloSwipeableItem(
                            onSwipeRight = { onSwipeRight(track) },
                            trailingActions =
                                listOf(
                                    MeloSwipeActions.remove() to {
                                        onSwipeQueueItem(queueState.currentIndex + 1 + index)
                                    },
                                ),
                            leadingAction = MeloSwipeActions.like(isLiked(track)),
                        ) {
                            var rowBounds by remember { mutableStateOf<Rect?>(null) }
                            var moreButtonBounds by remember { mutableStateOf<Rect?>(null) }
                            Row(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (isDragging) {
                                                activeAccent.copy(alpha = 0.2f)
                                            } else {
                                                Color.Transparent
                                            },
                                        ).onGloballyPositioned { rowBounds = it.boundsInWindow() }
                                        .songMenuRightClick(
                                            onOpenMenu = { anchor ->
                                                onOpenContextMenu?.invoke(track, true, anchor)
                                                    ?: onMoreClick(track, true)
                                            },
                                        ).combinedClickable(
                                            onClick = { queueViewModel.playTrackInQueue(track) },
                                            onLongClick = {
                                                onOpenContextMenu?.invoke(
                                                    track,
                                                    true,
                                                    rowBounds?.let { SongMenuAnchor.Bounds(it) },
                                                ) ?: onMoreClick(track, true)
                                            },
                                        ).padding(horizontal = 4.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                MeloAsyncImage(
                                    url = track.artworkUrl,
                                    contentDescription = track.title,
                                    size = 36.dp,
                                    shape = RoundedCornerShape(6.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        track.title,
                                        style = MeloType.labelMedium,
                                        color = if (isDragging) activeAccent else MeloColors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        track.artist,
                                        style = MeloType.labelSmall,
                                        color = MeloColors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onOpenContextMenu?.invoke(
                                            track,
                                            true,
                                            moreButtonBounds?.let { SongMenuAnchor.Bounds(it) },
                                        ) ?: onMoreClick(track, true)
                                    },
                                    modifier = Modifier.onGloballyPositioned { moreButtonBounds = it.boundsInWindow() },
                                ) {
                                    Icon(
                                        Icons.Default.MoreVert,
                                        contentDescription = stringResource(Res.string.a11y_more_options),
                                        tint = MeloColors.textMuted,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.DragHandle,
                                    contentDescription = stringResource(Res.string.a11y_reorder),
                                    tint = if (isDragging) activeAccent else MeloColors.textMuted,
                                    modifier =
                                        Modifier
                                            .size(28.dp)
                                            .padding(4.dp)
                                            .draggableHandle(
                                                onDragStarted = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                },
                                            ),
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(Res.string.player_section_suggestions).uppercase(),
                        style = MeloType.labelSmall,
                        letterSpacing = 1.2.sp,
                        color = MeloColors.textMuted,
                    )
                    IconButton(
                        onClick = { queueViewModel.refreshSuggestions() },
                        modifier = Modifier.size(24.dp),
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = stringResource(Res.string.a11y_refresh_suggestions),
                            tint = MeloColors.textMuted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            if (isLoadingSuggestions && suggestions.isEmpty()) {
                items(4) {
                    SuggestionSkeletonCard()
                }
            } else if (suggestions.isEmpty()) {
                item {
                    Text(
                        stringResource(Res.string.player_suggestions_empty),
                        style = MeloType.labelSmall,
                        color = MeloColors.textMuted,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            } else {
                itemsIndexed(
                    suggestions,
                    key = { index, _ -> suggestionKeys.getOrElse(index) { "screen_sugg_$index" } },
                ) { _, track ->
                    MeloSwipeableItem(
                        onSwipeRight = { onSwipeRight(track) },
                        trailingActions =
                            listOf(
                                MeloSwipeActions.queue() to { onSwipeSuggestionItem(track) },
                            ),
                        leadingAction = MeloSwipeActions.like(isLiked(track)),
                        track = track,
                    ) {
                        Box {
                            SuggestionTrackCard(
                                track = track,
                                activeAccent = activeAccent,
                                isCurrent = state.currentTrack?.id == track.id,
                                isPlaying = state.isPlaying && state.currentTrack?.id == track.id,
                                onClick = { queueViewModel.playTrack(track) },
                                onAddClick = {
                                    onPlayNextSuggestionItem?.invoke(track)
                                        ?: queueViewModel.insertTrackNext(track)
                                },
                                onMoreClick = { onMoreClick(track, false) },
                                onOpenContextMenu = { anchor ->
                                    onOpenContextMenu?.invoke(track, false, anchor)
                                        ?: onMoreClick(track, false)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
