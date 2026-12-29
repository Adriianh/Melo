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
import com.github.adriianh.melo.theme.MeloTheme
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
        val legacyPaletteLabel = if (isMacOsPlatform()) "⌘K" else "Ctrl+K"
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
