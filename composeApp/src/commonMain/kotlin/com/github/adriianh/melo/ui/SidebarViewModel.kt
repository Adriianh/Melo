package com.github.adriianh.melo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.adriianh.core.domain.cache.LibraryCache
import com.github.adriianh.core.domain.model.AccountProfile
import com.github.adriianh.core.domain.model.LibraryCacheData
import com.github.adriianh.core.domain.model.MAX_PINNED_PLAYLISTS
import com.github.adriianh.core.domain.model.Playlist
import com.github.adriianh.core.domain.model.PlaylistIdentity
import com.github.adriianh.core.domain.model.SidebarPlaylistSort
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.core.domain.network.NetworkMonitor
import com.github.adriianh.core.domain.player.PlaybackManager
import com.github.adriianh.core.domain.repository.LibraryUpdateEvent
import com.github.adriianh.core.domain.usecase.library.AddFavoriteUseCase
import com.github.adriianh.core.domain.usecase.library.AddTrackToRemotePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.AddTracksToPlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.DeletePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.DeleteRemotePlaylistIdentityUseCase
import com.github.adriianh.core.domain.usecase.library.DeleteRemotePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.GetAccountProfileUseCase
import com.github.adriianh.core.domain.usecase.library.GetFavoritesUseCase
import com.github.adriianh.core.domain.usecase.library.GetLikedSongsUseCase
import com.github.adriianh.core.domain.usecase.library.GetPlaylistTracksUseCase
import com.github.adriianh.core.domain.usecase.library.GetPlaylistsUseCase
import com.github.adriianh.core.domain.usecase.library.GetRemotePlaylistIdentitiesUseCase
import com.github.adriianh.core.domain.usecase.library.GetUserPlaylistsUseCase
import com.github.adriianh.core.domain.usecase.library.ObserveLibraryUpdatesUseCase
import com.github.adriianh.core.domain.usecase.library.RemoveFavoriteUseCase
import com.github.adriianh.core.domain.usecase.library.RemoveTrackFromPlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.RemoveTrackFromRemotePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.ToggleLikeTrackUseCase
import com.github.adriianh.core.domain.usecase.library.UpdatePlaylistIdentityUseCase
import com.github.adriianh.core.domain.usecase.library.UpsertRemotePlaylistIdentityUseCase
import com.github.adriianh.core.domain.usecase.search.GetEntityDetailsUseCase
import com.github.adriianh.core.domain.usecase.settings.GetSettingsUseCase
import com.github.adriianh.core.domain.usecase.settings.UpdateSettingsUseCase
import com.github.adriianh.core.util.MeloDispatchers
import com.github.adriianh.melo.ui.sidebar.SIDEBAR_LIKED_MUSIC_ID
import com.github.adriianh.melo.ui.sidebar.SidebarPlaylistEntry
import com.github.adriianh.melo.util.deletePlaylistCoverFile
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

sealed interface SidebarDropResult {
    data class Added(
        val targetTitle: String,
        val undo: (() -> Unit)? = null,
    ) : SidebarDropResult

    data class AlreadyPresent(
        val targetTitle: String,
    ) : SidebarDropResult

    data class Failed(
        val targetTitle: String,
    ) : SidebarDropResult
}

data class SidebarUiState(
    val isLoggedIn: Boolean = false,
    val profile: AccountProfile? = null,
    val playlists: List<SearchResult.Playlist> = emptyList(),
    val localPlaylists: List<Playlist> = emptyList(),
    val remoteIdentities: Map<String, PlaylistIdentity> = emptyMap(),
    val hasLocalLikes: Boolean = false,
    val activePlaylistId: String? = null,
    val isPlaybackActive: Boolean = false,
    val sort: SidebarPlaylistSort = SidebarPlaylistSort.RECENT,
    val customOrderIds: List<String> = emptyList(),
    val filterQuery: String = "",
) {
    val allExistingPlaylistNames: List<String>
        get() = localPlaylists.map { it.name } + playlists.map { it.title }

    val totalUserPinnedCount: Int
        get() =
            localPlaylists.count { it.pinned } +
                remoteIdentities.values.count { it.pinned }
}

