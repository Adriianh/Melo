package com.github.adriianh.melo.shortcuts

import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.github.adriianh.core.domain.model.Playlist
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.search.SearchResult

/**
 * Tracks the currently keyboard-focused [Track] across all lists so queue shortcuts such as
 * `Shift+Enter` (Play next) and `Ctrl+Enter` (Add to queue) act on the focused track row.
 */
@Stable
class FocusedTrackController {
    var focusedTrack by mutableStateOf<Track?>(null)
        private set

    fun setFocused(
        track: Track,
        focused: Boolean,
    ) {
        if (focused) {
            focusedTrack = track
        } else if (focusedTrack?.id == track.id) {
            focusedTrack = null
        }
    }

    fun clearIfMatches(trackId: String) {
        if (focusedTrack?.id == trackId) {
            focusedTrack = null
        }
    }
}

sealed interface SwipeCollectionTarget {
    data class LocalPlaylist(
        val playlist: Playlist,
    ) : SwipeCollectionTarget

    data class RemotePlaylist(
        val playlist: SearchResult.Playlist,
    ) : SwipeCollectionTarget

    data class Album(
        val album: SearchResult.Album,
    ) : SwipeCollectionTarget
}

val LocalFocusedTrackController = compositionLocalOf { FocusedTrackController() }

/**
 * Executes a track-scoped action ID (e.g. `player.toggleFavorite`, `queue.playNext`,
 * `queue.addToQueue`, `player.startRadio`, `library.addToPlaylist`, `library.downloadTrack`,
 * `library.shareCurrent`) for a specific [Track].
 */
val LocalTrackActionExecutor = compositionLocalOf<(actionId: String, track: Track) -> Boolean> { { _, _ -> false } }

/**
 * Executes a collection-scoped swipe action ID (`collection.*`) for a playlist or album row
 * rendered in list mode.
 */
val LocalCollectionActionExecutor =
    compositionLocalOf<(actionId: String, target: SwipeCollectionTarget) -> Boolean> { { _, _ -> false } }

/** IDs of tracks explicitly added to the queue by the user (`QueueState.userQueueCount` slice). */
val LocalManualQueueIds = compositionLocalOf<Set<String>> { emptySet() }

/** Removes a manually queued [Track] from the queue with snackbar + Undo feedback. */
val LocalRemoveFromQueueAction = compositionLocalOf<(Track) -> Unit> { {} }
