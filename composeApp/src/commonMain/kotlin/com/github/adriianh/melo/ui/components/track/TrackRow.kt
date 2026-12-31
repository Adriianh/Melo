@file:Suppress("FunctionNaming", "LongMethod", "LongParameterList", "ktlint:standard:function-naming")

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color.Companion.Transparent
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_favorite
import com.github.adriianh.melo.resources.a11y_more_options
import com.github.adriianh.melo.resources.a11y_not_selected
import com.github.adriianh.melo.resources.a11y_now_playing
import com.github.adriianh.melo.resources.a11y_selected
import com.github.adriianh.melo.resources.library_liked_origin_local
import com.github.adriianh.melo.resources.library_liked_origin_remote
import com.github.adriianh.melo.resources.library_liked_origin_synced
import com.github.adriianh.melo.shortcuts.LocalFocusedTrackController
import com.github.adriianh.melo.ui.components.controls.AnimatedEqualizerBars
import com.github.adriianh.melo.ui.components.drag.LocalTrackDragController
import com.github.adriianh.melo.ui.components.drag.desktopTrackDragSource
import com.github.adriianh.melo.ui.components.meloFocusRing
import com.github.adriianh.melo.ui.library.LikeOrigin
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.PlatformType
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
    @Suppress("UnusedParameter") isDownloaded: Boolean = false,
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
    isLiked: Boolean = false,
    onToggleLike: (() -> Unit)? = null,
    likeOrigin: LikeOrigin? = null,
) {
    var rowBounds by remember { mutableStateOf<Rect?>(null) }
    var moreButtonBounds by remember { mutableStateOf<Rect?>(null) }
    var isRowFocused by remember { mutableStateOf(false) }
    var isMoreButtonFocused by remember { mutableStateOf(false) }
    var isLikeButtonFocused by remember { mutableStateOf(false) }
    val focusedTrackController = LocalFocusedTrackController.current
    DisposableEffect(track.id) {
        onDispose { focusedTrackController.clearIfMatches(track.id) }
    }
    val hoverSource = remember { MutableInteractionSource() }
    val isRowHovered by hoverSource.collectIsHoveredAsState()
    val isDesktop = remember { getPlatform().type == PlatformType.DESKTOP }
    val hasContextMenu = onOpenContextMenu != null || onMoreClick != null
    val hasDragController = LocalTrackDragController.current != null
    val enableDesktopDrag = isDesktop && isEnabled && hasDragController && (!isSelectionMode || isSelected)
    val enableMobileTouchGesture = !isDesktop && isEnabled && hasDragController
    val enableRowDrag = enableDesktopDrag || enableMobileTouchGesture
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
    val clickableLongClick: (() -> Unit)? =
        when {
            enableMobileTouchGesture -> null
            isDesktop -> onLongClick
            else -> onLongClick ?: openContextMenuAction
        }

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
                .meloFocusRing(rowShape)
                .onFocusChanged { focusState ->
                    isRowFocused = focusState.isFocused
                    focusedTrackController.setFocused(track, focusState.hasFocus)
                }.hoverable(hoverSource)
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
                    onLongClick = clickableLongClick,
                ).desktopTrackDragSource(
                    track = track,
                    enabled = enableRowDrag,
                    isSelectionMode = isSelectionMode,
                    isSelected = isSelected,
                    onLongPressRelease = openContextMenuAction,
                    onLongPressActivate = onLongClick,
                ).padding(horizontal = 12.dp, vertical = 8.dp),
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (likeOrigin != null) {
                    LikeOriginIcon(origin = likeOrigin)
                }
                Text(
                    text = subtitle,
                    style = MeloType.labelSmall,
                    color = MeloColors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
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
        }

        val isRowActive = isRowHovered || isRowFocused || isMoreButtonFocused || isLikeButtonFocused
        val showLikeSlot = onToggleLike != null && !isSelectionMode

        if (hasContextMenu || showLikeSlot || dragHandle != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (hasContextMenu) {
                    val showMoreButton = !isDesktop || isRowActive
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
                                .meloFocusRing(CircleShape)
                                .onFocusChanged { isMoreButtonFocused = it.isFocused }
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

                if (showLikeSlot) {
                    val showLikeButton = isLiked || !isDesktop || isRowActive
                    IconButton(
                        onClick = onToggleLike,
                        enabled = showLikeButton,
                        modifier =
                            Modifier
                                .size(32.dp)
                                .alpha(if (showLikeButton) 1f else 0f)
                                .meloFocusRing(CircleShape)
                                .onFocusChanged { isLikeButtonFocused = it.isFocused },
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = stringResource(Res.string.a11y_favorite),
                            tint = if (isLiked) MaterialTheme.colorScheme.primary else MeloColors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                if (dragHandle != null) {
                    dragHandle()
                }
            }
        }
    }
}

@Composable
private fun LikeOriginIcon(
    origin: LikeOrigin,
    modifier: Modifier = Modifier,
) {
    val isLocalOnly = origin == LikeOrigin.LOCAL_ONLY
    val labelRes =
        when (origin) {
            LikeOrigin.LOCAL_ONLY -> Res.string.library_liked_origin_local
            LikeOrigin.REMOTE_ONLY -> Res.string.library_liked_origin_remote
            LikeOrigin.SYNCED -> Res.string.library_liked_origin_synced
        }
    val icon = if (isLocalOnly) Icons.Default.Devices else Icons.Default.CloudDone
    val tint = if (isLocalOnly) MeloColors.textMuted else MaterialTheme.colorScheme.primary

    Icon(
        imageVector = icon,
        contentDescription = stringResource(labelRes),
        tint = tint,
        modifier = modifier.size(12.dp),
    )
}
