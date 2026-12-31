@file:Suppress("ktlint:standard:backing-property-naming")

package com.github.adriianh.melo.ui.player

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.TrackLyrics
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.core.domain.network.NetworkMonitor
import com.github.adriianh.core.domain.player.AudioOutputDevice
import com.github.adriianh.core.domain.player.PlaybackManager
import com.github.adriianh.core.domain.provider.MusicProvider
import com.github.adriianh.core.domain.repository.LibraryUpdateEvent
import com.github.adriianh.core.domain.usecase.library.AddFavoriteUseCase
import com.github.adriianh.core.domain.usecase.library.GetFavoritesUseCase
import com.github.adriianh.core.domain.usecase.library.GetLikedSongsUseCase
import com.github.adriianh.core.domain.usecase.library.ObserveLibraryUpdatesUseCase
import com.github.adriianh.core.domain.usecase.library.RemoveFavoriteUseCase
import com.github.adriianh.core.domain.usecase.library.ToggleLikeTrackUseCase
import com.github.adriianh.core.domain.usecase.lyrics.GetTrackLyricsUseCase
import com.github.adriianh.core.domain.usecase.lyrics.TranslateLyricsUseCase
import com.github.adriianh.core.domain.usecase.playback.RecordPlayUseCase
import com.github.adriianh.core.domain.usecase.settings.GetSettingsUseCase
import com.github.adriianh.core.domain.usecase.settings.UpdateSettingsUseCase
import com.github.adriianh.core.util.LrcParser
import com.github.adriianh.core.util.MeloDispatchers
import com.github.adriianh.melo.ui.library.canonicalLikeKey
import com.github.adriianh.melo.ui.library.canonicalLikeKeyFromId
import com.github.adriianh.melo.ui.library.extractRemoteVideoId
import com.github.adriianh.melo.util.AccentColorExtractor
import com.github.adriianh.melo.util.AccentPalette
import com.github.adriianh.melo.util.PlayerProgressState
import com.github.adriianh.melo.util.PlayerUiState
import com.github.adriianh.melo.util.formatTime
import io.ktor.client.HttpClient
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Suppress("LongParameterList")
@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModel(
    private val manager: PlaybackManager,
    private val httpClient: HttpClient,
    private val toggleLikeTrackUseCase: ToggleLikeTrackUseCase,
    private val recordPlayUseCase: RecordPlayUseCase,
    private val musicProvider: MusicProvider,
    private val getTrackLyricsUseCase: GetTrackLyricsUseCase,
    private val translateLyricsUseCase: TranslateLyricsUseCase,
    private val getLikedSongsUseCase: GetLikedSongsUseCase? = null,
    observeLibraryUpdatesUseCase: ObserveLibraryUpdatesUseCase? = null,
    private val updateSettingsUseCase: UpdateSettingsUseCase? = null,
    private val getSettingsUseCase: GetSettingsUseCase? = null,
    getFavoritesUseCase: GetFavoritesUseCase? = null,
    private val addFavoriteUseCase: AddFavoriteUseCase? = null,
    private val removeFavoriteUseCase: RemoveFavoriteUseCase? = null,
    private val networkMonitor: NetworkMonitor? = null,
) : ViewModel() {
    val playbackState = manager.playbackState

    private val initialSettings = getSettingsUseCase?.getInitial()
    private val initialAccent = initialSettings?.lastAccentColor?.let { Color(it.toULong()) }
    private val _accentPalette =
        MutableStateFlow(
            initialAccent?.let {
                AccentPalette(
                    dominant = it,
                    onDominant = Color.White,
                    rawDominant = it,
                )
            }
                ?: AccentColorExtractor.fallback,
        )
    val accentPalette: StateFlow<AccentPalette> = _accentPalette.asStateFlow()

    private val _isFavorite = MutableStateFlow(false)
    private val localLikedKeys = MutableStateFlow<Set<String>>(emptySet())
    private val remoteLikedKeys = MutableStateFlow<Set<String>>(emptySet())
    private var hasFetchedLikedSongs = false

    private val _artistDetails = MutableStateFlow<SearchResult.Artist?>(null)
    val artistDetails: StateFlow<SearchResult.Artist?> = _artistDetails.asStateFlow()

    private val _trackLyrics = MutableStateFlow<TrackLyrics?>(null)
    private val _isLyricsLoading = MutableStateFlow(false)
    private val _showTranslation = MutableStateFlow(initialSettings?.lyricsAutoTranslate ?: false)
    private val _isTranslating = MutableStateFlow(false)
    private val targetLanguage = MutableStateFlow(initialSettings?.lyricsDefaultTargetLanguage ?: "es")

    val progressState: StateFlow<PlayerProgressState> =
        combine(manager.playbackState, manager.queueState) { playback, queue ->
            val track = queue.currentTrack ?: playback.currentTrack
            val durationMs =
                if (playback.durationMs > 0) playback.durationMs else (track?.durationMs ?: 0L)
            val fraction =
                if (durationMs > 0) {
                    (playback.progressMs.toFloat() / durationMs).coerceIn(0f, 1f)
                } else {
                    0f
                }
            PlayerProgressState(
                progressFraction = fraction,
                progressMs = playback.progressMs,
                durationMs = durationMs,
                elapsedLabel = formatTime(playback.progressMs),
                remainingLabel = formatTime((durationMs - playback.progressMs).coerceAtLeast(0L)),
            )
        }.distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlayerProgressState())

    private val stablePlaybackState =
        manager.playbackState
            .map { it.copy(progressMs = 0L) }
            .distinctUntilChanged()

    val activeLyricIndex: StateFlow<Int> =
        combine(
            manager.playbackState.map { it.progressMs }.distinctUntilChanged(),
            _trackLyrics,
        ) { progressMs, trackLyrics ->
            if (trackLyrics != null && trackLyrics.hasSync) {
                LrcParser.currentLineIndex(trackLyrics.syncedLyrics, progressMs)
            } else {
                -1
            }
        }.distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), -1)

    val stableUiState: StateFlow<PlayerUiState> =
        combine(
            stablePlaybackState,
            manager.queueState,
            _accentPalette,
            _isFavorite,
            _trackLyrics,
            _isLyricsLoading,
            _showTranslation,
            _isTranslating,
            targetLanguage,
        ) { args: Array<Any?> ->
            val playback = args[0] as com.github.adriianh.core.domain.player.PlaybackState
            val queue = args[1] as com.github.adriianh.core.domain.player.QueueState
            val accent = args[2] as AccentPalette
            val isFavorite = args[3] as Boolean
            val trackLyrics = args[4] as TrackLyrics?
            val isLyricsLoading = args[5] as Boolean
            val showTranslation = args[6] as Boolean
            val isTranslating = args[7] as Boolean
            val targetLanguage = args[8] as String

            PlayerUiState.from(playback, queue, accent.dominant).copy(
                isFavorite = isFavorite,
                lyrics = trackLyrics?.plainLyrics,
                trackLyrics = trackLyrics,
                isLyricsLoading = isLyricsLoading,
                showTranslation = showTranslation,
                isTranslating = isTranslating,
                targetLanguage = targetLanguage,
            )
        }.distinctUntilChanged()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlayerUiState())

    init {
        getSettingsUseCase?.let { observeSettings ->
            viewModelScope.launch {
                observeSettings()
                    .map { it.lyricsAutoTranslate to it.lyricsDefaultTargetLanguage }
                    .distinctUntilChanged()
                    .drop(1)
                    .collectLatest { (autoTranslate, defaultLang) ->
                        if (defaultLang != targetLanguage.value) {
                            setTargetLanguage(defaultLang)
                        }
                        if (autoTranslate != _showTranslation.value) {
                            toggleTranslation()
                        }
                    }
            }
        }
        getFavoritesUseCase?.let { observeFavorites ->
            viewModelScope.launch {
                observeFavorites().collectLatest { favorites ->
                    localLikedKeys.value = favorites.map(::canonicalLikeKey).toSet()
                    updateFavoriteForCurrentTrack()
                }
            }
        }
        observeLibraryUpdatesUseCase?.let { observeUseCase ->
            viewModelScope.launch {
                observeUseCase().collectLatest { event ->
                    if (event is LibraryUpdateEvent.TrackLiked) {
                        val key = canonicalLikeKeyFromId(event.videoId)
                        remoteLikedKeys.update { current ->
                            if (event.isLiked) current + key else current - key
                        }
                        updateFavoriteForCurrentTrack()
                    }
                }
            }
        }

        viewModelScope.launch {
            manager.playbackState
                .map { it.currentTrack?.artworkUrl }
                .distinctUntilChanged()
                .flatMapLatest { artworkUrl ->
                    if (artworkUrl.isNullOrBlank()) {
                        flowOf(AccentColorExtractor.fallback)
                    } else {
                        flow {
                            emit(
                                withContext(MeloDispatchers.IO) {
                                    AccentColorExtractor.fromImageUrl(artworkUrl, httpClient)
                                },
                            )
                        }
                    }
                }.collectLatest { palette ->
                    _accentPalette.value = palette
                    if (manager.playbackState.value.currentTrack != null) {
                        updateSettingsUseCase?.invoke { current ->
                            val colorLong = palette.dominant.value.toLong()
                            if (current.lastAccentColor != colorLong) {
                                current.copy(lastAccentColor = colorLong)
                            } else {
                                current
                            }
                        }
                    }
                }
        }
        viewModelScope.launch {
            manager.playbackState
                .map { it.currentTrack }
                .distinctUntilChanged()
                .collectLatest { track ->
                    if (track != null) {
                        updateFavoriteForCurrentTrack()
                        recordPlayUseCase(track)
                        loadLyrics(track.artist, track.title, track.id)
                    } else {
                        _isFavorite.value = false
                        _trackLyrics.value = null
                        _isLyricsLoading.value = false
                        updateSettingsUseCase?.invoke { current ->
                            if (current.lastAccentColor != null) {
                                current.copy(lastAccentColor = null)
                            } else {
                                current
                            }
                        }
                    }
                }
        }
        viewModelScope.launch {
            manager.playbackState
                .map { it.currentTrack?.artist?.takeIf { a -> a.isNotBlank() } }
                .distinctUntilChanged()
                .collectLatest { artistName ->
                    if (artistName != null) {
                        loadArtistDetails(artistName)
                    } else {
                        _artistDetails.value = null
                    }
                }
        }
    }

    private suspend fun loadLyrics(
        artist: String,
        title: String,
        trackId: String,
    ) {
        if (artist.isBlank() || title.isBlank()) {
            _trackLyrics.value = null
            return
        }
        _isLyricsLoading.value = true
        runCatching {
            var lyrics = getTrackLyricsUseCase(artist, title)
            if (_showTranslation.value && (lyrics.hasSync || !lyrics.plainLyrics.isNullOrBlank())) {
                _isTranslating.value = true
                lyrics = translateLyricsUseCase(trackId, lyrics, targetLanguage.value)
                _isTranslating.value = false
            }
            _trackLyrics.value = lyrics
        }.onFailure {
            _trackLyrics.value = TrackLyrics(error = "")
            _isTranslating.value = false
        }
        _isLyricsLoading.value = false
    }

    fun toggleTranslation() {
        val currentShow = !_showTranslation.value
        _showTranslation.value = currentShow
        val current = _trackLyrics.value ?: return
        val track = manager.playbackState.value.currentTrack ?: return

        if (currentShow) {
            val hasTranslations =
                current.syncedLyrics.any { it.translation != null } ||
                    (current.plainLyrics != null && current.targetLanguage == targetLanguage.value)
            if (!hasTranslations) {
                viewModelScope.launch {
                    _isTranslating.value = true
                    runCatching {
                        val translated =
                            translateLyricsUseCase(track.id, current, targetLanguage.value)
                        _trackLyrics.value = translated
                    }
                    _isTranslating.value = false
                }
            }
        }
    }

    fun setTargetLanguage(languageCode: String) {
        if (targetLanguage.value == languageCode) return
        targetLanguage.value = languageCode
        val current = _trackLyrics.value ?: return
        val track = manager.playbackState.value.currentTrack ?: return

        if (_showTranslation.value) {
            viewModelScope.launch {
                _isTranslating.value = true
                runCatching {
                    val translated = translateLyricsUseCase(track.id, current, languageCode)
                    _trackLyrics.value = translated
                }
                _isTranslating.value = false
            }
        }
    }

    private suspend fun loadArtistDetails(artistName: String) {
        runCatching {
            musicProvider.getArtistDetails(artistName)
        }.onSuccess { details ->
            _artistDetails.value = details
        }.onFailure {
            _artistDetails.value = null
        }
    }

    fun togglePlayPause() = manager.togglePlayPause()

    fun seekTo(positionMs: Long) = manager.seekTo(positionMs)

    fun playNext() = manager.playNext()

    fun playPrevious() = manager.playPrevious()

    fun toggleShuffle() = manager.toggleShuffle()

    fun toggleRepeat() = manager.toggleRepeat()

    val volume: StateFlow<Float> = manager.volume
    val availableAudioOutputs: StateFlow<List<AudioOutputDevice>> = manager.availableAudioOutputs
    val selectedAudioOutputId: StateFlow<String?> = manager.selectedAudioOutputId

    fun setVolume(volume: Float) = manager.setVolume(volume)

    fun toggleMute() = manager.toggleMute()

    fun refreshAudioOutputs() = manager.refreshAudioOutputs()

    fun selectAudioOutput(deviceId: String?) = manager.selectAudioOutput(deviceId)

    private fun fetchLikedSongs() {
        if (getLikedSongsUseCase == null) return
        viewModelScope.launch {
            val result = getLikedSongsUseCase().getOrNull()
            if (result != null) {
                hasFetchedLikedSongs = true
                remoteLikedKeys.value = result.map(::canonicalLikeKey).toSet()
                updateFavoriteForCurrentTrack()
            }
        }
    }

    private fun updateFavoriteForCurrentTrack() {
        val track = manager.playbackState.value.currentTrack
        if (track == null) {
            _isFavorite.value = false
            return
        }
        val key = canonicalLikeKey(track)
        _isFavorite.value = key in localLikedKeys.value || key in remoteLikedKeys.value
        if (!hasFetchedLikedSongs && getLikedSongsUseCase != null) {
            fetchLikedSongs()
        }
    }

    fun toggleFavorite() {
        val track = manager.playbackState.value.currentTrack ?: return
        val key = canonicalLikeKey(track)
        if (key.isBlank()) return
        val newFavorite = !_isFavorite.value
        applyOptimisticFavorite(key, newFavorite)
        viewModelScope.launch {
            persistFavoriteChange(track, key, newFavorite)
        }
    }

    private fun applyOptimisticFavorite(
        key: String,
        isFavorite: Boolean,
    ) {
        _isFavorite.value = isFavorite
        localLikedKeys.update { current -> if (isFavorite) current + key else current - key }
        if (!isFavorite) {
            remoteLikedKeys.update { it - key }
        }
    }

    private suspend fun persistFavoriteChange(
        track: Track,
        key: String,
        newFavorite: Boolean,
    ) {
        val hasLocalStore = addFavoriteUseCase != null || removeFavoriteUseCase != null
        persistFavoriteLocally(track, newFavorite)

        val remoteVideoId = extractRemoteVideoId(track)
        val settings = getSettingsUseCase?.getSnapshot()
        if (remoteVideoId == null || !canSyncFavoriteRemotely(settings)) return

        val result = toggleLikeTrackUseCase(remoteVideoId, newFavorite)
        if (result.isSuccess) {
            remoteLikedKeys.update { current -> if (newFavorite) current + key else current - key }
        } else if (!hasLocalStore) {
            applyOptimisticFavorite(key, !newFavorite)
        }
    }

    private suspend fun persistFavoriteLocally(
        track: Track,
        newFavorite: Boolean,
    ) {
        if (newFavorite) {
            addFavoriteUseCase?.invoke(track)
        } else {
            removeFavoriteUseCase?.invoke(track.id)
            track.sourceId
                ?.takeIf { it.isNotBlank() && it != track.id }
                ?.let { removeFavoriteUseCase?.invoke(it) }
        }
    }

    private fun canSyncFavoriteRemotely(settings: Settings?): Boolean =
        when {
            networkMonitor?.isOnline?.value == false -> false
            settings == null -> true
            else -> !settings.sessionCookies.isNullOrBlank() && !settings.offlineMode && settings.syncLikesToYouTube
        }
}
