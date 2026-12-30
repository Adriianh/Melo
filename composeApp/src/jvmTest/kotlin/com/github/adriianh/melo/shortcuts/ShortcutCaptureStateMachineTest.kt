package com.github.adriianh.melo.shortcuts

import com.github.adriianh.core.domain.model.shortcuts.KeyBinding
import com.github.adriianh.core.domain.model.shortcuts.NamedKey
import com.github.adriianh.core.domain.shortcuts.ActionIds
import com.github.adriianh.core.domain.shortcuts.DesktopOs
import com.github.adriianh.core.domain.shortcuts.KeymapResolver
import com.github.adriianh.core.domain.shortcuts.ReservedReason
import com.github.adriianh.melo.ui.settings.shortcuts.CaptureEffect
import com.github.adriianh.melo.ui.settings.shortcuts.CaptureState
import com.github.adriianh.melo.ui.settings.shortcuts.ShortcutCaptureStateMachine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ShortcutCaptureStateMachineTest {
    private val defaultKeymap = KeymapResolver.resolveAll(null)

    @Test
    fun idleToCapturingToAppliedOnKeyUp() {
        val start = ShortcutCaptureStateMachine.startCapture(ActionIds.PLAYER_MUTE, 0)
        assertIs<CaptureState.Capturing>(start)

        // Pressing modifier alone previews held modifiers without applying.
        val modDown =
            ShortcutCaptureStateMachine.onKeyDown(
                state = start,
                isModifierOnly = true,
                heldModifiers = HeldModifiers(mod = true, shift = true),
                normalizedBinding = null,
            )
        val afterMod = assertIs<CaptureState.Capturing>(modDown.nextState)
        assertEquals(HeldModifiers(mod = true, shift = true), afterMod.heldModifiers)
        assertEquals(CaptureEffect.None, modDown.effect)

        // Pressing M records pendingBinding, still does not apply until KeyUp.
        val candidate = KeyBinding.char("m", mod = true, shift = true)
        val keyDown =
            ShortcutCaptureStateMachine.onKeyDown(
                state = afterMod,
                isModifierOnly = false,
                heldModifiers = HeldModifiers(mod = true, shift = true),
                normalizedBinding = candidate,
            )
        val afterKeyDown = assertIs<CaptureState.Capturing>(keyDown.nextState)
        assertEquals(candidate, afterKeyDown.pendingBinding)
        assertEquals(CaptureEffect.None, keyDown.effect)

        // Releasing M commits and returns to Idle.
        val keyUp =
            ShortcutCaptureStateMachine.onKeyUp(
                state = afterKeyDown,
                isModifierOnly = false,
                heldModifiers = HeldModifiers(mod = true, shift = true),
                resolvedKeymap = defaultKeymap,
                os = DesktopOs.WINDOWS,
            )
        assertEquals(CaptureState.Idle, keyUp.nextState)
        assertEquals(CaptureEffect.ApplyBinding(ActionIds.PLAYER_MUTE, 0, candidate), keyUp.effect)
    }

    @Test
    fun escCancelsWithoutTrappingFocusFromAnyCaptureState() {
        val capturing = ShortcutCaptureStateMachine.startCapture(ActionIds.PLAYER_MUTE, 0)
        val cancelledFromCapture =
            ShortcutCaptureStateMachine.onKeyDown(
                state = capturing,
                isModifierOnly = false,
                heldModifiers = HeldModifiers(),
                normalizedBinding = KeyBinding.named(NamedKey.ESCAPE),
            )
        assertEquals(CaptureState.Idle, cancelledFromCapture.nextState)

        val conflict =
            CaptureState.Conflict(
                actionId = ActionIds.PLAYER_MUTE,
                slotIndex = 0,
                candidate = KeyBinding.named(NamedKey.ARROW_RIGHT, mod = true),
                conflictingActionId = ActionIds.PLAYER_NEXT,
            )
        val cancelledFromConflict =
            ShortcutCaptureStateMachine.onKeyDown(
                state = conflict,
                isModifierOnly = false,
                heldModifiers = HeldModifiers(),
                normalizedBinding = KeyBinding.named(NamedKey.ESCAPE),
            )
        assertEquals(CaptureState.Idle, cancelledFromConflict.nextState)

        val reserved =
            CaptureState.Reserved(
                actionId = ActionIds.PLAYER_MUTE,
                slotIndex = 0,
                rejectedBinding = KeyBinding.named(NamedKey.TAB),
                reason = ReservedReason.FOCUS_NAVIGATION,
            )
        val cancelledFromReserved =
            ShortcutCaptureStateMachine.onKeyDown(
                state = reserved,
                isModifierOnly = false,
                heldModifiers = HeldModifiers(),
                normalizedBinding = KeyBinding.named(NamedKey.ESCAPE),
            )
        assertEquals(CaptureState.Idle, cancelledFromReserved.nextState)
    }

    @Test
    fun backspaceClearsAndUnassignsSlot() {
        val capturing = ShortcutCaptureStateMachine.startCapture(ActionIds.PLAYER_REPEAT, 0)
        val cleared =
            ShortcutCaptureStateMachine.onKeyDown(
                state = capturing,
                isModifierOnly = false,
                heldModifiers = HeldModifiers(),
                normalizedBinding = KeyBinding.named(NamedKey.BACKSPACE),
            )
        assertEquals(CaptureState.Idle, cleared.nextState)
        assertEquals(CaptureEffect.ClearSlot(ActionIds.PLAYER_REPEAT, 0), cleared.effect)
    }

    @Test
    fun conflictOffersReplaceAndReturnsReplaceEffect() {
        val start = ShortcutCaptureStateMachine.startCapture(ActionIds.PLAYER_MUTE, 0)
        val nextTrackCombo = KeyBinding.named(NamedKey.ARROW_RIGHT, mod = true)

        val down =
            ShortcutCaptureStateMachine.onKeyDown(
                state = start,
                isModifierOnly = false,
                heldModifiers = HeldModifiers(mod = true),
                normalizedBinding = nextTrackCombo,
            )
        val up =
            ShortcutCaptureStateMachine.onKeyUp(
                state = down.nextState,
                isModifierOnly = false,
                heldModifiers = HeldModifiers(mod = true),
                resolvedKeymap = defaultKeymap,
                os = DesktopOs.WINDOWS,
            )
        val conflict = assertIs<CaptureState.Conflict>(up.nextState)
        assertEquals(ActionIds.PLAYER_NEXT, conflict.conflictingActionId)

        val confirmed = ShortcutCaptureStateMachine.confirmReplace(conflict)
        assertEquals(CaptureState.Idle, confirmed.nextState)
        assertEquals(
            CaptureEffect.ReplaceConflict(
                actionId = ActionIds.PLAYER_MUTE,
                slotIndex = 0,
                binding = nextTrackCombo,
                conflictingActionId = ActionIds.PLAYER_NEXT,
            ),
            confirmed.effect,
        )
    }

    @Test
    fun reservedShowsReasonAndKeepsCaptureActiveForImmediateRetry() {
        val start = ShortcutCaptureStateMachine.startCapture(ActionIds.PLAYER_MUTE, 0)
        val tab = KeyBinding.named(NamedKey.TAB)

        val downTab =
            ShortcutCaptureStateMachine.onKeyDown(
                state = start,
                isModifierOnly = false,
                heldModifiers = HeldModifiers(),
                normalizedBinding = tab,
            )
        val upTab =
            ShortcutCaptureStateMachine.onKeyUp(
                state = downTab.nextState,
                isModifierOnly = false,
                heldModifiers = HeldModifiers(),
                resolvedKeymap = defaultKeymap,
                os = DesktopOs.WINDOWS,
            )
        val reserved = assertIs<CaptureState.Reserved>(upTab.nextState)
        assertEquals(ReservedReason.FOCUS_NAVIGATION, reserved.reason)

        // Pressing a valid key immediately replaces the reserved error and applies on KeyUp.
        val valid = KeyBinding.char("m", mod = true, shift = true)
        val downValid =
            ShortcutCaptureStateMachine.onKeyDown(
                state = reserved,
                isModifierOnly = false,
                heldModifiers = HeldModifiers(mod = true, shift = true),
                normalizedBinding = valid,
            )
        val upValid =
            ShortcutCaptureStateMachine.onKeyUp(
                state = downValid.nextState,
                isModifierOnly = false,
                heldModifiers = HeldModifiers(mod = true, shift = true),
                resolvedKeymap = defaultKeymap,
                os = DesktopOs.WINDOWS,
            )
        assertEquals(CaptureState.Idle, upValid.nextState)
        assertEquals(CaptureEffect.ApplyBinding(ActionIds.PLAYER_MUTE, 0, valid), upValid.effect)
    }
}
