package com.github.adriianh.melo.ui.components.drag

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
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
private val QuickDragThreshold = 22.dp
private const val BATCH_TOUCH_HOLD_MS = 200L
private const val SELECTION_STAGE_EXTRA_HOLD_MS = 400L
private const val ARMED_SCALE = 0.97f

fun Modifier.desktopTrackDragSource(
    track: Track,
    enabled: Boolean,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onLongPressRelease: (() -> Unit)? = null,
    onLongPressActivate: (() -> Unit)? = null,
): Modifier =
    if (!enabled) {
        this
    } else {
        composed {
            val isDesktop = remember { getPlatform().type == PlatformType.DESKTOP }
            val buildBatchPayload: (TrackDragController) -> TrackDragPayload = { controller ->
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
                    buildPayload = buildBatchPayload,
                )
            } else {
                val controller = LocalTrackDragController.current
                this.touchSelectAndDragPointerInput(
                    dragKey = track.id,
                    isSelectionMode = isSelectionMode,
                    isSelected = isSelected,
                    onLongPressActivate = onLongPressActivate,
                    onLongPressRelease = onLongPressRelease,
                    onClearQuickSelection = { controller?.onClearBatchSelection?.invoke() },
                    buildSinglePayload = { clearAfterDrop ->
                        TrackDragPayload(
                            tracks = listOf(track),
                            clearSelectionAfterDrop = clearAfterDrop,
                        )
                    },
                    buildBatchPayload = buildBatchPayload,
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
    onLongPressActivate: (() -> Unit)? = null,
): Modifier =
    if (!enabled) {
        this
    } else {
        composed {
            val isDesktop = remember { getPlatform().type == PlatformType.DESKTOP }
            val batchSelection = LocalPlaylistBatchSelection.current
            val isBatchSelected = batchSelection?.isSelected(ref.id) == true
            val isBatchMode = batchSelection?.isSelectionMode == true
            val buildSinglePayload: (Boolean) -> TrackDragPayload = { clearAfterDrop ->
                TrackDragPayload(
                    collections = listOf(ref),
                    clearSelectionAfterDrop = clearAfterDrop,
                    previewTitle = ref.name,
                    previewSubtitle = subtitle,
                    previewArtworkUrl = artworkUrl,
                )
            }
            val buildBatchPayload: (TrackDragController) -> TrackDragPayload = {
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
                    buildPayload = buildBatchPayload,
                )
            } else {
                this.touchSelectAndDragPointerInput(
                    dragKey = ref.id,
                    isSelectionMode = isBatchMode,
                    isSelected = isBatchSelected,
                    onLongPressActivate = onLongPressActivate,
                    onLongPressRelease = onLongPressRelease,
                    onClearQuickSelection = { batchSelection?.clear() },
                    buildSinglePayload = buildSinglePayload,
                    buildBatchPayload = buildBatchPayload,
                )
            }
        }
    }

private sealed interface Stage1Outcome {
    data object Released : Stage1Outcome

    data class Dragged(
        val position: Offset,
    ) : Stage1Outcome

    data object TimedOutToSelection : Stage1Outcome

    data object Cancelled : Stage1Outcome
}

private suspend fun AwaitPointerEventScope.awaitTouchHold(
    pointerId: PointerId,
    downPos: Offset,
    holdMs: Long,
): Offset? {
    val touchSlop = viewConfiguration.touchSlop
    var anchorPos = downPos
    var cancelled = false
    val timedOut =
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
                    cancelled = true
                    return@withTimeoutOrNull Unit
                }
                anchorPos = change.position
            }
        } == null
    return if (timedOut && !cancelled) anchorPos else null
}

