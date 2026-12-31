package com.github.adriianh.melo.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.adriianh.core.domain.cache.EntityCache
import com.github.adriianh.core.domain.cache.LibraryCache
import com.github.adriianh.core.domain.manager.DownloadManager
import com.github.adriianh.core.domain.model.DownloadStatus
import com.github.adriianh.core.domain.model.OfflineTrack
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.core.domain.model.search.entityId
import com.github.adriianh.core.domain.network.NetworkMonitor
import com.github.adriianh.core.domain.repository.OfflineRepository
import com.github.adriianh.core.domain.usecase.library.DeleteLocalPlaylistResult
import com.github.adriianh.core.domain.usecase.library.DeletePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.DeleteSyncedPlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.GetFavoritesUseCase
import com.github.adriianh.core.domain.usecase.library.GetPlaylistTracksUseCase
import com.github.adriianh.core.domain.usecase.library.GetUserAlbumsUseCase
import com.github.adriianh.core.domain.usecase.library.GetUserArtistsUseCase
import com.github.adriianh.core.domain.usecase.library.GetUserPlaylistsUseCase
import com.github.adriianh.core.domain.usecase.library.RemoveTrackFromPlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.RenamePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.ReorderPlaylistTracksUseCase
import com.github.adriianh.core.domain.usecase.library.SubscribeChannelUseCase
import com.github.adriianh.core.domain.usecase.library.ToggleLikeAlbumUseCase
import com.github.adriianh.core.domain.usecase.library.ToggleLikePlaylistUseCase
import com.github.adriianh.core.domain.usecase.search.GetEntityDetailsUseCase
import com.github.adriianh.core.domain.usecase.settings.GetSettingsUseCase
import com.github.adriianh.core.util.MeloDispatchers
import com.github.adriianh.melo.ui.library.mergeLikedTracks
import com.github.adriianh.melo.ui.sidebar.SIDEBAR_LIKED_MUSIC_ID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EntityDetailUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val entity: SearchResult? = null,
    val error: String? = null,
    val isSaved: Boolean = false,
    val isDownloaded: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadedTrackCount: Int = 0,
    val totalTrackCount: Int = 0,
    val currentDownloadingTrackTitle: String? = null,
    val downloadedTrackIds: Set<String> = emptySet(),
    val activeDownloadsMap: Map<String, Float> = emptyMap(),
    val downloadedArtistTracks: List<Track> = emptyList(),
    val isOffline: Boolean = false,
    val showLocalOnlyDeleteConfirm: Boolean = false,
)

