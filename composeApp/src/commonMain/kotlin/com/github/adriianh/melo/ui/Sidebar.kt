@file:Suppress(
    "CyclomaticComplexMethod",
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.PlaylistIdentity
import com.github.adriianh.core.domain.model.SidebarPlaylistSort
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.sidebar_liked_music
import com.github.adriianh.melo.resources.sidebar_nav_landmark
import com.github.adriianh.melo.theme.LocalAppearanceState
import com.github.adriianh.melo.ui.library.components.PlaylistDeleteDialog
import com.github.adriianh.melo.ui.library.components.PlaylistLocalOnlyDeleteDialog
import com.github.adriianh.melo.ui.navigation.MainTab
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.ui.playlist.editor.PlaylistEditorTarget
import com.github.adriianh.melo.ui.sidebar.SidebarCollapsedRail
import com.github.adriianh.melo.ui.sidebar.SidebarCompactHeightThreshold
import com.github.adriianh.melo.ui.sidebar.SidebarExpandedFooter
import com.github.adriianh.melo.ui.sidebar.SidebarExpandedHeader
import com.github.adriianh.melo.ui.sidebar.SidebarNavItem
import com.github.adriianh.melo.ui.sidebar.SidebarPlaylistEntry
import com.github.adriianh.melo.ui.sidebar.SidebarPlaylistSections
import com.github.adriianh.melo.ui.sidebar.SidebarPlaylistsSection
import com.github.adriianh.melo.ui.sidebar.SidebarSearchButton
import com.github.adriianh.melo.ui.sidebar.buildSidebarPlaylistSections
import com.github.adriianh.melo.ui.sidebar.sidebarAtmosphericSurface
import com.github.adriianh.melo.util.LocalMeloColors
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val SidebarCardShape = RoundedCornerShape(20.dp)
private const val WIDTH_ANIM_MS = 220
private const val CONTENT_CROSSFADE_MS = 140
private const val ACCENT_ANIM_MS = 450

@Composable
internal fun MainSidebar(
    modifier: Modifier = Modifier,
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    onPlaylistClick: (String, String, String?, String) -> Unit,
    collapsed: Boolean,
    onToggleCollapsed: () -> Unit,
    isDarkTheme: Boolean = true,
    reduceMotion: Boolean = false,
    glowFactor: Float = 1.0f,
    showPlaylistsWhenCollapsed: Boolean = true,
    onCreatePlaylist: () -> Unit = {},
    onEditPlaylist: (PlaylistEditorTarget) -> Unit = {},
    onOpenLikedMusic: () -> Unit = { onTabSelected(MainTab.LIBRARY) },
    onViewAllInLibrary: () -> Unit = { onTabSelected(MainTab.LIBRARY) },
    onToggleTheme: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenAccountSettings: () -> Unit = onOpenSettings,
    onOpenStatistics: () -> Unit = {},
    isStatisticsSelected: Boolean = false,
    onOpenLogin: () -> Unit = {},
    onLogout: () -> Unit = {},
    onOpenCommandPalette: () -> Unit = {},
    viewModel: SidebarViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val meloColors = LocalMeloColors.current
    val effectiveReduceMotion =
        reduceMotion || LocalAppearanceState.current.isReducedMotion || rememberPrefersReducedMotion()
    val likedMusicTitle = stringResource(Res.string.sidebar_liked_music)
    var playlistPendingDelete by remember { mutableStateOf<SidebarPlaylistEntry?>(null) }

    val sections =
        remember(
            state.localPlaylists,
            state.playlists,
            state.remoteIdentities,
            state.isLoggedIn,
            state.hasLocalLikes,
            likedMusicTitle,
            state.sort,
            state.customOrderIds,
            state.filterQuery,
        ) {
            buildSidebarPlaylistSections(
                localPlaylists = state.localPlaylists,
                remotePlaylists = state.playlists,
                remoteIdentities = state.remoteIdentities,
                isLoggedIn = state.isLoggedIn,
                hasLocalLikes = state.hasLocalLikes,
                likedMusicTitle = likedMusicTitle,
                sort = state.sort,
                customOrderIds = state.customOrderIds,
                filterQuery = state.filterQuery,
            )
        }

    fun openEntry(entry: SidebarPlaylistEntry) {
        if (entry.isLikedMusic) {
            onOpenLikedMusic()
        } else {
            onPlaylistClick(
                entry.id,
                entry.title,
                entry.coverUri ?: entry.autoArtworks.firstOrNull(),
                entry.author,
            )
        }
    }

    fun editEntry(entry: SidebarPlaylistEntry) {
        val target =
            when {
                entry.isLocal && entry.localPlaylist != null ->
                    PlaylistEditorTarget.EditLocal(entry.localPlaylist)

                entry.remotePlaylist != null ->
                    PlaylistEditorTarget.EditRemote(
                        playlist = entry.remotePlaylist,
                        identity = entry.remoteIdentity ?: PlaylistIdentity(),
                    )

                else -> null
            }
        if (target != null) {
            onEditPlaylist(target)
        }
    }

    playlistPendingDelete?.let { target ->
        PlaylistDeleteDialog(
            playlistName = target.title,
            onConfirm = {
                viewModel.deletePlaylist(target)
                playlistPendingDelete = null
            },
            onDismiss = { playlistPendingDelete = null },
        )
    }

    state.pendingLocalOnlyDelete?.let { target ->
        PlaylistLocalOnlyDeleteDialog(
            playlistName = target.title,
            onConfirm = viewModel::confirmLocalOnlyDelete,
            onDismiss = viewModel::dismissLocalOnlyDelete,
        )
    }

    val animatedAccent by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.primary,
        animationSpec =
            if (effectiveReduceMotion) {
                snap()
            } else {
                tween(durationMillis = ACCENT_ANIM_MS, easing = FastOutSlowInEasing)
            },
        label = "sidebarAccent",
    )

    val targetTotalWidth =
        (if (collapsed) SidebarCollapsedCardWidth else SidebarExpandedCardWidth) + SidebarPanelGutter
    val sidebarWidthState =
        animateDpAsState(
            targetValue = targetTotalWidth,
            animationSpec =
                if (effectiveReduceMotion) {
                    snap()
                } else {
                    tween(durationMillis = WIDTH_ANIM_MS, easing = FastOutSlowInEasing)
                },
            label = "sidebarWidth",
        )
    val effectiveGlowFactor by animateFloatAsState(
        targetValue = if (collapsed) 0f else glowFactor,
        animationSpec =
            if (effectiveReduceMotion) {
                snap()
            } else {
                tween(durationMillis = WIDTH_ANIM_MS, easing = FastOutSlowInEasing)
            },
        label = "sidebarGlowFactor",
    )

    BoxWithConstraints(
        modifier =
            modifier
                .layout { measurable, constraints ->
                    val width = sidebarWidthState.value.roundToPx()
                    val placeable =
                        measurable.measure(
                            constraints.copy(minWidth = width, maxWidth = width),
                        )
                    layout(width, placeable.height) {
                        placeable.placeRelative(0, 0)
                    }
                }.fillMaxHeight()
                .padding(top = SidebarPanelGutter, bottom = SidebarPanelGutter, start = SidebarPanelGutter)
                .sidebarAtmosphericSurface(
                    shape = SidebarCardShape,
                    accent = animatedAccent,
                    isDarkTheme = isDarkTheme,
                    reduceTransparency = meloColors.reduceTransparency,
                    fallbackSurface = meloColors.surface0,
                    fallbackBorder = meloColors.border,
                    glowFactor = effectiveGlowFactor,
                    surfaceStyle = meloColors.surfaceStyle,
                    outlineBorder = meloColors.glassBorder,
                ),
    ) {
        val compactVertical = maxHeight < SidebarCompactHeightThreshold
        Crossfade(
            targetState = collapsed,
            animationSpec =
                if (effectiveReduceMotion) snap() else tween(durationMillis = CONTENT_CROSSFADE_MS),
            label = "sidebarContent",
            modifier = Modifier.fillMaxSize(),
        ) { isCollapsed ->
            if (isCollapsed) {
                SidebarCollapsedRail(
                    selectedTab = selectedTab,
                    entries = sections.allOrdered,
                    activePlaylistId = state.activePlaylistId,
                    isPlaybackActive = state.isPlaybackActive,
                    showPlaylists = showPlaylistsWhenCollapsed,
                    compactVertical = compactVertical,
                    isLoggedIn = state.isLoggedIn,
                    profile = state.profile,
                    isDarkTheme = isDarkTheme,
                    onToggleCollapsed = onToggleCollapsed,
                    onOpenCommandPalette = onOpenCommandPalette,
                    onTabSelected = onTabSelected,
                    onCreatePlaylistClick = onCreatePlaylist,
                    onOpenEntry = ::openEntry,
                    onToggleTheme = onToggleTheme,
                    onOpenSettings = onOpenSettings,
                    onOpenAccountSettings = onOpenAccountSettings,
                    onOpenStatistics = onOpenStatistics,
                    isStatisticsSelected = isStatisticsSelected,
                    onOpenLogin = onOpenLogin,
                    onLogout = onLogout,
                )
            } else {
                SidebarExpandedContent(
                    selectedTab = selectedTab,
                    state = state,
                    sections = sections,
                    compactVertical = compactVertical,
                    reduceMotion = effectiveReduceMotion,
                    isDarkTheme = isDarkTheme,
                    onLogoClick = { onTabSelected(MainTab.HOME) },
                    onToggleCollapsed = onToggleCollapsed,
                    onOpenCommandPalette = onOpenCommandPalette,
                    onTabSelected = onTabSelected,
                    onSortChange = viewModel::setSort,
                    onFilterChange = viewModel::setFilterQuery,
                    onCreatePlaylistClick = onCreatePlaylist,
                    onOpenEntry = ::openEntry,
                    onPlayEntry = viewModel::playPlaylist,
                    onTogglePinEntry = viewModel::togglePin,
                    onAddEntryToQueue = viewModel::addPlaylistToQueue,
                    onEditEntry = ::editEntry,
                    onDeleteEntry = { playlistPendingDelete = it },
                    onReorderUnpinned = viewModel::reorderCustomPlaylists,
                    onViewAllInLibrary = onViewAllInLibrary,
                    onToggleTheme = onToggleTheme,
                    onOpenSettings = onOpenSettings,
                    onOpenAccountSettings = onOpenAccountSettings,
                    onOpenStatistics = onOpenStatistics,
                    isStatisticsSelected = isStatisticsSelected,
                    onOpenLogin = onOpenLogin,
                    onLogout = onLogout,
                )
            }
        }
    }
}

