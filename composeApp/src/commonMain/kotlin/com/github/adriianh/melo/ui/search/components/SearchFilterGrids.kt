@file:Suppress("ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.search.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.adriianh.melo.ui.components.cards.AlbumCard
import com.github.adriianh.melo.ui.components.cards.ArtistCircle
import com.github.adriianh.melo.ui.components.cards.VideoCard
import com.github.adriianh.melo.ui.components.drag.desktopCollectionDragSource
import com.github.adriianh.melo.ui.components.drag.desktopTrackDragSource
import com.github.adriianh.melo.ui.components.menu.LocalEntityContextMenu
import com.github.adriianh.melo.ui.player.QueueViewModel
import com.github.adriianh.melo.ui.playlist.merge.LocalPlaylistBatchSelection
import com.github.adriianh.melo.ui.playlist.merge.SelectedPlaylistRef
import com.github.adriianh.melo.ui.search.SearchUiState

@Composable
fun AlbumsResultsContent(
    uiState: SearchUiState,
    paddingValues: PaddingValues,
    onAlbumClick: (String) -> Unit,
    onLoadMore: () -> Unit = {},
) {
    val entityMenu = LocalEntityContextMenu.current
    val batchSelection = LocalPlaylistBatchSelection.current
    SearchResultsGrid(
        items = uiState.albumResults,
        columns = GridCells.Adaptive(150.dp),
        paddingValues = paddingValues,
        horizontalSpacing = 14.dp,
        verticalSpacing = 14.dp,
        isLoadingMore = uiState.isLoadingMore,
        hasMore = uiState.continuation != null && !uiState.isOfflineSearch,
        onLoadMore = onLoadMore,
        key = { index, album -> "album_${index}_${album.id}" },
    ) { album ->
        val albumRef = SelectedPlaylistRef.fromAlbum(album)
        AlbumCard(
            title = album.title,
            subtitle = album.author,
            artworkUrl = album.artworkUrl,
            isSelectionMode = batchSelection?.isSelectionMode == true,
            isSelected = batchSelection?.isSelected(albumRef.id) == true,
            onClick = {
                if (batchSelection?.isSelectionMode == true) {
                    batchSelection.toggle(albumRef)
                } else {
                    onAlbumClick(album.id)
                }
            },
            onLongClick = batchSelection?.let { { it.toggle(albumRef) } },
            onOpenContextMenu = entityMenu?.let { menu -> { anchor -> menu.openAlbum(album, anchor) } },
            dragModifier =
                Modifier.desktopCollectionDragSource(
                    ref = albumRef,
                    artworkUrl = album.artworkUrl,
                    subtitle = album.author,
                    onLongPressRelease = entityMenu?.let { menu -> { menu.openAlbum(album, null) } },
                    onLongPressActivate = batchSelection?.let { { it.toggle(albumRef) } },
                ),
        )
    }
}

@Composable
fun ArtistsResultsContent(
    uiState: SearchUiState,
    paddingValues: PaddingValues,
    onArtistClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onLoadMore: () -> Unit = {},
) {
    SearchResultsGrid(
        items = uiState.artistResults,
        columns = GridCells.Adaptive(120.dp),
        paddingValues = paddingValues,
        horizontalSpacing = 16.dp,
        verticalSpacing = 16.dp,
        modifier = modifier,
        isLoadingMore = uiState.isLoadingMore,
        hasMore = uiState.continuation != null && !uiState.isOfflineSearch,
        onLoadMore = onLoadMore,
        key = { index, artist -> "artist_${index}_${artist.id}" },
    ) { artist ->
        ArtistCircle(
            name = artist.name,
            artworkUrl = artist.artworkUrl,
            onClick = { onArtistClick(artist.id) },
            size = 120.dp,
        )
    }
}

@Composable
fun PlaylistsResultsContent(
    uiState: SearchUiState,
    paddingValues: PaddingValues,
    onPlaylistClick: (String, String, String?, String) -> Unit,
    modifier: Modifier = Modifier,
    onLoadMore: () -> Unit = {},
) {
    val entityMenu = LocalEntityContextMenu.current
    val batchSelection = LocalPlaylistBatchSelection.current
    SearchResultsGrid(
        items = uiState.playlistResults,
        columns = GridCells.Adaptive(150.dp),
        paddingValues = paddingValues,
        horizontalSpacing = 14.dp,
        verticalSpacing = 14.dp,
        modifier = modifier,
        isLoadingMore = uiState.isLoadingMore,
        hasMore = uiState.continuation != null && !uiState.isOfflineSearch,
        onLoadMore = onLoadMore,
        key = { index, playlist -> "pl_${index}_${playlist.id}" },
    ) { playlist ->
        val plRef = SelectedPlaylistRef.fromRemote(playlist)
        AlbumCard(
            title = playlist.title,
            subtitle = playlist.author,
            artworkUrl = playlist.artworkUrl,
            isSelectionMode = batchSelection?.isSelectionMode == true,
            isSelected = batchSelection?.isSelected(plRef.id) == true,
            onClick = {
                if (batchSelection?.isSelectionMode == true) {
                    batchSelection.toggle(plRef)
                } else {
                    onPlaylistClick(
                        playlist.id,
                        playlist.title,
                        playlist.artworkUrl,
                        playlist.author,
                    )
                }
            },
            onLongClick = batchSelection?.let { { it.toggle(plRef) } },
            onOpenContextMenu = entityMenu?.let { menu -> { anchor -> menu.openPlaylist(playlist, anchor) } },
            dragModifier =
                Modifier.desktopCollectionDragSource(
                    ref = plRef,
                    artworkUrl = playlist.artworkUrl,
                    subtitle = playlist.author,
                    onLongPressRelease = entityMenu?.let { menu -> { menu.openPlaylist(playlist, null) } },
                    onLongPressActivate = batchSelection?.let { { it.toggle(plRef) } },
                ),
        )
    }
}

@Composable
fun VideosResultsContent(
    uiState: SearchUiState,
    paddingValues: PaddingValues,
    queueViewModel: QueueViewModel,
    modifier: Modifier = Modifier,
    onLoadMore: () -> Unit = {},
) {
    SearchResultsGrid(
        items = uiState.videoResults,
        columns = GridCells.Adaptive(260.dp),
        paddingValues = paddingValues,
        horizontalSpacing = 14.dp,
        verticalSpacing = 14.dp,
        modifier = modifier,
        isLoadingMore = uiState.isLoadingMore,
        hasMore = uiState.continuation != null && !uiState.isOfflineSearch,
        onLoadMore = onLoadMore,
        key = { index, track -> "video_${index}_${track.id}" },
    ) { track ->
        VideoCard(
            title = track.title,
            subtitle = track.artist,
            artworkUrl = track.artworkUrl,
            onClick = { queueViewModel.playTrack(track) },
            dragModifier = Modifier.desktopTrackDragSource(track = track, enabled = true),
        )
    }
}
