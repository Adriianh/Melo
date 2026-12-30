@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.app

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.model.update.AppRelease
import com.github.adriianh.core.domain.player.PlaybackEvent
import com.github.adriianh.core.domain.player.PlaybackManager
import com.github.adriianh.core.domain.repository.OfflineRepository
import com.github.adriianh.core.domain.usecase.settings.UpdateSettingsUseCase
import com.github.adriianh.core.domain.usecase.stats.ClearListeningHistoryUseCase
import com.github.adriianh.core.util.MeloVersion
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.appearance_draft_discard
import com.github.adriianh.melo.resources.appearance_draft_discard_message
import com.github.adriianh.melo.resources.appearance_draft_discard_title
import com.github.adriianh.melo.resources.common_action_undo
import com.github.adriianh.melo.resources.merge_review_appended_snackbar
import com.github.adriianh.melo.resources.merge_review_created_snackbar
import com.github.adriianh.melo.resources.merge_review_skipped_local_suffix
import com.github.adriianh.melo.resources.playback_age_restricted_action_sign_in
import com.github.adriianh.melo.resources.playback_age_restricted_sign_in
import com.github.adriianh.melo.resources.playback_age_restricted_skipped
import com.github.adriianh.melo.resources.track_snackbar_added_to_playlist
import com.github.adriianh.melo.resources.track_snackbar_batch_added_to_playlist
import com.github.adriianh.melo.ui.SidebarUiState
import com.github.adriianh.melo.ui.SidebarViewModel
import com.github.adriianh.melo.ui.components.dialogs.AddToPlaylistSheet
import com.github.adriianh.melo.ui.components.feedback.MeloSnackbarHost
import com.github.adriianh.melo.ui.dock.LocalDockInsets
import com.github.adriianh.melo.ui.i18n.UiText
import com.github.adriianh.melo.ui.library.LibraryViewModel
import com.github.adriianh.melo.ui.login.LoginDialog
import com.github.adriianh.melo.ui.login.LoginViewModel
import com.github.adriianh.melo.ui.navigation.ScreenRoute
import com.github.adriianh.melo.ui.palette.CommandPaletteHost
import com.github.adriianh.melo.ui.player.NowPlayingScreen
import com.github.adriianh.melo.ui.player.PlayerViewModel
import com.github.adriianh.melo.ui.player.components.NowPlayingLyricsConfig
import com.github.adriianh.melo.ui.playlist.editor.PinnedPlaylistSummary
import com.github.adriianh.melo.ui.playlist.editor.PlaylistEditorDialog
import com.github.adriianh.melo.ui.playlist.editor.PlaylistEditorTarget
import com.github.adriianh.melo.ui.playlist.merge.LocalPlaylistBatchSelection
import com.github.adriianh.melo.ui.playlist.merge.MergeReviewDialog
import com.github.adriianh.melo.ui.playlist.merge.MergeReviewViewModel
import com.github.adriianh.melo.ui.playlist.merge.PlaylistBatchSelectionBar
import com.github.adriianh.melo.ui.settings.ChangelogDialog
import com.github.adriianh.melo.ui.settings.SettingsCategory
import com.github.adriianh.melo.ui.settings.SettingsConfirmDialog
import com.github.adriianh.melo.ui.settings.SettingsModal
import com.github.adriianh.melo.ui.settings.UpdateViewModel
import com.github.adriianh.melo.ui.settings.appearance.AppearancePeekOverlayBar
import com.github.adriianh.melo.ui.settings.appearance.AppearanceViewModel
import com.github.adriianh.melo.ui.settings.rememberSettingsActions
import com.github.adriianh.melo.ui.share.ShareDialogHost
import com.github.adriianh.melo.ui.shortcuts.ShortcutsHelpSheet
import com.github.adriianh.melo.ui.wrapped.WrappedScreen
import com.github.adriianh.melo.util.MeloMotion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun AppOverlaysHost(
    titleBar: @Composable () -> Unit,
    appState: AppState,
    overlayState: AppOverlayState,
    coroutineScope: CoroutineScope,
    playerViewModel: PlayerViewModel,
    loginViewModel: LoginViewModel,
    updateViewModel: UpdateViewModel,
    appearanceViewModel: AppearanceViewModel,
    updateSettingsUseCase: UpdateSettingsUseCase,
    offlineRepository: OfflineRepository,
    onToggleTheme: () -> Unit,
    onToggleSidebar: () -> Unit = {},
) {
    NowPlayingOverlay(
        titleBar = titleBar,
        appState = appState,
        settings = overlayState.settings,
        coroutineScope = coroutineScope,
        updateSettingsUseCase = updateSettingsUseCase,
    )

    LoginOrChangelogOverlay(
        appState = appState,
        postUpdateRelease = overlayState.postUpdateRelease,
        loginViewModel = loginViewModel,
        updateViewModel = updateViewModel,
        coroutineScope = coroutineScope,
        updateSettingsUseCase = updateSettingsUseCase,
    )

    if (appState.showSettingsSheet) {
        val appearanceUiState by appearanceViewModel.uiState.collectAsState()
        var confirmDiscardAppearance by remember { mutableStateOf(false) }

        SettingsModalOverlay(
            appState = appState,
            overlayState = overlayState,
            coroutineScope = coroutineScope,
            loginViewModel = loginViewModel,
            updateSettingsUseCase = updateSettingsUseCase,
            offlineRepository = offlineRepository,
            visible = !appearanceUiState.isPeekingApp,
            onRequestClose = {
                if (appearanceUiState.hasUnsavedChanges) {
                    confirmDiscardAppearance = true
                } else {
                    appState.closeSettings()
                }
            },
        )

        Box(
            modifier = Modifier.fillMaxSize().padding(bottom = 24.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            AppearancePeekOverlayBar(
                visible = appearanceUiState.isPeekingApp,
                onReturnToSettings = { appearanceViewModel.setPeekingApp(false) },
                onDiscard = { appearanceViewModel.discardChanges() },
                onSave = { appearanceViewModel.saveChanges() },
            )
        }

        if (confirmDiscardAppearance) {
            SettingsConfirmDialog(
                title = stringResource(Res.string.appearance_draft_discard_title),
                message = stringResource(Res.string.appearance_draft_discard_message),
                confirmText = stringResource(Res.string.appearance_draft_discard),
                icon = Icons.Default.RestartAlt,
                onConfirm = {
                    confirmDiscardAppearance = false
                    appearanceViewModel.discardChanges()
                    appState.closeSettings()
                },
                onDismiss = { confirmDiscardAppearance = false },
            )
        }
    }

    if (appState.showCommandPalette) {
        AppCommandPaletteOverlay(
            appState = appState,
            overlayState = overlayState,
            coroutineScope = coroutineScope,
            playerViewModel = playerViewModel,
            updateViewModel = updateViewModel,
            updateSettingsUseCase = updateSettingsUseCase,
            onToggleTheme = onToggleTheme,
            onToggleSidebar = onToggleSidebar,
        )
    }

    if (appState.showShortcutsHelp) {
        ShortcutsHelpSheet(
            isCompact = overlayState.isCompact,
            onCustomize = { appState.openSettings(category = SettingsCategory.SHORTCUTS) },
            onDismiss = { appState.showShortcutsHelp = false },
        )
    }

    appState.playlistEditorTarget?.let { target ->
        PlaylistEditorOverlay(
            target = target,
            appState = appState,
            overlayState = overlayState,
        )
    }

    GlobalPlaylistMergeOverlay(
        appState = appState,
        overlayState = overlayState,
    )

    GlobalAddToPlaylistOverlay(appState = appState)

    appState.activeWrappedYear?.let { year ->
        WrappedScreen(
            year = year,
            reduceMotion = overlayState.settings.reduceMotion,
            onClose = appState::closeWrapped,
            onShowFeedback = { msg ->
                appState.snackbarState.show(msg = msg, vector = Icons.Default.Check)
            },
        )
    }

    ShareDialogHost()

    PlaybackEventFeedbackEffect(appState = appState)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        MeloSnackbarHost(state = appState.snackbarState)
    }
}

