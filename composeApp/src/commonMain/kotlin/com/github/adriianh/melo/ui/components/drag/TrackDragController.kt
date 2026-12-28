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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.Track
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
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

data class TrackDropScrollZone(
    val id: String,
    val boundsInRoot: Rect,
    val onScrollBy: (Float) -> Unit,
)

data class TrackDragState(
    val payload: TrackDragPayload? = null,
    val pointerInRoot: Offset = Offset.Zero,
    val hoveredTargetId: String? = null,
    val hoveredTargetTitle: String? = null,
    val hoveredTargetAcceptsDrop: Boolean = false,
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
    private val targetOwners = HashMap<String, Any>()
    private val scrollZones = LinkedHashMap<String, TrackDropScrollZone>()
    private val scrollZoneOwners = HashMap<String, Any>()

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

    fun registerTarget(
        target: TrackDropTarget,
        ownerToken: Any? = null,
    ) {
        targets[target.id] = target
        if (ownerToken != null) {
            targetOwners[target.id] = ownerToken
        } else {
            targetOwners.remove(target.id)
        }
        if (state.isDragging) {
            val hovered = findHoveredTargetAt(targets.values, state.pointerInRoot)
            state =
                state.copy(
                    hoveredTargetId = hovered?.id,
                    hoveredTargetTitle = hovered?.title,
                    hoveredTargetAcceptsDrop = hovered?.acceptsDrop == true,
                )
        }
    }

    fun unregisterTarget(
        id: String,
        ownerToken: Any? = null,
    ) {
        val currentOwner = targetOwners[id]
        if (ownerToken != null && currentOwner != null && currentOwner !== ownerToken) return
        targets.remove(id)
        targetOwners.remove(id)
        if (state.hoveredTargetId == id) {
            val hovered = findHoveredTargetAt(targets.values, state.pointerInRoot)
            state =
                state.copy(
                    hoveredTargetId = hovered?.id,
                    hoveredTargetTitle = hovered?.title,
                    hoveredTargetAcceptsDrop = hovered?.acceptsDrop == true,
                )
        }
    }

    fun registerScrollZone(
        zone: TrackDropScrollZone,
        ownerToken: Any? = null,
    ) {
        scrollZones[zone.id] = zone
        if (ownerToken != null) {
            scrollZoneOwners[zone.id] = ownerToken
        } else {
            scrollZoneOwners.remove(zone.id)
        }
    }

    fun unregisterScrollZone(
        id: String,
        ownerToken: Any? = null,
    ) {
        val currentOwner = scrollZoneOwners[id]
        if (ownerToken != null && currentOwner != null && currentOwner !== ownerToken) return
        scrollZones.remove(id)
        scrollZoneOwners.remove(id)
    }

    fun scrollAtPointer(deltaPx: Float): Boolean {
        val zone =
            if (state.isDragging && deltaPx != 0f) {
                scrollZones.values.firstOrNull { it.boundsInRoot.contains(state.pointerInRoot) }
            } else {
                null
            }
        if (zone != null) {
            zone.onScrollBy(deltaPx)
        }
        return zone != null
    }

    fun startDrag(
        payload: TrackDragPayload,
        startInRoot: Offset,
    ) {
        if (payload.tracks.isEmpty()) return
        val hovered = findHoveredTargetAt(targets.values, startInRoot)
        state =
            TrackDragState(
                payload = payload,
                pointerInRoot = startInRoot,
                hoveredTargetId = hovered?.id,
                hoveredTargetTitle = hovered?.title,
                hoveredTargetAcceptsDrop = hovered?.acceptsDrop == true,
            )
    }

    fun updateDrag(pointerInRoot: Offset) {
        if (!state.isDragging) return
        val hovered = findHoveredTargetAt(targets.values, pointerInRoot)
        state =
            state.copy(
                pointerInRoot = pointerInRoot,
                hoveredTargetId = hovered?.id,
                hoveredTargetTitle = hovered?.title,
                hoveredTargetAcceptsDrop = hovered?.acceptsDrop == true,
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
}

internal fun findDropTargetAt(
    targets: Collection<TrackDropTarget>,
    point: Offset,
): TrackDropTarget? = targets.firstOrNull { it.acceptsDrop && it.boundsInRoot.contains(point) }

internal fun findHoveredTargetAt(
    targets: Collection<TrackDropTarget>,
    point: Offset,
): TrackDropTarget? = targets.firstOrNull { it.boundsInRoot.contains(point) }

internal fun clipBoundsToViewport(
    bounds: Rect,
    viewport: Rect?,
): Rect {
    if (viewport == null) return bounds
    val clipped = bounds.intersect(viewport)
    return if (clipped.width > 0f && clipped.height > 0f) clipped else Rect.Zero
}

internal fun computeDragAutoScrollStep(
    pointer: Offset,
    viewport: Rect,
    edgeZonePx: Float,
    maxStepPx: Float,
    canScrollBackward: Boolean,
    canScrollForward: Boolean,
): Float {
    val hasValidArea = viewport.height > 0f && edgeZonePx > 0f && maxStepPx > 0f
    if (!hasValidArea || !viewport.contains(pointer)) return 0f

    val effectiveEdge = minOf(edgeZonePx, viewport.height * 0.25f)
    val distFromTop = pointer.y - viewport.top
    val distFromBottom = viewport.bottom - pointer.y
    return when {
        distFromTop < effectiveEdge && canScrollBackward -> -maxStepPx * (1f - distFromTop / effectiveEdge)
        distFromBottom < effectiveEdge && canScrollForward -> maxStepPx * (1f - distFromBottom / effectiveEdge)
        else -> 0f
    }
}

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

@Suppress("FunctionNaming", "ktlint:standard:function-naming")
@Composable
internal fun BindTrackDragScrollZone(
    zoneId: String,
    viewportBounds: Rect?,
    canScrollBackward: () -> Boolean,
    canScrollForward: () -> Boolean,
    onScrollBy: suspend (Float) -> Unit,
) {
    val controller = LocalTrackDragController.current ?: return
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val ownerToken = remember { Any() }
    val latestBounds = rememberUpdatedState(viewportBounds)
    val latestCanBack = rememberUpdatedState(canScrollBackward)
    val latestCanForward = rememberUpdatedState(canScrollForward)
    val latestOnScrollBy = rememberUpdatedState(onScrollBy)

    LaunchedEffect(controller, zoneId, viewportBounds) {
        if (viewportBounds != null && viewportBounds.width > 0f && viewportBounds.height > 0f) {
            controller.registerScrollZone(
                zone =
                    TrackDropScrollZone(
                        id = zoneId,
                        boundsInRoot = viewportBounds,
                        onScrollBy = { deltaPx -> scope.launch { latestOnScrollBy.value(deltaPx) } },
                    ),
                ownerToken = ownerToken,
            )
        } else {
            controller.unregisterScrollZone(zoneId, ownerToken)
        }
    }

    DisposableEffect(controller, zoneId) {
        onDispose { controller.unregisterScrollZone(zoneId, ownerToken) }
    }

    val isDragging = controller.state.isDragging
    LaunchedEffect(controller, isDragging) {
        if (!isDragging) return@LaunchedEffect
        val edgeZonePx = with(density) { 40.dp.toPx() }
        val maxSpeedPxPerSec = with(density) { 360.dp.toPx() }
        var lastFrameNanos = 0L
        while (isActive && controller.state.isDragging) {
            val frameNanos = withFrameNanos { it }
            val dtSec =
                if (lastFrameNanos == 0L) {
                    0f
                } else {
                    ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                }
            lastFrameNanos = frameNanos
            val bounds = latestBounds.value ?: continue
            val step =
                computeDragAutoScrollStep(
                    pointer = controller.state.pointerInRoot,
                    viewport = bounds,
                    edgeZonePx = edgeZonePx,
                    maxStepPx = maxSpeedPxPerSec * dtSec,
                    canScrollBackward = latestCanBack.value(),
                    canScrollForward = latestCanForward.value(),
                )
            if (step != 0f) {
                latestOnScrollBy.value(step)
            }
        }
    }
}

internal fun shouldStartTrackDrag(
    pointerType: PointerType,
    isPrimaryPressed: Boolean,
    isConsumed: Boolean,
): Boolean = pointerType == PointerType.Mouse && isPrimaryPressed && !isConsumed

private val RowDragThreshold = 10.dp
private val HandleDragThreshold = 4.dp

fun Modifier.desktopTrackDragSource(
    track: Track,
    enabled: Boolean,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
): Modifier =
    desktopTrackDragPointerInput(
        track = track,
        enabled = enabled,
        isSelectionMode = isSelectionMode,
        isSelected = isSelected,
        consumeDownOnPress = false,
        thresholdDp = RowDragThreshold,
    )

internal fun Modifier.desktopTrackDragHandle(
    track: Track,
    enabled: Boolean,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
): Modifier =
    desktopTrackDragPointerInput(
        track = track,
        enabled = enabled,
        isSelectionMode = isSelectionMode,
        isSelected = isSelected,
        consumeDownOnPress = true,
        thresholdDp = HandleDragThreshold,
    )

@Suppress("CyclomaticComplexMethod", "LongMethod")
private fun Modifier.desktopTrackDragPointerInput(
    track: Track,
    enabled: Boolean,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    consumeDownOnPress: Boolean,
    thresholdDp: Dp,
): Modifier =
    if (!enabled) {
        this
    } else {
        composed {
            val controller = LocalTrackDragController.current ?: return@composed this
            val density = LocalDensity.current
            val dragThresholdPx = remember(density, thresholdDp) { with(density) { thresholdDp.toPx() } }
            val wheelStepPx = remember(density) { with(density) { 64.dp.toPx() } }
            var originInRoot by remember { mutableStateOf(Offset.Zero) }

            this
                .onGloballyPositioned { coords ->
                    originInRoot = coords.positionInRoot()
                }.pointerInput(
                    track.id,
                    controller,
                    dragThresholdPx,
                    wheelStepPx,
                    isSelectionMode,
                    isSelected,
                    consumeDownOnPress,
                ) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        if (
                            !shouldStartTrackDrag(
                                pointerType = down.type,
                                isPrimaryPressed = currentEvent.buttons.isPrimaryPressed,
                                isConsumed = down.isConsumed,
                            )
                        ) {
                            return@awaitEachGesture
                        }

                        if (consumeDownOnPress) {
                            down.consume()
                        }

                        val downPos = down.position
                        var dragStarted = false
                        val pointerId = down.id
                        var tracking = true

                        while (tracking) {
                            val event = awaitPointerEvent()
                            if (dragStarted && event.type == PointerEventType.Scroll) {
                                val firstChange = event.changes.firstOrNull()
                                val scrollDeltaY = firstChange?.scrollDelta?.y ?: 0f
                                if (scrollDeltaY != 0f && controller.scrollAtPointer(scrollDeltaY * wheelStepPx)) {
                                    event.changes.forEach { it.consume() }
                                }
                                continue
                            }
                            val change = event.changes.firstOrNull { it.id == pointerId }
                            if (change == null) {
                                tracking = false
                            } else if (!change.pressed) {
                                if (dragStarted) {
                                    change.consume()
                                    controller.endDrag()
                                }
                                tracking = false
                            } else if (!dragStarted && !consumeDownOnPress && change.isConsumed) {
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
