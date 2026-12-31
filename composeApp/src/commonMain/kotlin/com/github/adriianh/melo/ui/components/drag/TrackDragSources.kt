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
import androidx.compose.ui.input.pointer.PointerEventPass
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
import com.github.adriianh.melo.ui.components.controls.LocalSwipeDragCoordinator
import com.github.adriianh.melo.ui.playlist.merge.LocalPlaylistBatchSelection
import com.github.adriianh.melo.ui.playlist.merge.SelectedPlaylistRef
import com.github.adriianh.melo.util.PlatformType
import com.github.adriianh.melo.util.getPlatform
import kotlin.math.abs
import kotlin.math.hypot

internal fun shouldStartTrackDrag(
    pointerType: PointerType,
    isPrimaryPressed: Boolean,
    isConsumed: Boolean,
): Boolean = pointerType == PointerType.Mouse && isPrimaryPressed && !isConsumed

internal fun resolveDesktopDragThresholdPx(
    requestedThresholdPx: Float,
    touchSlopPx: Float,
): Float = minOf(requestedThresholdPx, (touchSlopPx - 1f).coerceAtLeast(1f))

internal enum class DesktopDragAxisDecision {
    PENDING,
    START_DRAG,
    YIELD_TO_SWIPE,
}

internal const val DESKTOP_DRAG_VERTICAL_SLOPE_RATIO = 0.75f

internal fun resolveDesktopDragAxisDecision(
    delta: Offset,
    thresholdPx: Float,
    requireVerticalBias: Boolean,
    verticalSlopeRatio: Float = DESKTOP_DRAG_VERTICAL_SLOPE_RATIO,
): DesktopDragAxisDecision {
    val dx = abs(delta.x)
    val dy = abs(delta.y)
    return when {
        hypot(dx.toDouble(), dy.toDouble()) < thresholdPx -> DesktopDragAxisDecision.PENDING
        !requireVerticalBias || dy >= dx * verticalSlopeRatio -> DesktopDragAxisDecision.START_DRAG
        else -> DesktopDragAxisDecision.YIELD_TO_SWIPE
    }
}

private val RowDragThreshold = 10.dp
private val QuickDragThreshold = 22.dp
private const val DESKTOP_HOLD_ARM_MS = 200L
private const val DESKTOP_ARMED_SCALE = 0.985f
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
                    dragKey = track.id,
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

private sealed interface DesktopPreDragOutcome {
    data object HoldArmed : DesktopPreDragOutcome

    data class StartDrag(
        val position: Offset,
    ) : DesktopPreDragOutcome

    data object YieldToSwipe : DesktopPreDragOutcome

    data object Cancelled : DesktopPreDragOutcome
}

private suspend fun AwaitPointerEventScope.awaitDesktopHoldOrAxisDecision(
    pointerId: PointerId,
    downPos: Offset,
    thresholdPx: Float,
    consumeDownOnPress: Boolean,
): DesktopPreDragOutcome {
    var outcome: DesktopPreDragOutcome? = null
    val timedOut =
        withTimeoutOrNull(DESKTOP_HOLD_ARM_MS) {
            while (outcome == null) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == pointerId }
                val consumedExternally = !consumeDownOnPress && change?.isConsumed == true
                if (change == null || !change.pressed || consumedExternally) {
                    outcome = DesktopPreDragOutcome.Cancelled
                } else {
                    when (
                        resolveDesktopDragAxisDecision(
                            delta = change.position - downPos,
                            thresholdPx = thresholdPx,
                            requireVerticalBias = true,
                        )
                    ) {
                        DesktopDragAxisDecision.PENDING -> Unit
                        DesktopDragAxisDecision.START_DRAG -> {
                            change.consume()
                            outcome = DesktopPreDragOutcome.StartDrag(change.position)
                        }
                        DesktopDragAxisDecision.YIELD_TO_SWIPE -> {
                            outcome = DesktopPreDragOutcome.YieldToSwipe
                        }
                    }
                }
            }
        } == null
    return outcome ?: if (timedOut) DesktopPreDragOutcome.HoldArmed else DesktopPreDragOutcome.Cancelled
}

