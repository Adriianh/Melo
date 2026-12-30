@file:Suppress("FunctionNaming", "LongMethod", "TooManyFunctions", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.settings.shortcuts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.shortcuts.KeyBinding
import com.github.adriianh.core.domain.model.shortcuts.NamedKey
import com.github.adriianh.core.domain.shortcuts.ActionIds
import com.github.adriianh.core.domain.shortcuts.ReservedReason
import com.github.adriianh.melo.shortcuts.HeldModifiers
import com.github.adriianh.melo.shortcuts.KeyLabels
import com.github.adriianh.melo.theme.MeloTheme
import com.github.adriianh.melo.util.MeloColors

@Preview
@Composable
internal fun PreviewShortcutRowStatesMatrix() {
    MeloTheme(isDarkTheme = true) {
        Column(
            modifier = Modifier.fillMaxWidth().background(MeloColors.surface0).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NormalShortcutRow(
                title = "Reproducir / pausar",
                description = "Inicia o detiene la canción actual",
                bindings = listOf(KeyBinding.named(NamedKey.SPACE), KeyBinding.char("k")),
                isCustomized = false,
                editable = true,
                isMacOs = false,
                keyLabels = KeyLabels.Default,
                onStartCapture = {},
                onReset = {},
            )
            NormalShortcutRow(
                title = "Silenciar",
                description = "Activa o desactiva el sonido",
                bindings = listOf(KeyBinding.char("m", mod = true, shift = true)),
                isCustomized = true,
                editable = true,
                isMacOs = false,
                keyLabels = KeyLabels.Default,
                onStartCapture = {},
                onReset = {},
            )
            NormalShortcutRow(
                title = "Repetir",
                description = "Cambia entre no repetir, cola y canción",
                bindings = emptyList(),
                isCustomized = false,
                editable = true,
                isMacOs = false,
                keyLabels = KeyLabels.Default,
                onStartCapture = {},
                onReset = {},
            )
            InPlaceCapturingCard(
                title = "Silenciar",
                state = CaptureState.Capturing(ActionIds.PLAYER_MUTE, 0, HeldModifiers(mod = true, shift = true)),
                isMacOs = false,
                keyLabels = KeyLabels.Default,
                onKeyEvent = { false },
            )
            InPlaceConflictCard(
                title = "Silenciar",
                state =
                    CaptureState.Conflict(
                        actionId = ActionIds.PLAYER_MUTE,
                        slotIndex = 0,
                        candidate = KeyBinding.named(NamedKey.ARROW_RIGHT, mod = true),
                        conflictingActionId = ActionIds.PLAYER_NEXT,
                    ),
                isMacOs = false,
                keyLabels = KeyLabels.Default,
                onKeyEvent = { false },
                onReplace = {},
                onCancel = {},
            )
            InPlaceReservedCard(
                title = "Silenciar",
                state =
                    CaptureState.Reserved(
                        actionId = ActionIds.PLAYER_MUTE,
                        slotIndex = 0,
                        rejectedBinding = KeyBinding.named(NamedKey.TAB),
                        reason = ReservedReason.FOCUS_NAVIGATION,
                    ),
                isMacOs = false,
                keyLabels = KeyLabels.Default,
                onKeyEvent = { false },
            )
        }
    }
}

@Preview
@Composable
internal fun PreviewCompactCaptureSheetBody() {
    MeloTheme(isDarkTheme = true) {
        ShortcutCaptureSheetBody(
            captureState = CaptureState.Capturing(ActionIds.PLAYER_MUTE, 0, HeldModifiers(mod = true, shift = true)),
            actionTitle = "Silenciar",
            announcement = "Capturando atajo para Silenciar",
            isMacOs = false,
            keyLabels = KeyLabels.Default,
            onRemove = {},
            onConfirmReplace = {},
            onDismiss = {},
            modifier = Modifier.background(MeloColors.modalSurface).padding(top = 16.dp),
        )
    }
}
