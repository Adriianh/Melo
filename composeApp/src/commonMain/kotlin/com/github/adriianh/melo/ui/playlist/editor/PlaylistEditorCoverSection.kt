@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.playlist.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.AutoAwesomeMosaic
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.github.adriianh.core.domain.model.MAX_PINNED_PLAYLISTS
import com.github.adriianh.core.domain.model.PlaylistCoverMode
import com.github.adriianh.core.domain.model.PlaylistIcon
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.playlist_editor_cover_auto
import com.github.adriianh.melo.resources.playlist_editor_cover_camera
import com.github.adriianh.melo.resources.playlist_editor_cover_change
import com.github.adriianh.melo.resources.playlist_editor_cover_compact_hint
import com.github.adriianh.melo.resources.playlist_editor_cover_custom_badge
import com.github.adriianh.melo.resources.playlist_editor_cover_empty
import com.github.adriianh.melo.resources.playlist_editor_cover_error_size
import com.github.adriianh.melo.resources.playlist_editor_cover_error_type
import com.github.adriianh.melo.resources.playlist_editor_cover_error_unreadable
import com.github.adriianh.melo.resources.playlist_editor_cover_remove
import com.github.adriianh.melo.resources.playlist_editor_cover_upload
import com.github.adriianh.melo.resources.playlist_editor_name_placeholder
import com.github.adriianh.melo.resources.playlist_editor_pin_count
import com.github.adriianh.melo.resources.playlist_editor_pin_label
import com.github.adriianh.melo.resources.playlist_editor_pin_limit_hint
import com.github.adriianh.melo.resources.playlist_editor_preview_label
import com.github.adriianh.melo.resources.sidebar_playlist_action_unpin
import com.github.adriianh.melo.ui.components.cards.PlaylistMosaicCover
import com.github.adriianh.melo.util.CoverValidationError
import com.github.adriianh.melo.util.LocalMeloColors
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

private val CoverShape = RoundedCornerShape(16.dp)
private val CoverMenuWidth = 224.dp
private val CoverMenuShape = RoundedCornerShape(12.dp)
private val CoverMenuRowShape = RoundedCornerShape(8.dp)
private val WarningAmberColor = Color(0xFFE6A23C)

@Composable
internal fun PlaylistEditorCoverColumn(
    state: PlaylistEditorState,
    resolvedAccent: Color,
    pinnedPlaylists: List<PinnedPlaylistSummary>,
    onUploadClick: () -> Unit,
    onCameraClick: (() -> Unit)?,
    onUseAutoCover: () -> Unit,
    onTogglePin: (Boolean) -> Unit,
    onUnpinPlaylist: (PinnedPlaylistSummary) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.width(204.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PlaylistCoverTile(
            state = state,
            resolvedAccent = resolvedAccent,
            size = 200.dp,
            showBadge = true,
            showEmptyLabel = true,
        )

        ChangeCoverButtonWithMenu(
            hasCustomCover = state.coverMode == PlaylistCoverMode.CUSTOM && !state.coverUri.isNullOrBlank(),
            onUploadClick = onUploadClick,
            onCameraClick = onCameraClick,
            onUseAutoCover = onUseAutoCover,
            modifier = Modifier.fillMaxWidth(),
        )

        state.coverError?.let { error ->
            CoverErrorText(error = error)
        }

        Spacer(modifier = Modifier.height(4.dp))

        PlaylistPinSwitchRow(
            state = state,
            resolvedAccent = resolvedAccent,
            pinnedPlaylists = pinnedPlaylists,
            onTogglePin = onTogglePin,
            onUnpinPlaylist = onUnpinPlaylist,
        )
    }
}

@Composable
internal fun PlaylistEditorCompactCoverHeader(
    state: PlaylistEditorState,
    resolvedAccent: Color,
    onUploadClick: () -> Unit,
    onCameraClick: (() -> Unit)?,
    onUseAutoCover: () -> Unit,
) {
    val meloColors = LocalMeloColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            PlaylistCoverTile(
                state = state,
                resolvedAccent = resolvedAccent,
                size = 96.dp,
                showBadge = false,
                showEmptyLabel = false,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ChangeCoverButtonWithMenu(
                    hasCustomCover = state.coverMode == PlaylistCoverMode.CUSTOM && !state.coverUri.isNullOrBlank(),
                    onUploadClick = onUploadClick,
                    onCameraClick = onCameraClick,
                    onUseAutoCover = onUseAutoCover,
                    useCameraIcon = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(Res.string.playlist_editor_cover_compact_hint),
                    style = MeloType.labelSmall,
                    color = meloColors.textMuted,
                )
            }
        }
        state.coverError?.let { error ->
            CoverErrorText(error = error)
        }
    }
}

