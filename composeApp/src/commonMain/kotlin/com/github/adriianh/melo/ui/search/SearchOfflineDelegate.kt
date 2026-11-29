package com.github.adriianh.melo.ui.search

import com.github.adriianh.core.domain.model.DownloadStatus
import com.github.adriianh.core.domain.model.HomeSection
import com.github.adriianh.core.domain.model.HomeSectionType
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.core.domain.usecase.offline.GetOfflineTracksUseCase
import com.github.adriianh.core.domain.usecase.offline.ScanLocalTracksUseCase
import com.github.adriianh.core.util.extractOfflineAlbums
import com.github.adriianh.core.util.extractOfflineArtists
import com.github.adriianh.core.util.extractOfflineSongs
import com.github.adriianh.melo.ui.i18n.SectionTitleKeys
import kotlinx.coroutines.flow.firstOrNull

internal class SearchOfflineDelegate(
    private val getOfflineTracksUseCase: GetOfflineTracksUseCase,
    private val scanLocalTracksUseCase: ScanLocalTracksUseCase,
) {
    suspend fun search(query: String): (SearchUiState) -> SearchUiState {
        val allLocalTracks = (loadDownloadedTracks() + loadLocalTracks()).distinctBy { it.id }
        val matchingSongs = extractOfflineSongs(allLocalTracks, query)
        val matchingAlbums = extractOfflineAlbums(allLocalTracks, query)
        val matchingArtists = extractOfflineArtists(allLocalTracks, query)
        val summarySections = buildSummarySections(matchingSongs, matchingAlbums, matchingArtists)

        return { state ->
            state.copy(
                songResults = matchingSongs,
                albumResults = matchingAlbums,
                artistResults = matchingArtists,
                playlistResults = emptyList(),
                videoResults = emptyList(),
                summarySections = summarySections,
                isSearching = false,
                isLoadingMore = false,
                continuation = null,
                isOffline = true,
                isOfflineSearch = true,
            )
        }
    }

    suspend fun loadExploreSections(): List<HomeSection> {
        val downloaded = loadDownloadedTracks()
        val local = loadLocalTracks()

        return buildList {
            if (downloaded.isNotEmpty()) {
                add(
                    HomeSection(
                        title = "Descargas",
                        type = HomeSectionType.SONGS,
                        items = downloaded.map { SearchResult.Song(it) },
                        titleKey = SectionTitleKeys.DOWNLOADS,
                    ),
                )
            }
            if (local.isNotEmpty()) {
                add(
                    HomeSection(
                        title = "Archivos locales",
                        type = HomeSectionType.SONGS,
                        items = local.map { SearchResult.Song(it) },
                        titleKey = SectionTitleKeys.LOCAL_FILES,
                    ),
                )
            }
        }
    }

    suspend fun filterOfflineAvailable(tracks: List<Track>): List<Track> {
        val offlineAvailableIds =
            loadDownloadedTracks().map { it.id }.toSet() +
                loadLocalTracks().map { it.id }.toSet()
        return tracks.filter { it.id in offlineAvailableIds }
    }

    private suspend fun loadDownloadedTracks(): List<Track> =
        try {
            getOfflineTracksUseCase()
                .firstOrNull()
                ?.filter { it.downloadStatus == DownloadStatus.COMPLETED }
                ?.map { it.track } ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }

    private suspend fun loadLocalTracks(): List<Track> =
        try {
            scanLocalTracksUseCase()
        } catch (_: Exception) {
            emptyList()
        }

    private fun buildSummarySections(
        songs: List<Track>,
        albums: List<SearchResult.Album>,
        artists: List<SearchResult.Artist>,
    ): List<HomeSection> =
        buildList {
            if (songs.isNotEmpty()) {
                add(
                    HomeSection(
                        title = "Canciones",
                        type = HomeSectionType.SONGS,
                        items = songs.map { SearchResult.Song(it) },
                        titleKey = SectionTitleKeys.SONGS,
                    ),
                )
            }
            if (albums.isNotEmpty()) {
                add(
                    HomeSection(
                        title = "Álbumes",
                        type = HomeSectionType.ALBUMS,
                        items = albums,
                        titleKey = SectionTitleKeys.ALBUMS,
                    ),
                )
            }
            if (artists.isNotEmpty()) {
                add(
                    HomeSection(
                        title = "Artistas",
                        type = HomeSectionType.ARTISTS,
                        items = artists,
                        titleKey = SectionTitleKeys.ARTISTS,
                    ),
                )
            }
        }
}
