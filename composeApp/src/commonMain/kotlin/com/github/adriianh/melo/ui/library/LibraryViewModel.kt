package com.github.adriianh.melo.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.adriianh.core.domain.cache.EntityCache
import com.github.adriianh.core.domain.cache.LibraryCache
import com.github.adriianh.core.domain.manager.DownloadManager
import com.github.adriianh.core.domain.model.AccountProfile
import com.github.adriianh.core.domain.model.DownloadStatus
import com.github.adriianh.core.domain.model.HistoryEntry
import com.github.adriianh.core.domain.model.LibraryCacheData
import com.github.adriianh.core.domain.model.OfflineTrack
import com.github.adriianh.core.domain.model.Playlist
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.mergeHistoryEntries
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.core.domain.network.NetworkMonitor
import com.github.adriianh.core.domain.player.PlaybackManager
import com.github.adriianh.core.domain.repository.LibraryUpdateEvent
import com.github.adriianh.core.domain.usecase.library.AddFavoriteUseCase
import com.github.adriianh.core.domain.usecase.library.AddTrackToPlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.AddTracksToPlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.CreatePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.DeleteLocalPlaylistResult
import com.github.adriianh.core.domain.usecase.library.DeletePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.DeleteSyncedPlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.GetAccountProfileUseCase
import com.github.adriianh.core.domain.usecase.library.GetFavoritesUseCase
import com.github.adriianh.core.domain.usecase.library.GetLikedSongsUseCase
import com.github.adriianh.core.domain.usecase.library.GetPlaylistIdsForTrackUseCase
import com.github.adriianh.core.domain.usecase.library.GetPlaylistTracksUseCase
import com.github.adriianh.core.domain.usecase.library.GetPlaylistsUseCase
import com.github.adriianh.core.domain.usecase.library.GetRemoteHistoryUseCase
import com.github.adriianh.core.domain.usecase.library.GetUserAlbumsUseCase
import com.github.adriianh.core.domain.usecase.library.GetUserArtistsUseCase
import com.github.adriianh.core.domain.usecase.library.GetUserPlaylistsUseCase
import com.github.adriianh.core.domain.usecase.library.ObserveLibraryUpdatesUseCase
import com.github.adriianh.core.domain.usecase.library.RemoveFavoriteUseCase
import com.github.adriianh.core.domain.usecase.library.RenamePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.ToggleLikeTrackUseCase
import com.github.adriianh.core.domain.usecase.offline.DeleteDownloadedTrackUseCase
import com.github.adriianh.core.domain.usecase.offline.EnrichLocalTracksUseCase
import com.github.adriianh.core.domain.usecase.offline.GetOfflineTracksUseCase
import com.github.adriianh.core.domain.usecase.offline.ScanLocalTracksUseCase
import com.github.adriianh.core.domain.usecase.offline.SyncOfflineTracksUseCase
import com.github.adriianh.core.domain.usecase.playback.GetRecentTracksUseCase
import com.github.adriianh.core.domain.usecase.settings.GetSettingsUseCase
import com.github.adriianh.core.domain.usecase.settings.UpdateSettingsUseCase
import com.github.adriianh.core.util.MeloDispatchers
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.library_group_collection
import com.github.adriianh.melo.resources.library_group_device
import com.github.adriianh.melo.resources.library_group_history
import com.github.adriianh.melo.resources.library_sort_artist_az
import com.github.adriianh.melo.resources.library_sort_duration
import com.github.adriianh.melo.resources.library_sort_recently_added
import com.github.adriianh.melo.resources.library_sort_title_az
import com.github.adriianh.melo.resources.library_tab_albums
import com.github.adriianh.melo.resources.library_tab_artists
import com.github.adriianh.melo.resources.library_tab_downloads
import com.github.adriianh.melo.resources.library_tab_history
import com.github.adriianh.melo.resources.library_tab_liked
import com.github.adriianh.melo.resources.library_tab_local
import com.github.adriianh.melo.resources.library_tab_playlists
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

private const val CACHE_FRESHNESS_THRESHOLD_MS = 10 * 60 * 1000L

enum class LibraryTab(
    val labelRes: StringResource,
) {
    PLAYLISTS(Res.string.library_tab_playlists),
    LIKED(Res.string.library_tab_liked),
    DOWNLOADS(Res.string.library_tab_downloads),
    LOCAL(Res.string.library_tab_local),
    ARTISTS(Res.string.library_tab_artists),
    ALBUMS(Res.string.library_tab_albums),
    HISTORY(Res.string.library_tab_history),
}

enum class LibrarySortOrder(
    val labelRes: StringResource,
) {
    RECENTLY_ADDED(Res.string.library_sort_recently_added),
    TITLE_A_Z(Res.string.library_sort_title_az),
    ARTIST_A_Z(Res.string.library_sort_artist_az),
    DURATION(Res.string.library_sort_duration),
}

