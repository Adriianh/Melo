@file:Suppress("TooManyFunctions")

package com.github.adriianh.data.provider.music.innertube

import com.github.adriianh.core.domain.model.HomeSection
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.search.SearchPage
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.core.domain.provider.MusicProvider
import com.github.adriianh.innertube.YouTube
import com.github.adriianh.innertube.models.AlbumItem
import com.github.adriianh.innertube.models.ArtistItem
import com.github.adriianh.innertube.models.PlaylistItem
import com.github.adriianh.innertube.models.SongItem
import com.github.adriianh.innertube.models.YTItem

private const val MAX_SEARCH_ALL_CONTINUATIONS = 3

internal class InnerTubeSearchDelegate(
    private val fallback: MusicProvider?,
) {
    suspend fun searchTracksPage(
        query: String,
        continuation: String?,
    ): SearchPage<Track> =
        searchFilteredPage(
            query = query,
            filter = YouTube.SearchFilter.FILTER_SONG,
            continuation = continuation,
            fallbackCall = { fallback?.searchTracksPage(query, null) },
            mapper = { items -> items.filterIsInstance<SongItem>().map(::mapSongItem) },
        )

    suspend fun searchVideosPage(
        query: String,
        continuation: String?,
    ): SearchPage<Track> =
        searchFilteredPage(
            query = query,
            filter = YouTube.SearchFilter.FILTER_VIDEO,
            continuation = continuation,
            fallbackCall = { fallback?.searchVideosPage(query, null) },
            mapper = { items -> items.filterIsInstance<SongItem>().map(::mapSongItem) },
        )

    suspend fun searchSummary(query: String): List<HomeSection> {
        val result = YouTube.searchSummary(query).getOrNull() ?: return emptyList()
        return result.summaries.mapNotNull { summary ->
            val items = summary.items.mapNotNull(::mapYTItem)
            if (items.isEmpty()) {
                null
            } else {
                HomeSection(
                    title = summary.title,
                    type = summary.items.toHomeSectionType(),
                    items = items,
                )
            }
        }
    }

    suspend fun searchAlbumsPage(
        query: String,
        continuation: String?,
    ): SearchPage<SearchResult.Album> =
        searchFilteredPage(
            query = query,
            filter = YouTube.SearchFilter.FILTER_ALBUM,
            continuation = continuation,
            fallbackCall = { fallback?.searchAlbumsPage(query, null) },
            mapper = { items -> items.filterIsInstance<AlbumItem>().map(::mapAlbumItem) },
        )

    suspend fun searchArtistsPage(
        query: String,
        continuation: String?,
    ): SearchPage<SearchResult.Artist> =
        searchFilteredPage(
            query = query,
            filter = YouTube.SearchFilter.FILTER_ARTIST,
            continuation = continuation,
            fallbackCall = { fallback?.searchArtistsPage(query, null) },
            mapper = { items -> items.filterIsInstance<ArtistItem>().map(::mapArtistItem) },
        )

    suspend fun searchPlaylistsPage(
        query: String,
        continuation: String?,
    ): SearchPage<SearchResult.Playlist> =
        searchFilteredPage(
            query = query,
            filter = YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST,
            continuation = continuation,
            fallbackCall = { fallback?.searchPlaylistsPage(query, null) },
            mapper = { items -> items.filterIsInstance<PlaylistItem>().map(::mapPlaylistItem) },
        )

    suspend fun searchAll(query: String): List<Track> =
        searchAllPages(
            query = query,
            filter = YouTube.SearchFilter.FILTER_SONG,
            fallbackCall = { fallback?.searchAll(query) },
            mapper = { items -> items.filterIsInstance<SongItem>().map(::mapSongItem) },
        )

    suspend fun searchAllAlbums(query: String): List<SearchResult.Album> =
        searchAllPages(
            query = query,
            filter = YouTube.SearchFilter.FILTER_ALBUM,
            fallbackCall = { fallback?.searchAllAlbums(query) },
            mapper = { items -> items.filterIsInstance<AlbumItem>().map(::mapAlbumItem) },
        )

    suspend fun searchAllArtists(query: String): List<SearchResult.Artist> =
        searchAllPages(
            query = query,
            filter = YouTube.SearchFilter.FILTER_ARTIST,
            fallbackCall = { fallback?.searchAllArtists(query) },
            mapper = { items -> items.filterIsInstance<ArtistItem>().map(::mapArtistItem) },
        )

    suspend fun searchAllPlaylists(query: String): List<SearchResult.Playlist> =
        searchAllPages(
            query = query,
            filter = YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST,
            fallbackCall = { fallback?.searchAllPlaylists(query) },
            mapper = { items -> items.filterIsInstance<PlaylistItem>().map(::mapPlaylistItem) },
        )

    suspend fun getSearchSuggestions(query: String): List<String> =
        YouTube.searchSuggestions(query).getOrNull()?.queries
            ?: fallback?.getSearchSuggestions(query)
            ?: emptyList()

    private suspend fun <T> searchFilteredPage(
        query: String,
        filter: YouTube.SearchFilter,
        continuation: String?,
        fallbackCall: suspend () -> SearchPage<T>?,
        mapper: (List<YTItem>) -> List<T>,
    ): SearchPage<T> {
        val result =
            fetchSearchPage(query, filter, continuation)
                ?: return if (continuation == null) {
                    fallbackCall() ?: SearchPage()
                } else {
                    SearchPage()
                }
        return SearchPage(
            items = mapper(result.items),
            continuation = result.continuation,
        )
    }

    private suspend fun <T> searchAllPages(
        query: String,
        filter: YouTube.SearchFilter,
        fallbackCall: suspend () -> List<T>?,
        mapper: (List<YTItem>) -> List<T>,
    ): List<T> {
        val result =
            YouTube.search(query, filter).getOrNull()
                ?: return fallbackCall() ?: emptyList()
        val pages = mutableListOf<T>()
        pages.addAll(mapper(result.items))
        var continuation: String? = result.continuation
        var count = 0
        while (continuation != null && count < MAX_SEARCH_ALL_CONTINUATIONS) {
            val next = YouTube.searchContinuation(continuation).getOrNull() ?: break
            pages.addAll(mapper(next.items))
            continuation = next.continuation
            count++
        }
        return pages.ifEmpty { fallbackCall() ?: emptyList() }
    }

    private suspend fun fetchSearchPage(
        query: String,
        filter: YouTube.SearchFilter,
        continuation: String?,
    ) = if (continuation != null) {
        YouTube.searchContinuation(continuation).getOrNull()
    } else {
        YouTube.search(query, filter).getOrNull()
    }
}