@Composable
private fun PlaybackEventFeedbackEffect(appState: AppState) {
    val playbackManager: PlaybackManager = koinInject()

    LaunchedEffect(playbackManager) {
        playbackManager.events.collect { event ->
            when (event) {
                is PlaybackEvent.AgeRestricted -> {
                    val msgRes =
                        if (event.skippedToNext) {
                            Res.string.playback_age_restricted_skipped
                        } else {
                            Res.string.playback_age_restricted_sign_in
                        }
                    appState.snackbarState.show(
                        msg = UiText.Resource(msgRes, listOf(event.track.title)),
                        vector = Icons.Default.Lock,
                        action = UiText.Resource(Res.string.playback_age_restricted_action_sign_in),
                        onAction = { appState.showLoginDialog = true },
                    )
                }

                is PlaybackEvent.Error -> {
                    if (event.message.isNotBlank()) {
                        appState.snackbarState.show(
                            msg = event.message,
                            vector = Icons.Default.ErrorOutline,
                        )
                    }
                }

                is PlaybackEvent.TrackStarted -> Unit
            }
        }
    }
}

@Composable
private fun GlobalAddToPlaylistOverlay(appState: AppState) {
    val tracks = appState.globalAddToPlaylistTracks
    if (tracks.isNullOrEmpty()) return
    val libraryViewModel: LibraryViewModel = koinViewModel()
    val libraryState by libraryViewModel.uiState.collectAsState()
    val accent = MaterialTheme.colorScheme.primary
    val containingIds by remember(tracks) {
        if (tracks.size == 1) {
            libraryViewModel.getPlaylistIdsForTrack(tracks.first().id)
        } else {
            flowOf(emptySet())
        }
    }.collectAsState(initial = emptySet())

    fun addTracksToTarget(
        playlistId: Long,
        playlistName: String,
    ) {
        if (tracks.size == 1) {
            libraryViewModel.addTrackToPlaylist(playlistId, tracks.first()) {
                appState.snackbarState.show(
                    msg = UiText.Resource(Res.string.track_snackbar_added_to_playlist, listOf(playlistName)),
                    vector = Icons.AutoMirrored.Filled.PlaylistPlay,
                    actionColor = accent,
                )
            }
        } else {
            libraryViewModel.addTracksToPlaylist(playlistId, tracks) { count ->
                appState.snackbarState.show(
                    msg =
                        UiText.Plural(
                            res = Res.plurals.track_snackbar_batch_added_to_playlist,
                            quantity = count,
                            args = listOf(count, playlistName),
                        ),
                    vector = Icons.AutoMirrored.Filled.PlaylistPlay,
                    actionColor = accent,
                )
            }
        }
    }

    AddToPlaylistSheet(
        tracks = tracks,
        playlists = libraryState.customPlaylists,
        containingPlaylistIds = containingIds,
        onDismissRequest = { appState.globalAddToPlaylistTracks = null },
        onSelectPlaylist = { playlist -> addTracksToTarget(playlist.id, playlist.name) },
        onCreatePlaylistAndAdd = { name ->
            libraryViewModel.createPlaylist(name) { id -> addTracksToTarget(id, name) }
        },
    )
}