enum class LibraryViewMode {
    GRID,
    COMPACT_LIST,
}

enum class LibraryCategory(
    val labelRes: StringResource,
    val tabs: List<LibraryTab>,
) {
    COLLECTION(
        Res.string.library_group_collection,
        listOf(LibraryTab.PLAYLISTS, LibraryTab.LIKED, LibraryTab.ALBUMS, LibraryTab.ARTISTS),
    ),
    DEVICE(Res.string.library_group_device, listOf(LibraryTab.DOWNLOADS, LibraryTab.LOCAL)),
    HISTORY(Res.string.library_group_history, listOf(LibraryTab.HISTORY)),
    ;

    companion object {
        fun fromTab(tab: LibraryTab): LibraryCategory = entries.firstOrNull { tab in it.tabs } ?: COLLECTION
    }
}

data class LibraryUiState(
    val isLoggedIn: Boolean = false,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isScanningLocal: Boolean = false,
    val profile: AccountProfile? = null,
    val selectedTab: LibraryTab = LibraryTab.PLAYLISTS,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val sortOrder: LibrarySortOrder = LibrarySortOrder.RECENTLY_ADDED,
    val viewMode: LibraryViewMode = LibraryViewMode.GRID,
    val playlists: List<SearchResult.Playlist> = emptyList(),
    val customPlaylists: List<Playlist> = emptyList(),
    val likedSongs: List<Track> = emptyList(),
    val likedTrackOrigins: Map<String, LikeOrigin> = emptyMap(),
    val unsyncedLocalLikesCount: Int = 0,
    val isSyncingLocalLikes: Boolean = false,
    val canSyncLocalLikes: Boolean = false,
    val downloadedTracks: List<OfflineTrack> = emptyList(),
    val localTracks: List<Track> = emptyList(),
    val localLibraryPaths: List<String> = emptyList(),
    val activeDownloads: Map<String, Float> = emptyMap(),
    val artists: List<SearchResult.Artist> = emptyList(),
    val albums: List<SearchResult.Album> = emptyList(),
    val history: List<HistoryEntry> = emptyList(),
    val error: String? = null,
    val isOffline: Boolean = false,
    val downloadedTrackIds: Set<String> = emptySet(),
    val localTrackIds: Set<String> = emptySet(),
    val offlineAlbumIds: Set<String> = emptySet(),
    val offlineArtistIds: Set<String> = emptySet(),
    val offlineRemotePlaylistIds: Set<String> = emptySet(),
    val offlineCustomPlaylistIds: Set<Long> = emptySet(),
    val pendingLocalOnlyDelete: Playlist? = null,
) {
    fun likeOriginOf(track: Track): LikeOrigin? = likedTrackOrigins[canonicalLikeKey(track)]

    fun isTrackLiked(track: Track): Boolean = likeOriginOf(track) != null
}

