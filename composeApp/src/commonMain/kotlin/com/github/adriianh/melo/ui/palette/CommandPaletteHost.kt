@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.palette

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.github.adriianh.core.domain.model.PaletteRecentEntry
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.core.domain.model.update.UpdateState
import com.github.adriianh.core.domain.usecase.library.GetPlaylistTracksUseCase
import com.github.adriianh.core.domain.usecase.search.GetEntityDetailsUseCase
import com.github.adriianh.core.domain.usecase.search.SearchArtistsUseCase
import com.github.adriianh.core.domain.usecase.search.SearchPlaylistsUseCase
import com.github.adriianh.core.domain.usecase.search.SearchSummaryUseCase
import com.github.adriianh.core.domain.usecase.search.SearchTracksUseCase
import com.github.adriianh.core.domain.usecase.settings.UpdateSettingsUseCase
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.nav_settings
import com.github.adriianh.melo.resources.palette_cmd_check_updates
import com.github.adriianh.melo.resources.palette_cmd_next_track
import com.github.adriianh.melo.resources.palette_cmd_offline_disable
import com.github.adriianh.melo.resources.palette_cmd_offline_enable
import com.github.adriianh.melo.resources.palette_cmd_open_now_playing
import com.github.adriianh.melo.resources.palette_cmd_open_settings
import com.github.adriianh.melo.resources.palette_cmd_pause
import com.github.adriianh.melo.resources.palette_cmd_play
import com.github.adriianh.melo.resources.palette_cmd_prev_track
import com.github.adriianh.melo.resources.palette_cmd_theme_dark
import com.github.adriianh.melo.resources.palette_cmd_theme_light
import com.github.adriianh.melo.resources.palette_cmd_toggle_favorite
import com.github.adriianh.melo.resources.palette_cmd_toggle_mute
import com.github.adriianh.melo.resources.palette_cmd_toggle_repeat
import com.github.adriianh.melo.resources.palette_cmd_toggle_shuffle
import com.github.adriianh.melo.resources.palette_recents_clear
import com.github.adriianh.melo.resources.palette_section_go_to
import com.github.adriianh.melo.resources.palette_section_quick_actions
import com.github.adriianh.melo.resources.palette_section_recents
import com.github.adriianh.melo.ui.SidebarViewModel
import com.github.adriianh.melo.ui.components.track.EntityMenuContext
import com.github.adriianh.melo.ui.components.track.SongMenuContext
import com.github.adriianh.melo.ui.components.track.rememberTrackInteraction
import com.github.adriianh.melo.ui.library.LibraryViewModel
import com.github.adriianh.melo.ui.navigation.MainTab
import com.github.adriianh.melo.ui.palette.providers.CommandsPaletteProvider
import com.github.adriianh.melo.ui.palette.providers.LibraryPaletteProvider
import com.github.adriianh.melo.ui.palette.providers.LibraryPaletteSnapshot
import com.github.adriianh.melo.ui.palette.providers.MusicPaletteCallbacks
import com.github.adriianh.melo.ui.palette.providers.NavigationDestination
import com.github.adriianh.melo.ui.palette.providers.NavigationPaletteProvider
import com.github.adriianh.melo.ui.palette.providers.NavigationPlaylistItem
import com.github.adriianh.melo.ui.palette.providers.OnlineMusicPaletteProvider
import com.github.adriianh.melo.ui.palette.providers.SettingsPaletteProvider
import com.github.adriianh.melo.ui.palette.providers.buildAlbumPaletteActions
import com.github.adriianh.melo.ui.palette.providers.buildArtistPaletteActions
import com.github.adriianh.melo.ui.palette.providers.buildPlaylistPaletteActions
import com.github.adriianh.melo.ui.palette.providers.buildSongPaletteActions
import com.github.adriianh.melo.ui.player.PlayerViewModel
import com.github.adriianh.melo.ui.player.QueueViewModel
import com.github.adriianh.melo.ui.settings.SettingEntry
import com.github.adriianh.melo.ui.settings.SettingsActions
import com.github.adriianh.melo.ui.settings.SettingsCategory
import com.github.adriianh.melo.ui.settings.rememberSettingEntries
import com.github.adriianh.melo.util.getPlatform
import com.github.adriianh.melo.util.rememberPlatformShareHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock

private data class CommandLabels(
    val playPause: String,
    val nextTrack: String,
    val prevTrack: String,
    val toggleShuffle: String,
    val toggleRepeat: String,
    val toggleMute: String,
    val toggleFavorite: String,
    val openNowPlaying: String,
    val toggleTheme: String,
    val toggleOffline: String,
    val checkUpdates: String,
    val openSettings: String,
)

