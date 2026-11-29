package com.github.adriianh.melo.ui.palette.providers

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import com.github.adriianh.core.domain.model.HomeSection
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.melo.ui.palette.PaletteIcon
import com.github.adriianh.melo.ui.palette.PaletteMatcher
import com.github.adriianh.melo.ui.palette.PaletteProvider
import com.github.adriianh.melo.ui.palette.PaletteResult
import com.github.adriianh.melo.ui.palette.PaletteScope
import com.github.adriianh.melo.ui.palette.ResultKind
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

private const val ONLINE_BASE_SCORE = 40f
private const val ONLINE_RANK_DECAY = 2f
private const val ONLINE_MAX_ITEMS = 8

class OnlineMusicPaletteProvider(
    private val isOffline: () -> Boolean,
    private val searchSummary: suspend (String) -> List<HomeSection>,
    private val searchTracks: suspend (String) -> List<Track>,
    private val searchArtists: suspend (String) -> List<SearchResult.Artist>,
    private val searchPlaylists: suspend (String) -> List<SearchResult.Playlist>,
    private val callbacks: MusicPaletteCallbacks,
) : PaletteProvider {
    override val id: String = "online_music"
    override val isRemote: Boolean = true

    @Suppress("TooGenericExceptionCaught")
    override fun query(
        text: String,
        scope: PaletteScope,
    ): Flow<List<PaletteResult>> =
        flow {
            if (isOffline() || !scope.allowsRemote() || text.isBlank()) {
                emit(emptyList())
                return@flow
            }
            val results =
                try {
                    when (scope) {
                        PaletteScope.ARTISTS ->
                            searchArtists(text)
                                .take(ONLINE_MAX_ITEMS)
                                .mapIndexed { index, artist -> artist.toOnlineResult(text, index) }

                        PaletteScope.PLAYLISTS ->
                            searchPlaylists(text)
                                .take(ONLINE_MAX_ITEMS)
                                .mapIndexed { index, playlist -> playlist.toOnlineResult(text, index) }

                        else -> fetchSummaryOrTracks(text)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    emptyList()
                }
            emit(results)
        }

    private suspend fun fetchSummaryOrTracks(query: String): List<PaletteResult> {
        val summaryItems = searchSummary(query).flatMap { it.items }
        val rawItems =
            summaryItems.ifEmpty {
                searchTracks(query).map { SearchResult.Song(it) }
            }
        return rawItems
            .take(ONLINE_MAX_ITEMS)
            .mapIndexed { index, item -> item.toOnlineResult(query, index) }
    }

    private fun SearchResult.toOnlineResult(
        query: String,
        index: Int,
    ): PaletteResult =
        when (this) {
            is SearchResult.Song -> track.toOnlineResult(query, index)
            is SearchResult.Album -> toOnlineResult(query, index)
            is SearchResult.Artist -> toOnlineResult(query, index)
            is SearchResult.Playlist -> toOnlineResult(query, index)
        }

    private fun Track.toOnlineResult(
        query: String,
        index: Int,
    ): PaletteResult {
        val subtitle = formatTrackSubtitle(this)
        val score =
            PaletteMatcher.scoreMatch(query = query, title = title, subtitle = subtitle)
                ?: (ONLINE_BASE_SCORE - index * ONLINE_RANK_DECAY).coerceAtLeast(1f)
        return PaletteResult(
            id = id,
            kind = ResultKind.Song,
            title = title,
            subtitle = subtitle,
            icon = PaletteIcon.Cover(url = artworkUrl, fallback = Icons.Default.MusicNote),
            defaultAction = { callbacks.onPlayTrack(this) },
            actions = callbacks.trackActionsBuilder(this),
            score = score,
            isOnline = true,
        )
    }

    private fun SearchResult.Album.toOnlineResult(
        query: String,
        index: Int,
    ): PaletteResult {
        val subtitle =
            listOfNotNull(
                author.takeIf { it.isNotBlank() },
                year?.takeIf { it.isNotBlank() },
            ).joinToString(" · ").ifBlank { null }
        val score =
            PaletteMatcher.scoreMatch(query = query, title = title, subtitle = subtitle)
                ?: (ONLINE_BASE_SCORE - index * ONLINE_RANK_DECAY).coerceAtLeast(1f)
        return PaletteResult(
            id = id,
            kind = ResultKind.Album,
            title = title,
            subtitle = subtitle,
            icon = PaletteIcon.Cover(url = artworkUrl, fallback = Icons.Default.Album),
            defaultAction = { callbacks.onOpenAlbum(id, title, artworkUrl, author) },
            actions = callbacks.albumActionsBuilder(id, title, artworkUrl, author),
            score = score,
            isOnline = true,
        )
    }

    private fun SearchResult.Artist.toOnlineResult(
        query: String,
        index: Int,
    ): PaletteResult {
        val score =
            PaletteMatcher.scoreMatch(query = query, title = name, subtitle = subscriberCountText)
                ?: (ONLINE_BASE_SCORE - index * ONLINE_RANK_DECAY).coerceAtLeast(1f)
        return PaletteResult(
            id = id,
            kind = ResultKind.Artist,
            title = name,
            subtitle = subscriberCountText,
            icon = PaletteIcon.Cover(url = artworkUrl, fallback = Icons.Default.Person),
            defaultAction = { callbacks.onOpenArtist(id, name, artworkUrl) },
            actions = callbacks.artistActionsBuilder(id, name, artworkUrl),
            score = score,
            isOnline = true,
        )
    }

    private fun SearchResult.Playlist.toOnlineResult(
        query: String,
        index: Int,
    ): PaletteResult {
        val subtitle = author.ifBlank { null }
        val score =
            PaletteMatcher.scoreMatch(query = query, title = title, subtitle = subtitle)
                ?: (ONLINE_BASE_SCORE - index * ONLINE_RANK_DECAY).coerceAtLeast(1f)
        return PaletteResult(
            id = id,
            kind = ResultKind.Playlist,
            title = title,
            subtitle = subtitle,
            icon = PaletteIcon.Cover(url = artworkUrl, fallback = Icons.AutoMirrored.Filled.QueueMusic),
            defaultAction = { callbacks.onOpenPlaylist(id, title, artworkUrl, author) },
            actions = callbacks.playlistActionsBuilder(id, title, artworkUrl, author),
            score = score,
            isOnline = true,
        )
    }
}