@Suppress("LongMethod")
@Composable
private fun GlobalPlaylistMergeOverlay(
    appState: AppState,
    overlayState: AppOverlayState,
) {
    val batchController = LocalPlaylistBatchSelection.current
    val mergeViewModel: MergeReviewViewModel = koinViewModel()
    val libraryViewModel: LibraryViewModel = koinViewModel()
    val mergeState by mergeViewModel.uiState.collectAsState()
    val libraryState by libraryViewModel.uiState.collectAsState()
    val accent = MaterialTheme.colorScheme.primary

    if (batchController != null) {
        val isMobileDockMode = LocalDockInsets.current.dockHeight > 0.dp
        val barBottomPadding = if (isMobileDockMode) 0.dp else 96.dp
        Box(
            modifier = Modifier.fillMaxSize().padding(bottom = barBottomPadding),
            contentAlignment = Alignment.BottomCenter,
        ) {
            PlaylistBatchSelectionBar(controller = batchController)
        }
    }

    val createdTemplate = stringResource(Res.string.merge_review_created_snackbar, "__NAME__", 0)
    val appendedTemplate = stringResource(Res.string.merge_review_appended_snackbar, 0, "__NAME__")
    val skippedTemplate = stringResource(Res.string.merge_review_skipped_local_suffix, 0)
    val undoLabel = stringResource(Res.string.common_action_undo)

    MergeReviewDialog(
        state = mergeState,
        availableLocalPlaylists = libraryState.customPlaylists,
        availableRemotePlaylists = libraryState.playlists,
        reduceMotion = overlayState.settings.reduceMotion,
        viewModel = mergeViewModel,
        onCreated = { result, createdName ->
            val base = createdTemplate.replace("__NAME__", createdName).replace("0", result.addedCount.toString())
            val msg =
                if (result.skippedLocalOnlyCount > 0) {
                    base + skippedTemplate.replace("0", result.skippedLocalOnlyCount.toString())
                } else {
                    base
                }
            appState.snackbarState.show(
                msg = msg,
                vector = Icons.Default.Check,
                action = result.undoAction?.let { undoLabel },
                actionColor = accent,
                onAction = result.undoAction?.let { action -> { mergeViewModel.undoMerge(action) } },
            )
        },
        onAppended = { result, targetName ->
            val base = appendedTemplate.replace("__NAME__", targetName).replace("0", result.addedCount.toString())
            val msg =
                if (result.skippedLocalOnlyCount > 0) {
                    base + skippedTemplate.replace("0", result.skippedLocalOnlyCount.toString())
                } else {
                    base
                }
            appState.snackbarState.show(
                msg = msg,
                vector = Icons.Default.Check,
                action = result.undoAction?.let { undoLabel },
                actionColor = accent,
                onAction = result.undoAction?.let { action -> { mergeViewModel.undoMerge(action) } },
            )
        },
    )
}

