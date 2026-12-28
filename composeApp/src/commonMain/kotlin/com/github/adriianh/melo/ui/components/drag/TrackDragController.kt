package com.github.adriianh.melo.ui.components.drag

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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.melo.ui.playlist.merge.SelectedPlaylistRef
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class TrackDragPayload(
    val tracks: List<Track> = emptyList(),
    val collections: List<SelectedPlaylistRef> = emptyList(),
    val clearSelectionAfterDrop: Boolean = false,
    val previewTitle: String? = null,
    val previewSubtitle: String? = null,
    val previewArtworkUrl: String? = null,
) {
    val primaryTrack: Track? get() = tracks.firstOrNull()
    val isCollectionDrag: Boolean get() = collections.isNotEmpty()
    val count: Int get() = if (isCollectionDrag) collections.size else tracks.size
    val isEmpty: Boolean get() = tracks.isEmpty() && collections.isEmpty()
}

data class TrackDropTarget(
    val id: String,
    val title: String,
    val boundsInRoot: Rect,
    val acceptsDrop: Boolean,
    val acceptsCollectionDrop: Boolean = acceptsDrop,
    val isLocal: Boolean = id.startsWith("local:"),
    val localPlaylistId: Long? = id.removePrefix("local:").toLongOrNull(),
    val remotePlaylist: SearchResult.Playlist? = null,
) {
    fun toSelectedPlaylistRef(): SelectedPlaylistRef =
        SelectedPlaylistRef(
            id = id,
            name = title,
            isLocal = isLocal,
            localPlaylistId = localPlaylistId,
            isEditable = acceptsCollectionDrop,
            remotePlaylist = remotePlaylist,
        )
}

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
    val isTouchDrag: Boolean = false,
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
                    hoveredTargetAcceptsDrop = hovered != null && targetAcceptsPayload(hovered, state.payload),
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
                    hoveredTargetAcceptsDrop = hovered != null && targetAcceptsPayload(hovered, state.payload),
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
        isTouchDrag: Boolean = false,
    ) {
        if (payload.isEmpty) return
        val hovered = findHoveredTargetAt(targets.values, startInRoot)
        state =
            TrackDragState(
                payload = payload,
                pointerInRoot = startInRoot,
                hoveredTargetId = hovered?.id,
                hoveredTargetTitle = hovered?.title,
                hoveredTargetAcceptsDrop = hovered != null && targetAcceptsPayload(hovered, payload),
                isTouchDrag = isTouchDrag,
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
                hoveredTargetAcceptsDrop = hovered != null && targetAcceptsPayload(hovered, state.payload),
            )
    }

    fun endDrag(): Pair<TrackDragPayload, TrackDropTarget>? {
        val payload = state.payload
        val matched =
            if (payload != null) {
                targets.values.firstOrNull {
                    targetAcceptsPayload(it, payload) && it.boundsInRoot.contains(state.pointerInRoot)
                }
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

internal fun targetAcceptsPayload(
    target: TrackDropTarget,
    payload: TrackDragPayload?,
): Boolean =
    if (payload?.isCollectionDrag == true) {
        target.acceptsCollectionDrop && payload.collections.any { it.id != target.id }
    } else {
        target.acceptsDrop
    }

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

internal fun computeHorizontalDragAutoScrollStep(
    pointer: Offset,
    viewport: Rect,
    edgeZonePx: Float,
    maxStepPx: Float,
    canScrollBackward: Boolean,
    canScrollForward: Boolean,
): Float {
    val hasValidArea = viewport.width > 0f && edgeZonePx > 0f && maxStepPx > 0f
    if (!hasValidArea || !viewport.contains(pointer)) return 0f

    val effectiveEdge = minOf(edgeZonePx, viewport.width * 0.25f)
    val distFromStart = pointer.x - viewport.left
    val distFromEnd = viewport.right - pointer.x
    return when {
        distFromStart < effectiveEdge && canScrollBackward -> -maxStepPx * (1f - distFromStart / effectiveEdge)
        distFromEnd < effectiveEdge && canScrollForward -> maxStepPx * (1f - distFromEnd / effectiveEdge)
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
    isHorizontal: Boolean = false,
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
    LaunchedEffect(controller, isDragging, isHorizontal) {
        if (!isDragging) return@LaunchedEffect
        runDragAutoScrollLoop(
            controller = controller,
            isHorizontal = isHorizontal,
            edgeZonePx = with(density) { 40.dp.toPx() },
            maxSpeedPxPerSec = with(density) { 360.dp.toPx() },
            getViewport = { latestBounds.value },
            canScrollBackward = { latestCanBack.value() },
            canScrollForward = { latestCanForward.value() },
            onScrollBy = { step -> latestOnScrollBy.value(step) },
        )
    }
}

@Suppress("LongParameterList")
private suspend fun runDragAutoScrollLoop(
    controller: TrackDragController,
    isHorizontal: Boolean,
    edgeZonePx: Float,
    maxSpeedPxPerSec: Float,
    getViewport: () -> Rect?,
    canScrollBackward: () -> Boolean,
    canScrollForward: () -> Boolean,
    onScrollBy: suspend (Float) -> Unit,
) {
    var lastFrameNanos = 0L
    while (currentCoroutineContext().isActive && controller.state.isDragging) {
        val frameNanos = withFrameNanos { it }
        val dtSec =
            if (lastFrameNanos == 0L) {
                0f
            } else {
                ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            }
        lastFrameNanos = frameNanos
        val bounds = getViewport() ?: continue
        val step =
            if (isHorizontal) {
                computeHorizontalDragAutoScrollStep(
                    pointer = controller.state.pointerInRoot,
                    viewport = bounds,
                    edgeZonePx = edgeZonePx,
                    maxStepPx = maxSpeedPxPerSec * dtSec,
                    canScrollBackward = canScrollBackward(),
                    canScrollForward = canScrollForward(),
                )
            } else {
                computeDragAutoScrollStep(
                    pointer = controller.state.pointerInRoot,
                    viewport = bounds,
                    edgeZonePx = edgeZonePx,
                    maxStepPx = maxSpeedPxPerSec * dtSec,
                    canScrollBackward = canScrollBackward(),
                    canScrollForward = canScrollForward(),
                )
            }
        if (step != 0f) {
            onScrollBy(step)
        }
    }
}
