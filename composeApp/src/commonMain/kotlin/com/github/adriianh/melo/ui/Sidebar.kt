@file:Suppress(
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_new_playlist
import com.github.adriianh.melo.resources.sidebar_nav_landmark
import com.github.adriianh.melo.resources.sidebar_playlists_landmark
import com.github.adriianh.melo.resources.sidebar_section_playlists
import com.github.adriianh.melo.ui.navigation.MainTab
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.ui.sidebar.SidebarCollapsedRail
import com.github.adriianh.melo.ui.sidebar.SidebarExpandedFooter
import com.github.adriianh.melo.ui.sidebar.SidebarExpandedHeader
import com.github.adriianh.melo.ui.sidebar.SidebarNavItem
import com.github.adriianh.melo.ui.sidebar.SidebarPlaylistRow
import com.github.adriianh.melo.ui.sidebar.SidebarSearchButton
import com.github.adriianh.melo.ui.sidebar.sidebarAtmosphericSurface
import com.github.adriianh.melo.util.LocalMeloColors
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val SidebarCardShape = RoundedCornerShape(20.dp)
private val PlaylistsHeaderActionSize = 40.dp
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
    onToggleTheme: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenAccountSettings: () -> Unit = onOpenSettings,
    onOpenLogin: () -> Unit = {},
    onLogout: () -> Unit = {},
    onOpenCommandPalette: () -> Unit = {},
    viewModel: SidebarViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val meloColors = LocalMeloColors.current
    val effectiveReduceMotion = reduceMotion || rememberPrefersReducedMotion()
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

    Column(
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
                ),
    ) {
        Crossfade(
            targetState = collapsed,
            animationSpec =
                if (effectiveReduceMotion) snap() else tween(durationMillis = CONTENT_CROSSFADE_MS),
            label = "sidebarContent",
        ) { isCollapsed ->
            if (isCollapsed) {
                SidebarCollapsedRail(
                    selectedTab = selectedTab,
                    playlists = state.playlists,
                    showPlaylists = showPlaylistsWhenCollapsed,
                    isLoggedIn = state.isLoggedIn,
                    profile = state.profile,
                    isDarkTheme = isDarkTheme,
                    onToggleCollapsed = onToggleCollapsed,
                    onOpenCommandPalette = onOpenCommandPalette,
                    onTabSelected = onTabSelected,
                    onCreatePlaylistClick = { onTabSelected(MainTab.LIBRARY) },
                    onPlaylistClick = onPlaylistClick,
                    onToggleTheme = onToggleTheme,
                    onOpenSettings = onOpenSettings,
                    onOpenAccountSettings = onOpenAccountSettings,
                    onOpenLogin = onOpenLogin,
                    onLogout = onLogout,
                )
            } else {
                SidebarExpandedContent(
                    selectedTab = selectedTab,
                    state = state,
                    isDarkTheme = isDarkTheme,
                    onLogoClick = { onTabSelected(MainTab.HOME) },
                    onToggleCollapsed = onToggleCollapsed,
                    onOpenCommandPalette = onOpenCommandPalette,
                    onTabSelected = onTabSelected,
                    onCreatePlaylistClick = { onTabSelected(MainTab.LIBRARY) },
                    onPlaylistClick = onPlaylistClick,
                    onToggleTheme = onToggleTheme,
                    onOpenSettings = onOpenSettings,
                    onOpenAccountSettings = onOpenAccountSettings,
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
    isDarkTheme: Boolean,
    onLogoClick: () -> Unit,
    onToggleCollapsed: () -> Unit,
    onOpenCommandPalette: () -> Unit,
    onTabSelected: (MainTab) -> Unit,
    onCreatePlaylistClick: () -> Unit,
    onPlaylistClick: (String, String, String?, String) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAccountSettings: () -> Unit,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
) {
    val navLandmark = stringResource(Res.string.sidebar_nav_landmark)
    val playlistsLandmark = stringResource(Res.string.sidebar_playlists_landmark)

    Column(modifier = Modifier.fillMaxHeight()) {
        SidebarExpandedHeader(
            onLogoClick = onLogoClick,
            onToggleCollapsed = onToggleCollapsed,
        )

        SidebarSearchButton(
            onClick = onOpenCommandPalette,
            modifier = Modifier.padding(horizontal = 12.dp),
        )

        Spacer(modifier = Modifier.height(10.dp))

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
                    isSelected = selectedTab == tab,
                    onClick = { onTabSelected(tab) },
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
        ) {
            Text(
                text = stringResource(Res.string.sidebar_section_playlists),
                style = MeloType.labelSmall.copy(fontSize = 11.5.sp),
                letterSpacing = 1.2.sp,
                fontWeight = FontWeight.Bold,
                color = MeloColors.textMuted,
            )
            IconButton(
                onClick = onCreatePlaylistClick,
                modifier = Modifier.size(PlaylistsHeaderActionSize),
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(Res.string.a11y_new_playlist),
                    tint = MeloColors.textMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp)
                    .semantics { contentDescription = playlistsLandmark },
        ) {
            state.playlists.forEach { playlist ->
                SidebarPlaylistRow(
                    title = playlist.title,
                    artworkUrl = playlist.artworkUrl,
                    onClick = {
                        onPlaylistClick(
                            playlist.id,
                            playlist.title,
                            playlist.artworkUrl,
                            playlist.author,
                        )
                    },
                )
            }
        }

        SidebarExpandedFooter(
            isLoggedIn = state.isLoggedIn,
            profile = state.profile,
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme,
            onOpenSettings = onOpenSettings,
            onOpenAccountSettings = onOpenAccountSettings,
            onOpenLogin = onOpenLogin,
            onLogout = onLogout,
        )
    }
}