@Composable
internal fun PlaylistCoverTile(
    state: PlaylistEditorState,
    resolvedAccent: Color,
    size: Dp,
    showBadge: Boolean,
    showEmptyLabel: Boolean,
) {
    val meloColors = LocalMeloColors.current
    val hasCustomCover = state.coverMode == PlaylistCoverMode.CUSTOM && !state.coverUri.isNullOrBlank()
    val dashColor = meloColors.textMuted.copy(alpha = 0.45f)

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(size)
                .clip(CoverShape)
                .background(
                    if (!hasCustomCover && state.icon != null) {
                        resolvedAccent.copy(alpha = 0.22f)
                    } else {
                        meloColors.surface2
                    },
                ).then(
                    if (!hasCustomCover && state.autoArtworks.isEmpty() && state.icon == null) {
                        Modifier.drawBehind {
                            drawRoundRect(
                                color = dashColor,
                                cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                                style =
                                    Stroke(
                                        width = 1.5.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                                    ),
                            )
                        }
                    } else {
                        Modifier.border(1.dp, meloColors.border, CoverShape)
                    },
                ),
    ) {
        when {
            hasCustomCover -> {
                MeloAsyncImage(
                    url = state.coverUri,
                    contentDescription = state.trimmedName.ifBlank { null },
                    size = size,
                    shape = CoverShape,
                )
                if (showBadge) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier =
                            Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 10.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black.copy(alpha = 0.58f))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = stringResource(Res.string.playlist_editor_cover_custom_badge),
                            style = MeloType.labelSmall.copy(fontSize = 11.sp),
                            color = Color.White,
                        )
                    }
                }
            }

            state.icon != null -> {
                PlaylistIconGlyph(
                    icon = state.icon,
                    tint = resolvedAccent,
                    iconSize = size * 0.34f,
                    emojiSizeSp = (size.value * 0.30f).sp,
                )
            }

            state.autoArtworks.isNotEmpty() -> {
                PlaylistMosaicCover(
                    artworks = state.autoArtworks,
                    modifier = Modifier.fillMaxSize(),
                    shape = CoverShape,
                )
            }

            else -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.GridView,
                        contentDescription = null,
                        tint = meloColors.textMuted,
                        modifier = Modifier.size(28.dp),
                    )
                    if (showEmptyLabel) {
                        Text(
                            text = stringResource(Res.string.playlist_editor_cover_empty),
                            style = MeloType.labelSmall,
                            color = meloColors.textMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChangeCoverButtonWithMenu(
    hasCustomCover: Boolean,
    onUploadClick: () -> Unit,
    onCameraClick: (() -> Unit)?,
    onUseAutoCover: () -> Unit,
    modifier: Modifier = Modifier,
    useCameraIcon: Boolean = false,
) {
    val meloColors = LocalMeloColors.current
    var menuOpen by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { menuOpen = true },
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, meloColors.borderStrong),
            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
        ) {
            Icon(
                imageVector = if (useCameraIcon) Icons.Default.CameraAlt else Icons.Default.Upload,
                contentDescription = null,
                tint = meloColors.textPrimary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(Res.string.playlist_editor_cover_change),
                style = MeloType.body.copy(fontSize = 13.5.sp),
                color = meloColors.textPrimary,
                maxLines = 1,
            )
        }

        if (menuOpen) {
            CoverActionsContextMenu(
                hasCustomCover = hasCustomCover,
                onUploadClick = {
                    menuOpen = false
                    onUploadClick()
                },
                onCameraClick =
                    onCameraClick?.let { action ->
                        {
                            menuOpen = false
                            action()
                        }
                    },
                onUseAutoCover = {
                    menuOpen = false
                    onUseAutoCover()
                },
                onDismiss = { menuOpen = false },
            )
        }
    }
}

