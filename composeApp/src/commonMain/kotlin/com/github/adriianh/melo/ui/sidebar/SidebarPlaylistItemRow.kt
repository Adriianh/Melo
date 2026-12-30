@file:OptIn(ExperimentalMaterial3Api::class)
@file:Suppress(
    "CyclomaticComplexMethod",
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.sidebar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.github.adriianh.core.domain.model.MAX_PINNED_PLAYLISTS
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_more_options
import com.github.adriianh.melo.resources.common_action_delete
import com.github.adriianh.melo.resources.entity_menu_merge_playlist
import com.github.adriianh.melo.resources.playlist_batch_deselect
import com.github.adriianh.melo.resources.playlist_batch_select_for_merge
import com.github.adriianh.melo.resources.sidebar_playlist_action_add_queue
import com.github.adriianh.melo.resources.sidebar_playlist_action_edit
import com.github.adriianh.melo.resources.sidebar_playlist_action_pin
import com.github.adriianh.melo.resources.sidebar_playlist_action_play
import com.github.adriianh.melo.resources.sidebar_playlist_action_unpin
import com.github.adriianh.melo.resources.sidebar_playlist_playing_a11y
import com.github.adriianh.melo.resources.sidebar_playlist_reorder_a11y
import com.github.adriianh.melo.ui.components.cards.PlaylistMosaicCover
import com.github.adriianh.melo.ui.components.controls.AnimatedEqualizerBars
import com.github.adriianh.melo.ui.components.drag.LocalTrackDragController
import com.github.adriianh.melo.ui.components.drag.TrackDropTarget
import com.github.adriianh.melo.ui.components.drag.clipBoundsToViewport
import com.github.adriianh.melo.ui.playlist.editor.PlaylistIconGlyph
import com.github.adriianh.melo.ui.playlist.editor.resolvePlaylistAccentColor
import com.github.adriianh.melo.ui.playlist.merge.BatchSelectionIndicator
import com.github.adriianh.melo.ui.playlist.merge.LocalPlaylistBatchSelection
import com.github.adriianh.melo.ui.playlist.merge.SelectedPlaylistRef
import com.github.adriianh.melo.util.LocalMeloColors
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

private val ContextMenuWidth = 216.dp
private val ContextMenuShape = RoundedCornerShape(12.dp)
private val ContextMenuRowShape = RoundedCornerShape(8.dp)
private val LikedMusicGradient =
    Brush.linearGradient(listOf(Color(0xFF6C5CE7), Color(0xFFFF2D55)))

@Composable
internal fun SidebarPlaylistCover(
    entry: SidebarPlaylistEntry,
    size: Dp,
    cornerRadius: Dp,
    isPlaying: Boolean = false,
    showPlayingRing: Boolean = false,
    showReadOnlyOverlay: Boolean = false,
    emphasizeReadOnly: Boolean = false,
) {
    val meloColors = LocalMeloColors.current
    val defaultAccent = MaterialTheme.colorScheme.primary
    val itemAccent = resolvePlaylistAccentColor(entry.accent, defaultAccent)
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(size)
                .then(
                    if (isPlaying && showPlayingRing) {
                        Modifier.border(2.dp, itemAccent, shape).padding(2.dp)
                    } else {
                        Modifier
                    },
                ).clip(shape)
                .then(
                    when {
                        entry.isLikedMusic -> Modifier.background(LikedMusicGradient)
                        !entry.hasCustomCover && entry.icon != null ->
                            Modifier.background(itemAccent.copy(alpha = 0.22f))
                        else -> Modifier.background(meloColors.surface2)
                    },
                ),
    ) {
        when {
            entry.isLikedMusic ->
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.50f),
                )

            entry.hasCustomCover ->
                MeloAsyncImage(
                    url = entry.coverUri,
                    contentDescription = entry.title,
                    size = size,
                    shape = shape,
                )

            entry.icon != null ->
                PlaylistIconGlyph(
                    icon = entry.icon,
                    tint = itemAccent,
                    iconSize = size * 0.54f,
                    emojiSizeSp = (size.value * 0.48f).sp,
                )

            entry.autoArtworks.size > 1 ->
                PlaylistMosaicCover(
                    artworks = entry.autoArtworks,
                    modifier = Modifier.fillMaxSize(),
                    shape = shape,
                )

            entry.autoArtworks.size == 1 ->
                MeloAsyncImage(
                    url = entry.autoArtworks.first(),
                    contentDescription = entry.title,
                    size = size,
                    shape = shape,
                )

            else ->
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                    contentDescription = null,
                    tint = meloColors.textMuted,
                    modifier = Modifier.size(size * 0.52f),
                )
        }

        if (showReadOnlyOverlay) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = if (emphasizeReadOnly) 0.62f else 0.45f)),
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint =
                        if (emphasizeReadOnly) {
                            MaterialTheme.colorScheme.error
                        } else {
                            Color.White.copy(alpha = 0.9f)
                        },
                    modifier = Modifier.size(size * 0.48f),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SidebarPlaylistItemRow(
    entry: SidebarPlaylistEntry,
    isPlaying: Boolean,
    reduceMotion: Boolean,
    userPinnedCount: Int,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    onTogglePin: () -> Unit,
    onAddToQueue: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    compactVertical: Boolean = false,
    dragHandleModifier: Modifier? = null,
    viewportBounds: Rect? = null,
) {
    val meloColors = LocalMeloColors.current
    val defaultAccent = MaterialTheme.colorScheme.primary
    val itemAccent = resolvePlaylistAccentColor(entry.accent, defaultAccent)
    val rowHeight = if (compactVertical) SidebarCompactNavItemHeight else SidebarNavItemHeight
    val coverSize =
        if (compactVertical) SidebarCompactPlaylistCoverExpandedSize else SidebarPlaylistCoverExpandedSize
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    var hasRowFocus by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    val playingLabel = stringResource(Res.string.sidebar_playlist_playing_a11y)
    val moreLabel = stringResource(Res.string.a11y_more_options)
    val reorderLabel = stringResource(Res.string.sidebar_playlist_reorder_a11y)
    val dragController = LocalTrackDragController.current
    val batchSelection = LocalPlaylistBatchSelection.current
    val batchRef =
        remember(entry) {
            SelectedPlaylistRef(
                id = entry.id,
                name = entry.title,
                isLocal = entry.isLocal,
                localPlaylistId = entry.localId,
                isEditable = entry.isEditable && !entry.isLikedMusic,
            )
        }
    val isBatchMode = batchSelection?.isSelectionMode == true
    val isBatchSelected = !entry.isLikedMusic && batchSelection?.isSelected(entry.id) == true
    val acceptsDrop = entry.isLocal || entry.isLikedMusic || entry.isEditable
    val acceptsCollectionDrop = entry.isLocal || (entry.isEditable && !entry.isLikedMusic)
    val dragState = dragController?.state
    val activePayload = dragState?.payload
    val acceptsCurrentDrag =
        if (activePayload?.isCollectionDrag == true) {
            acceptsCollectionDrop && activePayload.collections.any { it.id != entry.id }
        } else {
            acceptsDrop
        }
    val isDragging = dragState?.isDragging == true
    val isDropHovered = dragState?.hoveredTargetId == entry.id
    val isEditableDropHovered = isDropHovered && acceptsCurrentDrag
    val isReadOnlyDropHovered = isDropHovered && !acceptsCurrentDrag
    val isReadOnlyDuringDrag = isDragging && !acceptsCurrentDrag
    val readOnlyColor = MaterialTheme.colorScheme.error
    val targetOwner = remember { Any() }
    var rawBounds by remember { mutableStateOf<Rect?>(null) }

    LaunchedEffect(
        dragController,
        entry.id,
        entry.title,
        acceptsDrop,
        acceptsCollectionDrop,
        rawBounds,
        viewportBounds,
    ) {
        val bounds = rawBounds ?: return@LaunchedEffect
        dragController?.registerTarget(
            target =
                TrackDropTarget(
                    id = entry.id,
                    title = entry.title,
                    boundsInRoot = clipBoundsToViewport(bounds, viewportBounds),
                    acceptsDrop = acceptsDrop,
                    acceptsCollectionDrop = acceptsCollectionDrop,
                    isLocal = entry.isLocal,
                    localPlaylistId = entry.localId,
                    remotePlaylist = entry.remotePlaylist,
                ),
            ownerToken = targetOwner,
        )
    }

    DisposableEffect(dragController, entry.id) {
        onDispose { dragController?.unregisterTarget(entry.id, targetOwner) }
    }

    Box(modifier = modifier.fillMaxWidth()) {
        SidebarTooltip(text = entry.title, anchor = TooltipAnchorPosition.End) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(rowHeight)
                        .alpha(
                            when {
                                isReadOnlyDropHovered -> 0.9f
                                isReadOnlyDuringDrag -> 0.55f
                                else -> 1f
                            },
                        ).onGloballyPositioned { coords ->
                            rawBounds = coords.boundsInRoot()
                        }.clip(SidebarPlaylistRowShape)
                        .background(
                            when {
                                isEditableDropHovered -> itemAccent.copy(alpha = 0.22f)
                                isReadOnlyDropHovered -> readOnlyColor.copy(alpha = 0.12f)
                                isBatchSelected -> defaultAccent.copy(alpha = 0.18f)
                                isPlaying -> itemAccent.copy(alpha = 0.12f)
                                isHovered || menuOpen -> meloColors.textPrimary.copy(alpha = SIDEBAR_HOVER_BG_ALPHA)
                                else -> Color.Transparent
                            },
                        ).then(
                            when {
                                isEditableDropHovered -> Modifier.border(1.5.dp, itemAccent, SidebarPlaylistRowShape)
                                isReadOnlyDropHovered ->
                                    Modifier.border(1.dp, readOnlyColor.copy(alpha = 0.55f), SidebarPlaylistRowShape)
                                else -> Modifier
                            },
                        ).sidebarFocusRing(isFocused, itemAccent, SidebarPlaylistRowShape)
                        .onFocusChanged { hasRowFocus = it.hasFocus }
                        .hoverable(interactionSource)
                        .pointerInput(entry.id) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                                        menuOpen = true
                                    }
                                }
                            }
                        }.onPreviewKeyEvent { ev ->
                            if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            when {
                                ev.key == Key.Menu || (ev.key == Key.F10 && ev.isShiftPressed) -> {
                                    menuOpen = true
                                    true
                                }
                                ev.key == Key.Enter -> {
                                    onOpen()
                                    true
                                }
                                else -> false
                            }
                        }.semantics {
                            if (isPlaying) stateDescription = playingLabel
                        }.combinedClickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = {
                                if (!entry.isLikedMusic && isBatchMode) {
                                    batchSelection.toggle(batchRef)
                                } else {
                                    onOpen()
                                }
                            },
                            onLongClick =
                                if (!entry.isLikedMusic && batchSelection != null) {
                                    { batchSelection.toggle(batchRef) }
                                } else {
                                    null
                                },
                        ).padding(start = 8.dp, end = 4.dp),
            ) {
                if (dragHandleModifier != null && !isBatchMode) {
                    Icon(
                        imageVector = Icons.Default.DragIndicator,
                        contentDescription = reorderLabel,
                        tint = meloColors.textMuted,
                        modifier = dragHandleModifier.size(16.dp),
                    )
                }

                SidebarPlaylistCover(
                    entry = entry,
                    size = coverSize,
                    cornerRadius = 6.dp,
                    isPlaying = isPlaying,
                    showReadOnlyOverlay = isReadOnlyDuringDrag,
                    emphasizeReadOnly = isReadOnlyDropHovered,
                )

                Text(
                    text = entry.title,
                    style = MeloType.body.copy(fontSize = 14.sp),
                    fontWeight = if (isPlaying) FontWeight.SemiBold else FontWeight.Normal,
                    color =
                        when {
                            isPlaying -> itemAccent
                            isHovered -> meloColors.textPrimary
                            else -> meloColors.textSecondary
                        },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                if (isPlaying && !isBatchMode) {
                    if (reduceMotion) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = playingLabel,
                            tint = itemAccent,
                            modifier = Modifier.size(16.dp),
                        )
                    } else {
                        AnimatedEqualizerBars(accentColor = itemAccent)
                    }
                }

                if (isBatchMode && !entry.isLikedMusic) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(32.dp),
                    ) {
                        BatchSelectionIndicator(isSelected = isBatchSelected, iconSize = 20.dp)
                    }
                } else if (isHovered || hasRowFocus || menuOpen) {
                    val moreInteraction = remember { MutableInteractionSource() }
                    val isMoreFocused by moreInteraction.collectIsFocusedAsState()
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .sidebarFocusRing(isMoreFocused, itemAccent, RoundedCornerShape(8.dp))
                                .semantics { contentDescription = moreLabel }
                                .clickable(
                                    interactionSource = moreInteraction,
                                    indication = null,
                                    role = Role.Button,
                                ) { menuOpen = true },
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = null,
                            tint = meloColors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        if (menuOpen) {
            SidebarPlaylistContextMenu(
                entry = entry,
                canPinMore = userPinnedCount < MAX_PINNED_PLAYLISTS,
                onDismiss = { menuOpen = false },
                onPlay = {
                    menuOpen = false
                    onPlay()
                },
                onTogglePin = {
                    menuOpen = false
                    onTogglePin()
                },
                onAddToQueue = {
                    menuOpen = false
                    onAddToQueue()
                },
                onEdit = {
                    menuOpen = false
                    onEdit()
                },
                onDelete = {
                    menuOpen = false
                    onDelete()
                },
                isBatchSelected = isBatchSelected,
                onToggleBatchSelect =
                    if (!entry.isLikedMusic && batchSelection != null) {
                        {
                            menuOpen = false
                            batchSelection.toggle(batchRef)
                        }
                    } else {
                        null
                    },
                onMergeWith =
                    if (!entry.isLikedMusic && batchSelection != null) {
                        {
                            menuOpen = false
                            batchSelection.openMergeWithSingle(batchRef)
                        }
                    } else {
                        null
                    },
            )
        }
    }
}

