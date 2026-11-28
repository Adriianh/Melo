package com.github.adriianh.melo.ui.palette.providers

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import com.github.adriianh.core.domain.model.Playlist
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.melo.ui.palette.PaletteIcon
import com.github.adriianh.melo.ui.palette.PaletteMatcher
import com.github.adriianh.melo.ui.palette.PaletteProvider
import com.github.adriianh.melo.ui.palette.PaletteResult
import com.github.adriianh.melo.ui.palette.PaletteScope
import com.github.adriianh.melo.ui.palette.ResultAction
import com.github.adriianh.melo.ui.palette.ResultKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

private const val SCOPE_PREFIX_BOOST = 20f
private const val LOCAL_MUSIC_BOOST = 5f

data class LibraryPaletteSnapshot(
    val songs: List<Track> = emptyList(),
    val albums: List<SearchResult.Album> = emptyList(),
    val artists: List<SearchResult.Artist> = emptyList(),
    val remotePlaylists: List<SearchResult.Playlist> = emptyList(),
    val customPlaylists: List<Playlist> = emptyList(),
)

data class MusicPaletteCallbacks(
    val onPlayTrack: (Track) -> Unit,
    val onOpenAlbum: (id: String, title: String, artwork: String?, author: String) -> Unit,
    val onOpenArtist: (id: String, name: String, artwork: String?) -> Unit,
    val onOpenPlaylist: (id: String, title: String, artwork: String?, author: String) -> Unit,
    val trackActionsBuilder: (Track) -> List<ResultAction> = { emptyList() },
    val albumActionsBuilder: (id: String, title: String, artwork: String?, author: String) -> List<ResultAction> = {
        _,
        _,
        _,
        _,
        ->
        emptyList()
    },
    val artistActionsBuilder: (id: String, name: String, artwork: String?) -> List<ResultAction> = { _, _, _ ->
        emptyList()
    },
    val playlistActionsBuilder: (id: String, title: String, artwork: String?, author: String) -> List<ResultAction> = {
        _,
        _,
        _,
        _,
        ->
        emptyList()
    },
)

