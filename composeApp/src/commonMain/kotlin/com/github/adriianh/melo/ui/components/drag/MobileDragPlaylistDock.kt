@file:Suppress("FunctionNaming", "LongMethod", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.components.drag

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.mobile_drag_drop_on_playlist
import com.github.adriianh.melo.resources.mobile_drag_drop_to_merge
import com.github.adriianh.melo.resources.mobile_drag_no_editable_playlists
import com.github.adriianh.melo.resources.sidebar_liked_music
import com.github.adriianh.melo.ui.SidebarViewModel
import com.github.adriianh.melo.ui.playlist.editor.resolvePlaylistAccentColor
import com.github.adriianh.melo.ui.sidebar.SidebarPlaylistCover
import com.github.adriianh.melo.ui.sidebar.SidebarPlaylistEntry
import com.github.adriianh.melo.ui.sidebar.buildSidebarPlaylistSections
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

private val DockShape = RoundedCornerShape(18.dp)
private val ChipShape = RoundedCornerShape(12.dp)

@Composable
internal fun MobileDragPlaylistDock(
    controller: TrackDragController,
    sidebarViewModel: SidebarViewModel,
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    val dragState = controller.state
    val payload = dragState.payload
    val isCollectionDrag = payload?.isCollectionDrag == true
    val sidebarState by sidebarViewModel.uiState.collectAsState()
    val likedMusicTitle = stringResource(Res.string.sidebar_liked_music)
    val accent = MaterialTheme.colorScheme.primary
    val haptic = LocalHapticFeedback.current

    val editableEntries =
        remember(
            sidebarState.localPlaylists,
            sidebarState.playlists,
            sidebarState.remoteIdentities,
            sidebarState.isLoggedIn,
            sidebarState.hasLocalLikes,
            sidebarState.sort,
            sidebarState.customOrderIds,
            likedMusicTitle,
            payload,
        ) {
            val sections =
                buildSidebarPlaylistSections(
                    localPlaylists = sidebarState.localPlaylists,
                    remotePlaylists = sidebarState.playlists,
                    remoteIdentities = sidebarState.remoteIdentities,
                    isLoggedIn = sidebarState.isLoggedIn,
                    hasLocalLikes = sidebarState.hasLocalLikes,
                    likedMusicTitle = likedMusicTitle,
                    sort = sidebarState.sort,
                    customOrderIds = sidebarState.customOrderIds,
                    filterQuery = "",
                )
            sections.allOrdered.filter { entry ->
                if (payload?.isCollectionDrag == true) {
                    val canMerge = entry.isLocal || (entry.isEditable && !entry.isLikedMusic)
                    canMerge && payload.collections.any { it.id != entry.id }
                } else {
                    entry.isLocal || entry.isLikedMusic || entry.isEditable
                }
            }
        }

    LaunchedEffect(dragState.hoveredTargetId, dragState.hoveredTargetAcceptsDrop) {
        if (visible && dragState.hoveredTargetId != null && dragState.hoveredTargetAcceptsDrop) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        ) {
            MobileDragPlaylistDockCard(
                controller = controller,
                entries = editableEntries,
                isCollectionDrag = isCollectionDrag,
                accent = accent,
            )
        }
    }
}

@Composable
private fun MobileDragPlaylistDockCard(
    controller: TrackDragController,
    entries: List<SidebarPlaylistEntry>,
    isCollectionDrag: Boolean,
    accent: Color,
) {
    val listState = rememberLazyListState()
    var rowViewportBounds by remember { mutableStateOf<Rect?>(null) }

    BindTrackDragScrollZone(
        zoneId = "mobile_drag_playlist_dock",
        viewportBounds = rowViewportBounds,
        canScrollBackward = { listState.canScrollBackward },
        canScrollForward = { listState.canScrollForward },
        onScrollBy = { deltaPx -> listState.scrollBy(deltaPx) },
        isHorizontal = true,
    )

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .shadow(16.dp, DockShape),
            shape = DockShape,
            color = MeloColors.popupSurface,
            border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.popupBorder),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 14.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text =
                            stringResource(
                                if (isCollectionDrag) {
                                    Res.string.mobile_drag_drop_to_merge
                                } else {
                                    Res.string.mobile_drag_drop_on_playlist
                                },
                            ),
                        style = MeloType.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MeloColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (entries.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.mobile_drag_no_editable_playlists),
                        style = MeloType.labelSmall,
                        color = MeloColors.textMuted,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    )
                } else {
                    LazyRow(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { rowViewportBounds = it.boundsInRoot() },
                    ) {
                        items(entries, key = { "mobile_dock_${it.id}" }) { entry ->
                            MobileDragPlaylistChip(
                                entry = entry,
                                controller = controller,
                                viewportBounds = rowViewportBounds,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MobileDragPlaylistChip(
    entry: SidebarPlaylistEntry,
    controller: TrackDragController,
    viewportBounds: Rect?,
) {
    val defaultAccent = MaterialTheme.colorScheme.primary
    val itemAccent = resolvePlaylistAccentColor(entry.accent, defaultAccent)
    val acceptsDrop = entry.isLocal || entry.isLikedMusic || entry.isEditable
    val acceptsCollectionDrop = entry.isLocal || (entry.isEditable && !entry.isLikedMusic)
    val isHovered =
        controller.state.hoveredTargetId == entry.id && controller.state.hoveredTargetAcceptsDrop
    val scale by animateFloatAsState(
        targetValue = if (isHovered) 1.06f else 1f,
        label = "mobileDockChipScale",
    )
    val ownerToken = remember { Any() }
    var rawBounds by remember { mutableStateOf<Rect?>(null) }

    LaunchedEffect(
        controller,
        entry.id,
        entry.title,
        acceptsDrop,
        acceptsCollectionDrop,
        rawBounds,
        viewportBounds,
    ) {
        val bounds = rawBounds ?: return@LaunchedEffect
        controller.registerTarget(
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
            ownerToken = ownerToken,
        )
    }

    DisposableEffect(controller, entry.id) {
        onDispose { controller.unregisterTarget(entry.id, ownerToken) }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
            Modifier
                .width(72.dp)
                .scale(scale)
                .onGloballyPositioned { rawBounds = it.boundsInRoot() }
                .clip(ChipShape)
                .background(if (isHovered) itemAccent.copy(alpha = 0.22f) else Color.Transparent)
                .then(
                    if (isHovered) {
                        Modifier.border(1.5.dp, itemAccent, ChipShape)
                    } else {
                        Modifier
                    },
                ).padding(horizontal = 6.dp, vertical = 6.dp),
    ) {
        SidebarPlaylistCover(
            entry = entry,
            size = 44.dp,
            cornerRadius = 8.dp,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = entry.title,
            style = MeloType.labelSmall.copy(fontSize = 11.sp),
            fontWeight = if (isHovered) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isHovered) itemAccent else MeloColors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
