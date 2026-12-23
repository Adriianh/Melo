@file:Suppress("TooManyFunctions")

package com.github.adriianh.melo.ui.share

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.adriianh.core.domain.model.CurrentStatsDate
import com.github.adriianh.core.domain.model.Playlist
import com.github.adriianh.core.domain.model.RankingSort
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.ShareCardFormat
import com.github.adriianh.core.domain.model.ShareCardStyle
import com.github.adriianh.core.domain.model.ShareEntityField
import com.github.adriianh.core.domain.model.SharePreferences
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.resolveShareCurrentDate
import com.github.adriianh.core.domain.repository.PlaylistRepository
import com.github.adriianh.core.domain.usecase.library.GetAccountProfileUseCase
import com.github.adriianh.core.domain.usecase.settings.GetSettingsUseCase
import com.github.adriianh.core.domain.usecase.settings.UpdateSettingsUseCase
import com.github.adriianh.core.domain.usecase.stats.GetAlbumStatsDetailUseCase
import com.github.adriianh.core.domain.usecase.stats.GetArtistStatsDetailUseCase
import com.github.adriianh.core.domain.usecase.stats.GetPlaylistStatsDetailUseCase
import com.github.adriianh.core.domain.usecase.stats.GetRankingUseCase
import com.github.adriianh.core.domain.usecase.stats.GetSongStatsDetailUseCase
import com.github.adriianh.melo.util.AccentColorExtractor
import com.github.adriianh.melo.util.AccentPalette
import com.github.adriianh.melo.util.ImageExportOutcome
import com.github.adriianh.melo.util.loadCachedArtworkBitmap
import com.github.adriianh.melo.util.normalizeArtworkUrl
import com.kmpalette.loader.ByteArrayLoader
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Clock

private const val ARTWORK_PRELOAD_TIMEOUT_MS = 2_500L
private const val ARTWORK_DECODE_SIZE_PX = 544
private const val FEEDBACK_DISMISS_MS = 3_200L

