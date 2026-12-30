@file:Suppress("LongMethod", "LongParameterList", "TooManyFunctions")

package com.github.adriianh.melo.shortcuts

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureResolver
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureSlot
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

private val HORIZONTAL_SWIPE_THRESHOLD = 56.dp
private val VERTICAL_SWIPE_THRESHOLD = 48.dp
private val EDGE_BACK_EXCLUSION_ZONE = 24.dp
private const val DOUBLE_TAP_ZONE_FRACTION = 0.33f

/**
 * Attaches customizable swipe (left/right/up/down) and long-press gestures to the compact mini
 * player bar, respecting Android's 24.dp edge-back exclusion zone and TalkBack custom actions.
 */
fun Modifier.meloMiniPlayerGestures(
    enabled: Boolean,
    onAction: (actionId: String) -> Unit,
): Modifier =
    composed {
        val overrides = LocalMobileGestureOverrides.current
        if (!enabled || overrides?.enabled == false) return@composed this

        val density = LocalDensity.current
        val haptic = LocalHapticFeedback.current
        val hThresholdPx = with(density) { HORIZONTAL_SWIPE_THRESHOLD.toPx() }
        val vThresholdPx = with(density) { VERTICAL_SWIPE_THRESHOLD.toPx() }
        val edgeExclusionPx = with(density) { EDGE_BACK_EXCLUSION_ZONE.toPx() }
        val hapticEnabled = overrides?.hapticFeedback != false

        val leftAction = MobileGestureResolver.resolveActionId(MobileGestureSlot.MINI_PLAYER_SWIPE_LEFT, overrides)
        val rightAction = MobileGestureResolver.resolveActionId(MobileGestureSlot.MINI_PLAYER_SWIPE_RIGHT, overrides)
        val upAction = MobileGestureResolver.resolveActionId(MobileGestureSlot.MINI_PLAYER_SWIPE_UP, overrides)
        val downAction = MobileGestureResolver.resolveActionId(MobileGestureSlot.MINI_PLAYER_SWIPE_DOWN, overrides)
        val longPressAction =
            MobileGestureResolver.resolveActionId(MobileGestureSlot.MINI_PLAYER_LONG_PRESS, overrides)
        val uniqueIds = listOfNotNull(leftAction, rightAction, upAction, downAction, longPressAction).distinct()
        val a11yActions = buildGestureA11yActions(uniqueIds, onAction)

        this
            .withGestureA11y(a11yActions)
            .horizontalSwipeAction(
                leftAction = leftAction,
                rightAction = rightAction,
                thresholdPx = hThresholdPx,
                edgeExclusionPx = edgeExclusionPx,
                hapticEnabled = hapticEnabled,
                haptic = haptic,
                onAction = onAction,
            ).verticalSwipeAction(
                upAction = upAction,
                downAction = downAction,
                thresholdPx = vThresholdPx,
                hapticEnabled = hapticEnabled,
                haptic = haptic,
                onAction = onAction,
            ).longPressOnlyAction(
                longPressAction = longPressAction,
                hapticEnabled = hapticEnabled,
                haptic = haptic,
                onAction = onAction,
            )
    }

/**
 * Attaches customizable swipe (left/right/up/down), double-tap (left/center/right), and
 * long-press gestures to the Now Playing artwork area on touch devices.
 */
fun Modifier.meloArtworkGestures(
    enabled: Boolean,
    onAction: (actionId: String) -> Unit,
): Modifier =
    composed {
        val overrides = LocalMobileGestureOverrides.current
        if (!enabled || overrides?.enabled == false) return@composed this

        val density = LocalDensity.current
        val haptic = LocalHapticFeedback.current
        val hThresholdPx = with(density) { HORIZONTAL_SWIPE_THRESHOLD.toPx() }
        val vThresholdPx = with(density) { VERTICAL_SWIPE_THRESHOLD.toPx() }
        val edgeExclusionPx = with(density) { EDGE_BACK_EXCLUSION_ZONE.toPx() }
        val hapticEnabled = overrides?.hapticFeedback != false

        val swipeLeft =
            MobileGestureResolver.resolveActionId(MobileGestureSlot.NOW_PLAYING_ARTWORK_SWIPE_LEFT, overrides)
        val swipeRight =
            MobileGestureResolver.resolveActionId(MobileGestureSlot.NOW_PLAYING_ARTWORK_SWIPE_RIGHT, overrides)
        val swipeUp =
            MobileGestureResolver.resolveActionId(MobileGestureSlot.NOW_PLAYING_ARTWORK_SWIPE_UP, overrides)
        val swipeDown =
            MobileGestureResolver.resolveActionId(MobileGestureSlot.NOW_PLAYING_ARTWORK_SWIPE_DOWN, overrides)
        val doubleTapCenter =
            MobileGestureResolver.resolveActionId(MobileGestureSlot.NOW_PLAYING_ARTWORK_DOUBLE_TAP, overrides)
        val doubleTapLeft =
            MobileGestureResolver.resolveActionId(MobileGestureSlot.NOW_PLAYING_ARTWORK_DOUBLE_TAP_LEFT, overrides)
        val doubleTapRight =
            MobileGestureResolver.resolveActionId(MobileGestureSlot.NOW_PLAYING_ARTWORK_DOUBLE_TAP_RIGHT, overrides)
        val longPress =
            MobileGestureResolver.resolveActionId(MobileGestureSlot.NOW_PLAYING_ARTWORK_LONG_PRESS, overrides)

        val uniqueIds =
            listOfNotNull(
                swipeLeft,
                swipeRight,
                swipeUp,
                swipeDown,
                doubleTapCenter,
                doubleTapLeft,
                doubleTapRight,
                longPress,
            ).distinct()
        val a11yActions = buildGestureA11yActions(uniqueIds, onAction)

        this
            .withGestureA11y(a11yActions)
            .horizontalSwipeAction(
                leftAction = swipeLeft,
                rightAction = swipeRight,
                thresholdPx = hThresholdPx,
                edgeExclusionPx = edgeExclusionPx,
                hapticEnabled = hapticEnabled,
                haptic = haptic,
                onAction = onAction,
            ).verticalSwipeAction(
                upAction = swipeUp,
                downAction = swipeDown,
                thresholdPx = vThresholdPx,
                hapticEnabled = hapticEnabled,
                haptic = haptic,
                onAction = onAction,
            ).doubleTapAndLongPressAction(
                centerAction = doubleTapCenter,
                leftAction = doubleTapLeft,
                rightAction = doubleTapRight,
                longPressAction = longPress,
                hapticEnabled = hapticEnabled,
                haptic = haptic,
                onAction = onAction,
            )
    }

