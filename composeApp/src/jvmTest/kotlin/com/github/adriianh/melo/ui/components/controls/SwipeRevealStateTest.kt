package com.github.adriianh.melo.ui.components.controls

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SwipeRevealStateTest {
    @Test
    fun `opening second item in group closes the first`() {
        val group = SwipeRevealGroup()
        val first =
            SwipeRevealState(initialOffsetPx = 0f, group = group).apply {
                maxRevealPx = 152f
            }
        val second =
            SwipeRevealState(initialOffsetPx = 0f, group = group).apply {
                maxRevealPx = 152f
            }

        first.open()
        assertTrue(first.isOpen)

        second.open()
        assertFalse(first.isOpen)
        assertTrue(second.isOpen)
    }

    @Test
    fun `closeAll closes currently open item`() {
        val group = SwipeRevealGroup()
        val state =
            SwipeRevealState(initialOffsetPx = 0f, group = group).apply {
                maxRevealPx = 76f
            }

        state.open()
        assertTrue(state.isOpen)

        group.closeAll()
        assertFalse(state.isOpen)
    }

    @Test
    fun `open does nothing when maxRevealPx is zero`() {
        val group = SwipeRevealGroup()
        val state =
            SwipeRevealState(initialOffsetPx = 0f, group = group).apply {
                maxRevealPx = 0f
            }

        state.open()
        assertFalse(state.isOpen)
    }

    @Test
    fun `swipe drag coordinator consumes escalation once and resets`() {
        val coordinator = SwipeDragCoordinator()
        assertFalse(coordinator.consumeEscalation())

        coordinator.requestEscalation()
        assertTrue(coordinator.consumeEscalation())
        assertFalse(coordinator.consumeEscalation())

        coordinator.requestEscalation()
        coordinator.reset()
        assertFalse(coordinator.consumeEscalation())
    }

    @Test
    fun `swipe motion outcome escalates mouse drags on sidebar edge or vertical exit`() {
        val bounds =
            SwipeMotionBounds(
                dragStartY = 24f,
                rowSize = IntSize(width = 400, height = 56),
                verticalCancelThresholdPx = 48f,
            )

        assertEquals(
            SwipeMotionOutcome.CONTINUE,
            resolveSwipeMotionOutcome(
                position = Offset(120f, 30f),
                bounds = bounds,
                logicalOffset = -40f,
                canEscalateMouseDrag = true,
            ),
        )
        assertEquals(
            SwipeMotionOutcome.ESCALATE_TO_DRAG,
            resolveSwipeMotionOutcome(
                position = Offset(-4f, 24f),
                bounds = bounds,
                logicalOffset = -80f,
                canEscalateMouseDrag = true,
            ),
        )
        assertEquals(
            SwipeMotionOutcome.ESCALATE_TO_DRAG,
            resolveSwipeMotionOutcome(
                position = Offset(120f, 60f),
                bounds = bounds,
                logicalOffset = 40f,
                canEscalateMouseDrag = true,
            ),
        )
        assertEquals(
            SwipeMotionOutcome.ESCALATE_TO_DRAG,
            resolveSwipeMotionOutcome(
                position = Offset(120f, -2f),
                bounds = bounds,
                logicalOffset = -40f,
                canEscalateMouseDrag = true,
            ),
        )
    }

    @Test
    fun `swipe motion outcome cancels touch swipes on vertical drift without escalating`() {
        val bounds =
            SwipeMotionBounds(
                dragStartY = 24f,
                rowSize = IntSize(width = 400, height = 56),
                verticalCancelThresholdPx = 48f,
            )

        assertEquals(
            SwipeMotionOutcome.CANCEL,
            resolveSwipeMotionOutcome(
                position = Offset(120f, 75f),
                bounds = bounds,
                logicalOffset = -50f,
                canEscalateMouseDrag = false,
            ),
        )
        assertEquals(
            SwipeMotionOutcome.CONTINUE,
            resolveSwipeMotionOutcome(
                position = Offset(-10f, 30f),
                bounds = bounds,
                logicalOffset = -80f,
                canEscalateMouseDrag = false,
            ),
        )
    }
}
