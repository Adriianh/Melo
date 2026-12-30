package com.github.adriianh.melo.ui.components.drag

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerType
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.melo.ui.playlist.merge.SelectedPlaylistRef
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

    @Test
    fun shouldStartTrackDrag_requiresUnconsumedPrimaryMousePress() {
        assertTrue(
            shouldStartTrackDrag(
                pointerType = PointerType.Mouse,
                isPrimaryPressed = true,
                isConsumed = false,
            ),
        )
        assertFalse(
            shouldStartTrackDrag(
                pointerType = PointerType.Touch,
                isPrimaryPressed = true,
                isConsumed = false,
            ),
        )
        assertFalse(
            shouldStartTrackDrag(
                pointerType = PointerType.Mouse,
                isPrimaryPressed = false,
                isConsumed = false,
            ),
        )
        assertFalse(
            shouldStartTrackDrag(
                pointerType = PointerType.Mouse,
                isPrimaryPressed = true,
                isConsumed = true,
            ),
        )
    }

    @Test
    fun resolveDesktopDragThresholdPx_staysBelowTouchSlopToBeatParentSwipe() {
        assertEquals(10f, resolveDesktopDragThresholdPx(requestedThresholdPx = 10f, touchSlopPx = 18f))
        assertEquals(17f, resolveDesktopDragThresholdPx(requestedThresholdPx = 20f, touchSlopPx = 18f))
        assertEquals(1f, resolveDesktopDragThresholdPx(requestedThresholdPx = 10f, touchSlopPx = 0f))
    }

    @Test
    fun resolveDesktopDragAxisDecision_yieldsHorizontalToSwipeAndStartsOnVerticalOrDiagonal() {
        assertEquals(
            DesktopDragAxisDecision.PENDING,
            resolveDesktopDragAxisDecision(
                delta = Offset(6f, 6f),
                thresholdPx = 10f,
                requireVerticalBias = true,
            ),
        )
        assertEquals(
            DesktopDragAxisDecision.START_DRAG,
            resolveDesktopDragAxisDecision(
                delta = Offset(-12f, 0f),
                thresholdPx = 10f,
                requireVerticalBias = false,
            ),
        )
        assertEquals(
            DesktopDragAxisDecision.YIELD_TO_SWIPE,
            resolveDesktopDragAxisDecision(
                delta = Offset(-12f, 0f),
                thresholdPx = 10f,
                requireVerticalBias = true,
            ),
        )
        assertEquals(
            DesktopDragAxisDecision.YIELD_TO_SWIPE,
            resolveDesktopDragAxisDecision(
                delta = Offset(10f, 5f),
                thresholdPx = 10f,
                requireVerticalBias = true,
            ),
        )
        assertEquals(
            DesktopDragAxisDecision.START_DRAG,
            resolveDesktopDragAxisDecision(
                delta = Offset(-10f, 7.5f),
                thresholdPx = 10f,
                requireVerticalBias = true,
            ),
        )
        assertEquals(
            DesktopDragAxisDecision.START_DRAG,
            resolveDesktopDragAxisDecision(
                delta = Offset(0f, -12f),
                thresholdPx = 10f,
                requireVerticalBias = true,
            ),
        )
    }

    @Test
    fun readOnlyTarget_tracksHoverFeedbackWithoutDropping() {
        var dropped = false
        val controller = TrackDragController(onDrop = { _, _ -> dropped = true })
        val readOnly = TrackDropTarget("remote_ro", "Saved Mix", Rect(0f, 0f, 200f, 44f), acceptsDrop = false)
        controller.registerTarget(readOnly)

        controller.startDrag(TrackDragPayload(listOf(sampleTrack)), Offset(100f, 20f))
        assertEquals("remote_ro", controller.state.hoveredTargetId)
        assertEquals("Saved Mix", controller.state.hoveredTargetTitle)
        assertFalse(controller.state.hoveredTargetAcceptsDrop)

        assertNull(controller.endDrag())
        assertFalse(dropped)
    }

    @Test
    fun unregisterTarget_ignoresStaleOwnerToken() {
        val controller = TrackDragController()
        val oldOwner = Any()
        val newOwner = Any()
        val target = TrackDropTarget("local:9", "Gym", Rect(0f, 0f, 200f, 44f), acceptsDrop = true)

        controller.registerTarget(target, ownerToken = oldOwner)
        controller.registerTarget(target, ownerToken = newOwner)
        controller.unregisterTarget("local:9", ownerToken = oldOwner)

        controller.startDrag(TrackDragPayload(listOf(sampleTrack)), Offset(50f, 20f))
        assertEquals("local:9", controller.state.hoveredTargetId)
        assertTrue(controller.state.hoveredTargetAcceptsDrop)
    }

    @Test
    fun scrollAtPointer_andAutoScrollStep_respectViewportAndEdges() {
        var scrolledDelta = 0f
        val controller = TrackDragController()
        val viewport = Rect(0f, 100f, 220f, 400f)
        controller.registerScrollZone(
            TrackDropScrollZone(id = "sidebar", boundsInRoot = viewport, onScrollBy = { scrolledDelta += it }),
        )

        controller.startDrag(TrackDragPayload(listOf(sampleTrack)), Offset(100f, 250f))
        assertTrue(controller.scrollAtPointer(64f))
        assertEquals(64f, scrolledDelta)

        controller.updateDrag(Offset(300f, 250f))
        assertFalse(controller.scrollAtPointer(64f))

        assertTrue(
            computeDragAutoScrollStep(
                pointer = Offset(100f, 110f),
                viewport = viewport,
                edgeZonePx = 40f,
                maxStepPx = 10f,
                canScrollBackward = true,
                canScrollForward = true,
            ) < 0f,
        )
        assertTrue(
            computeDragAutoScrollStep(
                pointer = Offset(100f, 390f),
                viewport = viewport,
                edgeZonePx = 40f,
                maxStepPx = 10f,
                canScrollBackward = true,
                canScrollForward = true,
            ) > 0f,
        )
        assertEquals(
            0f,
            computeDragAutoScrollStep(
                pointer = Offset(100f, 250f),
                viewport = viewport,
                edgeZonePx = 40f,
                maxStepPx = 10f,
                canScrollBackward = true,
                canScrollForward = true,
            ),
        )
    }

    @Test
    fun collectionDrag_rejectsLikedMusicAndSelfDrop_andAcceptsEditableTarget() {
        var droppedTargetId: String? = null
        val controller = TrackDragController(onDrop = { _, target -> droppedTargetId = target.id })
        val liked =
            TrackDropTarget(
                id = "LM",
                title = "Liked",
                boundsInRoot = Rect(0f, 0f, 200f, 44f),
                acceptsDrop = true,
                acceptsCollectionDrop = false,
            )
        val selfPl =
            TrackDropTarget(
                id = "local:1",
                title = "Source",
                boundsInRoot = Rect(0f, 50f, 200f, 94f),
                acceptsDrop = true,
                acceptsCollectionDrop = true,
            )
        val otherPl =
            TrackDropTarget(
                id = "local:2",
                title = "Target",
                boundsInRoot = Rect(0f, 100f, 200f, 144f),
                acceptsDrop = true,
                acceptsCollectionDrop = true,
            )
        controller.registerTarget(liked)
        controller.registerTarget(selfPl)
        controller.registerTarget(otherPl)

        val ref = SelectedPlaylistRef(id = "local:1", name = "Source", isLocal = true, localPlaylistId = 1L)
        val payload = TrackDragPayload(collections = listOf(ref), previewTitle = "Source")

        controller.startDrag(payload, Offset(100f, 20f))
        assertEquals("LM", controller.state.hoveredTargetId)
        assertFalse(controller.state.hoveredTargetAcceptsDrop)

        controller.updateDrag(Offset(100f, 70f))
        assertEquals("local:1", controller.state.hoveredTargetId)
        assertFalse(controller.state.hoveredTargetAcceptsDrop)

        controller.updateDrag(Offset(100f, 120f))
        assertEquals("local:2", controller.state.hoveredTargetId)
        assertTrue(controller.state.hoveredTargetAcceptsDrop)

        val dropped = controller.endDrag()
        assertNotNull(dropped)
        assertEquals("local:2", droppedTargetId)
    }

    @Test
    fun horizontalAutoScrollStep_andTouchDragFlag_behaveAsExpected() {
        val controller = TrackDragController()
        controller.startDrag(TrackDragPayload(listOf(sampleTrack)), Offset(100f, 100f), isTouchDrag = true)
        assertTrue(controller.state.isTouchDrag)
        controller.cancelDrag()
        assertFalse(controller.state.isTouchDrag)

        val viewport = Rect(20f, 500f, 320f, 600f)
        assertTrue(
            computeHorizontalDragAutoScrollStep(
                pointer = Offset(30f, 550f),
                viewport = viewport,
                edgeZonePx = 40f,
                maxStepPx = 10f,
                canScrollBackward = true,
                canScrollForward = true,
            ) < 0f,
        )
        assertTrue(
            computeHorizontalDragAutoScrollStep(
                pointer = Offset(310f, 550f),
                viewport = viewport,
                edgeZonePx = 40f,
                maxStepPx = 10f,
                canScrollBackward = true,
                canScrollForward = true,
            ) > 0f,
        )
        assertEquals(
            0f,
            computeHorizontalDragAutoScrollStep(
                pointer = Offset(170f, 550f),
                viewport = viewport,
                edgeZonePx = 40f,
                maxStepPx = 10f,
                canScrollBackward = true,
                canScrollForward = true,
            ),
        )
    }
}
