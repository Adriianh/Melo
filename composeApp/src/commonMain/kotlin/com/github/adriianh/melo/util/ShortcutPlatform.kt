package com.github.adriianh.melo.util

import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.type
import com.github.adriianh.core.domain.model.shortcuts.KeyBinding
import com.github.adriianh.core.domain.shortcuts.ActionIds
import com.github.adriianh.core.domain.shortcuts.ActionRegistry
import com.github.adriianh.melo.shortcuts.KeyLabelFormatter
import com.github.adriianh.melo.shortcuts.normalizeKeyEvent

expect fun isMacOsPlatform(): Boolean

fun isCommandPaletteToggleKey(
    event: KeyEvent,
    bindings: List<KeyBinding> = ActionRegistry.defaultBindingsFor(ActionIds.NAV_COMMAND_PALETTE),
): Boolean = matchesActionBindings(event, bindings)

fun isSidebarToggleKey(
    event: KeyEvent,
    bindings: List<KeyBinding> = ActionRegistry.defaultBindingsFor(ActionIds.WINDOW_TOGGLE_SIDEBAR),
): Boolean = matchesActionBindings(event, bindings)

private fun matchesActionBindings(
    event: KeyEvent,
    bindings: List<KeyBinding>,
): Boolean =
    event.type == KeyEventType.KeyDown &&
        bindings.isNotEmpty() &&
        normalizeKeyEvent(event, isMacOs = isMacOsPlatform()) in bindings

private val defaultPaletteBindings: List<KeyBinding>
    get() = ActionRegistry.defaultBindingsFor(ActionIds.NAV_COMMAND_PALETTE)

private val defaultSidebarBindings: List<KeyBinding>
    get() = ActionRegistry.defaultBindingsFor(ActionIds.WINDOW_TOGGLE_SIDEBAR)

fun commandPaletteShortcutLabel(bindings: List<KeyBinding> = defaultPaletteBindings): String =
    bindings.firstOrNull()?.let {
        KeyLabelFormatter.compactShortcutLabel(it, isMacOs = isMacOsPlatform())
    } ?: if (isMacOsPlatform()) "⌘P" else "Ctrl+P"

fun sidebarToggleShortcutLabel(bindings: List<KeyBinding> = defaultSidebarBindings): String =
    bindings.firstOrNull()?.let {
        KeyLabelFormatter.compactShortcutLabel(it, isMacOs = isMacOsPlatform())
    } ?: if (isMacOsPlatform()) "⌘B" else "Ctrl+B"
