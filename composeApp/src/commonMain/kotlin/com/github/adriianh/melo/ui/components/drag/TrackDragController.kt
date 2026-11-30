package com.github.adriianh.melo.ui.components.drag

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.Track
import kotlin.math.hypot

data class TrackDragPayload(
    val tracks: List<Track>,
    val clearSelectionAfterDrop: Boolean = false,
) {
    val primaryTrack: Track? get() = tracks.firstOrNull()
    val count: Int get() = tracks.size
}

data class TrackDropTarget(
    val id: String,
    val title: String,
    val boundsInRoot: Rect,
    val acceptsDrop: Boolean,
)

data class TrackDragState(
    val payload: TrackDragPayload? = null,
    val pointerInRoot: Offset = Offset.Zero,
    val hoveredTargetId: String? = null,
    val hoveredTargetTitle: String? = null,
) {
    val isDragging: Boolean get() = payload != null
}

@Stable
class TrackDragController(
    private val onDrop: (TrackDragPayload, TrackDropTarget) -> Unit = { _, _ -> },
) {
    var state by mutableStateOf(TrackDragState())
        private set

    var activeBatchTracks: List<Track> = emptyList()
        private set

    var onClearBatchSelection: (() -> Unit)? = null
        private set

    private val targets = LinkedHashMap<String, TrackDropTarget>()

    fun bindBatchSelection(
        tracks: List<Track>,
        onClear: () -> Unit,
    ) {
        activeBatchTracks = tracks
        onClearBatchSelection = onClear
    }

    fun clearBatchSelectionBinding() {
        activeBatchTracks = emptyList()
        onClearBatchSelection = null
    }

    fun registerTarget(target: TrackDropTarget) {
        targets[target.id] = target
        if (state.isDragging) {
            refreshHoveredTarget(state.pointerInRoot)
        }
    }

    fun unregisterTarget(id: String) {
        targets.remove(id)
        if (state.hoveredTargetId == id) {
            refreshHoveredTarget(state.pointerInRoot)
        }
    }

    fun startDrag(
        payload: TrackDragPayload,
        startInRoot: Offset,
    ) {
        if (payload.tracks.isEmpty()) return
        val matched = findDropTargetAt(targets.values, startInRoot)
        state =
            TrackDragState(
                payload = payload,
                pointerInRoot = startInRoot,
                hoveredTargetId = matched?.id,
                hoveredTargetTitle = matched?.title,
            )
    }

    fun updateDrag(pointerInRoot: Offset) {
        if (!state.isDragging) return
        val matched = findDropTargetAt(targets.values, pointerInRoot)
        state =
            state.copy(
                pointerInRoot = pointerInRoot,
                hoveredTargetId = matched?.id,
                hoveredTargetTitle = matched?.title,
            )
    }

    fun endDrag(): Pair<TrackDragPayload, TrackDropTarget>? {
        val payload = state.payload
        val matched =
            if (payload != null) {
                findDropTargetAt(targets.values, state.pointerInRoot)
            } else {
                null
            }
        state = TrackDragState()
        if (payload != null && matched != null) {
            onDrop(payload, matched)
            return payload to matched
        }
        return null
    }

    fun cancelDrag() {
        if (state.isDragging) {
            state = TrackDragState()
        }
    }

    private fun refreshHoveredTarget(point: Offset) {
        val matched = findDropTargetAt(targets.values, point)
        state =
            state.copy(
                hoveredTargetId = matched?.id,
                hoveredTargetTitle = matched?.title,
            )
    }
}

internal fun findDropTargetAt(
    targets: Collection<TrackDropTarget>,
    point: Offset,
): TrackDropTarget? = targets.firstOrNull { it.acceptsDrop && it.boundsInRoot.contains(point) }

val LocalTrackDragController = staticCompositionLocalOf<TrackDragController?> { null }

@Suppress("FunctionNaming", "ktlint:standard:function-naming")
@Composable
fun BindBatchSelectionForDrag(
    selectedTracks: List<Track>,
    onClearSelection: () -> Unit,
) {
    val controller = LocalTrackDragController.current ?: return
    LaunchedEffect(controller, selectedTracks) {
        controller.bindBatchSelection(selectedTracks, onClearSelection)
    }
    DisposableEffect(controller) {
        onDispose { controller.clearBatchSelectionBinding() }
    }
}

@Suppress("CyclomaticComplexMethod", "LongMethod")
fun Modifier.desktopTrackDragSource(
    track: Track,
    enabled: Boolean,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
): Modifier =
    if (!enabled) {
        this
    } else {
        composed {
            val controller = LocalTrackDragController.current ?: return@composed this
            val density = LocalDensity.current
            val dragThresholdPx = remember(density) { with(density) { 10.dp.toPx() } }
            var originInRoot by remember { mutableStateOf(Offset.Zero) }

            this
                .onGloballyPositioned { coords ->
                    originInRoot = coords.positionInRoot()
                }.pointerInput(track.id, controller, dragThresholdPx, isSelectionMode, isSelected) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val initialEvent = currentEvent
                        if (!initialEvent.buttons.isPrimaryPressed) return@awaitEachGesture

                        val downPos = down.position
                        var dragStarted = false
                        val pointerId = down.id
                        var tracking = true

                        while (tracking) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId }
                            if (change == null) {
                                tracking = false
                            } else if (!change.pressed) {
                                if (dragStarted) {
                                    change.consume()
                                    controller.endDrag()
                                }
                                tracking = false
                            } else {
                                val delta = change.position - downPos
                                if (!dragStarted && hypot(delta.x.toDouble(), delta.y.toDouble()) >= dragThresholdPx) {
                                    dragStarted = true
                                    val batch = controller.activeBatchTracks
                                    val useBatch = isSelectionMode && isSelected && batch.isNotEmpty()
                                    val payload =
                                        if (useBatch) {
                                            TrackDragPayload(tracks = batch, clearSelectionAfterDrop = true)
                                        } else {
                                            TrackDragPayload(tracks = listOf(track))
                                        }
                                    controller.startDrag(
                                        payload = payload,
                                        startInRoot = originInRoot + change.position,
                                    )
                                }
                                if (dragStarted && change.positionChange() != Offset.Zero) {
                                    change.consume()
                                    controller.updateDrag(originInRoot + change.position)
                                }
                            }
                        }
                        if (dragStarted && controller.state.isDragging) {
                            controller.cancelDrag()
                        }
                    }
                }
        }
    }