private suspend fun AwaitPointerEventScope.awaitStage1ArmedOutcome(
    pointerId: PointerId,
    holdAnchorPos: Offset,
    quickDragThresholdPx: Float,
    timeoutMs: Long?,
): Stage1Outcome {
    var outcome: Stage1Outcome? = null
    val loop: suspend AwaitPointerEventScope.() -> Unit = {
        while (outcome == null) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == pointerId }
            if (change == null) {
                outcome = Stage1Outcome.Cancelled
            } else {
                change.consume()
                val delta = change.position - holdAnchorPos
                outcome =
                    when {
                        !change.pressed -> Stage1Outcome.Released
                        hypot(delta.x.toDouble(), delta.y.toDouble()) >= quickDragThresholdPx ->
                            Stage1Outcome.Dragged(change.position)
                        else -> null
                    }
            }
        }
    }
    if (timeoutMs != null) {
        withTimeoutOrNull(timeoutMs) { loop() }
    } else {
        loop()
    }
    return outcome ?: Stage1Outcome.TimedOutToSelection
}

private suspend fun AwaitPointerEventScope.trackActiveTouchDrag(
    pointerId: PointerId,
    controller: TrackDragController,
    originInRootProvider: () -> Offset,
    clearQuickSelection: (() -> Unit)?,
) {
    var tracking = true
    while (tracking) {
        val event = awaitPointerEvent()
        val change = event.changes.firstOrNull { it.id == pointerId }
        if (change == null) {
            tracking = false
        } else if (!change.pressed) {
            change.consume()
            val dropped = controller.endDrag()
            if (dropped == null) {
                clearQuickSelection?.invoke()
            }
            tracking = false
        } else {
            val pointerInRoot = originInRootProvider() + change.position
            val hasMoved =
                change.positionChange() != Offset.Zero ||
                    pointerInRoot != controller.state.pointerInRoot
            change.consume()
            if (hasMoved) {
                controller.updateDrag(pointerInRoot)
            }
        }
    }
    if (controller.state.isDragging) {
        controller.cancelDrag()
        clearQuickSelection?.invoke()
    }
}

