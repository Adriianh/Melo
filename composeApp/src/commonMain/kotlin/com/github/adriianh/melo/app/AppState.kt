@file:Suppress(
    "FunctionNaming",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.github.adriianh.core.domain.model.RankingSort
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.update.AppRelease
import com.github.adriianh.core.domain.model.update.UpdateState
import com.github.adriianh.melo.ui.components.feedback.MeloSnackbarState
import com.github.adriianh.melo.ui.login.LoginUiState
import com.github.adriianh.melo.ui.navigation.MainTab
import com.github.adriianh.melo.ui.navigation.ScreenRoute
import com.github.adriianh.melo.ui.playlist.editor.PlaylistEditorTarget
import com.github.adriianh.melo.ui.settings.SettingsCategory

internal data class AppOverlayState(
    val settings: Settings,
    val loginState: LoginUiState,
    val updateState: UpdateState,
    val postUpdateRelease: AppRelease?,
    val isDarkTheme: Boolean,
    val isOfflineMode: Boolean,
    val hasTrack: Boolean,
    val isPlaying: Boolean,
    val isCompact: Boolean,
)

internal data class RankingsNavSnapshot(
    val tab: RankingTab,
    val period: StatsPeriod,
    val sort: RankingSort,
    val searchQuery: String,
    val firstVisibleItemIndex: Int = 0,
    val firstVisibleItemScrollOffset: Int = 0,
    val selectedEntityId: String? = null,
)

@Stable
internal class AppState {
    val snackbarState: MeloSnackbarState = MeloSnackbarState()
    val isSelectionMode: MutableState<Boolean> = mutableStateOf(false)

    var selectedTab by mutableStateOf(MainTab.HOME)
        private set
    var navigationStack by mutableStateOf(listOf<ScreenRoute>(ScreenRoute.Home))
        private set
    var showSettingsSheet by mutableStateOf(false)
    var settingsInitialCategory by mutableStateOf<SettingsCategory?>(null)
    var highlightedSettingId by mutableStateOf<String?>(null)
    var showCommandPalette by mutableStateOf(false)
    var showShortcutsHelp by mutableStateOf(false)
    var showLoginDialog by mutableStateOf(false)
    var isNowPlayingExpanded by mutableStateOf(false)
    var lastNowPlayingShowLyrics by mutableStateOf<Boolean?>(null)
    var queueToggleTick by mutableIntStateOf(0)
    var lyricsToggleTick by mutableIntStateOf(0)
    var focusSearchTick by mutableIntStateOf(0)
    var playlistEditorTarget by mutableStateOf<PlaylistEditorTarget?>(null)
    var globalAddToPlaylistTracks by mutableStateOf<List<Track>?>(null)
    var activeWrappedYear by mutableStateOf<Int?>(null)
    var rankingsNavSnapshot by mutableStateOf<RankingsNavSnapshot?>(null)

    val currentScreen: ScreenRoute
        get() = navigationStack.lastOrNull() ?: ScreenRoute.Home

    val isDetailScreen: Boolean
        get() =
            currentScreen is ScreenRoute.Album ||
                currentScreen is ScreenRoute.Playlist ||
                currentScreen is ScreenRoute.Artist ||
                currentScreen is ScreenRoute.StatsDetail

    val isAmbientCanvasEnabled: Boolean
        get() = !isNowPlayingExpanded

    fun selectTab(tab: MainTab) {
        selectedTab = tab
        navigationStack =
            when (tab) {
                MainTab.HOME -> listOf(ScreenRoute.Home)
                MainTab.SEARCH -> listOf(ScreenRoute.Search)
                MainTab.LIBRARY -> listOf(ScreenRoute.Library)
                MainTab.STATISTICS -> listOf(ScreenRoute.Statistics)
            }
    }

    fun navigateTo(destination: ScreenRoute) {
        navigationStack = navigationStack + destination
    }

    fun navigateBack() {
        if (navigationStack.size > 1) {
            navigationStack = navigationStack.dropLast(1)
        }
    }

    fun openSettings(
        category: SettingsCategory? = null,
        settingId: String? = null,
    ) {
        isNowPlayingExpanded = false
        settingsInitialCategory = category
        highlightedSettingId = settingId
        showSettingsSheet = true
    }

    fun closeSettings() {
        showSettingsSheet = false
        settingsInitialCategory = null
        highlightedSettingId = null
    }

    fun openNowPlaying() {
        showSettingsSheet = false
        isNowPlayingExpanded = true
    }

    fun openWrapped(year: Int) {
        showSettingsSheet = false
        isNowPlayingExpanded = false
        activeWrappedYear = year
    }

    fun closeWrapped() {
        activeWrappedYear = null
    }

    fun navigateFromOverlay(destination: ScreenRoute) {
        showSettingsSheet = false
        isNowPlayingExpanded = false
        navigateTo(destination)
    }

    fun selectTabFromOverlay(tab: MainTab) {
        showSettingsSheet = false
        isNowPlayingExpanded = false
        selectTab(tab)
    }

    fun openCreatePlaylistDialog(initialName: String = "") {
        playlistEditorTarget = PlaylistEditorTarget.Create(initialName)
    }

    fun openEditPlaylistDialog(target: PlaylistEditorTarget) {
        playlistEditorTarget = target
    }

    fun closePlaylistEditor() {
        playlistEditorTarget = null
    }
}

@Composable
internal fun rememberAppState(): AppState = remember { AppState() }
