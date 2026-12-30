@file:Suppress(
    "LongParameterList",
    "TooManyFunctions",
)

package com.github.adriianh.melo.ui.palette

import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import com.github.adriianh.core.domain.model.shortcuts.KeyBinding
import com.github.adriianh.core.domain.shortcuts.ActionIds
import com.github.adriianh.core.domain.shortcuts.ActionRegistry
import com.github.adriianh.melo.ui.palette.providers.ACTION_ID_ADD_TO_QUEUE
import com.github.adriianh.melo.ui.palette.providers.ACTION_ID_PLAY_NEXT
import com.github.adriianh.melo.util.isCommandPaletteToggleKey
import com.github.adriianh.melo.util.isMacOsPlatform

internal fun handlePaletteKeyEvent(
    event: KeyEvent,
    state: CommandPaletteUiState,
    itemCount: Int,
    selectedIndex: Int,
    callbacks: PaletteKeyCallbacks,
    paletteToggleBindings: List<KeyBinding> = ActionRegistry.defaultBindingsFor(ActionIds.NAV_COMMAND_PALETTE),
): Boolean =
    when {
        isCommandPaletteToggleKey(event, bindings = paletteToggleBindings) -> {
            callbacks.onDismiss()
            true
        }
        event.type != KeyEventType.KeyDown -> false
        state.actionsTarget != null -> handleActionsViewKey(event, state, callbacks)
        else -> handleResultsListKey(event, state, itemCount, selectedIndex, callbacks)
    }

private fun handleActionsViewKey(
    event: KeyEvent,
    state: CommandPaletteUiState,
    callbacks: PaletteKeyCallbacks,
): Boolean {
    val count = state.actionsTarget?.actions?.size ?: 0
    val hasPrimaryMod = if (isMacOsPlatform()) event.isMetaPressed else event.isCtrlPressed
    return when (event.key) {
        Key.Escape, Key.DirectionLeft, Key.Tab -> {
            callbacks.onCloseActions()
            true
        }
        Key.DirectionDown -> {
            moveIfNonEmpty(count, state.selectedActionIndex, delta = 1, callbacks.onMoveActionSelection)
            true
        }
        Key.DirectionUp -> {
            moveIfNonEmpty(count, state.selectedActionIndex, delta = -1, callbacks.onMoveActionSelection)
            true
        }
        Key.Enter, Key.NumPadEnter -> {
            when {
                event.isShiftPressed -> callbacks.onExecuteShortcutAction(ACTION_ID_PLAY_NEXT)
                hasPrimaryMod -> callbacks.onExecuteShortcutAction(ACTION_ID_ADD_TO_QUEUE)
                count > 0 -> callbacks.onExecuteSelectedAction()
            }
            true
        }
        else -> false
    }
}

private fun handleResultsListKey(
    event: KeyEvent,
    state: CommandPaletteUiState,
    itemCount: Int,
    selectedIndex: Int,
    callbacks: PaletteKeyCallbacks,
): Boolean =
    when {
        event.key == Key.Escape -> {
            callbacks.onDismiss()
            true
        }
        isClearRecentsKey(event, state, callbacks) -> {
            callbacks.onSectionAction?.invoke()
            true
        }
        isClearPrefixKey(event, state) -> {
            callbacks.onClearPrefix()
            true
        }
        isOpenActionsKey(event, state) -> {
            callbacks.onOpenActions()
            true
        }
        event.key == Key.DirectionDown -> {
            moveIfNonEmpty(itemCount, selectedIndex, delta = 1, callbacks.onMoveSelection)
            true
        }
        event.key == Key.DirectionUp -> {
            moveIfNonEmpty(itemCount, selectedIndex, delta = -1, callbacks.onMoveSelection)
            true
        }
        event.key == Key.Enter || event.key == Key.NumPadEnter -> {
            handleEnterOnResult(event, itemCount, selectedIndex, callbacks)
            true
        }
        else -> false
    }

private fun isClearRecentsKey(
    event: KeyEvent,
    state: CommandPaletteUiState,
    callbacks: PaletteKeyCallbacks,
): Boolean {
    val hasPrimaryMod = if (isMacOsPlatform()) event.isMetaPressed else event.isCtrlPressed
    val isShortcut = (event.key == Key.Backspace && hasPrimaryMod) || event.key == Key.Delete
    return state.query.isEmpty() && callbacks.onSectionAction != null && isShortcut
}

