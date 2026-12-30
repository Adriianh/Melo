@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.shortcuts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.shortcuts.KeyBinding
import com.github.adriianh.core.domain.model.shortcuts.NamedKey
import com.github.adriianh.core.domain.shortcuts.ActionIds
import com.github.adriianh.core.domain.shortcuts.ActionRegistry
import com.github.adriianh.core.domain.shortcuts.KeymapResolver
import com.github.adriianh.core.domain.shortcuts.ReservedReason
import com.github.adriianh.melo.theme.MeloTheme
import com.github.adriianh.melo.ui.components.MeloShortcutTooltipBubble
import com.github.adriianh.melo.ui.settings.shortcuts.ActionGesturePickerBody
import com.github.adriianh.melo.ui.settings.shortcuts.CaptureState
import com.github.adriianh.melo.ui.settings.shortcuts.InPlaceCapturingCard
import com.github.adriianh.melo.ui.settings.shortcuts.InPlaceConflictCard
import com.github.adriianh.melo.ui.settings.shortcuts.InPlaceReservedCard
import com.github.adriianh.melo.ui.settings.shortcuts.NormalShortcutRow
import com.github.adriianh.melo.ui.settings.shortcuts.ShortcutCaptureSheetBody
import com.github.adriianh.melo.ui.shortcuts.ShortcutsHelpSheetBody
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.commandPaletteShortcutLabel
import com.github.adriianh.melo.util.isMacOsPlatform
import com.github.adriianh.melo.util.sidebarToggleShortcutLabel
import org.jetbrains.skia.EncodedImageFormat
import kotlin.test.Test
import kotlin.test.assertTrue

class ShortcutsUiScreenshotTest {
    @Test
    fun group1MigratedShortcutLabelsProduceZeroPixelDiffAgainstLegacyLabels() {
        val legacyPaletteLabel = if (isMacOsPlatform()) "⌘P" else "Ctrl+P"
        val legacySidebarLabel = if (isMacOsPlatform()) "⌘B" else "Ctrl+B"

        val legacyPng =
            renderPng(width = 640, height = 240) {
                MeloTheme(isDarkTheme = true) {
                    MigratedChromeLabelsSample(
                        paletteShortcut = legacyPaletteLabel,
                        sidebarShortcut = legacySidebarLabel,
                    )
                }
            }
        val migratedPng =
            renderPng(width = 640, height = 240) {
                MeloTheme(isDarkTheme = true) {
                    MigratedChromeLabelsSample(
                        paletteShortcut = commandPaletteShortcutLabel(),
                        sidebarShortcut = sidebarToggleShortcutLabel(),
                    )
                }
            }

        assertTrue(
            legacyPng.contentEquals(migratedPng),
            "Group 1 regression: migrated shortcut labels differed from legacy chrome rendering",
        )
    }

