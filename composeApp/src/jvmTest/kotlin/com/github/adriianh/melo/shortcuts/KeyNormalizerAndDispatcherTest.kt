package com.github.adriianh.melo.shortcuts

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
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
        assertEquals(if (isMac) "⌘K" else "Ctrl+K", commandPaletteShortcutLabel())
        assertEquals(if (isMac) "⌘B" else "Ctrl+B", sidebarToggleShortcutLabel())

        // Verify Mod+K matches nav.commandPalette and Mod+B matches window.toggleSidebar.
        val paletteBinding =
            normalizeRawKey(
                key = Key.K,
                utf16CodePoint = 0x0B,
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

        assertEquals(ActionRegistry.defaultBindingsFor(ActionIds.NAV_COMMAND_PALETTE), listOf(paletteBinding))
        assertEquals(ActionRegistry.defaultBindingsFor(ActionIds.WINDOW_TOGGLE_SIDEBAR), listOf(sidebarBinding))
    }

    @Test
    fun everyCatalogActionHasLocalizedStringResourcesAndLocaleAgnosticKeyLabelsWork() {
        ActionRegistry.actions.forEach { action ->
            assertTrue(
                ActionStrings.hasResourcesFor(action.id),
                "Missing strings.xml resources for action '${action.id}' (expected prefix ${ActionStrings.resourceKeyPrefix(action.id)})",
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

        // Mod+K (Command Palette) still fires even when a text field is focused.
        assertTrue(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.char("k", mod = true)))
        assertEquals(listOf(ActionIds.NAV_COMMAND_PALETTE), executed)

        // Once text focus leaves, single-key shortcuts fire normally.
        textFocused = false
        assertTrue(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.named(NamedKey.SPACE)))
        assertEquals(listOf(ActionIds.NAV_COMMAND_PALETTE, ActionIds.PLAYER_PLAY_PAUSE), executed)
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

        // Pushing DIALOG_SHEET blocks APP_WIDE and NOW_PLAYING actions, while allowing modal-safe Mod+K.
        val dialogToken = stack.push(ShortcutContext.DIALOG_SHEET)
        assertFalse(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.named(NamedKey.SPACE)))
        assertFalse(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.char("y")))
        assertTrue(dispatcher.dispatchNormalized(KeyEventType.KeyDown, KeyBinding.char("k", mod = true)))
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
}
