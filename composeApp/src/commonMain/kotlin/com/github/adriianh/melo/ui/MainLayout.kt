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
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.DockedInitialTab
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.model.SurfaceStyle
import com.github.adriianh.core.domain.usecase.settings.GetSettingsUseCase
import com.github.adriianh.core.domain.usecase.settings.UpdateSettingsUseCase
import com.github.adriianh.melo.theme.LocalAppearanceState
import com.github.adriianh.melo.ui.components.drag.LocalTrackDragController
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
import com.github.adriianh.melo.ui.player.LocalDockedPaneOverlayMode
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
    queueToggleTick: Int = 0,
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
                hasTrack = hasTrack,
                sidebarToggleTick = sidebarToggleTick,
                queueToggleTick = queueToggleTick,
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

@Suppress("CyclomaticComplexMethod", "LongParameterList", "LongMethod")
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
    hasTrack: Boolean,
    sidebarToggleTick: Int,
    queueToggleTick: Int = 0,
    onToggleTheme: () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    val getSettingsUseCase: GetSettingsUseCase = koinInject()
    val updateSettingsUseCase: UpdateSettingsUseCase = koinInject()
    val scope = rememberCoroutineScope()
    val settings by getSettingsUseCase().collectAsState()
    val initialSettings = remember { getSettingsUseCase.getInitial() }
    val initialSection = remember(initialSettings) { resolveInitialDockedSection(initialSettings) }
    var isDesktopPaneVisible by remember { mutableStateOf(initialSettings.dockShowOnStartup) }
    var desktopPaneSection by remember { mutableStateOf(initialSection) }
    var sidebarPreference by remember { mutableStateOf(resolveInitialSidebarPreference(initialSettings)) }

    fun selectDockedSection(section: PanelSection) {
        desktopPaneSection = section
        scope.launch {
            updateSettingsUseCase { current -> current.copy(lastDockedSection = section.name) }
        }
    }

    fun toggleDockedSection(section: PanelSection) {
        val next =
            resolveDockedPaneToggle(
                currentlyVisible = isDesktopPaneVisible,
                currentSection = desktopPaneSection,
                requestedSection = section,
            )
        isDesktopPaneVisible = next.isVisible
        if (next.isVisible) {
            selectDockedSection(next.section)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val availableWidth = maxWidth
        val showDockedPane = isDesktopPaneVisible && hasTrack
        val effectiveSidebarCollapsed =
            resolveEffectiveSidebarCollapsed(
                availableWidth = availableWidth,
                isDockVisible = showDockedPane,
                preference = sidebarPreference,
                autoCollapseEnabled = settings.sidebarAutoCollapse,
            )
        val dockWidth = resolveDockedPaneWidth(availableWidth)
        val dockPresentation =
            resolveDockedPanePresentation(
                availableWidth = availableWidth,
                isSidebarCollapsed = effectiveSidebarCollapsed,
                dockWidth = dockWidth,
            )
        val isDockedInline = showDockedPane && dockPresentation == DockedPanePresentation.INLINE
        val isDockedOverlay = showDockedPane && dockPresentation == DockedPanePresentation.OVERLAY
        val effectiveReduceMotion =
            reduceMotion || LocalAppearanceState.current.isReducedMotion || rememberPrefersReducedMotion()

        fun toggleSidebarCollapsed() {
            val next =
                nextSidebarPreferenceOnManualToggle(
                    currentlyEffectiveCollapsed = effectiveSidebarCollapsed,
                    availableWidth = availableWidth,
                    isDockVisible = showDockedPane,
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

        LaunchedEffect(queueToggleTick) {
            if (queueToggleTick > 0 && hasTrack) {
                toggleDockedSection(PanelSection.QUEUE)
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.weight(1f)) {
                Box(modifier = Modifier.focusGroup()) {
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
                }

                Row(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Column(
                        modifier =
                            Modifier
                                .weight(1f)
                                .padding(top = 12.dp, bottom = 12.dp, start = 12.dp, end = 12.dp),
                    ) {
                        val currentColors = LocalMeloColors.current
                        val contentBgBrush =
                            resolveDesktopContentBackgroundBrush(
                                surfaceStyle = currentColors.surfaceStyle,
                                surface1 = currentColors.surface1,
                                glassSurface = currentColors.glassSurface,
                                isDarkTheme = isDarkTheme,
                            )
                        val (contentBorderWidth, contentBorderColor) =
                            resolveDesktopContentBorder(
                                surfaceStyle = currentColors.surfaceStyle,
                                isDarkTheme = isDarkTheme,
                                border = currentColors.border,
                                glassBorder = currentColors.glassBorder,
                            )

                        Box(
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .focusGroup(),
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(contentBgBrush)
                                        .border(
                                            width = contentBorderWidth,
                                            color = contentBorderColor,
                                            shape = RoundedCornerShape(20.dp),
                                        ),
                            ) {
                                Scaffold(
                                    containerColor = Color.Transparent,
                                ) { paddingValues ->
                                    content(paddingValues)
                                }
                            }

                            DesktopDockedPaneOverlay(
                                visible = isDockedOverlay,
                                dockWidth = dockWidth,
                                reduceMotion = effectiveReduceMotion,
                                desktopPaneSection = desktopPaneSection,
                                onDismiss = { isDesktopPaneVisible = false },
                                onExpandToFullscreen = onOpenNowPlaying,
                                onArtistClick = onArtistClick,
                                onAlbumClick = onAlbumClick,
                                onSectionChange = ::selectDockedSection,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        DesktopPlayerBar(
                            isDockedPaneVisible = showDockedPane,
                            activeDockedSection = desktopPaneSection,
                            glowFactor = settings.resolveSidebarGlowFactor(),
                            onOpenNowPlaying = onOpenNowPlaying,
                            onToggleLyrics = { toggleDockedSection(PanelSection.LYRICS) },
                            onToggleQueue = { toggleDockedSection(PanelSection.QUEUE) },
                            onArtistClick = onArtistClick,
                            modifier = Modifier.fillMaxWidth().focusGroup(),
                        )
                    }

                    AnimatedVisibility(
                        visible = isDockedInline,
                        enter =
                            if (effectiveReduceMotion) {
                                EnterTransition.None
                            } else {
                                expandHorizontally(
                                    expandFrom = Alignment.End,
                                    animationSpec = MeloMotion.medium(),
                                ) + fadeIn(animationSpec = MeloMotion.fast())
                            },
                        exit =
                            if (effectiveReduceMotion) {
                                ExitTransition.None
                            } else {
                                shrinkHorizontally(
                                    shrinkTowards = Alignment.End,
                                    animationSpec = MeloMotion.medium(),
                                ) + fadeOut(animationSpec = MeloMotion.fast())
                            },
                    ) {
                        DesktopNowPlayingDockedPane(
                            modifier = Modifier.width(dockWidth).focusGroup(),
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
}

@Suppress("LongParameterList")
@Composable
private fun DesktopDockedPaneOverlay(
    visible: Boolean,
    dockWidth: Dp,
    reduceMotion: Boolean,
    desktopPaneSection: PanelSection,
    onDismiss: () -> Unit,
    onExpandToFullscreen: () -> Unit,
    onArtistClick: (String) -> Unit,
    onAlbumClick: (String) -> Unit,
    onSectionChange: (PanelSection) -> Unit,
    modifier: Modifier = Modifier,
) {
    val paneEnter =
        if (reduceMotion) {
            EnterTransition.None
        } else {
            slideInHorizontally(
                initialOffsetX = { it },
                animationSpec = MeloMotion.medium(),
            ) + fadeIn(animationSpec = MeloMotion.fast())
        }
    val paneExit =
        if (reduceMotion) {
            ExitTransition.None
        } else {
            slideOutHorizontally(
                targetOffsetX = { it },
                animationSpec = MeloMotion.medium(),
            ) + fadeOut(animationSpec = MeloMotion.fast())
        }

    Box(modifier = modifier) {
        if (visible) {
            val dismissInteraction = remember { MutableInteractionSource() }
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = dismissInteraction,
                            indication = null,
                            onClick = onDismiss,
                        ),
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = paneEnter,
            exit = paneExit,
            modifier = Modifier.align(Alignment.CenterEnd),
        ) {
            CompositionLocalProvider(LocalDockedPaneOverlayMode provides true) {
                DesktopNowPlayingDockedPane(
                    modifier = Modifier.width(dockWidth),
                    onExpandToFullscreen = onExpandToFullscreen,
                    onClose = onDismiss,
                    onArtistClick = onArtistClick,
                    onAlbumClick = onAlbumClick,
                    selectedSection = desktopPaneSection,
                    onSectionChange = onSectionChange,
                )
            }
        }
    }
}

private fun resolveInitialDockedSection(settings: Settings): PanelSection =
    when (settings.dockInitialTab) {
        DockedInitialTab.QUEUE -> PanelSection.QUEUE
        DockedInitialTab.LYRICS -> PanelSection.LYRICS
        DockedInitialTab.ARTIST -> PanelSection.ARTIST
        DockedInitialTab.REMEMBER_LAST ->
            PanelSection.entries.firstOrNull { it.name == settings.lastDockedSection }
                ?: PanelSection.QUEUE
    }

private fun resolveDesktopContentBorder(
    surfaceStyle: SurfaceStyle,
    isDarkTheme: Boolean,
    border: Color,
    glassBorder: Color,
): Pair<Dp, Color> {
    val width = if (surfaceStyle == SurfaceStyle.OUTLINE) 1.5.dp else 1.dp
    val color =
        when {
            surfaceStyle == SurfaceStyle.OUTLINE -> glassBorder
            isDarkTheme -> border.copy(alpha = 0.25f)
            else -> border
        }
    return width to color
}

private fun resolveDesktopContentBackgroundBrush(
    surfaceStyle: SurfaceStyle,
    surface1: Color,
    glassSurface: Color,
    isDarkTheme: Boolean,
): Brush =
    when (surfaceStyle) {
        SurfaceStyle.SOLID -> SolidColor(surface1)
        SurfaceStyle.OUTLINE ->
            if (isDarkTheme) {
                Brush.verticalGradient(
                    colors = listOf(glassSurface.copy(alpha = 0.10f), glassSurface.copy(alpha = 0.04f)),
                )
            } else {
                Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.06f)),
                )
            }
        SurfaceStyle.GLASS ->
            if (isDarkTheme) {
                Brush.verticalGradient(
                    colors = listOf(glassSurface.copy(alpha = 0.18f), glassSurface.copy(alpha = 0.06f)),
                )
            } else {
                Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.50f), Color.White.copy(alpha = 0.36f)),
                )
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
    val isTrackDragActive = LocalTrackDragController.current?.state?.isDragging == true
    val isDockHidden = isSelectionMode || isNowPlayingExpanded || isImeVisible || isTrackDragActive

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
