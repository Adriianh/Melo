@file:Suppress("FunctionNaming", "LongMethod", "CyclomaticComplexMethod", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.components.menu

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.core.domain.usecase.search.GetEntityDetailsUseCase
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.entity_menu_add_all_to_playlist
import com.github.adriianh.melo.resources.entity_menu_add_to_queue
import com.github.adriianh.melo.resources.entity_menu_merge_playlist
import com.github.adriianh.melo.resources.entity_menu_open
import com.github.adriianh.melo.resources.entity_menu_play
import com.github.adriianh.melo.resources.playlist_batch_deselect
import com.github.adriianh.melo.resources.playlist_batch_select_for_merge
import com.github.adriianh.melo.ui.components.track.SongMenuAnchor
import com.github.adriianh.melo.ui.components.track.TrackInteractionState
import com.github.adriianh.melo.ui.player.QueueViewModel
import com.github.adriianh.melo.ui.playlist.merge.LocalPlaylistBatchSelection
import com.github.adriianh.melo.ui.playlist.merge.SelectedPlaylistRef
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

sealed interface EntityContextTarget {
    data class Album(
        val album: SearchResult.Album,
    ) : EntityContextTarget

    data class Playlist(
        val playlist: SearchResult.Playlist,
    ) : EntityContextTarget
}

@Stable
class EntityContextMenuState {
    var target by mutableStateOf<EntityContextTarget?>(null)
        private set
    var anchor by mutableStateOf<SongMenuAnchor?>(null)
        private set

    fun openAlbum(
        album: SearchResult.Album,
        menuAnchor: SongMenuAnchor? = null,
    ) {
        target = EntityContextTarget.Album(album)
        anchor = menuAnchor
    }

    fun openPlaylist(
        playlist: SearchResult.Playlist,
        menuAnchor: SongMenuAnchor? = null,
    ) {
        target = EntityContextTarget.Playlist(playlist)
        anchor = menuAnchor
    }

    fun dismiss() {
        target = null
        anchor = null
    }
}

@Composable
fun rememberEntityContextMenuState(): EntityContextMenuState = remember { EntityContextMenuState() }

val LocalEntityContextMenu = compositionLocalOf<EntityContextMenuState?> { null }

@Composable
fun EntityContextMenuHost(
    state: EntityContextMenuState,
    queueViewModel: QueueViewModel,
    interaction: TrackInteractionState,
    onOpenAlbum: (SearchResult.Album) -> Unit,
    onOpenPlaylist: (SearchResult.Playlist) -> Unit,
    modifier: Modifier = Modifier,
    getEntityDetailsUseCase: GetEntityDetailsUseCase = koinInject(),
) {
    val current = state.target ?: return
    val batchSelection = LocalPlaylistBatchSelection.current
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary

    val resolveTracks: suspend () -> List<Track> = {
        when (current) {
            is EntityContextTarget.Album ->
                current.album.songs?.takeIf { it.isNotEmpty() }
                    ?: (runCatching { getEntityDetailsUseCase(current.album) }.getOrNull() as? SearchResult.Album)
                        ?.songs
                        .orEmpty()

            is EntityContextTarget.Playlist ->
                current.playlist.songs?.takeIf { it.isNotEmpty() }
                    ?: (runCatching { getEntityDetailsUseCase(current.playlist) }.getOrNull() as? SearchResult.Playlist)
                        ?.songs
                        .orEmpty()
        }
    }

    val popupOffset =
        when (val a = state.anchor) {
            is SongMenuAnchor.Point -> IntOffset(a.offset.x.toInt(), a.offset.y.toInt())
            is SongMenuAnchor.Bounds -> IntOffset(a.rect.left.toInt(), a.rect.bottom.toInt())
            null -> IntOffset(0, 0)
        }

    val sheetTitle =
        when (current) {
            is EntityContextTarget.Album -> current.album.title
            is EntityContextTarget.Playlist -> current.playlist.title
        }
    val sheetSubtitle =
        when (current) {
            is EntityContextTarget.Album -> current.album.author
            is EntityContextTarget.Playlist -> current.playlist.author
        }

    Box(modifier = modifier) {
        MeloContextMenu(
            expanded = true,
            onDismissRequest = state::dismiss,
            alignment = Alignment.TopStart,
            offset = popupOffset,
            sheetTitle = sheetTitle,
            sheetSubtitle = sheetSubtitle,
        ) {
            MeloContextMenuItem(
                text = stringResource(Res.string.entity_menu_open),
                icon = Icons.AutoMirrored.Filled.OpenInNew,
                onClick = {
                    state.dismiss()
                    when (current) {
                        is EntityContextTarget.Album -> onOpenAlbum(current.album)
                        is EntityContextTarget.Playlist -> onOpenPlaylist(current.playlist)
                    }
                },
            )
            MeloContextMenuItem(
                text = stringResource(Res.string.entity_menu_play),
                icon = Icons.Default.PlayArrow,
                iconTint = accent,
                onClick = {
                    state.dismiss()
                    scope.launch {
                        val tracks = resolveTracks()
                        if (tracks.isNotEmpty()) queueViewModel.playTracks(tracks, 0)
                    }
                },
            )
            MeloContextMenuItem(
                text = stringResource(Res.string.entity_menu_add_to_queue),
                icon = Icons.AutoMirrored.Filled.QueueMusic,
                onClick = {
                    state.dismiss()
                    scope.launch {
                        val tracks = resolveTracks()
                        if (tracks.isNotEmpty()) queueViewModel.addAllToQueue(tracks)
                    }
                },
            )
            MeloContextMenuItem(
                text = stringResource(Res.string.entity_menu_add_all_to_playlist),
                icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                onClick = {
                    state.dismiss()
                    scope.launch {
                        val tracks = resolveTracks()
                        if (tracks.isNotEmpty()) interaction.openAddToPlaylist(tracks)
                    }
                },
            )

            if (batchSelection != null) {
                val ref =
                    when (current) {
                        is EntityContextTarget.Playlist -> SelectedPlaylistRef.fromRemote(current.playlist)
                        is EntityContextTarget.Album -> SelectedPlaylistRef.fromAlbum(current.album)
                    }
                val isSelected = batchSelection.isSelected(ref.id)
                MeloContextMenuDivider()
                MeloContextMenuItem(
                    text = stringResource(Res.string.entity_menu_merge_playlist),
                    icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                    iconTint = accent,
                    onClick = {
                        state.dismiss()
                        batchSelection.openMergeWithSingle(ref)
                    },
                )
                MeloContextMenuItem(
                    text =
                        stringResource(
                            if (isSelected) {
                                Res.string.playlist_batch_deselect
                            } else {
                                Res.string.playlist_batch_select_for_merge
                            },
                        ),
                    icon = Icons.Default.Checklist,
                    iconTint = accent,
                    onClick = {
                        state.dismiss()
                        batchSelection.toggle(ref)
                    },
                )
            }
        }
    }
}
