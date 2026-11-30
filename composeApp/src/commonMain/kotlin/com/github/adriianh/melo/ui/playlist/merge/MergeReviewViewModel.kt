package com.github.adriianh.melo.ui.playlist.merge

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.adriianh.core.domain.model.DownloadStatus
import com.github.adriianh.core.domain.model.MergeExecutionResult
import com.github.adriianh.core.domain.model.MergeFilters
import com.github.adriianh.core.domain.model.MergeOrder
import com.github.adriianh.core.domain.model.MergeSourcePlaylist
import com.github.adriianh.core.domain.model.MergeTrackEntry
import com.github.adriianh.core.domain.model.MergeUndoAction
import com.github.adriianh.core.domain.model.Playlist
import com.github.adriianh.core.domain.model.PlaylistDestination
import com.github.adriianh.core.domain.model.PlaylistTrackEntry
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.core.domain.repository.OfflineRepository
import com.github.adriianh.core.domain.repository.PlaylistRepository
import com.github.adriianh.core.domain.repository.SettingsRepository
import com.github.adriianh.core.domain.usecase.library.MergePlaylistsUseCase
import com.github.adriianh.core.domain.usecase.library.TrackDuplicateDetector
import com.github.adriianh.core.domain.usecase.search.GetEntityDetailsUseCase
import com.github.adriianh.core.util.MeloDispatchers
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

data class MergeReviewUiState(
    val isOpen: Boolean = false,
    val isLoadingSource: Boolean = false,
    val isSubmitting: Boolean = false,
    val sources: List<MergeSourcePlaylist> = emptyList(),
    val allEntries: List<MergeTrackEntry> = emptyList(),
    val orderedEntries: List<MergeTrackEntry> = emptyList(),
    val visibleEntries: List<MergeTrackEntry> = emptyList(),
    val excludedRowKeys: Set<String> = emptySet(),
    val baselineExcludedRowKeys: Set<String> = emptySet(),
    val removeDuplicates: Boolean = true,
    val order: MergeOrder = MergeOrder.SEQUENTIAL,
    val filters: MergeFilters = MergeFilters(),
    val mergedName: String = "",
    val hasCustomName: Boolean = false,
    val destination: PlaylistDestination = PlaylistDestination.LOCAL,
    val canCreateRemote: Boolean = false,
    val reviewBeforeMerging: Boolean = true,
    val lastExcludedCountAnnouncement: Int? = null,
    val errorMessage: String? = null,
) {
    val totalCount: Int get() = orderedEntries.size
    val excludedCount: Int get() = orderedEntries.count { it.rowKey in excludedRowKeys }
    val includedCount: Int get() = totalCount - excludedCount
    val totalIncludedDurationMs: Long
        get() = orderedEntries.filterNot { it.rowKey in excludedRowKeys }.sumOf { it.track.durationMs }
    val totalDuplicateCount: Int get() = orderedEntries.count { it.isDuplicate }
    val visibleDuplicateCount: Int
        get() = visibleEntries.count { it.isDuplicate && !it.isFirstOccurrence && it.rowKey !in excludedRowKeys }
    val visibleAllDuplicateCount: Int get() = visibleEntries.count { it.isDuplicate }
    val hasModifiedExclusions: Boolean get() = excludedRowKeys != baselineExcludedRowKeys
    val primaryEditableSource: MergeSourcePlaylist? get() = sources.firstOrNull { it.isEditable }

    val availableArtists: List<String>
        get() =
            orderedEntries
                .map { it.track.artist }
                .filter { it.isNotBlank() }
                .distinct()
                .sorted()

    val availableGenresOrTags: List<String>
        get() =
            orderedEntries
                .flatMap { it.track.genres + it.sourceTags }
                .filter { it.isNotBlank() }
                .distinct()
                .sorted()
}

