@file:Suppress("CyclomaticComplexMethod", "FunctionNaming", "LongMethod", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.components.controls

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureResolver
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureSlot
import com.github.adriianh.core.domain.shortcuts.ActionIds
import com.github.adriianh.melo.shortcuts.LocalManualQueueIds
import com.github.adriianh.melo.shortcuts.LocalMobileGestureOverrides
import com.github.adriianh.melo.shortcuts.LocalRemoveFromQueueAction
import com.github.adriianh.melo.shortcuts.LocalTrackActionExecutor
import com.github.adriianh.melo.ui.components.drag.LocalTrackDragController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private val LeadingThreshold = 56.dp
private val LeadingMaxDrag = 88.dp
private val TrailingShortThreshold = 56.dp
private val TrailingSingleMaxDrag = 88.dp
private val TrailingResistanceStart = 104.dp
private val TrailingLongMinThreshold = 152.dp
private val TrailingLongMaxThreshold = 210.dp
private val TrailingLongFollowThrough = 32.dp
private val VerticalCancelThreshold = 48.dp
private const val TRAILING_LONG_WIDTH_FRACTION = 0.40f
private const val TRAILING_MID_DRAG_RESISTANCE = 0.78f
private const val MAX_TRAILING_ACTIONS = 2

@Composable
fun MeloSwipeableItem(
    onSwipeRight: () -> Unit,
    trailingActions: List<Pair<SwipeAction, () -> Unit>> = emptyList(),
    modifier: Modifier = Modifier,
    leadingAction: SwipeAction = MeloSwipeActions.like(),
    state: SwipeRevealState = rememberSwipeRevealState(initialOffsetDp = 0f),
    enabled: Boolean = true,
    leadingEnabled: Boolean = true,
    cornerRadius: Int = 8,
    initialOffsetDp: Float = 0f,
    track: Track? = null,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val coroutineScope = rememberCoroutineScope()
    val gestureOverrides = LocalMobileGestureOverrides.current
    val trackActionExecutor = LocalTrackActionExecutor.current
    val manualQueueIds = LocalManualQueueIds.current
    val removeFromQueue = LocalRemoveFromQueueAction.current
    val dragController = LocalTrackDragController.current
    val isExternalDragActive = dragController?.state?.isDragging == true
    val swipeEnabled = enabled && gestureOverrides?.enabled != false && !isExternalDragActive
    val isLikedTrack = leadingAction.icon == Icons.Default.HeartBroken

    val rightSlotActionId =
        if (track != null) {
            MobileGestureResolver.resolveActionId(MobileGestureSlot.TRACK_ROW_SWIPE_RIGHT, gestureOverrides)
        } else {
            MobileGestureSlot.TRACK_ROW_SWIPE_RIGHT.defaultActionId
        }
    val leftPrimaryActionId =
        MobileGestureResolver.resolveActionId(MobileGestureSlot.TRACK_ROW_SWIPE_LEFT_PRIMARY, gestureOverrides)
    val leftSecondaryActionId =
        MobileGestureResolver.resolveActionId(MobileGestureSlot.TRACK_ROW_SWIPE_LEFT_SECONDARY, gestureOverrides)

    val rightCustomized =
        track != null && rightSlotActionId != MobileGestureSlot.TRACK_ROW_SWIPE_RIGHT.defaultActionId
    val resolvedLeadingAction =
        if (rightCustomized && rightSlotActionId != null) {
            MeloSwipeActions.forActionId(rightSlotActionId, leadingAction, isLiked = isLikedTrack)
        } else {
            leadingAction
        }
    val resolvedOnSwipeRight: () -> Unit =
        if (rightCustomized && rightSlotActionId != null) {
            { trackActionExecutor(rightSlotActionId, track) }
        } else {
            onSwipeRight
        }

    val effectiveTrailing =
        resolveConfiguredTrailingActions(
            defaultTrailing = trailingActions,
            leftPrimaryActionId = leftPrimaryActionId,
            leftSecondaryActionId = leftSecondaryActionId,
            track = track,
            isLiked = isLikedTrack,
            isManuallyQueued = track != null && track.id in manualQueueIds,
            trackActionExecutor = trackActionExecutor,
            onRemoveFromQueue = removeFromQueue,
        )
    val hasLeadingSwipe = leadingEnabled && rightSlotActionId != null
    val hasActiveSwipeParent =
        enabled && gestureOverrides?.enabled != false && (hasLeadingSwipe || effectiveTrailing.isNotEmpty())
    val swipeCoordinator = remember { SwipeDragCoordinator() }
    swipeCoordinator.isSwipeCapable = hasActiveSwipeParent
    val hapticEnabled = gestureOverrides?.hapticFeedback != false
    val rowWidthPx = remember { mutableIntStateOf(0) }
    val maxLeadingPx = if (hasLeadingSwipe) with(density) { LeadingMaxDrag.toPx() } else 0f
    val thresholdPx = with(density) { LeadingThreshold.toPx() }
    val verticalCancelPx = with(density) { VerticalCancelThreshold.toPx() }
    val trailingShortPx = if (effectiveTrailing.isNotEmpty()) with(density) { TrailingShortThreshold.toPx() } else 0f
    val resistanceStartPx = with(density) { TrailingResistanceStart.toPx() }
    val trailingLongPx =
        if (effectiveTrailing.size >= 2) {
            val minPx = with(density) { TrailingLongMinThreshold.toPx() }
            val maxPx = with(density) { TrailingLongMaxThreshold.toPx() }
            (rowWidthPx.intValue * TRAILING_LONG_WIDTH_FRACTION).coerceIn(minPx, maxPx)
        } else {
            0f
        }
    val trailingMaxDragPx =
        when (effectiveTrailing.size) {
            0 -> 0f
            1 -> with(density) { TrailingSingleMaxDrag.toPx() }
            else -> trailingLongPx + with(density) { TrailingLongFollowThrough.toPx() }
        }
    val resolvedState = resolveSwipeState(state, initialOffsetDp, coroutineScope, trailingMaxDragPx)
    val hapticStage = remember { mutableIntStateOf(0) }

    SwipeRevealBackHandler(enabled = resolvedState.isOpen, onBack = { resolvedState.close() })

    LaunchedEffect(swipeEnabled) {
        if (!swipeEnabled && abs(resolvedState.offsetX.value) > 0.5f) {
            hapticStage.intValue = 0
            resetSwipeToIdle(resolvedState)
        }
    }

    val logicalOffset = resolvedState.offsetX.value
    val isLeadingCommitted = maxLeadingPx > 0f && logicalOffset >= thresholdPx
    val trailingStage =
        when {
            effectiveTrailing.isEmpty() -> 0
            trailingLongPx > 0f && -logicalOffset >= trailingLongPx -> 2
            trailingShortPx > 0f && -logicalOffset >= trailingShortPx -> 1
            else -> 0
        }
    val activeTrailingAction =
        when (trailingStage) {
            2 -> effectiveTrailing.getOrNull(1)?.first ?: effectiveTrailing.firstOrNull()?.first
            else -> effectiveTrailing.firstOrNull()?.first
        }
    val leadingBgColor by animateColorAsState(
        targetValue =
            if (isLeadingCommitted) {
                resolvedLeadingAction.commitColor
            } else {
                resolvedLeadingAction.containerColor
            },
        label = "leadingBg",
    )
    val leadingContentColor by animateColorAsState(
        targetValue =
            if (isLeadingCommitted) {
                resolvedLeadingAction.onCommitColor
            } else {
                resolvedLeadingAction.contentColor
            },
        label = "leadingContent",
    )
    val trailingBgColor by animateColorAsState(
        targetValue =
            when {
                activeTrailingAction == null -> Color.Transparent
                trailingStage > 0 -> activeTrailingAction.commitColor
                else -> activeTrailingAction.containerColor
            },
        label = "trailingBg",
    )
    val trailingContentColor by animateColorAsState(
        targetValue =
            when {
                activeTrailingAction == null -> Color.Transparent
                trailingStage > 0 -> activeTrailingAction.onCommitColor
                else -> activeTrailingAction.contentColor
            },
        label = "trailingContent",
    )
    val physicalOffsetPx = if (isRtl) -logicalOffset else logicalOffset

    Box(
        modifier =
            modifier
                .onSizeChanged { rowWidthPx.intValue = it.width }
                .clip(RoundedCornerShape(cornerRadius.dp))
                .nestedScroll(rememberSwipeNestedScrollConnection(resolvedState))
                .semantics {
                    if (enabled) {
                        customActions =
                            buildSwipeCustomActions(
                                leadingAction = if (hasLeadingSwipe) resolvedLeadingAction else null,
                                trailingActions = effectiveTrailing,
                                state = resolvedState,
                                onSwipeRight = resolvedOnSwipeRight,
                            )
                    }
                }.swipeItemGestures(
                    enabled = swipeEnabled,
                    isRtl = isRtl,
                    trailingShortPx = trailingShortPx,
                    trailingLongPx = trailingLongPx,
                    resistanceStartPx = resistanceStartPx,
                    trailingMaxDragPx = trailingMaxDragPx,
                    maxLeadingPx = maxLeadingPx,
                    thresholdPx = thresholdPx,
                    verticalCancelPx = verticalCancelPx,
                    canEscalateToDrag = dragController != null,
                    swipeCoordinator = swipeCoordinator,
                    state = resolvedState,
                    coroutineScope = coroutineScope,
                    hapticStage = hapticStage,
                    hapticEnabled = hapticEnabled,
                    haptic = haptic,
                    onSwipeRight = resolvedOnSwipeRight,
                    onTrailingShortCommit = { effectiveTrailing.firstOrNull()?.second?.invoke() },
                    onTrailingLongCommit = {
                        (effectiveTrailing.getOrNull(1) ?: effectiveTrailing.firstOrNull())?.second?.invoke()
                    },
                ),
    ) {
        SwipeBackgroundLayer(
            logicalOffset = logicalOffset,
            revealWidthDp = with(density) { abs(logicalOffset).toDp() },
            leadingAction = resolvedLeadingAction,
            leadingBgColor = leadingBgColor,
            leadingContentColor = leadingContentColor,
            trailingAction = activeTrailingAction,
            trailingBgColor = trailingBgColor,
            trailingContentColor = trailingContentColor,
        )

        CompositionLocalProvider(LocalSwipeDragCoordinator provides swipeCoordinator) {
            SwipeForegroundContent(
                physicalOffsetPx = physicalOffsetPx,
                isOpen = resolvedState.isOpen,
                onClose = { resolvedState.close() },
                content = content,
            )
        }
    }
}

@Composable
private fun resolveConfiguredTrailingActions(
    defaultTrailing: List<Pair<SwipeAction, () -> Unit>>,
    leftPrimaryActionId: String?,
    leftSecondaryActionId: String?,
    track: Track?,
    isLiked: Boolean,
    isManuallyQueued: Boolean,
    trackActionExecutor: (String, Track) -> Boolean,
    onRemoveFromQueue: (Track) -> Unit,
): List<Pair<SwipeAction, () -> Unit>> {
    val hasAnyLeft = leftPrimaryActionId != null || leftSecondaryActionId != null
    return when {
        track == null || defaultTrailing.isEmpty() -> defaultTrailing.take(MAX_TRAILING_ACTIONS)
        !hasAnyLeft -> emptyList()
        isManuallyQueued -> {
            val nonQueueActionId =
                listOfNotNull(leftPrimaryActionId, leftSecondaryActionId).firstOrNull { id ->
                    id != ActionIds.QUEUE_ADD_TO_QUEUE && id != ActionIds.QUEUE_PLAY_NEXT
                }
            val fallback = defaultTrailing.firstOrNull()?.first ?: MeloSwipeActions.queue()
            // Short swipe removes from manual queue; optional long swipe runs a non-queue configured action.
            buildList {
                add(MeloSwipeActions.remove() to { onRemoveFromQueue(track) })
                if (nonQueueActionId != null) {
                    val action = MeloSwipeActions.forActionId(nonQueueActionId, fallback, isLiked = isLiked)
                    val callback: () -> Unit = { trackActionExecutor(nonQueueActionId, track) }
                    add(action to callback)
                }
            }.take(MAX_TRAILING_ACTIONS)
        }
        else -> {
            val fallbackPrimary = defaultTrailing.firstOrNull()?.first ?: MeloSwipeActions.playNext()
            val fallbackSecondary = defaultTrailing.getOrNull(1)?.first ?: MeloSwipeActions.queue()
            // Primary triggers on short left swipe; Secondary triggers on long left swipe.
            buildList {
                if (leftPrimaryActionId != null) {
                    val action = MeloSwipeActions.forActionId(leftPrimaryActionId, fallbackPrimary, isLiked = isLiked)
                    val callback: () -> Unit = { trackActionExecutor(leftPrimaryActionId, track) }
                    add(action to callback)
                }
                if (leftSecondaryActionId != null && leftSecondaryActionId != leftPrimaryActionId) {
                    val action =
                        MeloSwipeActions.forActionId(leftSecondaryActionId, fallbackSecondary, isLiked = isLiked)
                    val callback: () -> Unit = { trackActionExecutor(leftSecondaryActionId, track) }
                    add(action to callback)
                }
            }.take(MAX_TRAILING_ACTIONS)
        }
    }
}

@Composable
private fun SwipeForegroundContent(
    physicalOffsetPx: Float,
    isOpen: Boolean,
    onClose: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .offset { IntOffset(physicalOffsetPx.roundToInt(), 0) }
                .fillMaxWidth(),
    ) {
        content()
        if (isOpen) {
            Box(
                modifier =
                    Modifier
                        .matchParentSize()
                        .clickable(
                            interactionSource = null,
                            indication = null,
                            onClick = onClose,
                        ),
            )
        }
    }
}

