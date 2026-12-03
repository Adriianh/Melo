package com.github.adriianh.melo.ui.stats.detail

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.adriianh.core.domain.model.AlbumStatsDetail
import com.github.adriianh.core.domain.model.ArtistStatsDetail
import com.github.adriianh.core.domain.model.CurrentStatsDate
import com.github.adriianh.core.domain.model.Playlist
import com.github.adriianh.core.domain.model.PlaylistStatsDetail
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.SongStatsDetail
import com.github.adriianh.core.domain.model.StatsDateRange
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.canShiftBackward
import com.github.adriianh.core.domain.model.canShiftForward
import com.github.adriianh.core.domain.model.currentStatsDate
import com.github.adriianh.core.domain.model.resolveDisplayRange
import com.github.adriianh.core.domain.model.shiftBy
import com.github.adriianh.core.domain.repository.PlaylistRepository
import com.github.adriianh.core.domain.usecase.stats.GetAlbumStatsDetailUseCase
import com.github.adriianh.core.domain.usecase.stats.GetArtistStatsDetailUseCase
import com.github.adriianh.core.domain.usecase.stats.GetPlaylistStatsDetailUseCase
import com.github.adriianh.core.domain.usecase.stats.GetSongStatsDetailUseCase
import com.github.adriianh.melo.util.AccentColorExtractor
import io.ktor.client.HttpClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface StatsDetailContent {
    data class Song(
        val detail: SongStatsDetail,
    ) : StatsDetailContent

    data class Album(
        val detail: AlbumStatsDetail,
    ) : StatsDetailContent

    data class Artist(
        val detail: ArtistStatsDetail,
    ) : StatsDetailContent

    data class Playlist(
        val detail: PlaylistStatsDetail,
        val localPlaylist: com.github.adriianh.core.domain.model.Playlist? = null,
    ) : StatsDetailContent
}

data class StatsDetailUiState(
    val type: RankingTab = RankingTab.SONGS,
    val entityId: String = "",
    val fallbackTitle: String = "",
    val fallbackSubtitle: String = "",
    val fallbackArtworkUrl: String? = null,
    val selectedPeriod: StatsPeriod,
    val availablePeriods: List<StatsPeriod>,
    val displayedDateRange: StatsDateRange? = null,
    val currentDateIso: String = "",
    val canStepBackward: Boolean = true,
    val canStepForward: Boolean = false,
    val headerTintColor: Color? = null,
    val content: StatsDetailContent? = null,
    val isLoading: Boolean = true,
)

