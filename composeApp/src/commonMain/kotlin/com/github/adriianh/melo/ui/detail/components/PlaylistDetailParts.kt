@file:Suppress("ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.detail.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_deselect_all
import com.github.adriianh.melo.resources.a11y_more_options
import com.github.adriianh.melo.resources.a11y_reorder_track
import com.github.adriianh.melo.resources.a11y_select_all
import com.github.adriianh.melo.resources.common_action_cancel
import com.github.adriianh.melo.resources.common_action_delete
import com.github.adriianh.melo.resources.common_action_rename
import com.github.adriianh.melo.resources.common_action_save
import com.github.adriianh.melo.resources.detail_menu_add_all_to_local_playlist
import com.github.adriianh.melo.resources.detail_menu_merge_playlist
import com.github.adriianh.melo.resources.detail_menu_select_tracks
import com.github.adriianh.melo.resources.library_playlist_delete_confirm
import com.github.adriianh.melo.resources.library_playlist_delete_title
import com.github.adriianh.melo.resources.library_playlist_rename_placeholder
import com.github.adriianh.melo.resources.library_playlist_rename_title
import com.github.adriianh.melo.resources.merge_review_direct_shortcut
import com.github.adriianh.melo.ui.components.controls.MeloSwipeActions
import com.github.adriianh.melo.ui.components.controls.MeloSwipeableItem
import com.github.adriianh.melo.ui.components.track.TrackRow
import com.github.adriianh.melo.ui.playlist.suggestions.SuggestionsToggleButton
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.ReorderableLazyListState

@Composable
fun RenamePlaylistDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var newName by remember(currentName) { mutableStateOf(currentName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(Res.string.library_playlist_rename_title),
                style = MeloType.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                placeholder = { Text(stringResource(Res.string.library_playlist_rename_placeholder)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors =
                    OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MeloColors.border,
                        focusedTextColor = MeloColors.textPrimary,
                        unfocusedTextColor = MeloColors.textPrimary,
                        cursorColor = MaterialTheme.colorScheme.primary,
                    ),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newName.isNotBlank()) onConfirm(newName.trim())
                },
                enabled = newName.isNotBlank(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) {
                Text(stringResource(Res.string.common_action_save), style = MeloType.labelMedium)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.common_action_cancel), color = MeloColors.textSecondary)
            }
        },
        containerColor = MeloColors.surface1,
    )
}

@Composable
fun DeletePlaylistDialog(
    playlistName: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(Res.string.library_playlist_delete_title),
                style = MeloType.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Text(
                stringResource(Res.string.library_playlist_delete_confirm, playlistName),
                style = MeloType.body,
                color = MeloColors.textSecondary,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            ) {
                Text(
                    stringResource(Res.string.common_action_delete),
                    style = MeloType.labelMedium,
                    color = MaterialTheme.colorScheme.onError,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.common_action_cancel), color = MeloColors.textSecondary)
            }
        },
        containerColor = MeloColors.surface1,
    )
}

