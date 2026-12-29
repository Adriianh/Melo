@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.AccentSource
import com.github.adriianh.core.domain.model.ThemeMode
import com.github.adriianh.core.domain.network.NetworkMonitor
import com.github.adriianh.core.domain.repository.OfflineRepository
import com.github.adriianh.core.domain.usecase.settings.GetSettingsUseCase
import com.github.adriianh.core.domain.usecase.settings.UpdateSettingsUseCase
import com.github.adriianh.melo.app.AppBanners
import com.github.adriianh.melo.app.AppNavigationHost
import com.github.adriianh.melo.app.AppOverlayState
import com.github.adriianh.melo.app.AppOverlaysHost
import com.github.adriianh.melo.app.AppUpdateEffects
import com.github.adriianh.melo.app.rememberAppState
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.app_offline_disabled_snackbar
import com.github.adriianh.melo.resources.common_action_undo
import com.github.adriianh.melo.resources.sidebar_drop_added_many_to_playlist
import com.github.adriianh.melo.resources.sidebar_drop_added_to_playlist
import com.github.adriianh.melo.resources.sidebar_drop_already_in_playlist
import com.github.adriianh.melo.resources.sidebar_drop_failed
import com.github.adriianh.melo.resources.sidebar_liked_music
import com.github.adriianh.melo.theme.MeloTheme
import com.github.adriianh.melo.theme.resolveDarkTheme
import com.github.adriianh.melo.theme.toAccentColor
import com.github.adriianh.melo.ui.AdaptiveScaffold
import com.github.adriianh.melo.ui.LocalSelectionMode
import com.github.adriianh.melo.ui.SidebarDropResult
import com.github.adriianh.melo.ui.SidebarViewModel
import com.github.adriianh.melo.ui.components.drag.LocalTrackDragController
import com.github.adriianh.melo.ui.components.drag.MobileDragPlaylistDock
import com.github.adriianh.melo.ui.components.drag.TrackDragController
import com.github.adriianh.melo.ui.components.drag.TrackDragGhostOverlay
import com.github.adriianh.melo.ui.components.feedback.LocalBannerTopInset
import com.github.adriianh.melo.ui.components.feedback.LocalMeloSnackbar
import com.github.adriianh.melo.ui.components.feedback.MeloSplashScreen
import com.github.adriianh.melo.ui.components.layout.BackgroundLayerHost
import com.github.adriianh.melo.ui.components.layout.LocalCurrentArtworkUrl
import com.github.adriianh.melo.ui.dock.DockInsetsHolder
import com.github.adriianh.melo.ui.dock.LocalAppAccent
import com.github.adriianh.melo.ui.dock.LocalDockInsets
import com.github.adriianh.melo.ui.dock.LocalDockInsetsHolder
import com.github.adriianh.melo.ui.i18n.ProvideAppLocale
import com.github.adriianh.melo.ui.i18n.UiText
import com.github.adriianh.melo.ui.login.LoginViewModel
import com.github.adriianh.melo.ui.navigation.MainTab
import com.github.adriianh.melo.ui.navigation.ScreenRoute
import com.github.adriianh.melo.ui.player.PlayerViewModel
import com.github.adriianh.melo.ui.playlist.merge.LocalPlaylistBatchSelection
import com.github.adriianh.melo.ui.playlist.merge.MergeReviewViewModel
import com.github.adriianh.melo.ui.playlist.merge.PlaylistBatchSelectionController
import com.github.adriianh.melo.ui.resolveSidebarGlowFactor
import com.github.adriianh.melo.ui.settings.LocalHasAvailableUpdate
import com.github.adriianh.melo.ui.settings.SettingsCategory
import com.github.adriianh.melo.ui.settings.UpdateViewModel
import com.github.adriianh.melo.ui.settings.appearance.AppearanceViewModel
import com.github.adriianh.melo.ui.settings.hasAvailableUpdate
import com.github.adriianh.melo.ui.share.LocalOnOpenShare
import com.github.adriianh.melo.ui.share.ShareViewModel
import com.github.adriianh.melo.ui.sidebar.SIDEBAR_LIKED_MUSIC_ID
import com.github.adriianh.melo.util.LocalAnimationClock
import com.github.adriianh.melo.util.SharedAnimationClock
import com.github.adriianh.melo.util.SharedAnimationClockDriver
import com.github.adriianh.melo.util.isCommandPaletteToggleKey
import com.github.adriianh.melo.util.isSidebarToggleKey
import com.github.adriianh.melo.util.rememberMeloWindowSizeClass
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Duration.Companion.milliseconds

