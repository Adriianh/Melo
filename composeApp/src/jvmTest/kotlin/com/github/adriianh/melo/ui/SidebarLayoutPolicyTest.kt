package com.github.adriianh.melo.ui

import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.NowPlayingBlurIntensity
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.model.SidebarStartupBehavior
import com.github.adriianh.melo.ui.player.PanelSection
import com.github.adriianh.melo.ui.player.components.resolveExpandedNowPlayingMetrics
import com.github.adriianh.melo.ui.player.resolveDockedPaneVerticalMetrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SidebarLayoutPolicyTest {
    @Test
    fun `wide window without dock stays expanded by default`() {
        val collapsed =
            resolveEffectiveSidebarCollapsed(
                availableWidth = 1440.dp,
                isDockVisible = false,
                preference = SidebarCollapsePreference(collapsed = false, userPinnedExpanded = false),
            )
        assertFalse(collapsed)
    }

    @Test
    fun `medium width without dock auto collapses when not pinned`() {
        val collapsed =
            resolveEffectiveSidebarCollapsed(
                availableWidth = 960.dp,
                isDockVisible = false,
                preference = SidebarCollapsePreference(collapsed = false, userPinnedExpanded = false),
            )
        assertTrue(collapsed)
    }

    @Test
    fun `dock open at 1300dp auto collapses when not pinned`() {
        val collapsed =
            resolveEffectiveSidebarCollapsed(
                availableWidth = 1300.dp,
                isDockVisible = true,
                preference = SidebarCollapsePreference(collapsed = false, userPinnedExpanded = false),
            )
        assertTrue(collapsed)
    }

    @Test
    fun `dock open above 1300dp stays expanded`() {
        val collapsed =
            resolveEffectiveSidebarCollapsed(
                availableWidth = 1360.dp,
                isDockVisible = true,
                preference = SidebarCollapsePreference(collapsed = false, userPinnedExpanded = false),
            )
        assertFalse(collapsed)
    }

    @Test
    fun `userPinnedExpanded overrides auto collapse at 1300dp with dock`() {
        val collapsed =
            resolveEffectiveSidebarCollapsed(
                availableWidth = 1300.dp,
                isDockVisible = true,
                preference = SidebarCollapsePreference(collapsed = false, userPinnedExpanded = true),
            )
        assertFalse(collapsed)
    }

    @Test
    fun `manual expand inside auto collapse zone sets userPinnedExpanded`() {
        val next =
            nextSidebarPreferenceOnManualToggle(
                currentlyEffectiveCollapsed = true,
                availableWidth = 1280.dp,
                isDockVisible = true,
            )
        assertEquals(
            SidebarCollapsePreference(collapsed = false, userPinnedExpanded = true),
            next,
        )
    }

    @Test
    fun `manual collapse clears userPinnedExpanded and persists collapsed`() {
        val next =
            nextSidebarPreferenceOnManualToggle(
                currentlyEffectiveCollapsed = false,
                availableWidth = 1280.dp,
                isDockVisible = true,
            )
        assertEquals(
            SidebarCollapsePreference(collapsed = true, userPinnedExpanded = false),
            next,
        )
    }

    @Test
    fun `persisted collapsed stays collapsed even on wide window`() {
        val collapsed =
            resolveEffectiveSidebarCollapsed(
                availableWidth = 1600.dp,
                isDockVisible = false,
                preference = SidebarCollapsePreference(collapsed = true, userPinnedExpanded = false),
            )
        assertTrue(collapsed)
    }

    @Test
    fun `auto collapse disabled keeps sidebar expanded at medium width and with dock`() {
        val collapsed =
            resolveEffectiveSidebarCollapsed(
                availableWidth = 960.dp,
                isDockVisible = true,
                preference = SidebarCollapsePreference(collapsed = false, userPinnedExpanded = false),
                autoCollapseEnabled = false,
            )
        assertFalse(collapsed)
    }

    @Test
    fun `startup behavior resolves expanded, collapsed, and remember last`() {
        val savedCollapsed =
            Settings(
                sidebarCollapsed = true,
                sidebarUserPinnedExpanded = false,
                sidebarStartupBehavior = SidebarStartupBehavior.REMEMBER_LAST,
            )
        assertEquals(
            SidebarCollapsePreference(collapsed = true, userPinnedExpanded = false),
            resolveInitialSidebarPreference(savedCollapsed),
        )
        assertEquals(
            SidebarCollapsePreference(collapsed = false, userPinnedExpanded = false),
            resolveInitialSidebarPreference(savedCollapsed.copy(sidebarStartupBehavior = SidebarStartupBehavior.EXPANDED)),
        )
        assertEquals(
            SidebarCollapsePreference(collapsed = true, userPinnedExpanded = false),
            resolveInitialSidebarPreference(
                Settings(
                    sidebarCollapsed = false,
                    sidebarStartupBehavior = SidebarStartupBehavior.COLLAPSED,
                ),
            ),
        )
    }

    @Test
    fun `sidebar glow factor respects atmospheric toggle, reduceTransparency, and blur intensity`() {
        assertEquals(0f, Settings(sidebarAtmosphericGlow = false).resolveSidebarGlowFactor())
        assertEquals(0f, Settings(reduceTransparency = true).resolveSidebarGlowFactor())
        assertEquals(0f, Settings(nowPlayingBlur = false).resolveSidebarGlowFactor())
        assertEquals(
            0.55f,
            Settings(nowPlayingBlurIntensity = NowPlayingBlurIntensity.SOFT).resolveSidebarGlowFactor(),
        )
        assertEquals(
            1.45f,
            Settings(nowPlayingBlurIntensity = NowPlayingBlurIntensity.INTENSE).resolveSidebarGlowFactor(),
        )
    }

    @Test
    fun `navigation chrome mode switches between compact bottom bar and sidebar at 760dp`() {
        assertEquals(NavigationChromeMode.COMPACT_BOTTOM_BAR, resolveNavigationChromeMode(390.dp))
        assertEquals(NavigationChromeMode.COMPACT_BOTTOM_BAR, resolveNavigationChromeMode(599.dp))
        assertEquals(NavigationChromeMode.COMPACT_BOTTOM_BAR, resolveNavigationChromeMode(759.dp))
        assertEquals(NavigationChromeMode.SIDEBAR, resolveNavigationChromeMode(760.dp))
        assertEquals(NavigationChromeMode.SIDEBAR, resolveNavigationChromeMode(1280.dp))
    }

    @Test
    fun `docked pane uses overlay when remaining center width would drop below 480dp`() {
        assertEquals(
            DockedPanePresentation.OVERLAY,
            resolveDockedPanePresentation(availableWidth = 960.dp, isSidebarCollapsed = false),
        )
        assertEquals(
            DockedPanePresentation.INLINE,
            resolveDockedPanePresentation(availableWidth = 960.dp, isSidebarCollapsed = true),
        )
        assertEquals(
            DockedPanePresentation.OVERLAY,
            resolveDockedPanePresentation(availableWidth = 820.dp, isSidebarCollapsed = true),
        )
        assertEquals(
            DockedPanePresentation.INLINE,
            resolveDockedPanePresentation(availableWidth = 1120.dp, isSidebarCollapsed = false),
        )
    }

    @Test
    fun `docked pane shrinks artwork on short heights while reserving queue content room`() {
        val compact = resolveDockedPaneVerticalMetrics(innerWidth = 308.dp, innerHeight = 472.dp)
        assertTrue(compact.isCompactHeight)
        assertTrue(compact.artworkSize <= 140.dp)
        assertTrue(compact.artworkSize >= 88.dp)

        val overlayAboveBar =
            resolveDockedPaneVerticalMetrics(innerWidth = 280.dp, innerHeight = 396.dp, isOverlay = true)
        assertTrue(overlayAboveBar.isCompactHeight)
        assertTrue(overlayAboveBar.artworkSize >= 120.dp)

        val tall = resolveDockedPaneVerticalMetrics(innerWidth = 308.dp, innerHeight = 800.dp)
        assertFalse(tall.isCompactHeight)
        assertEquals(308.dp, tall.artworkSize)
    }

    @Test
    fun `expanded now playing metrics shrink artwork and keep controls within short windows`() {
        val shortMetrics =
            resolveExpandedNowPlayingMetrics(
                containerWidth = 920.dp,
                availableHeight = 450.dp,
                showRightPane = true,
                showLyricsUnavailableHint = false,
            )
        assertTrue(shortMetrics.artworkSize < 260.dp)
        assertTrue(shortMetrics.playButtonSize < 68.dp)
        assertTrue(shortMetrics.leftColumnWidth + shortMetrics.paneGap + shortMetrics.rightPaneWidth <= 920.dp)

        val narrowLandscape =
            resolveExpandedNowPlayingMetrics(
                containerWidth = 680.dp,
                availableHeight = 420.dp,
                showRightPane = true,
                showLyricsUnavailableHint = true,
            )
        assertTrue(narrowLandscape.leftColumnWidth + narrowLandscape.paneGap + narrowLandscape.rightPaneWidth <= 680.dp)

        val tallMetrics =
            resolveExpandedNowPlayingMetrics(
                containerWidth = 1280.dp,
                availableHeight = 800.dp,
                showRightPane = true,
                showLyricsUnavailableHint = false,
            )
        assertEquals(340.dp, tallMetrics.artworkSize)
        assertEquals(68.dp, tallMetrics.playButtonSize)
    }

    @Test
    fun `desktop player bar resolves compact, medium, and expanded tiers cleanly`() {
        assertEquals(DesktopPlayerBarLayoutTier.COMPACT, resolveDesktopPlayerBarLayoutTier(360.dp))
        assertEquals(DesktopPlayerBarLayoutTier.COMPACT, resolveDesktopPlayerBarLayoutTier(459.dp))
        assertEquals(DesktopPlayerBarLayoutTier.MEDIUM, resolveDesktopPlayerBarLayoutTier(460.dp))
        assertEquals(DesktopPlayerBarLayoutTier.MEDIUM, resolveDesktopPlayerBarLayoutTier(699.dp))
        assertEquals(DesktopPlayerBarLayoutTier.EXPANDED, resolveDesktopPlayerBarLayoutTier(700.dp))

        val compact = resolveDesktopPlayerBarMetrics(400.dp)
        assertFalse(compact.showFavorite)
        assertFalse(compact.showSecondaryTransport)
        assertFalse(compact.showExpandedUtilities)

        val narrowMedium = resolveDesktopPlayerBarMetrics(500.dp)
        assertFalse(narrowMedium.showFavorite)
        assertFalse(narrowMedium.showSecondaryTransport)
        assertTrue(narrowMedium.showExpandedUtilities)

        val wideMedium = resolveDesktopPlayerBarMetrics(620.dp)
        assertTrue(wideMedium.showFavorite)
        assertFalse(wideMedium.showSecondaryTransport)
        assertEquals(6.dp, wideMedium.utilitySpacing)

        val expanded = resolveDesktopPlayerBarMetrics(720.dp)
        assertTrue(expanded.showFavorite)
        assertTrue(expanded.showSecondaryTransport)
        assertTrue(expanded.showExpandedUtilities)
    }

    @Test
    fun `docked pane toggle opens requested section, switches tabs, and closes active section`() {
        assertEquals(
            DockedPaneToggleResult(isVisible = true, section = PanelSection.LYRICS),
            resolveDockedPaneToggle(
                currentlyVisible = false,
                currentSection = PanelSection.QUEUE,
                requestedSection = PanelSection.LYRICS,
            ),
        )
        assertEquals(
            DockedPaneToggleResult(isVisible = true, section = PanelSection.QUEUE),
            resolveDockedPaneToggle(
                currentlyVisible = true,
                currentSection = PanelSection.LYRICS,
                requestedSection = PanelSection.QUEUE,
            ),
        )
        assertEquals(
            DockedPaneToggleResult(isVisible = false, section = PanelSection.QUEUE),
            resolveDockedPaneToggle(
                currentlyVisible = true,
                currentSection = PanelSection.QUEUE,
                requestedSection = PanelSection.QUEUE,
            ),
        )
    }
}
