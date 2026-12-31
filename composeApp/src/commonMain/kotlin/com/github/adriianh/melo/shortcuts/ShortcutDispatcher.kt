@file:Suppress("FunctionNaming", "TooManyFunctions", "ktlint:standard:function-naming")

package com.github.adriianh.melo.shortcuts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.type
import com.github.adriianh.core.domain.model.shortcuts.AppAction
import com.github.adriianh.core.domain.model.shortcuts.KeyBinding
import com.github.adriianh.core.domain.model.shortcuts.LogicalKey
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureOverrides
import com.github.adriianh.core.domain.model.shortcuts.NamedKey
import com.github.adriianh.core.domain.model.shortcuts.ShortcutContext
import com.github.adriianh.core.domain.shortcuts.ActionIds
import com.github.adriianh.core.domain.shortcuts.KeymapResolver
import com.github.adriianh.core.domain.shortcuts.ReservedShortcuts

private const val REPEAT_THROTTLE_MS = 70L

private val MODAL_SAFE_ACTION_IDS: Set<String> =
    setOf(
        ActionIds.NAV_COMMAND_PALETTE,
        ActionIds.NAV_FOCUS_SEARCH,
        ActionIds.WINDOW_SHORTCUTS_HELP,
    )

private val KEYBOARD_NAV_RESERVED_KEYS: Set<LogicalKey> =
    setOf(
        LogicalKey.Named(NamedKey.SPACE),
        LogicalKey.Character("h"),
        LogicalKey.Character("j"),
        LogicalKey.Character("k"),
        LogicalKey.Character("l"),
    )

private val TEXT_INPUT_ALLOWED_NAMED_KEYS: Set<NamedKey> =
    setOf(
        NamedKey.F1,
        NamedKey.F2,
        NamedKey.F3,
        NamedKey.F4,
        NamedKey.F5,
        NamedKey.F6,
        NamedKey.F7,
        NamedKey.F8,
        NamedKey.F9,
        NamedKey.F10,
        NamedKey.F11,
        NamedKey.F12,
        NamedKey.MEDIA_PLAY_PAUSE,
        NamedKey.MEDIA_NEXT,
        NamedKey.MEDIA_PREVIOUS,
        NamedKey.MEDIA_STOP,
    )

@Stable
class ShortcutContextStack {
    private val entries = mutableStateListOf(ContextToken(ShortcutContext.APP_WIDE))

    val activeContexts: List<ShortcutContext>
        get() = entries.map { it.context }

    val topContext: ShortcutContext
        get() = entries.lastOrNull()?.context ?: ShortcutContext.APP_WIDE

    val hasModalDialog: Boolean
        get() = entries.any { it.context == ShortcutContext.DIALOG_SHEET }

    fun push(context: ShortcutContext): ContextToken {
        val token = ContextToken(context)
        entries.add(token)
        return token
    }

    fun pop(token: ContextToken) {
        if (entries.size > 1) {
            entries.remove(token)
        }
    }

    class ContextToken internal constructor(
        internal val context: ShortcutContext,
    )
}

@Stable
class TextInputFocusTracker {
    private val focusedTokens = mutableSetOf<Any>()

    var isFocused by mutableStateOf(false)
        private set

    fun setFocused(
        token: Any,
        focused: Boolean,
    ) {
        if (focused) {
            focusedTokens.add(token)
        } else {
            focusedTokens.remove(token)
        }
        isFocused = focusedTokens.isNotEmpty()
    }

    fun clear(token: Any) {
        if (focusedTokens.remove(token)) {
            isFocused = focusedTokens.isNotEmpty()
        }
    }
}

@Stable
class CaptureModeTracker {
    var isCapturing by mutableStateOf(false)
}

val LocalKeymap = compositionLocalOf<Map<String, List<KeyBinding>>> { KeymapResolver.resolveAll(null) }
val LocalMobileGestureOverrides = compositionLocalOf<MobileGestureOverrides?> { null }
val LocalShortcutContextStack = compositionLocalOf { ShortcutContextStack() }
val LocalTextInputFocusTracker = compositionLocalOf { TextInputFocusTracker() }
val LocalCaptureModeTracker = compositionLocalOf { CaptureModeTracker() }
val LocalShortcutActionExecutor = compositionLocalOf<(String) -> Boolean> { { false } }

@Composable
fun PushShortcutContext(
    context: ShortcutContext,
    enabled: Boolean = true,
) {
    val stack = LocalShortcutContextStack.current
    DisposableEffect(stack, context, enabled) {
        if (!enabled) {
            onDispose { }
        } else {
            val token = stack.push(context)
            onDispose { stack.pop(token) }
        }
    }
}

