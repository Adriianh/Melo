package com.github.adriianh.melo.ui.dock

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DockPolicyTest {
    @Test
    fun `resolveDockHeight calculates unified and detached heights with track and nav`() {
        val unified =
            resolveDockHeight(
                hasTrack = true,
                isNavVisible = true,
                isUnified = true,
            )
        val detached =
            resolveDockHeight(
                hasTrack = true,
                isNavVisible = true,
                isUnified = false,
            )

        assertEquals(DockMiniPlayerHeight + DockDividerHeight + DockNavigationHeight, unified)
        assertEquals(DockMiniPlayerHeight + DockDetachedSpacing + DockNavigationHeight, detached)
    }

    @Test
    fun `resolveDockHeight handles nav-only, mini-player-only, and hidden states`() {
        assertEquals(
            DockNavigationHeight,
            resolveDockHeight(hasTrack = false, isNavVisible = true, isUnified = true),
        )
        assertEquals(
            DockMiniPlayerHeight,
            resolveDockHeight(hasTrack = true, isNavVisible = false, isUnified = true),
        )
        assertEquals(
            0.dp,
            resolveDockHeight(hasTrack = false, isNavVisible = false, isUnified = true),
        )
        assertEquals(
            0.dp,
            resolveDockHeight(hasTrack = true, isNavVisible = true, isUnified = true, isDockHidden = true),
        )
    }

    @Test
    fun `dockInsets computes totalBottomInset and contentBottomPadding`() {
        val visible =
            DockInsets(
                dockHeight = 129.dp,
                systemBottomInset = 24.dp,
                bottomMargin = 8.dp,
            )
        assertEquals(161.dp, visible.totalBottomInset)
        assertEquals(177.dp, visible.contentBottomPadding)

        val hidden =
            DockInsets(
                dockHeight = 0.dp,
                systemBottomInset = 24.dp,
                bottomMargin = 8.dp,
            )
        assertEquals(24.dp, hidden.totalBottomInset)
        assertEquals(40.dp, hidden.contentBottomPadding)
    }

    @Test
    fun `dockScrollState respects hysteresis threshold and avoids flicker`() {
        val state = DockScrollState(initialNavVisible = true, hideThresholdPx = 84f, showThresholdPx = 36f)

        state.onScrollDelta(deltaY = -40f)
        assertTrue(state.isNavVisible)

        // Direction reversal resets accumulator
        state.onScrollDelta(deltaY = 10f)
        state.onScrollDelta(deltaY = -60f)
        assertTrue(state.isNavVisible)

        // Crossing hide threshold hides navigation
        state.onScrollDelta(deltaY = -28f)
        assertFalse(state.isNavVisible)

        // Small upward scroll below show threshold keeps navigation hidden
        state.onScrollDelta(deltaY = 20f)
        assertFalse(state.isNavVisible)

        // Crossing upward threshold reveals navigation
        state.onScrollDelta(deltaY = 20f)
        assertTrue(state.isNavVisible)
    }

    @Test
    fun `dockScrollState always reveals at top of list and via nestedScrollConnection`() {
        val state = DockScrollState(initialNavVisible = true, hideThresholdPx = 84f, showThresholdPx = 36f)

        state.nestedScrollConnection.onPreScroll(
            available = Offset(x = 0f, y = -90f),
            source = NestedScrollSource.UserInput,
        )
        assertFalse(state.isNavVisible)

        // Unconsumed downward drag at top of list restores nav
        state.nestedScrollConnection.onPostScroll(
            consumed = Offset.Zero,
            available = Offset(x = 0f, y = 4f),
            source = NestedScrollSource.UserInput,
        )
        assertTrue(state.isNavVisible)

        state.onScrollDelta(deltaY = -90f)
        assertFalse(state.isNavVisible)
        state.onScrollDelta(deltaY = -10f, isAtTop = true)
        assertTrue(state.isNavVisible)
    }

    @Test
    fun `dockScrollState saver preserves visibility`() {
        val saver = DockScrollState.saver(hideThresholdPx = 84f, showThresholdPx = 36f)
        val restoredHidden = saver.restore(false)
        val restoredVisible = saver.restore(true)

        assertFalse(restoredHidden!!.isNavVisible)
        assertTrue(restoredVisible!!.isNavVisible)
    }
}