@Suppress("TooManyFunctions")
class MergeReviewViewModel(
    private val mergeUseCase: MergePlaylistsUseCase,
    private val playlistRepository: PlaylistRepository,
    private val offlineRepository: OfflineRepository,
    private val getEntityDetailsUseCase: GetEntityDetailsUseCase? = null,
    private val settingsRepository: SettingsRepository? = null,
    private val ioDispatcher: CoroutineDispatcher = MeloDispatchers.IO,
    private val random: Random = Random.Default,
) : ViewModel() {
    private val _uiState = MutableStateFlow(MergeReviewUiState())
    val uiState: StateFlow<MergeReviewUiState> = _uiState.asStateFlow()

    private var downloadedIdsCache: Set<String> = emptySet()

    init {
        settingsRepository?.let { repo ->
            viewModelScope.launch(ioDispatcher) {
                repo.getSettingsFlow().collect { settings ->
                    _uiState.update { it.copy(reviewBeforeMerging = settings.reviewBeforeMerging) }
                }
            }
        }
    }

    fun openWithSources(
        initialSources: List<MergeSourcePlaylist>,
        canCreateRemote: Boolean,
    ) {
        viewModelScope.launch(ioDispatcher) {
            downloadedIdsCache = loadDownloadedTrackIds()
            val colored =
                initialSources.mapIndexed { idx, src ->
                    src.copy(colorIndex = idx)
                }
            applySources(
                sources = colored,
                openDialog = true,
                canCreateRemote = canCreateRemote,
                resetBaseline = true,
            )
        }
    }

    fun openWithPlaylistRefs(
        refs: List<SelectedPlaylistRef>,
        canCreateRemote: Boolean,
    ) {
        if (refs.isEmpty()) return
        viewModelScope.launch(ioDispatcher) {
            _uiState.update { it.copy(isOpen = true, isLoadingSource = true) }
            downloadedIdsCache = loadDownloadedTrackIds()
            val resolved =
                coroutineScope {
                    refs
                        .mapIndexed { idx, ref ->
                            async { resolveRefToSource(ref, idx) }
                        }.awaitAll()
                }
            applySources(
                sources = resolved,
                openDialog = true,
                canCreateRemote = canCreateRemote,
                resetBaseline = true,
            )
        }
    }

    private suspend fun resolveRefToSource(
        ref: SelectedPlaylistRef,
        colorIndex: Int,
    ): MergeSourcePlaylist {
        val entries =
            when {
                ref.isLocal && ref.localPlaylistId != null ->
                    playlistRepository.getPlaylistTrackEntries(ref.localPlaylistId).firstOrNull().orEmpty()

                ref.remoteAlbum != null -> {
                    val tracks =
                        ref.remoteAlbum.songs?.takeIf { it.isNotEmpty() }
                            ?: (getEntityDetailsUseCase?.invoke(ref.remoteAlbum) as? SearchResult.Album)
                                ?.songs
                                .orEmpty()
                    tracks.mapIndexed { idx, track ->
                        PlaylistTrackEntry(track = track, addedAt = (tracks.size - idx).toLong())
                    }
                }

                else -> {
                    val remotePl =
                        ref.remotePlaylist
                            ?: SearchResult.Playlist(
                                id = ref.id,
                                title = ref.name,
                                author = "",
                                trackCount = null,
                                artworkUrl = null,
                                isEditable = ref.isEditable,
                            )
                    val tracks =
                        remotePl.songs?.takeIf { it.isNotEmpty() }
                            ?: (getEntityDetailsUseCase?.invoke(remotePl) as? SearchResult.Playlist)
                                ?.songs
                                .orEmpty()
                    tracks.mapIndexed { idx, track ->
                        PlaylistTrackEntry(track = track, addedAt = (tracks.size - idx).toLong())
                    }
                }
            }
        return MergeSourcePlaylist(
            id = ref.id,
            name = ref.name,
            isLocal = ref.isLocal,
            localPlaylistId = ref.localPlaylistId,
            isEditable = ref.isEditable,
            colorIndex = colorIndex,
            tags = ref.tags,
            entries = entries,
        )
    }

    fun close() {
        _uiState.update {
            it.copy(
                isOpen = false,
                isSubmitting = false,
                errorMessage = null,
                lastExcludedCountAnnouncement = null,
            )
        }
    }

    fun addLocalPlaylist(playlist: Playlist) {
        if (_uiState.value.sources.any { it.id == "local:${playlist.id}" }) return
        viewModelScope.launch(ioDispatcher) {
            _uiState.update { it.copy(isLoadingSource = true) }
            val entries = playlistRepository.getPlaylistTrackEntries(playlist.id).firstOrNull().orEmpty()
            val nextColor = nextAvailableColorIndex(_uiState.value.sources)
            val source =
                MergeSourcePlaylist(
                    id = "local:${playlist.id}",
                    name = playlist.name,
                    isLocal = true,
                    localPlaylistId = playlist.id,
                    isEditable = true,
                    colorIndex = nextColor,
                    tags = playlist.tags,
                    entries = entries,
                )
            applySources(
                sources = _uiState.value.sources + source,
                openDialog = true,
                canCreateRemote = _uiState.value.canCreateRemote,
                resetBaseline = true,
            )
        }
    }

    fun addRemotePlaylist(playlist: SearchResult.Playlist) {
        if (_uiState.value.sources.any { it.id == playlist.id }) return
        viewModelScope.launch(ioDispatcher) {
            _uiState.update { it.copy(isLoadingSource = true) }
            val tracks =
                playlist.songs?.takeIf { it.isNotEmpty() }
                    ?: (getEntityDetailsUseCase?.invoke(playlist) as? SearchResult.Playlist)?.songs.orEmpty()
            val entries =
                tracks.mapIndexed { idx, track ->
                    PlaylistTrackEntry(track = track, addedAt = (tracks.size - idx).toLong())
                }
            val nextColor = nextAvailableColorIndex(_uiState.value.sources)
            val source =
                MergeSourcePlaylist(
                    id = playlist.id,
                    name = playlist.title,
                    isLocal = false,
                    localPlaylistId = null,
                    isEditable = playlist.isEditable && playlist.id != "LM",
                    colorIndex = nextColor,
                    entries = entries,
                )
            applySources(
                sources = _uiState.value.sources + source,
                openDialog = true,
                canCreateRemote = _uiState.value.canCreateRemote,
                resetBaseline = true,
            )
        }
    }

    fun removeSource(sourceId: String) {
        val remaining = _uiState.value.sources.filterNot { it.id == sourceId }
        if (remaining.isEmpty()) return
        val cleanedFilters =
            _uiState.value.filters.copy(
                sourceIds = _uiState.value.filters.sourceIds - sourceId,
            )
        _uiState.update { it.copy(filters = cleanedFilters) }
        applySources(
            sources = remaining,
            openDialog = true,
            canCreateRemote = _uiState.value.canCreateRemote,
            resetBaseline = true,
        )
    }

    fun toggleInclude(rowKey: String) {
        _uiState.update { state ->
            val updated =
                if (rowKey in state.excludedRowKeys) {
                    state.excludedRowKeys - rowKey
                } else {
                    state.excludedRowKeys + rowKey
                }
            state.copy(excludedRowKeys = updated, lastExcludedCountAnnouncement = null)
        }
    }

    fun setRemoveDuplicates(enabled: Boolean) {
        _uiState.update { state ->
            val nonFirstDupKeys =
                state.orderedEntries
                    .filter { it.isDuplicate && !it.isFirstOccurrence }
                    .map { it.rowKey }
                    .toSet()
            val updatedExcluded =
                if (enabled) {
                    state.excludedRowKeys + nonFirstDupKeys
                } else {
                    state.excludedRowKeys - nonFirstDupKeys
                }
            state.copy(
                removeDuplicates = enabled,
                excludedRowKeys = updatedExcluded,
            )
        }
    }

    fun setOrder(order: MergeOrder) {
        _uiState.update { state ->
            val reordered = mergeUseCase.applyOrder(state.allEntries, order, random)
            val visible = mergeUseCase.filterEntries(reordered, state.filters)
            state.copy(
                order = order,
                orderedEntries = reordered,
                visibleEntries = visible,
            )
        }
    }

    fun updateFilters(transform: (MergeFilters) -> MergeFilters) {
        _uiState.update { state ->
            val nextFilters = transform(state.filters)
            val visible = mergeUseCase.filterEntries(state.orderedEntries, nextFilters)
            state.copy(filters = nextFilters, visibleEntries = visible)
        }
    }

    fun selectAllVisible() {
        _uiState.update { state ->
            val visibleKeys = state.visibleEntries.map { it.rowKey }.toSet()
            state.copy(
                excludedRowKeys = state.excludedRowKeys - visibleKeys,
                lastExcludedCountAnnouncement = null,
            )
        }
    }

    fun invertVisibleSelection() {
        _uiState.update { state ->
            val nextExcluded = state.excludedRowKeys.toMutableSet()
            for ((rowKey) in state.visibleEntries) {
                if (rowKey in nextExcluded) {
                    nextExcluded.remove(rowKey)
                } else {
                    nextExcluded.add(rowKey)
                }
            }
            state.copy(
                excludedRowKeys = nextExcluded,
                lastExcludedCountAnnouncement = null,
            )
        }
    }

    fun excludeVisibleDuplicates() {
        _uiState.update { state ->
            val toExclude =
                state.visibleEntries
                    .filter { it.isDuplicate && !it.isFirstOccurrence && it.rowKey !in state.excludedRowKeys }
                    .map { it.rowKey }
                    .toSet()
            if (toExclude.isEmpty()) return@update state
            state.copy(
                excludedRowKeys = state.excludedRowKeys + toExclude,
                lastExcludedCountAnnouncement = toExclude.size,
            )
        }
    }

    fun setMergedName(name: String) {
        _uiState.update { it.copy(mergedName = name, hasCustomName = true) }
    }

    fun setDestination(destination: PlaylistDestination) {
        _uiState.update { it.copy(destination = destination) }
    }

    fun setReviewBeforeMerging(enabled: Boolean) {
        _uiState.update { it.copy(reviewBeforeMerging = enabled) }
        settingsRepository?.let { repo ->
            viewModelScope.launch(ioDispatcher) {
                repo.updateSettings(repo.getSettings().copy(reviewBeforeMerging = enabled))
            }
        }
    }

    fun createMergedPlaylist(onSuccess: (MergeExecutionResult, String) -> Unit) {
        val state = _uiState.value
        val tracks = includedTracks(state)
        val finalName = state.mergedName.trim().ifEmpty { mergeUseCase.suggestMergedName(state.sources) }
        if (tracks.isEmpty() || finalName.isBlank() || state.isSubmitting) return

        viewModelScope.launch(ioDispatcher) {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            val result =
                mergeUseCase.createMergedPlaylist(
                    name = finalName,
                    tracks = tracks,
                    destination = state.destination,
                )
            result
                .onSuccess { execution ->
                    _uiState.update { it.copy(isSubmitting = false, isOpen = false) }
                    onSuccess(execution, finalName)
                }.onFailure { err ->
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = err.message ?: "Error") }
                }
        }
    }

    fun appendToPrimarySource(onSuccess: (MergeExecutionResult, String) -> Unit) {
        val state = _uiState.value
        val target = state.primaryEditableSource ?: return
        val tracks = includedTracks(state)
        if (tracks.isEmpty() || state.isSubmitting) return

        viewModelScope.launch(ioDispatcher) {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            val result = mergeUseCase.appendToSourcePlaylist(target, tracks)
            result
                .onSuccess { execution ->
                    _uiState.update { it.copy(isSubmitting = false, isOpen = false) }
                    onSuccess(execution, target.name)
                }.onFailure { err ->
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = err.message ?: "Error") }
                }
        }
    }

    fun undoMerge(action: MergeUndoAction) {
        viewModelScope.launch(ioDispatcher) {
            mergeUseCase.undo(action)
        }
    }

    private fun applySources(
        sources: List<MergeSourcePlaylist>,
        openDialog: Boolean,
        canCreateRemote: Boolean,
        resetBaseline: Boolean,
    ) {
        _uiState.update { state ->
            val allEntries = mergeUseCase.buildEntries(sources, downloadedIdsCache)
            val ordered = mergeUseCase.applyOrder(allEntries, state.order, random)
            val visible = mergeUseCase.filterEntries(ordered, state.filters)
            val defaultExcluded =
                if (state.removeDuplicates) {
                    ordered
                        .filter { it.isDuplicate && !it.isFirstOccurrence }
                        .map { it.rowKey }
                        .toSet()
                } else {
                    emptySet()
                }
            val suggestedName =
                if (state.hasCustomName && state.mergedName.isNotBlank()) {
                    state.mergedName
                } else {
                    mergeUseCase.suggestMergedName(sources)
                }
            state.copy(
                isOpen = openDialog,
                isLoadingSource = false,
                sources = sources,
                allEntries = allEntries,
                orderedEntries = ordered,
                visibleEntries = visible,
                excludedRowKeys = defaultExcluded,
                baselineExcludedRowKeys = if (resetBaseline) defaultExcluded else state.baselineExcludedRowKeys,
                mergedName = suggestedName,
                canCreateRemote = canCreateRemote,
                destination =
                    if (!canCreateRemote && state.destination == PlaylistDestination.YOUTUBE_MUSIC) {
                        PlaylistDestination.LOCAL
                    } else {
                        state.destination
                    },
            )
        }
    }

    private suspend fun loadDownloadedTrackIds(): Set<String> =
        runCatching { offlineRepository.getOfflineTracks() }
            .getOrDefault(emptyList())
            .filter { it.downloadStatus == DownloadStatus.COMPLETED }
            .flatMap { offline ->
                listOfNotNull(
                    offline.track.id,
                    TrackDuplicateDetector.cleanTrackId(offline.track.id),
                    offline.track.sourceId?.let(TrackDuplicateDetector::cleanTrackId),
                )
            }.toSet()

    private fun includedTracks(state: MergeReviewUiState) =
        state.orderedEntries
            .filterNot { it.rowKey in state.excludedRowKeys }
            .map { it.track }

    private fun nextAvailableColorIndex(sources: List<MergeSourcePlaylist>): Int {
        val used = sources.map { it.colorIndex }.toSet()
        return (0..16).firstOrNull { it !in used } ?: sources.size
    }
}
