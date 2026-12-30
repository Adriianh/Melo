@file:OptIn(ExperimentalMaterial3Api::class)
@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.sidebar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewSidebar
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.AccountProfile
import com.github.adriianh.core.domain.shortcuts.ActionIds
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_new_playlist
import com.github.adriianh.melo.resources.shortcut_action_window_toggle_sidebar_title
import com.github.adriianh.melo.resources.sidebar_account_profile
import com.github.adriianh.melo.resources.sidebar_account_sign_in
import com.github.adriianh.melo.resources.sidebar_expand_tooltip
import com.github.adriianh.melo.resources.sidebar_nav_landmark
import com.github.adriianh.melo.resources.sidebar_playlist_playing_a11y
import com.github.adriianh.melo.resources.sidebar_playlists_landmark
import com.github.adriianh.melo.resources.sidebar_search
import com.github.adriianh.melo.resources.sidebar_search_tooltip
import com.github.adriianh.melo.resources.sidebar_state_collapsed
import com.github.adriianh.melo.shortcuts.KeyLabelFormatter
import com.github.adriianh.melo.shortcuts.LocalKeymap
import com.github.adriianh.melo.shortcuts.rememberKeyLabels
import com.github.adriianh.melo.ui.components.drag.BindTrackDragScrollZone
import com.github.adriianh.melo.ui.components.drag.LocalTrackDragController
import com.github.adriianh.melo.ui.components.drag.TrackDragPayload
import com.github.adriianh.melo.ui.components.drag.TrackDropTarget
import com.github.adriianh.melo.ui.components.drag.clipBoundsToViewport
import com.github.adriianh.melo.ui.navigation.MainTab
import com.github.adriianh.melo.util.LocalMeloColors
import com.github.adriianh.melo.util.isMacOsPlatform
import org.jetbrains.compose.resources.stringResource

private data class CollapsedRailMetrics(
    val itemSize: Dp,
    val coverSize: Dp,
    val itemGap: Dp,
    val searchToNavGap: Dp,
    val verticalPadding: Dp,
    val sectionDividerPadding: Dp,
    val footerDividerPadding: Dp,
)

private val CompactCollapsedRailMetrics =
    CollapsedRailMetrics(
        itemSize = SidebarCompactRailItemSize,
        coverSize = SidebarCompactPlaylistCoverRailSize,
        itemGap = 2.dp,
        searchToNavGap = 4.dp,
        verticalPadding = 6.dp,
        sectionDividerPadding = 6.dp,
        footerDividerPadding = 6.dp,
    )

private val StandardCollapsedRailMetrics =
    CollapsedRailMetrics(
        itemSize = SidebarRailItemSize,
        coverSize = SidebarPlaylistCoverRailSize,
        itemGap = 4.dp,
        searchToNavGap = 6.dp,
        verticalPadding = 10.dp,
        sectionDividerPadding = 10.dp,
        footerDividerPadding = 8.dp,
    )

