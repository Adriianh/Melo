package com.github.adriianh.melo.ui.search

import com.github.adriianh.core.domain.model.BrowseCategoryResult
import com.github.adriianh.core.domain.model.HomeSection
import com.github.adriianh.core.domain.model.MoodAndGenreGroup
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.search_filter_albums
import com.github.adriianh.melo.resources.search_filter_all
import com.github.adriianh.melo.resources.search_filter_artists
import com.github.adriianh.melo.resources.search_filter_playlists
import com.github.adriianh.melo.resources.search_filter_songs
import com.github.adriianh.melo.resources.search_filter_videos
import org.jetbrains.compose.resources.StringResource

enum class SearchFilterType(
    val labelRes: StringResource,
) {
    ALL(Res.string.search_filter_all),
    SONGS(Res.string.search_filter_songs),
    ALBUMS(Res.string.search_filter_albums),
    ARTISTS(Res.string.search_filter_artists),
    PLAYLISTS(Res.string.search_filter_playlists),
    VIDEOS(Res.string.search_filter_videos),
}

data class SearchUiState(
    val query: String = "",
    val selectedFilter: SearchFilterType = SearchFilterType.ALL,
    val summarySections: List<HomeSection> = emptyList(),
    val songResults: List<Track> = emptyList(),
    val albumResults: List<SearchResult.Album> = emptyList(),
    val artistResults: List<SearchResult.Artist> = emptyList(),
    val playlistResults: List<SearchResult.Playlist> = emptyList(),
    val videoResults: List<Track> = emptyList(),
    val isSearching: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val continuation: String? = null,
    val exploreSections: List<HomeSection> = emptyList(),
    val isLoadingExplore: Boolean = true,
    val moodAndGenres: List<MoodAndGenreGroup> = emptyList(),
    val isLoadingMoodAndGenres: Boolean = true,
    val recentSearches: List<String> = emptyList(),
    val recentHistory: List<Track> = emptyList(),
    val suggestions: List<String> = emptyList(),
    val browseCategoryResult: BrowseCategoryResult? = null,
    val isBrowsingCategory: Boolean = false,
    val error: String? = null,
    val isOffline: Boolean = false,
    val isOfflineSearch: Boolean = false,
) {
    val hasResults: Boolean
        get() =
            when (selectedFilter) {
                SearchFilterType.ALL -> summarySections.isNotEmpty()
                SearchFilterType.SONGS -> songResults.isNotEmpty()
                SearchFilterType.ALBUMS -> albumResults.isNotEmpty()
                SearchFilterType.ARTISTS -> artistResults.isNotEmpty()
                SearchFilterType.PLAYLISTS -> playlistResults.isNotEmpty()
                SearchFilterType.VIDEOS -> videoResults.isNotEmpty()
            }
}
