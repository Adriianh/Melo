package com.github.adriianh.melo.ui

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal val SidebarExpandedCardWidth = 256.dp
internal val SidebarCollapsedCardWidth = 72.dp
internal val SidebarPanelGutter = 12.dp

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
): Boolean {
    if (preference.collapsed) return true
    val autoCollapseZone = isSidebarAutoCollapseZone(availableWidth, isDockVisible)
    return autoCollapseZone && !preference.userPinnedExpanded
}

internal fun nextSidebarPreferenceOnManualToggle(
    currentlyEffectiveCollapsed: Boolean,
    availableWidth: Dp,
    isDockVisible: Boolean,
): SidebarCollapsePreference =
    if (currentlyEffectiveCollapsed) {
        val autoCollapseZone = isSidebarAutoCollapseZone(availableWidth, isDockVisible)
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