@Composable
fun PlaylistTopBarActions(
    isSelectionMode: Boolean,
    selectedCount: Int,
    totalCount: Int,
    isCustomPlaylist: Boolean,
    accentColor: Color,
    onToggleSelectAll: () -> Unit,
    onRenameRequest: () -> Unit,
    onDeleteRequest: () -> Unit,
    onAddAllToPlaylist: () -> Unit,
    onMergeDirectRequest: (() -> Unit)? = null,
    showSuggestionsToggle: Boolean = false,
    isSuggestionsOpen: Boolean = false,
    onToggleSuggestions: (() -> Unit)? = null,
    onStartSelection: () -> Unit,
) {
    if (isSelectionMode) {
        val isAllSelected = selectedCount == totalCount
        IconButton(onClick = onToggleSelectAll) {
            Icon(
                Icons.Default.SelectAll,
                contentDescription =
                    stringResource(
                        if (isAllSelected) Res.string.a11y_deselect_all else Res.string.a11y_select_all,
                    ),
                tint = if (isAllSelected) accentColor else MeloColors.textPrimary,
            )
        }
    } else if (totalCount > 0) {
        if (showSuggestionsToggle && onToggleSuggestions != null) {
            SuggestionsToggleButton(
                isOpen = isSuggestionsOpen,
                onClick = onToggleSuggestions,
            )
        }
        var showMenu by remember { mutableStateOf(false) }
        Box {
            IconButton(onClick = { showMenu = true }) {
                Icon(
                    Icons.Default.MoreVert,
                    contentDescription = stringResource(Res.string.a11y_more_options),
                    tint = MeloColors.textPrimary,
                )
            }
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                modifier = Modifier.background(MeloColors.surface1),
            ) {
                if (isCustomPlaylist) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.common_action_rename), style = MeloType.body) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = null,
                                tint = MeloColors.textPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            showMenu = false
                            onRenameRequest()
                        },
                    )
                } else {
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(Res.string.detail_menu_add_all_to_local_playlist),
                                style = MeloType.body,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.AutoMirrored.Filled.PlaylistAdd,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            showMenu = false
                            onAddAllToPlaylist()
                        },
                    )
                }
                if (isCustomPlaylist) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(Res.string.detail_menu_merge_playlist),
                                style = MeloType.body,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.AutoMirrored.Filled.PlaylistAdd,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            showMenu = false
                            onAddAllToPlaylist()
                        },
                    )
                }
                if (onMergeDirectRequest != null) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(Res.string.merge_review_direct_shortcut),
                                style = MeloType.body,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.AutoMirrored.Filled.PlaylistAdd,
                                contentDescription = null,
                                tint = MeloColors.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            showMenu = false
                            onMergeDirectRequest()
                        },
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.detail_menu_select_tracks), style = MeloType.body) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Checklist,
                            contentDescription = null,
                            tint = MeloColors.textPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    onClick = {
                        showMenu = false
                        onStartSelection()
                    },
                )
                if (isCustomPlaylist) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(Res.string.common_action_delete),
                                style = MeloType.body,
                                color = MaterialTheme.colorScheme.error,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        onClick = {
                            showMenu = false
                            onDeleteRequest()
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun LazyItemScope.ReorderablePlaylistTrackItem(
    song: Track,
    index: Int,
    reorderState: ReorderableLazyListState,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isDownloaded: Boolean,
    isDownloading: Boolean,
    downloadProgress: Float,
    itemKey: Any,
    accentColor: Color,
    activeAccent: Color,
    onSelectionToggle: () -> Unit,
    onLongPress: () -> Unit,
    onPlay: () -> Unit,
    onMoreClick: (() -> Unit)?,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit,
    swipeRightIcon: ImageVector,
    isQueued: Boolean = false,
    onRemoveFromQueue: (() -> Unit)? = null,
    isEnabled: Boolean = true,
) {
    ReorderableItem(
        state = reorderState,
        key = itemKey,
        modifier = Modifier.fillMaxWidth(),
    ) { isDragging ->
        val bgColor = playlistItemBg(isDragging, isSelected, isCurrent, accentColor, activeAccent)
        MeloSwipeableItem(
            onSwipeRight = { onSwipeRight() },
            trailingActions =
                MeloSwipeActions.queueTrailingActions(
                    isQueued = isQueued,
                    onQueue = { onSwipeLeft() },
                    onRemove = onRemoveFromQueue,
                ),
            leadingAction = MeloSwipeActions.like(isLiked = swipeRightIcon == Icons.Default.HeartBroken),
            enabled = !isSelectionMode && isEnabled,
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(bgColor),
            ) {
                TrackRow(
                    track = song,
                    trackNumber = index + 1,
                    isCurrent = isCurrent,
                    isPlaying = isPlaying,
                    isEnabled = isEnabled,
                    isDownloaded = isDownloaded,
                    isDownloading = isDownloading,
                    downloadProgress = downloadProgress,
                    isSelectionMode = isSelectionMode,
                    isSelected = isSelected,
                    onSelectionToggle = onSelectionToggle,
                    onLongClick = onLongPress,
                    onClick = {
                        if (isEnabled && !isDownloading) {
                            onPlay()
                        }
                    },
                    onMoreClick = onMoreClick,
                    dragHandle =
                        if (isSelectionMode) {
                            null
                        } else {
                            { reorderDragHandle(isDragging, activeAccent) }
                        },
                )
            }
        }
    }
}

private fun playlistItemBg(
    isDragging: Boolean,
    isSelected: Boolean,
    isCurrent: Boolean,
    accentColor: Color,
    activeAccent: Color,
): Color =
    when {
        isDragging -> activeAccent.copy(alpha = 0.25f)
        isSelected -> accentColor.copy(alpha = 0.18f)
        isCurrent -> accentColor.copy(alpha = 0.15f)
        else -> Color.Transparent
    }

@Composable
private fun ReorderableCollectionItemScope.reorderDragHandle(
    isDragging: Boolean,
    activeAccent: Color,
) {
    Icon(
        imageVector = Icons.Default.DragHandle,
        contentDescription = stringResource(Res.string.a11y_reorder_track),
        tint = if (isDragging) activeAccent else MeloColors.textMuted,
        modifier =
            Modifier
                .size(32.dp)
                .padding(6.dp)
                .draggableHandle(),
    )
}