@Composable
private fun SidebarPlaylistContextMenu(
    entry: SidebarPlaylistEntry,
    canPinMore: Boolean,
    onDismiss: () -> Unit,
    onPlay: () -> Unit,
    onTogglePin: () -> Unit,
    onAddToQueue: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    isBatchSelected: Boolean = false,
    onToggleBatchSelect: (() -> Unit)? = null,
    onMergeWith: (() -> Unit)? = null,
) {
    val meloColors = LocalMeloColors.current
    val density = LocalDensity.current
    val marginPx = with(density) { 8.dp.roundToPx() }
    val positionProvider = remember(marginPx) { PlaylistPopupPositionProvider(marginPx) }
    val popupSurface = if (meloColors.isDark) meloColors.menuPopupSurface else meloColors.surface1
    val popupBorder = if (meloColors.isDark) meloColors.menuPopupBorder else meloColors.borderStrong
    val dividerColor = if (meloColors.isDark) meloColors.menuDivider else meloColors.border
    val destructiveColor =
        if (meloColors.isDark) meloColors.menuDestructive else MaterialTheme.colorScheme.error

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true, dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        Surface(
            modifier = Modifier.width(ContextMenuWidth),
            shape = ContextMenuShape,
            color = popupSurface,
            border = BorderStroke(1.dp, popupBorder),
            shadowElevation = 12.dp,
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                PlaylistMenuRow(
                    label = stringResource(Res.string.sidebar_playlist_action_play),
                    icon = Icons.Default.PlayArrow,
                    contentColor = meloColors.textPrimary,
                    iconTint = meloColors.textSecondary,
                    onClick = onPlay,
                )
                if (!entry.isLikedMusic) {
                    val pinEnabled = entry.isPinned || canPinMore
                    PlaylistMenuRow(
                        label =
                            stringResource(
                                if (entry.isPinned) {
                                    Res.string.sidebar_playlist_action_unpin
                                } else {
                                    Res.string.sidebar_playlist_action_pin
                                },
                            ),
                        icon = Icons.Default.PushPin,
                        contentColor = meloColors.textPrimary,
                        iconTint = meloColors.textSecondary,
                        enabled = pinEnabled,
                        onClick = onTogglePin,
                    )
                }
                PlaylistMenuRow(
                    label = stringResource(Res.string.sidebar_playlist_action_add_queue),
                    icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                    contentColor = meloColors.textPrimary,
                    iconTint = meloColors.textSecondary,
                    onClick = onAddToQueue,
                )
                if (!entry.isLikedMusic) {
                    PlaylistMenuRow(
                        label = stringResource(Res.string.sidebar_playlist_action_edit),
                        icon = Icons.Default.Edit,
                        contentColor = meloColors.textPrimary,
                        iconTint = meloColors.textSecondary,
                        onClick = onEdit,
                    )
                }
                if (onMergeWith != null) {
                    PlaylistMenuRow(
                        label = stringResource(Res.string.entity_menu_merge_playlist),
                        icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                        contentColor = meloColors.textPrimary,
                        iconTint = MaterialTheme.colorScheme.primary,
                        onClick = onMergeWith,
                    )
                }
                if (onToggleBatchSelect != null) {
                    PlaylistMenuRow(
                        label =
                            stringResource(
                                if (isBatchSelected) {
                                    Res.string.playlist_batch_deselect
                                } else {
                                    Res.string.playlist_batch_select_for_merge
                                },
                            ),
                        icon = Icons.Default.Checklist,
                        contentColor = meloColors.textPrimary,
                        iconTint = MaterialTheme.colorScheme.primary,
                        onClick = onToggleBatchSelect,
                    )
                }
                if (!entry.isLikedMusic && entry.isEditable) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = dividerColor,
                    )
                    PlaylistMenuRow(
                        label = stringResource(Res.string.common_action_delete),
                        icon = Icons.Default.DeleteOutline,
                        contentColor = destructiveColor,
                        iconTint = destructiveColor,
                        onClick = onDelete,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaylistMenuRow(
    label: String,
    icon: ImageVector,
    contentColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    val meloColors = LocalMeloColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val hoverColor =
        if (meloColors.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp)
                .heightIn(min = 36.dp)
                .alpha(if (enabled) 1f else 0.42f)
                .clip(ContextMenuRowShape)
                .background(if (isHovered && enabled) hoverColor else Color.Transparent)
                .hoverable(interactionSource)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 7.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = MeloType.body.copy(fontSize = 13.5.sp),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private class PlaylistPopupPositionProvider(
    private val marginPx: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val rightX = anchorBounds.right + marginPx
        val x =
            if (rightX + popupContentSize.width + marginPx <= windowSize.width) {
                rightX
            } else {
                (anchorBounds.right - popupContentSize.width)
                    .coerceIn(marginPx, (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx))
            }
        val y =
            anchorBounds.top.coerceIn(
                marginPx,
                (windowSize.height - popupContentSize.height - marginPx).coerceAtLeast(marginPx),
            )
        return IntOffset(x, y)
    }
}
