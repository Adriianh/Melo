@file:Suppress("CyclomaticComplexMethod", "LongParameterList")

package com.github.adriianh.melo.shortcuts

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.ui.graphics.Color
import com.github.adriianh.core.domain.model.DownloadType
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.currentStatsDate
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.core.domain.shortcuts.ActionIds
import com.github.adriianh.core.domain.usecase.library.GetPlaylistTracksUseCase
import com.github.adriianh.core.domain.usecase.search.GetEntityDetailsUseCase
import com.github.adriianh.melo.app.AppState
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.track_snackbar_added_to_queue
import com.github.adriianh.melo.resources.track_snackbar_play_next
import com.github.adriianh.melo.ui.components.track.TrackInteractionState
import com.github.adriianh.melo.ui.i18n.UiText
import com.github.adriianh.melo.ui.library.LibraryViewModel
import com.github.adriianh.melo.ui.player.QueueViewModel
import com.github.adriianh.melo.ui.playlist.merge.PlaylistBatchSelectionController
import com.github.adriianh.melo.ui.playlist.merge.SelectedPlaylistRef
import com.github.adriianh.melo.ui.share.ShareDialogRequest
import com.github.adriianh.melo.ui.share.ShareViewModel
import com.github.adriianh.melo.util.buildTrackShareUrl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

internal fun executeTrackSwipeAction(
    actionId: String,
    track: Track,
    accent: Color,
    appState: AppState,
    trackInteraction: TrackInteractionState,
    libraryViewModel: LibraryViewModel,
    queueViewModel: QueueViewModel,
    shareViewModel: ShareViewModel,
): Boolean =
    when (actionId) {
        ActionIds.PLAYER_TOGGLE_FAVORITE -> {
            val likedSongs = libraryViewModel.uiState.value.likedSongs
            val isLiked = likedSongs.any { it.id == track.id }
            trackInteraction.showToggledLikeSnackbar(track, isLiked, accent)
            true
        }
        ActionIds.QUEUE_PLAY_NEXT -> {
            trackInteraction.showPlayNextSnackbar(track, accent)
            true
        }
        ActionIds.QUEUE_ADD_TO_QUEUE -> {
            trackInteraction.showAddedToQueueSnackbar(track, accent)
            true
        }
        ActionIds.PLAYER_START_RADIO -> {
            queueViewModel.startRadio(track)
            true
        }
        ActionIds.LIBRARY_ADD_TO_PLAYLIST -> {
            appState.globalAddToPlaylistTracks = listOf(track)
            true
        }
        ActionIds.LIBRARY_DOWNLOAD_TRACK -> {
            val downloaded =
                libraryViewModel.uiState.value.downloadedTracks.any {
                    it.track.id == track.id && it.downloadType == DownloadType.MANUAL
                }
            if (downloaded) {
                trackInteraction.deleteDownloadedTrack(track.id, accent)
            } else {
                trackInteraction.downloadTrack(track, accent)
            }
            true
        }
        ActionIds.LIBRARY_SHARE_CURRENT -> {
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
            true
        }
        else -> false
    }

internal fun executeCollectionSwipeAction(
    actionId: String,
    target: SwipeCollectionTarget,
    accent: Color,
    appState: AppState,
    coroutineScope: CoroutineScope,
    queueViewModel: QueueViewModel,
    playlistBatchSelection: PlaylistBatchSelectionController,
    getPlaylistTracksUseCase: GetPlaylistTracksUseCase,
    getEntityDetailsUseCase: GetEntityDetailsUseCase,
): Boolean =
    when (actionId) {
        ActionIds.COLLECTION_SELECT_FOR_MERGE -> {
            val ref =
                when (target) {
                    is SwipeCollectionTarget.LocalPlaylist -> SelectedPlaylistRef.fromLocal(target.playlist)
                    is SwipeCollectionTarget.RemotePlaylist -> SelectedPlaylistRef.fromRemote(target.playlist)
                    is SwipeCollectionTarget.Album -> SelectedPlaylistRef.fromAlbum(target.album)
                }
            playlistBatchSelection.toggle(ref)
            true
        }
        ActionIds.COLLECTION_PLAY,
        ActionIds.COLLECTION_PLAY_SHUFFLED,
        ActionIds.COLLECTION_PLAY_NEXT,
        ActionIds.COLLECTION_ADD_TO_QUEUE,
        ActionIds.COLLECTION_ADD_TO_PLAYLIST,
        -> {
            coroutineScope.launch {
                val tracks = resolveCollectionTracks(target, getPlaylistTracksUseCase, getEntityDetailsUseCase)
                if (tracks.isNotEmpty()) {
                    applyCollectionTracksAction(
                        actionId = actionId,
                        tracks = tracks,
                        accent = accent,
                        appState = appState,
                        queueViewModel = queueViewModel,
                    )
                }
            }
            true
        }
        else -> false
    }

private suspend fun resolveCollectionTracks(
    target: SwipeCollectionTarget,
    getPlaylistTracksUseCase: GetPlaylistTracksUseCase,
    getEntityDetailsUseCase: GetEntityDetailsUseCase,
): List<Track> =
    when (target) {
        is SwipeCollectionTarget.LocalPlaylist ->
            getPlaylistTracksUseCase(target.playlist.id).firstOrNull().orEmpty()
        is SwipeCollectionTarget.RemotePlaylist ->
            target.playlist.songs?.takeIf { it.isNotEmpty() }
                ?: (runCatching { getEntityDetailsUseCase(target.playlist) }.getOrNull() as? SearchResult.Playlist)
                    ?.songs
                    .orEmpty()
        is SwipeCollectionTarget.Album ->
            target.album.songs?.takeIf { it.isNotEmpty() }
                ?: (runCatching { getEntityDetailsUseCase(target.album) }.getOrNull() as? SearchResult.Album)
                    ?.songs
                    .orEmpty()
    }

private fun applyCollectionTracksAction(
    actionId: String,
    tracks: List<Track>,
    accent: Color,
    appState: AppState,
    queueViewModel: QueueViewModel,
) {
    when (actionId) {
        ActionIds.COLLECTION_PLAY -> queueViewModel.playTracks(tracks, 0)
        ActionIds.COLLECTION_PLAY_SHUFFLED -> queueViewModel.playShuffled(tracks)
        ActionIds.COLLECTION_PLAY_NEXT -> {
            tracks.asReversed().forEach { queueViewModel.insertTrackNext(it) }
            appState.snackbarState.show(
                msg = UiText.Resource(Res.string.track_snackbar_play_next),
                vector = Icons.AutoMirrored.Filled.PlaylistPlay,
                actionColor = accent,
            )
        }
        ActionIds.COLLECTION_ADD_TO_QUEUE -> {
            queueViewModel.addAllToQueue(tracks)
            appState.snackbarState.show(
                msg = UiText.Resource(Res.string.track_snackbar_added_to_queue),
                vector = Icons.AutoMirrored.Filled.QueueMusic,
                actionColor = accent,
            )
        }
        ActionIds.COLLECTION_ADD_TO_PLAYLIST -> appState.globalAddToPlaylistTracks = tracks
    }
}
