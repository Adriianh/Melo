package com.github.adriianh.data.provider.music.innertube

import com.github.adriianh.core.domain.model.HomeSectionType
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.innertube.models.AlbumItem
import com.github.adriianh.innertube.models.Artist
import com.github.adriianh.innertube.models.ArtistItem
import com.github.adriianh.innertube.models.PlaylistItem
import com.github.adriianh.innertube.models.SongItem
import com.github.adriianh.innertube.models.YTItem
import com.github.adriianh.innertube.models.isInvalidArtistName

internal fun mapYTItem(item: YTItem): SearchResult? =
    when (item) {
        is SongItem -> SearchResult.Song(mapSongItem(item))
        is AlbumItem -> mapAlbumItem(item)
        is ArtistItem -> mapArtistItem(item)
        is PlaylistItem -> mapPlaylistItem(item)
    }

internal fun extractArtistNames(artists: List<Artist>?): List<String> =
    artists
        .orEmpty()
        .map { it.name.trim() }
        .filter { it.isNotEmpty() && !it.isInvalidArtistName() }
        .distinct()

internal fun formatArtists(
    artists: List<Artist>?,
    fallback: String = "Unknown",
): String =
    extractArtistNames(artists)
        .joinToString(", ")
        .ifEmpty { fallback }

internal fun mapSongItem(item: SongItem): Track {
    val artistNames = extractArtistNames(item.artists)
    return Track(
        id = "piped:${item.id}",
        title = item.title,
        artist = artistNames.joinToString(", ").ifEmpty { "Unknown" },
        durationMs = item.duration?.times(1000L) ?: 0L,
        album = item.album?.name ?: "",
        genres = emptyList(),
        artworkUrl = item.thumbnail,
        sourceId = item.id,
        artists = artistNames,
    )
}

internal fun mapAlbumItem(item: AlbumItem): SearchResult.Album =
    SearchResult.Album(
        id = item.browseId,
        title = item.title,
        author = item.artists?.joinToString(", ") { it.name } ?: "Unknown",
        year = item.year?.toString(),
        artworkUrl = item.thumbnail,
    )

internal fun mapArtistItem(item: ArtistItem): SearchResult.Artist =
    SearchResult.Artist(
        id = item.id,
        name = item.title,
        artworkUrl = item.thumbnail,
    )

internal fun mapPlaylistItem(item: PlaylistItem): SearchResult.Playlist =
    SearchResult.Playlist(
        id = item.id,
        title = item.title,
        author = item.author?.name ?: "Unknown",
        trackCount = item.songCountText?.filter { it.isDigit() }?.toIntOrNull(),
        artworkUrl = item.thumbnail,
    )

internal fun List<YTItem>.toHomeSectionType(): HomeSectionType =
    when {
        isEmpty() -> HomeSectionType.MIXED
        all { it is SongItem && it.isVideoSong } -> HomeSectionType.VIDEOS
        all { it is SongItem } -> HomeSectionType.SONGS
        all { it is AlbumItem } -> HomeSectionType.ALBUMS
        all { it is PlaylistItem } -> HomeSectionType.PLAYLISTS
        all { it is ArtistItem } -> HomeSectionType.ARTISTS
        else -> HomeSectionType.MIXED
    }