@Composable
private fun BoxScope.SwipeBackgroundLayer(
    logicalOffset: Float,
    revealWidthDp: Dp,
    leadingAction: SwipeAction,
    leadingBgColor: Color,
    leadingContentColor: Color,
    trailingAction: SwipeAction?,
    trailingBgColor: Color,
    trailingContentColor: Color,
) {
    if (logicalOffset > 0f) {
        SwipeActionBackground(
            alignment = Alignment.CenterStart,
            revealWidthDp = revealWidthDp,
            action = leadingAction,
            bgColor = leadingBgColor,
            contentColor = leadingContentColor,
        )
    } else if (logicalOffset < 0f && trailingAction != null) {
        SwipeActionBackground(
            alignment = Alignment.CenterEnd,
            revealWidthDp = revealWidthDp,
            action = trailingAction,
            bgColor = trailingBgColor,
            contentColor = trailingContentColor,
        )
    }
}

private fun buildSwipeCustomActions(
    leadingAction: SwipeAction?,
    trailingActions: List<Pair<SwipeAction, () -> Unit>>,
    state: SwipeRevealState,
    onSwipeRight: () -> Unit,
): List<CustomAccessibilityAction> =
    buildList {
        if (leadingAction != null) {
            add(
                CustomAccessibilityAction(leadingAction.label) {
                    onSwipeRight()
                    true
                },
            )
        }
        trailingActions.forEach { (action, callback) ->
            add(
                CustomAccessibilityAction(action.label) {
                    state.close()
                    callback()
                    true
                },
            )
        }
    }

