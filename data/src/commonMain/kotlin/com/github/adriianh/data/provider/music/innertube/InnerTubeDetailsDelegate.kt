@file:Suppress("LongMethod", "CyclomaticComplexMethod", "ReturnCount", "TooGenericExceptionCaught")

package com.github.adriianh.data.provider.music.innertube

import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.core.domain.provider.MusicProvider
import com.github.adriianh.innertube.YouTube
import com.github.adriianh.innertube.models.AlbumItem
import com.github.adriianh.innertube.models.ArtistItem
import com.github.adriianh.innertube.models.PlaylistItem
import com.github.adriianh.innertube.models.SongItem
import com.github.adriianh.innertube.models.WatchEndpoint
import com.github.adriianh.innertube.models.YouTubeClient
import com.github.adriianh.innertube.utils.completed
import kotlin.time.ComparableTimeMark
import kotlin.time.TimeSource

private const val DETAILS_CACHE_TTL_MS = 3_600_000L
private const val DETAILS_CACHE_MAX_SIZE = 30

internal class InnerTubeDetailsDelegate(
    private val fallback: MusicProvider?,
) {
    private val artistCache = mutableMapOf<String, CachedArtist>()
    private val albumCache = mutableMapOf<String, CachedAlbum>()

    private data class CachedArtist(
        val result: SearchResult.Artist,
        val createdAt: ComparableTimeMark = TimeSource.Monotonic.markNow(),
    )

    private data class CachedAlbum(
        val result: SearchResult.Album,
        val createdAt: ComparableTimeMark = TimeSource.Monotonic.markNow(),
    )

    suspend fun getTrack(id: String): Track? {
        val videoId = id.removePrefix("piped:")
        if (videoId.isBlank()) return null

        try {
            val nextResult = YouTube.next(WatchEndpoint(videoId = videoId)).getOrNull()
            val songItem = nextResult?.items?.firstOrNull()
            if (songItem != null) {
                val validArtists = extractArtistNames(songItem.artists)
                val artistName = validArtists.joinToString(", ").ifEmpty { "Unknown" }
                val durationMs = songItem.duration?.times(1000L) ?: 0L
                val albumName = songItem.album?.name.orEmpty()
                return Track(
                    id = "piped:$videoId",
                    title = songItem.title,
                    artist = artistName,
                    durationMs = durationMs,
                    album = albumName,
                    genres = emptyList(),
                    artworkUrl = songItem.thumbnail,
                    sourceId = videoId,
                    artists = validArtists,
                )
            }
        } catch (_: Exception) {
        }

        return try {
            val details = YouTube.player(videoId, null, YouTubeClient.WEB_REMIX).getOrNull()?.videoDetails
            if (details != null) {
                Track(
                    id = "piped:$videoId",
                    title = details.title.orEmpty(),
                    artist = details.author.orEmpty(),
                    durationMs = (details.lengthSeconds?.toLongOrNull() ?: 0L) * 1000L,
                    album = "",
                    genres = emptyList(),
                    artworkUrl =
                        details.thumbnail
                            ?.thumbnails
                            ?.lastOrNull()
                            ?.url,
                    sourceId = videoId,
                )
            } else {
                fallback?.getTrack(id)
            }
        } catch (_: Exception) {
            fallback?.getTrack(id)
        }
    }

    suspend fun getAlbumDetails(id: String): SearchResult.Album? {
        val cleanId = id.removePrefix("piped:").removePrefix("itunes:")

        albumCache[cleanId]?.let {
            if (it.createdAt.elapsedNow().inWholeMilliseconds < DETAILS_CACHE_TTL_MS) {
                return it.result
            }
        }

        var response = YouTube.album(cleanId)
        var result = response.getOrNull()

        if (result == null || result.songs.isEmpty()) {
            val candidateAlbum = findRelevantAlbumCandidate(cleanId)
            if (candidateAlbum != null && candidateAlbum.browseId != cleanId) {
                albumCache[candidateAlbum.browseId]?.let {
                    if (it.createdAt.elapsedNow().inWholeMilliseconds < DETAILS_CACHE_TTL_MS) {
                        return it.result
                    }
                }
                response = YouTube.album(candidateAlbum.browseId)
                result = response.getOrNull()
            }
        }

        if (result == null || result.songs.isEmpty()) {
            return fallback?.getAlbumDetails(id)
        }

        val albumItem = result.album
        val tracks =
            result.songs.map { song ->
                val artistNames = extractArtistNames(song.artists).ifEmpty { extractArtistNames(albumItem.artists) }
                Track(
                    id = "piped:${song.id}",
                    title = song.title,
                    artist = artistNames.joinToString(", ").ifEmpty { "Unknown" },
                    durationMs = song.duration?.times(1000L) ?: 0L,
                    album = albumItem.title.ifBlank { cleanId },
                    genres = emptyList(),
                    artworkUrl = song.thumbnail,
                    sourceId = song.id,
                    artists = artistNames,
                )
            }
        val otherVersions = result.otherVersions.map(::mapAlbumItem)

        val albumArtwork =
            albumItem.thumbnail.takeIf { it.isNotBlank() } ?: tracks.firstOrNull()?.artworkUrl
        val albumTitle =
            albumItem.title.takeIf { it.isNotBlank() }
                ?: tracks.firstOrNull()?.album?.takeIf { it.isNotBlank() }
                ?: cleanId.takeIf { it.isNotBlank() }
                ?: "Álbum"

        val album =
            SearchResult.Album(
                id = albumItem.browseId.ifBlank { cleanId },
                title = albumTitle,
                author =
                    albumItem.artists?.joinToString(", ") { it.name }?.ifBlank { null }
                        ?: tracks.firstOrNull()?.artist
                        ?: "Unknown",
                year = albumItem.year?.toString(),
                artworkUrl = albumArtwork,
                songs = tracks,
                description = albumItem.description,
                otherVersions = otherVersions,
            )

        while (albumCache.size >= DETAILS_CACHE_MAX_SIZE) {
            val oldest = albumCache.entries.maxByOrNull { it.value.createdAt.elapsedNow() }?.key ?: break
            albumCache.remove(oldest)
        }
        albumCache[cleanId] = CachedAlbum(album)
        albumCache[albumItem.browseId] = CachedAlbum(album)

        return album
    }

    suspend fun getArtistDetails(id: String): SearchResult.Artist? {
        val cleanId = id.removePrefix("piped:").removePrefix("itunes:")

        artistCache[cleanId]?.let {
            if (it.createdAt.elapsedNow().inWholeMilliseconds < DETAILS_CACHE_TTL_MS) {
                return it.result
            }
        }

        val resolvedId = resolveArtistId(cleanId)

        if (resolvedId != cleanId) {
            artistCache[resolvedId]?.let {
                if (it.createdAt.elapsedNow().inWholeMilliseconds < DETAILS_CACHE_TTL_MS) {
                    return it.result
                }
            }
        }

        val result =
            YouTube.artist(resolvedId).getOrNull()
                ?: (if (resolvedId != cleanId) YouTube.artist(cleanId).getOrNull() else null)
                ?: return fallback?.getArtistDetails(id)

        val sections =
            result.sections.map { section ->
                val mappedItems =
                    section.items.map { item ->
                        when (item) {
                            is SongItem -> {
                                val artistNames = extractArtistNames(item.artists)
                                SearchResult.Song(
                                    Track(
                                        id = "piped:${item.id}",
                                        title = item.title,
                                        artist = artistNames.joinToString(", ").ifEmpty { result.artist.title },
                                        durationMs = item.duration?.times(1000L) ?: 0L,
                                        album = item.album?.name ?: "",
                                        genres = emptyList(),
                                        artworkUrl = item.thumbnail,
                                        sourceId = item.id,
                                        artists = artistNames.ifEmpty { listOf(result.artist.title) },
                                    ),
                                )
                            }

                            is AlbumItem ->
                                SearchResult.Album(
                                    id = item.browseId,
                                    title = item.title,
                                    author =
                                        item.artists?.joinToString(", ") { it.name }
                                            ?: result.artist.title,
                                    year = item.year?.toString(),
                                    artworkUrl = item.thumbnail,
                                )

                            is ArtistItem -> mapArtistItem(item)

                            is PlaylistItem ->
                                SearchResult.Playlist(
                                    id = item.id,
                                    title = item.title,
                                    author = item.author?.name ?: result.artist.title,
                                    trackCount = item.songCountText?.filter { it.isDigit() }?.toIntOrNull(),
                                    artworkUrl = item.thumbnail,
                                )
                        }
                    }
                SearchResult.ArtistSection(section.title, mappedItems)
            }

        val songSection =
            result.sections.find {
                it.title.equals("Songs", ignoreCase = true) ||
                    it.title.equals("Top songs", ignoreCase = true) ||
                    it.title.contains("Cancion", ignoreCase = true) ||
                    it.title.contains("Temas", ignoreCase = true) ||
                    it.title.contains("Populares", ignoreCase = true) ||
                    it.title.contains("Pistas", ignoreCase = true)
            } ?: result.sections.firstOrNull { sec -> sec.items.any { it is SongItem } }

        val topSongs =
            songSection?.items?.filterIsInstance<SongItem>()
                ?: result.sections
                    .flatMap { it.items.filterIsInstance<SongItem>() }
                    .takeIf { it.isNotEmpty() }

        val tracks =
            topSongs?.map { song ->
                val artistNames = extractArtistNames(song.artists)
                Track(
                    id = "piped:${song.id}",
                    title = song.title,
                    artist = artistNames.joinToString(", ").ifEmpty { result.artist.title },
                    durationMs = song.duration?.times(1000L) ?: 0L,
                    album = song.album?.name ?: "",
                    genres = emptyList(),
                    artworkUrl = song.thumbnail,
                    sourceId = song.id,
                    artists = artistNames.ifEmpty { listOf(result.artist.title) },
                )
            }

        val artistArtwork =
            result.artist.thumbnail.takeIf { it.isNotBlank() } ?: tracks?.firstOrNull()?.artworkUrl

        val artist =
            SearchResult.Artist(
                id = result.artist.id,
                name = result.artist.title,
                artworkUrl = artistArtwork,
                description = result.description,
                subscriberCountText = result.subscriberCountText,
                monthlyListenerCount = result.monthlyListenerCount,
                topSongs = tracks,
                sections = sections,
            )

        while (artistCache.size >= DETAILS_CACHE_MAX_SIZE) {
            val oldest = artistCache.entries.maxByOrNull { it.value.createdAt.elapsedNow() }?.key ?: break
            artistCache.remove(oldest)
        }
        artistCache[cleanId] = CachedArtist(artist)
        artistCache[resolvedId] = CachedArtist(artist)

        return artist
    }

    suspend fun getPlaylistDetails(id: String): SearchResult.Playlist? {
        val result = YouTube.playlist(id).completed().getOrNull() ?: return fallback?.getPlaylistDetails(id)

        val tracks =
            result.songs.map { song ->
                val artistNames = extractArtistNames(song.artists)
                Track(
                    id = "piped:${song.id}",
                    title = song.title,
                    artist = artistNames.joinToString(", ").ifEmpty { "Unknown" },
                    durationMs = song.duration?.times(1000L) ?: 0L,
                    album = song.album?.name ?: "",
                    genres = emptyList(),
                    artworkUrl = song.thumbnail,
                    sourceId = song.id,
                    artists = artistNames,
                )
            }

        val playlistArtwork =
            result.playlist.thumbnail.takeIf { it.isNotBlank() }
                ?: tracks.firstOrNull()?.artworkUrl
        val playlistTitle = result.playlist.title.takeIf { it.isNotBlank() } ?: "Playlist"
        val rawAuthor =
            result.playlist.author
                ?.name
                ?.trim()
        val authorName =
            rawAuthor?.takeIf { candidate ->
                candidate.isNotBlank() && INVALID_PLAYLIST_AUTHORS.none { candidate.equals(it, ignoreCase = true) }
            } ?: "YouTube Music"

        return SearchResult.Playlist(
            id = result.playlist.id,
            title = playlistTitle,
            author = authorName,
            trackCount = result.songs.size,
            artworkUrl = playlistArtwork,
            songs = tracks,
            description = result.playlist.description,
        )
    }

    private suspend fun findRelevantAlbumCandidate(cleanId: String): AlbumItem? {
        val searchResults =
            YouTube.search(cleanId, YouTube.SearchFilter.FILTER_ALBUM, authenticate = false).getOrNull()
        val firstAlbum =
            searchResults?.items?.filterIsInstance<AlbumItem>()?.firstOrNull()
                ?: YouTube
                    .searchSummary(cleanId, authenticate = false)
                    .getOrNull()
                    ?.summaries
                    ?.flatMap { it.items }
                    ?.filterIsInstance<AlbumItem>()
                    ?.firstOrNull()
                ?: return null

        val normalizedQuery = cleanId.lowercase().trim()
        val albumTitle = firstAlbum.title.lowercase().trim()
        val artistTitle =
            firstAlbum.artists
                ?.joinToString(" ") { it.name }
                ?.lowercase()
                .orEmpty()
        val matchesArtist =
            artistTitle.isNotBlank() &&
                (normalizedQuery.contains(artistTitle) || artistTitle.contains(normalizedQuery))
        val isRelevant =
            albumTitle.contains(normalizedQuery) ||
                normalizedQuery.contains(albumTitle) ||
                matchesArtist
        return if (isRelevant) firstAlbum else null
    }

    private suspend fun resolveArtistId(cleanId: String): String {
        if (cleanId.startsWith("UC") || cleanId.startsWith("FE") || cleanId.isBlank()) {
            return cleanId
        }
        val searchResults =
            YouTube.search(cleanId, YouTube.SearchFilter.FILTER_ARTIST, authenticate = false).getOrNull()
        val firstArtist =
            searchResults?.items?.filterIsInstance<ArtistItem>()?.firstOrNull()
                ?: YouTube
                    .searchSummary(cleanId, authenticate = false)
                    .getOrNull()
                    ?.summaries
                    ?.flatMap { it.items }
                    ?.filterIsInstance<ArtistItem>()
                    ?.firstOrNull()
        return firstArtist?.id ?: cleanId
    }

    companion object {
        private val INVALID_PLAYLIST_AUTHORS =
            listOf("Unknown", "Playlist", "Álbum", "Album", "Lista de reproducción")
    }
}
