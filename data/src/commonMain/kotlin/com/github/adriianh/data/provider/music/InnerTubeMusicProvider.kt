@file:Suppress("TooManyFunctions")

package com.github.adriianh.data.provider.music

import com.github.adriianh.core.domain.model.BrowseCategoryResult
import com.github.adriianh.core.domain.model.BrowseCategorySection
import com.github.adriianh.core.domain.model.HomeFeed
import com.github.adriianh.core.domain.model.HomeFeedChip
import com.github.adriianh.core.domain.model.HomeSection
import com.github.adriianh.core.domain.model.MoodAndGenreCategory
import com.github.adriianh.core.domain.model.MoodAndGenreGroup
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.search.SearchPage
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.core.domain.provider.MusicProvider
import com.github.adriianh.data.provider.music.innertube.InnerTubeDetailsDelegate
import com.github.adriianh.data.provider.music.innertube.InnerTubeSearchDelegate
import com.github.adriianh.data.provider.music.innertube.mapSongItem
import com.github.adriianh.data.provider.music.innertube.mapYTItem
import com.github.adriianh.data.provider.music.innertube.toHomeSectionType
import com.github.adriianh.innertube.YouTube
import com.github.adriianh.innertube.models.WatchEndpoint

/**
 * MusicProvider backed by InnerTube API.
 *
 * Track IDs are prefixed with `piped:` to maintain compatibility with existing
 * databases and play queues, though they actually come from InnerTube now.
 * Acts as a drop-in replacement for PipedMusicProvider.
 */
