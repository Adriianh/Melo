package com.github.adriianh.melo.util

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type

expect fun isMacOsPlatform(): Boolean

fun isCommandPaletteToggleKey(event: KeyEvent): Boolean = isPrimaryShortcutKey(event, Key.K)

fun isSidebarToggleKey(event: KeyEvent): Boolean = isPrimaryShortcutKey(event, Key.B)

private fun isPrimaryShortcutKey(
    event: KeyEvent,
    targetKey: Key,
): Boolean {
    val isValidKey =
        event.type == KeyEventType.KeyDown &&
            event.key == targetKey &&
            !event.isAltPressed &&
            !event.isShiftPressed
    val hasPrimaryModifier =
        if (isMacOsPlatform()) {
            event.isMetaPressed && !event.isCtrlPressed
        } else {
            event.isCtrlPressed && !event.isMetaPressed
        }
    return isValidKey && hasPrimaryModifier
}

fun commandPaletteShortcutLabel(): String = if (isMacOsPlatform()) "⌘K" else "Ctrl+K"

fun sidebarToggleShortcutLabel(): String = if (isMacOsPlatform()) "⌘B" else "Ctrl+B"