@Suppress("CyclomaticComplexMethod", "LongMethod", "LongParameterList")
private fun Modifier.touchSelectAndDragPointerInput(
    dragKey: Any,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onLongPressActivate: (() -> Unit)?,
    onLongPressRelease: (() -> Unit)?,
    onClearQuickSelection: (() -> Unit)?,
    buildSinglePayload: (clearSelectionAfterDrop: Boolean) -> TrackDragPayload,
    buildBatchPayload: (TrackDragController) -> TrackDragPayload,
): Modifier =
    composed {
        val controller = LocalTrackDragController.current ?: return@composed this
        val density = LocalDensity.current
        val haptic = LocalHapticFeedback.current
        val quickDragThresholdPx = remember(density) { with(density) { QuickDragThreshold.toPx() } }
        val latestIsSelectionMode = rememberUpdatedState(isSelectionMode)
        val latestIsSelected = rememberUpdatedState(isSelected)
        val latestOnLongPressActivate = rememberUpdatedState(onLongPressActivate)
        val latestOnLongPressRelease = rememberUpdatedState(onLongPressRelease)
        val latestOnClearQuickSelection = rememberUpdatedState(onClearQuickSelection)
        val latestBuildSinglePayload = rememberUpdatedState(buildSinglePayload)
        val latestBuildBatchPayload = rememberUpdatedState(buildBatchPayload)
        var originInRoot by remember { mutableStateOf(Offset.Zero) }
        var isStage1Armed by remember { mutableStateOf(false) }
        val armedScale by animateFloatAsState(
            targetValue = if (isStage1Armed) ARMED_SCALE else 1f,
            label = "touchHoldArmedScale",
        )

        this
            .graphicsLayer {
                scaleX = armedScale
                scaleY = armedScale
            }.onGloballyPositioned { coords ->
                originInRoot = coords.positionInRoot()
            }.pointerInput(dragKey, controller, quickDragThresholdPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    if (down.type != PointerType.Touch) return@awaitEachGesture

                    val wasSelectionMode = latestIsSelectionMode.value
                    val wasSelected = latestIsSelected.value
                    if (wasSelectionMode && !wasSelected) return@awaitEachGesture

                    val pointerId = down.id
                    val holdMs =
                        if (wasSelectionMode) {
                            BATCH_TOUCH_HOLD_MS
                        } else {
                            viewConfiguration.longPressTimeoutMillis
                        }
                    val holdAnchorPos = awaitTouchHold(pointerId, down.position, holdMs) ?: return@awaitEachGesture

                    if (wasSelectionMode) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        controller.startDrag(
                            payload = latestBuildBatchPayload.value(controller),
                            startInRoot = originInRoot + holdAnchorPos,
                            isTouchDrag = true,
                        )
                        trackActiveTouchDrag(
                            pointerId = pointerId,
                            controller = controller,
                            originInRootProvider = { originInRoot },
                            clearQuickSelection = null,
                        )
                        return@awaitEachGesture
                    }

                    val activateSelection = latestOnLongPressActivate.value
                    val openContextMenu = latestOnLongPressRelease.value

                    try {
                        var enterStage2Selection = openContextMenu == null && activateSelection != null
                        if (openContextMenu != null || activateSelection == null) {
                            haptic.performHapticFeedback(
                                if (openContextMenu != null && activateSelection != null) {
                                    HapticFeedbackType.TextHandleMove
                                } else {
                                    HapticFeedbackType.LongPress
                                },
                            )
                            isStage1Armed = true
                            val stage1Timeout = if (activateSelection != null) SELECTION_STAGE_EXTRA_HOLD_MS else null
                            when (
                                val outcome =
                                    awaitStage1ArmedOutcome(
                                        pointerId = pointerId,
                                        holdAnchorPos = holdAnchorPos,
                                        quickDragThresholdPx = quickDragThresholdPx,
                                        timeoutMs = stage1Timeout,
                                    )
                            ) {
                                Stage1Outcome.Released -> {
                                    isStage1Armed = false
                                    openContextMenu?.invoke()
                                    return@awaitEachGesture
                                }

                                is Stage1Outcome.Dragged -> {
                                    isStage1Armed = false
                                    if (activateSelection != null) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    controller.startDrag(
                                        payload = latestBuildSinglePayload.value(false),
                                        startInRoot = originInRoot + outcome.position,
                                        isTouchDrag = true,
                                    )
                                    trackActiveTouchDrag(
                                        pointerId = pointerId,
                                        controller = controller,
                                        originInRootProvider = { originInRoot },
                                        clearQuickSelection = null,
                                    )
                                    return@awaitEachGesture
                                }

                                Stage1Outcome.TimedOutToSelection -> {
                                    isStage1Armed = false
                                    enterStage2Selection = activateSelection != null
                                }

                                Stage1Outcome.Cancelled -> {
                                    isStage1Armed = false
                                    return@awaitEachGesture
                                }
                            }
                        }

                        if (enterStage2Selection && activateSelection != null) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            activateSelection()
                            val stage2Outcome =
                                awaitStage1ArmedOutcome(
                                    pointerId = pointerId,
                                    holdAnchorPos = holdAnchorPos,
                                    quickDragThresholdPx = quickDragThresholdPx,
                                    timeoutMs = null,
                                )
                            if (stage2Outcome is Stage1Outcome.Dragged) {
                                controller.startDrag(
                                    payload = latestBuildSinglePayload.value(true),
                                    startInRoot = originInRoot + stage2Outcome.position,
                                    isTouchDrag = true,
                                )
                                trackActiveTouchDrag(
                                    pointerId = pointerId,
                                    controller = controller,
                                    originInRootProvider = { originInRoot },
                                    clearQuickSelection = { latestOnClearQuickSelection.value?.invoke() },
                                )
                            }
                        }
                    } finally {
                        isStage1Armed = false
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
