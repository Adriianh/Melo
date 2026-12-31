package com.github.adriianh.melo.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.adriianh.core.domain.model.HomeSection
import com.github.adriianh.core.domain.model.HomeSectionType
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.core.domain.network.NetworkMonitor
import com.github.adriianh.core.domain.usecase.library.GetRemoteHistoryUseCase
import com.github.adriianh.core.domain.usecase.offline.GetOfflineTracksUseCase
import com.github.adriianh.core.domain.usecase.offline.ScanLocalTracksUseCase
import com.github.adriianh.core.domain.usecase.playback.GetRecentTracksUseCase
import com.github.adriianh.core.domain.usecase.search.BrowseCategoryUseCase
import com.github.adriianh.core.domain.usecase.search.DeleteSearchQueryUseCase
import com.github.adriianh.core.domain.usecase.search.GetChartsUseCase
import com.github.adriianh.core.domain.usecase.search.GetExploreUseCase
import com.github.adriianh.core.domain.usecase.search.GetMoodAndGenresUseCase
import com.github.adriianh.core.domain.usecase.search.GetSearchHistoryUseCase
import com.github.adriianh.core.domain.usecase.search.GetSearchSuggestionsUseCase
import com.github.adriianh.core.domain.usecase.search.GetTrendingUseCase
import com.github.adriianh.core.domain.usecase.search.SaveSearchQueryUseCase
import com.github.adriianh.core.domain.usecase.search.SearchAlbumsUseCase
import com.github.adriianh.core.domain.usecase.search.SearchArtistsUseCase
import com.github.adriianh.core.domain.usecase.search.SearchPlaylistsUseCase
import com.github.adriianh.core.domain.usecase.search.SearchSummaryUseCase
import com.github.adriianh.core.domain.usecase.search.SearchTracksUseCase
import com.github.adriianh.core.domain.usecase.search.SearchVideosUseCase
import com.github.adriianh.core.domain.usecase.settings.GetSettingsUseCase
import com.github.adriianh.melo.ui.i18n.SectionTitleKeys
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class SearchViewModel(
    searchTracksUseCase: SearchTracksUseCase,
    searchAlbumsUseCase: SearchAlbumsUseCase,
    searchArtistsUseCase: SearchArtistsUseCase,
    searchPlaylistsUseCase: SearchPlaylistsUseCase,
    searchVideosUseCase: SearchVideosUseCase,
    searchSummaryUseCase: SearchSummaryUseCase,
    private val getExploreUseCase: GetExploreUseCase,
    private val getChartsUseCase: GetChartsUseCase,
    private val getTrendingUseCase: GetTrendingUseCase,
    private val getMoodAndGenresUseCase: GetMoodAndGenresUseCase,
    private val getSearchHistoryUseCase: GetSearchHistoryUseCase,
    private val saveSearchQueryUseCase: SaveSearchQueryUseCase,
    private val deleteSearchQueryUseCase: DeleteSearchQueryUseCase? = null,
    private val getSearchSuggestionsUseCase: GetSearchSuggestionsUseCase,
    private val getRecentTracksUseCase: GetRecentTracksUseCase,
    private val getRemoteHistoryUseCase: GetRemoteHistoryUseCase,
    private val browseCategoryUseCase: BrowseCategoryUseCase,
    private val getSettingsUseCase: GetSettingsUseCase,
    getOfflineTracksUseCase: GetOfflineTracksUseCase,
    scanLocalTracksUseCase: ScanLocalTracksUseCase,
    private val networkMonitor: NetworkMonitor? = null,
) : ViewModel() {
    private val filterDelegate =
        SearchFilterDelegate(
            searchTracksUseCase = searchTracksUseCase,
            searchAlbumsUseCase = searchAlbumsUseCase,
            searchArtistsUseCase = searchArtistsUseCase,
            searchPlaylistsUseCase = searchPlaylistsUseCase,
            searchVideosUseCase = searchVideosUseCase,
            searchSummaryUseCase = searchSummaryUseCase,
        )
    private val offlineDelegate =
        SearchOfflineDelegate(
            getOfflineTracksUseCase = getOfflineTracksUseCase,
            scanLocalTracksUseCase = scanLocalTracksUseCase,
        )

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var searchJob: Job = Job()
    private var loadMoreJob: Job? = null
    private var suggestionsJob: Job = Job()
    private var refreshJob: Job? = null
    private var activeBrowseCategory: Pair<String, String?>? = null

    init {
        viewModelScope.launch {
            val isOnlineFlow = networkMonitor?.isOnline ?: MutableStateFlow(true)
            combine(
                getSettingsUseCase().map { it.offlineMode },
                isOnlineFlow,
            ) { offlineSetting, isOnline ->
                offlineSetting || !isOnline
            }.distinctUntilChanged()
                .collectLatest { offline ->
                    handleOfflineModeChanged(offline)
                }
        }

        loadRecentSearches()
    }

    private fun resetResults() {
        val isOffline = isEffectivelyOffline()
        _uiState.update {
            it.copy(
                summarySections = emptyList(),
                songResults = emptyList(),
                albumResults = emptyList(),
                artistResults = emptyList(),
                playlistResults = emptyList(),
                videoResults = emptyList(),
                suggestions = emptyList(),
                isSearching = false,
                isLoadingMore = false,
                continuation = null,
                isOffline = isOffline,
                isOfflineSearch = isOffline,
            )
        }
    }

    private fun isEffectivelyOffline(): Boolean {
        val isManualOffline = getSettingsUseCase().value.offlineMode
        val isNetworkDisconnected = networkMonitor?.isOnline?.value == false
        return isManualOffline || isNetworkDisconnected
    }

    private suspend fun handleOfflineModeChanged(isOffline: Boolean) {
        _uiState.update {
            it.copy(
                isOffline = isOffline,
                isOfflineSearch = isOffline,
            )
        }
        val currentQuery = _uiState.value.query
        if (isOffline) {
            if (_uiState.value.isBrowsingCategory || _uiState.value.browseCategoryResult != null) {
                exitBrowsing()
            }
            if (currentQuery.isNotBlank()) {
                cancelActiveJobs()
                performOfflineSearch(currentQuery)
            } else {
                loadOfflineExplore()
                loadRecentHistory(isOffline = true)
            }
        } else if (currentQuery.isNotBlank()) {
            cancelActiveJobs()
            performSearch(currentQuery, _uiState.value.selectedFilter)
        } else {
            loadExplore()
            loadMoodAndGenres()
            loadRecentHistory(isOffline = false)
        }
    }

    private fun cancelActiveJobs() {
        searchJob.cancel()
        loadMoreJob?.cancel()
        suggestionsJob.cancel()
    }

    fun onQueryChange(query: String) {
        _uiState.update { it.copy(query = query) }
        cancelActiveJobs()

        if (query.isBlank()) {
            _uiState.update { it.copy(query = "") }
            resetResults()
            loadRecentSearches()
            return
        }

        suggestionsJob =
            viewModelScope.launch {
                if (isEffectivelyOffline()) {
                    _uiState.update { it.copy(suggestions = emptyList()) }
                    return@launch
                }
                delay(200.milliseconds)
                try {
                    val suggestions = getSearchSuggestionsUseCase(query)
                    _uiState.update { it.copy(suggestions = suggestions) }
                } catch (_: Exception) {
                    _uiState.update { it.copy(suggestions = emptyList()) }
                }
            }

        searchJob =
            viewModelScope.launch {
                delay(400.milliseconds)
                performSearch(query, _uiState.value.selectedFilter)
            }
    }

    fun onFilterSelected(filter: SearchFilterType) {
        if (_uiState.value.selectedFilter == filter) return
        _uiState.update { it.copy(selectedFilter = filter) }
        val query = _uiState.value.query
        if (query.isNotBlank()) {
            executeSearch(query)
        }
    }

    fun executeSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        cancelActiveJobs()
        _uiState.update { it.copy(query = trimmed, suggestions = emptyList()) }

        searchJob =
            viewModelScope.launch {
                performSearch(trimmed, _uiState.value.selectedFilter)
            }
    }

    private suspend fun performSearch(
        query: String,
        filter: SearchFilterType,
    ) {
        _uiState.update { it.copy(isSearching = true, isLoadingMore = false, continuation = null) }
        if (isEffectivelyOffline()) {
            performOfflineSearch(query)
            return
        }

        try {
            val update = filterDelegate.searchInitial(query, filter)
            _uiState.update(update)
            saveSearchQueryUseCase(query)
            loadRecentSearches()
        } catch (_: Exception) {
            performOfflineSearch(query)
        }
    }

    fun loadMoreResults() {
        val state = _uiState.value
        val token = state.continuation ?: return
        val activeFilter = state.selectedFilter
        val activeQuery = state.query
        if (!filterDelegate.canLoadMore(state)) return

        loadMoreJob?.cancel()
        loadMoreJob =
            viewModelScope.launch {
                _uiState.update { it.copy(isLoadingMore = true) }
                try {
                    val update = filterDelegate.fetchNextPage(activeQuery, activeFilter, token)
                    _uiState.update { current ->
                        if (current.query != activeQuery || current.selectedFilter != activeFilter) {
                            current.copy(isLoadingMore = false)
                        } else {
                            update(current).copy(isLoadingMore = false)
                        }
                    }
                } catch (_: Exception) {
                    _uiState.update { it.copy(isLoadingMore = false) }
                }
            }
    }

    private suspend fun performOfflineSearch(query: String) {
        val update = offlineDelegate.search(query)
        _uiState.update(update)
        try {
            saveSearchQueryUseCase(query)
            loadRecentSearches()
        } catch (_: Exception) {
        }
    }

    fun onSuggestionSelected(query: String) {
        _uiState.update { it.copy(query = query, suggestions = emptyList()) }
        executeSearch(query)
    }

    fun clearQuery() {
        cancelActiveJobs()
        activeBrowseCategory = null
        _uiState.update { it.copy(query = "") }
        resetResults()
        _uiState.update {
            it.copy(
                browseCategoryResult = null,
                isBrowsingCategory = false,
            )
        }
        loadRecentSearches()
    }

    private fun loadRecentSearches() {
        viewModelScope.launch {
            getSearchHistoryUseCase("", 10).collect { queries ->
                _uiState.update { it.copy(recentSearches = queries) }
            }
        }
    }

    fun deleteRecentSearch(query: String) {
        viewModelScope.launch {
            deleteSearchQueryUseCase?.invoke(query)
        }
    }

    private fun loadRecentHistory(isOffline: Boolean) {
        viewModelScope.launch {
            fetchRecentHistory(isOffline)
        }
    }

    private suspend fun fetchRecentHistory(isOffline: Boolean) {
        try {
            val localTracks =
                getRecentTracksUseCase(10)
                    .first()
                    .map { it.track }

            val history =
                when {
                    isOffline -> offlineDelegate.filterOfflineAvailable(localTracks)
                    localTracks.isNotEmpty() -> localTracks
                    else ->
                        getRemoteHistoryUseCase()
                            .getOrNull()
                            .orEmpty()
                            .map { it.track }
                }
            _uiState.update { it.copy(recentHistory = history) }
        } catch (_: Exception) {
        }
    }

    private fun loadMoodAndGenres() {
        viewModelScope.launch {
            fetchMoodAndGenres(showLoading = true)
        }
    }

    private suspend fun fetchMoodAndGenres(showLoading: Boolean) {
        if (isEffectivelyOffline()) {
            _uiState.update {
                it.copy(
                    moodAndGenres = emptyList(),
                    isLoadingMoodAndGenres = false,
                )
            }
            return
        }
        if (showLoading) {
            _uiState.update { it.copy(isLoadingMoodAndGenres = true) }
        }
        try {
            val groups = getMoodAndGenresUseCase()
            _uiState.update { it.copy(moodAndGenres = groups, isLoadingMoodAndGenres = false) }
        } catch (_: Exception) {
            _uiState.update { it.copy(isLoadingMoodAndGenres = false) }
        }
    }

    private fun loadExplore() {
        viewModelScope.launch {
            fetchExplore(showLoading = true)
        }
    }

    private suspend fun fetchExplore(showLoading: Boolean) {
        if (isEffectivelyOffline()) {
            loadOfflineExplore()
            return
        }
        if (showLoading) {
            _uiState.update { it.copy(isLoadingExplore = true) }
        }
        try {
            val explore = getExploreUseCase()
            val charts = getChartsUseCase()
            val trending = getTrendingUseCase()
            val combined =
                buildList {
                    addAll(explore)
                    addAll(charts)
                    if (trending.isNotEmpty()) {
                        add(
                            HomeSection(
                                title = "Trending",
                                type = HomeSectionType.SONGS,
                                items = trending.map { SearchResult.Song(it) },
                                titleKey = SectionTitleKeys.TRENDING,
                            ),
                        )
                    }
                }.distinctBy { it.titleKey ?: it.title }
            _uiState.update {
                it.copy(
                    exploreSections = combined,
                    isLoadingExplore = false,
                    isOffline = false,
                    isOfflineSearch = false,
                    error = null,
                )
            }
        } catch (e: Exception) {
            if (_uiState.value.exploreSections.isEmpty()) {
                loadOfflineExplore()
            } else {
                _uiState.update {
                    it.copy(
                        isLoadingExplore = false,
                        error = e.message ?: "",
                    )
                }
            }
        }
    }

    private suspend fun loadOfflineExplore() {
        _uiState.update {
            it.copy(
                isLoadingExplore = true,
                isLoadingMoodAndGenres = false,
                moodAndGenres = emptyList(),
                isOffline = true,
                isOfflineSearch = true,
                error = null,
            )
        }
        val offlineSections = offlineDelegate.loadExploreSections()
        _uiState.update {
            it.copy(
                exploreSections = offlineSections,
                isLoadingExplore = false,
                moodAndGenres = emptyList(),
                isLoadingMoodAndGenres = false,
                isOffline = true,
                isOfflineSearch = true,
            )
        }
    }

    fun browseCategory(
        browseId: String,
        params: String?,
    ) {
        if (isEffectivelyOffline()) return
        cancelActiveJobs()
        resetResults()
        activeBrowseCategory = browseId to params
        _uiState.update {
            it.copy(
                query = "",
                isBrowsingCategory = true,
                browseCategoryResult = null,
            )
        }
        searchJob =
            viewModelScope.launch {
                try {
                    val result = browseCategoryUseCase(browseId, params)
                    _uiState.update {
                        it.copy(
                            browseCategoryResult = result,
                            isBrowsingCategory = false,
                        )
                    }
                } catch (_: Exception) {
                    _uiState.update { it.copy(isBrowsingCategory = false) }
                }
            }
    }

    fun exitBrowsing() {
        searchJob.cancel()
        loadMoreJob?.cancel()
        activeBrowseCategory = null
        _uiState.update {
            it.copy(
                browseCategoryResult = null,
                isBrowsingCategory = false,
            )
        }
        loadRecentSearches()
        loadRecentHistory(isOffline = isEffectivelyOffline())
    }

    fun refresh() {
        if (_uiState.value.isRefreshing) return
        refreshJob?.cancel()
        refreshJob =
            viewModelScope.launch {
                _uiState.update { it.copy(isRefreshing = true) }
                try {
                    val state = _uiState.value
                    val category = activeBrowseCategory
                    when {
                        category != null && (state.isBrowsingCategory || state.browseCategoryResult != null) -> {
                            if (!isEffectivelyOffline()) {
                                val result =
                                    runCatching {
                                        browseCategoryUseCase(category.first, category.second)
                                    }.getOrNull()
                                if (result != null) {
                                    _uiState.update {
                                        it.copy(
                                            browseCategoryResult = result,
                                            isBrowsingCategory = false,
                                        )
                                    }
                                }
                            }
                        }

                        state.query.isNotBlank() -> {
                            cancelActiveJobs()
                            performSearch(state.query.trim(), state.selectedFilter)
                        }

                        isEffectivelyOffline() -> {
                            loadOfflineExplore()
                            fetchRecentHistory(isOffline = true)
                        }

                        else -> {
                            coroutineScope {
                                val exploreDeferred = async { fetchExplore(showLoading = false) }
                                val moodDeferred = async { fetchMoodAndGenres(showLoading = false) }
                                val historyDeferred = async { fetchRecentHistory(isOffline = false) }
                                exploreDeferred.await()
                                moodDeferred.await()
                                historyDeferred.await()
                            }
                        }
                    }
                } finally {
                    _uiState.update { it.copy(isRefreshing = false) }
                }
            }
    }
}
