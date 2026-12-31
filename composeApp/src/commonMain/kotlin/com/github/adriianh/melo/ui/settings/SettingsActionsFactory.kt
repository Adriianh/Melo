@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.github.adriianh.core.domain.model.NowPlayingBlurIntensity
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.repository.OfflineRepository
import com.github.adriianh.core.domain.usecase.settings.UpdateSettingsUseCase
import com.github.adriianh.core.domain.usecase.stats.ClearListeningHistoryUseCase
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.app_cache_cleared_snackbar
import com.github.adriianh.melo.resources.settings_listening_history_cleared_snackbar
import com.github.adriianh.melo.ui.components.feedback.MeloSnackbarState
import com.github.adriianh.melo.ui.i18n.UiText
import com.github.adriianh.melo.ui.login.LoginViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
internal fun rememberSettingsActions(
    coroutineScope: CoroutineScope,
    updateSettingsUseCase: UpdateSettingsUseCase,
    offlineRepository: OfflineRepository,
    clearListeningHistoryUseCase: ClearListeningHistoryUseCase,
    loginViewModel: LoginViewModel,
    snackbarState: MeloSnackbarState,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
): SettingsActions =
    remember(
        coroutineScope,
        updateSettingsUseCase,
        offlineRepository,
        clearListeningHistoryUseCase,
        loginViewModel,
        snackbarState,
        onOpenLogin,
        onLogout,
    ) {
        fun update(transform: (Settings) -> Settings) {
            coroutineScope.launch { updateSettingsUseCase(transform) }
        }

        SettingsActions(
            onAppLanguageSelected = { v -> update { it.copy(appLanguage = v) } },
            onThemeModeSelected = { v -> update { it.copy(themeMode = v) } },
            onThemePresetSelected = { v -> update { it.copy(theme = v) } },
            onDynamicColorToggle = { v -> update { it.copy(dynamicColor = v) } },
            onStatsDetailDynamicColorToggle = { v -> update { it.copy(statsDetailDynamicColor = v) } },
            onRankingsPaneDynamicColorToggle = { v -> update { it.copy(rankingsPaneDynamicColor = v) } },
            onStatsDefaultPeriodSelected = { v -> update { it.copy(statsDefaultPeriod = v) } },
            onRankingsDefaultSortSelected = { v -> update { it.copy(rankingsDefaultSort = v) } },
            onRankingsOpenDetailByDefaultToggle = { v -> update { it.copy(rankingsOpenDetailByDefault = v) } },
            onAmbientMotionToggle = { v -> update { it.copy(ambientMotion = v) } },
            onNowPlayingBlurIntensitySelected = { intensity ->
                update {
                    it.copy(
                        nowPlayingBlur = intensity != NowPlayingBlurIntensity.OFF,
                        nowPlayingBlurIntensity = intensity,
                    )
                }
            },
            onNowPlayingBackdropScrimSelected = { v -> update { it.copy(nowPlayingBackdropScrim = v) } },
            onArtworkCornerStyleSelected = { v -> update { it.copy(artworkCornerStyle = v) } },
            onArtworkCustomCornerRadiusChanged = { v -> update { it.copy(artworkCustomCornerRadiusDp = v) } },
            onReduceTransparencyToggle = { v -> update { it.copy(reduceTransparency = v) } },
            onReduceMotionToggle = { v -> update { it.copy(reduceMotion = v) } },
            onLyricsBlurToggle = { v -> update { it.copy(lyricsBlurEnabled = v) } },
            onLyricsActiveLineZoomToggle = { v -> update { it.copy(lyricsActiveLineZoom = v) } },
            onLyricsFontScaleSelected = { v -> update { it.copy(lyricsFontScale = v) } },
            onLyricsCustomFontScaleChanged = { v -> update { it.copy(lyricsCustomFontScale = v) } },
            onLyricsLineSpacingSelected = { v -> update { it.copy(lyricsLineSpacing = v) } },
            onLyricsCustomLineSpacingChanged = { v -> update { it.copy(lyricsCustomLineSpacingDp = v) } },
            onLyricsActiveLineWeightSelected = { v -> update { it.copy(lyricsActiveLineWeight = v) } },
            onLyricsInactiveOpacitySelected = { v -> update { it.copy(lyricsInactiveOpacity = v) } },
            onLyricsCustomInactiveOpacityChanged = { v -> update { it.copy(lyricsCustomInactiveOpacity = v) } },
            onLyricsAlignmentSelected = { v -> update { it.copy(lyricsAlignment = v) } },
            onLyricsActiveLineColorSelected = { v -> update { it.copy(lyricsActiveLineColor = v) } },
            onLyricsAnchorPositionSelected = { v -> update { it.copy(lyricsAnchorPosition = v) } },
            onLyricsSyncOffsetChanged = { v -> update { it.copy(lyricsSyncOffsetMs = v) } },
            onLyricsShowSourceBadgeToggle = { v -> update { it.copy(lyricsShowSourceBadge = v) } },
            onLyricsShowInstrumentalBreaksToggle = { v -> update { it.copy(lyricsShowInstrumentalBreaks = v) } },
            onLyricsShowCompactPreviewLineToggle = { v -> update { it.copy(lyricsShowCompactPreviewLine = v) } },
            onLyricsAutoResumeDelaySelected = { v -> update { it.copy(lyricsAutoResumeDelay = v) } },
            onLyricsCustomAutoResumeSecondsChanged = { v -> update { it.copy(lyricsCustomAutoResumeSeconds = v) } },
            onLyricsKeepSyncButtonOnIdleToggle = { v -> update { it.copy(lyricsKeepSyncButtonOnIdle = v) } },
            onLyricsAutoTranslateToggle = { v -> update { it.copy(lyricsAutoTranslate = v) } },
            onLyricsDefaultTargetLanguageSelected = { v -> update { it.copy(lyricsDefaultTargetLanguage = v) } },
            onNowPlayingInitialPanelSelected = { v -> update { it.copy(nowPlayingInitialPanel = v) } },
            onPlayerShowRemainingTimeToggle = { v -> update { it.copy(playerShowRemainingTime = v) } },
            onFullscreenIdleHideDelaySelected = { v -> update { it.copy(fullscreenIdleHideDelay = v) } },
            onFullscreenCustomIdleHideSecondsChanged = { v -> update { it.copy(fullscreenCustomIdleHideSeconds = v) } },
            onNowPlayingKeepScreenOnToggle = { v -> update { it.copy(nowPlayingKeepScreenOn = v) } },
            onDockShowOnStartupToggle = { v -> update { it.copy(dockShowOnStartup = v) } },
            onDockInitialTabSelected = { v -> update { it.copy(dockInitialTab = v) } },
            onDockExpandQueueByDefaultToggle = { v -> update { it.copy(dockExpandQueueByDefault = v) } },
            onDockShowSuggestionsToggle = { v -> update { it.copy(dockShowSuggestions = v) } },
            onDockCollapsedArtworkModeSelected = { v -> update { it.copy(dockCollapsedArtworkMode = v) } },
            onSidebarStartupBehaviorSelected = { v -> update { it.copy(sidebarStartupBehavior = v) } },
            onSidebarAutoCollapseToggle = { v -> update { it.copy(sidebarAutoCollapse = v) } },
            onSidebarShowPlaylistsWhenCollapsedToggle = { v ->
                update { it.copy(sidebarShowPlaylistsWhenCollapsed = v) }
            },
            onSidebarAtmosphericGlowToggle = { v -> update { it.copy(sidebarAtmosphericGlow = v) } },
            onCompactDockUnifiedToggle = { v -> update { it.copy(compactDockUnified = v) } },
            onResetNowPlayingDefaults = { update { it.resetNowPlayingDefaults() } },
            onDataSaverToggle = { v -> update { it.copy(dataSaver = v) } },
            onAudioQualitySelected = { v -> update { it.copy(audioQuality = v) } },
            onDownloadFormatSelected = { v -> update { it.copy(downloadFormat = v) } },
            onDownloadQualitySelected = { v -> update { it.copy(downloadQuality = v) } },
            onCacheSizeLimitSelected = { limit -> update { it.copy(maxOfflineSizeMb = limit.sizeMb) } },
            onOfflineModeToggle = { v -> update { it.copy(offlineMode = v) } },
            onClearCache = {
                coroutineScope.launch {
                    offlineRepository.cleanupCache(0)
                    snackbarState.show(UiText.Resource(Res.string.app_cache_cleared_snackbar))
                }
            },
            onListeningHistoryPausedToggle = { v -> update { it.copy(listeningHistoryPaused = v) } },
            onClearListeningHistory = {
                coroutineScope.launch {
                    clearListeningHistoryUseCase()
                    snackbarState.show(UiText.Resource(Res.string.settings_listening_history_cleared_snackbar))
                }
            },
            onAutoplayToggle = { v -> update { it.copy(autoplay = v) } },
            onResumeLastActiveSessionToggle = { v -> update { it.copy(resumeLastActiveSession = v) } },
            onStopPlaybackOnTaskRemovalToggle = { v -> update { it.copy(stopPlaybackOnTaskRemoval = v) } },
            onDiscordRpcToggle = { v -> update { it.copy(discordRpcEnabled = v) } },
            onDiscordTokenChanged = { v -> update { it.copy(discordRpcToken = v) } },
            onAddLocalPath = { path ->
                update { current ->
                    if (path !in current.localLibraryPaths) {
                        current.copy(localLibraryPaths = current.localLibraryPaths + path)
                    } else {
                        current
                    }
                }
            },
            onRemoveLocalPath = { path ->
                update { current ->
                    current.copy(localLibraryPaths = current.localLibraryPaths.filter { it != path })
                }
            },
            onSyncHistoryToYouTubeChanged = { v -> update { it.copy(syncHistoryToYouTube = v) } },
            onSyncLikesToYouTubeChanged = { v -> update { it.copy(syncLikesToYouTube = v) } },
            onAutoSyncLocalLikesToYouTubeChanged = { v ->
                update { it.copy(autoSyncLocalLikesToYouTube = v) }
            },
            onToggleAutoCheckUpdates = { v -> update { it.copy(autoCheckUpdates = v) } },
            onUpdateChannelSelected = { v -> update { it.copy(updateChannel = v) } },
            onSelectAccountProfile = loginViewModel::selectProfile,
            onRefreshAccountProfiles = loginViewModel::loadProfiles,
            onOpenLogin = onOpenLogin,
            onLogout = onLogout,
        )
    }
