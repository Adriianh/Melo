@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.sidebar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.AccountProfile
import com.github.adriianh.core.domain.model.PlaylistAccent
import com.github.adriianh.core.domain.model.PlaylistIcon
import com.github.adriianh.core.domain.model.SidebarPlaylistSort
import com.github.adriianh.melo.theme.MeloTheme
import com.github.adriianh.melo.ui.FloatingNavigationBar
import com.github.adriianh.melo.ui.SidebarCollapsedCardWidth
import com.github.adriianh.melo.ui.SidebarExpandedCardWidth
import com.github.adriianh.melo.ui.navigation.MainTab
import com.github.adriianh.melo.util.LocalMeloColors
import org.jetbrains.compose.resources.stringResource

private val PreviewCardShape = RoundedCornerShape(20.dp)

private val PreviewProfile =
    AccountProfile(
        name = "Adrián",
        email = "adrian@melo.app",
        avatarUrl = null,
    )

private val PreviewEntries =
    listOf(
        SidebarPlaylistEntry(
            id = SIDEBAR_LIKED_MUSIC_ID,
            title = "Música que me gusta",
            isLikedMusic = true,
            isPinned = true,
        ),
        SidebarPlaylistEntry(
            id = "local:1",
            title = "Road trip",
            isLocal = true,
            localId = 1L,
            isEditable = true,
            isPinned = true,
            accent = PlaylistAccent.Preset("blue"),
            icon = PlaylistIcon.Vector("headphones"),
        ),
        SidebarPlaylistEntry(
            id = "local:2",
            title = "Late night coding",
            isLocal = true,
            localId = 2L,
            isEditable = true,
            isPinned = false,
            accent = PlaylistAccent.Preset("lavender"),
            icon = PlaylistIcon.Emoji("🌙"),
        ),
        SidebarPlaylistEntry(
            id = "PL_REMOTE_1",
            title = "Indie Essentials",
            author = "YouTube Music",
            isLocal = false,
            isEditable = false,
            isPinned = false,
        ),
    )

private val PreviewSections =
    SidebarPlaylistSections(
        pinned = PreviewEntries.take(2),
        unpinned = PreviewEntries.drop(2),
        totalCount = PreviewEntries.size,
        userPinnedCount = 1,
    )

