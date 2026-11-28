@file:Suppress(
    "FunctionNaming",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import com.github.adriianh.core.domain.model.NowPlayingBlurIntensity
import com.github.adriianh.core.domain.model.ThemeMode
import com.github.adriianh.core.domain.model.update.UpdateChannel
import com.github.adriianh.core.domain.model.update.UpdateState
import com.github.adriianh.core.domain.network.NetworkMonitor
import com.github.adriianh.core.domain.repository.OfflineRepository
import com.github.adriianh.core.domain.usecase.settings.GetSettingsUseCase
import com.github.adriianh.core.domain.usecase.settings.UpdateSettingsUseCase
import com.github.adriianh.core.util.MeloVersion
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.app_cache_cleared_snackbar
import com.github.adriianh.melo.resources.app_offline_disabled_snackbar
import com.github.adriianh.melo.resources.app_update_action
import com.github.adriianh.melo.resources.app_update_available_banner
import com.github.adriianh.melo.theme.MeloTheme
import com.github.adriianh.melo.theme.resolveDarkTheme
import com.github.adriianh.melo.theme.toAccentColor
import com.github.adriianh.melo.ui.AdaptiveScaffold
import com.github.adriianh.melo.ui.LocalSelectionMode
import com.github.adriianh.melo.ui.components.feedback.LocalMeloSnackbar
import com.github.adriianh.melo.ui.components.feedback.MeloBanner
import com.github.adriianh.melo.ui.components.feedback.MeloSnackbarHost
import com.github.adriianh.melo.ui.components.feedback.MeloSnackbarState
import com.github.adriianh.melo.ui.components.feedback.MeloSplashScreen
import com.github.adriianh.melo.ui.components.feedback.OfflineModeBanner
import com.github.adriianh.melo.ui.components.layout.AmbientCanvas
import com.github.adriianh.melo.ui.detail.AlbumDetailScreen
import com.github.adriianh.melo.ui.detail.ArtistDetailScreen
import com.github.adriianh.melo.ui.detail.PlaylistDetailScreen
import com.github.adriianh.melo.ui.home.HomeScreen
import com.github.adriianh.melo.ui.i18n.ProvideAppLocale
import com.github.adriianh.melo.ui.i18n.UiText
import com.github.adriianh.melo.ui.library.LibraryScreen
import com.github.adriianh.melo.ui.login.LoginDialog
import com.github.adriianh.melo.ui.login.LoginViewModel
import com.github.adriianh.melo.ui.navigation.MainTab
import com.github.adriianh.melo.ui.navigation.ScreenRoute
import com.github.adriianh.melo.ui.palette.CommandPaletteHost
import com.github.adriianh.melo.ui.player.NowPlayingScreen
import com.github.adriianh.melo.ui.player.PlayerViewModel
import com.github.adriianh.melo.ui.player.components.NowPlayingLyricsConfig
import com.github.adriianh.melo.ui.search.SearchScreen
import com.github.adriianh.melo.ui.settings.ChangelogDialog
import com.github.adriianh.melo.ui.settings.LocalHasAvailableUpdate
import com.github.adriianh.melo.ui.settings.SettingsActions
import com.github.adriianh.melo.ui.settings.SettingsCategory
import com.github.adriianh.melo.ui.settings.SettingsModal
import com.github.adriianh.melo.ui.settings.UpdateViewModel
import com.github.adriianh.melo.ui.settings.hasAvailableUpdate
import com.github.adriianh.melo.util.LocalAnimationClock
import com.github.adriianh.melo.util.MeloMotion
import com.github.adriianh.melo.util.SharedAnimationClock
import com.github.adriianh.melo.util.SharedAnimationClockDriver
import com.github.adriianh.melo.util.isCommandPaletteToggleKey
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
) {
    InitImageLoader()

    val playerViewModel: PlayerViewModel = koinViewModel()
    val loginViewModel: LoginViewModel = koinViewModel()
    val updateViewModel: UpdateViewModel = koinViewModel()
    val getSettingsUseCase: GetSettingsUseCase = koinInject()
    val updateSettingsUseCase: UpdateSettingsUseCase = koinInject()
    val offlineRepository: OfflineRepository = koinInject()
    val networkMonitor: NetworkMonitor = koinInject()
    val isOnline by networkMonitor.isOnline.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    val accentPalette by playerViewModel.accentPalette.collectAsState()
    val hasTrack by remember(playerViewModel) {
        playerViewModel.playbackState
            .map { it.currentTrack != null }
            .distinctUntilChanged()
    }.collectAsState(initial = playerViewModel.playbackState.value.currentTrack != null)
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

    LaunchedEffect(settings.lastSeenVersion, settings.pendingPostUpdateVersion, isOfflineMode) {
        val lastSeen = settings.lastSeenVersion
        val pendingVersion = settings.pendingPostUpdateVersion
        if (lastSeen == null) {
            updateSettingsUseCase { current ->
                current.copy(
                    lastSeenVersion = MeloVersion.CURRENT,
                    pendingPostUpdateVersion = null,
                )
            }
        } else if (lastSeen != MeloVersion.CURRENT) {
            if (pendingVersion != null && !isOfflineMode) {
                updateViewModel.loadInstalledChangelog(
                    version = MeloVersion.CURRENT,
                    channel = settings.updateChannel,
                )
            } else if (pendingVersion == null) {
                updateSettingsUseCase { current ->
                    current.copy(lastSeenVersion = MeloVersion.CURRENT)
                }
            }
        } else if (pendingVersion != null) {
            updateSettingsUseCase { current ->
                current.copy(pendingPostUpdateVersion = null)
            }
        }
    }

    LaunchedEffect(settings.autoCheckUpdates, settings.updateChannel) {
        if (settings.autoCheckUpdates) {
            delay(4000.milliseconds)
            updateViewModel.checkForUpdates(settings.updateChannel)
        }
    }
    val isSystemDark = isSystemInDarkTheme()
    val isDarkTheme = settings.themeMode.resolveDarkTheme(isSystemDark)
    val themeAccent = remember(settings.theme) { settings.theme.toAccentColor() }
    val savedAccent: Color? =
        remember(settings.lastAccentColor) {
            settings.lastAccentColor?.let { Color(it.toULong()) }
        }
    val finalAccent =
        when {
            settings.dynamicColor && hasTrack -> accentPalette.dominant
            settings.dynamicColor && savedAccent != null -> savedAccent
            else -> themeAccent
        }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var settingsInitialCategory by remember { mutableStateOf<SettingsCategory?>(null) }
    var highlightedSettingId by remember { mutableStateOf<String?>(null) }
    var showCommandPalette by remember { mutableStateOf(false) }
    val windowSizeClass = rememberMeloWindowSizeClass()
    val snackbarState = remember { MeloSnackbarState() }
    var selectedTab by remember { mutableStateOf(MainTab.HOME) }
    var showLoginDialog by remember { mutableStateOf(false) }
    var isNowPlayingExpanded by remember { mutableStateOf(false) }
    val isSelectionMode = remember { mutableStateOf(false) }
    var navigationStack by remember { mutableStateOf(listOf<ScreenRoute>(ScreenRoute.Home)) }

    LaunchedEffect(paletteToggleTick) {
        if (paletteToggleTick > 0 && !windowSizeClass.isCompact) {
            showCommandPalette = !showCommandPalette
        }
    }

    LaunchedEffect(windowSizeClass.isCompact) {
        if (windowSizeClass.isCompact && showCommandPalette) {
            showCommandPalette = false
        }
    }

    LaunchedEffect(showSettingsSheet) {
        if (showSettingsSheet) {
            loginViewModel.loadProfiles()
        }
    }

    ProvideAppLocale(appLanguage = settings.appLanguage) {
        MeloTheme(
            accentColor = finalAccent,
            isDarkTheme = isDarkTheme,
            reduceTransparency = settings.reduceTransparency,
        ) {
            val focusManager = LocalFocusManager.current
            val keyboardController = LocalSoftwareKeyboardController.current

            LaunchedEffect(isNowPlayingExpanded) {
                if (isNowPlayingExpanded) {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                }
            }

            val currentScreen = navigationStack.lastOrNull() ?: ScreenRoute.Home

            fun navigateTo(destination: ScreenRoute) {
                navigationStack = navigationStack + destination
            }

            fun navigateBack() {
                if (navigationStack.size > 1) {
                    navigationStack = navigationStack.dropLast(1)
                }
            }

            val isDetailScreen =
                currentScreen is ScreenRoute.Album ||
                    currentScreen is ScreenRoute.Playlist ||
                    currentScreen is ScreenRoute.Artist
            val isAmbientCanvasEnabled = !isDetailScreen && !isNowPlayingExpanded

            var showSplash by remember { mutableStateOf(true) }
            LaunchedEffect(Unit) {
                delay(750.milliseconds)
                showSplash = false
            }

            if (!showSplash) {
                val animationClock = remember { SharedAnimationClock() }
                SharedAnimationClockDriver(clock = animationClock)

                CompositionLocalProvider(
                    LocalMeloSnackbar provides snackbarState,
                    LocalSelectionMode provides isSelectionMode,
                    LocalHasAvailableUpdate provides updateState.hasAvailableUpdate(),
                    LocalAnimationClock provides animationClock,
                ) {
                    AmbientCanvas(
                        accentColor = finalAccent,
                        modifier = Modifier.fillMaxSize(),
                        enabled = isAmbientCanvasEnabled,
                        animate = settings.ambientMotion && isPlaying,
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .onPreviewKeyEvent { event ->
                                        if (!windowSizeClass.isCompact && isCommandPaletteToggleKey(event)) {
                                            showCommandPalette = !showCommandPalette
                                            true
                                        } else {
                                            false
                                        }
                                    },
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                titleBar()
                                Box(
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .fillMaxWidth(),
                                ) {
                                    AdaptiveScaffold(
                                        selectedTab = selectedTab,
                                        isSelectionMode = isSelectionMode.value,
                                        onTabSelected = { tab ->
                                            selectedTab = tab
                                            navigationStack =
                                                when (tab) {
                                                    MainTab.HOME -> listOf(ScreenRoute.Home)
                                                    MainTab.SEARCH -> listOf(ScreenRoute.Search)
                                                    MainTab.LIBRARY -> listOf(ScreenRoute.Library)
                                                }
                                        },
                                        onOpenNowPlaying = { isNowPlayingExpanded = true },
                                        onOpenSettings = { showSettingsSheet = true },
                                        onPlaylistClick = { id, title, artwork, author ->
                                            navigateTo(ScreenRoute.Playlist(id, title, artwork, author))
                                        },
                                        onAlbumClick = { id ->
                                            navigateTo(ScreenRoute.Album(id))
                                        },
                                        onArtistClick = { id ->
                                            navigateTo(ScreenRoute.Artist(id))
                                        },
                                        isDarkTheme = isDarkTheme,
                                        onToggleTheme = {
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
                                        },
                                    ) { _, paddingValues ->
                                        Column(
                                            modifier =
                                                Modifier
                                                    .fillMaxSize()
                                                    .statusBarsPadding(),
                                        ) {
                                            OfflineModeBanner(
                                                visible = isOfflineMode,
                                                isManualOffline = settings.offlineMode,
                                                onDisableManual = {
                                                    coroutineScope.launch {
                                                        updateSettingsUseCase { current ->
                                                            current.copy(offlineMode = false)
                                                        }
                                                        snackbarState.show(
                                                            UiText.Resource(Res.string.app_offline_disabled_snackbar),
                                                        )
                                                    }
                                                },
                                                onRetry = {
                                                    coroutineScope.launch {
                                                        networkMonitor.checkNow()
                                                    }
                                                },
                                            )

                                            val currentUpdate = updateState
                                            val availableUpdate = currentUpdate as? UpdateState.UpdateAvailable
                                            MeloBanner(
                                                visible =
                                                    availableUpdate != null &&
                                                        availableUpdate.release.version != dismissedUpdateVersion,
                                                title =
                                                    availableUpdate?.let { update ->
                                                        val channelTag =
                                                            if (
                                                                update.release.channel == UpdateChannel.NIGHTLY
                                                            ) {
                                                                " (Nightly)"
                                                            } else {
                                                                ""
                                                            }
                                                        stringResource(
                                                            Res.string.app_update_available_banner,
                                                            update.release.version,
                                                            channelTag,
                                                        )
                                                    } ?: "",
                                                icon = Icons.Default.SystemUpdate,
                                                actionLabel = stringResource(Res.string.app_update_action),
                                                onAction = { showSettingsSheet = true },
                                                onDismiss = {
                                                    availableUpdate?.let {
                                                        dismissedUpdateVersion = it.release.version
                                                    }
                                                },
                                            )

                                            Box(
                                                modifier =
                                                    Modifier
                                                        .weight(1f)
                                                        .fillMaxWidth(),
                                            ) {
                                                when (currentScreen) {
                                                    ScreenRoute.Home ->
                                                        HomeScreen(
                                                            onAlbumClick = { id, title, artwork, author ->
                                                                navigateTo(
                                                                    ScreenRoute.Album(
                                                                        id,
                                                                        title,
                                                                        artwork,
                                                                        author,
                                                                    ),
                                                                )
                                                            },
                                                            onPlaylistClick = { id, title, artwork, author ->
                                                                navigateTo(
                                                                    ScreenRoute.Playlist(
                                                                        id,
                                                                        title,
                                                                        artwork,
                                                                        author,
                                                                    ),
                                                                )
                                                            },
                                                            onArtistClick = { id ->
                                                                navigateTo(
                                                                    ScreenRoute.Artist(
                                                                        id,
                                                                    ),
                                                                )
                                                            },
                                                            onOpenSettings = { showSettingsSheet = true },
                                                            paddingValues = paddingValues,
                                                        )

                                                    ScreenRoute.Search ->
                                                        SearchScreen(
                                                            onAlbumClick = { id ->
                                                                navigateTo(
                                                                    ScreenRoute.Album(
                                                                        id,
                                                                    ),
                                                                )
                                                            },
                                                            onAlbumWithArtistClick = { album, artist ->
                                                                navigateTo(
                                                                    ScreenRoute.Album(
                                                                        id = album,
                                                                        title = album,
                                                                        author = artist,
                                                                    ),
                                                                )
                                                            },
                                                            onPlaylistClick = { id, title, artwork, author ->
                                                                navigateTo(
                                                                    ScreenRoute.Playlist(
                                                                        id,
                                                                        title,
                                                                        artwork,
                                                                        author,
                                                                    ),
                                                                )
                                                            },
                                                            onArtistClick = { id ->
                                                                navigateTo(
                                                                    ScreenRoute.Artist(
                                                                        id,
                                                                    ),
                                                                )
                                                            },
                                                            onOpenSettings = { showSettingsSheet = true },
                                                            onOpenCompactPalette =
                                                                if (windowSizeClass.isCompact) {
                                                                    { showCommandPalette = true }
                                                                } else {
                                                                    null
                                                                },
                                                            paddingValues = paddingValues,
                                                        )

                                                    ScreenRoute.Library ->
                                                        LibraryScreen(
                                                            onOpenSettings = { showSettingsSheet = true },
                                                            onAlbumClick = { id, title, artwork, author ->
                                                                navigateTo(
                                                                    ScreenRoute.Album(
                                                                        id,
                                                                        title,
                                                                        artwork,
                                                                        author,
                                                                    ),
                                                                )
                                                            },
                                                            onPlaylistClick = { id, title, artwork, author ->
                                                                navigateTo(
                                                                    ScreenRoute.Playlist(
                                                                        id,
                                                                        title,
                                                                        artwork,
                                                                        author,
                                                                    ),
                                                                )
                                                            },
                                                            onArtistClick = { id, name, artwork ->
                                                                navigateTo(
                                                                    ScreenRoute.Artist(
                                                                        id = id,
                                                                        name = name,
                                                                        artwork = artwork,
                                                                    ),
                                                                )
                                                            },
                                                            paddingValues = paddingValues,
                                                        )

                                                    is ScreenRoute.Album ->
                                                        AlbumDetailScreen(
                                                            albumId = currentScreen.id,
                                                            initialTitle = currentScreen.title,
                                                            initialArtwork = currentScreen.artwork,
                                                            initialAuthor = currentScreen.author,
                                                            bottomPadding = paddingValues,
                                                            onBack = ::navigateBack,
                                                            onArtistClick = { id ->
                                                                navigateTo(
                                                                    ScreenRoute.Artist(
                                                                        id = id,
                                                                        name = id,
                                                                    ),
                                                                )
                                                            },
                                                            onAlbumClick = { id ->
                                                                navigateTo(
                                                                    ScreenRoute.Album(
                                                                        id,
                                                                    ),
                                                                )
                                                            },
                                                        )

                                                    is ScreenRoute.Playlist ->
                                                        PlaylistDetailScreen(
                                                            playlistId = currentScreen.id,
                                                            initialTitle = currentScreen.title,
                                                            initialArtwork = currentScreen.artwork,
                                                            initialAuthor = currentScreen.author,
                                                            bottomPadding = paddingValues,
                                                            onBack = ::navigateBack,
                                                            onArtistClick = { id ->
                                                                navigateTo(
                                                                    ScreenRoute.Artist(
                                                                        id,
                                                                    ),
                                                                )
                                                            },
                                                            onAlbumClick = { id ->
                                                                navigateTo(
                                                                    ScreenRoute.Album(
                                                                        id,
                                                                    ),
                                                                )
                                                            },
                                                            onAlbumWithArtistClick = { album, artist ->
                                                                navigateTo(
                                                                    ScreenRoute.Album(
                                                                        id = album,
                                                                        title = album,
                                                                        author = artist,
                                                                    ),
                                                                )
                                                            },
                                                        )

                                                    is ScreenRoute.Artist ->
                                                        ArtistDetailScreen(
                                                            artistId = currentScreen.id,
                                                            initialName = currentScreen.name,
                                                            initialArtwork = currentScreen.artwork,
                                                            bottomPadding = paddingValues,
                                                            onBack = ::navigateBack,
                                                            onAlbumClick = { id, title, artwork, author ->
                                                                navigateTo(
                                                                    ScreenRoute.Album(
                                                                        id = id,
                                                                        title = title,
                                                                        artwork = artwork,
                                                                        author = author,
                                                                    ),
                                                                )
                                                            },
                                                            onArtistClick = { id ->
                                                                navigateTo(
                                                                    ScreenRoute.Artist(
                                                                        id,
                                                                    ),
                                                                )
                                                            },
                                                            onPlaylistClick = { id, title, artwork, author ->
                                                                navigateTo(
                                                                    ScreenRoute.Playlist(
                                                                        id,
                                                                        title,
                                                                        artwork,
                                                                        author,
                                                                    ),
                                                                )
                                                            },
                                                        )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            AnimatedVisibility(
                                visible = isNowPlayingExpanded,
                                enter =
                                    slideInVertically(
                                        initialOffsetY = { it },
                                        animationSpec = MeloMotion.slow(),
                                    ) +
                                        fadeIn(
                                            animationSpec = MeloMotion.medium(),
                                        ),
                                exit =
                                    slideOutVertically(
                                        targetOffsetY = { it },
                                        animationSpec = MeloMotion.slow(),
                                    ) +
                                        fadeOut(
                                            animationSpec = MeloMotion.medium(),
                                        ),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                NowPlayingScreen(
                                    titleBar = titleBar,
                                    blurEnabled = settings.nowPlayingBlur,
                                    blurIntensity = settings.nowPlayingBlurIntensity,
                                    backdropScrim = settings.nowPlayingBackdropScrim,
                                    reduceMotion = settings.reduceMotion,
                                    artworkCornerRadiusDp = settings.resolvedArtworkCornerRadiusDp(),
                                    initialPanel = settings.nowPlayingInitialPanel,
                                    showRemainingTime = settings.playerShowRemainingTime,
                                    onToggleShowRemainingTime = {
                                        coroutineScope.launch {
                                            updateSettingsUseCase { current ->
                                                current.copy(
                                                    playerShowRemainingTime = !current.playerShowRemainingTime,
                                                )
                                            }
                                        }
                                    },
                                    lyricsConfig =
                                        NowPlayingLyricsConfig(
                                            blurEnabled = settings.lyricsBlurEnabled,
                                            activeLineZoom = settings.lyricsActiveLineZoom,
                                            fontScaleFactor = settings.resolvedLyricsFontScale(),
                                            lineSpacingDp = settings.resolvedLyricsLineSpacingDp(),
                                            activeLineWeight = settings.lyricsActiveLineWeight,
                                            inactiveOpacity = settings.resolvedLyricsInactiveOpacity(),
                                            alignment = settings.lyricsAlignment,
                                            activeLineColor = settings.lyricsActiveLineColor,
                                            anchorPosition = settings.lyricsAnchorPosition,
                                            syncOffsetMs = settings.lyricsSyncOffsetMs,
                                            showSourceBadge = settings.lyricsShowSourceBadge,
                                            showInstrumentalBreaks = settings.lyricsShowInstrumentalBreaks,
                                            showCompactPreviewLine = settings.lyricsShowCompactPreviewLine,
                                            autoResumeDelayMs = settings.resolvedLyricsAutoResumeDelayMs(),
                                            keepSyncButtonOnIdle = settings.lyricsKeepSyncButtonOnIdle,
                                        ),
                                    idleHideDelayMs = settings.resolvedFullscreenIdleHideDelayMs(),
                                    keepScreenOn = settings.nowPlayingKeepScreenOn,
                                    onCollapse = { isNowPlayingExpanded = false },
                                    onArtistClick = { id ->
                                        isNowPlayingExpanded = false
                                        navigateTo(ScreenRoute.Artist(id))
                                    },
                                    onAlbumClick = { id ->
                                        isNowPlayingExpanded = false
                                        navigateTo(ScreenRoute.Album(id))
                                    },
                                    onAlbumWithArtistClick = { album, artist ->
                                        isNowPlayingExpanded = false
                                        navigateTo(
                                            ScreenRoute.Album(
                                                id = album,
                                                title = album,
                                                author = artist,
                                            ),
                                        )
                                    },
                                    onPlaylistClick = { id ->
                                        isNowPlayingExpanded = false
                                        navigateTo(ScreenRoute.Playlist(id))
                                    },
                                )
                            }

                            if (showLoginDialog) {
                                LoginDialog(
                                    viewModel = loginViewModel,
                                    onDismiss = { showLoginDialog = false },
                                )
                            } else {
                                postUpdateRelease?.let { release ->
                                    ChangelogDialog(
                                        release = release,
                                        isInstalledVersion = true,
                                        onDismiss = {
                                            updateViewModel.dismissPostUpdateChangelog()
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(
                                                        lastSeenVersion = MeloVersion.CURRENT,
                                                        pendingPostUpdateVersion = null,
                                                    )
                                                }
                                            }
                                        },
                                    )
                                }
                            }

                            if (showSettingsSheet) {
                                val settingsActions =
                                    SettingsActions(
                                        onAppLanguageSelected = { appLanguage ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(appLanguage = appLanguage)
                                                }
                                            }
                                        },
                                        onThemeModeSelected = { themeMode ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(themeMode = themeMode)
                                                }
                                            }
                                        },
                                        onThemePresetSelected = { preset ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(theme = preset)
                                                }
                                            }
                                        },
                                        onDynamicColorToggle = { enabled ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(dynamicColor = enabled)
                                                }
                                            }
                                        },
                                        onAmbientMotionToggle = { enabled ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(ambientMotion = enabled)
                                                }
                                            }
                                        },
                                        onNowPlayingBlurIntensitySelected = { intensity ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(
                                                        nowPlayingBlur = intensity != NowPlayingBlurIntensity.OFF,
                                                        nowPlayingBlurIntensity = intensity,
                                                    )
                                                }
                                            }
                                        },
                                        onNowPlayingBackdropScrimSelected = { scrim ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(nowPlayingBackdropScrim = scrim)
                                                }
                                            }
                                        },
                                        onArtworkCornerStyleSelected = { style ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(artworkCornerStyle = style)
                                                }
                                            }
                                        },
                                        onArtworkCustomCornerRadiusChanged = { radiusDp ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(artworkCustomCornerRadiusDp = radiusDp)
                                                }
                                            }
                                        },
                                        onReduceTransparencyToggle = { enabled ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(reduceTransparency = enabled)
                                                }
                                            }
                                        },
                                        onReduceMotionToggle = { enabled ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(reduceMotion = enabled)
                                                }
                                            }
                                        },
                                        onLyricsBlurToggle = { enabled ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(lyricsBlurEnabled = enabled)
                                                }
                                            }
                                        },
                                        onLyricsActiveLineZoomToggle = { enabled ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(lyricsActiveLineZoom = enabled)
                                                }
                                            }
                                        },
                                        onLyricsFontScaleSelected = { scale ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(lyricsFontScale = scale)
                                                }
                                            }
                                        },
                                        onLyricsCustomFontScaleChanged = { scale ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(lyricsCustomFontScale = scale)
                                                }
                                            }
                                        },
                                        onLyricsLineSpacingSelected = { spacing ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(lyricsLineSpacing = spacing)
                                                }
                                            }
                                        },
                                        onLyricsCustomLineSpacingChanged = { spacingDp ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(lyricsCustomLineSpacingDp = spacingDp)
                                                }
                                            }
                                        },
                                        onLyricsActiveLineWeightSelected = { weight ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(lyricsActiveLineWeight = weight)
                                                }
                                            }
                                        },
                                        onLyricsInactiveOpacitySelected = { opacity ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(lyricsInactiveOpacity = opacity)
                                                }
                                            }
                                        },
                                        onLyricsCustomInactiveOpacityChanged = { opacity ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(lyricsCustomInactiveOpacity = opacity)
                                                }
                                            }
                                        },
                                        onLyricsAlignmentSelected = { alignment ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(lyricsAlignment = alignment)
                                                }
                                            }
                                        },
                                        onLyricsActiveLineColorSelected = { color ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(lyricsActiveLineColor = color)
                                                }
                                            }
                                        },
                                        onLyricsAnchorPositionSelected = { anchor ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(lyricsAnchorPosition = anchor)
                                                }
                                            }
                                        },
                                        onLyricsSyncOffsetChanged = { offsetMs ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(lyricsSyncOffsetMs = offsetMs)
                                                }
                                            }
                                        },
                                        onLyricsShowSourceBadgeToggle = { enabled ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(lyricsShowSourceBadge = enabled)
                                                }
                                            }
                                        },
                                        onLyricsShowInstrumentalBreaksToggle = { enabled ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(lyricsShowInstrumentalBreaks = enabled)
                                                }
                                            }
                                        },
                                        onLyricsShowCompactPreviewLineToggle = { enabled ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(lyricsShowCompactPreviewLine = enabled)
                                                }
                                            }
                                        },
                                        onLyricsAutoResumeDelaySelected = { delay ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(lyricsAutoResumeDelay = delay)
                                                }
                                            }
                                        },
                                        onLyricsCustomAutoResumeSecondsChanged = { seconds ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(lyricsCustomAutoResumeSeconds = seconds)
                                                }
                                            }
                                        },
                                        onLyricsKeepSyncButtonOnIdleToggle = { enabled ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(lyricsKeepSyncButtonOnIdle = enabled)
                                                }
                                            }
                                        },
                                        onLyricsAutoTranslateToggle = { enabled ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(lyricsAutoTranslate = enabled)
                                                }
                                            }
                                        },
                                        onLyricsDefaultTargetLanguageSelected = { lang ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(lyricsDefaultTargetLanguage = lang)
                                                }
                                            }
                                        },
                                        onNowPlayingInitialPanelSelected = { panel ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(nowPlayingInitialPanel = panel)
                                                }
                                            }
                                        },
                                        onPlayerShowRemainingTimeToggle = { enabled ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(playerShowRemainingTime = enabled)
                                                }
                                            }
                                        },
                                        onFullscreenIdleHideDelaySelected = { delay ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(fullscreenIdleHideDelay = delay)
                                                }
                                            }
                                        },
                                        onFullscreenCustomIdleHideSecondsChanged = { seconds ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(fullscreenCustomIdleHideSeconds = seconds)
                                                }
                                            }
                                        },
                                        onNowPlayingKeepScreenOnToggle = { enabled ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(nowPlayingKeepScreenOn = enabled)
                                                }
                                            }
                                        },
                                        onDockShowOnStartupToggle = { enabled ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(dockShowOnStartup = enabled)
                                                }
                                            }
                                        },
                                        onDockInitialTabSelected = { tab ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(dockInitialTab = tab)
                                                }
                                            }
                                        },
                                        onDockExpandQueueByDefaultToggle = { enabled ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(dockExpandQueueByDefault = enabled)
                                                }
                                            }
                                        },
                                        onDockShowSuggestionsToggle = { enabled ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(dockShowSuggestions = enabled)
                                                }
                                            }
                                        },
                                        onDockCollapsedArtworkModeSelected = { mode ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(dockCollapsedArtworkMode = mode)
                                                }
                                            }
                                        },
                                        onResetNowPlayingDefaults = {
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.resetNowPlayingDefaults()
                                                }
                                            }
                                        },
                                        onDataSaverToggle = { enabled ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(dataSaver = enabled)
                                                }
                                            }
                                        },
                                        onAudioQualitySelected = { quality ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(audioQuality = quality)
                                                }
                                            }
                                        },
                                        onDownloadFormatSelected = { format ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(downloadFormat = format)
                                                }
                                            }
                                        },
                                        onDownloadQualitySelected = { quality ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(downloadQuality = quality)
                                                }
                                            }
                                        },
                                        onCacheSizeLimitSelected = { limit ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(maxOfflineSizeMb = limit.sizeMb)
                                                }
                                            }
                                        },
                                        onOfflineModeToggle = { enabled ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(offlineMode = enabled)
                                                }
                                            }
                                        },
                                        onClearCache = {
                                            coroutineScope.launch {
                                                offlineRepository.cleanupCache(0)
                                                snackbarState.show(
                                                    UiText.Resource(Res.string.app_cache_cleared_snackbar),
                                                )
                                            }
                                        },
                                        onAutoplayToggle = { autoplay ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(autoplay = autoplay)
                                                }
                                            }
                                        },
                                        onResumeLastActiveSessionToggle = { resume ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(resumeLastActiveSession = resume)
                                                }
                                            }
                                        },
                                        onStopPlaybackOnTaskRemovalToggle = { stop ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(stopPlaybackOnTaskRemoval = stop)
                                                }
                                            }
                                        },
                                        onDiscordRpcToggle = { rpc ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(discordRpcEnabled = rpc)
                                                }
                                            }
                                        },
                                        onDiscordTokenChanged = { token ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(discordRpcToken = token)
                                                }
                                            }
                                        },
                                        onAddLocalPath = { path ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    if (path !in current.localLibraryPaths) {
                                                        current.copy(
                                                            localLibraryPaths = current.localLibraryPaths + path,
                                                        )
                                                    } else {
                                                        current
                                                    }
                                                }
                                            }
                                        },
                                        onRemoveLocalPath = { path ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(localLibraryPaths = current.localLibraryPaths.filter { it != path })
                                                }
                                            }
                                        },
                                        onSyncHistoryToYouTubeChanged = { enabled ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(syncHistoryToYouTube = enabled)
                                                }
                                            }
                                        },
                                        onToggleAutoCheckUpdates = { enabled ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(autoCheckUpdates = enabled)
                                                }
                                            }
                                        },
                                        onUpdateChannelSelected = { channel ->
                                            coroutineScope.launch {
                                                updateSettingsUseCase { current ->
                                                    current.copy(updateChannel = channel)
                                                }
                                            }
                                        },
                                        onSelectAccountProfile = { pageId ->
                                            loginViewModel.selectProfile(pageId)
                                        },
                                        onRefreshAccountProfiles = {
                                            loginViewModel.loadProfiles()
                                        },
                                        onOpenLogin = {
                                            showSettingsSheet = false
                                            showLoginDialog = true
                                        },
                                        onLogout = {
                                            showSettingsSheet = false
                                            loginViewModel.logout()
                                        },
                                    )

                                SettingsModal(
                                    settings = settings,
                                    isLoggedIn = !settings.sessionCookies.isNullOrBlank(),
                                    profiles = loginState.profiles,
                                    activePageId = loginState.activePageId,
                                    isLoadingProfiles = loginState.isLoadingProfiles,
                                    isSwitchingProfile = loginState.isSwitchingProfile,
                                    profilesError = loginState.profilesError,
                                    actions = settingsActions,
                                    initialCategory = settingsInitialCategory,
                                    highlightedSettingId = highlightedSettingId,
                                    onDismiss = {
                                        showSettingsSheet = false
                                        settingsInitialCategory = null
                                        highlightedSettingId = null
                                    },
                                )
                            }

                            if (showCommandPalette) {
                                CommandPaletteHost(
                                    settings = settings,
                                    updateState = updateState,
                                    isLoggedIn = !settings.sessionCookies.isNullOrBlank(),
                                    isDarkTheme = isDarkTheme,
                                    isOfflineMode = isOfflineMode,
                                    hasTrack = hasTrack,
                                    isPlaying = isPlaying,
                                    isCompact = windowSizeClass.isCompact,
                                    appScope = coroutineScope,
                                    playerViewModel = playerViewModel,
                                    onSelectTab = { tab ->
                                        showSettingsSheet = false
                                        isNowPlayingExpanded = false
                                        selectedTab = tab
                                        navigationStack =
                                            when (tab) {
                                                MainTab.HOME -> listOf(ScreenRoute.Home)
                                                MainTab.SEARCH -> listOf(ScreenRoute.Search)
                                                MainTab.LIBRARY -> listOf(ScreenRoute.Library)
                                            }
                                    },
                                    onOpenAlbum = { id, title, artwork, author ->
                                        showSettingsSheet = false
                                        isNowPlayingExpanded = false
                                        navigateTo(ScreenRoute.Album(id, title, artwork, author))
                                    },
                                    onOpenArtist = { id, name, artwork ->
                                        showSettingsSheet = false
                                        isNowPlayingExpanded = false
                                        navigateTo(ScreenRoute.Artist(id, name, artwork))
                                    },
                                    onOpenPlaylist = { id, title, artwork, author ->
                                        showSettingsSheet = false
                                        isNowPlayingExpanded = false
                                        navigateTo(ScreenRoute.Playlist(id, title, artwork, author))
                                    },
                                    onOpenSettings = { category, settingId ->
                                        isNowPlayingExpanded = false
                                        settingsInitialCategory = category
                                        highlightedSettingId = settingId
                                        showSettingsSheet = true
                                    },
                                    onOpenNowPlaying = {
                                        showSettingsSheet = false
                                        isNowPlayingExpanded = true
                                    },
                                    onToggleTheme = {
                                        coroutineScope.launch {
                                            updateSettingsUseCase { current ->
                                                val nextMode =
                                                    when (current.themeMode) {
                                                        ThemeMode.SYSTEM ->
                                                            if (isSystemDark) ThemeMode.LIGHT else ThemeMode.DARK
                                                        ThemeMode.LIGHT -> ThemeMode.DARK
                                                        ThemeMode.DARK -> ThemeMode.LIGHT
                                                    }
                                                current.copy(themeMode = nextMode)
                                            }
                                        }
                                    },
                                    onToggleOfflineMode = {
                                        coroutineScope.launch {
                                            updateSettingsUseCase { current ->
                                                current.copy(offlineMode = !current.offlineMode)
                                            }
                                        }
                                    },
                                    onCheckUpdates = {
                                        updateViewModel.checkForUpdates(settings.updateChannel)
                                        settingsInitialCategory = SettingsCategory.UPDATES
                                        highlightedSettingId = null
                                        showSettingsSheet = true
                                    },
                                    onDismiss = { showCommandPalette = false },
                                )
                            }

                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.BottomCenter,
                            ) {
                                MeloSnackbarHost(state = snackbarState)
                            }
                        }
                    }
                }
            } else {
                MeloSplashScreen(accentColor = finalAccent, modifier = Modifier.fillMaxSize())
            }
        }
    }
}