@Suppress("LargeClass", "LongParameterList", "TooManyFunctions")
class LibraryViewModel(
    private val getSettingsUseCase: GetSettingsUseCase,
    private val updateSettingsUseCase: UpdateSettingsUseCase,
    private val getAccountProfileUseCase: GetAccountProfileUseCase,
    private val getUserPlaylistsUseCase: GetUserPlaylistsUseCase,
    private val getPlaylistsUseCase: GetPlaylistsUseCase,
    private val createPlaylistUseCase: CreatePlaylistUseCase,
    private val renamePlaylistUseCase: RenamePlaylistUseCase,
    private val deletePlaylistUseCase: DeletePlaylistUseCase,
    private val deleteSyncedPlaylistUseCase: DeleteSyncedPlaylistUseCase? = null,
    private val addTrackToPlaylistUseCase: AddTrackToPlaylistUseCase,
    private val addTracksToPlaylistUseCase: AddTracksToPlaylistUseCase,
    private val getPlaylistIdsForTrackUseCase: GetPlaylistIdsForTrackUseCase,
    private val getLikedSongsUseCase: GetLikedSongsUseCase,
    private val getUserArtistsUseCase: GetUserArtistsUseCase,
    private val getUserAlbumsUseCase: GetUserAlbumsUseCase,
    private val getRemoteHistoryUseCase: GetRemoteHistoryUseCase,
    private val getRecentTracksUseCase: GetRecentTracksUseCase,
    private val toggleLikeTrackUseCase: ToggleLikeTrackUseCase,
    private val getOfflineTracksUseCase: GetOfflineTracksUseCase,
    private val scanLocalTracksUseCase: ScanLocalTracksUseCase,
    private val enrichLocalTracksUseCase: EnrichLocalTracksUseCase,
    private val deleteDownloadedTrackUseCase: DeleteDownloadedTrackUseCase,
    private val syncOfflineTracksUseCase: SyncOfflineTracksUseCase,
    private val downloadManager: DownloadManager,
    private val playbackManager: PlaybackManager,
    private val libraryCache: LibraryCache,
    observeLibraryUpdatesUseCase: ObserveLibraryUpdatesUseCase? = null,
    private val networkMonitor: NetworkMonitor? = null,
    private val entityCache: EntityCache? = null,
    private val getPlaylistTracksUseCase: GetPlaylistTracksUseCase? = null,
    private val getFavoritesUseCase: GetFavoritesUseCase? = null,
    private val addFavoriteUseCase: AddFavoriteUseCase? = null,
    private val removeFavoriteUseCase: RemoveFavoriteUseCase? = null,
    private val ioDispatcher: CoroutineDispatcher = MeloDispatchers.IO,
) : ViewModel() {
    private val _uiState = MutableStateFlow(LibraryUiState())
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    private var localHistory: List<HistoryEntry> = emptyList()
    private var remoteHistory: List<HistoryEntry> = emptyList()
    private var localLikedSongs: List<Track> = emptyList()
    private var remoteLikedSongs: List<Track> = emptyList()
    private var hasAttemptedAutoSyncForSession: Boolean = false
    private val customPlaylistTracksMap = mutableMapOf<Long, List<Track>>()
    private val customPlaylistJobs = mutableMapOf<Long, Job>()

    private fun updateMergedHistory() {
        val merged = mergeHistoryEntries(localHistory, remoteHistory)
        _uiState.update { it.copy(history = merged) }
    }

    private fun updateMergedLikedSongs() {
        val merged = mergeLikedTracks(localLikedSongs, remoteLikedSongs)
        val unsyncedCount = findUnsyncedRemoteCapableLikes(merged).size
        _uiState.update {
            it.copy(
                likedSongs = merged.tracks,
                likedTrackOrigins = merged.origins,
                unsyncedLocalLikesCount = unsyncedCount,
            )
        }
    }

    private fun updateCanSyncLocalLikes(
        isLoggedIn: Boolean = _uiState.value.isLoggedIn,
        isOffline: Boolean = _uiState.value.isOffline,
        syncLikesEnabled: Boolean = getSettingsUseCase().value.syncLikesToYouTube,
    ) {
        _uiState.update {
            it.copy(canSyncLocalLikes = isLoggedIn && !isOffline && syncLikesEnabled)
        }
    }

    fun isEffectivelyOffline(): Boolean =
        getSettingsUseCase().value.offlineMode ||
            (networkMonitor?.isOnline?.value == false)

    init {
        viewModelScope.launch(ioDispatcher) {
            val isOnlineFlow = networkMonitor?.isOnline ?: MutableStateFlow(true)
            combine(
                getSettingsUseCase().map { it.offlineMode },
                isOnlineFlow,
            ) { offlineMode, isOnline ->
                offlineMode || !isOnline
            }.distinctUntilChanged()
                .collectLatest { isOffline ->
                    _uiState.update { it.copy(isOffline = isOffline) }
                    updateCanSyncLocalLikes(isOffline = isOffline)
                    updateOfflineAvailability()
                }
        }
        viewModelScope.launch(ioDispatcher) {
            getPlaylistsUseCase().collectLatest { playlists ->
                _uiState.update { it.copy(customPlaylists = playlists) }
                observeCustomPlaylistTracks(playlists)
                updateOfflineAvailability()
            }
        }
        viewModelScope.launch(ioDispatcher) {
            getRecentTracksUseCase(limit = 100).collectLatest { recent ->
                localHistory = recent
                updateMergedHistory()
            }
        }
        getFavoritesUseCase?.let { observeFavorites ->
            viewModelScope.launch(ioDispatcher) {
                observeFavorites().collectLatest { favorites ->
                    localLikedSongs = favorites
                    updateMergedLikedSongs()
                    updateOfflineAvailability()
                }
            }
        }
        viewModelScope.launch(ioDispatcher) {
            getOfflineTracksUseCase().collectLatest { tracks ->
                val completed = tracks.filter { it.downloadStatus == DownloadStatus.COMPLETED }
                _uiState.update { current ->
                    current.copy(downloadedTracks = completed)
                }
                updateOfflineAvailability()
            }
        }
        viewModelScope.launch(ioDispatcher) {
            delay(3500.milliseconds)
            syncOfflineTracksUseCase()
        }

        viewModelScope.launch(ioDispatcher) {
            downloadManager.activeDownloads.collectLatest { downloads ->
                _uiState.update { it.copy(activeDownloads = downloads) }
            }
        }

        viewModelScope.launch(ioDispatcher) {
            getSettingsUseCase().collectLatest { settings ->
                _uiState.update {
                    it.copy(
                        localLibraryPaths = settings.localLibraryPaths,
                    )
                }
                updateCanSyncLocalLikes(syncLikesEnabled = settings.syncLikesToYouTube)
            }
        }
        viewModelScope.launch(ioDispatcher) {
            getSettingsUseCase()
                .map { it.autoSyncLocalLikesToYouTube }
                .distinctUntilChanged()
                .collectLatest { autoSyncEnabled ->
                    if (autoSyncEnabled) {
                        hasAttemptedAutoSyncForSession = false
                        maybeAutoSyncLocalLikes()
                    }
                }
        }
        viewModelScope.launch(ioDispatcher) {
            val initialSettings = getSettingsUseCase.getSnapshot()
            val initialSession =
                initialSettings.sessionCookies
                    ?.takeIf { it.isNotBlank() } to initialSettings.accountPageId

            val initiallyLoggedIn = initialSession.first != null
            _uiState.update { it.copy(isLoggedIn = initiallyLoggedIn) }
            updateCanSyncLocalLikes(
                isLoggedIn = initiallyLoggedIn,
                syncLikesEnabled = initialSettings.syncLikesToYouTube,
            )

            getSettingsUseCase()
                .map {
                    it.sessionCookies?.takeIf { cookies -> cookies.isNotBlank() } to it.accountPageId
                }.dropWhile { it == initialSession }
                .distinctUntilChanged()
                .collectLatest { (cookies, _) ->
                    val loggedIn = cookies != null
                    hasAttemptedAutoSyncForSession = false
                    _uiState.update { it.copy(isLoggedIn = loggedIn) }
                    updateCanSyncLocalLikes(isLoggedIn = loggedIn)
                    if (loggedIn) {
                        refreshAll()
                    } else {
                        libraryCache.clear()
                        remoteHistory = emptyList()
                        remoteLikedSongs = emptyList()
                        _uiState.update {
                            it.copy(
                                profile = null,
                                playlists = emptyList(),
                                albums = emptyList(),
                                artists = emptyList(),
                            )
                        }
                        updateMergedLikedSongs()
                        updateMergedHistory()
                        updateOfflineAvailability()
                    }
                }
        }
        viewModelScope.launch(ioDispatcher) {
            libraryCache.get()?.let { cached ->
                remoteHistory = cached.remoteHistory
                remoteLikedSongs = cached.likedSongs
                _uiState.update { current ->
                    current.copy(
                        profile = cached.profile ?: current.profile,
                        playlists = cached.playlists,
                        albums = cached.albums,
                        artists = cached.artists,
                    )
                }
                updateMergedLikedSongs()
                updateMergedHistory()
                updateOfflineAvailability()
            }
        }

        observeLibraryUpdatesUseCase?.let { observeUseCase ->
            viewModelScope.launch(ioDispatcher) {
                observeUseCase().collectLatest { event ->
                    when (event) {
                        is LibraryUpdateEvent.TrackLiked -> {
                            if (!event.isLiked) {
                                val targetKey = canonicalLikeKeyFromId(event.videoId)
                                remoteLikedSongs =
                                    remoteLikedSongs.filterNot { canonicalLikeKey(it) == targetKey }
                                updateMergedLikedSongs()
                            }
                            refreshLikedSongs()
                        }

                        is LibraryUpdateEvent.AlbumSaved -> {
                            refreshAlbums()
                        }

                        is LibraryUpdateEvent.PlaylistSaved,
                        is LibraryUpdateEvent.PlaylistCreated,
                        is LibraryUpdateEvent.PlaylistRenamed,
                        is LibraryUpdateEvent.PlaylistDeleted,
                        -> {
                            refreshPlaylists()
                        }

                        is LibraryUpdateEvent.ArtistSubscribed -> {
                            refreshArtists()
                        }
                    }
                }
            }
        }
    }

    private fun observeCustomPlaylistTracks(playlists: List<Playlist>) {
        if (getPlaylistTracksUseCase == null) return
        val currentIds = playlists.map { it.id }.toSet()
        val removed = customPlaylistJobs.keys - currentIds
        for (id in removed) {
            customPlaylistJobs.remove(id)?.cancel()
            customPlaylistTracksMap.remove(id)
        }
        for ((id) in playlists) {
            if (!customPlaylistJobs.containsKey(id)) {
                val job =
                    viewModelScope.launch(ioDispatcher) {
                        getPlaylistTracksUseCase.invoke(id).collectLatest { tracks ->
                            customPlaylistTracksMap[id] = tracks
                            updateOfflineAvailability()
                        }
                    }
                customPlaylistJobs[id] = job
            }
        }
    }

    private fun updateOfflineAvailability() {
        val current = _uiState.value
        val dlIds = computeOfflineTrackIds(current.downloadedTracks)
        val locIds = current.localTracks.map { it.id }.toSet()
        val allOfflineTracks = current.downloadedTracks.map { it.track } + current.localTracks
        val allOfflineTrackIds = dlIds + locIds

        val offAlbumIds = computeOfflineAlbumIds(current.albums, allOfflineTracks, entityCache)
        val offArtistIds = computeOfflineArtistIds(current.artists, allOfflineTracks, entityCache)
        val offRemotePlIds = computeOfflineRemotePlaylistIds(current.playlists, allOfflineTrackIds, entityCache)
        val offCustomPlIds =
            if (getPlaylistTracksUseCase != null) {
                computeOfflineCustomPlaylistIds(current.customPlaylists, customPlaylistTracksMap, allOfflineTrackIds)
            } else {
                current.customPlaylists.map { it.id }.toSet()
            }

        _uiState.update {
            it.copy(
                downloadedTrackIds = dlIds,
                localTrackIds = locIds,
                offlineAlbumIds = offAlbumIds,
                offlineArtistIds = offArtistIds,
                offlineRemotePlaylistIds = offRemotePlIds,
                offlineCustomPlaylistIds = offCustomPlIds,
            )
        }
    }

    fun onScreenVisible() {
        if (!_uiState.value.isLoggedIn || isEffectivelyOffline()) return

        val cached = libraryCache.getSync()
        val isStale =
            cached == null ||
                (Clock.System.now().toEpochMilliseconds() - cached.lastSyncedAt > CACHE_FRESHNESS_THRESHOLD_MS)

        if (isStale) {
            refreshAll(silent = true)
        }
    }

    fun selectTab(tab: LibraryTab) {
        _uiState.update { it.copy(selectedTab = tab) }
        when (tab) {
            LibraryTab.LOCAL -> {
                if (_uiState.value.localTracks.isEmpty()) {
                    scanLocalTracks()
                }
            }

            LibraryTab.HISTORY -> {
                if (_uiState.value.isLoggedIn && !isEffectivelyOffline()) {
                    refreshRemoteHistory()
                }
            }

            LibraryTab.LIKED -> {
                if (_uiState.value.isLoggedIn && !isEffectivelyOffline() && remoteLikedSongs.isEmpty()) {
                    refreshLikedSongs()
                }
            }

            LibraryTab.PLAYLISTS -> {
                if (_uiState.value.isLoggedIn && !isEffectivelyOffline() && _uiState.value.playlists.isEmpty()) {
                    refreshPlaylists()
                }
            }

            LibraryTab.ALBUMS -> {
                if (_uiState.value.isLoggedIn && !isEffectivelyOffline() && _uiState.value.albums.isEmpty()) {
                    refreshAlbums()
                }
            }

            LibraryTab.ARTISTS -> {
                if (_uiState.value.isLoggedIn && !isEffectivelyOffline() && _uiState.value.artists.isEmpty()) {
                    refreshArtists()
                }
            }

            else -> {}
        }
    }

    fun refreshRemoteHistory() {
        if (!_uiState.value.isLoggedIn || isEffectivelyOffline()) return
        viewModelScope.launch(ioDispatcher) {
            val result = getRemoteHistoryUseCase()
            if (result.isSuccess) {
                remoteHistory = result.getOrDefault(emptyList())
                updateMergedHistory()
            }
            saveCurrentCacheSnapshot()
        }
    }

    fun refreshLikedSongs() {
        if (!_uiState.value.isLoggedIn || isEffectivelyOffline()) return
        viewModelScope.launch(ioDispatcher) {
            val result = getLikedSongsUseCase()
            if (result.isSuccess) {
                remoteLikedSongs = result.getOrDefault(remoteLikedSongs)
                updateMergedLikedSongs()
                updateOfflineAvailability()
                maybeAutoSyncLocalLikes()
            }
            saveCurrentCacheSnapshot()
        }
    }

    fun refreshPlaylists() {
        if (!_uiState.value.isLoggedIn || isEffectivelyOffline()) return
        viewModelScope.launch(ioDispatcher) {
            val result = getUserPlaylistsUseCase()
            if (result.isSuccess) {
                _uiState.update { it.copy(playlists = result.getOrDefault(it.playlists)) }
                updateOfflineAvailability()
            }
            saveCurrentCacheSnapshot()
        }
    }

    fun refreshAlbums() {
        if (!_uiState.value.isLoggedIn || isEffectivelyOffline()) return
        viewModelScope.launch(ioDispatcher) {
            val result = getUserAlbumsUseCase()
            if (result.isSuccess) {
                _uiState.update { it.copy(albums = result.getOrDefault(it.albums)) }
                updateOfflineAvailability()
            }
            saveCurrentCacheSnapshot()
        }
    }

    fun refreshArtists() {
        if (!_uiState.value.isLoggedIn || isEffectivelyOffline()) return
        viewModelScope.launch(ioDispatcher) {
            val result = getUserArtistsUseCase()
            if (result.isSuccess) {
                _uiState.update { it.copy(artists = result.getOrDefault(it.artists)) }
                updateOfflineAvailability()
            }
            saveCurrentCacheSnapshot()
        }
    }

    fun scanLocalTracks() {
        viewModelScope.launch(ioDispatcher) {
            _uiState.update { it.copy(isScanningLocal = true) }
            val settings = getSettingsUseCase.getSnapshot()
            val paths = settings.localLibraryPaths
            val scanned = scanLocalTracksUseCase(paths)
            _uiState.update {
                it.copy(
                    localTracks = scanned,
                    localLibraryPaths = paths,
                    isScanningLocal = false,
                )
            }

            if (scanned.isNotEmpty()) {
                val enriched = enrichLocalTracksUseCase(scanned)
                _uiState.update { it.copy(localTracks = enriched) }
            }
            updateOfflineAvailability()
        }
    }

    fun addLocalLibraryPath(path: String) {
        if (path.isBlank()) return
        viewModelScope.launch(ioDispatcher) {
            val currentSettings = getSettingsUseCase.getSnapshot()
            val cleanPath = path.trim()
            if (cleanPath !in currentSettings.localLibraryPaths) {
                val updatedPaths = currentSettings.localLibraryPaths + cleanPath
                updateSettingsUseCase(currentSettings.copy(localLibraryPaths = updatedPaths))
                _uiState.update { it.copy(localLibraryPaths = updatedPaths) }
                scanLocalTracks()
            }
        }
    }

    fun removeLocalLibraryPath(path: String) {
        viewModelScope.launch(ioDispatcher) {
            val currentSettings = getSettingsUseCase.getSnapshot()
            val updatedPaths = currentSettings.localLibraryPaths.filter { it != path }
            updateSettingsUseCase(currentSettings.copy(localLibraryPaths = updatedPaths))
            _uiState.update { it.copy(localLibraryPaths = updatedPaths) }
            scanLocalTracks()
        }
    }

    fun downloadTrack(track: Track) {
        viewModelScope.launch(ioDispatcher) {
            downloadManager.downloadTrack(track)
        }
    }

    fun deleteDownloadedTrack(trackId: String) {
        viewModelScope.launch(ioDispatcher) {
            deleteDownloadedTrackUseCase(trackId)
        }
    }

    fun refreshAll(silent: Boolean = false) {
        if (!silent && _uiState.value.isRefreshing) return
        if (!silent) {
            _uiState.update { it.copy(isRefreshing = true) }
        }
        viewModelScope.launch(ioDispatcher) {
            try {
                syncOfflineTracksUseCase()
                scanLocalTracks()
                if (!_uiState.value.isLoggedIn || isEffectivelyOffline()) return@launch

                if (!silent) {
                    _uiState.update { it.copy(isLoading = true, error = null) }
                }

                val profileDeferred = async { getAccountProfileUseCase() }
                val playlistsDeferred = async { getUserPlaylistsUseCase() }
                val likedSongsDeferred = async { getLikedSongsUseCase() }
                val artistsDeferred = async { getUserArtistsUseCase() }
                val albumsDeferred = async { getUserAlbumsUseCase() }
                val historyDeferred = async { getRemoteHistoryUseCase() }

                val profileResult = profileDeferred.await()
                val playlistsResult = playlistsDeferred.await()
                val likedSongsResult = likedSongsDeferred.await()
                val artistsResult = artistsDeferred.await()
                val albumsResult = albumsDeferred.await()
                val historyResult = historyDeferred.await()

                remoteHistory = historyResult.getOrDefault(remoteHistory)
                remoteLikedSongs = likedSongsResult.getOrDefault(remoteLikedSongs)

                _uiState.update { current ->
                    current.copy(
                        isLoading = false,
                        profile = profileResult.getOrNull() ?: current.profile,
                        playlists = playlistsResult.getOrDefault(current.playlists),
                        artists = artistsResult.getOrDefault(current.artists),
                        albums = albumsResult.getOrDefault(current.albums),
                        error =
                            if (!silent && playlistsResult.isFailure && likedSongsResult.isFailure) {
                                ""
                            } else {
                                current.error
                            },
                    )
                }
                updateMergedLikedSongs()
                updateMergedHistory()
                updateOfflineAvailability()
                saveCurrentCacheSnapshot()
                if (likedSongsResult.isSuccess) {
                    maybeAutoSyncLocalLikes()
                }
            } finally {
                if (!silent) {
                    _uiState.update { it.copy(isRefreshing = false) }
                }
            }
        }
    }

    fun playTrack(
        track: Track,
        queue: List<Track> = emptyList(),
    ) {
        val isOffline = isEffectivelyOffline()
        val isTrackOffline = isOfflineTrack(track)
        if (isOffline && !isTrackOffline) {
            return
        }
        val effectiveQueue =
            if (isOffline) {
                queue.filter { isOfflineTrack(it) }
            } else {
                queue
            }
        if (effectiveQueue.isNotEmpty()) {
            val index = effectiveQueue.indexOf(track).coerceAtLeast(0)
            playbackManager.setQueue(effectiveQueue, index)
        } else {
            playbackManager.playTrack(track)
        }
    }

    private fun isOfflineTrack(track: Track): Boolean {
        val state = _uiState.value
        return track.id in state.downloadedTrackIds ||
            track.id.removePrefix("piped:") in state.downloadedTrackIds ||
            (track.sourceId != null && track.sourceId in state.downloadedTrackIds) ||
            track.id in state.localTrackIds
    }

    fun toggleLike(
        track: Track,
        isLiked: Boolean,
    ) {
        viewModelScope.launch(ioDispatcher) {
            val targetKey = canonicalLikeKey(track)
            if (isLiked) {
                localLikedSongs = listOf(track) + localLikedSongs.filterNot { canonicalLikeKey(it) == targetKey }
                updateMergedLikedSongs()
                addFavoriteUseCase?.invoke(track)
            } else {
                localLikedSongs = localLikedSongs.filterNot { canonicalLikeKey(it) == targetKey }
                remoteLikedSongs = remoteLikedSongs.filterNot { canonicalLikeKey(it) == targetKey }
                updateMergedLikedSongs()
                removeFavoriteUseCase?.invoke(track.id)
                track.sourceId
                    ?.takeIf { it.isNotBlank() && it != track.id }
                    ?.let { removeFavoriteUseCase?.invoke(it) }
            }

            val remoteVideoId = extractRemoteVideoId(track)
            if (remoteVideoId != null && canSyncLikesRemotely()) {
                syncLikeChangeRemotely(remoteVideoId, isLiked)
            }
        }
    }

    fun toggleLike(
        trackId: String,
        isLiked: Boolean,
    ) {
        val targetKey = canonicalLikeKeyFromId(trackId)
        val current = _uiState.value
        val resolved =
            current.likedSongs.firstOrNull { canonicalLikeKey(it) == targetKey }
                ?: current.localTracks.firstOrNull { canonicalLikeKey(it) == targetKey }
                ?: current.downloadedTracks.firstOrNull { canonicalLikeKey(it.track) == targetKey }?.track
                ?: current.history.firstOrNull { canonicalLikeKey(it.track) == targetKey }?.track
        if (resolved != null) {
            toggleLike(resolved, isLiked)
            return
        }
        viewModelScope.launch(ioDispatcher) {
            if (!isLiked) {
                localLikedSongs = localLikedSongs.filterNot { canonicalLikeKey(it) == targetKey }
                remoteLikedSongs = remoteLikedSongs.filterNot { canonicalLikeKey(it) == targetKey }
                updateMergedLikedSongs()
                removeFavoriteUseCase?.invoke(trackId)
            }
            if (!isLocalLikeId(trackId) && canSyncLikesRemotely()) {
                syncLikeChangeRemotely(trackId.removePrefix("piped:"), isLiked)
            }
        }
    }

    private suspend fun canSyncLikesRemotely(): Boolean {
        val isOnlineAndLoggedIn = _uiState.value.isLoggedIn && !isEffectivelyOffline()
        return isOnlineAndLoggedIn && getSettingsUseCase.getSnapshot().syncLikesToYouTube
    }

    private suspend fun syncLikeChangeRemotely(
        remoteVideoId: String,
        isLiked: Boolean,
    ) {
        val syncResult = toggleLikeTrackUseCase(remoteVideoId, isLiked)
        if (syncResult.isSuccess) {
            val updatedRemote = getLikedSongsUseCase().getOrNull()
            if (updatedRemote != null) {
                remoteLikedSongs = updatedRemote
                updateMergedLikedSongs()
                saveCurrentCacheSnapshot()
            }
        }
    }

    fun syncLocalLikesToYouTube() {
        if (_uiState.value.isSyncingLocalLikes || !_uiState.value.isLoggedIn || isEffectivelyOffline()) return
        viewModelScope.launch(ioDispatcher) {
            runSyncLocalLikesToYouTube()
        }
    }

    private suspend fun maybeAutoSyncLocalLikes() {
        val settings = getSettingsUseCase.getSnapshot()
        val shouldAutoSync =
            !hasAttemptedAutoSyncForSession &&
                settings.autoSyncLocalLikesToYouTube &&
                settings.syncLikesToYouTube
        if (!shouldAutoSync || !_uiState.value.isLoggedIn || isEffectivelyOffline()) return
        val pending = findUnsyncedRemoteCapableLikes(mergeLikedTracks(localLikedSongs, remoteLikedSongs))
        if (pending.isEmpty()) return
        hasAttemptedAutoSyncForSession = true
        runSyncLocalLikesToYouTube()
    }

    private suspend fun runSyncLocalLikesToYouTube() {
        if (_uiState.value.isSyncingLocalLikes || !canSyncLikesRemotely()) return
        val pending = findUnsyncedRemoteCapableLikes(mergeLikedTracks(localLikedSongs, remoteLikedSongs))
        if (pending.isEmpty()) return
        _uiState.update { it.copy(isSyncingLocalLikes = true) }
        try {
            for (track in pending) {
                val videoId = extractRemoteVideoId(track) ?: continue
                runCatching { toggleLikeTrackUseCase(videoId, true) }
            }
            val updatedRemote = getLikedSongsUseCase().getOrNull()
            if (updatedRemote != null) {
                remoteLikedSongs = updatedRemote
                updateMergedLikedSongs()
                saveCurrentCacheSnapshot()
            }
        } finally {
            _uiState.update { it.copy(isSyncingLocalLikes = false) }
        }
    }

    fun createPlaylist(
        name: String,
        onCreated: ((Long) -> Unit)? = null,
    ) {
        if (name.isBlank()) return
        viewModelScope.launch(ioDispatcher) {
            val id = createPlaylistUseCase(name)
            onCreated?.invoke(id)
        }
    }

    fun renamePlaylist(
        id: Long,
        newName: String,
    ) {
        if (newName.isBlank()) return
        viewModelScope.launch(ioDispatcher) {
            renamePlaylistUseCase(id, newName)
        }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch(ioDispatcher) {
            val result =
                deleteSyncedPlaylistUseCase?.invoke(id)
                    ?: run {
                        deletePlaylistUseCase(id)
                        DeleteLocalPlaylistResult.Deleted
                    }
            if (result is DeleteLocalPlaylistResult.RemoteDeleteFailed) {
                val target = _uiState.value.customPlaylists.firstOrNull { it.id == id }
                if (target != null) {
                    _uiState.update { it.copy(pendingLocalOnlyDelete = target) }
                }
            }
        }
    }

    fun dismissLocalOnlyDelete() {
        _uiState.update { it.copy(pendingLocalOnlyDelete = null) }
    }

    fun confirmLocalOnlyDelete() {
        val target = _uiState.value.pendingLocalOnlyDelete ?: return
        _uiState.update { it.copy(pendingLocalOnlyDelete = null) }
        viewModelScope.launch(ioDispatcher) {
            if (deleteSyncedPlaylistUseCase != null) {
                deleteSyncedPlaylistUseCase.invoke(target.id, forceLocalOnly = true)
            } else {
                deletePlaylistUseCase(target.id)
            }
        }
    }

    fun addTrackToPlaylist(
        playlistId: Long,
        track: Track,
        onAdded: (() -> Unit)? = null,
    ) {
        viewModelScope.launch(ioDispatcher) {
            addTrackToPlaylistUseCase(playlistId, track)
            onAdded?.invoke()
        }
    }

    fun addTracksToPlaylist(
        playlistId: Long,
        tracks: List<Track>,
        onAdded: ((Int) -> Unit)? = null,
    ) {
        viewModelScope.launch(ioDispatcher) {
            val count = addTracksToPlaylistUseCase(playlistId, tracks)
            onAdded?.invoke(count)
        }
    }

    fun getPlaylistIdsForTrack(trackId: String): Flow<Set<Long>> = getPlaylistIdsForTrackUseCase(trackId)

    fun setSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun toggleSearchActive(active: Boolean? = null) {
        val newActive = active ?: !_uiState.value.isSearchActive
        _uiState.value =
            _uiState.value.copy(
                isSearchActive = newActive,
                searchQuery = if (!newActive) "" else _uiState.value.searchQuery,
            )
    }

    fun setSortOrder(order: LibrarySortOrder) {
        _uiState.value = _uiState.value.copy(sortOrder = order)
    }

    fun setViewMode(mode: LibraryViewMode) {
        _uiState.value = _uiState.value.copy(viewMode = mode)
    }

    private suspend fun saveCurrentCacheSnapshot() {
        val current = _uiState.value

        libraryCache.save(
            LibraryCacheData(
                playlists = current.playlists,
                likedSongs = remoteLikedSongs,
                albums = current.albums,
                artists = current.artists,
                profile = current.profile,
                remoteHistory = remoteHistory,
                lastSyncedAt = Clock.System.now().toEpochMilliseconds(),
            ),
        )
    }
}