@Composable
internal fun CommandPaletteHost(
    settings: Settings,
    updateState: UpdateState,
    isLoggedIn: Boolean,
    isDarkTheme: Boolean,
    isOfflineMode: Boolean,
    hasTrack: Boolean,
    isPlaying: Boolean,
    isCompact: Boolean = false,
    appScope: CoroutineScope,
    playerViewModel: PlayerViewModel,
    onSelectTab: (MainTab) -> Unit,
    onOpenAlbum: (id: String, title: String, artwork: String?, author: String) -> Unit,
    onOpenArtist: (id: String, name: String, artwork: String?) -> Unit,
    onOpenPlaylist: (id: String, title: String, artwork: String?, author: String) -> Unit,
    onOpenSettings: (category: SettingsCategory?, settingId: String?) -> Unit,
    onOpenNowPlaying: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleOfflineMode: () -> Unit,
    onCheckUpdates: () -> Unit,
    onDismiss: () -> Unit,
    sidebarViewModel: SidebarViewModel = koinViewModel(),
    libraryViewModel: LibraryViewModel = koinViewModel(),
    queueViewModel: QueueViewModel = koinViewModel(),
) {
    val platform = remember { getPlatform() }
    val sidebarState by sidebarViewModel.uiState.collectAsState()
    val libraryState by libraryViewModel.uiState.collectAsState()
    val searchSummaryUseCase: SearchSummaryUseCase = koinInject()
    val searchTracksUseCase: SearchTracksUseCase = koinInject()
    val searchArtistsUseCase: SearchArtistsUseCase = koinInject()
    val searchPlaylistsUseCase: SearchPlaylistsUseCase = koinInject()
    val getEntityDetailsUseCase: GetEntityDetailsUseCase = koinInject()
    val getPlaylistTracksUseCase: GetPlaylistTracksUseCase = koinInject()
    val updateSettingsUseCase: UpdateSettingsUseCase = koinInject()
    val noopSettingsActions =
        remember {
            SettingsActions(
                onThemeModeSelected = {},
                onThemePresetSelected = {},
                onDynamicColorToggle = {},
                onDataSaverToggle = {},
                onAudioQualitySelected = {},
                onOpenLogin = {},
                onLogout = {},
            )
        }

    val settingEntries =
        rememberSettingEntries(
            settings = settings,
            isLoggedIn = isLoggedIn,
            profiles = emptyList(),
            activePageId = settings.accountPageId,
            isLoadingProfiles = false,
            isSwitchingProfile = false,
            profilesError = null,
            actions = noopSettingsActions,
            platformType = platform.type,
            updateState = updateState,
            onCheckForUpdates = {},
            onUpdateChannelSelected = {},
            onStartUpdateDownload = { _, _ -> },
            onCancelUpdateDownload = {},
            onInstallUpdate = {},
        )

    val homeTitle = stringResource(MainTab.HOME.titleRes)
    val exploreTitle = stringResource(MainTab.SEARCH.titleRes)
    val libraryTitle = stringResource(MainTab.LIBRARY.titleRes)
    val settingsNavTitle = stringResource(Res.string.nav_settings)
    val recentsSectionTitle = stringResource(Res.string.palette_section_recents)
    val recentsClearLabel = stringResource(Res.string.palette_recents_clear)
    val goToSectionTitle = stringResource(Res.string.palette_section_go_to)
    val quickActionsSectionTitle = stringResource(Res.string.palette_section_quick_actions)

    val commandLabels =
        CommandLabels(
            playPause = stringResource(if (isPlaying) Res.string.palette_cmd_pause else Res.string.palette_cmd_play),
            nextTrack = stringResource(Res.string.palette_cmd_next_track),
            prevTrack = stringResource(Res.string.palette_cmd_prev_track),
            toggleShuffle = stringResource(Res.string.palette_cmd_toggle_shuffle),
            toggleRepeat = stringResource(Res.string.palette_cmd_toggle_repeat),
            toggleMute = stringResource(Res.string.palette_cmd_toggle_mute),
            toggleFavorite = stringResource(Res.string.palette_cmd_toggle_favorite),
            openNowPlaying = stringResource(Res.string.palette_cmd_open_now_playing),
            toggleTheme =
                stringResource(
                    if (isDarkTheme) Res.string.palette_cmd_theme_light else Res.string.palette_cmd_theme_dark,
                ),
            toggleOffline =
                stringResource(
                    if (settings.offlineMode) {
                        Res.string.palette_cmd_offline_disable
                    } else {
                        Res.string.palette_cmd_offline_enable
                    },
                ),
            checkUpdates = stringResource(Res.string.palette_cmd_check_updates),
            openSettings = stringResource(Res.string.palette_cmd_open_settings),
        )

    val shareHandler = rememberPlatformShareHandler()
    val entityRunner =
        remember(appScope, queueViewModel, getEntityDetailsUseCase, getPlaylistTracksUseCase) {
            EntityPaletteActionRunner(
                scope = appScope,
                queueViewModel = queueViewModel,
                getEntityDetailsUseCase = getEntityDetailsUseCase,
                getPlaylistTracksUseCase = getPlaylistTracksUseCase,
            )
        }

    val buildPlaylistActions: (String, String, String?, String) -> List<ResultAction> =
        remember(entityRunner, shareHandler, onOpenPlaylist) {
            { id, title, artwork, author ->
                val isLocal = id.startsWith("local_playlist:")
                buildPlaylistPaletteActions(
                    author = author,
                    onOpen = { onOpenPlaylist(id, title, artwork, author) },
                    context =
                        EntityMenuContext(
                            onPlay = { entityRunner.playPlaylist(id, title, author, artwork, shuffled = false) },
                            onShuffle = { entityRunner.playPlaylist(id, title, author, artwork, shuffled = true) },
                            onPlayNext = { entityRunner.enqueuePlaylist(id, title, author, artwork, playNext = true) },
                            onAddToQueue = {
                                entityRunner.enqueuePlaylist(id, title, author, artwork, playNext = false)
                            },
                            onShare =
                                if (!isLocal) {
                                    { shareHandler("https://music.youtube.com/playlist?list=$id") }
                                } else {
                                    null
                                },
                        ),
                )
            }
        }

    val navigationProvider =
        remember(
            homeTitle,
            exploreTitle,
            libraryTitle,
            settingsNavTitle,
            sidebarState.playlists,
            buildPlaylistActions,
        ) {
            NavigationPaletteProvider(
                destinations = {
                    listOf(
                        NavigationDestination(
                            id = "home",
                            title = homeTitle,
                            keywords = listOf("home", "inicio", "principal"),
                            icon = MainTab.HOME.icon,
                            onOpen = { onSelectTab(MainTab.HOME) },
                        ),
                        NavigationDestination(
                            id = "search",
                            title = exploreTitle,
                            keywords = listOf("search", "explore", "buscar", "explorar"),
                            icon = MainTab.SEARCH.icon,
                            onOpen = { onSelectTab(MainTab.SEARCH) },
                        ),
                        NavigationDestination(
                            id = "library",
                            title = libraryTitle,
                            keywords = listOf("library", "biblioteca", "coleccion"),
                            icon = MainTab.LIBRARY.icon,
                            onOpen = { onSelectTab(MainTab.LIBRARY) },
                        ),
                        NavigationDestination(
                            id = "settings",
                            title = settingsNavTitle,
                            keywords = listOf("settings", "ajustes", "preferencias", "configuracion"),
                            icon = Icons.Default.Settings,
                            onOpen = { onOpenSettings(null, null) },
                        ),
                    )
                },
                playlists = {
                    sidebarState.playlists.map { playlist ->
                        NavigationPlaylistItem(
                            id = playlist.id,
                            title = playlist.title,
                            subtitle = playlist.author.ifBlank { null },
                            artworkUrl = playlist.artworkUrl,
                            actions =
                                buildPlaylistActions(
                                    playlist.id,
                                    playlist.title,
                                    playlist.artworkUrl,
                                    playlist.author,
                                ),
                            onOpen = {
                                onOpenPlaylist(
                                    playlist.id,
                                    playlist.title,
                                    playlist.artworkUrl,
                                    playlist.author,
                                )
                            },
                        )
                    }
                },
            )
        }

    val commandsProvider =
        remember(commandLabels, isPlaying, hasTrack, isDarkTheme, settings.offlineMode) {
            CommandsPaletteProvider(
                commands = {
                    buildAppCommands(
                        labels = commandLabels,
                        isPlaying = isPlaying,
                        hasTrack = hasTrack,
                        isDarkTheme = isDarkTheme,
                        playerViewModel = playerViewModel,
                        onOpenNowPlaying = onOpenNowPlaying,
                        onToggleTheme = onToggleTheme,
                        onToggleOfflineMode = onToggleOfflineMode,
                        onCheckUpdates = onCheckUpdates,
                        onOpenSettings = { onOpenSettings(null, null) },
                    )
                },
                quickActionIds =
                    listOf(
                        "play_pause",
                        "next_track",
                        "toggle_theme",
                        "toggle_offline",
                        "check_updates",
                    ),
            )
        }

    val settingsProvider =
        remember(settingEntries) {
            SettingsPaletteProvider(
                entries = { settingEntries },
                onOpenSetting = { category, settingId ->
                    onOpenSettings(category, settingId)
                },
            )
        }

    val trackInteraction = rememberTrackInteraction(libraryViewModel, queueViewModel)
    val likedTrackIds =
        remember(libraryState.likedSongs) {
            libraryState.likedSongs.map { it.id }.toSet()
        }

    val musicCallbacks =
        remember(
            queueViewModel,
            libraryViewModel,
            trackInteraction,
            shareHandler,
            entityRunner,
            buildPlaylistActions,
            likedTrackIds,
            libraryState.downloadedTrackIds,
            libraryState.activeDownloads,
            onOpenAlbum,
            onOpenArtist,
            onOpenPlaylist,
        ) {
            MusicPaletteCallbacks(
                onPlayTrack = { track -> queueViewModel.playTrack(track) },
                onOpenAlbum = onOpenAlbum,
                onOpenArtist = onOpenArtist,
                onOpenPlaylist = onOpenPlaylist,
                trackActionsBuilder = { track ->
                    val isLiked = track.id in likedTrackIds
                    val isDownloaded = track.id in libraryState.downloadedTrackIds
                    val downloadProgress = libraryState.activeDownloads[track.id]
                    buildSongPaletteActions(
                        track = track,
                        context =
                            SongMenuContext(
                                isLiked = isLiked,
                                isDownloaded = isDownloaded,
                                isDownloading = downloadProgress != null,
                                downloadProgress = downloadProgress,
                                onPlayNext = { trackInteraction.showPlayNextSnackbar(track) },
                                onAddToQueue = { trackInteraction.showAddedToQueueSnackbar(track) },
                                onToggleLike = { trackInteraction.showToggledLikeSnackbar(track, isLiked) },
                                onAddToPlaylist = { trackInteraction.openAddToPlaylist(track) },
                                onDownload = { libraryViewModel.downloadTrack(track) },
                                onDeleteDownload = { libraryViewModel.deleteDownloadedTrack(track.id) },
                                onGoToArtist = {
                                    if (track.artist.isNotBlank()) {
                                        onOpenArtist(track.artist, track.artist, null)
                                    }
                                },
                                onGoToAlbum = {
                                    if (track.album.isNotBlank()) {
                                        onOpenAlbum(track.album, track.album, track.artworkUrl, track.artist)
                                    }
                                },
                                onShare = {
                                    val shareId = track.sourceId ?: track.id.removePrefix("piped:")
                                    shareHandler("https://music.youtube.com/watch?v=$shareId")
                                },
                            ),
                        onPlayNow = { queueViewModel.playTrack(track) },
                    )
                },
                albumActionsBuilder = { id, title, artwork, author ->
                    val entity = SearchResult.Album(id, title, author, year = null, artworkUrl = artwork)
                    buildAlbumPaletteActions(
                        author = author,
                        onOpen = { onOpenAlbum(id, title, artwork, author) },
                        context =
                            EntityMenuContext(
                                onPlay = { entityRunner.playEntity(entity, shuffled = false) },
                                onShuffle = { entityRunner.playEntity(entity, shuffled = true) },
                                onPlayNext = { entityRunner.enqueueEntity(entity, playNext = true) },
                                onAddToQueue = { entityRunner.enqueueEntity(entity, playNext = false) },
                                onGoToArtist =
                                    author.takeIf { it.isNotBlank() }?.let { artistName ->
                                        { onOpenArtist(artistName, artistName, null) }
                                    },
                                onShare = { shareHandler("https://music.youtube.com/browse/$id") },
                            ),
                    )
                },
                artistActionsBuilder = { id, name, artwork ->
                    val entity = SearchResult.Artist(id, name, artworkUrl = artwork)
                    buildArtistPaletteActions(
                        onOpen = { onOpenArtist(id, name, artwork) },
                        context =
                            EntityMenuContext(
                                onPlay = { entityRunner.playEntity(entity, shuffled = false) },
                                onStartRadio = { queueViewModel.startArtistRadio(id) },
                                onShare = { shareHandler("https://music.youtube.com/channel/$id") },
                            ),
                    )
                },
                playlistActionsBuilder = buildPlaylistActions,
            )
        }

    val librarySnapshot =
        remember(
            libraryState.likedSongs,
            libraryState.downloadedTracks,
            libraryState.localTracks,
            libraryState.history,
            libraryState.albums,
            libraryState.artists,
            libraryState.playlists,
            libraryState.customPlaylists,
        ) {
            LibraryPaletteSnapshot(
                songs =
                    buildList {
                        addAll(libraryState.likedSongs)
                        addAll(libraryState.downloadedTracks.map { it.track })
                        addAll(libraryState.localTracks)
                        addAll(libraryState.history.map { it.track })
                    },
                albums = libraryState.albums,
                artists = libraryState.artists,
                remotePlaylists = libraryState.playlists,
                customPlaylists = libraryState.customPlaylists,
            )
        }

    val libraryProvider =
        remember(librarySnapshot, musicCallbacks) {
            LibraryPaletteProvider(
                snapshotProvider = { librarySnapshot },
                callbacks = musicCallbacks,
            )
        }

    val onlineMusicProvider =
        remember(isOfflineMode, musicCallbacks) {
            OnlineMusicPaletteProvider(
                isOffline = { isOfflineMode },
                searchSummary = { query -> searchSummaryUseCase(query) },
                searchTracks = { query -> searchTracksUseCase.searchPage(query).items },
                searchArtists = { query -> searchArtistsUseCase.searchPage(query).items },
                searchPlaylists = { query -> searchPlaylistsUseCase.searchPage(query).items },
                callbacks = musicCallbacks,
            )
        }

    val frecencyBoostMap =
        remember(settings.paletteRecents) {
            PaletteRecentsStore.buildFrecencyBoostMap(
                entries = settings.paletteRecents,
                nowEpochMs = Clock.System.now().toEpochMilliseconds(),
            )
        }

    val engine =
        remember(
            navigationProvider,
            commandsProvider,
            settingsProvider,
            libraryProvider,
            onlineMusicProvider,
            frecencyBoostMap,
        ) {
            PaletteSearchEngine(
                providers =
                    listOf(
                        libraryProvider,
                        navigationProvider,
                        commandsProvider,
                        settingsProvider,
                        onlineMusicProvider,
                    ),
                frecencyBoost = { kind, id -> frecencyBoostMap[kind to id] ?: 0f },
            )
        }

    var query by remember { mutableStateOf("") }
    var activePrefix by remember { mutableStateOf<PalettePrefix?>(null) }
    var compactFilter by remember { mutableStateOf(CompactPaletteFilter.ALL) }
    var selectedIndex by remember { mutableIntStateOf(0) }
    var isKeyboardSelection by remember { mutableStateOf(false) }
    var actionsTarget by remember { mutableStateOf<PaletteResult?>(null) }
    var selectedActionIndex by remember { mutableIntStateOf(0) }
    val queryInputFlow = remember { MutableStateFlow(PaletteQueryInput("")) }
    var searchSnapshot by remember { mutableStateOf(PaletteSearchSnapshot()) }

    LaunchedEffect(engine) {
        engine.search(queryInputFlow).collect { snapshot ->
            searchSnapshot = snapshot
            selectedIndex = 0
            isKeyboardSelection = false
        }
    }

    val sectionTitles =
        PaletteSectionKind.entries.associateWith { kind ->
            stringResource(kind.titleRes())
        }

    val activeScope = resolveActiveScope(isCompact, compactFilter, activePrefix)

    val recentResults =
        remember(
            settings.paletteRecents,
            librarySnapshot,
            settingEntries,
            navigationProvider,
            commandsProvider,
            musicCallbacks,
            onOpenAlbum,
            onOpenArtist,
            onOpenPlaylist,
            onOpenSettings,
        ) {
            resolveRecentPaletteResults(
                entries = settings.paletteRecents,
                librarySnapshot = librarySnapshot,
                settingEntries = settingEntries,
                navigationResults = navigationProvider.emptyStateDestinations(),
                commandResults = commandsProvider.emptyStateQuickActions(),
                musicCallbacks = musicCallbacks,
                onOpenSettings = onOpenSettings,
            )
        }

    val onClearRecents: () -> Unit = {
        appScope.launch {
            updateSettingsUseCase { current -> current.copy(paletteRecents = emptyList()) }
        }
    }

    val displaySections =
        remember(
            query,
            activeScope,
            searchSnapshot,
            recentResults,
            navigationProvider,
            commandsProvider,
            recentsSectionTitle,
            recentsClearLabel,
            goToSectionTitle,
            quickActionsSectionTitle,
            sectionTitles,
        ) {
            resolveDisplaySections(
                query = query,
                activeScope = activeScope,
                searchSnapshot = searchSnapshot,
                recentResults = recentResults,
                navigationProvider = navigationProvider,
                commandsProvider = commandsProvider,
                recentsSectionTitle = recentsSectionTitle,
                recentsClearLabel = recentsClearLabel,
                onClearRecents = onClearRecents,
                goToSectionTitle = goToSectionTitle,
                quickActionsSectionTitle = quickActionsSectionTitle,
                sectionTitles = sectionTitles,
            )
        }

    val executeAndClose: (PaletteResult) -> Unit = { result ->
        val nowMs = Clock.System.now().toEpochMilliseconds()
        appScope.launch {
            updateSettingsUseCase { current ->
                current.copy(
                    paletteRecents = PaletteRecentsStore.recordUsage(current.paletteRecents, result, nowMs),
                )
            }
        }
        onDismiss()
        result.defaultAction()
    }

    val executeActionAndClose: (ResultAction) -> Unit = { action ->
        onDismiss()
        action.run()
    }

    if (isCompact) {
        CompactPaletteSearchScreen(
            query = query,
            selectedFilter = compactFilter,
            sections = displaySections,
            isLoadingOnline = searchSnapshot.isLoadingOnline,
            onQueryChange = { next ->
                query = next
                queryInputFlow.value = PaletteQueryInput(text = next, scope = compactFilter.scope)
            },
            onFilterSelected = { filter ->
                compactFilter = filter
                queryInputFlow.value = PaletteQueryInput(text = query, scope = filter.scope)
            },
            onExecuteResult = executeAndClose,
            onBack = onDismiss,
        )
    } else {
        val uiState =
            CommandPaletteUiState(
                query = query,
                activePrefix = activePrefix,
                sections = displaySections,
                selectedIndex = selectedIndex,
                isLoadingOnline = searchSnapshot.isLoadingOnline,
                isKeyboardSelection = isKeyboardSelection,
                actionsTarget = actionsTarget,
                selectedActionIndex = selectedActionIndex,
            )

        CommandPaletteOverlay(
            state = uiState,
            reduceMotion = settings.reduceMotion,
            onQueryChange = { next ->
                val (resolvedPrefix, resolvedQuery) = parsePrefixInput(activePrefix, next)
                activePrefix = resolvedPrefix
                query = resolvedQuery
                queryInputFlow.value =
                    PaletteQueryInput(
                        text = resolvedQuery,
                        scope = resolvedPrefix?.scope ?: PaletteScope.ALL,
                    )
                selectedIndex = 0
                isKeyboardSelection = false
            },
            onClearPrefix = {
                activePrefix = null
                selectedIndex = 0
                queryInputFlow.value = PaletteQueryInput(text = query, scope = PaletteScope.ALL)
            },
            onSelectIndex = { idx, fromKeyboard ->
                selectedIndex = idx
                isKeyboardSelection = fromKeyboard
            },
            onExecuteSelected = {
                val flat = uiState.flatResults
                flat.getOrNull(selectedIndex.coerceIn(0, (flat.size - 1).coerceAtLeast(0)))?.let(executeAndClose)
            },
            onExecuteResult = executeAndClose,
            onOpenActions = { target ->
                actionsTarget = target
                selectedActionIndex = 0
            },
            onCloseActions = {
                actionsTarget = null
                selectedActionIndex = 0
            },
            onSelectActionIndex = { idx ->
                selectedActionIndex = idx
            },
            onExecuteAction = executeActionAndClose,
            onDismiss = onDismiss,
        )
    }
}

