@file:Suppress("CyclomaticComplexMethod", "MatchingDeclarationName", "ReturnCount")

package com.github.adriianh.melo.shortcuts

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.utf16CodePoint
import com.github.adriianh.core.domain.model.shortcuts.KeyBinding
import com.github.adriianh.core.domain.model.shortcuts.LogicalKey
import com.github.adriianh.core.domain.model.shortcuts.NamedKey

data class HeldModifiers(
    val mod: Boolean = false,
    val ctrl: Boolean = false,
    val alt: Boolean = false,
    val shift: Boolean = false,
) {
    val anyPressed: Boolean
        get() = mod || ctrl || alt || shift
}

fun isModifierOnlyKey(key: Key): Boolean =
    key == Key.CtrlLeft ||
        key == Key.CtrlRight ||
        key == Key.ShiftLeft ||
        key == Key.ShiftRight ||
        key == Key.AltLeft ||
        key == Key.AltRight ||
        key == Key.MetaLeft ||
        key == Key.MetaRight ||
        key == Key.CapsLock ||
        key == Key.NumLock ||
        key == Key.ScrollLock

fun extractHeldModifiers(
    event: KeyEvent,
    isMacOs: Boolean,
): HeldModifiers =
    extractHeldModifiersRaw(
        isCtrlPressed = event.isCtrlPressed,
        isMetaPressed = event.isMetaPressed,
        isAltPressed = event.isAltPressed,
        isShiftPressed = event.isShiftPressed,
        isMacOs = isMacOs,
    )

internal fun extractHeldModifiersRaw(
    isCtrlPressed: Boolean,
    isMetaPressed: Boolean,
    isAltPressed: Boolean,
    isShiftPressed: Boolean,
    isMacOs: Boolean,
): HeldModifiers =
    if (isMacOs) {
        HeldModifiers(
            mod = isMetaPressed,
            ctrl = isCtrlPressed,
            alt = isAltPressed,
            shift = isShiftPressed,
        )
    } else {
        HeldModifiers(
            mod = isCtrlPressed,
            ctrl = false,
            alt = isAltPressed,
            shift = isShiftPressed,
        )
    }

/**
 * Normalizes a Compose [KeyEvent] into a logical [KeyBinding], independent of physical scancodes.
 * Handles Spanish/LatAm layouts (including shifted punctuation like '?', '/', '+') and AltGr.
 * Returns `null` for modifier-only or unrecognized keys.
 */
fun normalizeKeyEvent(
    event: KeyEvent,
    isMacOs: Boolean,
): KeyBinding? =
    normalizeRawKey(
        key = event.key,
        utf16CodePoint = event.utf16CodePoint,
        isCtrlPressed = event.isCtrlPressed,
        isMetaPressed = event.isMetaPressed,
        isAltPressed = event.isAltPressed,
        isShiftPressed = event.isShiftPressed,
        isMacOs = isMacOs,
    )

internal fun normalizeRawKey(
    key: Key,
    utf16CodePoint: Int,
    isCtrlPressed: Boolean,
    isMetaPressed: Boolean,
    isAltPressed: Boolean,
    isShiftPressed: Boolean,
    isMacOs: Boolean,
): KeyBinding? {
    if (isModifierOnlyKey(key)) return null

    val hasUnmappedMeta = !isMacOs && isMetaPressed
    val mods = extractHeldModifiersRaw(isCtrlPressed, isMetaPressed, isAltPressed, isShiftPressed, isMacOs)

    composeKeyToNamedKey(key)?.let { namedKey ->
        return if (hasUnmappedMeta) {
            null
        } else {
            KeyBinding(LogicalKey.Named(namedKey), mods.mod, mods.ctrl, mods.alt, mods.shift)
        }
    }

    composeNumPadToChar(key)?.let { numPadChar ->
        return if (hasUnmappedMeta) {
            null
        } else {
            KeyBinding(LogicalKey.Character(numPadChar), mods.mod, mods.ctrl, mods.alt, mods.shift)
        }
    }

    val isPrintable = isPrintableCodePoint(utf16CodePoint)
    if (isAltGrPrintable(isMacOs, isCtrlPressed, isAltPressed, isMetaPressed, isPrintable)) {
        return KeyBinding(key = LogicalKey.Character(utf16CodePoint.toChar().lowercaseChar().toString()))
    }

    if (hasUnmappedMeta) return null
    return normalizePrintableOrModifiedKey(key, utf16CodePoint, isPrintable, mods)
}

private fun isPrintableCodePoint(cp: Int): Boolean = cp >= 0x20 && cp != 0x7F && !cp.toChar().isISOControl()

private fun isAltGrPrintable(
    isMacOs: Boolean,
    isCtrlPressed: Boolean,
    isAltPressed: Boolean,
    isMetaPressed: Boolean,
    isPrintable: Boolean,
): Boolean {
    val isNonMacAltGr = !isMacOs && isCtrlPressed && isAltPressed
    return isNonMacAltGr && !isMetaPressed && isPrintable
}