@Composable
internal fun SidebarCollapsedRail(
    selectedTab: MainTab,
    entries: List<SidebarPlaylistEntry>,
    activePlaylistId: String?,
    isPlaybackActive: Boolean,
    showPlaylists: Boolean,
    isLoggedIn: Boolean,
    profile: AccountProfile?,
    isDarkTheme: Boolean,
    onToggleCollapsed: () -> Unit,
    onOpenCommandPalette: () -> Unit,
    onTabSelected: (MainTab) -> Unit,
    onCreatePlaylistClick: () -> Unit,
    onOpenEntry: (SidebarPlaylistEntry) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAccountSettings: () -> Unit,
    onOpenStatistics: () -> Unit = {},
    isStatisticsSelected: Boolean = false,
    compactVertical: Boolean = false,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
) {
    val meloColors = LocalMeloColors.current
    val keymap = LocalKeymap.current
    val isMacOs = remember { isMacOsPlatform() }
    val keyLabels = rememberKeyLabels()
    val expandShortcut =
        keymap[ActionIds.WINDOW_TOGGLE_SIDEBAR]
            ?.firstOrNull()
            ?.let { KeyLabelFormatter.compactShortcutLabel(it, isMacOs, keyLabels) }
    val searchShortcut =
        keymap[ActionIds.NAV_COMMAND_PALETTE]
            ?.firstOrNull()
            ?.let { KeyLabelFormatter.keyCapTokens(it, isMacOs, keyLabels).joinToString(" ") }
    val expandTooltip =
        if (expandShortcut != null) {
            stringResource(Res.string.sidebar_expand_tooltip, expandShortcut)
        } else {
            stringResource(Res.string.shortcut_action_window_toggle_sidebar_title)
        }
    val collapsedStateText = stringResource(Res.string.sidebar_state_collapsed)
    val searchTooltip =
        if (searchShortcut != null) {
            stringResource(Res.string.sidebar_search_tooltip, searchShortcut)
        } else {
            stringResource(Res.string.sidebar_search)
        }
    val newPlaylistLabel = stringResource(Res.string.a11y_new_playlist)
    val navLandmark = stringResource(Res.string.sidebar_nav_landmark)
    val playlistsLandmark = stringResource(Res.string.sidebar_playlists_landmark)
    val dividerColor =
        if (meloColors.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
    val metrics = if (compactVertical) CompactCollapsedRailMetrics else StandardCollapsedRailMetrics

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(vertical = metrics.verticalPadding),
    ) {
        RailIconButton(
            icon = Icons.AutoMirrored.Outlined.ViewSidebar,
            tooltip = expandTooltip,
            stateDesc = collapsedStateText,
            isSelected = false,
            itemSize = metrics.itemSize,
            onClick = onToggleCollapsed,
        )
        Spacer(modifier = Modifier.height(metrics.itemGap))
        RailIconButton(
            icon = Icons.Default.Search,
            tooltip = searchTooltip,
            isSelected = false,
            itemSize = metrics.itemSize,
            onClick = onOpenCommandPalette,
        )
        Spacer(modifier = Modifier.height(metrics.searchToNavGap))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(metrics.itemGap),
            modifier = Modifier.semantics { contentDescription = navLandmark },
        ) {
            MainTab.entries.forEach { tab ->
                val tabLabel = stringResource(tab.titleRes)
                RailIconButton(
                    icon = tab.icon,
                    tooltip = tabLabel,
                    isSelected =
                        (tab == MainTab.STATISTICS && isStatisticsSelected) ||
                            (!isStatisticsSelected && selectedTab == tab),
                    role = Role.Tab,
                    itemSize = metrics.itemSize,
                    onClick = { onTabSelected(tab) },
                )
            }
        }

        if (showPlaylists) {
            HorizontalDivider(
                color = dividerColor,
                thickness = 1.dp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = metrics.sectionDividerPadding),
            )

            val railScrollState = rememberScrollState()
            var railViewportBounds by remember { mutableStateOf<Rect?>(null) }

            BindTrackDragScrollZone(
                zoneId = "sidebar_playlists_collapsed",
                viewportBounds = railViewportBounds,
                canScrollBackward = { railScrollState.canScrollBackward },
                canScrollForward = { railScrollState.canScrollForward },
                onScrollBy = { deltaPx -> railScrollState.scrollBy(deltaPx) },
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(metrics.itemGap),
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onGloballyPositioned { railViewportBounds = it.boundsInRoot() }
                        .verticalScroll(railScrollState)
                        .semantics { contentDescription = playlistsLandmark },
            ) {
                RailDashedAddButton(
                    tooltip = newPlaylistLabel,
                    itemSize = metrics.itemSize,
                    onClick = onCreatePlaylistClick,
                )
                entries.forEach { entry ->
                    RailPlaylistItem(
                        entry = entry,
                        isPlaying = isPlaybackActive && activePlaylistId == entry.id,
                        itemSize = metrics.itemSize,
                        coverSize = metrics.coverSize,
                        viewportBounds = railViewportBounds,
                        onClick = { onOpenEntry(entry) },
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }

        HorizontalDivider(
            color = dividerColor,
            thickness = 1.dp,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = metrics.footerDividerPadding),
        )

        SidebarSettingsButton(
            onOpenSettings = onOpenSettings,
            buttonSize = metrics.itemSize,
            tooltipAnchor = TooltipAnchorPosition.End,
        )
        Spacer(modifier = Modifier.height(metrics.itemGap))
        RailAccountButton(
            isLoggedIn = isLoggedIn,
            profile = profile,
            isDarkTheme = isDarkTheme,
            itemSize = metrics.itemSize,
            onToggleTheme = onToggleTheme,
            onOpenAccountSettings = onOpenAccountSettings,
            onOpenStatistics = onOpenStatistics,
            onOpenLogin = onOpenLogin,
            onLogout = onLogout,
        )
    }
}

