package com.github.adriianh.melo.ui

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.NowPlayingBlurIntensity
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.model.SidebarStartupBehavior

/**
 * Window width below which the app switches to the compact bottom navigation capsule
 * and mobile mini player so DesktopPlayerBar and screen grids never crowd or deform.
 */
internal val CompactBottomNavMaxWidth = 760.dp

internal enum class NavigationChromeMode {
    COMPACT_BOTTOM_BAR,
    SIDEBAR,
}

internal fun resolveNavigationChromeMode(availableWidth: Dp): NavigationChromeMode =
    if (availableWidth < CompactBottomNavMaxWidth) {
        NavigationChromeMode.COMPACT_BOTTOM_BAR
    } else {
        NavigationChromeMode.SIDEBAR
    }

internal val SidebarExpandedCardWidth = 256.dp
internal val SidebarCollapsedCardWidth = 72.dp
internal val SidebarPanelGutter = 12.dp
internal val MinCenterContentWidth = 480.dp
internal val DockResponsiveCompactWidth = 308.dp
internal val DockResponsiveExpandedWidth = 348.dp
internal val DockExpandedWidthBreakpoint = 1120.dp
internal val DesktopPlayerBarCompactMaxWidth = 480.dp
internal val DesktopPlayerBarExpandedMinWidth = 760.dp

internal enum class DesktopPlayerBarLayoutTier {
    COMPACT,
    MEDIUM,
    EXPANDED,
}

internal fun resolveDesktopPlayerBarLayoutTier(availableWidth: Dp): DesktopPlayerBarLayoutTier =
    when {
        availableWidth < DesktopPlayerBarCompactMaxWidth -> DesktopPlayerBarLayoutTier.COMPACT
        availableWidth < DesktopPlayerBarExpandedMinWidth -> DesktopPlayerBarLayoutTier.MEDIUM
        else -> DesktopPlayerBarLayoutTier.EXPANDED
    }

internal enum class DockedPanePresentation {
    INLINE,
    OVERLAY,
}

internal fun resolveDockedPaneWidth(availableWidth: Dp): Dp =
    if (availableWidth < DockExpandedWidthBreakpoint) {
        DockResponsiveCompactWidth
    } else {
        DockResponsiveExpandedWidth
    }

internal fun resolveDockedPanePresentation(
    availableWidth: Dp,
    isSidebarCollapsed: Boolean,
    dockWidth: Dp = resolveDockedPaneWidth(availableWidth),
): DockedPanePresentation {
    val sidebarWidth =
        (if (isSidebarCollapsed) SidebarCollapsedCardWidth else SidebarExpandedCardWidth) + SidebarPanelGutter
    val centerHorizontalGutters = SidebarPanelGutter * 2
    val remainingCenterWidth = availableWidth - sidebarWidth - dockWidth - centerHorizontalGutters
    return if (remainingCenterWidth < MinCenterContentWidth) {
        DockedPanePresentation.OVERLAY
    } else {
        DockedPanePresentation.INLINE
    }
}

/**
 * Window width at or below which the sidebar auto-collapses to a rail when the right dock is closed.
 * Accounts for floating panel gutters (12dp outer + 12dp inter-panel).
 */
internal val SidebarAutoCollapseMediumMaxWidth = 1024.dp

/**
 * Window width at or below which the sidebar auto-collapses to a rail when the right dock is open.
 * Accounts for floating panel gutters and the 348dp docked now-playing pane.
 */
internal val SidebarAutoCollapseWithDockMaxWidth = 1300.dp

internal data class SidebarCollapsePreference(
    val collapsed: Boolean,
    val userPinnedExpanded: Boolean,
)

internal fun resolveInitialSidebarPreference(settings: Settings): SidebarCollapsePreference =
    when (settings.sidebarStartupBehavior) {
        SidebarStartupBehavior.REMEMBER_LAST ->
            SidebarCollapsePreference(
                collapsed = settings.sidebarCollapsed,
                userPinnedExpanded = settings.sidebarUserPinnedExpanded,
            )
        SidebarStartupBehavior.EXPANDED ->
            SidebarCollapsePreference(collapsed = false, userPinnedExpanded = false)
        SidebarStartupBehavior.COLLAPSED ->
            SidebarCollapsePreference(collapsed = true, userPinnedExpanded = false)
    }

internal fun Settings.resolveSidebarGlowFactor(): Float {
    if (!sidebarAtmosphericGlow || reduceTransparency || !nowPlayingBlur) return 0f
    return when (nowPlayingBlurIntensity) {
        NowPlayingBlurIntensity.OFF -> 0f
        NowPlayingBlurIntensity.SOFT -> 0.55f
        NowPlayingBlurIntensity.MEDIUM -> 1.0f
        NowPlayingBlurIntensity.INTENSE -> 1.45f
    }
}

internal fun isSidebarAutoCollapseZone(
    availableWidth: Dp,
    isDockVisible: Boolean,
): Boolean =
    availableWidth <= SidebarAutoCollapseMediumMaxWidth ||
        (isDockVisible && availableWidth <= SidebarAutoCollapseWithDockMaxWidth)

internal fun resolveEffectiveSidebarCollapsed(
    availableWidth: Dp,
    isDockVisible: Boolean,
    preference: SidebarCollapsePreference,
    autoCollapseEnabled: Boolean = true,
): Boolean =
    when {
        preference.collapsed -> true
        !autoCollapseEnabled -> false
        else -> isSidebarAutoCollapseZone(availableWidth, isDockVisible) && !preference.userPinnedExpanded
    }

internal fun nextSidebarPreferenceOnManualToggle(
    currentlyEffectiveCollapsed: Boolean,
    availableWidth: Dp,
    isDockVisible: Boolean,
    autoCollapseEnabled: Boolean = true,
): SidebarCollapsePreference =
    if (currentlyEffectiveCollapsed) {
        val autoCollapseZone =
            autoCollapseEnabled && isSidebarAutoCollapseZone(availableWidth, isDockVisible)
        SidebarCollapsePreference(
            collapsed = false,
            userPinnedExpanded = autoCollapseZone,
        )
    } else {
        SidebarCollapsePreference(
            collapsed = true,
            userPinnedExpanded = false,
        )
    }
