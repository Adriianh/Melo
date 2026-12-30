package com.github.adriianh.melo.shortcuts

import androidx.compose.foundation.focusGroup
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager

/**
 * Tracks whether the user is actively navigating controls via keyboard (`Tab` / arrows / `hjkl`).
 *
 * - Entering: pressing `Tab` or `Shift+Tab` activates keyboard navigation mode so focus rings
 *   become prominently visible across the app and arrow keys + Vim `hjkl` move focus spatially.
 * - Exiting: pressing `Esc` (outside modals/overlays) clears focus and exits navigation mode,
 *   returning `j`/`k`/`l`/`Space` to playback shortcuts. Pointer clicks also exit navigation mode.
 */
@Stable
class KeyboardNavigationController {
    var isActive by mutableStateOf(false)
        private set

    fun activate() {
        isActive = true
    }

    fun deactivate() {
        isActive = false
    }

    fun handleKeyEvent(
        event: KeyEvent,
        focusManager: FocusManager,
        isTextInputFocused: Boolean,
        isCaptureModeActive: Boolean,
        hasModalOrOverlay: Boolean,
        allowDirectionalNavigation: Boolean = true,
    ): Boolean {
        if (isCaptureModeActive || event.type != KeyEventType.KeyDown) return false
        return handleKeyDown(
            key = event.key,
            isShiftPressed = event.isShiftPressed,
            hasPrimaryOrAltModifier = event.isCtrlPressed || event.isAltPressed || event.isMetaPressed,
            focusManager = focusManager,
            isTextInputFocused = isTextInputFocused,
            hasModalOrOverlay = hasModalOrOverlay,
            allowDirectionalNavigation = allowDirectionalNavigation,
        )
    }

    internal fun handleKeyDown(
        key: Key,
        isShiftPressed: Boolean,
        hasPrimaryOrAltModifier: Boolean,
        focusManager: FocusManager,
        isTextInputFocused: Boolean,
        hasModalOrOverlay: Boolean,
        allowDirectionalNavigation: Boolean = true,
    ): Boolean =
        when {
            key == Key.Tab && !hasPrimaryOrAltModifier ->
                handleTab(isShiftPressed, focusManager, isTextInputFocused)

            !isActive || isTextInputFocused -> false

            key == Key.Escape -> handleEscape(focusManager, hasModalOrOverlay)

            !allowDirectionalNavigation -> false

            else -> handleDirectionalKey(key, isShiftPressed, hasPrimaryOrAltModifier, focusManager)
        }

    private fun handleTab(
        isShiftPressed: Boolean,
        focusManager: FocusManager,
        isTextInputFocused: Boolean,
    ): Boolean {
        isActive = true
        return if (isTextInputFocused) {
            val direction = if (isShiftPressed) FocusDirection.Previous else FocusDirection.Next
            focusManager.moveFocus(direction)
            true
        } else {
            false
        }
    }

    private fun handleEscape(
        focusManager: FocusManager,
        hasModalOrOverlay: Boolean,
    ): Boolean {
        isActive = false
        return if (hasModalOrOverlay) {
            false
        } else {
            focusManager.clearFocus(force = true)
            true
        }
    }

    private fun handleDirectionalKey(
        key: Key,
        isShiftPressed: Boolean,
        hasPrimaryOrAltModifier: Boolean,
        focusManager: FocusManager,
    ): Boolean {
        val unmodified = !hasPrimaryOrAltModifier && !isShiftPressed
        val vimDirection = if (unmodified) VIM_DIRECTIONS[key] else null
        val directionPair = ARROW_DIRECTIONS[key] ?: vimDirection ?: return false

        if (!focusManager.moveFocus(directionPair.first)) {
            focusManager.moveFocus(directionPair.second)
        }
        return true
    }

    private companion object {
        val ARROW_DIRECTIONS: Map<Key, Pair<FocusDirection, FocusDirection>> =
            mapOf(
                Key.DirectionLeft to (FocusDirection.Left to FocusDirection.Previous),
                Key.DirectionRight to (FocusDirection.Right to FocusDirection.Next),
                Key.DirectionUp to (FocusDirection.Up to FocusDirection.Previous),
                Key.DirectionDown to (FocusDirection.Down to FocusDirection.Next),
            )

        val VIM_DIRECTIONS: Map<Key, Pair<FocusDirection, FocusDirection>> =
            mapOf(
                Key.H to (FocusDirection.Left to FocusDirection.Previous),
                Key.L to (FocusDirection.Right to FocusDirection.Next),
                Key.K to (FocusDirection.Up to FocusDirection.Previous),
                Key.J to (FocusDirection.Down to FocusDirection.Next),
            )
    }
}

val LocalKeyboardNavigationController = compositionLocalOf { KeyboardNavigationController() }

/**
 * Attaches full `Tab` / `Shift+Tab` / arrow / `hjkl` keyboard navigation scoped to a modal or
 * dialog surface using that dialog's own [LocalFocusManager]. Clicking inside the modal exits
 * keyboard navigation mode so focus rings stay clean for pointer users.
 */
fun Modifier.meloModalKeyboardNavigation(allowDirectionalNavigation: Boolean = true): Modifier =
    composed {
        val controller = LocalKeyboardNavigationController.current
        val focusManager = LocalFocusManager.current
        val textInputTracker = LocalTextInputFocusTracker.current
        val captureTracker = LocalCaptureModeTracker.current

        this
            .focusGroup()
            .pointerInput(controller) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val isPress = event.type == PointerEventType.Press
                        if (isPress && controller.isActive) {
                            controller.deactivate()
                        }
                    }
                }
            }.onPreviewKeyEvent { event ->
                controller.handleKeyEvent(
                    event = event,
                    focusManager = focusManager,
                    isTextInputFocused = textInputTracker.isFocused,
                    isCaptureModeActive = captureTracker.isCapturing,
                    hasModalOrOverlay = true,
                    allowDirectionalNavigation = allowDirectionalNavigation,
                )
            }
    }