@Composable
private fun PlaylistEditorOverlay(
    target: PlaylistEditorTarget,
    appState: AppState,
    overlayState: AppOverlayState,
) {
    val sidebarViewModel: SidebarViewModel = koinViewModel()
    val sidebarState by sidebarViewModel.uiState.collectAsState()
    val currentEditedId =
        when (target) {
            is PlaylistEditorTarget.Create -> null
            is PlaylistEditorTarget.EditLocal -> "local:${target.playlist.id}"
            is PlaylistEditorTarget.EditRemote -> target.playlist.id
        }
    val pinnedPlaylists = buildPinnedPlaylistSummaries(sidebarState, excludedId = currentEditedId)

    PlaylistEditorDialog(
        target = target,
        isLoggedIn = !overlayState.settings.sessionCookies.isNullOrBlank(),
        isCompact = overlayState.isCompact,
        reduceMotion = overlayState.settings.reduceMotion,
        existingNames = sidebarState.allExistingPlaylistNames,
        totalPinnedCount = sidebarState.totalUserPinnedCount,
        pinnedPlaylists = pinnedPlaylists,
        onUnpinPlaylist = { item ->
            sidebarViewModel.unpinPlaylist(id = item.id, isLocal = item.isLocal, localId = item.localId)
        },
        onSaved = {
            appState.closePlaylistEditor()
            sidebarViewModel.refreshLibrary()
        },
        onDeleted = {
            appState.closePlaylistEditor()
            sidebarViewModel.refreshLibrary()
        },
        onDismiss = appState::closePlaylistEditor,
    )
}

