package com.github.adriianh.melo.ui.search

import com.github.adriianh.core.domain.model.HomeSection
import com.github.adriianh.core.domain.model.HomeSectionType
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.core.domain.usecase.search.SearchAlbumsUseCase
import com.github.adriianh.core.domain.usecase.search.SearchArtistsUseCase
import com.github.adriianh.core.domain.usecase.search.SearchPlaylistsUseCase
import com.github.adriianh.core.domain.usecase.search.SearchSummaryUseCase
import com.github.adriianh.core.domain.usecase.search.SearchTracksUseCase
import com.github.adriianh.core.domain.usecase.search.SearchVideosUseCase
import com.github.adriianh.melo.ui.i18n.SectionTitleKeys

internal class SearchFilterDelegate(
    private val searchTracksUseCase: SearchTracksUseCase,
    private val searchAlbumsUseCase: SearchAlbumsUseCase,
    private val searchArtistsUseCase: SearchArtistsUseCase,
    private val searchPlaylistsUseCase: SearchPlaylistsUseCase,
    private val searchVideosUseCase: SearchVideosUseCase,
    private val searchSummaryUseCase: SearchSummaryUseCase,
) {
    fun canLoadMore(state: SearchUiState): Boolean {
        val isBusy = state.isLoadingMore || state.isSearching || state.isOfflineSearch
        return !isBusy && state.query.isNotBlank() && state.selectedFilter != SearchFilterType.ALL
    }

    suspend fun searchInitial(
        query: String,
        filter: SearchFilterType,
    ): (SearchUiState) -> SearchUiState =
        when (filter) {
            SearchFilterType.ALL -> searchSummary(query)
            SearchFilterType.SONGS -> searchSongs(query)
            SearchFilterType.ALBUMS -> searchAlbums(query)
            SearchFilterType.ARTISTS -> searchArtists(query)
            SearchFilterType.PLAYLISTS -> searchPlaylists(query)
            SearchFilterType.VIDEOS -> searchVideos(query)
        }

    suspend fun fetchNextPage(
        query: String,
        filter: SearchFilterType,
        token: String,
    ): (SearchUiState) -> SearchUiState =
        when (filter) {
            SearchFilterType.SONGS -> {
                val page = searchTracksUseCase.searchPage(query, continuation = token)
                val transform: (SearchUiState) -> SearchUiState = { state ->
                    state.copy(
                        songResults = (state.songResults + page.items).distinctBy { it.id },
                        continuation = page.continuation,
                    )
                }
                transform
            }

            SearchFilterType.ALBUMS -> {
                val page = searchAlbumsUseCase.searchPage(query, continuation = token)
                val transform: (SearchUiState) -> SearchUiState = { state ->
                    state.copy(
                        albumResults = (state.albumResults + page.items).distinctBy { it.id },
                        continuation = page.continuation,
                    )
                }
                transform
            }

            SearchFilterType.ARTISTS -> {
                val page = searchArtistsUseCase.searchPage(query, continuation = token)
                val transform: (SearchUiState) -> SearchUiState = { state ->
                    state.copy(
                        artistResults = (state.artistResults + page.items).distinctBy { it.id },
                        continuation = page.continuation,
                    )
                }
                transform
            }

            SearchFilterType.PLAYLISTS -> {
                val page = searchPlaylistsUseCase.searchPage(query, continuation = token)
                val transform: (SearchUiState) -> SearchUiState = { state ->
                    state.copy(
                        playlistResults = (state.playlistResults + page.items).distinctBy { it.id },
                        continuation = page.continuation,
                    )
                }
                transform
            }

            SearchFilterType.VIDEOS -> {
                val page = searchVideosUseCase.searchPage(query, continuation = token)
                val transform: (SearchUiState) -> SearchUiState = { state ->
                    state.copy(
                        videoResults = (state.videoResults + page.items).distinctBy { it.id },
                        continuation = page.continuation,
                    )
                }
                transform
            }

            SearchFilterType.ALL -> { state -> state }
        }

    private suspend fun searchSummary(query: String): (SearchUiState) -> SearchUiState {
        val summary = searchSummaryUseCase(query)
        val sections =
            if (summary.isNotEmpty()) {
                summary
            } else {
                val tracks = searchTracksUseCase.searchPage(query).items
                if (tracks.isNotEmpty()) {
                    listOf(
                        HomeSection(
                            "Canciones",
                            HomeSectionType.SONGS,
                            tracks.map { SearchResult.Song(it) },
                            titleKey = SectionTitleKeys.SONGS,
                        ),
                    )
                } else {
                    emptyList()
                }
            }
        return { state ->
            state.copy(
                summarySections = sections,
                isSearching = false,
                continuation = null,
                isOffline = false,
                isOfflineSearch = false,
            )
        }
    }

    private suspend fun searchSongs(query: String): (SearchUiState) -> SearchUiState {
        val page = searchTracksUseCase.searchPage(query)
        return { state ->
            state.copy(
                songResults = page.items.distinctBy { it.id },
                continuation = page.continuation,
                isSearching = false,
                isOffline = false,
                isOfflineSearch = false,
            )
        }
    }

    private suspend fun searchAlbums(query: String): (SearchUiState) -> SearchUiState {
        val page = searchAlbumsUseCase.searchPage(query)
        return { state ->
            state.copy(
                albumResults = page.items.distinctBy { it.id },
                continuation = page.continuation,
                isSearching = false,
                isOffline = false,
                isOfflineSearch = false,
            )
        }
    }

    private suspend fun searchArtists(query: String): (SearchUiState) -> SearchUiState {
        val page = searchArtistsUseCase.searchPage(query)
        return { state ->
            state.copy(
                artistResults = page.items.distinctBy { it.id },
                continuation = page.continuation,
                isSearching = false,
                isOffline = false,
                isOfflineSearch = false,
            )
        }
    }

    private suspend fun searchPlaylists(query: String): (SearchUiState) -> SearchUiState {
        val page = searchPlaylistsUseCase.searchPage(query)
        return { state ->
            state.copy(
                playlistResults = page.items.distinctBy { it.id },
                continuation = page.continuation,
                isSearching = false,
                isOffline = false,
                isOfflineSearch = false,
            )
        }
    }

    private suspend fun searchVideos(query: String): (SearchUiState) -> SearchUiState {
        val page = searchVideosUseCase.searchPage(query)
        return { state ->
            state.copy(
                videoResults = page.items.distinctBy { it.id },
                continuation = page.continuation,
                isSearching = false,
                isOffline = false,
                isOfflineSearch = false,
            )
        }
    }
}
