@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.DockedInitialTab
import com.github.adriianh.core.domain.usecase.settings.GetSettingsUseCase
import com.github.adriianh.core.domain.usecase.settings.UpdateSettingsUseCase
import com.github.adriianh.melo.theme.LocalAppearanceState
import com.github.adriianh.melo.ui.dock.DOCK_NAV_VISIBILITY_ANIM_MS
import com.github.adriianh.melo.ui.dock.DockBottomMargin
import com.github.adriianh.melo.ui.dock.DockInsets
import com.github.adriianh.melo.ui.dock.DockSelectionBarClearance
import com.github.adriianh.melo.ui.dock.LocalDockInsets
import com.github.adriianh.melo.ui.dock.LocalDockInsetsHolder
import com.github.adriianh.melo.ui.dock.MeloDock
import com.github.adriianh.melo.ui.dock.rememberDockScrollState
import com.github.adriianh.melo.ui.dock.resolveDockHeight
import com.github.adriianh.melo.ui.navigation.MainTab
import com.github.adriianh.melo.ui.navigation.ScreenRoute
import com.github.adriianh.melo.ui.player.DesktopNowPlayingDockedPane
import com.github.adriianh.melo.ui.player.PanelSection
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.ui.playlist.editor.PlaylistEditorTarget
import com.github.adriianh.melo.util.LocalMeloColors
import com.github.adriianh.melo.util.MeloMotion
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

val LocalSelectionMode = compositionLocalOf { mutableStateOf(false) }

@Suppress("LongParameterList")
@Composable
fun AdaptiveScaffold(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    onOpenNowPlaying: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenAccountSettings: () -> Unit = onOpenSettings,
    onOpenStatistics: () -> Unit = {},
    onOpenLogin: () -> Unit = {},
    onLogout: () -> Unit = {},
    onOpenCommandPalette: () -> Unit = {},
    onCreatePlaylist: () -> Unit = {},
    onEditPlaylist: (PlaylistEditorTarget) -> Unit = {},
    onOpenLikedMusic: () -> Unit = { onTabSelected(MainTab.LIBRARY) },
    onPlaylistClick: (String, String, String?, String) -> Unit = { _, _, _, _ -> },
    onAlbumClick: (String) -> Unit = {},
    onArtistClick: (String) -> Unit = {},
    isDarkTheme: Boolean = true,
    reduceMotion: Boolean = false,
    sidebarToggleTick: Int = 0,
    isSelectionMode: Boolean = false,
    hasTrack: Boolean = false,
    isNowPlayingExpanded: Boolean = false,
    compactDockUnified: Boolean = true,
    dockGlowFactor: Float = 1f,
    currentDestinationKey: Any? = selectedTab,
    onToggleTheme: () -> Unit = {},
    content: @Composable (MainTab, PaddingValues) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val chromeMode = resolveNavigationChromeMode(maxWidth)

        if (chromeMode == NavigationChromeMode.SIDEBAR) {
            val dockInsetsHolder = LocalDockInsetsHolder.current
            SideEffect {
                dockInsetsHolder?.insets =
                    DockInsets(
                        dockHeight = 0.dp,
                        systemBottomInset = 0.dp,
                        bottomMargin = 0.dp,
                    )
            }
            DesktopMainLayout(
                selectedTab = selectedTab,
                onTabSelected = onTabSelected,
                onOpenNowPlaying = onOpenNowPlaying,
                onOpenSettings = onOpenSettings,
                onOpenAccountSettings = onOpenAccountSettings,
                onOpenStatistics = onOpenStatistics,
                isStatisticsSelected = currentDestinationKey == ScreenRoute.Statistics,
                onOpenLogin = onOpenLogin,
                onLogout = onLogout,
                onOpenCommandPalette = onOpenCommandPalette,
                onCreatePlaylist = onCreatePlaylist,
                onEditPlaylist = onEditPlaylist,
                onOpenLikedMusic = onOpenLikedMusic,
                onPlaylistClick = onPlaylistClick,
                onAlbumClick = onAlbumClick,
                onArtistClick = onArtistClick,
                isDarkTheme = isDarkTheme,
                reduceMotion = reduceMotion,
                sidebarToggleTick = sidebarToggleTick,
                onToggleTheme = onToggleTheme,
                content = { padding -> content(selectedTab, padding) },
            )
        } else {
            MobileMainLayout(
                selectedTab = selectedTab,
                onTabSelected = onTabSelected,
                onOpenNowPlaying = onOpenNowPlaying,
                isDarkTheme = isDarkTheme,
                reduceMotion = reduceMotion,
                isSelectionMode = isSelectionMode,
                hasTrack = hasTrack,
                isNowPlayingExpanded = isNowPlayingExpanded,
                compactDockUnified = compactDockUnified,
                dockGlowFactor = dockGlowFactor,
                currentDestinationKey = currentDestinationKey,
                content = { padding -> content(selectedTab, padding) },
            )
        }
    }
}