    @Test
    fun group3ShortcutRowStatesAndCompactSheetRenderDistinctlyAtDefaultAndLargeFontScale() {
        val normalPng =
            renderPng(width = 760, height = 140) {
                MeloTheme(isDarkTheme = true) {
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
                }
            }
        val customPng =
            renderPng(width = 760, height = 140) {
                MeloTheme(isDarkTheme = true) {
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
                }
            }
        val unassignedPng =
            renderPng(width = 760, height = 140) {
                MeloTheme(isDarkTheme = true) {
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
                }
            }
        val capturingPng =
            renderPng(width = 760, height = 160) {
                MeloTheme(isDarkTheme = true) {
                    InPlaceCapturingCard(
                        title = "Silenciar",
                        state = CaptureState.Capturing(ActionIds.PLAYER_MUTE, 0, HeldModifiers(mod = true, shift = true)),
                        isMacOs = false,
                        keyLabels = KeyLabels.Default,
                        onKeyEvent = { false },
                    )
                }
            }
        val conflictPng =
            renderPng(width = 760, height = 220) {
                MeloTheme(isDarkTheme = true) {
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
                }
            }
        val reservedPng =
            renderPng(width = 760, height = 160) {
                MeloTheme(isDarkTheme = true) {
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
        val compactSheetPng =
            renderPng(width = 420, height = 420) {
                MeloTheme(isDarkTheme = true) {
                    ShortcutCaptureSheetBody(
                        captureState =
                            CaptureState.Capturing(ActionIds.PLAYER_MUTE, 0, HeldModifiers(mod = true, shift = true)),
                        actionTitle = "Silenciar",
                        announcement = "Capturando atajo para Silenciar",
                        isMacOs = false,
                        keyLabels = KeyLabels.Default,
                        onRemove = {},
                        onConfirmReplace = {},
                        onDismiss = {},
                    )
                }
            }
        val largeFontLongNamePng =
            renderPng(width = 760, height = 200, density = Density(2f, 1.3f)) {
                MeloTheme(isDarkTheme = true) {
                    NormalShortcutRow(
                        title = "Mostrar u ocultar las letras sincronizadas con traducción simultánea",
                        description = "Alterna la vista extendida de letras sincronizadas y traducción en pantalla",
                        bindings =
                            listOf(
                                KeyBinding.char("m", mod = true, shift = true),
                                KeyBinding.named(NamedKey.ARROW_RIGHT, mod = true),
                            ),
                        isCustomized = true,
                        editable = true,
                        isMacOs = false,
                        keyLabels = KeyLabels.Default,
                        onStartCapture = {},
                        onReset = {},
                    )
                }
            }

        listOf(
            normalPng,
            customPng,
            unassignedPng,
            capturingPng,
            conflictPng,
            reservedPng,
            compactSheetPng,
            largeFontLongNamePng,
        ).forEach { png ->
            assertTrue(png.size > 1_000, "Expected non-empty rendered PNG")
        }
        assertTrue(!normalPng.contentEquals(customPng), "Normal and customized rows must render distinctly")
        assertTrue(!customPng.contentEquals(unassignedPng), "Custom and unassigned rows must render distinctly")
    }

    @Test
    fun group4TooltipAndTwoColumnHelpSheetRenderCleanly() {
        val tooltipWithKeyPng =
            renderPng(width = 320, height = 80) {
                MeloTheme(isDarkTheme = true) {
                    MeloShortcutTooltipBubble(
                        label = "Siguiente",
                        binding = KeyBinding.named(NamedKey.ARROW_RIGHT, mod = true),
                        isMacOs = false,
                        keyLabels = KeyLabels.Default,
                    )
                }
            }
        val tooltipWithoutKeyPng =
            renderPng(width = 320, height = 80) {
                MeloTheme(isDarkTheme = true) {
                    MeloShortcutTooltipBubble(
                        label = "Siguiente",
                        binding = null,
                        isMacOs = false,
                        keyLabels = KeyLabels.Default,
                    )
                }
            }
        val helpSheetPng =
            renderPng(width = 760, height = 640) {
                MeloTheme(isDarkTheme = true) {
                    ShortcutsHelpSheetBody(
                        keymap = KeymapResolver.resolveAll(null),
                        isCompact = false,
                        isMacOs = false,
                        keyLabels = KeyLabels.Default,
                        canCustomize = true,
                        onCustomize = {},
                        onDismiss = {},
                    )
                }
            }
        val wideThreeColumnHelpSheetPng =
            renderPng(width = 1080, height = 720) {
                MeloTheme(isDarkTheme = true) {
                    ShortcutsHelpSheetBody(
                        keymap = KeymapResolver.resolveAll(null),
                        isCompact = false,
                        isMacOs = false,
                        keyLabels = KeyLabels.Default,
                        canCustomize = true,
                        onCustomize = {},
                        onDismiss = {},
                    )
                }
            }

        assertTrue(tooltipWithKeyPng.size > 500)
        assertTrue(tooltipWithoutKeyPng.size > 500)
        assertTrue(!tooltipWithKeyPng.contentEquals(tooltipWithoutKeyPng))
        assertTrue(helpSheetPng.size > 2_000)
        assertTrue(wideThreeColumnHelpSheetPng.size > 2_000)
        assertTrue(!helpSheetPng.contentEquals(wideThreeColumnHelpSheetPng))

        val gesturePickerPng =
            renderPng(width = 420, height = 640) {
                MeloTheme(isDarkTheme = true) {
                    ActionGesturePickerBody(
                        action = requireNotNull(ActionRegistry.findById(ActionIds.PLAYER_NEXT)),
                        overrides = null,
                        onAssignAvailable = {},
                        onRemoveAssigned = {},
                        onRequestReassign = { _, _ -> },
                    )
                }
            }
        assertTrue(gesturePickerPng.size > 1_000)
    }

    private fun renderPng(
        width: Int,
        height: Int,
        density: Density = Density(2f, 1f),
        content: @Composable () -> Unit,
    ): ByteArray {
        val scene =
            ImageComposeScene(
                width = width,
                height = height,
                density = density,
                content = content,
            )
        return try {
            val image = scene.render(nanoTime = 0L)
            image.use { image ->
                requireNotNull(image.encodeToData(EncodedImageFormat.PNG)?.bytes)
            }
        } finally {
            scene.close()
        }
    }
}

@Composable
private fun MigratedChromeLabelsSample(
    paletteShortcut: String,
    sidebarShortcut: String,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(MeloColors.surface0)
                .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MeloColors.surface1)
                    .border(1.dp, MeloColors.border, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "Buscar", color = MeloColors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(text = paletteShortcut.replace("+", " "), color = MeloColors.textMuted, fontSize = 11.sp)
        }
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MeloColors.surface1)
                    .border(1.dp, MeloColors.border, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "Barra lateral", color = MeloColors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(text = sidebarShortcut, color = MeloColors.textMuted, fontSize = 11.sp)
        }
    }
}