private class EntityPaletteActionRunner(
    private val scope: CoroutineScope,
    private val queueViewModel: QueueViewModel,
    private val getEntityDetailsUseCase: GetEntityDetailsUseCase,
    private val getPlaylistTracksUseCase: GetPlaylistTracksUseCase,
) {
    fun playEntity(
        entity: SearchResult,
        shuffled: Boolean,
    ) {
        scope.launch {
            val tracks = resolveTracks(entity)
            if (tracks.isEmpty()) return@launch
            if (shuffled) queueViewModel.playShuffled(tracks) else queueViewModel.playTracks(tracks)
        }
    }

    fun enqueueEntity(
        entity: SearchResult,
        playNext: Boolean,
    ) {
        scope.launch {
            val tracks = resolveTracks(entity)
            enqueueTracks(tracks, playNext)
        }
    }

    fun playPlaylist(
        id: String,
        title: String,
        author: String,
        artwork: String?,
        shuffled: Boolean,
    ) {
        scope.launch {
            val tracks = resolvePlaylistTracks(id, title, author, artwork)
            if (tracks.isEmpty()) return@launch
            if (shuffled) queueViewModel.playShuffled(tracks) else queueViewModel.playTracks(tracks)
        }
    }

    fun enqueuePlaylist(
        id: String,
        title: String,
        author: String,
        artwork: String?,
        playNext: Boolean,
    ) {
        scope.launch {
            val tracks = resolvePlaylistTracks(id, title, author, artwork)
            enqueueTracks(tracks, playNext)
        }
    }

    private fun enqueueTracks(
        tracks: List<Track>,
        playNext: Boolean,
    ) {
        if (tracks.isEmpty()) return
        if (playNext) {
            tracks.asReversed().forEach { queueViewModel.insertTrackNext(it) }
        } else {
            tracks.forEach { queueViewModel.addToQueue(it) }
        }
    }

    private suspend fun resolveTracks(entity: SearchResult): List<Track> =
        when (val resolved = runCatching { getEntityDetailsUseCase(entity) }.getOrNull()) {
            is SearchResult.Album -> resolved.songs.orEmpty()
            is SearchResult.Playlist -> resolved.songs.orEmpty()
            is SearchResult.Artist -> resolved.topSongs.orEmpty()
            else -> emptyList()
        }

    private suspend fun resolvePlaylistTracks(
        id: String,
        title: String,
        author: String,
        artwork: String?,
    ): List<Track> {
        val localId = id.removePrefix("local_playlist:").toLongOrNull()
        return if (id.startsWith("local_playlist:") && localId != null) {
            runCatching { getPlaylistTracksUseCase(localId).firstOrNull().orEmpty() }.getOrDefault(emptyList())
        } else {
            val entity = SearchResult.Playlist(id, title, author, trackCount = null, artworkUrl = artwork)
            resolveTracks(entity)
        }
    }
}