private fun isClearPrefixKey(
    event: KeyEvent,
    state: CommandPaletteUiState,
): Boolean {
    val hasPrimaryMod = if (isMacOsPlatform()) event.isMetaPressed else event.isCtrlPressed
    return event.key == Key.Backspace && !hasPrimaryMod && state.query.isEmpty() && state.activePrefix != null
}

private fun isOpenActionsKey(
    event: KeyEvent,
    state: CommandPaletteUiState,
): Boolean = event.key == Key.Tab || (event.key == Key.DirectionRight && state.query.isEmpty())

internal fun Modifier.onRealPointerMove(onMoved: () -> Unit): Modifier =
    pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.type == PointerEventType.Move &&
                    event.changes.any { it.position != it.previousPosition }
                ) {
                    onMoved()
                }
            }
        }
    }

internal fun rememberPaletteKeyCallbacks(
    state: CommandPaletteUiState,
    selectedResult: PaletteResult?,
    firstSectionAction: (() -> Unit)?,
    focusRequester: FocusRequester,
    onSuppressHover: () -> Unit,
    onSelectIndex: (index: Int, fromKeyboard: Boolean) -> Unit,
    onExecuteSelected: () -> Unit,
    onExecuteAction: (ResultAction) -> Unit,
    onOpenActions: (PaletteResult) -> Unit,
    onCloseActions: () -> Unit,
    onSelectActionIndex: (Int) -> Unit,
    onClearPrefix: () -> Unit,
    onDismiss: () -> Unit,
): PaletteKeyCallbacks =
    PaletteKeyCallbacks(
        onMoveSelection = { next ->
            onSuppressHover()
            onSelectIndex(next, true)
        },
        onExecuteSelected = onExecuteSelected,
        onExecuteShortcutAction = { actionId ->
            val target = state.actionsTarget ?: selectedResult
            target?.actions?.firstOrNull { it.id == actionId && it.enabled }?.let(onExecuteAction)
        },
        onOpenActions = {
            selectedResult?.takeIf { it.actions.isNotEmpty() }?.let(onOpenActions)
        },
        onCloseActions = onCloseActions,
        onMoveActionSelection = { next ->
            onSuppressHover()
            onSelectActionIndex(next)
        },
        onExecuteSelectedAction = {
            val actions = state.actionsTarget?.actions.orEmpty()
            val safeIdx = state.selectedActionIndex.coerceIn(0, (actions.size - 1).coerceAtLeast(0))
            val action = actions.getOrNull(safeIdx)
            if (action != null && action.enabled) {
                onExecuteAction(action)
            }
        },
        onClearPrefix = {
            onClearPrefix()
            focusRequester.requestFocus()
        },
        onSectionAction =
            firstSectionAction?.let { action ->
                {
                    action()
                    focusRequester.requestFocus()
                }
            },
        onDismiss = onDismiss,
    )

private fun moveIfNonEmpty(
    itemCount: Int,
    selectedIndex: Int,
    delta: Int,
    onMove: (Int) -> Unit,
) {
    if (itemCount > 0) {
        onMove(wrapSelectionIndex(selectedIndex, delta, itemCount))
    }
}

private fun handleEnterOnResult(
    event: KeyEvent,
    itemCount: Int,
    selectedIndex: Int,
    callbacks: PaletteKeyCallbacks,
) {
    if (itemCount <= 0 || selectedIndex < 0) return
    val hasPrimaryMod = if (isMacOsPlatform()) event.isMetaPressed else event.isCtrlPressed
    when {
        event.isShiftPressed -> callbacks.onExecuteShortcutAction(ACTION_ID_PLAY_NEXT)
        hasPrimaryMod -> callbacks.onExecuteShortcutAction(ACTION_ID_ADD_TO_QUEUE)
        else -> callbacks.onExecuteSelected()
    }
}

private fun wrapSelectionIndex(
    current: Int,
    delta: Int,
    count: Int,
): Int =
    when {
        current < 0 -> if (delta > 0) 0 else count - 1
        else -> (current + delta + count) % count
    }

internal fun mapFlatIndexToLazyIndex(
    sections: List<PaletteDisplaySection>,
    targetFlatIndex: Int,
): Int {
    var lazyIndex = 0
    var flatIndex = 0
    sections.forEach { section ->
        if (section.items.isEmpty()) return@forEach
        val headerLazyIndex = lazyIndex
        lazyIndex++
        if (targetFlatIndex < flatIndex + section.items.size) {
            val offsetInSection = targetFlatIndex - flatIndex
            return if (offsetInSection == 0) headerLazyIndex else lazyIndex + offsetInSection
        }
        lazyIndex += section.items.size
        flatIndex += section.items.size
    }
    return -1
}
