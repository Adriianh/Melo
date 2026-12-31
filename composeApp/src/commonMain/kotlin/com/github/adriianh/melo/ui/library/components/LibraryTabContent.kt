@file:Suppress("ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.library.components

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.DownloadType
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.common_action_undo
import com.github.adriianh.melo.resources.track_snackbar_removed_from_likes
import com.github.adriianh.melo.ui.components.drag.BindBatchSelectionForDrag
import com.github.adriianh.melo.ui.components.track.BatchSelectionBottomBar
import com.github.adriianh.melo.ui.components.track.TrackInteractionState
import com.github.adriianh.melo.ui.i18n.UiText
import com.github.adriianh.melo.ui.library.LibraryFilters
import com.github.adriianh.melo.ui.library.LibraryTab
import com.github.adriianh.melo.ui.library.LibraryUiState
import com.github.adriianh.melo.ui.library.LibraryViewModel
import com.github.adriianh.melo.ui.player.QueueViewModel
import com.github.adriianh.melo.ui.playlist.editor.PlaylistEditorTarget

@Composable
fun LibraryTabContent(
    modifier: Modifier = Modifier,
    tab: LibraryTab,
    state: LibraryUiState,
    filters: LibraryFilters,
    activeAccent: Color,
    isSelectionMode: Boolean,
    selectedTrackIds: Set<String>,
    interaction: TrackInteractionState,
    onPlaylistClick: (String, String, String?, String) -> Unit,
    onAlbumClick: (id: String, title: String, artwork: String?, author: String) -> Unit,
    onArtistClick: (id: String, name: String, artwork: String?) -> Unit,
    onOpenCreatePlaylist: (() -> Unit)? = null,
    onOpenEditPlaylist: ((PlaylistEditorTarget) -> Unit)? = null,
    onToggleSelectTrack: (Track) -> Unit,
    onTrackLongClick: (Track) -> Unit,
    onClearSelection: () -> Unit,
    onSelectAllToggle: (List<Track>) -> Unit,
    viewModel: LibraryViewModel,
    queueViewModel: QueueViewModel,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val isTrackLiked: (Track) -> Boolean = { track -> state.isTrackLiked(track) }
    val queuedTrackIds = interaction.rememberQueuedTrackIds()
    val isTrackDownloaded: (Track) -> Boolean = { track ->
        track.id in state.downloadedTrackIds ||
            track.id.removePrefix("piped:") in state.downloadedTrackIds ||
            track.id in state.localTrackIds
    }
    val isTrackDownloading: (Track) -> Boolean = { track ->
        track.id in state.activeDownloads || track.id.removePrefix("piped:") in state.activeDownloads
    }
    val trackDownloadProgress: (Track) -> Float = { track ->
        state.activeDownloads[track.id] ?: state.activeDownloads[track.id.removePrefix("piped:")] ?: 0f
    }
    val visibleSongs =
        when (tab) {
            LibraryTab.LIKED -> filters.likedSongs
            LibraryTab.HISTORY -> filters.history.map { it.track }
            LibraryTab.LOCAL -> filters.localTracks
            LibraryTab.DOWNLOADS -> filters.downloadedTracks.map { it.track }
            else -> emptyList()
        }
    val selectedTracks =
        remember(visibleSongs, selectedTrackIds) {
            if (selectedTrackIds.isEmpty()) emptyList() else visibleSongs.filter { it.id in selectedTrackIds }
        }
    BindBatchSelectionForDrag(
        selectedTracks = selectedTracks,
        onClearSelection = onClearSelection,
    )

    state.pendingLocalOnlyDelete?.let { target ->
        PlaylistLocalOnlyDeleteDialog(
            playlistName = target.name,
            onConfirm = viewModel::confirmLocalOnlyDelete,
            onDismiss = viewModel::dismissLocalOnlyDelete,
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        Crossfade(
            targetState = tab,
            label = "library_tab_crossfade",
            modifier = Modifier.fillMaxSize(),
        ) { currentTab ->
            when (currentTab) {
                LibraryTab.PLAYLISTS ->
                    PlaylistsTabContent(
                        customPlaylists = filters.customPlaylists,
                        remotePlaylists = filters.remotePlaylists,
                        userArtists = (state.artists.map { it.name } + state.likedSongs.map { it.artist }).distinct(),
                        onCreatePlaylist = viewModel::createPlaylist,
                        onRenamePlaylist = viewModel::renamePlaylist,
                        onDeletePlaylist = viewModel::deletePlaylist,
                        onPlaylistClick = onPlaylistClick,
                        onOpenCreatePlaylist = onOpenCreatePlaylist,
                        onOpenEditPlaylist = onOpenEditPlaylist,
                        viewMode = state.viewMode,
                        isOffline = state.isOffline,
                        offlineCustomPlaylistIds = state.offlineCustomPlaylistIds,
                        offlineRemotePlaylistIds = state.offlineRemotePlaylistIds,
                        contentPadding = contentPadding,
                    )

                LibraryTab.LIKED ->
                    LikedSongsTabContent(
                        songs = filters.likedSongs,
                        likeOriginOf = { track -> state.likeOriginOf(track) },
                        unsyncedLocalLikesCount = state.unsyncedLocalLikesCount,
                        isSyncingLocalLikes = state.isSyncingLocalLikes,
                        showSyncBanner = state.canSyncLocalLikes,
                        onSyncLocalLikes = viewModel::syncLocalLikesToYouTube,
                        onToggleLike = { track ->
                            viewModel.toggleLike(track, false)
                            interaction.snackbar.show(
                                msg = UiText.Resource(Res.string.track_snackbar_removed_from_likes),
                                vector = Icons.Default.HeartBroken,
                                action = UiText.Resource(Res.string.common_action_undo),
                                actionColor = activeAccent,
                                onAction = {
                                    viewModel.toggleLike(track, true)
                                },
                            )
                        },
                        onPlayTrack = { track ->
                            val queue =
                                if (state.isOffline) {
                                    filters.likedSongs.filter(isTrackDownloaded)
                                } else {
                                    filters.likedSongs
                                }
                            viewModel.playTrack(track, queue)
                        },
                        onMoreClick = { interaction.openContextMenu(it) },
                        onSwipeLeft = {
                            interaction.showAddedToQueueSnackbar(it, activeAccent)
                        },
                        isQueued = { track -> track.id in queuedTrackIds },
                        onRemoveFromQueue = { interaction.showRemovedFromQueueSnackbar(it, activeAccent) },
                        onSwipeRight = { track ->
                            viewModel.toggleLike(track, false)
                            interaction.snackbar.show(
                                msg = UiText.Resource(Res.string.track_snackbar_removed_from_likes),
                                vector = Icons.Default.HeartBroken,
                                action = UiText.Resource(Res.string.common_action_undo),
                                actionColor = activeAccent,
                                onAction = {
                                    viewModel.toggleLike(track, true)
                                },
                            )
                        },
                        isSelectionMode = isSelectionMode,
                        selectedTrackIds = selectedTrackIds,
                        onToggleSelectTrack = onToggleSelectTrack,
                        onTrackLongClick = onTrackLongClick,
                        isOffline = state.isOffline,
                        isDownloaded = isTrackDownloaded,
                        isDownloading = isTrackDownloading,
                        downloadProgress = trackDownloadProgress,
                        contentPadding = contentPadding,
                    )

                LibraryTab.DOWNLOADS -> {
                    val manualDownloads =
                        filters.downloadedTracks
                            .filter { it.downloadType == DownloadType.MANUAL }
                    val cachedDownloads =
                        filters.downloadedTracks
                            .filter { it.downloadType != DownloadType.MANUAL }
                    val prioritizedOfflineQueue =
                        manualDownloads.map { it.track } + cachedDownloads.map { it.track }

                    DownloadsTabContent(
                        downloadedTracks = manualDownloads,
                        isLiked = isTrackLiked,
                        onToggleLike = { track ->
                            interaction.showToggledLikeSnackbar(
                                track,
                                isTrackLiked(track),
                                activeAccent,
                            )
                        },
                        onSwipeLeft = {
                            interaction.showAddedToQueueSnackbar(it, activeAccent)
                        },
                        onSwipeRight = { track ->
                            interaction.showToggledLikeSnackbar(
                                track,
                                isTrackLiked(track),
                                activeAccent,
                            )
                        },
                        activeDownloads = state.activeDownloads,
                        onPlayTrack = { track ->
                            viewModel.playTrack(track, prioritizedOfflineQueue)
                        },
                        onPlayAll = {
                            if (prioritizedOfflineQueue.isNotEmpty()) {
                                viewModel.playTrack(
                                    prioritizedOfflineQueue.first(),
                                    prioritizedOfflineQueue,
                                )
                            }
                        },
                        onDeleteDownload = viewModel::deleteDownloadedTrack,
                        onMoreClick = { interaction.openContextMenu(it) },
                        onAlbumClick = onAlbumClick,
                        onArtistClick = onArtistClick,
                        contentPadding = contentPadding,
                    )
                }

                LibraryTab.LOCAL ->
                    LocalTabContent(
                        localTracks = filters.localTracks,
                        localLibraryPaths = state.localLibraryPaths,
                        isScanning = state.isScanningLocal,
                        isLiked = isTrackLiked,
                        onToggleLike = { track ->
                            interaction.showToggledLikeSnackbar(
                                track,
                                isTrackLiked(track),
                                activeAccent,
                            )
                        },
                        onSwipeLeft = {
                            interaction.showAddedToQueueSnackbar(it, activeAccent)
                        },
                        isQueued = { track -> track.id in queuedTrackIds },
                        onRemoveFromQueue = { interaction.showRemovedFromQueueSnackbar(it, activeAccent) },
                        onSwipeRight = { track ->
                            interaction.showToggledLikeSnackbar(
                                track,
                                isTrackLiked(track),
                                activeAccent,
                            )
                        },
                        onRescan = viewModel::scanLocalTracks,
                        onAddFolder = viewModel::addLocalLibraryPath,
                        onRemoveFolder = viewModel::removeLocalLibraryPath,
                        onPlayTrack = { track ->
                            viewModel.playTrack(track, filters.localTracks)
                        },
                        onPlayAll = {
                            if (filters.localTracks.isNotEmpty()) {
                                viewModel.playTrack(
                                    filters.localTracks.first(),
                                    filters.localTracks,
                                )
                            }
                        },
                        onMoreClick = { interaction.openContextMenu(it) },
                        contentPadding = contentPadding,
                    )

                LibraryTab.ARTISTS ->
                    ArtistsTabContent(
                        artists = filters.artists,
                        onArtistClick = onArtistClick,
                        viewMode = state.viewMode,
                        isOffline = state.isOffline,
                        offlineArtistIds = state.offlineArtistIds,
                        contentPadding = contentPadding,
                    )

                LibraryTab.ALBUMS ->
                    AlbumsTabContent(
                        albums = filters.albums,
                        onAlbumClick = { id -> onAlbumClick(id, "", null, "") },
                        viewMode = state.viewMode,
                        isOffline = state.isOffline,
                        offlineAlbumIds = state.offlineAlbumIds,
                        contentPadding = contentPadding,
                    )

                LibraryTab.HISTORY ->
                    HistoryTabContent(
                        history = filters.history,
                        isLiked = isTrackLiked,
                        onToggleLike = { track ->
                            interaction.showToggledLikeSnackbar(
                                track,
                                isTrackLiked(track),
                                activeAccent,
                            )
                        },
                        onPlayTrack = { entry ->
                            viewModel.playTrack(entry.track)
                        },
                        onMoreClick = { interaction.openContextMenu(it) },
                        onSwipeLeft = {
                            interaction.showAddedToQueueSnackbar(it, activeAccent)
                        },
                        isQueued = { track -> track.id in queuedTrackIds },
                        onRemoveFromQueue = { interaction.showRemovedFromQueueSnackbar(it, activeAccent) },
                        onSwipeRight = { track ->
                            interaction.showToggledLikeSnackbar(
                                track,
                                isTrackLiked(track),
                                activeAccent,
                            )
                        },
                        isSelectionMode = isSelectionMode,
                        selectedTrackIds = selectedTrackIds,
                        onToggleSelectTrack = onToggleSelectTrack,
                        onTrackLongClick = onTrackLongClick,
                        isOffline = state.isOffline,
                        isDownloaded = isTrackDownloaded,
                        isDownloading = isTrackDownloading,
                        downloadProgress = trackDownloadProgress,
                        contentPadding = contentPadding,
                    )
            }
        }

        BatchSelectionBottomBar(
            isVisible = isSelectionMode,
            selectedCount = selectedTrackIds.size,
            totalCount = visibleSongs.size,
            onClearSelection = onClearSelection,
            onSelectAllToggle = { onSelectAllToggle(visibleSongs) },
            onAddToPlaylist = {
                val selTracks = visibleSongs.filter { it.id in selectedTrackIds }
                interaction.openAddToPlaylist(selTracks)
            },
            onAddToQueue = {
                val selTracks = visibleSongs.filter { it.id in selectedTrackIds }
                queueViewModel.addAllToQueue(selTracks)
                interaction.snackbar.show(
                    msg = if (selTracks.size == 1) "1 canción añadida a la cola" else "${selTracks.size} canciones añadidas a la cola",
                    actionColor = activeAccent,
                )
            },
            onDownload = {
                val selTracks = visibleSongs.filter { it.id in selectedTrackIds }
                selTracks.forEach { viewModel.downloadTrack(it) }
                interaction.snackbar.show(
                    msg = "Descargando ${selTracks.size} canciones...",
                    actionColor = activeAccent,
                )
            },
            accentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
