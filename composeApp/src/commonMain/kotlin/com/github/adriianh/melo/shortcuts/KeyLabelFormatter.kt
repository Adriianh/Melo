@file:Suppress("CyclomaticComplexMethod", "FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.shortcuts

import androidx.compose.runtime.Composable
import com.github.adriianh.core.domain.model.shortcuts.KeyBinding
import com.github.adriianh.core.domain.model.shortcuts.LogicalKey
import com.github.adriianh.core.domain.model.shortcuts.NamedKey
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.key_cap_backspace
import com.github.adriianh.melo.resources.key_cap_delete
import com.github.adriianh.melo.resources.key_cap_end
import com.github.adriianh.melo.resources.key_cap_home
import com.github.adriianh.melo.resources.key_cap_page_down
import com.github.adriianh.melo.resources.key_cap_page_up
import com.github.adriianh.melo.resources.key_cap_shift
import com.github.adriianh.melo.resources.key_cap_space
import com.github.adriianh.melo.resources.key_spoken_alt
import com.github.adriianh.melo.resources.key_spoken_arrow_down
import com.github.adriianh.melo.resources.key_spoken_arrow_left
import com.github.adriianh.melo.resources.key_spoken_arrow_right
import com.github.adriianh.melo.resources.key_spoken_arrow_up
import com.github.adriianh.melo.resources.key_spoken_backspace
import com.github.adriianh.melo.resources.key_spoken_comma
import com.github.adriianh.melo.resources.key_spoken_command
import com.github.adriianh.melo.resources.key_spoken_control
import com.github.adriianh.melo.resources.key_spoken_delete
import com.github.adriianh.melo.resources.key_spoken_end
import com.github.adriianh.melo.resources.key_spoken_enter
import com.github.adriianh.melo.resources.key_spoken_escape
import com.github.adriianh.melo.resources.key_spoken_home
import com.github.adriianh.melo.resources.key_spoken_joiner
import com.github.adriianh.melo.resources.key_spoken_media_next
import com.github.adriianh.melo.resources.key_spoken_media_play_pause
import com.github.adriianh.melo.resources.key_spoken_media_previous
import com.github.adriianh.melo.resources.key_spoken_media_stop
import com.github.adriianh.melo.resources.key_spoken_minus
import com.github.adriianh.melo.resources.key_spoken_option
import com.github.adriianh.melo.resources.key_spoken_page_down
import com.github.adriianh.melo.resources.key_spoken_page_up
import com.github.adriianh.melo.resources.key_spoken_period
import com.github.adriianh.melo.resources.key_spoken_plus
import com.github.adriianh.melo.resources.key_spoken_question
import com.github.adriianh.melo.resources.key_spoken_shift
import com.github.adriianh.melo.resources.key_spoken_slash
import com.github.adriianh.melo.resources.key_spoken_space
import com.github.adriianh.melo.resources.key_spoken_tab
import org.jetbrains.compose.resources.stringResource

/**
 * Locale-agnostic key cap & screen-reader labels loaded from Compose string resources so any
 * future language (fr, pt, de, ja, etc.) localizes automatically without code changes.
 */
data class KeyLabels(
    val capShift: String,
    val capSpace: String,
    val capBackspace: String,
    val capDelete: String,
    val capHome: String,
    val capEnd: String,
    val capPageUp: String,
    val capPageDown: String,
    val spokenJoiner: String,
    val spokenCommand: String,
    val spokenControl: String,
    val spokenOption: String,
    val spokenAlt: String,
    val spokenShift: String,
    val spokenSpace: String,
    val spokenEnter: String,
    val spokenBackspace: String,
    val spokenDelete: String,
    val spokenEscape: String,
    val spokenTab: String,
    val spokenArrowUp: String,
    val spokenArrowDown: String,
    val spokenArrowLeft: String,
    val spokenArrowRight: String,
    val spokenHome: String,
    val spokenEnd: String,
    val spokenPageUp: String,
    val spokenPageDown: String,
    val spokenPlus: String,
    val spokenMinus: String,
    val spokenSlash: String,
    val spokenQuestion: String,
    val spokenComma: String,
    val spokenPeriod: String,
    val spokenMediaPlayPause: String,
    val spokenMediaNext: String,
    val spokenMediaPrevious: String,
    val spokenMediaStop: String,
) {
    companion object {
        val Default: KeyLabels =
            KeyLabels(
                capShift = "Mayús",
                capSpace = "Espacio",
                capBackspace = "Retroceso",
                capDelete = "Supr",
                capHome = "Inicio",
                capEnd = "Fin",
                capPageUp = "RePág",
                capPageDown = "AvPág",
                spokenJoiner = "más",
                spokenCommand = "Comando",
                spokenControl = "Control",
                spokenOption = "Opción",
                spokenAlt = "Alt",
                spokenShift = "Mayúsculas",
                spokenSpace = "Espacio",
                spokenEnter = "Intro",
                spokenBackspace = "Retroceso",
                spokenDelete = "Suprimir",
                spokenEscape = "Escape",
                spokenTab = "Tabulador",
                spokenArrowUp = "Flecha arriba",
                spokenArrowDown = "Flecha abajo",
                spokenArrowLeft = "Flecha izquierda",
                spokenArrowRight = "Flecha derecha",
                spokenHome = "Inicio",
                spokenEnd = "Fin",
                spokenPageUp = "RePág",
                spokenPageDown = "AvPág",
                spokenPlus = "Más",
                spokenMinus = "Menos",
                spokenSlash = "Barra",
                spokenQuestion = "Interrogación",
                spokenComma = "Coma",
                spokenPeriod = "Punto",
                spokenMediaPlayPause = "Reproducir o pausar",
                spokenMediaNext = "Pista siguiente",
                spokenMediaPrevious = "Pista anterior",
                spokenMediaStop = "Detener",
            )

        val English: KeyLabels =
            KeyLabels(
                capShift = "Shift",
                capSpace = "Space",
                capBackspace = "Backspace",
                capDelete = "Del",
                capHome = "Home",
                capEnd = "End",
                capPageUp = "PgUp",
                capPageDown = "PgDn",
                spokenJoiner = "plus",
                spokenCommand = "Command",
                spokenControl = "Control",
                spokenOption = "Option",
                spokenAlt = "Alt",
                spokenShift = "Shift",
                spokenSpace = "Space",
                spokenEnter = "Enter",
                spokenBackspace = "Backspace",
                spokenDelete = "Delete",
                spokenEscape = "Escape",
                spokenTab = "Tab",
                spokenArrowUp = "Up arrow",
                spokenArrowDown = "Down arrow",
                spokenArrowLeft = "Left arrow",
                spokenArrowRight = "Right arrow",
                spokenHome = "Home",
                spokenEnd = "End",
                spokenPageUp = "Page up",
                spokenPageDown = "Page down",
                spokenPlus = "Plus",
                spokenMinus = "Minus",
                spokenSlash = "Slash",
                spokenQuestion = "Question mark",
                spokenComma = "Comma",
                spokenPeriod = "Period",
                spokenMediaPlayPause = "Play or pause",
                spokenMediaNext = "Next track",
                spokenMediaPrevious = "Previous track",
                spokenMediaStop = "Stop",
            )
    }
}

@Composable
fun rememberKeyLabels(): KeyLabels =
    KeyLabels(
        capShift = stringResource(Res.string.key_cap_shift),
        capSpace = stringResource(Res.string.key_cap_space),
        capBackspace = stringResource(Res.string.key_cap_backspace),
        capDelete = stringResource(Res.string.key_cap_delete),
        capHome = stringResource(Res.string.key_cap_home),
        capEnd = stringResource(Res.string.key_cap_end),
        capPageUp = stringResource(Res.string.key_cap_page_up),
        capPageDown = stringResource(Res.string.key_cap_page_down),
        spokenJoiner = stringResource(Res.string.key_spoken_joiner),
        spokenCommand = stringResource(Res.string.key_spoken_command),
        spokenControl = stringResource(Res.string.key_spoken_control),
        spokenOption = stringResource(Res.string.key_spoken_option),
        spokenAlt = stringResource(Res.string.key_spoken_alt),
        spokenShift = stringResource(Res.string.key_spoken_shift),
        spokenSpace = stringResource(Res.string.key_spoken_space),
        spokenEnter = stringResource(Res.string.key_spoken_enter),
        spokenBackspace = stringResource(Res.string.key_spoken_backspace),
        spokenDelete = stringResource(Res.string.key_spoken_delete),
        spokenEscape = stringResource(Res.string.key_spoken_escape),
        spokenTab = stringResource(Res.string.key_spoken_tab),
        spokenArrowUp = stringResource(Res.string.key_spoken_arrow_up),
        spokenArrowDown = stringResource(Res.string.key_spoken_arrow_down),
        spokenArrowLeft = stringResource(Res.string.key_spoken_arrow_left),
        spokenArrowRight = stringResource(Res.string.key_spoken_arrow_right),
        spokenHome = stringResource(Res.string.key_spoken_home),
        spokenEnd = stringResource(Res.string.key_spoken_end),
        spokenPageUp = stringResource(Res.string.key_spoken_page_up),
        spokenPageDown = stringResource(Res.string.key_spoken_page_down),
        spokenPlus = stringResource(Res.string.key_spoken_plus),
        spokenMinus = stringResource(Res.string.key_spoken_minus),
        spokenSlash = stringResource(Res.string.key_spoken_slash),
        spokenQuestion = stringResource(Res.string.key_spoken_question),
        spokenComma = stringResource(Res.string.key_spoken_comma),
        spokenPeriod = stringResource(Res.string.key_spoken_period),
        spokenMediaPlayPause = stringResource(Res.string.key_spoken_media_play_pause),
        spokenMediaNext = stringResource(Res.string.key_spoken_media_next),
        spokenMediaPrevious = stringResource(Res.string.key_spoken_media_previous),
        spokenMediaStop = stringResource(Res.string.key_spoken_media_stop),
    )

object KeyLabelFormatter {
    fun keyCapTokens(
        binding: KeyBinding,
        isMacOs: Boolean,
        labels: KeyLabels = KeyLabels.Default,
    ): List<String> =
        buildList {
            if (binding.mod) add(if (isMacOs) "⌘" else "Ctrl")
            if (binding.ctrl) add(if (isMacOs) "⌃" else "Ctrl")
            if (binding.alt) add(if (isMacOs) "⌥" else "Alt")
            if (binding.shift) add(if (isMacOs) "⇧" else labels.capShift)
            add(keyToken(binding.key, labels))
        }

    fun heldModifierTokens(
        held: HeldModifiers,
        isMacOs: Boolean,
        labels: KeyLabels = KeyLabels.Default,
    ): List<String> =
        buildList {
            if (held.mod) add(if (isMacOs) "⌘" else "Ctrl")
            if (held.ctrl) add(if (isMacOs) "⌃" else "Ctrl")
            if (held.alt) add(if (isMacOs) "⌥" else "Alt")
            if (held.shift) add(if (isMacOs) "⇧" else labels.capShift)
        }

    /**
     * Compact inline format used in legacy labels and search matching (e.g. "⌘K" on macOS, "Ctrl+K" elsewhere).
     */
    fun compactShortcutLabel(
        binding: KeyBinding,
        isMacOs: Boolean,
        labels: KeyLabels = KeyLabels.Default,
    ): String {
        val tokens = keyCapTokens(binding, isMacOs = isMacOs, labels = labels)
        return if (isMacOs && tokens.size >= 2 && tokens.first() == "⌘") {
            tokens.joinToString(separator = "")
        } else {
            tokens.joinToString(separator = "+")
        }
    }

    /**
     * Full accessible description read by TalkBack / VoiceOver / desktop screen readers.
     */
    fun spokenDescription(
        binding: KeyBinding,
        isMacOs: Boolean,
        labels: KeyLabels = KeyLabels.Default,
    ): String {
        val parts =
            buildList {
                if (binding.mod) add(if (isMacOs) labels.spokenCommand else labels.spokenControl)
                if (binding.ctrl) add(labels.spokenControl)
                if (binding.alt) add(if (isMacOs) labels.spokenOption else labels.spokenAlt)
                if (binding.shift) add(labels.spokenShift)
                add(spokenKeyName(binding.key, labels))
            }
        return parts.joinToString(separator = " ${labels.spokenJoiner} ")
    }

    fun searchableText(
        binding: KeyBinding,
        isMacOs: Boolean,
        labels: KeyLabels = KeyLabels.Default,
    ): String =
        buildString {
            append(keyCapTokens(binding, isMacOs, labels).joinToString(" "))
            append(' ')
            append(compactShortcutLabel(binding, isMacOs, labels))
            append(' ')
            append(spokenDescription(binding, isMacOs, labels))
        }

    private fun keyToken(
        key: LogicalKey,
        labels: KeyLabels,
    ): String =
        when (key) {
            is LogicalKey.Character -> key.value.uppercase()
            is LogicalKey.Named ->
                when (key.code) {
                    NamedKey.SPACE -> labels.capSpace
                    NamedKey.ENTER -> "↵"
                    NamedKey.BACKSPACE -> labels.capBackspace
                    NamedKey.DELETE -> labels.capDelete
                    NamedKey.ESCAPE -> "Esc"
                    NamedKey.TAB -> "Tab"
                    NamedKey.ARROW_UP -> "↑"
                    NamedKey.ARROW_DOWN -> "↓"
                    NamedKey.ARROW_LEFT -> "←"
                    NamedKey.ARROW_RIGHT -> "→"
                    NamedKey.HOME -> labels.capHome
                    NamedKey.END -> labels.capEnd
                    NamedKey.PAGE_UP -> labels.capPageUp
                    NamedKey.PAGE_DOWN -> labels.capPageDown
                    NamedKey.F1 -> "F1"
                    NamedKey.F2 -> "F2"
                    NamedKey.F3 -> "F3"
                    NamedKey.F4 -> "F4"
                    NamedKey.F5 -> "F5"
                    NamedKey.F6 -> "F6"
                    NamedKey.F7 -> "F7"
                    NamedKey.F8 -> "F8"
                    NamedKey.F9 -> "F9"
                    NamedKey.F10 -> "F10"
                    NamedKey.F11 -> "F11"
                    NamedKey.F12 -> "F12"
                    NamedKey.MEDIA_PLAY_PAUSE -> "⏯"
                    NamedKey.MEDIA_NEXT -> "⏭"
                    NamedKey.MEDIA_PREVIOUS -> "⏮"
                    NamedKey.MEDIA_STOP -> "⏹"
                }
        }

    private fun spokenKeyName(
        key: LogicalKey,
        labels: KeyLabels,
    ): String =
        when (key) {
            is LogicalKey.Character ->
                when (key.value) {
                    "+" -> labels.spokenPlus
                    "-" -> labels.spokenMinus
                    "/" -> labels.spokenSlash
                    "?" -> labels.spokenQuestion
                    "," -> labels.spokenComma
                    "." -> labels.spokenPeriod
                    else -> key.value.uppercase()
                }

            is LogicalKey.Named ->
                when (key.code) {
                    NamedKey.SPACE -> labels.spokenSpace
                    NamedKey.ENTER -> labels.spokenEnter
                    NamedKey.BACKSPACE -> labels.spokenBackspace
                    NamedKey.DELETE -> labels.spokenDelete
                    NamedKey.ESCAPE -> labels.spokenEscape
                    NamedKey.TAB -> labels.spokenTab
                    NamedKey.ARROW_UP -> labels.spokenArrowUp
                    NamedKey.ARROW_DOWN -> labels.spokenArrowDown
                    NamedKey.ARROW_LEFT -> labels.spokenArrowLeft
                    NamedKey.ARROW_RIGHT -> labels.spokenArrowRight
                    NamedKey.HOME -> labels.spokenHome
                    NamedKey.END -> labels.spokenEnd
                    NamedKey.PAGE_UP -> labels.spokenPageUp
                    NamedKey.PAGE_DOWN -> labels.spokenPageDown
                    NamedKey.MEDIA_PLAY_PAUSE -> labels.spokenMediaPlayPause
                    NamedKey.MEDIA_NEXT -> labels.spokenMediaNext
                    NamedKey.MEDIA_PREVIOUS -> labels.spokenMediaPrevious
                    NamedKey.MEDIA_STOP -> labels.spokenMediaStop
                    else -> key.code.name
                }
        }
}