@Composable
private fun CoverActionsContextMenu(
    hasCustomCover: Boolean,
    onUploadClick: () -> Unit,
    onCameraClick: (() -> Unit)?,
    onUseAutoCover: () -> Unit,
    onDismiss: () -> Unit,
) {
    val meloColors = LocalMeloColors.current
    val density = LocalDensity.current
    val marginPx = with(density) { 6.dp.roundToPx() }
    val positionProvider = remember(marginPx) { CoverMenuPositionProvider(marginPx) }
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
            modifier = Modifier.width(CoverMenuWidth),
            shape = CoverMenuShape,
            color = popupSurface,
            border = BorderStroke(1.dp, popupBorder),
            shadowElevation = 12.dp,
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                CoverMenuRow(
                    label = stringResource(Res.string.playlist_editor_cover_upload),
                    icon = Icons.Default.Upload,
                    contentColor = meloColors.textPrimary,
                    iconTint = meloColors.textSecondary,
                    onClick = onUploadClick,
                )
                if (onCameraClick != null) {
                    CoverMenuRow(
                        label = stringResource(Res.string.playlist_editor_cover_camera),
                        icon = Icons.Default.CameraAlt,
                        contentColor = meloColors.textPrimary,
                        iconTint = meloColors.textSecondary,
                        onClick = onCameraClick,
                    )
                }
                CoverMenuRow(
                    label = stringResource(Res.string.playlist_editor_cover_auto),
                    icon = Icons.Default.AutoAwesomeMosaic,
                    contentColor = meloColors.textPrimary,
                    iconTint = meloColors.textSecondary,
                    onClick = onUseAutoCover,
                )
                if (hasCustomCover) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = dividerColor,
                    )
                    CoverMenuRow(
                        label = stringResource(Res.string.playlist_editor_cover_remove),
                        icon = Icons.Default.DeleteOutline,
                        contentColor = destructiveColor,
                        iconTint = destructiveColor,
                        onClick = onUseAutoCover,
                    )
                }
            }
        }
    }
}

@Composable
private fun CoverMenuRow(
    label: String,
    icon: ImageVector,
    contentColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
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
                .clip(CoverMenuRowShape)
                .background(if (isHovered) hoverColor else Color.Transparent)
                .hoverable(interactionSource)
                .clickable(role = Role.Button, onClick = onClick)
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

private class CoverMenuPositionProvider(
    private val marginPx: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val x =
            anchorBounds.left.coerceIn(
                marginPx,
                (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx),
            )
        val belowY = anchorBounds.bottom + marginPx
        val y =
            if (belowY + popupContentSize.height + marginPx <= windowSize.height) {
                belowY
            } else {
                val maxY = (windowSize.height - popupContentSize.height - marginPx).coerceAtLeast(marginPx)
                (anchorBounds.top - popupContentSize.height - marginPx).coerceIn(marginPx, maxY)
            }
        return IntOffset(x, y)
    }
}