class LibraryPaletteProvider(
    private val snapshotProvider: () -> LibraryPaletteSnapshot,
    private val callbacks: MusicPaletteCallbacks,
) : PaletteProvider {
    override val id: String = "library"

    override fun query(
        text: String,
        scope: PaletteScope,
    ): Flow<List<PaletteResult>> {
        val snapshot = snapshotProvider()
        val results =
            buildList {
                if (scope.allows(ResultKind.Song)) {
                    addMatchingSongs(snapshot.songs, text)
                }
                if (scope.allows(ResultKind.Album)) {
                    addMatchingAlbums(snapshot.albums, text)
                }
                if (scope.allows(ResultKind.Artist)) {
                    val boost = if (scope == PaletteScope.ARTISTS) SCOPE_PREFIX_BOOST else 0f
                    addMatchingArtists(snapshot.artists, text, boost)
                }
                if (scope.allows(ResultKind.Playlist)) {
                    val boost = if (scope == PaletteScope.PLAYLISTS) SCOPE_PREFIX_BOOST else 0f
                    addMatchingRemotePlaylists(snapshot.remotePlaylists, text, boost)
                    addMatchingCustomPlaylists(snapshot.customPlaylists, text, boost)
                }
            }
        return flowOf(results)
    }

    private fun MutableList<PaletteResult>.addMatchingSongs(
        songs: List<Track>,
        query: String,
    ) {
        songs
            .distinctBy { it.id }
            .forEach { track ->
                val subtitle = formatTrackSubtitle(track)
                val keywords =
                    listOfNotNull(
                        track.artist.takeIf { it.isNotBlank() },
                        track.album.takeIf { it.isNotBlank() },
                    )
                val score =
                    PaletteMatcher.scoreMatch(
                        query = query,
                        title = track.title,
                        subtitle = subtitle,
                        keywords = keywords,
                        prefixBoost = LOCAL_MUSIC_BOOST,
                    )
                if (score != null) {
                    add(
                        PaletteResult(
                            id = track.id,
                            kind = ResultKind.Song,
                            title = track.title,
                            subtitle = subtitle,
                            icon = PaletteIcon.Cover(url = track.artworkUrl, fallback = Icons.Default.MusicNote),
                            defaultAction = { callbacks.onPlayTrack(track) },
                            actions = callbacks.trackActionsBuilder(track),
                            score = score,
                        ),
                    )
                }
            }
    }

    private fun MutableList<PaletteResult>.addMatchingAlbums(
        albums: List<SearchResult.Album>,
        query: String,
    ) {
        albums
            .distinctBy { it.id }
            .forEach { album ->
                val subtitle =
                    listOfNotNull(
                        album.author.takeIf { it.isNotBlank() },
                        album.year?.takeIf { it.isNotBlank() },
                    ).joinToString(" · ").ifBlank { null }
                val score =
                    PaletteMatcher.scoreMatch(
                        query = query,
                        title = album.title,
                        subtitle = subtitle,
                        prefixBoost = LOCAL_MUSIC_BOOST,
                    )
                if (score != null) {
                    add(
                        PaletteResult(
                            id = album.id,
                            kind = ResultKind.Album,
                            title = album.title,
                            subtitle = subtitle,
                            icon = PaletteIcon.Cover(url = album.artworkUrl, fallback = Icons.Default.Album),
                            defaultAction = {
                                callbacks.onOpenAlbum(album.id, album.title, album.artworkUrl, album.author)
                            },
                            actions =
                                callbacks.albumActionsBuilder(
                                    album.id,
                                    album.title,
                                    album.artworkUrl,
                                    album.author,
                                ),
                            score = score,
                        ),
                    )
                }
            }
    }

    private fun MutableList<PaletteResult>.addMatchingArtists(
        artists: List<SearchResult.Artist>,
        query: String,
        prefixBoost: Float,
    ) {
        artists
            .distinctBy { it.id }
            .forEach { artist ->
                val score =
                    PaletteMatcher.scoreMatch(
                        query = query,
                        title = artist.name,
                        subtitle = artist.subscriberCountText,
                        prefixBoost = LOCAL_MUSIC_BOOST + prefixBoost,
                    )
                if (score != null) {
                    add(
                        PaletteResult(
                            id = artist.id,
                            kind = ResultKind.Artist,
                            title = artist.name,
                            subtitle = artist.subscriberCountText,
                            icon = PaletteIcon.Cover(url = artist.artworkUrl, fallback = Icons.Default.Person),
                            defaultAction = {
                                callbacks.onOpenArtist(artist.id, artist.name, artist.artworkUrl)
                            },
                            actions = callbacks.artistActionsBuilder(artist.id, artist.name, artist.artworkUrl),
                            score = score,
                        ),
                    )
                }
            }
    }

    private fun MutableList<PaletteResult>.addMatchingRemotePlaylists(
        remotePlaylists: List<SearchResult.Playlist>,
        query: String,
        prefixBoost: Float,
    ) {
        remotePlaylists
            .distinctBy { it.id }
            .forEach { playlist ->
                val score =
                    PaletteMatcher.scoreMatch(
                        query = query,
                        title = playlist.title,
                        subtitle = playlist.author.ifBlank { null },
                        prefixBoost = LOCAL_MUSIC_BOOST + prefixBoost,
                    )
                if (score != null) {
                    add(
                        PaletteResult(
                            id = playlist.id,
                            kind = ResultKind.Playlist,
                            title = playlist.title,
                            subtitle = playlist.author.ifBlank { null },
                            icon =
                                PaletteIcon.Cover(
                                    url = playlist.artworkUrl,
                                    fallback = Icons.AutoMirrored.Filled.QueueMusic,
                                ),
                            defaultAction = {
                                callbacks.onOpenPlaylist(
                                    playlist.id,
                                    playlist.title,
                                    playlist.artworkUrl,
                                    playlist.author,
                                )
                            },
                            actions =
                                callbacks.playlistActionsBuilder(
                                    playlist.id,
                                    playlist.title,
                                    playlist.artworkUrl,
                                    playlist.author,
                                ),
                            score = score,
                        ),
                    )
                }
            }
    }

    private fun MutableList<PaletteResult>.addMatchingCustomPlaylists(
        customPlaylists: List<Playlist>,
        query: String,
        prefixBoost: Float,
    ) {
        customPlaylists
            .distinctBy { it.id }
            .forEach { playlist ->
                val playlistId = "local_playlist:${playlist.id}"
                val coverUrl = playlist.artworks.firstOrNull()
                val score =
                    PaletteMatcher.scoreMatch(
                        query = query,
                        title = playlist.name,
                        prefixBoost = LOCAL_MUSIC_BOOST + prefixBoost,
                    )
                if (score != null) {
                    add(
                        PaletteResult(
                            id = playlistId,
                            kind = ResultKind.Playlist,
                            title = playlist.name,
                            subtitle = null,
                            icon =
                                PaletteIcon.Cover(
                                    url = coverUrl,
                                    fallback = Icons.AutoMirrored.Filled.QueueMusic,
                                ),
                            defaultAction = {
                                callbacks.onOpenPlaylist(playlistId, playlist.name, coverUrl, "")
                            },
                            actions = callbacks.playlistActionsBuilder(playlistId, playlist.name, coverUrl, ""),
                            score = score,
                        ),
                    )
                }
            }
    }
}

internal fun formatTrackSubtitle(track: Track): String? =
    listOfNotNull(
        track.artist.takeIf { it.isNotBlank() },
        track.album.takeIf { it.isNotBlank() && !it.equals(track.title, ignoreCase = true) },
    ).joinToString(" · ").ifBlank { null }