@Suppress("LongParameterList")
private fun Modifier.swipeItemGestures(
    enabled: Boolean,
    isRtl: Boolean,
    trailingShortPx: Float,
    trailingLongPx: Float,
    resistanceStartPx: Float,
    trailingMaxDragPx: Float,
    maxLeadingPx: Float,
    thresholdPx: Float,
    verticalCancelPx: Float,
    canEscalateToDrag: Boolean,
    swipeCoordinator: SwipeDragCoordinator,
    state: SwipeRevealState,
    coroutineScope: CoroutineScope,
    hapticStage: MutableIntState,
    hapticEnabled: Boolean,
    haptic: HapticFeedback,
    onSwipeRight: () -> Unit,
    onTrailingShortCommit: () -> Unit,
    onTrailingLongCommit: () -> Unit,
): Modifier =
    pointerInput(
        enabled,
        isRtl,
        trailingShortPx,
        trailingLongPx,
        resistanceStartPx,
        trailingMaxDragPx,
        maxLeadingPx,
        thresholdPx,
        verticalCancelPx,
        canEscalateToDrag,
        swipeCoordinator,
        hapticEnabled,
    ) {
        if (!enabled) return@pointerInput
        var activeAnimJob: Job? = null
        awaitEachGesture {
            swipeCoordinator.reset()
            val down = awaitFirstDown(requireUnconsumed = false)
            var initialSlopDelta = 0f
            val dragStart =
                awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                    change.consume()
                    initialSlopDelta = over
                } ?: return@awaitEachGesture

            val bounds =
                SwipeMotionBounds(
                    dragStartY = dragStart.position.y,
                    rowSize = size,
                    verticalCancelThresholdPx = verticalCancelPx,
                    isRtl = isRtl,
                )
            var currentOffset = state.offsetX.value
            var gestureSettled = false
            state.group?.registerOpen(state)
            activeAnimJob?.cancel()

            fun applyDelta(rawDeltaX: Float) {
                currentOffset =
                    computeNextSwipeOffset(
                        current = currentOffset,
                        rawDeltaX = rawDeltaX,
                        isRtl = isRtl,
                        resistanceStartPx = resistanceStartPx,
                        trailingLongPx = trailingLongPx,
                        trailingMaxDragPx = trailingMaxDragPx,
                        maxLeadingPx = maxLeadingPx,
                        midDragResistance = TRAILING_MID_DRAG_RESISTANCE,
                    )
                val snapped = currentOffset
                activeAnimJob?.cancel()
                activeAnimJob = coroutineScope.launch { state.offsetX.snapTo(snapped) }
                updateSwipeHapticStage(
                    snappedOffset = snapped,
                    maxLeadingPx = maxLeadingPx,
                    thresholdPx = thresholdPx,
                    trailingShortPx = trailingShortPx,
                    trailingLongPx = trailingLongPx,
                    hapticStage = hapticStage,
                    hapticEnabled = hapticEnabled,
                    haptic = haptic,
                )
            }

            try {
                if (initialSlopDelta != 0f) {
                    applyDelta(initialSlopDelta)
                }
                val cancelled =
                    trackSwipeDragLoop(
                        initialPointerId = dragStart.id,
                        bounds = bounds,
                        canEscalateMouseDrag = down.type == PointerType.Mouse && canEscalateToDrag,
                        swipeCoordinator = swipeCoordinator,
                        currentOffsetProvider = { currentOffset },
                        onApplyDelta = ::applyDelta,
                    )
                gestureSettled = true
                hapticStage.intValue = 0
                activeAnimJob?.cancel()
                val finalOffset = currentOffset
                activeAnimJob =
                    coroutineScope.launch {
                        if (cancelled) {
                            resetSwipeToIdle(state)
                        } else {
                            settleSwipeOffset(
                                state = state,
                                settledOffset = finalOffset,
                                maxLeadingPx = maxLeadingPx,
                                thresholdPx = thresholdPx,
                                trailingShortPx = trailingShortPx,
                                trailingLongPx = trailingLongPx,
                                onSwipeRight = onSwipeRight,
                                onTrailingShortCommit = onTrailingShortCommit,
                                onTrailingLongCommit = onTrailingLongCommit,
                            )
                        }
                    }
            } finally {
                if (!gestureSettled) {
                    hapticStage.intValue = 0
                    activeAnimJob?.cancel()
                    activeAnimJob = coroutineScope.launch { resetSwipeToIdle(state) }
                }
            }
        }
    }