private fun resolveRecentPaletteResults(
    entries: List<PaletteRecentEntry>,
    librarySnapshot: LibraryPaletteSnapshot,
    settingEntries: List<SettingEntry>,
    navigationResults: List<PaletteResult>,
    commandResults: List<PaletteResult>,
    musicCallbacks: MusicPaletteCallbacks,
    onOpenSettings: (category: SettingsCategory?, settingId: String?) -> Unit,
): List<PaletteResult> {
    val tracksById = librarySnapshot.songs.associateBy { it.id }
    val settingsById = settingEntries.associateBy { "setting:${it.id}" }
    val navById = navigationResults.associateBy { it.id }
    val cmdById = commandResults.associateBy { it.id }
    return PaletteRecentsStore.buildRecentResults(
        entries = entries,
        resolveAction = { kind, id, entry ->
            when (kind) {
                ResultKind.Song -> tracksById[id]?.let { track -> { musicCallbacks.onPlayTrack(track) } }
                ResultKind.Album -> {
                    { musicCallbacks.onOpenAlbum(id, entry.title, entry.artworkUrl, entry.subtitle.orEmpty()) }
                }
                ResultKind.Artist -> {
                    { musicCallbacks.onOpenArtist(id, entry.title, entry.artworkUrl) }
                }
                ResultKind.Playlist -> {
                    val openPlaylist: () -> Unit = {
                        musicCallbacks.onOpenPlaylist(
                            id.removePrefix("playlist:"),
                            entry.title,
                            entry.artworkUrl,
                            entry.subtitle.orEmpty(),
                        )
                    }
                    openPlaylist
                }
                ResultKind.Setting ->
                    settingsById[id]?.let { setting -> { onOpenSettings(setting.category, setting.id) } }
                ResultKind.Navigation -> navById[id]?.defaultAction
                ResultKind.Command -> cmdById[id]?.defaultAction
            }
        },
        resolveActions = { kind, id, entry ->
            resolveRecentEntryActions(kind, id, entry, tracksById, musicCallbacks)
        },
    )
}