@Suppress("LongParameterList", "TooManyFunctions")
class SidebarViewModel(
    private val getSettingsUseCase: GetSettingsUseCase,
    private val updateSettingsUseCase: UpdateSettingsUseCase? = null,
    private val getAccountProfileUseCase: GetAccountProfileUseCase,
    private val getUserPlaylistsUseCase: GetUserPlaylistsUseCase,
    private val getPlaylistsUseCase: GetPlaylistsUseCase? = null,
    private val getRemotePlaylistIdentitiesUseCase: GetRemotePlaylistIdentitiesUseCase? = null,
    private val getFavoritesUseCase: GetFavoritesUseCase? = null,
    private val getLikedSongsUseCase: GetLikedSongsUseCase? = null,
    private val getPlaylistTracksUseCase: GetPlaylistTracksUseCase? = null,
    private val getEntityDetailsUseCase: GetEntityDetailsUseCase? = null,
    private val updatePlaylistIdentityUseCase: UpdatePlaylistIdentityUseCase? = null,
    private val upsertRemotePlaylistIdentityUseCase: UpsertRemotePlaylistIdentityUseCase? = null,
    private val deletePlaylistUseCase: DeletePlaylistUseCase? = null,
    private val deleteRemotePlaylistUseCase: DeleteRemotePlaylistUseCase? = null,
    private val deleteRemotePlaylistIdentityUseCase: DeleteRemotePlaylistIdentityUseCase? = null,
    private val addTracksToPlaylistUseCase: AddTracksToPlaylistUseCase? = null,
    private val removeTrackFromPlaylistUseCase: RemoveTrackFromPlaylistUseCase? = null,
    private val addFavoriteUseCase: AddFavoriteUseCase? = null,
    private val removeFavoriteUseCase: RemoveFavoriteUseCase? = null,
    private val toggleLikeTrackUseCase: ToggleLikeTrackUseCase? = null,
    private val addTrackToRemotePlaylistUseCase: AddTrackToRemotePlaylistUseCase? = null,
    private val removeTrackFromRemotePlaylistUseCase: RemoveTrackFromRemotePlaylistUseCase? = null,
    private val observeLibraryUpdatesUseCase: ObserveLibraryUpdatesUseCase? = null,
    private val playbackManager: PlaybackManager? = null,
    private val libraryCache: LibraryCache,
    networkMonitor: NetworkMonitor? = null,
    private val ioDispatcher: CoroutineDispatcher = MeloDispatchers.IO,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SidebarUiState())
    val uiState: StateFlow<SidebarUiState> = _uiState.asStateFlow()

    init {
        loadCachedLibrary()
        observeLocalAndPlaybackFlows()
        observeSessionAndNetwork(networkMonitor)
    }

    private fun loadCachedLibrary() {
        val cached = libraryCache.getSync()
        if (cached != null) {
            _uiState.update {
                it.copy(
                    profile = cached.profile ?: it.profile,
                    playlists = cached.playlists.ifEmpty { it.playlists },
                )
            }
        } else {
            viewModelScope.launch(ioDispatcher) {
                libraryCache.get()?.let { asyncCached ->
                    _uiState.update {
                        it.copy(
                            profile = asyncCached.profile ?: it.profile,
                            playlists = asyncCached.playlists.ifEmpty { it.playlists },
                        )
                    }
                }
            }
        }
    }

    private fun observeLocalAndPlaybackFlows() {
        getPlaylistsUseCase?.let { useCase ->
            viewModelScope.launch(ioDispatcher) {
                useCase().collectLatest { local ->
                    _uiState.update { it.copy(localPlaylists = local) }
                }
            }
        }
        getRemotePlaylistIdentitiesUseCase?.let { useCase ->
            viewModelScope.launch(ioDispatcher) {
                useCase().collectLatest { identities ->
                    _uiState.update { it.copy(remoteIdentities = identities) }
                }
            }
        }
        getFavoritesUseCase?.let { useCase ->
            viewModelScope.launch(ioDispatcher) {
                useCase().collectLatest { favorites ->
                    _uiState.update { it.copy(hasLocalLikes = favorites.isNotEmpty()) }
                }
            }
        }
        playbackManager?.let { manager ->
            viewModelScope.launch {
                manager.activePlaylistId.collectLatest { id ->
                    _uiState.update { it.copy(activePlaylistId = id) }
                }
            }
            viewModelScope.launch {
                manager.playbackState
                    .map { it.isPlaying }
                    .distinctUntilChanged()
                    .collectLatest { playing ->
                        _uiState.update { it.copy(isPlaybackActive = playing) }
                    }
            }
        }
        observeLibraryUpdatesUseCase?.let { observeUseCase ->
            viewModelScope.launch(ioDispatcher) {
                observeUseCase().collectLatest { event ->
                    when (event) {
                        is LibraryUpdateEvent.PlaylistSaved,
                        is LibraryUpdateEvent.PlaylistCreated,
                        is LibraryUpdateEvent.PlaylistRenamed,
                        is LibraryUpdateEvent.PlaylistDeleted,
                        -> refreshLibrary()

                        else -> Unit
                    }
                }
            }
        }
        viewModelScope.launch(ioDispatcher) {
            getSettingsUseCase()
                .map { it.sidebarPlaylistSort to it.sidebarCustomOrderIds }
                .distinctUntilChanged()
                .collectLatest { (sort, customOrder) ->
                    _uiState.update { it.copy(sort = sort, customOrderIds = customOrder) }
                }
        }
    }

    private fun observeSessionAndNetwork(networkMonitor: NetworkMonitor?) {
        networkMonitor?.let { monitor ->
            viewModelScope.launch(ioDispatcher) {
                monitor.isOnline.collectLatest { isOnline ->
                    if (isOnline && _uiState.value.isLoggedIn) {
                        refreshLibrary()
                    }
                }
            }
        }

        viewModelScope.launch(ioDispatcher) {
            val initialSettings = getSettingsUseCase.getSnapshot()
            val initialSession =
                initialSettings.sessionCookies?.takeIf { it.isNotBlank() } to initialSettings.accountPageId

            val initiallyLoggedIn = initialSession.first != null
            _uiState.update { it.copy(isLoggedIn = initiallyLoggedIn) }
            if (initiallyLoggedIn) {
                delay(1500.milliseconds)
                refreshLibrary()
            }

            getSettingsUseCase()
                .map { it.sessionCookies?.takeIf { cookies -> cookies.isNotBlank() } to it.accountPageId }
                .dropWhile { it == initialSession }
                .distinctUntilChanged()
                .collectLatest { (cookies, _) ->
                    val loggedIn = cookies != null
                    _uiState.update { it.copy(isLoggedIn = loggedIn) }
                    if (loggedIn) {
                        refreshLibrary()
                    }
                }
        }
    }

    fun setFilterQuery(query: String) {
        _uiState.update { it.copy(filterQuery = query) }
    }

    fun setSort(sort: SidebarPlaylistSort) {
        _uiState.update { it.copy(sort = sort) }
        viewModelScope.launch(ioDispatcher) {
            updateSettingsUseCase?.invoke { it.copy(sidebarPlaylistSort = sort) }
        }
    }

    fun reorderCustomPlaylists(orderedUnpinnedIds: List<String>) {
        _uiState.update {
            it.copy(
                sort = SidebarPlaylistSort.CUSTOM,
                customOrderIds = orderedUnpinnedIds,
            )
        }
        viewModelScope.launch(ioDispatcher) {
            updateSettingsUseCase?.invoke {
                it.copy(
                    sidebarPlaylistSort = SidebarPlaylistSort.CUSTOM,
                    sidebarCustomOrderIds = orderedUnpinnedIds,
                )
            }
        }
    }

    fun togglePin(entry: SidebarPlaylistEntry) {
        if (entry.isLikedMusic) return
        val currentPinnedCount = _uiState.value.totalUserPinnedCount
        val targetPinned = !entry.isPinned
        if (targetPinned && currentPinnedCount >= MAX_PINNED_PLAYLISTS) return

        viewModelScope.launch(ioDispatcher) {
            val nextPinOrder = if (targetPinned) currentPinnedCount + 1 else 0
            if (entry.isLocal && entry.localPlaylist != null) {
                val p = entry.localPlaylist
                updatePlaylistIdentityUseCase?.invoke(
                    id = p.id,
                    name = p.name,
                    identity = p.identity.copy(pinned = targetPinned, pinOrder = nextPinOrder),
                )
            } else {
                val existing = entry.remoteIdentity ?: PlaylistIdentity()
                upsertRemotePlaylistIdentityUseCase?.invoke(
                    playlistId = entry.id,
                    identity = existing.copy(pinned = targetPinned, pinOrder = nextPinOrder),
                )
            }
        }
    }

    fun unpinPlaylist(
        id: String,
        isLocal: Boolean,
        localId: Long?,
    ) {
        viewModelScope.launch(ioDispatcher) {
            if (isLocal && localId != null) {
                val local = _uiState.value.localPlaylists.firstOrNull { it.id == localId } ?: return@launch
                updatePlaylistIdentityUseCase?.invoke(
                    id = local.id,
                    name = local.name,
                    identity = local.identity.copy(pinned = false, pinOrder = 0),
                )
            } else {
                val existing = _uiState.value.remoteIdentities[id] ?: PlaylistIdentity()
                upsertRemotePlaylistIdentityUseCase?.invoke(
                    playlistId = id,
                    identity = existing.copy(pinned = false, pinOrder = 0),
                )
            }
        }
    }

    fun playPlaylist(entry: SidebarPlaylistEntry) {
        val manager = playbackManager ?: return
        viewModelScope.launch(ioDispatcher) {
            val tracks = resolveEntryTracks(entry)
            if (tracks.isEmpty()) return@launch
            manager.setQueue(tracks, startIndex = 0)
            manager.setActivePlaylistId(entry.id)
        }
    }

    fun addPlaylistToQueue(entry: SidebarPlaylistEntry) {
        val manager = playbackManager ?: return
        viewModelScope.launch(ioDispatcher) {
            val tracks = resolveEntryTracks(entry)
            tracks.forEach { manager.addToQueue(it) }
        }
    }

    fun deletePlaylist(entry: SidebarPlaylistEntry) {
        if (entry.isLikedMusic || !entry.isEditable) return
        viewModelScope.launch(ioDispatcher) {
            if (entry.isLocal && entry.localId != null) {
                deletePlaylistUseCase?.invoke(entry.localId)
                deletePlaylistCoverFile(entry.coverUri)
            } else {
                deleteRemotePlaylistUseCase?.invoke(entry.id)
                deleteRemotePlaylistIdentityUseCase?.invoke(entry.id)
                deletePlaylistCoverFile(entry.coverUri)
            }
        }
    }

    suspend fun dropTrackOnPlaylist(
        targetId: String,
        targetTitle: String,
        track: Track,
    ): SidebarDropResult =
        withContext(ioDispatcher) {
            when {
                targetId == SIDEBAR_LIKED_MUSIC_ID -> dropTrackOnLikedMusic(targetTitle, track)
                targetId.startsWith("local:") -> dropTrackOnLocalPlaylist(targetId, targetTitle, track)
                else -> dropTrackOnRemotePlaylist(targetId, targetTitle, track)
            }
        }

    private suspend fun dropTrackOnLikedMusic(
        targetTitle: String,
        track: Track,
    ): SidebarDropResult {
        val currentLikes = getFavoritesUseCase?.invoke()?.firstOrNull().orEmpty()
        if (currentLikes.any { it.id == track.id }) {
            return SidebarDropResult.AlreadyPresent(targetTitle)
        }
        val isLoggedIn = _uiState.value.isLoggedIn
        val sourceId = track.sourceId
        addFavoriteUseCase?.invoke(track)
        if (isLoggedIn && !sourceId.isNullOrBlank()) {
            toggleLikeTrackUseCase?.invoke(sourceId, true)
        }
        return SidebarDropResult.Added(
            targetTitle = targetTitle,
            undo = {
                viewModelScope.launch(ioDispatcher) {
                    removeFavoriteUseCase?.invoke(track.id)
                    if (isLoggedIn && !sourceId.isNullOrBlank()) {
                        toggleLikeTrackUseCase?.invoke(sourceId, false)
                    }
                }
            },
        )
    }

    private suspend fun dropTrackOnLocalPlaylist(
        targetId: String,
        targetTitle: String,
        track: Track,
    ): SidebarDropResult {
        val localId = targetId.removePrefix("local:").toLongOrNull()
        val addUseCase = addTracksToPlaylistUseCase
        val addedCount =
            if (localId != null && addUseCase != null) {
                runCatching { addUseCase(localId, listOf(track), skipDuplicates = true) }.getOrNull()
            } else {
                null
            }
        return when {
            addedCount == null || localId == null -> SidebarDropResult.Failed(targetTitle)
            addedCount == 0 -> SidebarDropResult.AlreadyPresent(targetTitle)
            else ->
                SidebarDropResult.Added(
                    targetTitle = targetTitle,
                    undo = {
                        viewModelScope.launch(ioDispatcher) {
                            removeTrackFromPlaylistUseCase?.invoke(localId, track.id)
                        }
                    },
                )
        }
    }

    private suspend fun dropTrackOnRemotePlaylist(
        targetId: String,
        targetTitle: String,
        track: Track,
    ): SidebarDropResult {
        val addRemote = addTrackToRemotePlaylistUseCase
        val videoId = track.sourceId ?: track.id.removePrefix("piped:")
        val result = addRemote?.invoke(targetId, videoId)
        return if (result == null || result.isFailure) {
            SidebarDropResult.Failed(targetTitle)
        } else {
            val setVideoId = result.getOrNull()
            SidebarDropResult.Added(
                targetTitle = targetTitle,
                undo =
                    if (!setVideoId.isNullOrBlank()) {
                        {
                            viewModelScope.launch(ioDispatcher) {
                                removeTrackFromRemotePlaylistUseCase?.invoke(targetId, videoId, setVideoId)
                            }
                        }
                    } else {
                        null
                    },
            )
        }
    }

    fun refreshLibrary() {
        if (!_uiState.value.isLoggedIn) return

        viewModelScope.launch(ioDispatcher) {
            val profileResult = getAccountProfileUseCase()
            val playlistsResult = getUserPlaylistsUseCase()

            val newProfile = profileResult.getOrNull() ?: _uiState.value.profile
            val newPlaylists = playlistsResult.getOrNull() ?: _uiState.value.playlists

            _uiState.update {
                it.copy(
                    profile = newProfile,
                    playlists = newPlaylists,
                )
            }

            if (playlistsResult.isSuccess || profileResult.isSuccess) {
                val currentCache = libraryCache.get() ?: LibraryCacheData()
                libraryCache.save(
                    currentCache.copy(
                        profile = newProfile ?: currentCache.profile,
                        playlists = if (playlistsResult.isSuccess) newPlaylists else currentCache.playlists,
                    ),
                )
            }
        }
    }

    private suspend fun resolveEntryTracks(entry: SidebarPlaylistEntry): List<Track> =
        when {
            entry.isLikedMusic -> {
                val remote =
                    if (_uiState.value.isLoggedIn) {
                        getLikedSongsUseCase?.invoke()?.getOrNull().orEmpty()
                    } else {
                        emptyList()
                    }
                val local = getFavoritesUseCase?.invoke()?.firstOrNull().orEmpty()
                (remote + local).distinctBy { it.id }
            }

            entry.isLocal && entry.localId != null ->
                runCatching { getPlaylistTracksUseCase?.invoke(entry.localId)?.firstOrNull().orEmpty() }
                    .getOrDefault(emptyList())

            else -> {
                val entity =
                    entry.remotePlaylist
                        ?: SearchResult.Playlist(
                            id = entry.id,
                            title = entry.title,
                            author = entry.author,
                            trackCount = null,
                            artworkUrl = entry.autoArtworks.firstOrNull(),
                        )
                val resolved = runCatching { getEntityDetailsUseCase?.invoke(entity) }.getOrNull()
                (resolved as? SearchResult.Playlist)?.songs.orEmpty()
            }
        }
}