@Composable
private fun RailIconButton(
    icon: ImageVector,
    tooltip: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    role: Role = Role.Button,
    stateDesc: String? = null,
    itemSize: Dp = SidebarRailItemSize,
) {
    val accent = MaterialTheme.colorScheme.primary
    val meloColors = LocalMeloColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()

    val bgColor =
        when {
            isSelected -> accent.copy(alpha = SIDEBAR_ACTIVE_PILL_ALPHA)
            isHovered -> meloColors.textPrimary.copy(alpha = SIDEBAR_HOVER_BG_ALPHA)
            else -> Color.Transparent
        }
    val tint =
        when {
            isSelected -> accent
            isHovered -> meloColors.textPrimary
            else -> meloColors.textSecondary
        }

    SidebarTooltip(text = tooltip, anchor = TooltipAnchorPosition.End) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(itemSize)
                    .clip(SidebarNavItemShape)
                    .background(bgColor)
                    .sidebarFocusRing(isFocused, accent)
                    .hoverable(interactionSource)
                    .semantics {
                        contentDescription = tooltip
                        if (role == Role.Tab) selected = isSelected
                        if (stateDesc != null) stateDescription = stateDesc
                    }.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = role,
                        onClick = onClick,
                    ),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(SidebarNavIconSize),
            )
        }
    }
}

@Composable
private fun RailDashedAddButton(
    tooltip: String,
    itemSize: Dp = SidebarRailItemSize,
    onClick: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val meloColors = LocalMeloColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    val dashColor =
        if (isHovered) {
            meloColors.textSecondary
        } else {
            meloColors.textMuted.copy(alpha = 0.55f)
        }

    SidebarTooltip(text = tooltip, anchor = TooltipAnchorPosition.End) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(itemSize)
                    .clip(SidebarNavItemShape)
                    .background(
                        if (isHovered) {
                            meloColors.textPrimary.copy(alpha = SIDEBAR_HOVER_BG_ALPHA)
                        } else {
                            Color.Transparent
                        },
                    ).drawBehind {
                        val strokeWidth = 1.dp.toPx()
                        val inset = 4.dp.toPx()
                        drawRoundRect(
                            color = dashColor,
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - inset * 2, size.height - inset * 2),
                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                            style =
                                Stroke(
                                    width = strokeWidth,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
                                ),
                        )
                    }.sidebarFocusRing(isFocused, accent)
                    .hoverable(interactionSource)
                    .semantics { contentDescription = tooltip }
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onClick,
                    ),
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = if (isHovered) meloColors.textPrimary else meloColors.textSecondary,
                modifier = Modifier.size(SidebarNavIconSize),
            )
        }
    }
}

private data class RailDropVisualState(
    val acceptsDrop: Boolean,
    val acceptsCollectionDrop: Boolean,
    val isEditableHovered: Boolean,
    val isReadOnlyHovered: Boolean,
    val isReadOnlyDuringDrag: Boolean,
    val alpha: Float,
)

private fun resolveRailDropVisualState(
    entry: SidebarPlaylistEntry,
    isDragging: Boolean,
    payload: TrackDragPayload?,
    hoveredTargetId: String?,
): RailDropVisualState {
    val acceptsDrop = entry.isLocal || entry.isLikedMusic || entry.isEditable
    val acceptsCollectionDrop = entry.isLocal || (entry.isEditable && !entry.isLikedMusic)
    val acceptsCurrentDrag =
        if (payload?.isCollectionDrag == true) {
            acceptsCollectionDrop && payload.collections.any { it.id != entry.id }
        } else {
            acceptsDrop
        }
    val isDropHovered = hoveredTargetId == entry.id
    val isReadOnlyHovered = isDropHovered && !acceptsCurrentDrag
    val isReadOnlyDuringDrag = isDragging && !acceptsCurrentDrag
    val alpha =
        when {
            isReadOnlyHovered -> 0.9f
            isReadOnlyDuringDrag -> 0.55f
            else -> 1f
        }
    return RailDropVisualState(
        acceptsDrop = acceptsDrop,
        acceptsCollectionDrop = acceptsCollectionDrop,
        isEditableHovered = isDropHovered && acceptsCurrentDrag,
        isReadOnlyHovered = isReadOnlyHovered,
        isReadOnlyDuringDrag = isReadOnlyDuringDrag,
        alpha = alpha,
    )
}