private fun resolveRecentEntryActions(
    kind: ResultKind,
    id: String,
    entry: PaletteRecentEntry,
    tracksById: Map<String, Track>,
    musicCallbacks: MusicPaletteCallbacks,
): List<ResultAction> =
    when (kind) {
        ResultKind.Song -> tracksById[id]?.let(musicCallbacks.trackActionsBuilder).orEmpty()
        ResultKind.Album ->
            musicCallbacks.albumActionsBuilder(
                id,
                entry.title,
                entry.artworkUrl,
                entry.subtitle.orEmpty(),
            )
        ResultKind.Artist -> musicCallbacks.artistActionsBuilder(id, entry.title, entry.artworkUrl)
        ResultKind.Playlist ->
            musicCallbacks.playlistActionsBuilder(
                id.removePrefix("playlist:"),
                entry.title,
                entry.artworkUrl,
                entry.subtitle.orEmpty(),
            )
        ResultKind.Setting, ResultKind.Navigation, ResultKind.Command -> emptyList()
    }

private fun resolveDisplaySections(
    query: String,
    activeScope: PaletteScope,
    searchSnapshot: PaletteSearchSnapshot,
    recentResults: List<PaletteResult>,
    navigationProvider: NavigationPaletteProvider,
    commandsProvider: CommandsPaletteProvider,
    recentsSectionTitle: String,
    recentsClearLabel: String,
    onClearRecents: () -> Unit,
    goToSectionTitle: String,
    quickActionsSectionTitle: String,
    sectionTitles: Map<PaletteSectionKind, String>,
): List<PaletteDisplaySection> {
    if (query.isNotBlank()) {
        return searchSnapshot.sections.map { section ->
            PaletteDisplaySection(
                title = sectionTitles.getValue(section.kind),
                items = section.items,
            )
        }
    }
    val showNav =
        activeScope == PaletteScope.ALL ||
            activeScope == PaletteScope.MUSIC ||
            activeScope == PaletteScope.PLAYLISTS
    val showQuick =
        activeScope == PaletteScope.ALL ||
            activeScope == PaletteScope.COMMANDS ||
            activeScope == PaletteScope.COMMANDS_AND_SETTINGS
    return buildList {
        val scopedRecents = recentResults.filter { activeScope.allows(it.kind) }
        if (scopedRecents.isNotEmpty()) {
            add(
                PaletteDisplaySection(
                    title = recentsSectionTitle,
                    items = scopedRecents,
                    actionLabel = recentsClearLabel,
                    onAction = onClearRecents,
                ),
            )
        }
        if (showNav) {
            val navItems = navigationProvider.emptyStateDestinations().filter { activeScope.allows(it.kind) }
            if (navItems.isNotEmpty()) {
                add(PaletteDisplaySection(title = goToSectionTitle, items = navItems))
            }
        }
        if (showQuick) {
            val quickActions = commandsProvider.emptyStateQuickActions()
            if (quickActions.isNotEmpty()) {
                add(PaletteDisplaySection(title = quickActionsSectionTitle, items = quickActions))
            }
        }
    }
}

