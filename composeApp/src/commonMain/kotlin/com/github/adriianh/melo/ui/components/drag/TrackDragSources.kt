package com.github.adriianh.melo.ui.components.drag

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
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
import com.github.adriianh.melo.ui.playlist.merge.LocalPlaylistBatchSelection
import com.github.adriianh.melo.ui.playlist.merge.SelectedPlaylistRef
import com.github.adriianh.melo.util.PlatformType
import com.github.adriianh.melo.util.getPlatform
import kotlin.math.hypot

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
    desktopPayloadDragPointerInput(
        dragKey = track.id,
        enabled = enabled,
        consumeDownOnPress = false,
        thresholdDp = RowDragThreshold,
        buildPayload = { controller ->
            val batch = controller.activeBatchTracks
            val useBatch = isSelectionMode && isSelected && batch.isNotEmpty()
            if (useBatch) {
                TrackDragPayload(tracks = batch, clearSelectionAfterDrop = true)
            } else {
                TrackDragPayload(tracks = listOf(track))
            }
        },
    )

internal fun Modifier.desktopTrackDragHandle(
    track: Track,
    enabled: Boolean,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
): Modifier =
    desktopPayloadDragPointerInput(
        dragKey = track.id,
        enabled = enabled,
        consumeDownOnPress = true,
        thresholdDp = HandleDragThreshold,
        buildPayload = { controller ->
            val batch = controller.activeBatchTracks
            val useBatch = isSelectionMode && isSelected && batch.isNotEmpty()
            if (useBatch) {
                TrackDragPayload(tracks = batch, clearSelectionAfterDrop = true)
            } else {
                TrackDragPayload(tracks = listOf(track))
            }
        },
    )

fun Modifier.desktopCollectionDragSource(
    ref: SelectedPlaylistRef,
    artworkUrl: String?,
    subtitle: String = "",
    enabled: Boolean = true,
): Modifier =
    if (!enabled) {
        this
    } else {
        composed {
            val isDesktop = remember { getPlatform().type == PlatformType.DESKTOP }
            if (!isDesktop) return@composed this
            val batchSelection = LocalPlaylistBatchSelection.current
            val isBatchSelected = batchSelection?.isSelected(ref.id) == true
            val isBatchMode = batchSelection?.isSelectionMode == true

            this.desktopPayloadDragPointerInput(
                dragKey = ref.id to isBatchSelected,
                enabled = true,
                consumeDownOnPress = false,
                thresholdDp = RowDragThreshold,
                buildPayload = {
                    val batch = batchSelection?.selectedList.orEmpty()
                    val useBatch = isBatchMode && isBatchSelected && batch.isNotEmpty()
                    TrackDragPayload(
                        collections = if (useBatch) batch else listOf(ref),
                        clearSelectionAfterDrop = useBatch,
                        previewTitle = ref.name,
                        previewSubtitle = subtitle,
                        previewArtworkUrl = artworkUrl,
                    )
                },
            )
        }
    }

@Suppress("CyclomaticComplexMethod", "LongMethod")
private fun Modifier.desktopPayloadDragPointerInput(
    dragKey: Any,
    enabled: Boolean,
    consumeDownOnPress: Boolean,
    thresholdDp: Dp,
    buildPayload: (TrackDragController) -> TrackDragPayload,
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
                    dragKey,
                    controller,
                    dragThresholdPx,
                    wheelStepPx,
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
                                    controller.startDrag(
                                        payload = buildPayload(controller),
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