@Composable
internal fun PlaylistPinSwitchRow(
    modifier: Modifier = Modifier,
    state: PlaylistEditorState,
    resolvedAccent: Color,
    pinnedPlaylists: List<PinnedPlaylistSummary> = emptyList(),
    onTogglePin: (Boolean) -> Unit,
    onUnpinPlaylist: (PinnedPlaylistSummary) -> Unit = {},
) {
    val meloColors = LocalMeloColors.current
    val unpinLabel = stringResource(Res.string.sidebar_playlist_action_unpin)
    val countLabel =
        if (state.isPinLimitReached && !state.pinned) {
            stringResource(Res.string.playlist_editor_pin_limit_hint, state.totalPinnedCount, MAX_PINNED_PLAYLISTS)
        } else {
            stringResource(Res.string.playlist_editor_pin_count, state.displayedPinnedCount, MAX_PINNED_PLAYLISTS)
        }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .semantics(mergeDescendants = true) {
                        stateDescription = countLabel
                    }.clickable(enabled = state.canTogglePin) {
                        onTogglePin(!state.pinned)
                    },
        ) {
            Text(
                text = stringResource(Res.string.playlist_editor_pin_label),
                style = MeloType.body.copy(fontSize = 13.5.sp),
                color = if (state.canTogglePin) meloColors.textPrimary else meloColors.textMuted,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = state.pinned,
                onCheckedChange = onTogglePin,
                enabled = state.canTogglePin,
                colors =
                    SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = resolvedAccent,
                    ),
            )
        }
        Text(
            text = countLabel,
            style = MeloType.labelSmall,
            color = if (state.isPinLimitReached && !state.pinned) WarningAmberColor else meloColors.textMuted,
        )

        if (pinnedPlaylists.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                pinnedPlaylists.forEach { item ->
                    PinnedPlaylistChipRow(
                        item = item,
                        unpinLabel = unpinLabel,
                        onUnpin = { onUnpinPlaylist(item) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PinnedPlaylistChipRow(
    item: PinnedPlaylistSummary,
    unpinLabel: String,
    onUnpin: () -> Unit,
) {
    val meloColors = LocalMeloColors.current
    val shape = RoundedCornerShape(8.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(meloColors.textPrimary.copy(alpha = 0.05f))
                .border(1.dp, meloColors.border, shape)
                .padding(start = 6.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
    ) {
        PinnedPlaylistThumb(item = item)
        Text(
            text = item.title,
            style = MeloType.labelSmall.copy(fontSize = 12.sp),
            color = meloColors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(role = Role.Button, onClick = onUnpin),
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "$unpinLabel ${item.title}",
                tint = meloColors.textMuted,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun PinnedPlaylistThumb(item: PinnedPlaylistSummary) {
    val meloColors = LocalMeloColors.current
    val itemAccent = resolvePlaylistAccentColor(item.accent, MaterialTheme.colorScheme.primary)
    val thumbShape = RoundedCornerShape(5.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(22.dp)
                .clip(thumbShape)
                .background(
                    if (!item.hasCustomCover && item.icon != null) {
                        itemAccent.copy(alpha = 0.22f)
                    } else {
                        meloColors.surface2
                    },
                ),
    ) {
        when {
            item.hasCustomCover ->
                MeloAsyncImage(url = item.coverUri, contentDescription = null, size = 22.dp, shape = thumbShape)

            item.icon != null ->
                PlaylistIconGlyph(icon = item.icon, tint = itemAccent, iconSize = 13.dp, emojiSizeSp = 12.sp)

            item.autoArtworks.size > 1 ->
                PlaylistMosaicCover(
                    artworks = item.autoArtworks,
                    modifier = Modifier.fillMaxSize(),
                    shape = thumbShape,
                )

            item.autoArtworks.size == 1 ->
                MeloAsyncImage(
                    url = item.autoArtworks.first(),
                    contentDescription = null,
                    size = 22.dp,
                    shape = thumbShape,
                )

            else ->
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                    contentDescription = null,
                    tint = meloColors.textMuted,
                    modifier = Modifier.size(13.dp),
                )
        }
    }
}

@Composable
internal fun PlaylistSidebarPreviewRow(
    state: PlaylistEditorState,
    resolvedAccent: Color,
    showLabel: Boolean,
    modifier: Modifier = Modifier,
) {
    val meloColors = LocalMeloColors.current
    val previewTitle = state.trimmedName.ifBlank { stringResource(Res.string.playlist_editor_name_placeholder) }
    val hasCustomCover = state.coverMode == PlaylistCoverMode.CUSTOM && !state.coverUri.isNullOrBlank()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier,
    ) {
        if (showLabel) {
            Text(
                text = stringResource(Res.string.playlist_editor_preview_label),
                style = MeloType.labelSmall,
                color = meloColors.textMuted,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier =
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(meloColors.surface0.copy(alpha = 0.72f))
                    .border(1.dp, meloColors.border, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (!hasCustomCover && state.icon != null) {
                                resolvedAccent.copy(alpha = 0.24f)
                            } else {
                                meloColors.surface2
                            },
                        ),
            ) {
                when {
                    hasCustomCover ->
                        MeloAsyncImage(
                            url = state.coverUri,
                            contentDescription = null,
                            size = 28.dp,
                            shape = RoundedCornerShape(6.dp),
                        )

                    state.icon != null ->
                        PlaylistIconGlyph(
                            icon = state.icon,
                            tint = resolvedAccent,
                            iconSize = 16.dp,
                            emojiSizeSp = 14.sp,
                        )

                    state.autoArtworks.isNotEmpty() ->
                        PlaylistMosaicCover(
                            artworks = state.autoArtworks,
                            modifier = Modifier.fillMaxSize(),
                            shape = RoundedCornerShape(6.dp),
                        )
                }
            }
            Text(
                text = previewTitle,
                style = MeloType.body.copy(fontSize = 13.5.sp),
                fontWeight = FontWeight.Medium,
                color = if (state.trimmedName.isNotBlank()) resolvedAccent else meloColors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun PlaylistIconGlyph(
    icon: PlaylistIcon,
    tint: Color,
    iconSize: Dp,
    emojiSizeSp: TextUnit,
) {
    when (icon) {
        is PlaylistIcon.Vector -> {
            resolvePlaylistVectorIcon(icon.id)?.let { vector ->
                Icon(
                    imageVector = vector,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(iconSize),
                )
            }
        }

        is PlaylistIcon.Emoji -> {
            Text(text = icon.value, fontSize = emojiSizeSp)
        }
    }
}

@Composable
private fun CoverErrorText(error: CoverValidationError) {
    val msgRes =
        when (error) {
            CoverValidationError.UNSUPPORTED_TYPE -> Res.string.playlist_editor_cover_error_type
            CoverValidationError.FILE_TOO_LARGE -> Res.string.playlist_editor_cover_error_size
            CoverValidationError.UNREADABLE -> Res.string.playlist_editor_cover_error_unreadable
        }
    Text(
        text = stringResource(msgRes),
        style = MeloType.labelSmall,
        color = MaterialTheme.colorScheme.error,
    )
}