@Suppress("TooManyFunctions")
class StatsDetailViewModel(
    private val getSongStatsDetailUseCase: GetSongStatsDetailUseCase,
    private val getAlbumStatsDetailUseCase: GetAlbumStatsDetailUseCase,
    private val getArtistStatsDetailUseCase: GetArtistStatsDetailUseCase,
    private val getPlaylistStatsDetailUseCase: GetPlaylistStatsDetailUseCase,
    private val playlistRepository: PlaylistRepository? = null,
    private val httpClient: HttpClient? = null,
    dateProvider: () -> CurrentStatsDate = { currentStatsDate() },
) : ViewModel() {
    private val currentDate = dateProvider()
    private val currentYear = currentDate.year
    private val defaultPeriods = StatsPeriod.defaultTabs(currentYear)
    private val defaultPeriod = StatsPeriod.Year(currentYear)

    private val _uiState =
        MutableStateFlow(
            StatsDetailUiState(
                selectedPeriod = defaultPeriod,
                availablePeriods = defaultPeriods,
                displayedDateRange = defaultPeriod.resolveDisplayRange(currentDate),
                currentDateIso = currentDate.toIsoDate(),
                canStepBackward = defaultPeriod.canShiftBackward(currentDate),
                canStepForward = defaultPeriod.canShiftForward(currentDate),
            ),
        )
    val uiState: StateFlow<StatsDetailUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var tintJob: Job? = null

    fun load(
        type: RankingTab,
        entityId: String,
        title: String,
        subtitle: String = "",
        artworkUrl: String? = null,
        period: StatsPeriod? = null,
    ) {
        val targetPeriod = period ?: _uiState.value.selectedPeriod
        _uiState.update {
            it.copy(
                type = type,
                entityId = entityId,
                fallbackTitle = title,
                fallbackSubtitle = subtitle,
                fallbackArtworkUrl = artworkUrl,
                headerTintColor = if (it.entityId == entityId) it.headerTintColor else null,
            )
        }
        loadForPeriod(type, entityId, targetPeriod)
        resolveArtworkTint(artworkUrl)
    }

    fun selectPeriod(period: StatsPeriod) {
        val state = _uiState.value
        if (state.entityId.isBlank()) return
        loadForPeriod(state.type, state.entityId, period)
    }

    fun stepPeriod(direction: Int) {
        val state = _uiState.value
        val next = state.selectedPeriod.shiftBy(direction, currentDate) ?: return
        loadForPeriod(state.type, state.entityId, next)
    }

    fun selectCustomDateRange(
        startDateIso: String,
        endDateIso: String,
    ) {
        val (start, end) = if (startDateIso <= endDateIso) startDateIso to endDateIso else endDateIso to startDateIso
        selectPeriod(StatsPeriod.Custom(startDateIso = start, endDateIso = end))
    }

    fun resetPeriod() {
        selectPeriod(defaultPeriod)
    }

    private fun loadForPeriod(
        type: RankingTab,
        entityId: String,
        period: StatsPeriod,
    ) {
        loadJob?.cancel()
        _uiState.update {
            it.copy(
                selectedPeriod = period,
                displayedDateRange = period.resolveDisplayRange(currentDate),
                canStepBackward = period.canShiftBackward(currentDate),
                canStepForward = period.canShiftForward(currentDate),
                isLoading = true,
            )
        }
        loadJob =
            viewModelScope.launch {
                val content = runCatching { fetchContent(type, entityId, period) }.getOrNull()
                val resolvedArtwork = extractArtworkUrl(content)
                _uiState.update { state ->
                    state.copy(
                        content = content,
                        fallbackArtworkUrl = resolvedArtwork ?: state.fallbackArtworkUrl,
                        isLoading = false,
                    )
                }
                if (resolvedArtwork != null && _uiState.value.headerTintColor == null) {
                    resolveArtworkTint(resolvedArtwork)
                }
                if (content is StatsDetailContent.Artist && content.detail.artistName.isNotBlank()) {
                    resolveArtistAvatar(content.detail.artistName)
                }
            }
    }

    private fun resolveArtistAvatar(artistName: String) {
        viewModelScope.launch {
            val avatarUrl = runCatching { getArtistStatsDetailUseCase.resolveArtistAvatar(artistName) }.getOrNull()
            if (!avatarUrl.isNullOrBlank()) {
                _uiState.update { it.copy(fallbackArtworkUrl = avatarUrl) }
                resolveArtworkTint(avatarUrl)
            }
        }
    }

    private suspend fun fetchContent(
        type: RankingTab,
        entityId: String,
        period: StatsPeriod,
    ): StatsDetailContent? =
        when (type) {
            RankingTab.SONGS ->
                getSongStatsDetailUseCase(entityId, period)?.let { StatsDetailContent.Song(it) }

            RankingTab.ALBUMS ->
                getAlbumStatsDetailUseCase(entityId, period)?.let { StatsDetailContent.Album(it) }

            RankingTab.ARTISTS ->
                getArtistStatsDetailUseCase(entityId, period)?.let { StatsDetailContent.Artist(it) }

            RankingTab.PLAYLISTS -> loadPlaylistContent(entityId, period)
        }

    private fun extractArtworkUrl(content: StatsDetailContent?): String? =
        when (content) {
            is StatsDetailContent.Song -> content.detail.artworkUrl
            is StatsDetailContent.Album -> content.detail.artworkUrl
            is StatsDetailContent.Artist -> content.detail.artworkUrl
            is StatsDetailContent.Playlist -> content.detail.artworkUrl
            null -> null
        }

    private suspend fun loadPlaylistContent(
        playlistId: String,
        period: StatsPeriod,
    ): StatsDetailContent.Playlist? {
        val localId = playlistId.removePrefix("local:").toLongOrNull()
        val matchedLocal: Playlist?
        val localTracks: List<Track>?
        val isLocalEditable: Boolean
        if (localId != null && playlistRepository != null) {
            val allLocal = playlistRepository.getPlaylists().firstOrNull().orEmpty()
            matchedLocal = allLocal.firstOrNull { it.id == localId }
            localTracks =
                if (matchedLocal != null) {
                    playlistRepository.getPlaylistTracks(localId).firstOrNull().orEmpty()
                } else {
                    null
                }
            isLocalEditable = matchedLocal != null
        } else {
            matchedLocal = null
            localTracks = emptyList()
            isLocalEditable = false
        }
        return getPlaylistStatsDetailUseCase(
            playlistId = playlistId,
            period = period,
            currentPlaylistTracks = localTracks,
            isLocalEditable = isLocalEditable,
        )?.let { StatsDetailContent.Playlist(detail = it, localPlaylist = matchedLocal) }
    }

    private fun resolveArtworkTint(url: String?) {
        val client = httpClient ?: return
        if (url.isNullOrBlank()) return
        tintJob?.cancel()
        tintJob =
            viewModelScope.launch {
                val palette = AccentColorExtractor.fromImageUrl(url = url, httpClient = client, isDarkMode = true)
                if (palette != AccentColorExtractor.fallback) {
                    _uiState.update { it.copy(headerTintColor = palette.dominant) }
                }
            }
    }
}