class InnerTubeMusicProvider(
    private val fallback: MusicProvider? = null,
) : MusicProvider {
    private val searcher = InnerTubeSearchDelegate(fallback)
    private val details = InnerTubeDetailsDelegate(fallback)

    override suspend fun search(query: String): List<Track> = searchTracksPage(query).items

    override suspend fun searchTracksPage(
        query: String,
        continuation: String?,
    ): SearchPage<Track> = searcher.searchTracksPage(query, continuation)

    override suspend fun searchVideos(query: String): List<Track> = searchVideosPage(query).items

    override suspend fun searchVideosPage(
        query: String,
        continuation: String?,
    ): SearchPage<Track> = searcher.searchVideosPage(query, continuation)

    override suspend fun searchSummary(query: String): List<HomeSection> = searcher.searchSummary(query)

    override suspend fun searchAlbums(query: String): List<SearchResult.Album> = searchAlbumsPage(query).items

    override suspend fun searchAlbumsPage(
        query: String,
        continuation: String?,
    ): SearchPage<SearchResult.Album> = searcher.searchAlbumsPage(query, continuation)

    override suspend fun searchArtists(query: String): List<SearchResult.Artist> = searchArtistsPage(query).items

    override suspend fun searchArtistsPage(
        query: String,
        continuation: String?,
    ): SearchPage<SearchResult.Artist> = searcher.searchArtistsPage(query, continuation)

    override suspend fun searchPlaylists(query: String): List<SearchResult.Playlist> = searchPlaylistsPage(query).items

    override suspend fun searchPlaylistsPage(
        query: String,
        continuation: String?,
    ): SearchPage<SearchResult.Playlist> = searcher.searchPlaylistsPage(query, continuation)

    override suspend fun searchAll(query: String): List<Track> = searcher.searchAll(query)

    override suspend fun searchAllAlbums(query: String): List<SearchResult.Album> = searcher.searchAllAlbums(query)

    override suspend fun searchAllArtists(query: String): List<SearchResult.Artist> = searcher.searchAllArtists(query)

    override suspend fun searchAllPlaylists(query: String) = searcher.searchAllPlaylists(query)

    override suspend fun getTrack(id: String): Track? = details.getTrack(id)

    override suspend fun getAlbumDetails(id: String): SearchResult.Album? = details.getAlbumDetails(id)

    override suspend fun getArtistDetails(id: String): SearchResult.Artist? = details.getArtistDetails(id)

    override suspend fun getPlaylistDetails(id: String): SearchResult.Playlist? = details.getPlaylistDetails(id)

    override suspend fun getSearchSuggestions(query: String): List<String> = searcher.getSearchSuggestions(query)

    override suspend fun getHome(): List<HomeSection> = getHomeFeed().sections

    override suspend fun getHomeFeed(
        params: String?,
        continuation: String?,
    ): HomeFeed {
        val homePage =
            YouTube.home(continuation = continuation, params = params).getOrNull()
                ?: return HomeFeed()

        val chips =
            homePage.chips.orEmpty().map { chip ->
                HomeFeedChip(
                    title = chip.title,
                    params = chip.endpoint?.params,
                )
            }

        val sections =
            homePage.sections.map { section ->
                HomeSection(
                    title = section.title,
                    type = section.items.toHomeSectionType(),
                    items = section.items.mapNotNull(::mapYTItem),
                )
            }

        return HomeFeed(
            chips = chips,
            sections = sections,
            continuation = homePage.continuation,
        )
    }

    override suspend fun getExplore(): List<HomeSection> {
        val explorePage = YouTube.explore().getOrNull() ?: return emptyList()

        return explorePage.sections.map { section ->
            HomeSection(
                title = section.title,
                type = section.items.toHomeSectionType(),
                items = section.items.mapNotNull(::mapYTItem),
            )
        }
    }

    override suspend fun getCharts(): List<HomeSection> =
        YouTube.charts().getOrNull().orEmpty().map { section ->
            HomeSection(
                title = section.title,
                type = section.items.toHomeSectionType(),
                items = section.items.mapNotNull(::mapYTItem),
            )
        }

    override suspend fun getTrending(): List<Track> =
        getHome()
            .find { it.title.contains("Trending", ignoreCase = true) }
            ?.items
            ?.filterIsInstance<SearchResult.Song>()
            ?.map { it.track }
            ?: emptyList()

    override suspend fun getMoodAndGenres(): List<MoodAndGenreGroup> =
        YouTube.moodAndGenres().getOrNull().orEmpty().map { group ->
            MoodAndGenreGroup(
                title = group.title,
                items =
                    group.items.map { item ->
                        MoodAndGenreCategory(
                            title = item.title,
                            stripeColor = item.stripeColor,
                            browseId = item.endpoint.browseId,
                            params = item.endpoint.params,
                        )
                    },
            )
        }

    override suspend fun getRadio(videoId: String): List<Track> {
        val cleanId = videoId.removePrefix("piped:")
        if (cleanId.isBlank() || cleanId.contains(":")) {
            return fallback?.getRadio(videoId) ?: emptyList()
        }
        val endpoint = WatchEndpoint(videoId = cleanId, playlistId = "RDAMVM$cleanId")
        val result =
            YouTube.next(endpoint).getOrNull()?.takeIf { it.items.isNotEmpty() }
                ?: YouTube.next(WatchEndpoint(videoId = cleanId)).getOrNull()?.takeIf { it.items.isNotEmpty() }
                ?: return fallback?.getRadio(videoId) ?: emptyList()
        return result.items.map(::mapSongItem)
    }

    override suspend fun getArtistRadio(artistId: String): List<Track> {
        val cleanId = artistId.removePrefix("piped:")
        if (cleanId.isBlank() || cleanId.contains(":")) return emptyList()

        val endpoint =
            WatchEndpoint(
                playlistId = if (cleanId.startsWith("RDAMEA")) cleanId else "RDAMEA$cleanId",
            )
        val result = YouTube.next(endpoint).getOrNull()
        if (result != null && result.items.isNotEmpty()) {
            return result.items.map(::mapSongItem)
        }

        val artistDetails = getArtistDetails(cleanId)
        val firstTopSongId =
            artistDetails?.topSongs?.firstOrNull()?.sourceId
                ?: artistDetails
                    ?.topSongs
                    ?.firstOrNull()
                    ?.id
                    ?.removePrefix("piped:")
        if (!firstTopSongId.isNullOrBlank()) {
            return getRadio(firstTopSongId)
        }

        return emptyList()
    }

    override suspend fun getRelated(videoId: String): List<Track> {
        val cleanId = videoId.removePrefix("piped:")
        if (cleanId.isBlank() || cleanId.contains(":")) {
            return fallback?.getRelated(videoId) ?: emptyList()
        }

        val nextResult = YouTube.next(WatchEndpoint(videoId = cleanId)).getOrNull()
        val relatedEndpoint = nextResult?.relatedEndpoint
        if (relatedEndpoint != null) {
            val relatedPage = YouTube.related(relatedEndpoint).getOrNull()
            if (relatedPage != null && relatedPage.songs.isNotEmpty()) {
                return relatedPage.songs.map(::mapSongItem)
            }
        }

        val fallbackResult = fallback?.getRelated(videoId)
        if (!fallbackResult.isNullOrEmpty()) return fallbackResult

        return getRadio(cleanId)
    }

    override suspend fun browseCategory(
        browseId: String,
        params: String?,
    ): BrowseCategoryResult? {
        val browseResult = YouTube.browse(browseId, params).getOrNull() ?: return null
        val sections =
            browseResult.items.map { item ->
                BrowseCategorySection(
                    title = item.title,
                    items = item.items.mapNotNull(::mapYTItem),
                )
            }
        return BrowseCategoryResult(
            title = browseResult.title,
            sections = sections,
        )
    }
}