@Suppress("LargeClass")
class EntityDetailViewModel(
    private val getEntityDetailsUseCase: GetEntityDetailsUseCase,
    private val toggleLikeAlbumUseCase: ToggleLikeAlbumUseCase,
    private val toggleLikePlaylistUseCase: ToggleLikePlaylistUseCase,
    private val subscribeChannelUseCase: SubscribeChannelUseCase? = null,
    private val getUserAlbumsUseCase: GetUserAlbumsUseCase? = null,
    private val getUserPlaylistsUseCase: GetUserPlaylistsUseCase? = null,
    private val getUserArtistsUseCase: GetUserArtistsUseCase? = null,
    private val downloadManager: DownloadManager,
    private val offlineRepository: OfflineRepository,
    private val getSettingsUseCase: GetSettingsUseCase,
    private val networkMonitor: NetworkMonitor? = null,
    private val entityCache: EntityCache? = null,
    private val libraryCache: LibraryCache? = null,
    private val getPlaylistTracksUseCase: GetPlaylistTracksUseCase? = null,
    private val removeTrackFromPlaylistUseCase: RemoveTrackFromPlaylistUseCase? = null,
    private val deletePlaylistUseCase: DeletePlaylistUseCase? = null,
    private val deleteSyncedPlaylistUseCase: DeleteSyncedPlaylistUseCase? = null,
    private val renamePlaylistUseCase: RenamePlaylistUseCase? = null,
    private val reorderPlaylistTracksUseCase: ReorderPlaylistTracksUseCase? = null,
    private val getFavoritesUseCase: GetFavoritesUseCase? = null,
    private val ioDispatcher: CoroutineDispatcher = MeloDispatchers.IO,
) : ViewModel() {
    private val _uiState = MutableStateFlow(EntityDetailUiState())
    val uiState: StateFlow<EntityDetailUiState> = _uiState.asStateFlow()

    private var localFavorites: List<Track> = emptyList()
    private var remoteLikedPlaylistSongs: List<Track> = emptyList()

    init {
        observeDownloads()
        observeNetworkAndSettings()
        observeLocalFavorites()
    }

    private fun observeLocalFavorites() {
        val observeFavorites = getFavoritesUseCase ?: return
        viewModelScope.launch(ioDispatcher) {
            observeFavorites().collectLatest { favorites ->
                localFavorites = favorites
                val currentPlaylist = _uiState.value.entity as? SearchResult.Playlist ?: return@collectLatest
                if (isLikedMusicPlaylistId(currentPlaylist.id)) {
                    val merged = mergeLikedTracks(localFavorites, remoteLikedPlaylistSongs).tracks
                    _uiState.update { state ->
                        val active = state.entity as? SearchResult.Playlist ?: return@update state
                        state.copy(
                            isLoading = false,
                            entity =
                                active.copy(
                                    songs = merged,
                                    trackCount = merged.size,
                                    artworkUrl = active.artworkUrl ?: merged.firstOrNull()?.artworkUrl,
                                ),
                            error = null,
                        )
                    }
                    val offlineTracks = offlineRepository.getOfflineTracks()
                    updateDownloadState(offlineTracks, downloadManager.activeDownloads.value)
                }
            }
        }
    }

    private fun isLikedMusicPlaylistId(id: String): Boolean = id == SIDEBAR_LIKED_MUSIC_ID || id == "VLLM"

    private fun hasLocalLikesFallback(initial: SearchResult): Boolean =
        initial is SearchResult.Playlist &&
            isLikedMusicPlaylistId(initial.id) &&
            localFavorites.isNotEmpty()

    private fun mergeIfLikedPlaylist(entity: SearchResult): SearchResult {
        if (entity !is SearchResult.Playlist || !isLikedMusicPlaylistId(entity.id)) return entity
        remoteLikedPlaylistSongs = entity.songs.orEmpty()
        val merged = mergeLikedTracks(localFavorites, remoteLikedPlaylistSongs).tracks
        return entity.copy(
            songs = merged,
            trackCount = merged.size,
            artworkUrl = entity.artworkUrl ?: merged.firstOrNull()?.artworkUrl,
        )
    }

    private fun observeDownloads() {
        viewModelScope.launch(ioDispatcher) {
            combine(
                offlineRepository.getOfflineTracksFlow(),
                downloadManager.activeDownloads,
                _uiState.map { it.entity }.distinctUntilChanged(),
            ) { offlineTracks, activeDownloads, _ ->
                updateDownloadState(offlineTracks, activeDownloads)
            }.collect { }
        }
    }

    private fun observeNetworkAndSettings() {
        viewModelScope.launch(ioDispatcher) {
            val isOnlineFlow = networkMonitor?.isOnline ?: MutableStateFlow(true)
            combine(
                getSettingsUseCase(),
                isOnlineFlow,
            ) { settings, isOnline ->
                settings.offlineMode || !isOnline
            }.collectLatest { isOffline ->
                _uiState.update { it.copy(isOffline = isOffline) }
            }
        }
    }

    private fun updateDownloadState(
        offlineTracks: List<OfflineTrack>,
        activeDownloads: Map<String, Float>,
    ) {
        val songs = getEntitySongs()
        if (songs.isEmpty()) {
            resetEmptyDownloadState()
            return
        }

        val completedOffline =
            offlineTracks.filter { it.downloadStatus == DownloadStatus.COMPLETED }
        val (completedKeys, completedSignatures) = buildCompletedTrackLookups(completedOffline)
        val completedTrackIds = mutableSetOf<String>()
        var completedCount = 0

        for (song in songs) {
            if (isSongCompleted(song, completedKeys, completedSignatures)) {
                completedTrackIds.add(song.id)
                completedTrackIds.add(cleanTrackId(song.id))
                song.sourceId?.let { completedTrackIds.add(cleanTrackId(it)) }
                completedCount++
            }
        }

        val isDownloading =
            songs.any {
                it.id in activeDownloads.keys || cleanTrackId(it.id) in activeDownloads.keys
            }
        val isDownloaded = completedCount == songs.size && songs.isNotEmpty()
        val currentDownloading =
            songs
                .firstOrNull {
                    it.id in activeDownloads.keys || cleanTrackId(it.id) in activeDownloads.keys
                }?.title
        val progress = computeOverallDownloadProgress(songs, completedTrackIds, activeDownloads)

        _uiState.update {
            it.copy(
                isDownloaded = isDownloaded,
                isDownloading = isDownloading,
                downloadProgress = progress,
                downloadedTrackCount = completedCount,
                totalTrackCount = songs.size,
                currentDownloadingTrackTitle = currentDownloading,
                downloadedTrackIds = completedTrackIds,
                activeDownloadsMap = activeDownloads,
            )
        }
    }

    private fun resetEmptyDownloadState() {
        _uiState.update {
            it.copy(
                isDownloaded = false,
                isDownloading = false,
                downloadProgress = 0f,
                downloadedTrackCount = 0,
                totalTrackCount = 0,
                currentDownloadingTrackTitle = null,
                downloadedTrackIds = emptySet(),
                activeDownloadsMap = emptyMap(),
            )
        }
    }

    private fun getEntitySongs(): List<Track> =
        when (val e = _uiState.value.entity) {
            is SearchResult.Album -> e.songs.orEmpty()
            is SearchResult.Playlist -> e.songs.orEmpty()
            is SearchResult.Artist -> {
                val sectionSongs =
                    e.sections.flatMap { (_, items) ->
                        items.filterIsInstance<SearchResult.Song>().map { it.track }
                    }
                (e.topSongs.orEmpty() + _uiState.value.downloadedArtistTracks + sectionSongs).distinctBy { it.id }
            }
            else -> emptyList()
        }

    fun loadAlbum(
        id: String,
        initialTitle: String = "",
        initialArtwork: String? = null,
        initialAuthor: String = "",
    ) {
        loadEntity(
            SearchResult.Album(
                id = id,
                title = initialTitle,
                author = initialAuthor,
                year = null,
                artworkUrl = initialArtwork,
            ),
        )
    }

    fun loadPlaylist(
        id: String,
        initialTitle: String = "",
        initialArtwork: String? = null,
        initialAuthor: String = "",
    ) {
        val isCustom =
            id.startsWith("local:") ||
                id.startsWith("custom:") ||
                (
                    id.toLongOrNull() != null &&
                        !id.startsWith("VL") &&
                        !id.startsWith("PL") &&
                        !id.startsWith(
                            "RD",
                        )
                )
        val localPlaylistId = id.removePrefix("local:").removePrefix("custom:").toLongOrNull()
        if (isCustom && localPlaylistId != null) {
            loadLocalPlaylist(localPlaylistId, id, initialTitle)
            return
        }

        loadEntity(
            SearchResult.Playlist(
                id = id,
                title = initialTitle,
                author = initialAuthor,
                trackCount = null,
                artworkUrl = initialArtwork,
            ),
        )
    }

    private var currentLoadJob: Job? = null
    private var lastLoadedInitial: SearchResult? = null

    fun refresh() {
        if (_uiState.value.isRefreshing) return
        val target = lastLoadedInitial ?: return
        loadEntity(initial = target, forceRefresh = true)
    }

    private fun loadLocalPlaylist(
        playlistId: Long,
        rawId: String,
        initialTitle: String,
    ) {
        currentLoadJob?.cancel()
        lastLoadedInitial = null
        _uiState.update {
            it.copy(
                isLoading = true,
                isRefreshing = false,
                entity =
                    SearchResult.Playlist(
                        id = rawId,
                        title = initialTitle,
                        author = "",
                        trackCount = 0,
                        artworkUrl = null,
                        songs = emptyList(),
                    ),
                error = null,
                isDownloaded = false,
                isDownloading = false,
                downloadProgress = 0f,
                downloadedTrackCount = 0,
                totalTrackCount = 0,
                currentDownloadingTrackTitle = null,
                downloadedTrackIds = emptySet(),
                activeDownloadsMap = emptyMap(),
                downloadedArtistTracks = emptyList(),
            )
        }
        currentLoadJob =
            viewModelScope.launch(ioDispatcher) {
                if (getPlaylistTracksUseCase != null) {
                    getPlaylistTracksUseCase(playlistId).collectLatest { tracks ->
                        _uiState.update { current ->
                            val currentPlaylist = current.entity as? SearchResult.Playlist
                            val title =
                                currentPlaylist?.title?.takeIf { t -> t.isNotBlank() }
                                    ?: initialTitle
                            val resolved =
                                SearchResult.Playlist(
                                    id = rawId,
                                    title = title,
                                    author = "",
                                    trackCount = tracks.size,
                                    artworkUrl = tracks.firstOrNull()?.artworkUrl,
                                    songs = tracks,
                                )
                            current.copy(
                                isLoading = false,
                                entity = resolved,
                                error = null,
                            )
                        }
                        val offlineTracks = offlineRepository.getOfflineTracks()
                        updateDownloadState(offlineTracks, downloadManager.activeDownloads.value)
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                }
            }
    }

    fun removeTrackFromLocalPlaylist(trackId: String) {
        val entity = _uiState.value.entity as? SearchResult.Playlist ?: return
        val localPlaylistId =
            entity.id
                .removePrefix("local:")
                .removePrefix("custom:")
                .toLongOrNull() ?: return
        val currentSongs = (entity.songs ?: emptyList()).filter { it.id != trackId }
        _uiState.update {
            it.copy(entity = entity.copy(songs = currentSongs, trackCount = currentSongs.size))
        }
        viewModelScope.launch {
            removeTrackFromPlaylistUseCase?.invoke(localPlaylistId, trackId)
        }
    }

    fun moveLocalPlaylistTrack(
        fromIndex: Int,
        toIndex: Int,
    ) {
        val entity = _uiState.value.entity as? SearchResult.Playlist ?: return
        val localPlaylistId =
            entity.id
                .removePrefix("local:")
                .removePrefix("custom:")
                .toLongOrNull() ?: return
        val currentSongs = (entity.songs ?: emptyList()).toMutableList()
        if (fromIndex !in currentSongs.indices || toIndex !in currentSongs.indices || fromIndex == toIndex) return
        val movedTrack = currentSongs.removeAt(fromIndex)
        currentSongs.add(toIndex, movedTrack)
        _uiState.update {
            it.copy(entity = entity.copy(songs = currentSongs))
        }
        viewModelScope.launch {
            reorderPlaylistTracksUseCase?.invoke(localPlaylistId, currentSongs.map { it.id })
        }
    }

    fun renameLocalPlaylist(newName: String) {
        val entity = _uiState.value.entity as? SearchResult.Playlist ?: return
        val localPlaylistId =
            entity.id
                .removePrefix("local:")
                .removePrefix("custom:")
                .toLongOrNull() ?: return
        if (newName.isBlank()) return
        viewModelScope.launch {
            renamePlaylistUseCase?.invoke(localPlaylistId, newName)
            _uiState.update {
                val current = it.entity as? SearchResult.Playlist ?: return@update it
                it.copy(entity = current.copy(title = newName))
            }
        }
    }

    fun deleteLocalPlaylist(onDeleted: () -> Unit) {
        val entity = _uiState.value.entity as? SearchResult.Playlist ?: return
        val localPlaylistId =
            entity.id
                .removePrefix("local:")
                .removePrefix("custom:")
                .toLongOrNull() ?: return
        viewModelScope.launch {
            val result =
                deleteSyncedPlaylistUseCase?.invoke(localPlaylistId)
                    ?: run {
                        deletePlaylistUseCase?.invoke(localPlaylistId)
                        DeleteLocalPlaylistResult.Deleted
                    }
            when (result) {
                DeleteLocalPlaylistResult.Deleted -> onDeleted()
                is DeleteLocalPlaylistResult.RemoteDeleteFailed ->
                    _uiState.update { it.copy(showLocalOnlyDeleteConfirm = true) }
            }
        }
    }

    fun dismissLocalOnlyDelete() {
        _uiState.update { it.copy(showLocalOnlyDeleteConfirm = false) }
    }

    fun confirmLocalOnlyDelete(onDeleted: () -> Unit) {
        val entity = _uiState.value.entity as? SearchResult.Playlist ?: return
        val localPlaylistId =
            entity.id
                .removePrefix("local:")
                .removePrefix("custom:")
                .toLongOrNull() ?: return
        _uiState.update { it.copy(showLocalOnlyDeleteConfirm = false) }
        viewModelScope.launch {
            if (deleteSyncedPlaylistUseCase != null) {
                deleteSyncedPlaylistUseCase.invoke(localPlaylistId, forceLocalOnly = true)
            } else {
                deletePlaylistUseCase?.invoke(localPlaylistId)
            }
            onDeleted()
        }
    }

    fun loadArtist(
        id: String,
        initialName: String = "",
        initialArtwork: String? = null,
    ) {
        loadEntity(
            SearchResult.Artist(
                id = id,
                name = initialName,
                artworkUrl = initialArtwork,
            ),
        )
    }

    private fun isEffectivelyOffline(): Boolean =
        _uiState.value.isOffline ||
            getSettingsUseCase().value.offlineMode ||
            networkMonitor?.isOnline?.value == false

    fun toggleSave() {
        if (isEffectivelyOffline()) return
        val entity = _uiState.value.entity ?: return
        val newSaved = !_uiState.value.isSaved
        _uiState.update { it.copy(isSaved = newSaved) }
        viewModelScope.launch {
            try {
                when (entity) {
                    is SearchResult.Album -> toggleLikeAlbumUseCase(entity.id, newSaved)
                    is SearchResult.Playlist -> {
                        val isCustom =
                            entity.id.startsWith("local:") ||
                                entity.id.startsWith("custom:") ||
                                (
                                    entity.id.toLongOrNull() != null &&
                                        !entity.id.startsWith(
                                            "VL",
                                        ) &&
                                        !entity.id.startsWith("PL") &&
                                        !entity.id.startsWith("RD")
                                )
                        if (!isCustom) {
                            toggleLikePlaylistUseCase(entity.id, newSaved)
                        }
                    }

                    is SearchResult.Artist -> subscribeChannelUseCase?.invoke(entity.id, newSaved)
                    else -> {}
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isSaved = !newSaved) }
            }
        }
    }

    fun toggleDownload() {
        val songs = getEntitySongs()
        if (songs.isEmpty()) return
        val currentlyDownloaded = _uiState.value.isDownloaded

        viewModelScope.launch {
            if (currentlyDownloaded) {
                for ((id) in songs) {
                    downloadManager.deleteDownload(id)
                }
            } else {
                downloadManager.downloadTracks(songs)
            }
        }
    }

    private fun checkSavedStatus(entity: SearchResult) {
        if (isEffectivelyOffline()) return
        viewModelScope.launch(ioDispatcher) {
            try {
                val isSaved =
                    when (entity) {
                        is SearchResult.Album -> {
                            getUserAlbumsUseCase?.invoke()?.getOrNull()?.any {
                                it.id == entity.id ||
                                    (
                                        it.title.equals(
                                            entity.title,
                                            ignoreCase = true,
                                        ) &&
                                            it.author.equals(entity.author, ignoreCase = true)
                                    )
                            } == true
                        }

                        is SearchResult.Playlist -> {
                            val cleanId = entity.id.removePrefix("VL")
                            getUserPlaylistsUseCase?.invoke()?.getOrNull()?.any {
                                it.id == entity.id || it.id.removePrefix("VL") == cleanId
                            } == true
                        }

                        is SearchResult.Artist -> {
                            getUserArtistsUseCase?.invoke()?.getOrNull()?.any {
                                it.id == entity.id || it.name.equals(entity.name, ignoreCase = true)
                            } == true
                        }

                        else -> false
                    }
                _uiState.update { it.copy(isSaved = isSaved) }
            } catch (_: Exception) {
            }
        }
    }

    private fun loadEntity(
        initial: SearchResult,
        forceRefresh: Boolean = false,
    ) {
        currentLoadJob?.cancel()
        lastLoadedInitial = initial
        if (!forceRefresh && initial is SearchResult.Playlist && isLikedMusicPlaylistId(initial.id)) {
            remoteLikedPlaylistSongs = emptyList()
        }
        val cached =
            if (forceRefresh) {
                null
            } else {
                entityCache?.getSync(initial.entityId)?.let(::mergeIfLikedPlaylist)
            }
        if (forceRefresh) {
            _uiState.update {
                it.copy(
                    isRefreshing = true,
                    error = null,
                )
            }
        } else if (cached != null) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isRefreshing = false,
                    entity = cached,
                    error = null,
                )
            }
        } else {
            val initialWithLocalLikes =
                if (hasLocalLikesFallback(initial)) {
                    mergeIfLikedPlaylist(initial)
                } else {
                    initial
                }
            _uiState.update {
                it.copy(
                    isLoading = initialWithLocalLikes === initial,
                    isRefreshing = false,
                    entity = initialWithLocalLikes,
                    error = null,
                    isSaved = false,
                    isDownloaded = false,
                    isDownloading = false,
                    downloadProgress = 0f,
                    downloadedTrackCount = 0,
                    totalTrackCount = 0,
                    currentDownloadingTrackTitle = null,
                    downloadedTrackIds = emptySet(),
                    activeDownloadsMap = emptyMap(),
                    downloadedArtistTracks = emptyList(),
                )
            }
        }
        if (!isEffectivelyOffline()) {
            checkSavedStatus(initial)
        }
        currentLoadJob =
            viewModelScope.launch(ioDispatcher) {
                try {
                    val loadedOffline = !forceRefresh && cached == null && loadEntityOffline(initial)
                    if (loadedOffline || cached != null) {
                        val offlineTracks = offlineRepository.getOfflineTracks()
                        val artistEntity =
                            (_uiState.value.entity as? SearchResult.Artist) ?: (cached as? SearchResult.Artist)
                        if (artistEntity != null) {
                            val initialArtistId = (initial as? SearchResult.Artist)?.id.orEmpty()
                            val matchingOfflineTracks =
                                findMatchingOfflineArtistTracks(artistEntity, offlineTracks, initialArtistId)
                            _uiState.update { current ->
                                current.copy(
                                    downloadedArtistTracks =
                                        matchingOfflineTracks.ifEmpty { current.downloadedArtistTracks },
                                )
                            }
                        }
                        updateDownloadState(offlineTracks, downloadManager.activeDownloads.value)
                    }

                    if (isEffectivelyOffline()) {
                        val refreshedOffline = if (forceRefresh) loadEntityOffline(initial) else loadedOffline
                        val hasLocalLikes = hasLocalLikesFallback(initial)
                        val hasFallbackContent = refreshedOffline || cached != null || hasLocalLikes
                        if (!hasFallbackContent && _uiState.value.entity == null) {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    error = "",
                                )
                            }
                        } else if (refreshedOffline || hasLocalLikes) {
                            val offlineTracks = offlineRepository.getOfflineTracks()
                            updateDownloadState(offlineTracks, downloadManager.activeDownloads.value)
                        }
                        return@launch
                    }

                    try {
                        val isOnlineAlbumId =
                            when (initial) {
                                is SearchResult.Album ->
                                    initial.id.startsWith("MPRE") ||
                                        initial.id.startsWith(
                                            "OLAK",
                                        ) ||
                                        initial.id.startsWith("VL") ||
                                        initial.id.startsWith("FE") ||
                                        initial.id.startsWith(
                                            "piped:",
                                        )

                                else -> false
                            }

                        if (loadedOffline && initial is SearchResult.Album && !isOnlineAlbumId) {
                            return@launch
                        }

                        val fullDetails = getEntityDetailsUseCase(initial)
                        val resolvedDetails = mergeIfLikedPlaylist(fullDetails)
                        val hasContent =
                            when (resolvedDetails) {
                                is SearchResult.Album -> !resolvedDetails.songs.isNullOrEmpty()
                                is SearchResult.Playlist -> !resolvedDetails.songs.isNullOrEmpty()
                                is SearchResult.Artist ->
                                    !resolvedDetails.topSongs.isNullOrEmpty() || resolvedDetails.sections.isNotEmpty()

                                else -> true
                            }

                        if (hasContent) {
                            entityCache?.save(fullDetails)
                            if (loadedOffline && fullDetails is SearchResult.Album && initial is SearchResult.Album) {
                                val initialAuthor =
                                    initial.author.takeIf { it.isNotBlank() && it != "Unknown" }
                                val fullAuthor =
                                    fullDetails.author.takeIf { it.isNotBlank() && it != "Unknown" }
                                if (initialAuthor != null &&
                                    fullAuthor != null &&
                                    !fullAuthor.contains(initialAuthor, ignoreCase = true) &&
                                    !initialAuthor.contains(fullAuthor, ignoreCase = true)
                                ) {
                                    return@launch
                                }
                            }

                            val initialArtistId = (initial as? SearchResult.Artist)?.id.orEmpty()
                            val matchingOfflineArtistTracks =
                                if (resolvedDetails is SearchResult.Artist) {
                                    findMatchingOfflineArtistTracks(
                                        artist = resolvedDetails,
                                        offlineTracks = offlineRepository.getOfflineTracks(),
                                        initialArtistId = initialArtistId,
                                    )
                                } else {
                                    emptyList()
                                }

                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    entity = resolvedDetails,
                                    downloadedArtistTracks =
                                        matchingOfflineArtistTracks.ifEmpty { it.downloadedArtistTracks },
                                    error = null,
                                )
                            }
                            val offlineTracks = offlineRepository.getOfflineTracks()
                            updateDownloadState(offlineTracks, downloadManager.activeDownloads.value)
                        } else if (!loadedOffline && cached == null && !forceRefresh) {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    error = "",
                                )
                            }
                        }
                    } catch (e: Exception) {
                        val keepExisting = loadedOffline || cached != null || forceRefresh
                        if (!keepExisting && !hasLocalLikesFallback(initial)) {
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    error = e.message ?: "",
                                )
                            }
                        }
                    }
                } finally {
                    _uiState.update { it.copy(isRefreshing = false) }
                }
            }
    }

    private suspend fun loadEntityOffline(initial: SearchResult): Boolean {
        val resolved =
            resolveOfflineEntity(initial, entityCache, offlineRepository, libraryCache)
                ?.let(::mergeIfLikedPlaylist)
        if (resolved != null) {
            val matchingArtistTracks =
                if (resolved is SearchResult.Artist) {
                    findMatchingOfflineArtistTracks(
                        artist = resolved,
                        offlineTracks = offlineRepository.getOfflineTracks(),
                        initialArtistId = resolved.id,
                    )
                } else {
                    emptyList()
                }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    entity = resolved,
                    downloadedArtistTracks = matchingArtistTracks.ifEmpty { it.downloadedArtistTracks },
                    error = null,
                )
            }
            return true
        }
        return false
    }
}