@Suppress("LongParameterList")
class ShareViewModel(
    private val getRankingUseCase: GetRankingUseCase,
    private val getSongStatsDetailUseCase: GetSongStatsDetailUseCase,
    private val getAlbumStatsDetailUseCase: GetAlbumStatsDetailUseCase,
    private val getArtistStatsDetailUseCase: GetArtistStatsDetailUseCase,
    private val getPlaylistStatsDetailUseCase: GetPlaylistStatsDetailUseCase,
    private val getSettingsUseCase: GetSettingsUseCase,
    private val updateSettingsUseCase: UpdateSettingsUseCase,
    private val getAccountProfileUseCase: GetAccountProfileUseCase? = null,
    private val playlistRepository: PlaylistRepository? = null,
    private val httpClient: HttpClient? = null,
    private val clock: Clock = Clock.System,
    private val useUtcDates: Boolean = false,
    private val artworkLoader: (suspend (String) -> ImageBitmap?)? = null,
    private val paletteExtractor: (suspend (String) -> AccentPalette)? = null,
) : ViewModel() {
    private val _uiState =
        MutableStateFlow(
            ShareUiState(
                currentDate = resolveCurrentDate(),
                useUtcDates = useUtcDates,
            ),
        )
    val uiState: StateFlow<ShareUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null
    private var artworkJob: Job? = null
    private var feedbackJob: Job? = null
    private var exportCounter: Long = 0L

    fun open(request: ShareDialogRequest) {
        loadJob?.cancel()
        artworkJob?.cancel()

        val initialState = buildInitialState(request)
        _uiState.value = initialState
        loadJob = viewModelScope.launch { loadInitialData(request, initialState.rankingSort) }
    }

    private fun buildInitialState(request: ShareDialogRequest): ShareUiState {
        val settings = getSettingsUseCase.getInitial()
        val prefs = settings.sharePreferences
        val rankingTab =
            when (request) {
                is ShareDialogRequest.Ranking -> request.tab
                is ShareDialogRequest.Entity -> request.tab
            }
        val initialTab =
            when (request) {
                is ShareDialogRequest.Ranking -> ShareTab.CARD
                is ShareDialogRequest.Entity ->
                    if (request.preferLinkTab && !request.publicUrl.isNullOrBlank()) ShareTab.LINK else ShareTab.CARD
            }
        val initialMode =
            when (request) {
                is ShareDialogRequest.Ranking -> ShareCardMode.RANKING
                is ShareDialogRequest.Entity -> ShareCardMode.ENTITY
            }
        val initialSort =
            when (request) {
                is ShareDialogRequest.Ranking -> request.sort
                is ShareDialogRequest.Entity -> prefs.rankingSort
            }
        return ShareUiState(
            request = request,
            activeTab = initialTab,
            cardMode = initialMode,
            selectedTab = rankingTab,
            allowCategorySwitch = (request as? ShareDialogRequest.Ranking)?.allowCategorySwitch == true,
            period = request.period,
            currentDate = resolveCurrentDate(),
            useUtcDates = useUtcDates,
            format = prefs.cardFormat,
            style = prefs.cardStyle,
            rankingTopCount = if (prefs.rankingTopCount <= 3) 3 else 5,
            rankingSort = initialSort,
            rankingShowUsername = prefs.rankingShowUsername,
            qrIncludeLogo = prefs.qrIncludeLogo,
            selectedEntityFields = prefs.selectedFieldsFor(rankingTab),
            entityRank = (request as? ShareDialogRequest.Entity)?.rank,
            isLoading = true,
            reduceMotion = settings.reduceMotion,
        )
    }

    private suspend fun loadInitialData(
        request: ShareDialogRequest,
        initialSort: RankingSort,
    ) = coroutineScope {
        val accountDeferred = async { loadAccountHandle() }
        when (request) {
            is ShareDialogRequest.Ranking -> {
                val page =
                    runCatching {
                        getRankingUseCase(request.tab, request.period, initialSort)
                    }.getOrNull()
                val handle = accountDeferred.await()
                _uiState.update { state ->
                    state.copy(
                        rankingPage = page,
                        accountHandle = handle,
                        isLoading = false,
                    )
                }
            }

            is ShareDialogRequest.Entity -> {
                val detailDeferred = async { loadEntityDetail(request) }
                val rankingDeferred =
                    async {
                        runCatching {
                            getRankingUseCase(request.tab, request.period, initialSort)
                        }.getOrNull()
                    }
                val detail = detailDeferred.await()
                val rankingPage = rankingDeferred.await()
                val resolvedRank =
                    request.rank
                        ?: rankingPage
                            ?.entries
                            ?.firstOrNull {
                                matchesRankingEntry(it.entityId, request.entityId, request.tab)
                            }?.rank
                val handle = accountDeferred.await()
                _uiState.update { state ->
                    state.copy(
                        entityDetail = detail,
                        rankingPage = rankingPage,
                        entityRank = resolvedRank,
                        accountHandle = handle,
                        isLoading = false,
                    )
                }
            }
        }
        preloadAssetsForCurrentState()
    }

    fun dismiss() {
        loadJob?.cancel()
        artworkJob?.cancel()
        feedbackJob?.cancel()
        _uiState.update {
            it.copy(
                request = null,
                pendingExport = null,
                isExporting = false,
                feedback = null,
            )
        }
    }

    fun selectTab(tab: ShareTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectCardMode(mode: ShareCardMode) {
        val current = _uiState.value
        if (current.cardMode == mode) return
        _uiState.update { it.copy(cardMode = mode) }
        preloadAssetsForCurrentState()
    }

    fun selectRankingCategory(tab: RankingTab) {
        val current = _uiState.value
        if (!current.allowCategorySwitch || current.selectedTab == tab) return
        _uiState.update { it.copy(selectedTab = tab, isLoading = true) }
        reloadRankingPage(tab = tab, sort = current.rankingSort)
    }

    fun selectRankingTopCount(count: Int) {
        val normalized = if (count <= 3) 3 else 5
        if (_uiState.value.rankingTopCount == normalized) return
        _uiState.update { it.copy(rankingTopCount = normalized) }
        persistPreferences { it.copy(rankingTopCount = normalized) }
        preloadAssetsForCurrentState()
    }

    fun selectRankingSort(sort: RankingSort) {
        val current = _uiState.value
        if (current.rankingSort == sort) return
        _uiState.update { it.copy(rankingSort = sort, isLoading = true) }
        persistPreferences { it.copy(rankingSort = sort) }
        reloadRankingPage(tab = current.selectedTab, sort = sort)
    }

    fun toggleRankingUsername() {
        val current = _uiState.value
        if (current.accountHandle.isNullOrBlank()) return
        val next = !current.rankingShowUsername
        _uiState.update { it.copy(rankingShowUsername = next) }
        persistPreferences { it.copy(rankingShowUsername = next) }
    }

    fun selectFormat(format: ShareCardFormat) {
        if (_uiState.value.format == format) return
        _uiState.update { it.copy(format = format) }
        persistPreferences { it.copy(cardFormat = format) }
    }

    fun selectStyle(style: ShareCardStyle) {
        if (_uiState.value.style == style) return
        _uiState.update { it.copy(style = style) }
        persistPreferences { it.copy(cardStyle = style) }
    }

    fun toggleEntityField(field: ShareEntityField) {
        val current = _uiState.value
        if (field in current.disabledEntityFields) return
        val updated =
            if (field in current.selectedEntityFields) {
                current.selectedEntityFields - field
            } else {
                current.selectedEntityFields + field
            }
        _uiState.update { it.copy(selectedEntityFields = updated) }
        val tab = current.selectedTab
        persistPreferences { it.withSelectedFields(tab, updated) }
    }

    fun toggleQrIncludeLogo() {
        val next = !_uiState.value.qrIncludeLogo
        _uiState.update { it.copy(qrIncludeLogo = next) }
        persistPreferences { it.copy(qrIncludeLogo = next) }
    }

    fun requestExport(action: ShareExportAction) {
        val state = _uiState.value
        if (!state.canExport) return
        val targetTab = state.activeTab
        if (targetTab != ShareTab.CARD && targetTab != ShareTab.QR) return

        val exportFormat =
            if (targetTab == ShareTab.QR) {
                ShareCardFormat.SQUARE_1_1
            } else {
                state.format
            }
        val fileName = buildExportFileName(state, targetTab, exportFormat)
        exportCounter += 1L
        _uiState.update {
            it.copy(
                isExporting = true,
                pendingExport =
                    ShareExportRequest(
                        id = exportCounter,
                        action = action,
                        targetTab = targetTab,
                        fileName = fileName,
                        format = exportFormat,
                    ),
            )
        }
    }

    fun onExportCompleted(
        action: ShareExportAction,
        outcome: ImageExportOutcome,
    ) {
        _uiState.update { it.copy(isExporting = false, pendingExport = null) }
        val feedback =
            when (outcome) {
                ImageExportOutcome.SHARED ->
                    ShareFeedback(ShareFeedbackMessage.IMAGE_SHARED, ShareFeedbackKind.INFO)

                ImageExportOutcome.SAVED ->
                    ShareFeedback(ShareFeedbackMessage.IMAGE_SAVED, ShareFeedbackKind.INFO)

                ImageExportOutcome.COPIED_TO_CLIPBOARD ->
                    ShareFeedback(ShareFeedbackMessage.IMAGE_COPIED, ShareFeedbackKind.INFO)

                ImageExportOutcome.CANCELLED -> null
                ImageExportOutcome.FAILED ->
                    ShareFeedback(
                        message =
                            if (action == ShareExportAction.COPY) {
                                ShareFeedbackMessage.IMAGE_COPY_FAILED
                            } else {
                                ShareFeedbackMessage.IMAGE_EXPORT_FAILED
                            },
                        kind = ShareFeedbackKind.ERROR,
                    )
            }
        if (feedback != null) {
            showFeedback(feedback)
        }
    }

    fun onLinkCopied() {
        showFeedback(ShareFeedback(ShareFeedbackMessage.LINK_COPIED, ShareFeedbackKind.INFO))
    }

    fun onLinkOpenFailed() {
        showFeedback(ShareFeedback(ShareFeedbackMessage.LINK_OPEN_FAILED, ShareFeedbackKind.ERROR))
    }

    private fun showFeedback(feedback: ShareFeedback) {
        feedbackJob?.cancel()
        _uiState.update { it.copy(feedback = feedback) }
        feedbackJob =
            viewModelScope.launch {
                delay(FEEDBACK_DISMISS_MS)
                _uiState.update { current ->
                    if (current.feedback == feedback) current.copy(feedback = null) else current
                }
            }
    }

    private fun reloadRankingPage(
        tab: RankingTab,
        sort: RankingSort,
    ) {
        val period = _uiState.value.period
        loadJob?.cancel()
        loadJob =
            viewModelScope.launch {
                val page = runCatching { getRankingUseCase(tab, period, sort) }.getOrNull()
                _uiState.update { state ->
                    val entityReq = state.entityRequest
                    val resolvedRank =
                        if (entityReq != null && entityReq.tab == tab) {
                            entityReq.rank
                                ?: page
                                    ?.entries
                                    ?.firstOrNull {
                                        matchesRankingEntry(it.entityId, entityReq.entityId, tab)
                                    }?.rank
                        } else {
                            state.entityRank
                        }
                    state.copy(
                        rankingPage = page,
                        entityRank = resolvedRank,
                        isLoading = false,
                    )
                }
                preloadAssetsForCurrentState()
            }
    }

    private fun collectArtworkUrls(state: ShareUiState): List<String> =
        buildList {
            state.entityDetail
                ?.artworkUrl
                ?.takeIf { it.isNotBlank() }
                ?.let(::add)
            state.entityRequest
                ?.artworkUrl
                ?.takeIf { it.isNotBlank() }
                ?.let(::add)
            state.rankingPage
                ?.entries
                ?.take(5)
                ?.mapNotNull { it.artworkUrl?.takeIf { u -> u.isNotBlank() } }
                ?.forEach(::add)
        }.distinct()

    private fun preloadAssetsForCurrentState() {
        artworkJob?.cancel()
        val state = _uiState.value
        val urlsToLoad = collectArtworkUrls(state)

        val heroUrl = state.heroArtworkUrl
        if (urlsToLoad.isEmpty()) {
            _uiState.update {
                it.copy(
                    artworksLoading = false,
                    coverPalette = AccentColorExtractor.fallback,
                )
            }
            return
        }

        _uiState.update { it.copy(artworksLoading = true) }
        artworkJob =
            viewModelScope.launch {
                val loadedMap =
                    withTimeoutOrNull(ARTWORK_PRELOAD_TIMEOUT_MS) {
                        coroutineScope {
                            urlsToLoad
                                .map { rawUrl ->
                                    async {
                                        rawUrl to loadArtworkBitmap(rawUrl)
                                    }
                                }.awaitAll()
                        }
                    }.orEmpty()
                        .mapNotNull { (url, bitmap) -> bitmap?.let { url to it } }
                        .toMap()

                val palette =
                    if (!heroUrl.isNullOrBlank()) {
                        withTimeoutOrNull(ARTWORK_PRELOAD_TIMEOUT_MS) {
                            extractPalette(heroUrl)
                        } ?: AccentColorExtractor.fallback
                    } else {
                        AccentColorExtractor.fallback
                    }

                _uiState.update { current ->
                    current.copy(
                        preloadedArtworks = current.preloadedArtworks + loadedMap,
                        coverPalette = palette,
                        artworksLoading = false,
                    )
                }
            }
    }

    private suspend fun loadArtworkBitmap(rawUrl: String): ImageBitmap? {
        val customLoader = artworkLoader
        if (customLoader != null) {
            return runCatching { customLoader(rawUrl) }.getOrNull()
        }
        val normalized = normalizeArtworkUrl(rawUrl, ARTWORK_DECODE_SIZE_PX) ?: rawUrl
        val cached = runCatching { loadCachedArtworkBitmap(normalized, ARTWORK_DECODE_SIZE_PX) }.getOrNull()
        return cached
            ?: httpClient?.let { client ->
                runCatching {
                    val bytes = client.get(normalized).body<ByteArray>()
                    ByteArrayLoader.load(bytes)
                }.getOrNull()
            }
    }

    private suspend fun extractPalette(rawUrl: String): AccentPalette {
        val customExtractor = paletteExtractor
        val client = httpClient
        return when {
            customExtractor != null ->
                runCatching { customExtractor(rawUrl) }.getOrElse { AccentColorExtractor.fallback }

            client != null ->
                runCatching {
                    AccentColorExtractor.fromImageUrl(url = rawUrl, httpClient = client, isDarkMode = true)
                }.getOrElse { AccentColorExtractor.fallback }

            else -> AccentColorExtractor.fallback
        }
    }

    private suspend fun loadAccountHandle(): String? {
        val profile =
            getAccountProfileUseCase?.let { useCase ->
                runCatching { useCase().getOrNull() }.getOrNull()
            }
        return profile?.channelHandle?.takeIf { it.isNotBlank() }
            ?: profile?.name?.takeIf { it.isNotBlank() }
    }

    private suspend fun loadEntityDetail(request: ShareDialogRequest.Entity): ShareEntityDetail? =
        when (request.tab) {
            RankingTab.SONGS ->
                runCatching { getSongStatsDetailUseCase(request.entityId, request.period) }
                    .getOrNull()
                    ?.let { ShareEntityDetail.Song(it) }

            RankingTab.ALBUMS ->
                runCatching {
                    getAlbumStatsDetailUseCase(
                        albumId = request.entityId,
                        period = request.period,
                        totalAlbumTracks = request.totalAlbumTracks,
                    )
                }.getOrNull()?.let { ShareEntityDetail.Album(it) }

            RankingTab.ARTISTS -> {
                val detail =
                    runCatching { getArtistStatsDetailUseCase(request.entityId, request.period) }
                        .getOrNull()
                if (detail != null) {
                    val avatar =
                        detail.artworkUrl?.takeIf { it.isNotBlank() }
                            ?: request.artworkUrl?.takeIf { it.isNotBlank() }
                            ?: runCatching {
                                getArtistStatsDetailUseCase.resolveArtistAvatar(detail.artistName)
                            }.getOrNull()
                    ShareEntityDetail.Artist(detail.copy(artworkUrl = avatar))
                } else {
                    null
                }
            }

            RankingTab.PLAYLISTS -> loadPlaylistEntityDetail(request)
        }

    private suspend fun loadPlaylistEntityDetail(request: ShareDialogRequest.Entity): ShareEntityDetail.Playlist? {
        val localId = request.entityId.removePrefix("local:").toLongOrNull()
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
        val detail =
            runCatching {
                getPlaylistStatsDetailUseCase(
                    playlistId = request.entityId,
                    period = request.period,
                    currentPlaylistTracks = localTracks,
                    isLocalEditable = isLocalEditable,
                )
            }.getOrNull() ?: return null
        val adjusted =
            if (detail.totalPlaylistTracks <= 0 && (request.totalPlaylistTracks ?: 0) > 0) {
                detail.copy(totalPlaylistTracks = request.totalPlaylistTracks ?: 0)
            } else {
                detail
            }
        return ShareEntityDetail.Playlist(
            detail = adjusted,
            fallbackTitle = matchedLocal?.name ?: request.title,
        )
    }

    private fun persistPreferences(transform: (SharePreferences) -> SharePreferences) {
        viewModelScope.launch {
            runCatching {
                updateSettingsUseCase { settings ->
                    settings.copy(sharePreferences = transform(settings.sharePreferences))
                }
            }
        }
    }

    private fun resolveCurrentDate(): CurrentStatsDate = resolveShareCurrentDate(clock = clock, useUtc = useUtcDates)

    private fun matchesRankingEntry(
        entryId: String,
        targetId: String,
        tab: RankingTab,
    ): Boolean =
        when (tab) {
            RankingTab.ARTISTS -> entryId.trim().equals(targetId.trim(), ignoreCase = true)
            else -> entryId == targetId
        }

    private fun buildExportFileName(
        state: ShareUiState,
        tab: ShareTab,
        format: ShareCardFormat,
    ): String {
        val baseSlug = sanitizeShareFileSlug(state.displayTitle.ifBlank { state.selectedTab.name.lowercase() })
        return when {
            tab == ShareTab.QR -> "melo-qr-$baseSlug.png"
            state.cardMode == ShareCardMode.RANKING -> {
                val categorySlug =
                    when (state.selectedTab) {
                        RankingTab.SONGS -> "canciones"
                        RankingTab.ALBUMS -> "albumes"
                        RankingTab.ARTISTS -> "artistas"
                        RankingTab.PLAYLISTS -> "playlists"
                    }
                val periodSlug = sanitizeShareFileSlug(state.period.labelShort)
                "melo-ranking-$categorySlug-$periodSlug-${format.slug}.png"
            }

            else -> "melo-ficha-$baseSlug-${format.slug}.png"
        }
    }
}