private fun buildPinnedPlaylistSummaries(
    sidebarState: SidebarUiState,
    excludedId: String?,
): List<PinnedPlaylistSummary> =
    buildList {
        sidebarState.localPlaylists
            .filter { it.pinned }
            .forEach { playlist ->
                add(
                    playlist.pinOrder to
                        PinnedPlaylistSummary(
                            id = "local:${playlist.id}",
                            title = playlist.name,
                            isLocal = true,
                            localId = playlist.id,
                            coverMode = playlist.coverMode,
                            coverUri = playlist.coverUri,
                            autoArtworks = playlist.artworks,
                            accent = playlist.accent,
                            icon = playlist.icon,
                        ),
                )
            }
        sidebarState.playlists.forEach { remote ->
            val identity = sidebarState.remoteIdentities[remote.id]
            if (identity?.pinned == true) {
                add(
                    identity.pinOrder to
                        PinnedPlaylistSummary(
                            id = remote.id,
                            title = remote.title,
                            isLocal = false,
                            localId = null,
                            coverMode = identity.coverMode,
                            coverUri = identity.coverUri,
                            autoArtworks = listOfNotNull(remote.artworkUrl),
                            accent = identity.accent,
                            icon = identity.icon,
                        ),
                )
            }
        }
    }.sortedWith(compareBy<Pair<Int, PinnedPlaylistSummary>> { it.first }.thenBy { it.second.title.lowercase() })
        .map { it.second }
        .filterNot { it.id == excludedId }

@Composable
private fun SettingsModalOverlay(
    appState: AppState,
    overlayState: AppOverlayState,
    coroutineScope: CoroutineScope,
    loginViewModel: LoginViewModel,
    updateSettingsUseCase: UpdateSettingsUseCase,
    offlineRepository: OfflineRepository,
    visible: Boolean,
    onRequestClose: () -> Unit,
) {
    val clearListeningHistoryUseCase: ClearListeningHistoryUseCase = koinInject()
    val settingsActions =
        rememberSettingsActions(
            coroutineScope = coroutineScope,
            updateSettingsUseCase = updateSettingsUseCase,
            offlineRepository = offlineRepository,
            clearListeningHistoryUseCase = clearListeningHistoryUseCase,
            loginViewModel = loginViewModel,
            snackbarState = appState.snackbarState,
            onOpenLogin = {
                appState.showSettingsSheet = false
                appState.showLoginDialog = true
            },
            onLogout = {
                appState.showSettingsSheet = false
                loginViewModel.logout()
            },
        )
    SettingsModal(
        settings = overlayState.settings,
        isLoggedIn = !overlayState.settings.sessionCookies.isNullOrBlank(),
        profiles = overlayState.loginState.profiles,
        activePageId = overlayState.loginState.activePageId,
        isLoadingProfiles = overlayState.loginState.isLoadingProfiles,
        isSwitchingProfile = overlayState.loginState.isSwitchingProfile,
        profilesError = overlayState.loginState.profilesError,
        actions = settingsActions,
        visible = visible,
        initialCategory = appState.settingsInitialCategory,
        highlightedSettingId = appState.highlightedSettingId,
        onDismiss = onRequestClose,
    )
}

@Composable
private fun NowPlayingOverlay(
    titleBar: @Composable () -> Unit,
    appState: AppState,
    settings: Settings,
    coroutineScope: CoroutineScope,
    updateSettingsUseCase: UpdateSettingsUseCase,
) {
    AnimatedVisibility(
        visible = appState.isNowPlayingExpanded,
        enter =
            slideInVertically(initialOffsetY = { it }, animationSpec = MeloMotion.slow()) +
                fadeIn(animationSpec = MeloMotion.medium()),
        exit =
            slideOutVertically(targetOffsetY = { it }, animationSpec = MeloMotion.slow()) +
                fadeOut(animationSpec = MeloMotion.medium()),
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
                        current.copy(playerShowRemainingTime = !current.playerShowRemainingTime)
                    }
                }
            },
            lyricsConfig = settings.toNowPlayingLyricsConfig(),
            idleHideDelayMs = settings.resolvedFullscreenIdleHideDelayMs(),
            keepScreenOn = settings.nowPlayingKeepScreenOn,
            lyricsToggleTick = appState.lyricsToggleTick,
            queueToggleTick = appState.queueToggleTick,
            initialShowLyricsOverride = appState.lastNowPlayingShowLyrics,
            onShowLyricsChanged = { appState.lastNowPlayingShowLyrics = it },
            onCollapse = { appState.isNowPlayingExpanded = false },
            onArtistClick = { id -> appState.navigateFromOverlay(ScreenRoute.Artist(id)) },
            onAlbumClick = { id -> appState.navigateFromOverlay(ScreenRoute.Album(id)) },
            onAlbumWithArtistClick = { album, artist ->
                appState.navigateFromOverlay(ScreenRoute.Album(id = album, title = album, author = artist))
            },
            onPlaylistClick = { id -> appState.navigateFromOverlay(ScreenRoute.Playlist(id)) },
        )
    }
}

