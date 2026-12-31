@file:Suppress("LongParameterList", "CyclomaticComplexMethod")

package com.github.adriianh.melo.shortcuts

import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.currentStatsDate
import com.github.adriianh.core.domain.shortcuts.ActionIds
import com.github.adriianh.melo.app.AppState
import com.github.adriianh.melo.ui.navigation.MainTab
import com.github.adriianh.melo.ui.player.PlayerViewModel
import com.github.adriianh.melo.ui.player.QueueViewModel
import com.github.adriianh.melo.ui.share.ShareDialogRequest
import com.github.adriianh.melo.ui.share.ShareViewModel
import com.github.adriianh.melo.util.buildTrackShareUrl

private const val SEEK_STEP_MS = 10_000L
private const val VOLUME_STEP = 0.05f

internal class AppShortcutActionExecutor(
    private val appState: AppState,
    private val playerViewModel: PlayerViewModel,
    private val queueViewModel: QueueViewModel,
    private val shareViewModel: ShareViewModel,
    private val contextStack: ShortcutContextStack,
    private val searchFocusController: SearchFocusController,
    private val focusedTrackController: FocusedTrackController,
    private val refreshController: RefreshController,
    private val isCompact: Boolean,
    private val onExecuteTrackAction: (String, Track) -> Boolean,
    private val onToggleSidebar: () -> Unit,
    private val onToggleTheme: () -> Unit,
    private val onToggleOfflineMode: () -> Unit,
    private val onCheckUpdates: () -> Unit,
    private val onOpenLikedMusic: () -> Unit,
    private val onToggleFullscreen: () -> Unit,
) {
    fun execute(actionId: String): Boolean =
        when (actionId) {
            ActionIds.PLAYER_PLAY_PAUSE -> runWithTrack { playerViewModel.togglePlayPause() }
            ActionIds.PLAYER_NEXT -> runWithTrack { playerViewModel.playNext() }
            ActionIds.PLAYER_PREVIOUS -> runWithTrack { playerViewModel.playPrevious() }
            ActionIds.PLAYER_SEEK_FORWARD -> seekBy(SEEK_STEP_MS)
            ActionIds.PLAYER_SEEK_BACKWARD -> seekBy(-SEEK_STEP_MS)
            ActionIds.PLAYER_VOLUME_UP -> adjustVolume(VOLUME_STEP)
            ActionIds.PLAYER_VOLUME_DOWN -> adjustVolume(-VOLUME_STEP)
            ActionIds.PLAYER_MUTE -> runTrue { playerViewModel.toggleMute() }
            ActionIds.PLAYER_SHUFFLE -> runTrue { playerViewModel.toggleShuffle() }
            ActionIds.PLAYER_REPEAT -> runTrue { playerViewModel.toggleRepeat() }
            ActionIds.PLAYER_TOGGLE_FAVORITE -> runWithTrack { playerViewModel.toggleFavorite() }
            ActionIds.PLAYER_OPEN_NOW_PLAYING ->
                runWithTrack {
                    appState.isNowPlayingExpanded = !appState.isNowPlayingExpanded
                }
            ActionIds.PLAYER_TOGGLE_LYRICS -> runWithTrack { appState.lyricsToggleTick++ }
            ActionIds.PLAYER_TOGGLE_LYRICS_TRANSLATION -> runWithTrack { playerViewModel.toggleTranslation() }
            ActionIds.PLAYER_START_RADIO -> startCurrentRadio()
            ActionIds.NAV_COMMAND_PALETTE -> toggleCommandPalette()
            ActionIds.NAV_HOME -> runTrue { appState.selectTabFromOverlay(MainTab.HOME) }
            ActionIds.NAV_EXPLORE -> runTrue { appState.selectTabFromOverlay(MainTab.SEARCH) }
            ActionIds.NAV_LIBRARY -> runTrue { appState.selectTabFromOverlay(MainTab.LIBRARY) }
            ActionIds.NAV_STATISTICS -> runTrue { appState.selectTabFromOverlay(MainTab.STATISTICS) }
            ActionIds.NAV_BACK -> runTrue { appState.navigateBack() }
            ActionIds.NAV_FOCUS_SEARCH -> focusSearch()
            ActionIds.NAV_LIKED_MUSIC -> runTrue { onOpenLikedMusic() }
            ActionIds.LIBRARY_NEW_PLAYLIST -> runTrue { appState.openCreatePlaylistDialog() }
            ActionIds.LIBRARY_TOGGLE_OFFLINE -> runTrue { onToggleOfflineMode() }
            ActionIds.LIBRARY_SHARE_CURRENT -> shareCurrentTrack()
            ActionIds.LIBRARY_ADD_TO_PLAYLIST ->
                runWithTargetTrack(ActionIds.LIBRARY_ADD_TO_PLAYLIST, allowCurrentFallback = true)
            ActionIds.LIBRARY_DOWNLOAD_TRACK ->
                runWithTargetTrack(ActionIds.LIBRARY_DOWNLOAD_TRACK, allowCurrentFallback = true)
            ActionIds.QUEUE_TOGGLE -> runTrue { appState.queueToggleTick++ }
            ActionIds.QUEUE_PLAY_NEXT -> runWithTargetTrack(ActionIds.QUEUE_PLAY_NEXT)
            ActionIds.QUEUE_ADD_TO_QUEUE -> runWithTargetTrack(ActionIds.QUEUE_ADD_TO_QUEUE)
            ActionIds.QUEUE_CLEAR -> runTrue { queueViewModel.clearUpcomingQueue() }
            ActionIds.WINDOW_TOGGLE_SIDEBAR -> if (isCompact) false else runTrue(onToggleSidebar)
            ActionIds.WINDOW_SETTINGS -> toggleSettings()
            ActionIds.WINDOW_SHORTCUTS_HELP ->
                runTrue {
                    appState.showShortcutsHelp = !appState.showShortcutsHelp
                }
            ActionIds.WINDOW_FULLSCREEN -> runTrue { onToggleFullscreen() }
            ActionIds.WINDOW_TOGGLE_THEME -> runTrue { onToggleTheme() }
            ActionIds.WINDOW_CHECK_UPDATES -> runTrue { onCheckUpdates() }
            ActionIds.WINDOW_REFRESH -> refreshController.triggerRefresh()
            else -> false
        }

    private fun runTrue(block: () -> Unit): Boolean {
        block()
        return true
    }

    private fun runWithTrack(block: () -> Unit): Boolean {
        val hasTrack = playerViewModel.playbackState.value.currentTrack != null
        if (hasTrack) block()
        return hasTrack
    }

    private fun runWithTargetTrack(
        actionId: String,
        allowCurrentFallback: Boolean = false,
    ): Boolean {
        val fallback = if (allowCurrentFallback) playerViewModel.playbackState.value.currentTrack else null
        val track = focusedTrackController.focusedTrack ?: fallback ?: return false
        return onExecuteTrackAction(actionId, track)
    }

    private fun seekBy(deltaMs: Long): Boolean {
        val progress = playerViewModel.progressState.value
        val duration = progress.durationMs.takeIf { it > 0L } ?: playerViewModel.stableUiState.value.durationMs
        if (duration <= 0L) return false
        val target = (progress.progressMs + deltaMs).coerceIn(0L, duration)
        playerViewModel.seekTo(target)
        return true
    }

    private fun adjustVolume(delta: Float): Boolean {
        val next = (playerViewModel.volume.value + delta).coerceIn(0f, 1f)
        playerViewModel.setVolume(next)
        return true
    }

    private fun startCurrentRadio(): Boolean {
        val track = playerViewModel.playbackState.value.currentTrack ?: return false
        queueViewModel.startRadio(track)
        return true
    }

    private fun focusSearch(): Boolean =
        when {
            contextStack.hasModalDialog -> searchFocusController.focusActiveSearch(modalOnly = true)
            !appState.isNowPlayingExpanded && searchFocusController.focusActiveSearch(modalOnly = false) -> true
            else -> {
                searchFocusController.pendingNavigateToSearchFocus = true
                appState.selectTabFromOverlay(MainTab.SEARCH)
                appState.focusSearchTick++
                true
            }
        }

    private fun toggleCommandPalette(): Boolean {
        if (isCompact) return false
        appState.showCommandPalette = !appState.showCommandPalette
        return true
    }

    private fun toggleSettings(): Boolean {
        if (appState.showSettingsSheet) {
            appState.closeSettings()
        } else {
            appState.openSettings()
        }
        return true
    }

    private fun shareCurrentTrack(): Boolean {
        val track = playerViewModel.playbackState.value.currentTrack ?: return false
        shareViewModel.open(
            ShareDialogRequest.Entity(
                tab = RankingTab.SONGS,
                entityId = track.id,
                title = track.title,
                subtitle = track.artist,
                artworkUrl = track.artworkUrl,
                period = StatsPeriod.Year(currentStatsDate().year),
                publicUrl = buildTrackShareUrl(track),
                preferLinkTab = true,
            ),
        )
        return true
    }
}
