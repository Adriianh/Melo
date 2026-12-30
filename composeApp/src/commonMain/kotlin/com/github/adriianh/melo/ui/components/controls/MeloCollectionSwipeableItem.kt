@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.components.controls

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureResolver
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureSlot
import com.github.adriianh.melo.shortcuts.LocalCollectionActionExecutor
import com.github.adriianh.melo.shortcuts.LocalMobileGestureOverrides
import com.github.adriianh.melo.shortcuts.SwipeCollectionTarget

/**
 * Swipe wrapper for playlist and album rows rendered in list format (`LibraryViewMode.COMPACT_LIST`).
 * Uses dedicated `COLLECTION_ROW_SWIPE_*` slots so collection actions are configured independently
 * from individual track rows.
 */
@Composable
fun MeloCollectionSwipeableItem(
    target: SwipeCollectionTarget,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    cornerRadius: Int = 12,
    content: @Composable () -> Unit,
) {
    val gestureOverrides = LocalMobileGestureOverrides.current
    val collectionExecutor = LocalCollectionActionExecutor.current

    val rightActionId =
        MobileGestureResolver.resolveActionId(MobileGestureSlot.COLLECTION_ROW_SWIPE_RIGHT, gestureOverrides)
    val leftPrimaryActionId =
        MobileGestureResolver.resolveActionId(MobileGestureSlot.COLLECTION_ROW_SWIPE_LEFT_PRIMARY, gestureOverrides)
    val leftSecondaryActionId =
        MobileGestureResolver.resolveActionId(MobileGestureSlot.COLLECTION_ROW_SWIPE_LEFT_SECONDARY, gestureOverrides)

    val leadingAction =
        if (rightActionId != null) {
            MeloSwipeActions.forActionId(rightActionId, MeloSwipeActions.shuffle())
        } else {
            MeloSwipeActions.shuffle()
        }

    // Primary triggers on short left swipe; Secondary triggers on long left swipe.
    val trailingActions =
        buildList<Pair<SwipeAction, () -> Unit>> {
            if (leftPrimaryActionId != null) {
                val action = MeloSwipeActions.forActionId(leftPrimaryActionId, MeloSwipeActions.playNext())
                val callback: () -> Unit = { collectionExecutor(leftPrimaryActionId, target) }
                add(action to callback)
            }
            if (leftSecondaryActionId != null && leftSecondaryActionId != leftPrimaryActionId) {
                val action = MeloSwipeActions.forActionId(leftSecondaryActionId, MeloSwipeActions.queue())
                val callback: () -> Unit = { collectionExecutor(leftSecondaryActionId, target) }
                add(action to callback)
            }
        }

    MeloSwipeableItem(
        onSwipeRight = { if (rightActionId != null) collectionExecutor(rightActionId, target) },
        trailingActions = trailingActions,
        leadingAction = leadingAction,
        enabled = enabled,
        leadingEnabled = rightActionId != null,
        cornerRadius = cornerRadius,
        track = null,
        modifier = modifier,
        content = content,
    )
}