@Suppress("CyclomaticComplexMethod", "LongMethod", "NestedBlockDepth")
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
            val latestBuildPayload = rememberUpdatedState(buildPayload)
            val latestSwipeCoordinator = rememberUpdatedState(LocalSwipeDragCoordinator.current)
            var originInRoot by remember { mutableStateOf(Offset.Zero) }
            var isHoldArmed by remember { mutableStateOf(false) }
            val armedScale by animateFloatAsState(
                targetValue = if (isHoldArmed) DESKTOP_ARMED_SCALE else 1f,
                label = "desktopDragHoldArmedScale",
            )

            this
                .graphicsLayer {
                    scaleX = armedScale
                    scaleY = armedScale
                }.onGloballyPositioned { coords ->
                    originInRoot = coords.positionInRoot()
                }.pointerInput(
                    dragKey,
                    controller,
                    dragThresholdPx,
                    wheelStepPx,
                    consumeDownOnPress,
                ) {
                    val effectiveThresholdPx =
                        resolveDesktopDragThresholdPx(
                            requestedThresholdPx = dragThresholdPx,
                            touchSlopPx = viewConfiguration.touchSlop,
                        )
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

                        val coordinator = latestSwipeCoordinator.value
                        val hasSwipeableParent = coordinator?.isSwipeCapable == true
                        val downPos = down.position
                        val pointerId = down.id
                        var dragStarted = false
                        var yieldedToSwipe = false
                        var holdArmed = false
                        var tracking = true

                        try {
                            if (hasSwipeableParent) {
                                when (
                                    val preOutcome =
                                        awaitDesktopHoldOrAxisDecision(
                                            pointerId = pointerId,
                                            downPos = downPos,
                                            thresholdPx = effectiveThresholdPx,
                                            consumeDownOnPress = consumeDownOnPress,
                                        )
                                ) {
                                    DesktopPreDragOutcome.HoldArmed -> {
                                        holdArmed = true
                                        isHoldArmed = true
                                    }
                                    is DesktopPreDragOutcome.StartDrag -> {
                                        dragStarted = true
                                        controller.startDrag(
                                            payload = latestBuildPayload.value(controller),
                                            startInRoot = originInRoot + preOutcome.position,
                                        )
                                    }
                                    DesktopPreDragOutcome.YieldToSwipe -> {
                                        yieldedToSwipe = true
                                    }
                                    DesktopPreDragOutcome.Cancelled -> {
                                        tracking = false
                                    }
                                }
                            }

                            while (tracking) {
                                val pass = if (yieldedToSwipe) PointerEventPass.Final else PointerEventPass.Main
                                val event = awaitPointerEvent(pass = pass)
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
                                } else if (yieldedToSwipe) {
                                    if (coordinator?.consumeEscalation() == true) {
                                        yieldedToSwipe = false
                                        dragStarted = true
                                        controller.startDrag(
                                            payload = latestBuildPayload.value(controller),
                                            startInRoot = originInRoot + change.position,
                                        )
                                    }
                                } else if (!dragStarted && !consumeDownOnPress && change.isConsumed) {
                                    tracking = false
                                } else if (!dragStarted) {
                                    when (
                                        resolveDesktopDragAxisDecision(
                                            delta = change.position - downPos,
                                            thresholdPx = effectiveThresholdPx,
                                            requireVerticalBias = hasSwipeableParent && !holdArmed,
                                        )
                                    ) {
                                        DesktopDragAxisDecision.PENDING -> Unit
                                        DesktopDragAxisDecision.START_DRAG -> {
                                            isHoldArmed = false
                                            dragStarted = true
                                            change.consume()
                                            controller.startDrag(
                                                payload = latestBuildPayload.value(controller),
                                                startInRoot = originInRoot + change.position,
                                            )
                                        }
                                        DesktopDragAxisDecision.YIELD_TO_SWIPE -> {
                                            yieldedToSwipe = true
                                        }
                                    }
                                } else if (change.positionChange() != Offset.Zero) {
                                    change.consume()
                                    controller.updateDrag(originInRoot + change.position)
                                }
                            }
                        } finally {
                            isHoldArmed = false
                            if (dragStarted && controller.state.isDragging) {
                                controller.cancelDrag()
                            }
                        }
                    }
                }
        }
    }