@Suppress("LongParameterList")
private suspend fun AwaitPointerEventScope.trackSwipeDragLoop(
    initialPointerId: PointerId,
    bounds: SwipeMotionBounds,
    canEscalateMouseDrag: Boolean,
    swipeCoordinator: SwipeDragCoordinator,
    currentOffsetProvider: () -> Float,
    onApplyDelta: (Float) -> Unit,
): Boolean {
    var pointerId = initialPointerId
    var cancelled = false
    var tracking = true
    while (tracking) {
        val event = awaitPointerEvent()
        val change = event.changes.firstOrNull { it.id == pointerId }
        if (change == null || change.isConsumed) {
            cancelled = true
            tracking = false
        } else if (!change.pressed) {
            change.consume()
            tracking = false
        } else {
            val outcome =
                resolveSwipeMotionOutcome(
                    position = change.position,
                    bounds = bounds,
                    logicalOffset = currentOffsetProvider(),
                    canEscalateMouseDrag = canEscalateMouseDrag,
                )
            when (outcome) {
                SwipeMotionOutcome.CONTINUE -> {
                    val deltaX = change.positionChange().x
                    if (deltaX != 0f) {
                        onApplyDelta(deltaX)
                    }
                    change.consume()
                }
                SwipeMotionOutcome.CANCEL -> {
                    cancelled = true
                    tracking = false
                }
                SwipeMotionOutcome.ESCALATE_TO_DRAG -> {
                    cancelled = true
                    swipeCoordinator.requestEscalation()
                    tracking = false
                }
            }
            pointerId = change.id
        }
    }
    return cancelled
}