private fun resolveActiveScope(
    isCompact: Boolean,
    compactFilter: CompactPaletteFilter,
    activePrefix: PalettePrefix?,
): PaletteScope =
    when {
        isCompact -> compactFilter.scope
        activePrefix != null -> activePrefix.scope
        else -> PaletteScope.ALL
    }

private fun parsePrefixInput(
    currentPrefix: PalettePrefix?,
    input: String,
): Pair<PalettePrefix?, String> {
    val detected = if (currentPrefix == null && input.isNotEmpty()) PalettePrefix.fromChar(input.first()) else null
    return if (detected != null) {
        detected to input.drop(1).trimStart()
    } else {
        currentPrefix to input
    }
}

private fun buildAppCommands(
    labels: CommandLabels,
    isPlaying: Boolean,
    hasTrack: Boolean,
    isDarkTheme: Boolean,
    playerViewModel: PlayerViewModel,
    onOpenNowPlaying: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleOfflineMode: () -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenSettings: () -> Unit,
): List<Command> =
    listOf(
        Command(
            id = "play_pause",
            title = labels.playPause,
            keywords = listOf("play", "pause", "reproducir", "pausar", "musica"),
            icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
            visible = { hasTrack },
            run = { playerViewModel.togglePlayPause() },
        ),
        Command(
            id = "next_track",
            title = labels.nextTrack,
            keywords = listOf("next", "skip", "siguiente", "saltar"),
            icon = Icons.Default.SkipNext,
            visible = { hasTrack },
            run = { playerViewModel.playNext() },
        ),
        Command(
            id = "prev_track",
            title = labels.prevTrack,
            keywords = listOf("previous", "prev", "anterior"),
            icon = Icons.Default.SkipPrevious,
            visible = { hasTrack },
            run = { playerViewModel.playPrevious() },
        ),
        Command(
            id = "toggle_shuffle",
            title = labels.toggleShuffle,
            keywords = listOf("shuffle", "aleatorio", "mezclar"),
            icon = Icons.Default.Shuffle,
            run = { playerViewModel.toggleShuffle() },
        ),
        Command(
            id = "toggle_repeat",
            title = labels.toggleRepeat,
            keywords = listOf("repeat", "repetir", "loop"),
            icon = Icons.Default.Repeat,
            run = { playerViewModel.toggleRepeat() },
        ),
        Command(
            id = "toggle_mute",
            title = labels.toggleMute,
            keywords = listOf("mute", "silenciar", "volumen", "sonido"),
            icon = Icons.AutoMirrored.Filled.VolumeOff,
            run = { playerViewModel.toggleMute() },
        ),
        Command(
            id = "toggle_favorite",
            title = labels.toggleFavorite,
            keywords = listOf("like", "favorite", "favorito", "corazon"),
            icon = Icons.Default.Favorite,
            visible = { hasTrack },
            run = { playerViewModel.toggleFavorite() },
        ),
        Command(
            id = "open_now_playing",
            title = labels.openNowPlaying,
            keywords = listOf("now playing", "reproductor", "pantalla completa", "letras"),
            icon = Icons.Default.OpenInFull,
            visible = { hasTrack },
            run = onOpenNowPlaying,
        ),
        Command(
            id = "toggle_theme",
            title = labels.toggleTheme,
            keywords = listOf("theme", "dark", "light", "tema", "oscuro", "claro"),
            icon = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
            run = onToggleTheme,
        ),
        Command(
            id = "toggle_offline",
            title = labels.toggleOffline,
            keywords = listOf("offline", "sin conexion", "desconectado", "red"),
            icon = Icons.Default.CloudOff,
            run = onToggleOfflineMode,
        ),
        Command(
            id = "check_updates",
            title = labels.checkUpdates,
            keywords = listOf("update", "updates", "actualizar", "version"),
            icon = Icons.Default.SystemUpdate,
            run = onCheckUpdates,
        ),
        Command(
            id = "open_settings",
            title = labels.openSettings,
            keywords = listOf("settings", "ajustes", "preferencias", "configuracion"),
            icon = Icons.Default.Settings,
            run = onOpenSettings,
        ),
    )