@Composable
expect fun InitImageLoader()

@Composable
fun App(
    titleBar: @Composable () -> Unit = {},
    paletteToggleTick: Int = 0,
    sidebarToggleTick: Int = 0,
) {
    InitImageLoader()

    val playerViewModel: PlayerViewModel = koinViewModel()
    val loginViewModel: LoginViewModel = koinViewModel()
    val updateViewModel: UpdateViewModel = koinViewModel()
    val sidebarViewModel: SidebarViewModel = koinViewModel()
    val mergeReviewViewModel: MergeReviewViewModel = koinViewModel()
    val shareViewModel: ShareViewModel = koinViewModel()
    val appearanceViewModel: AppearanceViewModel = koinViewModel()
    val getSettingsUseCase: GetSettingsUseCase = koinInject()
    val updateSettingsUseCase: UpdateSettingsUseCase = koinInject()
    val offlineRepository: OfflineRepository = koinInject()
    val networkMonitor: NetworkMonitor = koinInject()
    val coroutineScope = rememberCoroutineScope()

    val isOnline by networkMonitor.isOnline.collectAsState()
    val accentPalette by playerViewModel.accentPalette.collectAsState()
    val hasTrack by remember(playerViewModel) {
        playerViewModel.playbackState
            .map { it.currentTrack != null }
            .distinctUntilChanged()
    }.collectAsState(initial = playerViewModel.playbackState.value.currentTrack != null)
    val initialTrack = playerViewModel.playbackState.value.currentTrack
    val initialArtworkUrl = initialTrack?.artworkUrl
    val currentArtworkUrl by remember(playerViewModel) {
        playerViewModel.playbackState
            .map { it.currentTrack?.artworkUrl }
            .distinctUntilChanged()
    }.collectAsState(initial = initialArtworkUrl)
    val isPlaying by remember(playerViewModel) {
        playerViewModel.playbackState
            .map { it.isPlaying }
            .distinctUntilChanged()
    }.collectAsState(initial = playerViewModel.playbackState.value.isPlaying)
    val settings by getSettingsUseCase().collectAsState()
    val loginState by loginViewModel.uiState.collectAsState()
    val isOfflineMode = settings.offlineMode || !isOnline
    val updateState by updateViewModel.uiState.collectAsState()
    val postUpdateRelease by updateViewModel.postUpdateRelease.collectAsState()
    var dismissedUpdateVersion by rememberSaveable { mutableStateOf<String?>(null) }

    AppUpdateEffects(
        settings = settings,
        isOfflineMode = isOfflineMode,
        updateSettingsUseCase = updateSettingsUseCase,
        updateViewModel = updateViewModel,
    )

    val isSystemDark = isSystemInDarkTheme()
    val isDarkTheme = settings.themeMode.resolveDarkTheme(isSystemDark)
    val appearanceUiState by appearanceViewModel.uiState.collectAsState()
    val windowSizeClass = rememberMeloWindowSizeClass()
    val appState = rememberAppState()
    val appearanceState =
        if (appState.showSettingsSheet && appearanceUiState.isPeekingApp) {
            appearanceUiState.activePreviewState
        } else {
            settings.resolvedAppearance()
        }
    val themeAccent = remember(settings.theme) { settings.theme.toAccentColor() }
    val savedAccent: Color? =
        remember(settings.lastAccentColor) {
            settings.lastAccentColor?.let { Color(it.toULong()) }
        }
    val runtimeAccent =
        when {
            hasTrack -> accentPalette.dominant
            savedAccent != null -> savedAccent
            else -> themeAccent
        }
    val finalAccent =
        when (val source = appearanceState.accentSource) {
            AccentSource.AutoFromCover -> runtimeAccent
            is AccentSource.FixedColor -> Color(source.argb)
        }

    val onToggleTheme: () -> Unit =
        remember(coroutineScope, updateSettingsUseCase, isSystemDark) {
            {
                coroutineScope.launch {
                    updateSettingsUseCase { current ->
                        val nextMode =
                            when (current.themeMode) {
                                ThemeMode.SYSTEM -> if (isSystemDark) ThemeMode.LIGHT else ThemeMode.DARK
                                ThemeMode.LIGHT -> ThemeMode.DARK
                                ThemeMode.DARK -> ThemeMode.LIGHT
                            }
                        current.copy(themeMode = nextMode)
                    }
                }
            }
        }

    LaunchedEffect(paletteToggleTick) {
        if (paletteToggleTick > 0 && !windowSizeClass.isCompact) {
            appState.showCommandPalette = !appState.showCommandPalette
        }
    }
    LaunchedEffect(windowSizeClass.isCompact) {
        if (windowSizeClass.isCompact && appState.showCommandPalette) {
            appState.showCommandPalette = false
        }
    }
    LaunchedEffect(appState.showSettingsSheet) {
        if (appState.showSettingsSheet) {
            loginViewModel.loadProfiles()
        }
    }

    ProvideAppLocale(appLanguage = settings.appLanguage) {
        MeloTheme(
            state = appearanceState,
            runtimeAccent = runtimeAccent,
            isDarkTheme = isDarkTheme,
        ) {
            val focusManager = LocalFocusManager.current
            val keyboardController = LocalSoftwareKeyboardController.current

            LaunchedEffect(appState.isNowPlayingExpanded) {
                if (appState.isNowPlayingExpanded) {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                }
            }

            var showSplash by remember { mutableStateOf(true) }
            LaunchedEffect(Unit) {
                delay(750.milliseconds)
                showSplash = false
            }

            if (showSplash) {
                MeloSplashScreen(accentColor = finalAccent, modifier = Modifier.fillMaxSize())
                return@MeloTheme
            }

            val animationClock = remember { SharedAnimationClock() }
            SharedAnimationClockDriver(clock = animationClock)

            val playlistBatchSelection =
                remember(mergeReviewViewModel, loginState.isLoggedIn) {
                    PlaylistBatchSelectionController(
                        onOpenMergeReview = { refs ->
                            mergeReviewViewModel.openWithPlaylistRefs(
                                refs = refs,
                                canCreateRemote = loginState.isLoggedIn,
                            )
                        },
                    )
                }

            val trackDragController =
                remember(
                    sidebarViewModel,
                    mergeReviewViewModel,
                    playlistBatchSelection,
                    loginState.isLoggedIn,
                    coroutineScope,
                    appState.snackbarState,
                    finalAccent,
                ) {
                    lateinit var controllerRef: TrackDragController
                    controllerRef =
                        TrackDragController(
                            onDrop = { payload, target ->
                                if (payload.isCollectionDrag) {
                                    val targetRef = target.toSelectedPlaylistRef()
                                    val mergedRefs =
                                        buildList {
                                            add(targetRef)
                                            payload.collections.forEach { ref ->
                                                if (ref.id != targetRef.id) add(ref)
                                            }
                                        }
                                    if (mergedRefs.size > 1) {
                                        if (payload.clearSelectionAfterDrop) {
                                            playlistBatchSelection.clear()
                                        }
                                        mergeReviewViewModel.openWithPlaylistRefs(
                                            refs = mergedRefs,
                                            canCreateRemote = loginState.isLoggedIn,
                                        )
                                    }
                                    return@TrackDragController
                                }
                                if (payload.tracks.isEmpty()) return@TrackDragController
                                coroutineScope.launch {
                                    when (
                                        val result =
                                            sidebarViewModel.dropTracksOnPlaylist(
                                                target.id,
                                                target.title,
                                                payload.tracks,
                                            )
                                    ) {
                                        is SidebarDropResult.Added -> {
                                            if (payload.clearSelectionAfterDrop) {
                                                controllerRef.onClearBatchSelection?.invoke()
                                            }
                                            val msg =
                                                if (result.addedCount > 1) {
                                                    UiText.Resource(
                                                        Res.string.sidebar_drop_added_many_to_playlist,
                                                        listOf(result.addedCount, result.targetTitle),
                                                    )
                                                } else {
                                                    UiText.Resource(
                                                        Res.string.sidebar_drop_added_to_playlist,
                                                        listOf(result.targetTitle),
                                                    )
                                                }
                                            appState.snackbarState.show(
                                                msg = msg,
                                                action =
                                                    result.undo?.let {
                                                        UiText.Resource(Res.string.common_action_undo)
                                                    },
                                                actionColor = finalAccent,
                                                onAction = result.undo,
                                            )
                                        }

                                        is SidebarDropResult.AlreadyPresent ->
                                            appState.snackbarState.show(
                                                msg =
                                                    UiText.Resource(
                                                        Res.string.sidebar_drop_already_in_playlist,
                                                        listOf(result.targetTitle),
                                                    ),
                                            )

                                        is SidebarDropResult.Failed ->
                                            appState.snackbarState.show(
                                                msg =
                                                    UiText.Resource(
                                                        Res.string.sidebar_drop_failed,
                                                        listOf(result.targetTitle),
                                                    ),
                                            )
                                    }
                                }
                            },
                        )
                    controllerRef
                }

            val dockInsetsHolder = remember { DockInsetsHolder() }

            CompositionLocalProvider(
                LocalMeloSnackbar provides appState.snackbarState,
                LocalSelectionMode provides appState.isSelectionMode,
                LocalHasAvailableUpdate provides updateState.hasAvailableUpdate(),
                LocalAnimationClock provides animationClock,
                LocalTrackDragController provides trackDragController,
                LocalPlaylistBatchSelection provides playlistBatchSelection,
                LocalDockInsetsHolder provides dockInsetsHolder,
                LocalDockInsets provides dockInsetsHolder.insets,
                LocalAppAccent provides themeAccent,
                LocalCurrentArtworkUrl provides currentArtworkUrl,
                LocalOnOpenShare provides shareViewModel::open,
            ) {
                BackgroundLayerHost(
                    accentColor = finalAccent,
                    modifier = Modifier.fillMaxSize(),
                    appearance = appearanceState,
                    artworkUrl = currentArtworkUrl,
                    enabled = appState.isAmbientCanvasEnabled,
                    animateOrbs = settings.ambientMotion && isPlaying,
                ) {
                    var localSidebarToggleTick by remember { mutableIntStateOf(0) }
                    val likedMusicLabel = stringResource(Res.string.sidebar_liked_music)
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .onPreviewKeyEvent { event ->
                                    when {
                                        !windowSizeClass.isCompact && isCommandPaletteToggleKey(event) -> {
                                            appState.showCommandPalette = !appState.showCommandPalette
                                            true
                                        }
                                        !windowSizeClass.isCompact && isSidebarToggleKey(event) -> {
                                            localSidebarToggleTick++
                                            true
                                        }
                                        else -> false
                                    }
                                },
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            titleBar()
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                AdaptiveScaffold(
                                    selectedTab = appState.selectedTab,
                                    isSelectionMode =
                                        appState.isSelectionMode.value || playlistBatchSelection.isSelectionMode,
                                    onTabSelected = appState::selectTab,
                                    onOpenNowPlaying = { appState.isNowPlayingExpanded = true },
                                    onOpenSettings = { appState.openSettings() },
                                    onOpenAccountSettings = {
                                        appState.openSettings(category = SettingsCategory.ACCOUNT)
                                    },
                                    onOpenStatistics = { appState.selectTab(MainTab.STATISTICS) },
                                    onOpenLogin = { appState.showLoginDialog = true },
                                    onLogout = loginViewModel::logout,
                                    onOpenCommandPalette = { appState.showCommandPalette = true },
                                    onCreatePlaylist = { appState.openCreatePlaylistDialog() },
                                    onEditPlaylist = appState::openEditPlaylistDialog,
                                    onOpenLikedMusic = {
                                        if (!settings.sessionCookies.isNullOrBlank()) {
                                            appState.navigateTo(
                                                ScreenRoute.Playlist(
                                                    id = SIDEBAR_LIKED_MUSIC_ID,
                                                    title = likedMusicLabel,
                                                ),
                                            )
                                        } else {
                                            appState.selectTab(MainTab.LIBRARY)
                                        }
                                    },
                                    onPlaylistClick = { id, title, artwork, author ->
                                        appState.navigateTo(ScreenRoute.Playlist(id, title, artwork, author))
                                    },
                                    onAlbumClick = { id -> appState.navigateTo(ScreenRoute.Album(id)) },
                                    onArtistClick = { id -> appState.navigateTo(ScreenRoute.Artist(id)) },
                                    isDarkTheme = isDarkTheme,
                                    reduceMotion = settings.reduceMotion,
                                    sidebarToggleTick = sidebarToggleTick + localSidebarToggleTick,
                                    hasTrack = hasTrack,
                                    isNowPlayingExpanded = appState.isNowPlayingExpanded,
                                    compactDockUnified = settings.compactDockUnified,
                                    dockGlowFactor = settings.resolveSidebarGlowFactor(),
                                    currentDestinationKey = appState.currentScreen,
                                    onToggleTheme = onToggleTheme,
                                ) { _, paddingValues ->
                                    Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                                        var bannerHeightPx by remember { mutableIntStateOf(0) }
                                        val bannerTopDp = with(LocalDensity.current) { bannerHeightPx.toDp() }
                                        val usesFullBleedBannerInset =
                                            appState.isDetailScreen ||
                                                appState.currentScreen == ScreenRoute.Search
                                        val contentTopPadding = if (usesFullBleedBannerInset) 0.dp else bannerTopDp

                                        CompositionLocalProvider(LocalBannerTopInset provides bannerTopDp) {
                                            Box(
                                                modifier =
                                                    Modifier
                                                        .fillMaxSize()
                                                        .padding(top = contentTopPadding),
                                            ) {
                                                AppNavigationHost(
                                                    currentScreen = appState.currentScreen,
                                                    isCompact = windowSizeClass.isCompact,
                                                    paddingValues = paddingValues,
                                                    appState = appState,
                                                    settings = settings,
                                                )
                                            }
                                        }

                                        Column(
                                            modifier =
                                                Modifier
                                                    .align(Alignment.TopCenter)
                                                    .fillMaxWidth()
                                                    .onSizeChanged { bannerHeightPx = it.height },
                                        ) {
                                            AppBanners(
                                                isOfflineMode = isOfflineMode,
                                                isManualOffline = settings.offlineMode,
                                                updateState = updateState,
                                                dismissedUpdateVersion = dismissedUpdateVersion,
                                                onDisableManualOffline = {
                                                    coroutineScope.launch {
                                                        updateSettingsUseCase { it.copy(offlineMode = false) }
                                                        appState.snackbarState.show(
                                                            UiText.Resource(Res.string.app_offline_disabled_snackbar),
                                                        )
                                                    }
                                                },
                                                onRetryNetwork = {
                                                    coroutineScope.launch { networkMonitor.checkNow() }
                                                },
                                                onOpenSettingsForUpdate = {
                                                    appState.openSettings(category = SettingsCategory.UPDATES)
                                                },
                                                onDismissUpdateBanner = { version -> dismissedUpdateVersion = version },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        AppOverlaysHost(
                            titleBar = titleBar,
                            appState = appState,
                            overlayState =
                                AppOverlayState(
                                    settings = settings,
                                    loginState = loginState,
                                    updateState = updateState,
                                    postUpdateRelease = postUpdateRelease,
                                    isDarkTheme = isDarkTheme,
                                    isOfflineMode = isOfflineMode,
                                    hasTrack = hasTrack,
                                    isPlaying = isPlaying,
                                    isCompact = windowSizeClass.isCompact,
                                ),
                            coroutineScope = coroutineScope,
                            playerViewModel = playerViewModel,
                            loginViewModel = loginViewModel,
                            updateViewModel = updateViewModel,
                            appearanceViewModel = appearanceViewModel,
                            updateSettingsUseCase = updateSettingsUseCase,
                            offlineRepository = offlineRepository,
                            onToggleTheme = onToggleTheme,
                            onToggleSidebar = { localSidebarToggleTick++ },
                        )

                        MobileDragPlaylistDock(
                            controller = trackDragController,
                            sidebarViewModel = sidebarViewModel,
                            visible = windowSizeClass.isCompact && trackDragController.state.isDragging,
                        )

                        TrackDragGhostOverlay(controller = trackDragController)
                    }
                }
            }
        }
    }
}