private fun normalizePrintableOrModifiedKey(
    key: Key,
    utf16CodePoint: Int,
    isPrintable: Boolean,
    mods: HeldModifiers,
): KeyBinding? {
    val hasPrimaryOrAlt = mods.mod || mods.ctrl || mods.alt
    if (!hasPrimaryOrAlt && isPrintable) {
        val ch = utf16CodePoint.toChar()
        return if (!ch.isLetter()) {
            KeyBinding(key = LogicalKey.Character(ch.toString()))
        } else {
            KeyBinding(key = LogicalKey.Character(ch.lowercaseChar().toString()), shift = mods.shift)
        }
    }

    val fallbackChar = composeKeyToLogicalChar(key)
    val resolvedChar =
        when {
            fallbackChar != null -> fallbackChar
            isPrintable -> utf16CodePoint.toChar().lowercaseChar().toString()
            else -> return null
        }

    return KeyBinding(
        key = LogicalKey.Character(resolvedChar),
        mod = mods.mod,
        ctrl = mods.ctrl,
        alt = mods.alt,
        shift = mods.shift,
    )
}

private fun composeKeyToNamedKey(key: Key): NamedKey? =
    when (key) {
        Key.Spacebar -> NamedKey.SPACE
        Key.Enter, Key.NumPadEnter -> NamedKey.ENTER
        Key.Backspace -> NamedKey.BACKSPACE
        Key.Delete -> NamedKey.DELETE
        Key.Escape -> NamedKey.ESCAPE
        Key.Tab -> NamedKey.TAB
        Key.DirectionUp -> NamedKey.ARROW_UP
        Key.DirectionDown -> NamedKey.ARROW_DOWN
        Key.DirectionLeft -> NamedKey.ARROW_LEFT
        Key.DirectionRight -> NamedKey.ARROW_RIGHT
        Key.MoveHome -> NamedKey.HOME
        Key.MoveEnd -> NamedKey.END
        Key.PageUp -> NamedKey.PAGE_UP
        Key.PageDown -> NamedKey.PAGE_DOWN
        Key.F1 -> NamedKey.F1
        Key.F2 -> NamedKey.F2
        Key.F3 -> NamedKey.F3
        Key.F4 -> NamedKey.F4
        Key.F5 -> NamedKey.F5
        Key.F6 -> NamedKey.F6
        Key.F7 -> NamedKey.F7
        Key.F8 -> NamedKey.F8
        Key.F9 -> NamedKey.F9
        Key.F10 -> NamedKey.F10
        Key.F11 -> NamedKey.F11
        Key.F12 -> NamedKey.F12
        Key.MediaPlayPause -> NamedKey.MEDIA_PLAY_PAUSE
        Key.MediaNext -> NamedKey.MEDIA_NEXT
        Key.MediaPrevious -> NamedKey.MEDIA_PREVIOUS
        Key.MediaStop -> NamedKey.MEDIA_STOP
        else -> null
    }

private fun composeNumPadToChar(key: Key): String? =
    when (key) {
        Key.NumPadAdd -> "+"
        Key.NumPadSubtract -> "-"
        Key.NumPadDivide -> "/"
        Key.NumPadMultiply -> "*"
        Key.NumPadDot -> "."
        Key.NumPadComma -> ","
        Key.NumPad0 -> "0"
        Key.NumPad1 -> "1"
        Key.NumPad2 -> "2"
        Key.NumPad3 -> "3"
        Key.NumPad4 -> "4"
        Key.NumPad5 -> "5"
        Key.NumPad6 -> "6"
        Key.NumPad7 -> "7"
        Key.NumPad8 -> "8"
        Key.NumPad9 -> "9"
        else -> null
    }

private fun composeKeyToLogicalChar(key: Key): String? =
    when (key) {
        Key.A -> "a"
        Key.B -> "b"
        Key.C -> "c"
        Key.D -> "d"
        Key.E -> "e"
        Key.F -> "f"
        Key.G -> "g"
        Key.H -> "h"
        Key.I -> "i"
        Key.J -> "j"
        Key.K -> "k"
        Key.L -> "l"
        Key.M -> "m"
        Key.N -> "n"
        Key.O -> "o"
        Key.P -> "p"
        Key.Q -> "q"
        Key.R -> "r"
        Key.S -> "s"
        Key.T -> "t"
        Key.U -> "u"
        Key.V -> "v"
        Key.W -> "w"
        Key.X -> "x"
        Key.Y -> "y"
        Key.Z -> "z"
        Key.Zero -> "0"
        Key.One -> "1"
        Key.Two -> "2"
        Key.Three -> "3"
        Key.Four -> "4"
        Key.Five -> "5"
        Key.Six -> "6"
        Key.Seven -> "7"
        Key.Eight -> "8"
        Key.Nine -> "9"
        Key.Slash -> "/"
        Key.Comma -> ","
        Key.Period -> "."
        Key.Plus, Key.Equals -> "+"
        Key.Minus -> "-"
        Key.LeftBracket -> "["
        Key.RightBracket -> "]"
        Key.Backslash -> "\\"
        Key.Semicolon -> ";"
        Key.Apostrophe -> "'"
        Key.Grave -> "`"
        else -> null
    }