fun Modifier.trackTextInputFocus(): Modifier =
    composed {
        val tracker = LocalTextInputFocusTracker.current
        val token = remember { Any() }
        DisposableEffect(tracker, token) {
            onDispose { tracker.clear(token) }
        }
        onFocusChanged { state ->
            tracker.setFocused(token, state.isFocused)
        }
    }

class ShortcutDispatcher(
    private val reverseIndexProvider: () -> Map<KeyBinding, List<AppAction>>,
    private val contextStack: ShortcutContextStack,
    private val isTextInputFocused: () -> Boolean,
    private val isCaptureModeActive: () -> Boolean,
    private val isMacOs: Boolean,
    private val clockMs: () -> Long,
    private val isKeyboardNavActive: () -> Boolean = { false },
    private val onExecute: (actionId: String) -> Boolean,
) {
    private val activePressedKeys = mutableSetOf<LogicalKey>()
    private val lastRepeatTimeMs = mutableMapOf<LogicalKey, Long>()

    fun clearPressedKeys() {
        activePressedKeys.clear()
        lastRepeatTimeMs.clear()
    }

    fun dispatch(event: KeyEvent): Boolean {
        if (isCaptureModeActive()) return false
        val binding = normalizeKeyEvent(event, isMacOs = isMacOs)
        return dispatchNormalized(type = event.type, binding = binding)
    }

    internal fun dispatchNormalized(
        type: KeyEventType,
        binding: KeyBinding?,
    ): Boolean {
        if (isCaptureModeActive() || binding == null) return false
        return when (type) {
            KeyEventType.KeyUp -> {
                activePressedKeys.remove(binding.key)
                lastRepeatTimeMs.remove(binding.key)
                false
            }
            KeyEventType.KeyDown -> handleKeyDown(binding)
            else -> false
        }
    }

    private fun handleKeyDown(binding: KeyBinding): Boolean {
        val blocked = isBlockedByTextInput(binding) || isBlockedByKeyboardNav(binding)
        val matchedAction = if (blocked) null else selectBestAction(binding)
        return if (matchedAction == null) {
            false
        } else {
            executeWithRepeatPolicy(binding.key, matchedAction)
        }
    }

    private fun isBlockedByKeyboardNav(binding: KeyBinding): Boolean {
        if (!isKeyboardNavActive()) return false
        return !binding.hasPrimaryOrAltModifier && !binding.shift && binding.key in KEYBOARD_NAV_RESERVED_KEYS
    }

    private fun isBlockedByTextInput(binding: KeyBinding): Boolean {
        if (!isTextInputFocused()) return false
        val isAlwaysAllowedNamed =
            (binding.key as? LogicalKey.Named)?.code in TEXT_INPUT_ALLOWED_NAMED_KEYS
        val isUnmodified = !binding.hasPrimaryOrAltModifier && !isAlwaysAllowedNamed
        val isProtectedEdit = ReservedShortcuts.isNeverInterceptInTextField(binding, isMacOs = isMacOs)
        return isUnmodified || isProtectedEdit
    }

    private fun selectBestAction(binding: KeyBinding): AppAction? {
        val candidates = reverseIndexProvider()[binding].orEmpty()
        if (candidates.isEmpty()) return null

        val activeSet = contextStack.activeContexts.toSet()
        val hasModal = contextStack.hasModalDialog

        return candidates
            .filter { action -> isActionEligibleInContext(action, activeSet, hasModal) }
            .maxByOrNull { action -> contextPriority(action.context) }
    }

    private fun isActionEligibleInContext(
        action: AppAction,
        activeSet: Set<ShortcutContext>,
        hasModal: Boolean,
    ): Boolean =
        if (hasModal) {
            action.context == ShortcutContext.DIALOG_SHEET || action.id in MODAL_SAFE_ACTION_IDS
        } else {
            action.context in activeSet
        }

    private fun executeWithRepeatPolicy(
        key: LogicalKey,
        action: AppAction,
    ): Boolean {
        val isRepeat = !activePressedKeys.add(key)
        val now = clockMs()
        return if (!isRepeat) {
            lastRepeatTimeMs[key] = now
            onExecute(action.id)
        } else {
            if (action.allowRepeat && now - (lastRepeatTimeMs[key] ?: 0L) >= REPEAT_THROTTLE_MS) {
                lastRepeatTimeMs[key] = now
                onExecute(action.id)
            }
            true
        }
    }

    private fun contextPriority(context: ShortcutContext): Int =
        when (context) {
            ShortcutContext.DIALOG_SHEET -> 3
            ShortcutContext.NOW_PLAYING,
            ShortcutContext.QUEUE_PANE,
            ShortcutContext.LIBRARY_SCREEN,
            -> 2
            ShortcutContext.APP_WIDE -> 1
        }
}