@Composable
private fun RailPlaylistItem(
    entry: SidebarPlaylistEntry,
    isPlaying: Boolean,
    itemSize: Dp = SidebarRailItemSize,
    coverSize: Dp = SidebarPlaylistCoverRailSize,
    viewportBounds: Rect? = null,
    onClick: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val readOnlyColor = MaterialTheme.colorScheme.error
    val meloColors = LocalMeloColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    val playingLabel = stringResource(Res.string.sidebar_playlist_playing_a11y)
    val dragController = LocalTrackDragController.current
    val dragState = dragController?.state
    val dropVisuals =
        resolveRailDropVisualState(
            entry = entry,
            isDragging = dragState?.isDragging == true,
            payload = dragState?.payload,
            hoveredTargetId = dragState?.hoveredTargetId,
        )
    val targetOwner = remember { Any() }
    var rawBounds by remember { mutableStateOf<Rect?>(null) }

    LaunchedEffect(
        dragController,
        entry.id,
        entry.title,
        dropVisuals.acceptsDrop,
        dropVisuals.acceptsCollectionDrop,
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
                    acceptsDrop = dropVisuals.acceptsDrop,
                    acceptsCollectionDrop = dropVisuals.acceptsCollectionDrop,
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

    val containerBg =
        when {
            dropVisuals.isEditableHovered -> accent.copy(alpha = 0.22f)
            dropVisuals.isReadOnlyHovered -> readOnlyColor.copy(alpha = 0.14f)
            isHovered -> meloColors.textPrimary.copy(alpha = SIDEBAR_HOVER_BG_ALPHA)
            else -> Color.Transparent
        }
    val borderMod =
        when {
            dropVisuals.isEditableHovered -> Modifier.border(2.dp, accent, SidebarNavItemShape)
            dropVisuals.isReadOnlyHovered ->
                Modifier.border(1.5.dp, readOnlyColor.copy(alpha = 0.6f), SidebarNavItemShape)
            else -> Modifier
        }

    SidebarTooltip(text = entry.title, anchor = TooltipAnchorPosition.End) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(itemSize)
                    .alpha(dropVisuals.alpha)
                    .onGloballyPositioned { coords ->
                        rawBounds = coords.boundsInRoot()
                    }.clip(SidebarNavItemShape)
                    .background(containerBg)
                    .then(borderMod)
                    .sidebarFocusRing(isFocused, accent)
                    .hoverable(interactionSource)
                    .semantics {
                        contentDescription = entry.title
                        if (isPlaying) stateDescription = playingLabel
                    }.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                    ),
        ) {
            SidebarPlaylistCover(
                entry = entry,
                size = coverSize,
                cornerRadius = 8.dp,
                isPlaying = isPlaying,
                showPlayingRing = true,
                showReadOnlyOverlay = dropVisuals.isReadOnlyDuringDrag,
                emphasizeReadOnly = dropVisuals.isReadOnlyHovered,
            )
        }
    }
}

@Composable
private fun RailAccountButton(
    isLoggedIn: Boolean,
    profile: AccountProfile?,
    isDarkTheme: Boolean,
    itemSize: Dp = SidebarRailItemSize,
    onToggleTheme: () -> Unit,
    onOpenAccountSettings: () -> Unit,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
    onOpenStatistics: () -> Unit = {},
) {
    val accent = MaterialTheme.colorScheme.primary
    val meloColors = LocalMeloColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    var menuExpanded by remember { mutableStateOf(false) }

    val label =
        if (isLoggedIn) {
            profile?.name?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.sidebar_account_profile)
        } else {
            stringResource(Res.string.sidebar_account_sign_in)
        }

    Box {
        SidebarTooltip(text = label, anchor = TooltipAnchorPosition.End) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(itemSize)
                        .clip(SidebarNavItemShape)
                        .background(
                            if (isHovered || menuExpanded) {
                                meloColors.textPrimary.copy(alpha = SIDEBAR_HOVER_BG_ALPHA)
                            } else {
                                Color.Transparent
                            },
                        ).sidebarFocusRing(isFocused, accent)
                        .hoverable(interactionSource)
                        .semantics { contentDescription = label }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Button,
                            onClick = { menuExpanded = true },
                        ),
            ) {
                SidebarAccountAvatar(
                    isLoggedIn = isLoggedIn,
                    profile = profile,
                    size = if (itemSize < SidebarRailItemSize) 28.dp else 32.dp,
                )
            }
        }

        SidebarAccountMenu(
            expanded = menuExpanded,
            isLoggedIn = isLoggedIn,
            profile = profile,
            isDarkTheme = isDarkTheme,
            onDismiss = { menuExpanded = false },
            onOpenAccountSettings = onOpenAccountSettings,
            onOpenStatistics = onOpenStatistics,
            onOpenLogin = onOpenLogin,
            onToggleTheme = onToggleTheme,
            onLogout = onLogout,
        )
    }
}
