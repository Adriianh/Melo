package com.github.adriianh.melo.ui

import androidx.compose.ui.unit.dp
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
}