private fun Modifier.withGestureA11y(a11yActions: List<CustomAccessibilityAction>): Modifier =
    if (a11yActions.isEmpty()) this else semantics { customActions = a11yActions }

private fun Modifier.horizontalSwipeAction(
    leftAction: String?,
    rightAction: String?,
    thresholdPx: Float,
    edgeExclusionPx: Float,
    hapticEnabled: Boolean,
    haptic: HapticFeedback,
    onAction: (String) -> Unit,
): Modifier {
    if (leftAction == null && rightAction == null) return this
    return pointerInput(leftAction, rightAction, hapticEnabled) {
        var startX = 0f
        var totalDragX = 0f
        detectHorizontalDragGestures(
            onDragStart = { offset ->
                startX = offset.x
                totalDragX = 0f
            },
            onDragEnd = {
                val width = size.width.toFloat()
                val inEdgeZone = startX < edgeExclusionPx || startX > (width - edgeExclusionPx)
                if (!inEdgeZone && abs(totalDragX) >= thresholdPx) {
                    val chosen = if (totalDragX < 0f) leftAction else rightAction
                    triggerGestureAction(chosen, hapticEnabled, haptic, onAction)
                }
                totalDragX = 0f
            },
            onDragCancel = { totalDragX = 0f },
            onHorizontalDrag = { _, dragAmount -> totalDragX += dragAmount },
        )
    }
}

private fun Modifier.verticalSwipeAction(
    upAction: String?,
    downAction: String?,
    thresholdPx: Float,
    hapticEnabled: Boolean,
    haptic: HapticFeedback,
    onAction: (String) -> Unit,
): Modifier {
    if (upAction == null && downAction == null) return this
    return pointerInput(upAction, downAction, hapticEnabled) {
        var totalDragY = 0f
        detectVerticalDragGestures(
            onDragStart = { totalDragY = 0f },
            onDragEnd = {
                when {
                    totalDragY <= -thresholdPx -> triggerGestureAction(upAction, hapticEnabled, haptic, onAction)
                    totalDragY >= thresholdPx -> triggerGestureAction(downAction, hapticEnabled, haptic, onAction)
                }
                totalDragY = 0f
            },
            onDragCancel = { totalDragY = 0f },
            onVerticalDrag = { _, dragAmount -> totalDragY += dragAmount },
        )
    }
}

private fun Modifier.doubleTapAndLongPressAction(
    centerAction: String?,
    leftAction: String?,
    rightAction: String?,
    longPressAction: String?,
    hapticEnabled: Boolean,
    haptic: HapticFeedback,
    onAction: (String) -> Unit,
): Modifier {
    val hasAnyTap = centerAction != null || leftAction != null || rightAction != null
    if (!hasAnyTap && longPressAction == null) return this
    return pointerInput(centerAction, leftAction, rightAction, longPressAction, hapticEnabled) {
        detectTapGestures(
            onDoubleTap =
                if (hasAnyTap) {
                    { offset ->
                        val fraction = offset.x / size.width.toFloat().coerceAtLeast(1f)
                        val chosen =
                            when {
                                fraction < DOUBLE_TAP_ZONE_FRACTION -> leftAction ?: centerAction
                                fraction > 1f - DOUBLE_TAP_ZONE_FRACTION -> rightAction ?: centerAction
                                else -> centerAction
                            }
                        triggerGestureAction(chosen, hapticEnabled, haptic, onAction)
                    }
                } else {
                    null
                },
            onLongPress =
                if (longPressAction != null) {
                    {
                        if (hapticEnabled) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        onAction(longPressAction)
                    }
                } else {
                    null
                },
        )
    }
}

private fun Modifier.longPressOnlyAction(
    longPressAction: String?,
    hapticEnabled: Boolean,
    haptic: HapticFeedback,
    onAction: (String) -> Unit,
): Modifier {
    if (longPressAction == null) return this
    return pointerInput(longPressAction, hapticEnabled) {
        detectTapGestures(
            onLongPress = {
                if (hapticEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
                onAction(longPressAction)
            },
        )
    }
}

@Composable
private fun buildGestureA11yActions(
    actionIds: List<String>,
    onAction: (String) -> Unit,
): List<CustomAccessibilityAction> =
    actionIds.map { id ->
        val label = stringResource(ActionStrings.resourcesFor(id).title)
        CustomAccessibilityAction(label = label) {
            onAction(id)
            true
        }
    }

private fun triggerGestureAction(
    actionId: String?,
    hapticEnabled: Boolean,
    haptic: HapticFeedback,
    onAction: (String) -> Unit,
) {
    if (actionId == null) return
    if (hapticEnabled) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    onAction(actionId)
}