@Composable
private fun SidebarExpandedContent(
    selectedTab: MainTab,
    state: SidebarUiState,
    sections: SidebarPlaylistSections,
    compactVertical: Boolean,
    reduceMotion: Boolean,
    isDarkTheme: Boolean,
    onLogoClick: () -> Unit,
    onToggleCollapsed: () -> Unit,
    onOpenCommandPalette: () -> Unit,
    onTabSelected: (MainTab) -> Unit,
    onSortChange: (SidebarPlaylistSort) -> Unit,
    onFilterChange: (String) -> Unit,
    onCreatePlaylistClick: () -> Unit,
    onOpenEntry: (SidebarPlaylistEntry) -> Unit,
    onPlayEntry: (SidebarPlaylistEntry) -> Unit,
    onTogglePinEntry: (SidebarPlaylistEntry) -> Unit,
    onAddEntryToQueue: (SidebarPlaylistEntry) -> Unit,
    onEditEntry: (SidebarPlaylistEntry) -> Unit,
    onDeleteEntry: (SidebarPlaylistEntry) -> Unit,
    onReorderUnpinned: (List<String>) -> Unit,
    onViewAllInLibrary: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAccountSettings: () -> Unit,
    onOpenStatistics: () -> Unit = {},
    isStatisticsSelected: Boolean = false,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
) {
    val navLandmark = stringResource(Res.string.sidebar_nav_landmark)

    Column(modifier = Modifier.fillMaxHeight()) {
        SidebarExpandedHeader(
            onLogoClick = onLogoClick,
            onToggleCollapsed = onToggleCollapsed,
            compactVertical = compactVertical,
        )

        SidebarSearchButton(
            onClick = onOpenCommandPalette,
            compactVertical = compactVertical,
            modifier = Modifier.padding(horizontal = 12.dp),
        )

        Spacer(modifier = Modifier.height(if (compactVertical) 6.dp else 10.dp))

        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .semantics { contentDescription = navLandmark },
        ) {
            MainTab.entries.forEach { tab ->
                SidebarNavItem(
                    label = stringResource(tab.titleRes),
                    icon = tab.icon,
                    isSelected =
                        (tab == MainTab.STATISTICS && isStatisticsSelected) ||
                            (!isStatisticsSelected && selectedTab == tab),
                    onClick = { onTabSelected(tab) },
                    compactVertical = compactVertical,
                )
            }
        }

        Spacer(modifier = Modifier.height(if (compactVertical) 6.dp else 12.dp))

        SidebarPlaylistsSection(
            sections = sections,
            sort = state.sort,
            filterQuery = state.filterQuery,
            activePlaylistId = state.activePlaylistId,
            isPlaybackActive = state.isPlaybackActive,
            reduceMotion = reduceMotion,
            compactVertical = compactVertical,
            onSortChange = onSortChange,
            onFilterChange = onFilterChange,
            onCreatePlaylist = onCreatePlaylistClick,
            onOpenPlaylist = onOpenEntry,
            onPlayPlaylist = onPlayEntry,
            onTogglePin = onTogglePinEntry,
            onAddToQueue = onAddEntryToQueue,
            onEditPlaylist = onEditEntry,
            onDeletePlaylist = onDeleteEntry,
            onReorderUnpinned = onReorderUnpinned,
            onViewAllInLibrary = onViewAllInLibrary,
            modifier = Modifier.weight(1f),
        )

        SidebarExpandedFooter(
            isLoggedIn = state.isLoggedIn,
            profile = state.profile,
            isDarkTheme = isDarkTheme,
            compactVertical = compactVertical,
            onToggleTheme = onToggleTheme,
            onOpenSettings = onOpenSettings,
            onOpenAccountSettings = onOpenAccountSettings,
            onOpenStatistics = onOpenStatistics,
            onOpenLogin = onOpenLogin,
            onLogout = onLogout,
        )
    }
}
