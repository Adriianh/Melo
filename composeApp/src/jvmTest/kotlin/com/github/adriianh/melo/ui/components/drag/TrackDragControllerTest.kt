package com.github.adriianh.melo.ui.components.drag

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.github.adriianh.core.domain.model.Track
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TrackDragControllerTest {
    private val sampleTrack =
        Track(
            id = "t1",
            title = "Road Song",
            artist = "Artist",
            album = "Album",
            durationMs = 200_000L,
            genres = emptyList(),
            artworkUrl = null,
            sourceId = "vid1",
        )

    @Test
    fun hitTesting_ignoresNonEditableTargetsAndMatchesBounds() {
        val nonEditable = TrackDropTarget("remote_ro", "Read Only", Rect(0f, 0f, 200f, 44f), acceptsDrop = false)
        val editable = TrackDropTarget("local:1", "Favorites", Rect(0f, 50f, 200f, 94f), acceptsDrop = true)
        val targets = listOf(nonEditable, editable)

        assertNull(findDropTargetAt(targets, Offset(100f, 20f)))
        assertEquals(editable, findDropTargetAt(targets, Offset(100f, 70f)))
        assertNull(findDropTargetAt(targets, Offset(250f, 70f)))
    }

    @Test
    fun dragLifecycle_tracksHoverAndInvokesDropCallbackOnEnd() {
        var droppedTargetId: String? = null
        val controller =
            TrackDragController(
                onDrop = { _, target -> droppedTargetId = target.id },
            )
        val target = TrackDropTarget("local:7", "Chill", Rect(10f, 100f, 210f, 144f), acceptsDrop = true)
        controller.registerTarget(target)

        controller.startDrag(TrackDragPayload(listOf(sampleTrack)), Offset(400f, 200f))
        assertTrue(controller.state.isDragging)
        assertNull(controller.state.hoveredTargetId)

        controller.updateDrag(Offset(80f, 120f))
        assertEquals("local:7", controller.state.hoveredTargetId)
        assertEquals("Chill", controller.state.hoveredTargetTitle)

        val result = controller.endDrag()
        assertNotNull(result)
        assertEquals("local:7", result.second.id)
        assertEquals("local:7", droppedTargetId)
        assertFalse(controller.state.isDragging)
    }

    @Test
    fun cancelDrag_clearsStateWithoutDropping() {
        var dropped = false
        val controller = TrackDragController(onDrop = { _, _ -> dropped = true })
        controller.registerTarget(TrackDropTarget("LM", "Liked", Rect(0f, 0f, 100f, 44f), acceptsDrop = true))

        controller.startDrag(TrackDragPayload(listOf(sampleTrack)), Offset(50f, 20f))
        assertEquals("LM", controller.state.hoveredTargetId)

        controller.cancelDrag()
        assertFalse(controller.state.isDragging)
        assertFalse(dropped)
    }

    @Test
    fun unregisterTarget_clearsHoveredMatch() {
        val controller = TrackDragController()
        controller.registerTarget(TrackDropTarget("local:2", "Mix", Rect(0f, 0f, 100f, 44f), acceptsDrop = true))
        controller.startDrag(TrackDragPayload(listOf(sampleTrack)), Offset(50f, 20f))
        assertEquals("local:2", controller.state.hoveredTargetId)

        controller.unregisterTarget("local:2")
        assertNull(controller.state.hoveredTargetId)
    }

    @Test
    fun bindBatchSelection_storesAndClearsSelectedTracks() {
        var cleared = false
        val controller = TrackDragController()
        val secondTrack = sampleTrack.copy(id = "t2", title = "Second Song")
        controller.bindBatchSelection(listOf(sampleTrack, secondTrack)) { cleared = true }

        assertEquals(2, controller.activeBatchTracks.size)
        controller.onClearBatchSelection?.invoke()
        assertTrue(cleared)

        controller.clearBatchSelectionBinding()
        assertTrue(controller.activeBatchTracks.isEmpty())
        assertNull(controller.onClearBatchSelection)
    }
}
