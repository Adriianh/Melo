package com.github.adriianh.melo.ui.playlist.suggestions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.adriianh.core.domain.model.Suggestion
import com.github.adriianh.core.domain.model.SuggestionSeed
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.repository.SettingsRepository
import com.github.adriianh.core.domain.repository.SuggestionProvider
import com.github.adriianh.core.domain.usecase.library.AddTrackToPlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.AddTrackToRemotePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.RemoveTrackFromPlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.RemoveTrackFromRemotePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.TrackDuplicateDetector
import com.github.adriianh.core.util.MeloDispatchers
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AddedSuggestionUndo(
    val track: Track,
    val remoteVideoId: String? = null,
    val remoteSetVideoId: String? = null,
)

data class PlaylistSuggestionsUiState(
    val playlistId: String = "",
    val isLoading: Boolean = false,
    val selectedSeed: SuggestionSeed = SuggestionSeed.LOCAL,
    val suggestions: List<Suggestion> = emptyList(),
    val addedUndoTrackIds: Set<String> = emptySet(),
    val isSidePanelOpen: Boolean = false,
    val isCompactExpanded: Boolean = true,
    val lastAddedTitle: String? = null,
)

@Suppress("TooManyFunctions")
class PlaylistSuggestionsViewModel(
    private val suggestionProvider: SuggestionProvider,
    private val addTrackToPlaylistUseCase: AddTrackToPlaylistUseCase,
    private val removeTrackFromPlaylistUseCase: RemoveTrackFromPlaylistUseCase,
    private val addTrackToRemotePlaylistUseCase: AddTrackToRemotePlaylistUseCase? = null,
    private val removeTrackFromRemotePlaylistUseCase: RemoveTrackFromRemotePlaylistUseCase? = null,
    private val settingsRepository: SettingsRepository? = null,
    private val ioDispatcher: CoroutineDispatcher = MeloDispatchers.IO,
) : ViewModel() {
    private val _uiState = MutableStateFlow(PlaylistSuggestionsUiState())
    val uiState: StateFlow<PlaylistSuggestionsUiState> = _uiState.asStateFlow()

    private val undoEntries = HashMap<String, AddedSuggestionUndo>()
    private val undoTimers = HashMap<String, Job>()
    private var loadJob: Job? = null
    private var currentTags: List<String> = emptyList()
    private var currentTracks: List<Track> = emptyList()
    private var isLocalPlaylist: Boolean = true
    private var localPlaylistId: Long? = null

    init {
        settingsRepository?.let { repo ->
            viewModelScope.launch(ioDispatcher) {
                repo.getSettingsFlow().collect { settings ->
                    _uiState.update { it.copy(isSidePanelOpen = settings.playlistSuggestionsPanelOpen) }
                }
            }
        }
    }

    fun bindPlaylist(
        playlistId: String,
        isLocal: Boolean,
        tags: List<String>,
        tracks: List<Track>,
    ) {
        val changedPlaylist = _uiState.value.playlistId != playlistId
        val trackCountChanged = currentTracks.size != tracks.size
        currentTags = tags
        currentTracks = tracks
        isLocalPlaylist = isLocal
        localPlaylistId = playlistId.removePrefix("local:").removePrefix("custom:").toLongOrNull()

        if (changedPlaylist) {
            clearUndoState()
            val defaultSeed =
                when {
                    tracks.isNotEmpty() -> SuggestionSeed.LOCAL
                    tags.isNotEmpty() -> SuggestionSeed.TAGS
                    else -> SuggestionSeed.LIKES
                }
            _uiState.update {
                it.copy(
                    playlistId = playlistId,
                    selectedSeed = defaultSeed,
                    suggestions = emptyList(),
                    addedUndoTrackIds = emptySet(),
                    lastAddedTitle = null,
                )
            }
            loadSuggestions(seed = defaultSeed, refresh = false)
        } else if (trackCountChanged) {
            suggestionProvider.invalidate(playlistId)
        }
    }

    fun selectSeed(seed: SuggestionSeed) {
        if (_uiState.value.selectedSeed == seed && _uiState.value.suggestions.isNotEmpty()) return
        _uiState.update { it.copy(selectedSeed = seed) }
        loadSuggestions(seed = seed, refresh = false)
    }

    fun refresh() {
        loadSuggestions(seed = _uiState.value.selectedSeed, refresh = true)
    }

    fun toggleSidePanel() {
        val next = !_uiState.value.isSidePanelOpen
        _uiState.update { it.copy(isSidePanelOpen = next) }
        settingsRepository?.let { repo ->
            viewModelScope.launch(ioDispatcher) {
                repo.updateSettings(repo.getSettings().copy(playlistSuggestionsPanelOpen = next))
            }
        }
    }

    fun closeSidePanel() {
        if (!_uiState.value.isSidePanelOpen) return
        _uiState.update { it.copy(isSidePanelOpen = false) }
        settingsRepository?.let { repo ->
            viewModelScope.launch(ioDispatcher) {
                repo.updateSettings(repo.getSettings().copy(playlistSuggestionsPanelOpen = false))
            }
        }
    }

    fun toggleCompactSection() {
        _uiState.update { it.copy(isCompactExpanded = !it.isCompactExpanded) }
    }

    fun addSuggestion(suggestion: Suggestion) {
        val playlistId = _uiState.value.playlistId.ifBlank { return }
        val track = suggestion.track

        _uiState.update {
            it.copy(
                addedUndoTrackIds = it.addedUndoTrackIds + track.id,
                lastAddedTitle = track.title,
            )
        }

        viewModelScope.launch(ioDispatcher) {
            val undoEntry = persistAddedTrack(playlistId, track)
            if (undoEntry == null) {
                _uiState.update { it.copy(addedUndoTrackIds = it.addedUndoTrackIds - track.id) }
                return@launch
            }
            undoEntries[track.id] = undoEntry
            suggestionProvider.invalidate(playlistId)
            scheduleReplacementAfterUndo(playlistId, track.id)
        }
    }

    fun undoAdd(suggestion: Suggestion) {
        val playlistId = _uiState.value.playlistId.ifBlank { return }
        val trackId = suggestion.track.id
        undoTimers.remove(trackId)?.cancel()
        val entry = undoEntries.remove(trackId)

        _uiState.update {
            it.copy(
                addedUndoTrackIds = it.addedUndoTrackIds - trackId,
                lastAddedTitle = null,
            )
        }

        if (entry != null) {
            viewModelScope.launch(ioDispatcher) {
                revertAddedTrack(playlistId, entry)
                suggestionProvider.invalidate(playlistId)
            }
        }
    }

    fun dismissSuggestion(suggestion: Suggestion) {
        val playlistId = _uiState.value.playlistId.ifBlank { return }
        val trackId = suggestion.track.id
        _uiState.update { state ->
            state.copy(suggestions = state.suggestions.filterNot { it.track.id == trackId })
        }
        viewModelScope.launch(ioDispatcher) {
            suggestionProvider.dismiss(playlistId, trackId)
            topUpBatch(playlistId)
        }
    }

    private fun loadSuggestions(
        seed: SuggestionSeed,
        refresh: Boolean,
    ) {
        val playlistId = _uiState.value.playlistId.ifBlank { return }
        loadJob?.cancel()
        loadJob =
            viewModelScope.launch(ioDispatcher) {
                _uiState.update { it.copy(isLoading = true) }
                val items =
                    runCatching {
                        suggestionProvider.suggest(
                            playlistId = playlistId,
                            seed = seed,
                            limit = SUGGESTION_BATCH_SIZE,
                            refresh = refresh,
                            playlistTags = currentTags,
                            seedTracks = currentTracks,
                        )
                    }.getOrDefault(emptyList())
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        suggestions = items,
                    )
                }
            }
    }

    private suspend fun persistAddedTrack(
        playlistId: String,
        track: Track,
    ): AddedSuggestionUndo? =
        if (isLocalPlaylist) {
            localPlaylistId?.let { localId ->
                runCatching {
                    addTrackToPlaylistUseCase(localId, track)
                    AddedSuggestionUndo(track = track)
                }.getOrNull()
            }
        } else {
            val remoteAdd = addTrackToRemotePlaylistUseCase
            val videoId = TrackDuplicateDetector.canonicalTrackId(track).takeIf { it.isNotBlank() }
            if (remoteAdd != null && videoId != null) {
                remoteAdd(playlistId, videoId)
                    .map { setVideoId ->
                        AddedSuggestionUndo(
                            track = track,
                            remoteVideoId = videoId,
                            remoteSetVideoId = setVideoId,
                        )
                    }.getOrNull()
            } else {
                null
            }
        }

    private suspend fun revertAddedTrack(
        playlistId: String,
        entry: AddedSuggestionUndo,
    ) {
        if (isLocalPlaylist) {
            localPlaylistId?.let { localId ->
                runCatching { removeTrackFromPlaylistUseCase(localId, entry.track.id) }
            }
        } else {
            val remoteRemove = removeTrackFromRemotePlaylistUseCase
            val videoId = entry.remoteVideoId
            val setVideoId = entry.remoteSetVideoId
            if (remoteRemove != null && videoId != null && setVideoId != null) {
                runCatching { remoteRemove(playlistId, videoId, setVideoId) }
            }
        }
    }

    private fun scheduleReplacementAfterUndo(
        playlistId: String,
        trackId: String,
    ) {
        undoTimers.remove(trackId)?.cancel()
        undoTimers[trackId] =
            viewModelScope.launch(ioDispatcher) {
                delay(UNDO_GRACE_MS)
                undoEntries.remove(trackId)
                _uiState.update { state ->
                    state.copy(
                        addedUndoTrackIds = state.addedUndoTrackIds - trackId,
                        suggestions = state.suggestions.filterNot { it.track.id == trackId },
                    )
                }
                topUpBatch(playlistId)
            }
    }

    private suspend fun topUpBatch(playlistId: String) {
        val state = _uiState.value
        if (state.playlistId != playlistId || state.suggestions.size >= SUGGESTION_BATCH_SIZE) return
        val fresh =
            runCatching {
                suggestionProvider.suggest(
                    playlistId = playlistId,
                    seed = state.selectedSeed,
                    limit = SUGGESTION_BATCH_SIZE,
                    refresh = false,
                    playlistTags = currentTags,
                    seedTracks = currentTracks,
                )
            }.getOrDefault(emptyList())
        _uiState.update { current ->
            val existingIds = current.suggestions.map { it.track.id }.toSet()
            val additions = fresh.filterNot { it.track.id in existingIds }
            val merged = (current.suggestions + additions).take(SUGGESTION_BATCH_SIZE)
            current.copy(suggestions = merged)
        }
    }

    private fun clearUndoState() {
        undoTimers.values.forEach { it.cancel() }
        undoTimers.clear()
        undoEntries.clear()
    }

    private companion object {
        const val SUGGESTION_BATCH_SIZE = 9
        const val UNDO_GRACE_MS = 4_500L
    }
}
