@file:Suppress("LongMethod", "CyclomaticComplexMethod")

package com.github.adriianh.innertube

import com.github.adriianh.innertube.models.AlbumItem
import com.github.adriianh.innertube.models.Artist
import com.github.adriianh.innertube.models.ArtistItem
import com.github.adriianh.innertube.models.PlaylistItem
import com.github.adriianh.innertube.models.SearchSuggestions
import com.github.adriianh.innertube.models.SongItem
import com.github.adriianh.innertube.models.YouTubeClient.Companion.WEB_REMIX
import com.github.adriianh.innertube.models.getContinuation
import com.github.adriianh.innertube.models.getItems
import com.github.adriianh.innertube.models.response.GetSearchSuggestionsResponse
import com.github.adriianh.innertube.models.response.SearchResponse
import com.github.adriianh.innertube.pages.SearchPage
import com.github.adriianh.innertube.pages.SearchResult
import com.github.adriianh.innertube.pages.SearchSuggestionPage
import com.github.adriianh.innertube.pages.SearchSummary
import com.github.adriianh.innertube.pages.SearchSummaryPage
import com.github.adriianh.innertube.utils.YoutubeConstants
import io.ktor.client.call.body

internal class YouTubeSearchApi(
    private val innerTube: InnerTube,
) {
    suspend fun searchSuggestions(query: String): Result<SearchSuggestions> =
        runCatching {
            val response =
                innerTube.getSearchSuggestions(WEB_REMIX, query).body<GetSearchSuggestionsResponse>()
            SearchSuggestions(
                queries =
                    response.contents
                        ?.getOrNull(0)
                        ?.searchSuggestionsSectionRenderer
                        ?.contents
                        ?.mapNotNull { content ->
                            content.searchSuggestionRenderer
                                ?.suggestion
                                ?.runs
                                ?.joinToString(separator = "") { it.text }
                        }.orEmpty(),
                recommendedItems =
                    response.contents
                        ?.getOrNull(1)
                        ?.searchSuggestionsSectionRenderer
                        ?.contents
                        ?.mapNotNull {
                            it.musicResponsiveListItemRenderer?.let { renderer ->
                                SearchSuggestionPage.fromMusicResponsiveListItemRenderer(renderer)
                            }
                        }.orEmpty(),
            )
        }

    suspend fun searchSummary(
        query: String,
        authenticate: Boolean = true,
    ): Result<SearchSummaryPage> =
        runCatching {
            val response =
                innerTube
                    .search(WEB_REMIX, query, authenticate = authenticate)
                    .body<SearchResponse>()
            val contents =
                response.contents
                    ?.tabbedSearchResultsRenderer
                    ?.tabs
                    ?.firstOrNull()
                    ?.tabRenderer
                    ?.content
                    ?.sectionListRenderer
                    ?.contents
                    .orEmpty()

            val shelfSummaries =
                contents.mapNotNull { section ->
                    when {
                        section.musicCardShelfRenderer != null -> {
                            val cardShelf = section.musicCardShelfRenderer
                            val heroItem = SearchSummaryPage.fromMusicCardShelfRenderer(cardShelf)
                            val shelfArtist: Artist? =
                                when (heroItem) {
                                    is ArtistItem -> Artist(name = heroItem.title, id = heroItem.id)
                                    is AlbumItem -> heroItem.artists?.firstOrNull()
                                    is SongItem -> heroItem.artists?.firstOrNull()
                                    else ->
                                        cardShelf.title.runs?.firstOrNull()?.text?.let { name ->
                                            Artist(name = name, id = cardShelf.onTap.browseEndpoint?.browseId)
                                        }
                                }
                            val items =
                                listOfNotNull(heroItem)
                                    .plus(
                                        cardShelf.contents
                                            ?.mapNotNull { it.musicResponsiveListItemRenderer }
                                            ?.mapNotNull {
                                                SearchSummaryPage.fromMusicResponsiveListItemRenderer(
                                                    it,
                                                    defaultArtist = shelfArtist,
                                                )
                                            }.orEmpty(),
                                    ).distinctBy { it.id }
                                    .ifEmpty { null }
                                    ?: return@mapNotNull null
                            val headerTitle =
                                cardShelf.header
                                    ?.musicCardShelfHeaderBasicRenderer
                                    ?.title
                                    ?.runs
                                    ?.firstOrNull()
                                    ?.text
                                    ?: YoutubeConstants.DEFAULT_OTHER_RESULTS
                            SearchSummary(
                                title = headerTitle,
                                items = items,
                            )
                        }

                        section.musicShelfRenderer != null -> {
                            val items =
                                section.musicShelfRenderer.contents
                                    ?.getItems()
                                    ?.mapNotNull {
                                        SearchSummaryPage.fromMusicResponsiveListItemRenderer(it)
                                    }?.distinctBy { it.id }
                                    ?.ifEmpty { null }
                                    ?: return@mapNotNull null
                            SearchSummary(
                                title =
                                    section.musicShelfRenderer.title
                                        ?.runs
                                        ?.firstOrNull()
                                        ?.text
                                        ?: YoutubeConstants.DEFAULT_OTHER_RESULTS,
                                items = items,
                            )
                        }

                        else -> null
                    }
                }

            val flatItems =
                contents
                    .mapNotNull { it.itemSectionRenderer }
                    .flatMap { it.contents.orEmpty() }
                    .mapNotNull { it.musicResponsiveListItemRenderer }
                    .mapNotNull { SearchSummaryPage.fromMusicResponsiveListItemRenderer(it) }

            val groupedSummaries =
                buildList {
                    val flatSongs = flatItems.filterIsInstance<SongItem>().filter { !it.isVideoSong }
                    if (flatSongs.isNotEmpty()) add(SearchSummary(title = "Songs", items = flatSongs))
                    val flatVideos = flatItems.filterIsInstance<SongItem>().filter { it.isVideoSong }
                    if (flatVideos.isNotEmpty()) add(SearchSummary(title = "Videos", items = flatVideos))
                    val flatAlbums = flatItems.filterIsInstance<AlbumItem>()
                    if (flatAlbums.isNotEmpty()) add(SearchSummary(title = "Albums", items = flatAlbums))
                    val flatArtists = flatItems.filterIsInstance<ArtistItem>()
                    if (flatArtists.isNotEmpty()) add(SearchSummary(title = "Artists", items = flatArtists))
                    val flatPlaylists = flatItems.filterIsInstance<PlaylistItem>()
                    if (flatPlaylists.isNotEmpty()) add(SearchSummary(title = "Playlists", items = flatPlaylists))
                }

            SearchSummaryPage(summaries = shelfSummaries + groupedSummaries)
        }

    suspend fun search(
        query: String,
        filter: YouTube.SearchFilter,
        authenticate: Boolean = true,
    ): Result<SearchResult> =
        runCatching {
            val response =
                innerTube.search(
                    client = WEB_REMIX,
                    query = query,
                    params = filter.value,
                    authenticate = authenticate,
                )
            val searchResponse = response.body<SearchResponse>()
            SearchResult(
                items =
                    searchResponse.contents
                        ?.tabbedSearchResultsRenderer
                        ?.tabs
                        ?.firstOrNull()
                        ?.tabRenderer
                        ?.content
                        ?.sectionListRenderer
                        ?.contents
                        ?.lastOrNull()
                        ?.musicShelfRenderer
                        ?.contents
                        ?.getItems()
                        ?.mapNotNull {
                            SearchPage.toYTItem(it)
                        }.orEmpty(),
                continuation =
                    searchResponse.contents
                        ?.tabbedSearchResultsRenderer
                        ?.tabs
                        ?.firstOrNull()
                        ?.tabRenderer
                        ?.content
                        ?.sectionListRenderer
                        ?.contents
                        ?.lastOrNull()
                        ?.musicShelfRenderer
                        ?.continuations
                        ?.getContinuation(),
            )
        }

    suspend fun searchContinuation(continuation: String): Result<SearchResult> =
        runCatching {
            val response =
                innerTube.search(WEB_REMIX, continuation = continuation).body<SearchResponse>()
            SearchResult(
                items =
                    response.continuationContents
                        ?.musicShelfContinuation
                        ?.contents
                        ?.mapNotNull {
                            SearchPage.toYTItem(it.musicResponsiveListItemRenderer)
                        } ?: emptyList(),
                continuation =
                    response.continuationContents
                        ?.musicShelfContinuation
                        ?.continuations
                        ?.getContinuation(),
            )
        }
}
