package com.github.adriianh.core.domain.model.shortcuts

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

const val MAX_BINDINGS_PER_ACTION: Int = 2

@Serializable
sealed interface LogicalKey {
    /**
     * Printable single-character logical key (lowercased for ASCII letters, exact symbol for
     * '+', '-', '/', '?', ',', '.', digits, etc.).
     */
    @Serializable
    @SerialName("char")
    data class Character(
        val value: String,
    ) : LogicalKey

    /** Non-printable or named logical key. */
    @Serializable
    @SerialName("named")
    data class Named(
        val code: NamedKey,
    ) : LogicalKey
}

@Serializable
enum class NamedKey {
    SPACE,
    ENTER,
    BACKSPACE,
    DELETE,
    ESCAPE,
    TAB,
    ARROW_UP,
    ARROW_DOWN,
    ARROW_LEFT,
    ARROW_RIGHT,
    HOME,
    END,
    PAGE_UP,
    PAGE_DOWN,
    F1,
    F2,
    F3,
    F4,
    F5,
    F6,
    F7,
    F8,
    F9,
    F10,
    F11,
    F12,
    MEDIA_PLAY_PAUSE,
    MEDIA_NEXT,
    MEDIA_PREVIOUS,
    MEDIA_STOP,
}

@Serializable
data class KeyBinding(
    val key: LogicalKey,
    val mod: Boolean = false,
    val ctrl: Boolean = false,
    val alt: Boolean = false,
    val shift: Boolean = false,
) {
    val hasPrimaryOrAltModifier: Boolean
        get() = mod || ctrl || alt

    companion object {
        fun char(
            value: String,
            mod: Boolean = false,
            ctrl: Boolean = false,
            alt: Boolean = false,
            shift: Boolean = false,
        ): KeyBinding =
            KeyBinding(
                key = LogicalKey.Character(value.lowercase()),
                mod = mod,
                ctrl = ctrl,
                alt = alt,
                shift = shift,
            )

        fun named(
            code: NamedKey,
            mod: Boolean = false,
            ctrl: Boolean = false,
            alt: Boolean = false,
            shift: Boolean = false,
        ): KeyBinding =
            KeyBinding(
                key = LogicalKey.Named(code),
                mod = mod,
                ctrl = ctrl,
                alt = alt,
                shift = shift,
            )
    }
}
