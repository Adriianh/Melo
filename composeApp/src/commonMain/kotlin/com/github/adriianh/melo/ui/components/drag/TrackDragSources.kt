package com.github.adriianh.melo.ui.components.drag

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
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
private val TouchArmedDragThreshold = 6.dp
private const val BATCH_TOUCH_HOLD_MS = 200L

fun Modifier.desktopTrackDragSource(
    track: Track,
    enabled: Boolean,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onLongPressRelease: (() -> Unit)? = null,
): Modifier =
    if (!enabled) {
        this
    } else {
        composed {
            val isDesktop = remember { getPlatform().type == PlatformType.DESKTOP }
            val buildPayload: (TrackDragController) -> TrackDragPayload = { controller ->
                val batch = controller.activeBatchTracks
                val useBatch = isSelectionMode && isSelected && batch.isNotEmpty()
                if (useBatch) {
                    TrackDragPayload(tracks = batch, clearSelectionAfterDrop = true)
                } else {
                    TrackDragPayload(tracks = listOf(track))
                }
            }
            if (isDesktop) {
                this.desktopPayloadDragPointerInput(
                    dragKey = Triple(track.id, isSelectionMode, isSelected),
                    enabled = true,
                    consumeDownOnPress = false,
                    thresholdDp = RowDragThreshold,
                    buildPayload = buildPayload,
                )
            } else {
                this.touchPayloadDragPointerInput(
                    dragKey = Triple(track.id, isSelectionMode, isSelected),
                    enabled = true,
                    startDragOnHold = isSelectionMode && isSelected,
                    onLongPressRelease = onLongPressRelease,
                    buildPayload = buildPayload,
                )
            }
        }
    }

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
    onLongPressRelease: (() -> Unit)? = null,
): Modifier =
    if (!enabled) {
        this
    } else {
        composed {
            val isDesktop = remember { getPlatform().type == PlatformType.DESKTOP }
            val batchSelection = LocalPlaylistBatchSelection.current
            val isBatchSelected = batchSelection?.isSelected(ref.id) == true
            val isBatchMode = batchSelection?.isSelectionMode == true
            val buildPayload: (TrackDragController) -> TrackDragPayload = {
                val batch = batchSelection?.selectedList.orEmpty()
                val useBatch = isBatchMode && isBatchSelected && batch.isNotEmpty()
                TrackDragPayload(
                    collections = if (useBatch) batch else listOf(ref),
                    clearSelectionAfterDrop = useBatch,
                    previewTitle = ref.name,
                    previewSubtitle = subtitle,
                    previewArtworkUrl = artworkUrl,
                )
            }

            if (isDesktop) {
                this.desktopPayloadDragPointerInput(
                    dragKey = ref.id to isBatchSelected,
                    enabled = true,
                    consumeDownOnPress = false,
                    thresholdDp = RowDragThreshold,
                    buildPayload = buildPayload,
                )
            } else {
                this.touchPayloadDragPointerInput(
                    dragKey = Triple(ref.id, isBatchMode, isBatchSelected),
                    enabled = true,
                    startDragOnHold = isBatchMode && isBatchSelected,
                    onLongPressRelease = onLongPressRelease,
                    buildPayload = buildPayload,
                )
            }
        }
    }

@Suppress("CyclomaticComplexMethod", "LongMethod")
private fun Modifier.touchPayloadDragPointerInput(
    dragKey: Any,
    enabled: Boolean,
    startDragOnHold: Boolean,
    onLongPressRelease: (() -> Unit)?,
    buildPayload: (TrackDragController) -> TrackDragPayload,
): Modifier =
    if (!enabled) {
        this
    } else {
        composed {
            val controller = LocalTrackDragController.current ?: return@composed this
            val density = LocalDensity.current
            val haptic = LocalHapticFeedback.current
            val armedDragThresholdPx = remember(density) { with(density) { TouchArmedDragThreshold.toPx() } }
            val latestOnLongPressRelease = rememberUpdatedState(onLongPressRelease)
            val latestBuildPayload = rememberUpdatedState(buildPayload)
            var originInRoot by remember { mutableStateOf(Offset.Zero) }

            this
                .onGloballyPositioned { coords ->
                    originInRoot = coords.positionInRoot()
                }.pointerInput(dragKey, controller, startDragOnHold, armedDragThresholdPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        if (down.type != PointerType.Touch) return@awaitEachGesture

                        val downPos = down.position
                        val pointerId = down.id
                        val touchSlop = viewConfiguration.touchSlop
                        val holdMs =
                            if (startDragOnHold) {
                                BATCH_TOUCH_HOLD_MS
                            } else {
                                viewConfiguration.longPressTimeoutMillis
                            }

                        var cancelledBeforeHold = false
                        val heldLongEnough =
                            withTimeoutOrNull(holdMs) {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == pointerId }
                                    val isReleasedOrConsumed = change == null || !change.pressed || change.isConsumed
                                    val movedPastSlop =
                                        change != null &&
                                            hypot(
                                                (change.position.x - downPos.x).toDouble(),
                                                (change.position.y - downPos.y).toDouble(),
                                            ) >= touchSlop
                                    if (isReleasedOrConsumed || movedPastSlop) {
                                        cancelledBeforeHold = true
                                        return@withTimeoutOrNull Unit
                                    }
                                }
                            } == null

                        if (!heldLongEnough || cancelledBeforeHold) return@awaitEachGesture

                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        var dragStarted = false
                        if (startDragOnHold) {
                            dragStarted = true
                            controller.startDrag(
                                payload = latestBuildPayload.value(controller),
                                startInRoot = originInRoot + downPos,
                                isTouchDrag = true,
                            )
                        }

                        val effectiveArmedSlop = minOf(armedDragThresholdPx, touchSlop * 0.6f)
                        var tracking = true
                        while (tracking) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId }
                            if (change == null) {
                                tracking = false
                            } else if (!change.pressed) {
                                change.consume()
                                if (dragStarted) {
                                    controller.endDrag()
                                } else {
                                    latestOnLongPressRelease.value?.invoke()
                                }
                                tracking = false
                            } else {
                                if (!dragStarted) {
                                    val delta = change.position - downPos
                                    if (hypot(delta.x.toDouble(), delta.y.toDouble()) >= effectiveArmedSlop) {
                                        dragStarted = true
                                        controller.startDrag(
                                            payload = latestBuildPayload.value(controller),
                                            startInRoot = originInRoot + change.position,
                                            isTouchDrag = true,
                                        )
                                    }
                                }
                                if (dragStarted) {
                                    val pointerInRoot = originInRoot + change.position
                                    val hasMoved =
                                        change.positionChange() != Offset.Zero ||
                                            pointerInRoot != controller.state.pointerInRoot
                                    change.consume()
                                    if (hasMoved) {
                                        controller.updateDrag(pointerInRoot)
                                    }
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
