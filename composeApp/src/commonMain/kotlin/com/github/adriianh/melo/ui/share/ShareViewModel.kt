@file:Suppress("TooManyFunctions")

package com.github.adriianh.melo.ui.share

import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.adriianh.core.domain.model.CurrentStatsDate
import com.github.adriianh.core.domain.model.RankingPageData
import com.github.adriianh.core.domain.model.RankingSort
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.ShareCardFormat
import com.github.adriianh.core.domain.model.ShareCardLinkOverlay
import com.github.adriianh.core.domain.model.ShareCardStyle
import com.github.adriianh.core.domain.model.ShareEntityField
import com.github.adriianh.core.domain.model.SharePreferences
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
import io.ktor.client.HttpClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock

private const val FEEDBACK_DISMISS_MS = 3_200L

@Suppress("LongParameterList")
class ShareViewModel(
    private val getRankingUseCase: GetRankingUseCase,
    getSongStatsDetailUseCase: GetSongStatsDetailUseCase,
    getAlbumStatsDetailUseCase: GetAlbumStatsDetailUseCase,
    getArtistStatsDetailUseCase: GetArtistStatsDetailUseCase,
    getPlaylistStatsDetailUseCase: GetPlaylistStatsDetailUseCase,
    private val getSettingsUseCase: GetSettingsUseCase,
    private val updateSettingsUseCase: UpdateSettingsUseCase,
    getAccountProfileUseCase: GetAccountProfileUseCase? = null,
    playlistRepository: PlaylistRepository? = null,
    httpClient: HttpClient? = null,
    private val clock: Clock = Clock.System,
    private val useUtcDates: Boolean = false,
    artworkLoader: (suspend (String) -> ImageBitmap?)? = null,
    paletteExtractor: (suspend (String) -> AccentPalette)? = null,
) : ViewModel() {
    private val entityLoader =
        ShareEntityLoader(
            getSongStatsDetailUseCase = getSongStatsDetailUseCase,
            getAlbumStatsDetailUseCase = getAlbumStatsDetailUseCase,
            getArtistStatsDetailUseCase = getArtistStatsDetailUseCase,
            getPlaylistStatsDetailUseCase = getPlaylistStatsDetailUseCase,
            getAccountProfileUseCase = getAccountProfileUseCase,
            playlistRepository = playlistRepository,
        )
    private val assetPreloader =
        ShareAssetPreloader(
            httpClient = httpClient,
            artworkLoader = artworkLoader,
            paletteExtractor = paletteExtractor,
        )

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
        if (_uiState.value.cardMode == mode) return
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

    fun selectCustomColor(argb: Long) {
        val opaque = 0xFF000000L or (argb and 0xFFFFFFL)
        val current = _uiState.value
        if (current.customColorArgb == opaque && current.style == ShareCardStyle.CUSTOM) return
        _uiState.update { it.copy(customColorArgb = opaque, style = ShareCardStyle.CUSTOM) }
        persistPreferences { it.copy(customColorArgb = opaque, cardStyle = ShareCardStyle.CUSTOM) }
    }

    fun selectLinkOverlay(overlay: ShareCardLinkOverlay) {
        if (_uiState.value.linkOverlay == overlay) return
        _uiState.update { it.copy(linkOverlay = overlay) }
        persistPreferences { it.copy(linkOverlay = overlay) }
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
            if (targetTab == ShareTab.QR) ShareCardFormat.SQUARE_1_1 else state.format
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
            customColorArgb = prefs.customColorArgb,
            linkOverlay = prefs.linkOverlay,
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
        val accountDeferred = async { entityLoader.loadAccountHandle() }
        when (request) {
            is ShareDialogRequest.Ranking -> {
                val rawPage =
                    runCatching {
                        getRankingUseCase(request.tab, request.period, initialSort)
                    }.getOrNull()
                val page = enrichArtistRankingAvatars(rawPage)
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
                val detailDeferred = async { entityLoader.loadEntityDetail(request) }
                val rankingDeferred =
                    async {
                        val rawPage =
                            runCatching {
                                getRankingUseCase(request.tab, request.period, initialSort)
                            }.getOrNull()
                        enrichArtistRankingAvatars(rawPage)
                    }
                val detail = detailDeferred.await()
                val rankingPage = rankingDeferred.await()
                val resolvedRank =
                    request.rank
                        ?: rankingPage
                            ?.entries
                            ?.firstOrNull {
                                entityLoader.matchesRankingEntry(it.entityId, request.entityId, request.tab)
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

    private fun reloadRankingPage(
        tab: RankingTab,
        sort: RankingSort,
    ) {
        val period = _uiState.value.period
        loadJob?.cancel()
        loadJob =
            viewModelScope.launch {
                val rawPage = runCatching { getRankingUseCase(tab, period, sort) }.getOrNull()
                val page = enrichArtistRankingAvatars(rawPage)
                _uiState.update { state ->
                    val entityReq = state.entityRequest
                    val resolvedRank =
                        if (entityReq != null && entityReq.tab == tab) {
                            entityReq.rank
                                ?: page
                                    ?.entries
                                    ?.firstOrNull {
                                        entityLoader.matchesRankingEntry(it.entityId, entityReq.entityId, tab)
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

    private suspend fun enrichArtistRankingAvatars(page: RankingPageData?): RankingPageData? {
        val topArtists =
            if (page != null && page.tab == RankingTab.ARTISTS) {
                page.entries
                    .take(5)
                    .map { it.title }
                    .filter { it.isNotBlank() }
                    .distinct()
            } else {
                emptyList()
            }
        if (page == null || topArtists.isEmpty()) return page
        val resolved =
            coroutineScope {
                topArtists
                    .map { name ->
                        async {
                            val url =
                                runCatching { getRankingUseCase.resolveArtistAvatar(name) }
                                    .getOrNull()
                                    ?.takeIf { it.isNotBlank() }
                            url?.let { name to it }
                        }
                    }.awaitAll()
                    .filterNotNull()
                    .toMap()
            }
        return if (resolved.isEmpty()) {
            page
        } else {
            page.copy(
                entries =
                    page.entries.map { entry ->
                        val avatarUrl = resolved[entry.title]
                        if (avatarUrl != null) entry.copy(artworkUrl = avatarUrl) else entry
                    },
            )
        }
    }

    private fun preloadAssetsForCurrentState() {
        artworkJob?.cancel()
        val state = _uiState.value
        val urlsToLoad = assetPreloader.collectArtworkUrls(state)
        if (urlsToLoad.isEmpty()) {
            _uiState.update {
                it.copy(
                    artworksLoading = false,
                    coverPalette = AccentColorExtractor.fallback,
                )
            }
            return
        }

        val heroUrl = state.heroArtworkUrl
        _uiState.update { it.copy(artworksLoading = true) }
        artworkJob =
            viewModelScope.launch {
                val assets = assetPreloader.preload(urls = urlsToLoad, heroUrl = heroUrl)
                _uiState.update { current ->
                    current.copy(
                        preloadedArtworks = current.preloadedArtworks + assets.artworks,
                        coverPalette = assets.coverPalette,
                        artworksLoading = false,
                    )
                }
            }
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