@Composable
private fun SidebarExpandedPreviewContent(isDarkTheme: Boolean) {
    MeloTheme(isDarkTheme = isDarkTheme) {
        val meloColors = LocalMeloColors.current
        Box(
            modifier =
                Modifier
                    .background(meloColors.surface0)
                    .padding(12.dp),
        ) {
            Column(
                modifier =
                    Modifier
                        .width(SidebarExpandedCardWidth)
                        .height(720.dp)
                        .sidebarAtmosphericSurface(
                            shape = PreviewCardShape,
                            accent = MaterialTheme.colorScheme.primary,
                            isDarkTheme = isDarkTheme,
                            reduceTransparency = false,
                            fallbackSurface = meloColors.surface0,
                            fallbackBorder = meloColors.border,
                            glowFactor = 1f,
                        ),
            ) {
                SidebarExpandedHeader(onLogoClick = {}, onToggleCollapsed = {})
                SidebarSearchButton(onClick = {}, modifier = Modifier.padding(horizontal = 12.dp))
                Spacer(modifier = Modifier.height(10.dp))
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                ) {
                    MainTab.entries.forEach { tab ->
                        SidebarNavItem(
                            label = stringResource(tab.titleRes),
                            icon = tab.icon,
                            isSelected = tab == MainTab.HOME,
                            onClick = {},
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                SidebarPlaylistsSection(
                    sections = PreviewSections,
                    sort = SidebarPlaylistSort.RECENT,
                    filterQuery = "",
                    activePlaylistId = "local:1",
                    isPlaybackActive = true,
                    reduceMotion = true,
                    onSortChange = {},
                    onFilterChange = {},
                    onCreatePlaylist = {},
                    onOpenPlaylist = {},
                    onPlayPlaylist = {},
                    onTogglePin = {},
                    onAddToQueue = {},
                    onEditPlaylist = {},
                    onDeletePlaylist = {},
                    onReorderUnpinned = {},
                    onViewAllInLibrary = {},
                    modifier = Modifier.weight(1f),
                )
                SidebarExpandedFooter(
                    isLoggedIn = true,
                    profile = PreviewProfile,
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = {},
                    onOpenSettings = {},
                    onOpenAccountSettings = {},
                    onOpenLogin = {},
                    onLogout = {},
                )
            }
        }
    }
}

@Composable
private fun SidebarRailPreviewContent(isDarkTheme: Boolean) {
    MeloTheme(isDarkTheme = isDarkTheme) {
        val meloColors = LocalMeloColors.current
        Box(
            modifier =
                Modifier
                    .background(meloColors.surface0)
                    .padding(12.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .width(SidebarCollapsedCardWidth)
                        .height(720.dp)
                        .sidebarAtmosphericSurface(
                            shape = PreviewCardShape,
                            accent = MaterialTheme.colorScheme.primary,
                            isDarkTheme = isDarkTheme,
                            reduceTransparency = false,
                            fallbackSurface = meloColors.surface0,
                            fallbackBorder = meloColors.border,
                            glowFactor = 0f,
                        ),
            ) {
                SidebarCollapsedRail(
                    selectedTab = MainTab.LIBRARY,
                    entries = PreviewEntries,
                    activePlaylistId = "local:1",
                    isPlaybackActive = true,
                    showPlaylists = true,
                    isLoggedIn = true,
                    profile = PreviewProfile,
                    isDarkTheme = isDarkTheme,
                    onToggleCollapsed = {},
                    onOpenCommandPalette = {},
                    onTabSelected = {},
                    onCreatePlaylistClick = {},
                    onOpenEntry = {},
                    onToggleTheme = {},
                    onOpenSettings = {},
                    onOpenAccountSettings = {},
                    onOpenLogin = {},
                    onLogout = {},
                )
            }
        }
    }
}

@Composable
private fun CompactNavPreviewContent(
    isDarkTheme: Boolean,
    selectedTab: MainTab,
) {
    MeloTheme(isDarkTheme = isDarkTheme) {
        val meloColors = LocalMeloColors.current
        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(meloColors.surface0)
                    .padding(bottom = 16.dp),
        ) {
            FloatingNavigationBar(
                selectedTab = selectedTab,
                onTabSelected = {},
                isDarkTheme = isDarkTheme,
                reduceMotion = true,
            )
        }
    }
}

@Preview(widthDp = 280, heightDp = 744)
@Composable
internal fun PreviewSidebarExpandedDark() {
    SidebarExpandedPreviewContent(isDarkTheme = true)
}

@Preview(widthDp = 280, heightDp = 744)
@Composable
internal fun PreviewSidebarExpandedLight() {
    SidebarExpandedPreviewContent(isDarkTheme = false)
}

@Preview(widthDp = 96, heightDp = 744)
@Composable
internal fun PreviewSidebarCollapsedRailDark() {
    SidebarRailPreviewContent(isDarkTheme = true)
}

@Preview(widthDp = 96, heightDp = 744)
@Composable
internal fun PreviewSidebarCollapsedRailLight() {
    SidebarRailPreviewContent(isDarkTheme = false)
}

@Preview(widthDp = 390, heightDp = 120)
@Composable
internal fun PreviewCompactBottomNavDark() {
    CompactNavPreviewContent(isDarkTheme = true, selectedTab = MainTab.HOME)
}

@Preview(widthDp = 390, heightDp = 120)
@Composable
internal fun PreviewCompactBottomNavLight() {
    CompactNavPreviewContent(isDarkTheme = false, selectedTab = MainTab.LIBRARY)
}
