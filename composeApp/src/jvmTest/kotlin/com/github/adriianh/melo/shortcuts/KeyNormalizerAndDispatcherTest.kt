package com.github.adriianh.melo.shortcuts

import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.shortcuts.KeyBinding
import com.github.adriianh.core.domain.model.shortcuts.KeybindOverrides
import com.github.adriianh.core.domain.model.shortcuts.LogicalKey
import com.github.adriianh.core.domain.model.shortcuts.NamedKey
import com.github.adriianh.core.domain.model.shortcuts.ShortcutContext
import com.github.adriianh.core.domain.shortcuts.ActionIds
import com.github.adriianh.core.domain.shortcuts.ActionRegistry
import com.github.adriianh.core.domain.shortcuts.KeymapResolver
import com.github.adriianh.melo.util.commandPaletteShortcutLabel
import com.github.adriianh.melo.util.isMacOsPlatform
import com.github.adriianh.melo.util.sidebarToggleShortcutLabel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class KeyNormalizerAndDispatcherTest {
    @Test
    fun normalizesSpanishAndLatAmLayoutsIncludingPlusSlashQuestionAndAltGr() {
        // Spanish / LatAm '?' produced via Shift + Apostrophe normalizes to Character("?") without shift.
        val questionEs =
            normalizeRawKey(
                key = Key.Apostrophe,
                utf16CodePoint = '?'.code,
                isCtrlPressed = false,
                isMetaPressed = false,
                isAltPressed = false,
                isShiftPressed = true,
                isMacOs = false,
            )
        assertEquals(KeyBinding.char("?"), questionEs)

        // US '?' produced via Shift + Slash normalizes identically.
        val questionUs =
            normalizeRawKey(
                key = Key.Slash,
                utf16CodePoint = '?'.code,
                isCtrlPressed = false,
                isMetaPressed = false,
                isAltPressed = false,
                isShiftPressed = true,
                isMacOs = false,
            )
        assertEquals(questionEs, questionUs)

        // Spanish '/' produced via Shift + 7 normalizes to Character("/") without shift.
        val slashEs =
            normalizeRawKey(
                key = Key.Seven,
                utf16CodePoint = '/'.code,
                isCtrlPressed = false,
                isMetaPressed = false,
                isAltPressed = false,
                isShiftPressed = true,
                isMacOs = false,
            )
        assertEquals(KeyBinding.char("/"), slashEs)

        // Dedicated '+' key or Shift+'=' both normalize to Character("+").
        val plusUs =
            normalizeRawKey(
                key = Key.Equals,
                utf16CodePoint = '+'.code,
                isCtrlPressed = false,
                isMetaPressed = false,
                isAltPressed = false,
                isShiftPressed = true,
                isMacOs = false,
            )
        assertEquals(KeyBinding.char("+"), plusUs)

        // AltGr on Windows/Linux (Ctrl+Alt + printable '@') strips ctrl & alt.
        val altGrAt =
            normalizeRawKey(
                key = Key.Two,
                utf16CodePoint = '@'.code,
                isCtrlPressed = true,
                isMetaPressed = false,
                isAltPressed = true,
                isShiftPressed = false,
                isMacOs = false,
            )
        assertEquals(KeyBinding(key = LogicalKey.Character("@")), altGrAt)

        // Modifier-only key returns null.
        assertNull(
            normalizeRawKey(
                key = Key.CtrlLeft,
                utf16CodePoint = 0,
                isCtrlPressed = true,
                isMetaPressed = false,
                isAltPressed = false,
                isShiftPressed = false,
                isMacOs = false,
            ),
        )
    }

    @Test
    fun modMapsToCtrlOnWinLinuxAndroidAndMetaOnMacOs() {
        val ctrlKWin =
            normalizeRawKey(
                key = Key.K,
                utf16CodePoint = 0x0B, // Ctrl+K control codepoint on JVM
                isCtrlPressed = true,
                isMetaPressed = false,
                isAltPressed = false,
                isShiftPressed = false,
                isMacOs = false,
            )
        val cmdKMac =
            normalizeRawKey(
                key = Key.K,
                utf16CodePoint = 'k'.code,
                isCtrlPressed = false,
                isMetaPressed = true,
                isAltPressed = false,
                isShiftPressed = false,
                isMacOs = true,
            )

        assertEquals(KeyBinding.char("k", mod = true), ctrlKWin)
        assertEquals(KeyBinding.char("k", mod = true), cmdKMac)
        assertEquals(listOf("Ctrl", "K"), KeyLabelFormatter.keyCapTokens(ctrlKWin!!, isMacOs = false))
        assertEquals(listOf("⌘", "K"), KeyLabelFormatter.keyCapTokens(cmdKMac!!, isMacOs = true))
        assertEquals(
            "Control más Mayúsculas más M",
            KeyLabelFormatter.spokenDescription(KeyBinding.char("m", mod = true, shift = true), isMacOs = false),
        )
        assertEquals(
            "Comando más Flecha derecha",
            KeyLabelFormatter.spokenDescription(KeyBinding.named(NamedKey.ARROW_RIGHT, mod = true), isMacOs = true),
        )
    }

    @Test
    fun migratedShortcutsMatchPreRefactorBehavior() {
        val isMac = isMacOsPlatform()
        assertEquals(if (isMac) "⌘P" else "Ctrl+P", commandPaletteShortcutLabel())
        assertEquals(if (isMac) "⌘B" else "Ctrl+B", sidebarToggleShortcutLabel())

        // Verify Mod+P matches nav.commandPalette and Mod+B matches window.toggleSidebar.
        val paletteBinding =
            normalizeRawKey(
                key = Key.P,
                utf16CodePoint = 0x10,
                isCtrlPressed = !isMac,
                isMetaPressed = isMac,
                isAltPressed = false,
                isShiftPressed = false,
                isMacOs = isMac,
            )
        val sidebarBinding =
            normalizeRawKey(
                key = Key.B,
                utf16CodePoint = 0x02,
                isCtrlPressed = !isMac,
                isMetaPressed = isMac,
                isAltPressed = false,
                isShiftPressed = false,
                isMacOs = isMac,
            )

        assertTrue(paletteBinding in ActionRegistry.defaultBindingsFor(ActionIds.NAV_COMMAND_PALETTE))
        assertEquals(ActionRegistry.defaultBindingsFor(ActionIds.WINDOW_TOGGLE_SIDEBAR), listOf(sidebarBinding))
    }

    @Test
    fun everyCatalogActionHasLocalizedStringResourcesAndLocaleAgnosticKeyLabelsWork() {
        ActionRegistry.actions.forEach { action ->
            assertTrue(
                ActionStrings.hasResourcesFor(action.id),
                "Missing strings.xml resources for action '${action.id}' (expected prefix ${ActionStrings.resourceKeyPrefix(action.id)})",
            )
            assertTrue(
                ActionIcons.iconFor(action.id).name.isNotBlank(),
                "Missing icon mapping for action '${action.id}'",
            )
        }

        // Verify arbitrary future locales (e.g. French) work via KeyLabels without code changes.
        val frenchLabels =
            KeyLabels.English.copy(
                capShift = "Maj",
                capSpace = "Espace",
                spokenControl = "Contrôle",
                spokenShift = "Majuscule",
                spokenJoiner = "plus",
            )
        val combo = KeyBinding.char("m", mod = true, shift = true)
        assertEquals(listOf("Ctrl", "Maj", "M"), KeyLabelFormatter.keyCapTokens(combo, isMacOs = false, labels = frenchLabels))
        assertEquals(
            "Contrôle plus Majuscule plus M",
            KeyLabelFormatter.spokenDescription(combo, isMacOs = false, labels = frenchLabels),
        )
        assertEquals(
            listOf("Espace"),
            KeyLabelFormatter.keyCapTokens(KeyBinding.named(NamedKey.SPACE), isMacOs = false, labels = frenchLabels),
        )
    }

    @Test
    fun dispatcherIgnoresUnmodifiedKeysAndNeverInterceptsEditingCombosWhenTextFieldFocused() {
        val executed = mutableListOf<String>()
        val overrides = KeybindOverrides(overrides = mapOf(ActionIds.PLAYER_MUTE to listOf(KeyBinding.char("c", mod = true))))
        val reverseIndex = KeymapResolver.buildReverseIndex(KeymapResolver.resolveAll(overrides))
        var textFocused = true
        val dispatcher =
            ShortcutDispatcher(
                reverseIndexProvider = { reverseIndex },
                contextStack = ShortcutContextStack(),
                isTextInputFocused = { textFocused },
                isCaptureModeActive = { false },
                isMacOs = false,
                clockMs = { 1_000L },
                onExecute = {
                    executed += it
                    true
                },
            )

        // Unmodified Space and 'k' must not fire while typing in a text field.
        assertFalse(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.named(NamedKey.SPACE)))
        assertFalse(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.char("k")))
        // Mod+C is never intercepted in text fields even if bound.
        assertFalse(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.char("c", mod = true)))
        assertTrue(executed.isEmpty())

        // Mod+P (Command Palette) still fires even when a text field is focused.
        assertTrue(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.char("p", mod = true)))
        assertEquals(listOf(ActionIds.NAV_COMMAND_PALETTE), executed)

        // Function keys (F5 refresh, F11 fullscreen) still fire while a text field is focused.
        assertTrue(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.named(NamedKey.F5)))
        assertTrue(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.named(NamedKey.F11)))
        assertEquals(
            listOf(ActionIds.NAV_COMMAND_PALETTE, ActionIds.WINDOW_REFRESH, ActionIds.WINDOW_FULLSCREEN),
            executed,
        )

        // Once text focus leaves, single-key shortcuts fire normally.
        textFocused = false
        assertTrue(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.named(NamedKey.SPACE)))
        assertEquals(
            listOf(
                ActionIds.NAV_COMMAND_PALETTE,
                ActionIds.WINDOW_REFRESH,
                ActionIds.WINDOW_FULLSCREEN,
                ActionIds.PLAYER_PLAY_PAUSE,
            ),
            executed,
        )
    }

    @Test
    fun dispatcherRespectsContextPriorityDialogOverScreenOverAppWide() {
        val executed = mutableListOf<String>()
        val stack = ShortcutContextStack()
        val reverseIndex = KeymapResolver.buildReverseIndex(KeymapResolver.resolveAll(null))
        val dispatcher =
            ShortcutDispatcher(
                reverseIndexProvider = { reverseIndex },
                contextStack = stack,
                isTextInputFocused = { false },
                isCaptureModeActive = { false },
                isMacOs = false,
                clockMs = { 1_000L },
                onExecute = {
                    executed += it
                    true
                },
            )

        // NOW_PLAYING-only action 'y' does NOT fire when only APP_WIDE is active.
        assertFalse(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.char("y")))

        // Pushing NOW_PLAYING activates 'y'.
        val npToken = stack.push(ShortcutContext.NOW_PLAYING)
        assertTrue(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.char("y")))
        assertEquals(listOf(ActionIds.PLAYER_TOGGLE_LYRICS), executed)
        dispatcher.dispatchNormalized(KeyEventType.KeyUp, KeyBinding.char("y"))

        // Pushing DIALOG_SHEET blocks APP_WIDE and NOW_PLAYING actions, while allowing modal-safe Mod+P.
        val dialogToken = stack.push(ShortcutContext.DIALOG_SHEET)
        assertFalse(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.named(NamedKey.SPACE)))
        assertFalse(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.char("y")))
        assertTrue(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.char("p", mod = true)))
        assertEquals(listOf(ActionIds.PLAYER_TOGGLE_LYRICS, ActionIds.NAV_COMMAND_PALETTE), executed)

        stack.pop(dialogToken)
        stack.pop(npToken)
    }

    @Test
    fun dispatcherRepeatsVolumeAndSeekButNotPlayPauseOrMute() {
        val executed = mutableListOf<String>()
        var fakeClockMs = 1_000L
        val reverseIndex = KeymapResolver.buildReverseIndex(KeymapResolver.resolveAll(null))
        val dispatcher =
            ShortcutDispatcher(
                reverseIndexProvider = { reverseIndex },
                contextStack = ShortcutContextStack(),
                isTextInputFocused = { false },
                isCaptureModeActive = { false },
                isMacOs = false,
                clockMs = { fakeClockMs },
                onExecute = {
                    executed += it
                    true
                },
            )

        // Non-repeating action (mute = 'm'): held repeat KeyDown is consumed without re-executing.
        assertTrue(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.char("m")))
        fakeClockMs += 100L
        assertTrue(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.char("m")))
        assertEquals(listOf(ActionIds.PLAYER_MUTE), executed)
        dispatcher.dispatchNormalized(KeyEventType.KeyUp, KeyBinding.char("m"))

        // Repeating action (volumeUp = '+'): throttled at >= 70 ms.
        assertTrue(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.char("+")))
        fakeClockMs += 30L // below 70 ms threshold => skipped
        assertTrue(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.char("+")))
        fakeClockMs += 50L // 80 ms since last => executes
        assertTrue(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.char("+")))
        assertEquals(
            listOf(ActionIds.PLAYER_MUTE, ActionIds.PLAYER_VOLUME_UP, ActionIds.PLAYER_VOLUME_UP),
            executed,
        )
    }

    @Test
    fun searchFocusControllerPrioritizesTopMostHandlerAndRespectsModalBoundary() {
        val controller = SearchFocusController()
        val focused = mutableListOf<String>()

        assertFalse(controller.focusActiveSearch(modalOnly = false))
        val homeToken = controller.register(isModal = false) { focused.add("home") }
        val settingsToken = controller.register(isModal = true) { focused.add("settings") }
        val shortcutsToken = controller.register(isModal = true) { focused.add("shortcuts") }

        assertTrue(controller.focusActiveSearch(modalOnly = true))
        assertEquals(listOf("shortcuts"), focused)

        controller.unregister(shortcutsToken)
        assertTrue(controller.focusActiveSearch(modalOnly = true))
        assertEquals(listOf("shortcuts", "settings"), focused)

        controller.unregister(settingsToken)
        assertFalse(controller.focusActiveSearch(modalOnly = true))
        assertTrue(controller.focusActiveSearch(modalOnly = false))
        assertEquals(listOf("shortcuts", "settings", "home"), focused)

        controller.unregister(homeToken)
        controller.pendingNavigateToSearchFocus = true
        assertTrue(controller.consumePendingNavigateToSearchFocus())
        assertFalse(controller.consumePendingNavigateToSearchFocus())
    }

    @Test
    fun motionGestureDetectorDetectsShakeWithCooldownAndFlipFaceDownWithHysteresis() {
        val detector =
            MotionGestureDetector(
                shakeThresholdG = 2.2f,
                shakeEnabled = true,
                flipEnabled = true,
            )

        // Single spike does not fire shake.
        assertNull(detector.onAccelerometerSample(25f, 0f, 0f, timestampMs = 1_000L))
        // Second spike within 450 ms fires shake.
        assertEquals(
            MotionGestureEvent.SHAKE,
            detector.onAccelerometerSample(-25f, 0f, 0f, timestampMs = 1_200L),
        )
        // Spikes during 1200 ms cooldown are ignored.
        assertNull(detector.onAccelerometerSample(25f, 0f, 0f, timestampMs = 1_500L))
        assertNull(detector.onAccelerometerSample(-25f, 0f, 0f, timestampMs = 1_700L))

        // Flip face down requires upright/face-up first, then sustained face-down >= 450 ms.
        assertNull(detector.onAccelerometerSample(0f, 0f, 9.8f, timestampMs = 3_000L))
        assertNull(detector.onAccelerometerSample(0f, 0f, -9.5f, timestampMs = 3_100L))
        assertNull(detector.onAccelerometerSample(0f, 0f, -9.5f, timestampMs = 3_400L))
        assertEquals(
            MotionGestureEvent.FLIP_FACE_DOWN,
            detector.onAccelerometerSample(0f, 0f, -9.5f, timestampMs = 3_600L),
        )
        // Does not re-fire while still face down until lifted.
        assertNull(detector.onAccelerometerSample(0f, 0f, -9.5f, timestampMs = 4_500L))
        assertNull(detector.onAccelerometerSample(0f, 0f, 9.8f, timestampMs = 5_000L))
        assertNull(detector.onAccelerometerSample(0f, 0f, -9.5f, timestampMs = 5_100L))
        assertEquals(
            MotionGestureEvent.FLIP_FACE_DOWN,
            detector.onAccelerometerSample(0f, 0f, -9.5f, timestampMs = 5_600L),
        )
    }

    @Test
    fun keyboardNavigationControllerEntersOnTabNavigatesWithArrowsAndHjklAndExitsOnEsc() {
        val controller = KeyboardNavigationController()
        val moved = mutableListOf<FocusDirection>()
        var cleared = false
        val fakeFocusManager =
            object : FocusManager {
                override fun clearFocus(force: Boolean) {
                    cleared = true
                }

                override fun moveFocus(focusDirection: FocusDirection): Boolean {
                    moved.add(focusDirection)
                    return true
                }
            }

        assertFalse(controller.isActive)
        // Before Tab, j/k/l do NOT move focus.
        assertFalse(
            controller.handleKeyDown(
                key = Key.J,
                isShiftPressed = false,
                hasPrimaryOrAltModifier = false,
                focusManager = fakeFocusManager,
                isTextInputFocused = false,
                hasModalOrOverlay = false,
            ),
        )

        // Tab enters keyboard navigation mode without swallowing normal Compose traversal.
        assertFalse(
            controller.handleKeyDown(
                key = Key.Tab,
                isShiftPressed = false,
                hasPrimaryOrAltModifier = false,
                focusManager = fakeFocusManager,
                isTextInputFocused = false,
                hasModalOrOverlay = false,
            ),
        )
        assertTrue(controller.isActive)

        // Tab inside a text field explicitly moves focus out so text fields never trap Tab.
        assertTrue(
            controller.handleKeyDown(
                key = Key.Tab,
                isShiftPressed = false,
                hasPrimaryOrAltModifier = false,
                focusManager = fakeFocusManager,
                isTextInputFocused = true,
                hasModalOrOverlay = false,
            ),
        )
        assertEquals(listOf(FocusDirection.Next), moved)

        // Arrows and Vim hjkl navigate spatially when active outside text input.
        listOf(Key.H, Key.J, Key.K, Key.L, Key.DirectionUp, Key.DirectionDown).forEach { key ->
            assertTrue(
                controller.handleKeyDown(
                    key = key,
                    isShiftPressed = false,
                    hasPrimaryOrAltModifier = false,
                    focusManager = fakeFocusManager,
                    isTextInputFocused = false,
                    hasModalOrOverlay = false,
                ),
            )
        }
        assertEquals(
            listOf(
                FocusDirection.Next,
                FocusDirection.Left,
                FocusDirection.Down,
                FocusDirection.Up,
                FocusDirection.Right,
                FocusDirection.Up,
                FocusDirection.Down,
            ),
            moved,
        )

        // Esc outside modals exits keyboard nav mode and clears focus.
        assertTrue(
            controller.handleKeyDown(
                key = Key.Escape,
                isShiftPressed = false,
                hasPrimaryOrAltModifier = false,
                focusManager = fakeFocusManager,
                isTextInputFocused = false,
                hasModalOrOverlay = false,
            ),
        )
        assertFalse(controller.isActive)
        assertTrue(cleared)
    }

    @Test
    fun dispatcherYieldsSpaceAndHjklWhileKeyboardNavModeIsActive() {
        val executed = mutableListOf<String>()
        var navActive = true
        val reverseIndex = KeymapResolver.buildReverseIndex(KeymapResolver.resolveAll(null))
        val dispatcher =
            ShortcutDispatcher(
                reverseIndexProvider = { reverseIndex },
                contextStack = ShortcutContextStack(),
                isTextInputFocused = { false },
                isCaptureModeActive = { false },
                isMacOs = false,
                clockMs = { 1_000L },
                isKeyboardNavActive = { navActive },
                onExecute = {
                    executed += it
                    true
                },
            )

        assertFalse(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.named(NamedKey.SPACE)))
        assertFalse(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.char("j")))
        assertFalse(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.char("k")))
        assertFalse(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.char("l")))
        // Non-conflicting shortcuts like Mod+P still work during keyboard navigation.
        assertTrue(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.char("p", mod = true)))
        assertEquals(listOf(ActionIds.NAV_COMMAND_PALETTE), executed)

        // Exiting keyboard navigation restores Space/j/k/l immediately.
        navActive = false
        assertTrue(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.named(NamedKey.SPACE)))
        assertEquals(listOf(ActionIds.NAV_COMMAND_PALETTE, ActionIds.PLAYER_PLAY_PAUSE), executed)
    }

    @Test
    fun focusedTrackControllerAndQueuePaneShortcutsDispatchPlayNextAndAddToQueue() {
        val trackA =
            Track(
                id = "t1",
                title = "Song A",
                artist = "Artist A",
                album = "Album A",
                durationMs = 180_000L,
                genres = emptyList(),
                artworkUrl = null,
                sourceId = "t1",
            )
        val trackB = trackA.copy(id = "t2", title = "Song B", sourceId = "t2")
        val controller = FocusedTrackController()

        assertNull(controller.focusedTrack)
        controller.setFocused(trackA, focused = true)
        assertEquals(trackA, controller.focusedTrack)

        // Switching to trackB then receiving stale focus-loss for trackA keeps trackB focused.
        controller.setFocused(trackB, focused = true)
        controller.setFocused(trackA, focused = false)
        assertEquals(trackB, controller.focusedTrack)

        controller.clearIfMatches("t1")
        assertEquals(trackB, controller.focusedTrack)
        controller.clearIfMatches("t2")
        assertNull(controller.focusedTrack)

        // Queue pane shortcuts require ShortcutContext.QUEUE_PANE to be active.
        val executed = mutableListOf<String>()
        val stack = ShortcutContextStack()
        val reverseIndex = KeymapResolver.buildReverseIndex(KeymapResolver.resolveAll(null))
        val dispatcher =
            ShortcutDispatcher(
                reverseIndexProvider = { reverseIndex },
                contextStack = stack,
                isTextInputFocused = { false },
                isCaptureModeActive = { false },
                isMacOs = false,
                clockMs = { 1_000L },
                onExecute = {
                    executed += it
                    true
                },
            )

        val playNextBinding = KeyBinding.named(NamedKey.ENTER, shift = true)
        val addToQueueBinding = KeyBinding.named(NamedKey.ENTER, mod = true)

        assertFalse(dispatcher.dispatchNormalized(KeyEventType.KeyDown, playNextBinding))
        assertFalse(dispatcher.dispatchNormalized(KeyEventType.KeyDown, addToQueueBinding))

        val token = stack.push(ShortcutContext.QUEUE_PANE)
        assertTrue(dispatcher.dispatchNormalized(KeyEventType.KeyDown, playNextBinding))
        assertFalse(dispatcher.dispatchNormalized(KeyEventType.KeyUp, playNextBinding))
        assertTrue(dispatcher.dispatchNormalized(KeyEventType.KeyDown, addToQueueBinding))
        assertFalse(dispatcher.dispatchNormalized(KeyEventType.KeyUp, addToQueueBinding))
        assertEquals(listOf(ActionIds.QUEUE_PLAY_NEXT, ActionIds.QUEUE_ADD_TO_QUEUE), executed)
        stack.pop(token)
    }
}