@Composable
private fun LoginOrChangelogOverlay(
    appState: AppState,
    postUpdateRelease: AppRelease?,
    loginViewModel: LoginViewModel,
    updateViewModel: UpdateViewModel,
    coroutineScope: CoroutineScope,
    updateSettingsUseCase: UpdateSettingsUseCase,
) {
    if (appState.showLoginDialog) {
        LoginDialog(
            viewModel = loginViewModel,
            onDismiss = { appState.showLoginDialog = false },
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
}

@Composable
private fun AppCommandPaletteOverlay(
    appState: AppState,
    overlayState: AppOverlayState,
    coroutineScope: CoroutineScope,
    playerViewModel: PlayerViewModel,
    updateViewModel: UpdateViewModel,
    updateSettingsUseCase: UpdateSettingsUseCase,
    onToggleTheme: () -> Unit,
    onToggleSidebar: () -> Unit,
) {
    CommandPaletteHost(
        settings = overlayState.settings,
        updateState = overlayState.updateState,
        isLoggedIn = !overlayState.settings.sessionCookies.isNullOrBlank(),
        isDarkTheme = overlayState.isDarkTheme,
        isOfflineMode = overlayState.isOfflineMode,
        hasTrack = overlayState.hasTrack,
        isPlaying = overlayState.isPlaying,
        isCompact = overlayState.isCompact,
        appScope = coroutineScope,
        playerViewModel = playerViewModel,
        onSelectTab = appState::selectTabFromOverlay,
        onOpenAlbum = { id, title, artwork, author ->
            appState.navigateFromOverlay(ScreenRoute.Album(id, title, artwork, author))
        },
        onOpenArtist = { id, name, artwork ->
            appState.navigateFromOverlay(ScreenRoute.Artist(id, name, artwork))
        },
        onOpenPlaylist = { id, title, artwork, author ->
            appState.navigateFromOverlay(ScreenRoute.Playlist(id, title, artwork, author))
        },
        onOpenSettings = appState::openSettings,
        onOpenNowPlaying = appState::openNowPlaying,
        onCreatePlaylist = { appState.openCreatePlaylistDialog() },
        onToggleTheme = onToggleTheme,
        onToggleSidebar = onToggleSidebar,
        onToggleOfflineMode = {
            coroutineScope.launch {
                updateSettingsUseCase { current -> current.copy(offlineMode = !current.offlineMode) }
            }
        },
        onCheckUpdates = {
            updateViewModel.checkForUpdates(overlayState.settings.updateChannel)
            appState.openSettings(category = SettingsCategory.UPDATES)
        },
        onDismiss = { appState.showCommandPalette = false },
    )
}

internal fun Settings.toNowPlayingLyricsConfig(): NowPlayingLyricsConfig =
    NowPlayingLyricsConfig(
        blurEnabled = lyricsBlurEnabled,
        activeLineZoom = lyricsActiveLineZoom,
        fontScaleFactor = resolvedLyricsFontScale(),
        lineSpacingDp = resolvedLyricsLineSpacingDp(),
        activeLineWeight = lyricsActiveLineWeight,
        inactiveOpacity = resolvedLyricsInactiveOpacity(),
        alignment = lyricsAlignment,
        activeLineColor = lyricsActiveLineColor,
        anchorPosition = lyricsAnchorPosition,
        syncOffsetMs = lyricsSyncOffsetMs,
        showSourceBadge = lyricsShowSourceBadge,
        showInstrumentalBreaks = lyricsShowInstrumentalBreaks,
        showCompactPreviewLine = lyricsShowCompactPreviewLine,
        autoResumeDelayMs = resolvedLyricsAutoResumeDelayMs(),
        keepSyncButtonOnIdle = lyricsKeepSyncButtonOnIdle,
    )