@Suppress("LongParameterList")
private fun updateSwipeHapticStage(
    snappedOffset: Float,
    maxLeadingPx: Float,
    thresholdPx: Float,
    trailingShortPx: Float,
    trailingLongPx: Float,
    hapticStage: MutableIntState,
    hapticEnabled: Boolean,
    haptic: HapticFeedback,
) {
    val nextStage =
        when {
            maxLeadingPx > 0f && snappedOffset >= thresholdPx -> 1
            trailingLongPx > 0f && -snappedOffset >= trailingLongPx -> -2
            trailingShortPx > 0f && -snappedOffset >= trailingShortPx -> -1
            else -> 0
        }
    if (nextStage != hapticStage.intValue) {
        if (hapticEnabled && nextStage != 0) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        hapticStage.intValue = nextStage
    }
}

@Suppress("LongParameterList")
private suspend fun settleSwipeOffset(
    state: SwipeRevealState,
    settledOffset: Float,
    maxLeadingPx: Float,
    thresholdPx: Float,
    trailingShortPx: Float,
    trailingLongPx: Float,
    onSwipeRight: () -> Unit,
    onTrailingShortCommit: () -> Unit,
    onTrailingLongCommit: () -> Unit,
) {
    when {
        maxLeadingPx > 0f && settledOffset >= thresholdPx -> onSwipeRight()
        trailingLongPx > 0f && -settledOffset >= trailingLongPx -> onTrailingLongCommit()
        trailingShortPx > 0f && -settledOffset >= trailingShortPx -> onTrailingShortCommit()
    }
    resetSwipeToIdle(state)
}

private suspend fun resetSwipeToIdle(state: SwipeRevealState) {
    state.isOpen = false
    state.group?.clearIfCurrent(state)
    state.offsetX.animateTo(
        targetValue = 0f,
        animationSpec =
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium,
            ),
    )
}

@Composable
private fun BoxScope.SwipeActionBackground(
    alignment: Alignment,
    revealWidthDp: Dp,
    action: SwipeAction,
    bgColor: Color,
    contentColor: Color,
) {
    Box(
        modifier = Modifier.matchParentSize(),
        contentAlignment = alignment,
    ) {
        Box(
            modifier =
                Modifier
                    .width(revealWidthDp)
                    .fillMaxHeight()
                    .background(bgColor)
                    .clipToBounds(),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = action,
                transitionSpec = {
                    (fadeIn(tween(120)) + scaleIn(initialScale = 0.88f, animationSpec = tween(120))) togetherWith
                        fadeOut(tween(90))
                },
                label = "swipeActionContent",
            ) { currentAction ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 8.dp),
                ) {
                    Icon(
                        imageVector = currentAction.icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp),
                    )
                    if (revealWidthDp >= 44.dp) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = currentAction.label,
                            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 12.sp),
                            color = contentColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}