@Suppress("LongParameterList", "LongMethod")
@Composable
private fun DesktopMainLayout(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAccountSettings: () -> Unit,
    onOpenStatistics: () -> Unit = {},
    isStatisticsSelected: Boolean = false,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
    onOpenCommandPalette: () -> Unit,
    onCreatePlaylist: () -> Unit,
    onEditPlaylist: (PlaylistEditorTarget) -> Unit,
    onOpenLikedMusic: () -> Unit,
    onPlaylistClick: (String, String, String?, String) -> Unit,
    onAlbumClick: (String) -> Unit,
    onArtistClick: (String) -> Unit,
    isDarkTheme: Boolean,
    reduceMotion: Boolean,
    sidebarToggleTick: Int,
    onToggleTheme: () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    val getSettingsUseCase: GetSettingsUseCase = koinInject()
    val updateSettingsUseCase: UpdateSettingsUseCase = koinInject()
    val scope = rememberCoroutineScope()
    val settings by getSettingsUseCase().collectAsState()
    val initialSettings = remember { getSettingsUseCase.getInitial() }
    val initialSection =
        remember(initialSettings) {
            when (initialSettings.dockInitialTab) {
                DockedInitialTab.QUEUE -> PanelSection.QUEUE
                DockedInitialTab.LYRICS -> PanelSection.LYRICS
                DockedInitialTab.ARTIST -> PanelSection.ARTIST
                DockedInitialTab.REMEMBER_LAST ->
                    PanelSection.entries.firstOrNull { it.name == initialSettings.lastDockedSection }
                        ?: PanelSection.QUEUE
            }
        }
    var isDesktopPaneVisible by remember { mutableStateOf(initialSettings.dockShowOnStartup) }
    var desktopPaneSection by remember { mutableStateOf(initialSection) }
    var sidebarPreference by remember { mutableStateOf(resolveInitialSidebarPreference(initialSettings)) }

    fun selectDockedSection(section: PanelSection) {
        desktopPaneSection = section
        scope.launch {
            updateSettingsUseCase { current -> current.copy(lastDockedSection = section.name) }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val availableWidth = maxWidth
        val effectiveSidebarCollapsed =
            resolveEffectiveSidebarCollapsed(
                availableWidth = availableWidth,
                isDockVisible = isDesktopPaneVisible,
                preference = sidebarPreference,
                autoCollapseEnabled = settings.sidebarAutoCollapse,
            )

        fun toggleSidebarCollapsed() {
            val next =
                nextSidebarPreferenceOnManualToggle(
                    currentlyEffectiveCollapsed = effectiveSidebarCollapsed,
                    availableWidth = availableWidth,
                    isDockVisible = isDesktopPaneVisible,
                    autoCollapseEnabled = settings.sidebarAutoCollapse,
                )
            sidebarPreference = next
            scope.launch {
                updateSettingsUseCase { current ->
                    current.copy(
                        sidebarCollapsed = next.collapsed,
                        sidebarUserPinnedExpanded = next.userPinnedExpanded,
                    )
                }
            }
        }

        LaunchedEffect(sidebarToggleTick) {
            if (sidebarToggleTick > 0) {
                toggleSidebarCollapsed()
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.weight(1f)) {
                MainSidebar(
                    selectedTab = selectedTab,
                    onTabSelected = onTabSelected,
                    onPlaylistClick = onPlaylistClick,
                    collapsed = effectiveSidebarCollapsed,
                    onToggleCollapsed = ::toggleSidebarCollapsed,
                    isDarkTheme = isDarkTheme,
                    reduceMotion = reduceMotion,
                    glowFactor = settings.resolveSidebarGlowFactor(),
                    showPlaylistsWhenCollapsed = settings.sidebarShowPlaylistsWhenCollapsed,
                    onCreatePlaylist = onCreatePlaylist,
                    onEditPlaylist = onEditPlaylist,
                    onOpenLikedMusic = onOpenLikedMusic,
                    onViewAllInLibrary = { onTabSelected(MainTab.LIBRARY) },
                    onToggleTheme = onToggleTheme,
                    onOpenSettings = onOpenSettings,
                    onOpenAccountSettings = onOpenAccountSettings,
                    onOpenStatistics = onOpenStatistics,
                    isStatisticsSelected = isStatisticsSelected,
                    onOpenLogin = onOpenLogin,
                    onLogout = onLogout,
                    onOpenCommandPalette = onOpenCommandPalette,
                )

                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .padding(top = 12.dp, bottom = 12.dp, start = 12.dp, end = 12.dp),
                ) {
                    val currentColors = LocalMeloColors.current
                    val contentBgBrush =
                        if (currentColors.reduceTransparency) {
                            SolidColor(currentColors.surface1)
                        } else {
                            val glassTint =
                                if (isDarkTheme) currentColors.glassSurface else Color.Black.copy(alpha = 0.5f)
                            Brush.verticalGradient(
                                colors =
                                    listOf(
                                        glassTint.copy(alpha = if (isDarkTheme) 0.18f else 0.12f),
                                        glassTint.copy(alpha = if (isDarkTheme) 0.06f else 0.04f),
                                    ),
                            )
                        }

                    Box(
                        modifier =
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .background(contentBgBrush)
                                .border(
                                    width = 0.5.dp,
                                    color =
                                        if (isDarkTheme) {
                                            currentColors.border.copy(alpha = 0.2f)
                                        } else {
                                            Color.Black.copy(alpha = 0.12f)
                                        },
                                    shape = RoundedCornerShape(20.dp),
                                ),
                    ) {
                        Scaffold(
                            containerColor = Color.Transparent,
                        ) { paddingValues ->
                            content(paddingValues)
                        }
                    }

                    DesktopPlayerBar(
                        onOpenNowPlaying = onOpenNowPlaying,
                        onToggleLyrics = {
                            isDesktopPaneVisible = true
                            selectDockedSection(PanelSection.LYRICS)
                        },
                        onToggleQueue = {
                            isDesktopPaneVisible = true
                            selectDockedSection(PanelSection.QUEUE)
                        },
                        onToggleDockedPane = {
                            isDesktopPaneVisible = !isDesktopPaneVisible
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                AnimatedVisibility(
                    visible = isDesktopPaneVisible,
                    enter =
                        expandHorizontally(
                            expandFrom = Alignment.End,
                            animationSpec = MeloMotion.medium(),
                        ) + fadeIn(animationSpec = MeloMotion.fast()),
                    exit =
                        shrinkHorizontally(
                            shrinkTowards = Alignment.End,
                            animationSpec = MeloMotion.medium(),
                        ) + fadeOut(animationSpec = MeloMotion.fast()),
                ) {
                    DesktopNowPlayingDockedPane(
                        onExpandToFullscreen = onOpenNowPlaying,
                        onClose = { isDesktopPaneVisible = false },
                        onArtistClick = onArtistClick,
                        onAlbumClick = onAlbumClick,
                        selectedSection = desktopPaneSection,
                        onSectionChange = ::selectDockedSection,
                    )
                }
            }
        }
    }
}

@Suppress("LongMethod", "LongParameterList")
@Composable
private fun MobileMainLayout(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    onOpenNowPlaying: () -> Unit,
    isDarkTheme: Boolean = true,
    reduceMotion: Boolean = false,
    isSelectionMode: Boolean = false,
    hasTrack: Boolean = false,
    isNowPlayingExpanded: Boolean = false,
    compactDockUnified: Boolean = true,
    dockGlowFactor: Float = 1f,
    currentDestinationKey: Any? = selectedTab,
    content: @Composable (PaddingValues) -> Unit,
) {
    val effectiveReduceMotion =
        reduceMotion || LocalAppearanceState.current.isReducedMotion || rememberPrefersReducedMotion()
    val dockScrollState = rememberDockScrollState()

    LaunchedEffect(selectedTab, currentDestinationKey) {
        dockScrollState.show()
    }

    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val isDockHidden = isSelectionMode || isNowPlayingExpanded || isImeVisible

    val targetDockHeight =
        resolveDockHeight(
            hasTrack = hasTrack,
            isNavVisible = dockScrollState.isNavVisible,
            isUnified = compactDockUnified,
            isDockHidden = isDockHidden,
        )
    val animatedDockHeight by animateDpAsState(
        targetValue = targetDockHeight,
        animationSpec =
            if (effectiveReduceMotion) {
                snap()
            } else {
                tween(durationMillis = DOCK_NAV_VISIBILITY_ANIM_MS, easing = FastOutSlowInEasing)
            },
        label = "mobileDockHeight",
    )

    val effectiveClearanceHeight =
        if (isSelectionMode && !isImeVisible) {
            DockSelectionBarClearance
        } else {
            animatedDockHeight
        }
    val dockInsets =
        DockInsets(
            dockHeight = effectiveClearanceHeight,
            systemBottomInset = navBarBottom,
            bottomMargin = if (effectiveClearanceHeight > 0.dp) DockBottomMargin else 0.dp,
        )

    val dockInsetsHolder = LocalDockInsetsHolder.current
    SideEffect {
        dockInsetsHolder?.insets = dockInsets
    }

    val dockEnter =
        if (effectiveReduceMotion) {
            EnterTransition.None
        } else {
            slideInVertically(
                initialOffsetY = { it },
                animationSpec = MeloMotion.medium(),
            ) + fadeIn(animationSpec = MeloMotion.fast())
        }
    val dockExit =
        if (effectiveReduceMotion) {
            ExitTransition.None
        } else {
            slideOutVertically(
                targetOffsetY = { it },
                animationSpec = MeloMotion.medium(),
            ) + fadeOut(animationSpec = MeloMotion.fast())
        }

    CompositionLocalProvider(LocalDockInsets provides dockInsets) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .nestedScroll(dockScrollState.nestedScrollConnection),
        ) {
            content(PaddingValues(bottom = dockInsets.totalBottomInset))

            AnimatedVisibility(
                visible = !isDockHidden,
                enter = dockEnter,
                exit = dockExit,
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                MeloDock(
                    selectedTab = selectedTab,
                    onTabSelected = onTabSelected,
                    hasTrack = hasTrack,
                    isNavVisible = dockScrollState.isNavVisible,
                    isUnified = compactDockUnified,
                    reduceMotion = effectiveReduceMotion,
                    isDarkTheme = isDarkTheme,
                    glowFactor = dockGlowFactor,
                ) { miniPlayerModifier ->
                    MobilePlayerBarContent(
                        onOpenNowPlaying = onOpenNowPlaying,
                        reduceMotion = effectiveReduceMotion,
                        modifier = miniPlayerModifier,
                    )
                }
            }
        }
    }
}
