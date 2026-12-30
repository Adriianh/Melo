package com.github.adriianh.core.domain.model.shortcuts

import kotlinx.serialization.Serializable

@Serializable
enum class ShortcutCategory {
    PLAYBACK,
    NAVIGATION,
    LIBRARY,
    QUEUE,
    WINDOW,
}

@Serializable
enum class ShortcutContext {
    APP_WIDE,
    NOW_PLAYING,
    QUEUE_PANE,
    LIBRARY_SCREEN,
    DIALOG_SHEET,
}

data class AppAction(
    val id: String,
    val category: ShortcutCategory,
    val context: ShortcutContext,
    val defaultBindings: List<KeyBinding>,
    val allowRepeat: Boolean = false,
    val desktopOnly: Boolean = false,
    val gestureOnly: Boolean = false,
    val editable: Boolean = true,
    val supportedGestureSlots: Set<MobileGestureSlot> = emptySet(),
)
