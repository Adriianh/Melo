package com.github.adriianh.melo.ui

import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.NowPlayingBlurIntensity
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.model.SidebarStartupBehavior
import com.github.adriianh.melo.util.windowSizeClassForDimensions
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
    fun `navigation chrome mode switches between compact bottom bar and sidebar by window size class`() {
        assertEquals(
            NavigationChromeMode.COMPACT_BOTTOM_BAR,
            resolveNavigationChromeMode(windowSizeClassForDimensions(width = 390.dp, height = 844.dp)),
        )
        assertEquals(
            NavigationChromeMode.COMPACT_BOTTOM_BAR,
            resolveNavigationChromeMode(windowSizeClassForDimensions(width = 599.dp, height = 900.dp)),
        )
        assertEquals(
            NavigationChromeMode.SIDEBAR,
            resolveNavigationChromeMode(windowSizeClassForDimensions(width = 600.dp, height = 900.dp)),
        )
        assertEquals(
            NavigationChromeMode.SIDEBAR,
            resolveNavigationChromeMode(windowSizeClassForDimensions(width = 1280.dp, height = 800.dp)),
        )
    }
}
