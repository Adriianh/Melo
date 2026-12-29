@file:Suppress("FunctionNaming", "LongMethod", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.components.track

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.Transparent
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_downloaded
import com.github.adriianh.melo.resources.a11y_drag_track_to_playlist
import com.github.adriianh.melo.resources.a11y_more_options
import com.github.adriianh.melo.resources.a11y_not_selected
import com.github.adriianh.melo.resources.a11y_now_playing
import com.github.adriianh.melo.resources.a11y_selected
import com.github.adriianh.melo.ui.components.controls.AnimatedEqualizerBars
import com.github.adriianh.melo.ui.components.drag.LocalTrackDragController
import com.github.adriianh.melo.ui.components.drag.desktopTrackDragHandle
import com.github.adriianh.melo.ui.components.drag.desktopTrackDragSource
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.PlatformType
import com.github.adriianh.melo.util.formatDuration
import com.github.adriianh.melo.util.getPlatform
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackRow(
    track: Track,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    isEnabled: Boolean = true,
    trackNumber: Int? = null,
    showGlassBackground: Boolean = false,
    isDownloaded: Boolean = false,
    isDownloading: Boolean = false,
    downloadProgress: Float = 0f,
    subtitleOverride: String? = null,
    onMoreClick: (() -> Unit)? = null,
    onOpenContextMenu: ((SongMenuAnchor?) -> Unit)? = null,
    dragHandle: (@Composable () -> Unit)? = null,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onSelectionToggle: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    var rowBounds by remember { mutableStateOf<Rect?>(null) }
    var moreButtonBounds by remember { mutableStateOf<Rect?>(null) }
    val hoverSource = remember { MutableInteractionSource() }
    val isRowHovered by hoverSource.collectIsHoveredAsState()
    val isDesktop = remember { getPlatform().type == PlatformType.DESKTOP }
    val hasContextMenu = onOpenContextMenu != null || onMoreClick != null
    val hasDragController = LocalTrackDragController.current != null
    val showDesktopDragGrip = isDesktop && isEnabled && !isSelectionMode && hasDragController
    val enableRowBatchDrag = isDesktop && isEnabled && isSelectionMode && isSelected && hasDragController
    val enableMobileTouchGesture = !isDesktop && isEnabled && hasDragController
    val enableRowDrag = enableRowBatchDrag || enableMobileTouchGesture
    val openContextMenuAction: (() -> Unit)? =
        if (hasContextMenu) {
            {
                val anchor = rowBounds?.let { SongMenuAnchor.Bounds(it) }
                if (onOpenContextMenu != null) {
                    onOpenContextMenu(anchor)
                } else {
                    SongMenuAnchorRegistry.capture(anchor)
                    onMoreClick?.invoke()
                }
            }
        } else {
            null
        }
    val resolvedLongClick: (() -> Unit)? = onLongClick ?: openContextMenuAction

    val rowShape = RoundedCornerShape(8.dp)
    val backgroundColor =
        when {
            isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
            isCurrent -> MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
            showGlassBackground -> MeloColors.cardSurface
            else -> Transparent
        }
    val rowBorderModifier =
        if (showGlassBackground) {
            val borderColor =
                if (isSelected || isCurrent) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                } else {
                    MeloColors.cardBorder
                }
            Modifier.border(MeloColors.surfaceBorderWidth, borderColor, rowShape)
        } else {
            Modifier
        }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(rowShape)
                .alpha(if (isEnabled) 1f else 0.45f)
                .background(backgroundColor)
                .then(rowBorderModifier)
                .hoverable(hoverSource)
                .onGloballyPositioned { rowBounds = it.boundsInWindow() }
                .songMenuRightClick(
                    enabled = isEnabled && !isSelectionMode && hasContextMenu,
                    onOpenMenu = { anchor ->
                        if (onOpenContextMenu != null) {
                            onOpenContextMenu(anchor)
                        } else {
                            SongMenuAnchorRegistry.capture(anchor)
                            onMoreClick?.invoke()
                        }
                    },
                ).combinedClickable(
                    enabled = isEnabled,
                    onClick = {
                        if (isDownloading) {
                            // Incomplete/downloading track cannot be played yet
                            return@combinedClickable
                        }
                        if (isSelectionMode) {
                            onSelectionToggle?.invoke()
                        } else {
                            onClick()
                        }
                    },
                    onLongClick = if (enableMobileTouchGesture) null else resolvedLongClick,
                ).desktopTrackDragSource(
                    track = track,
                    enabled = enableRowDrag,
                    isSelectionMode = isSelectionMode,
                    isSelected = isSelected,
                    onLongPressRelease = openContextMenuAction,
                    onLongPressActivate = onLongClick,
                ).padding(
                    start = if (showDesktopDragGrip) 2.dp else 12.dp,
                    end = 12.dp,
                    top = 8.dp,
                    bottom = 8.dp,
                ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (isSelectionMode) {
            Box(
                modifier = Modifier.size(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription =
                        if (isSelected) {
                            stringResource(Res.string.a11y_selected)
                        } else {
                            stringResource(Res.string.a11y_not_selected)
                        },
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MeloColors.textMuted,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (showDesktopDragGrip) {
                DesktopTrackDragGrip(
                    track = track,
                    isRowHovered = isRowHovered,
                )
            }
            if (trackNumber != null) {
                Box(
                    modifier = Modifier.size(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isCurrent && isPlaying) {
                        Icon(
                            Icons.Default.Equalizer,
                            contentDescription = stringResource(Res.string.a11y_now_playing),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    } else if (isCurrent) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(
                            text = "$trackNumber",
                            style = MeloType.labelMedium,
                            color = if (isCurrent) MaterialTheme.colorScheme.primary else MeloColors.textMuted,
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    MeloAsyncImage(
                        url = track.artworkUrl,
                        contentDescription = track.title,
                        size = 48.dp,
                        shape = RoundedCornerShape(8.dp),
                    )
                    if (isCurrent) {
                        Box(
                            modifier =
                                Modifier
                                    .matchParentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isPlaying) {
                                AnimatedEqualizerBars(accentColor = Color.White)
                            } else {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MeloType.body,
                color = if (isCurrent) MaterialTheme.colorScheme.primary else MeloColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            val subtitle =
                when {
                    !subtitleOverride.isNullOrBlank() -> subtitleOverride
                    track.album.isNotBlank() && track.album != track.title -> "${track.artist} • ${track.album}"
                    else -> track.artist
                }
            Text(
                text = subtitle,
                style = MeloType.labelSmall,
                color = MeloColors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (isDownloading) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                CircularProgressIndicator(
                    progress = { downloadProgress.coerceIn(0f, 1f) },
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "${(downloadProgress * 100).toInt()}%",
                    style = MeloType.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }
        } else if (isDownloaded) {
            Icon(
                Icons.Default.DownloadDone,
                contentDescription = stringResource(Res.string.a11y_downloaded),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
        }

        val durationText = formatDuration(track.durationMs)
        if (durationText.isNotEmpty()) {
            Text(
                text = durationText,
                style = MeloType.labelSmall,
                color = MeloColors.textMuted,
            )
        }

        if (hasContextMenu) {
            val showMoreButton = !isDesktop || isRowHovered
            IconButton(
                onClick = {
                    val anchor = moreButtonBounds?.let { SongMenuAnchor.Bounds(it) }
                    if (onOpenContextMenu != null) {
                        onOpenContextMenu(anchor)
                    } else {
                        SongMenuAnchorRegistry.capture(anchor)
                        onMoreClick?.invoke()
                    }
                },
                enabled = showMoreButton,
                modifier =
                    Modifier
                        .size(32.dp)
                        .alpha(if (showMoreButton) 1f else 0f)
                        .onGloballyPositioned { moreButtonBounds = it.boundsInWindow() },
            ) {
                Icon(
                    Icons.Default.MoreVert,
                    contentDescription = stringResource(Res.string.a11y_more_options),
                    tint = MeloColors.textMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        if (dragHandle != null) {
            dragHandle()
        }
    }
}

@Composable
private fun DesktopTrackDragGrip(
    track: Track,
    isRowHovered: Boolean,
) {
    val gripHoverSource = remember { MutableInteractionSource() }
    val isGripHovered by gripHoverSource.collectIsHoveredAsState()
    val isVisible = isRowHovered || isGripHovered
    val tint = if (isGripHovered) MaterialTheme.colorScheme.primary else MeloColors.textMuted

    Box(
        modifier =
            Modifier
                .width(18.dp)
                .height(36.dp)
                .hoverable(gripHoverSource)
                .pointerHoverIcon(PointerIcon.Hand)
                .desktopTrackDragHandle(
                    track = track,
                    enabled = true,
                ).alpha(if (isVisible) 1f else 0f),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Default.DragIndicator,
            contentDescription = stringResource(Res.string.a11y_drag_track_to_playlist),
            tint = tint,
            modifier = Modifier.size(16.dp),
        )
    }
}
