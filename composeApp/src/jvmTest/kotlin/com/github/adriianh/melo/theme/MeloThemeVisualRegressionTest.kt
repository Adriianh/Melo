@file:Suppress("FunctionNaming", "LongMethod", "TooManyFunctions", "ktlint:standard:function-naming")

package com.github.adriianh.melo.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.AccentSource
import com.github.adriianh.core.domain.model.AppearanceState
import com.github.adriianh.core.domain.model.SurfaceStyle
import com.github.adriianh.melo.util.MeloColors
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.ImageInfo
import java.io.File
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MeloThemeVisualRegressionTest {
    private val goldenDir: File
        get() {
            if (File("src/jvmTest").exists()) {
                return File("src/jvmTest/resources/goldens/theme")
            }
            return File("composeApp/src/jvmTest/resources/goldens/theme")
        }

    private val shouldRecordGoldens: Boolean
        get() =
            System.getProperty("recordGoldens") == "true" ||
                System.getenv("RECORD_GOLDENS") == "true"

    @Test
    fun baselineDarkDefaultGlassMatchesGolden() {
        verifyThemeGolden("baseline_dark_default_glass") {
            MeloTheme(
                accentColor = null,
                isDarkTheme = true,
                reduceTransparency = false,
            ) {
                CanonicalGeometryThemeSample()
            }
        }
    }

    @Test
    fun baselineDarkReduceTransparencyMatchesGolden() {
        verifyThemeGolden("baseline_dark_reduce_transparency") {
            MeloTheme(
                accentColor = null,
                isDarkTheme = true,
                reduceTransparency = true,
            ) {
                CanonicalGeometryThemeSample()
            }
        }
    }

    @Test
    fun baselineDarkCustomAccentMatchesGolden() {
        verifyThemeGolden("baseline_dark_custom_accent") {
            MeloTheme(
                accentColor = Color(0xFFCBA6F7),
                isDarkTheme = true,
                reduceTransparency = false,
            ) {
                CanonicalGeometryThemeSample()
            }
        }
    }

    @Test
    fun appearanceStateDefaultGlassMatchesBaselineGolden() {
        verifyThemeGolden("baseline_dark_default_glass") {
            MeloTheme(
                state = AppearanceState(),
                runtimeAccent = null,
                isDarkTheme = true,
            ) {
                CanonicalGeometryThemeSample()
            }
        }
    }

    @Test
    fun appearanceStateSolidMatchesReduceTransparencyBaselineGolden() {
        verifyThemeGolden("baseline_dark_reduce_transparency") {
            MeloTheme(
                state = AppearanceState(surfaceStyle = SurfaceStyle.SOLID),
                runtimeAccent = null,
                isDarkTheme = true,
            ) {
                CanonicalGeometryThemeSample()
            }
        }
    }

    @Test
    fun appearanceStateFixedAccentMatchesCustomAccentBaselineGolden() {
        verifyThemeGolden("baseline_dark_custom_accent") {
            MeloTheme(
                state = AppearanceState(accentSource = AccentSource.FixedColor(0xFFCBA6F7)),
                runtimeAccent = null,
                isDarkTheme = true,
            ) {
                CanonicalGeometryThemeSample()
            }
        }
    }

    @Test
    fun legacyAndStateDefaultGlassWithTextAreByteIdentical() {
        assertScenesByteIdentical(
            label = "default_glass_text",
            expected = {
                MeloTheme(accentColor = null, isDarkTheme = true, reduceTransparency = false) {
                    CanonicalThemeSample()
                }
            },
            actual = {
                MeloTheme(state = AppearanceState(), runtimeAccent = null, isDarkTheme = true) {
                    CanonicalThemeSample()
                }
            },
        )
    }

    @Test
    fun legacyAndStateReduceTransparencyWithTextAreByteIdentical() {
        assertScenesByteIdentical(
            label = "reduce_transparency_text",
            expected = {
                MeloTheme(accentColor = null, isDarkTheme = true, reduceTransparency = true) {
                    CanonicalThemeSample()
                }
            },
            actual = {
                MeloTheme(
                    state = AppearanceState(surfaceStyle = SurfaceStyle.SOLID),
                    runtimeAccent = null,
                    isDarkTheme = true,
                ) {
                    CanonicalThemeSample()
                }
            },
        )
    }

    @Test
    fun legacyAndStateCustomAccentWithTextAreByteIdentical() {
        assertScenesByteIdentical(
            label = "custom_accent_text",
            expected = {
                MeloTheme(accentColor = Color(0xFFCBA6F7), isDarkTheme = true, reduceTransparency = false) {
                    CanonicalThemeSample()
                }
            },
            actual = {
                MeloTheme(
                    state = AppearanceState(accentSource = AccentSource.FixedColor(0xFFCBA6F7)),
                    runtimeAccent = null,
                    isDarkTheme = true,
                ) {
                    CanonicalThemeSample()
                }
            },
        )
    }

    private fun assertScenesByteIdentical(
        label: String,
        expected: @Composable () -> Unit,
        actual: @Composable () -> Unit,
    ) {
        val expectedPng = renderSceneToPng(width = 720, height = 440, content = expected)
        val actualPng = renderSceneToPng(width = 720, height = 440, content = actual)
        val diffStats = computePixelDiff(expectedPng, actualPng)
        assertEquals(
            0,
            diffStats.diffPixels,
            "Theme equivalence regression in $label: ${diffStats.diffPixels} differing pixels",
        )
        assertEquals(0, diffStats.maxDelta, "Theme equivalence regression in $label: max delta = ${diffStats.maxDelta}")
        assertTrue(
            expectedPng.contentEquals(actualPng),
            "PNG bytes differ for $label despite identical decoded pixels",
        )
    }

    private fun verifyThemeGolden(
        name: String,
        content: @Composable () -> Unit,
    ) {
        val renderedPng = renderSceneToPng(width = 720, height = 440, content = content)
        val goldenFile = File(goldenDir, "$name.png")

        if (shouldRecordGoldens) {
            goldenFile.parentFile?.mkdirs()
            goldenFile.writeBytes(renderedPng)
            assertTrue(goldenFile.exists(), "Failed to write golden $goldenFile")
            return
        }

        assertTrue(
            goldenFile.exists(),
            "Missing golden file: ${goldenFile.absolutePath}. Run with RECORD_GOLDENS=true to record.",
        )

        val expectedPng = goldenFile.readBytes()
        val diffStats = computePixelDiff(expectedPng, renderedPng)
        assertEquals(
            0,
            diffStats.diffPixels,
            "Visual regression in $name: ${diffStats.diffPixels} differing pixels (max channel delta = ${diffStats.maxDelta})",
        )
        assertEquals(
            0,
            diffStats.maxDelta,
            "Visual regression in $name: max channel delta = ${diffStats.maxDelta}",
        )
    }

    private fun renderSceneToPng(
        width: Int,
        height: Int,
        content: @Composable () -> Unit,
    ): ByteArray {
        val scene =
            ImageComposeScene(
                width = width,
                height = height,
                density = Density(2f, 1f),
                content = content,
            )
        return try {
            val image = scene.render(nanoTime = 0L)
            try {
                requireNotNull(image.encodeToData(EncodedImageFormat.PNG)?.bytes) {
                    "Failed to encode rendered Skia image to PNG"
                }
            } finally {
                image.close()
            }
        } finally {
            scene.close()
        }
    }

    private data class PixelDiffStats(
        val diffPixels: Int,
        val maxDelta: Int,
    )

    private fun computePixelDiff(
        expectedPng: ByteArray,
        actualPng: ByteArray,
    ): PixelDiffStats {
        val expectedImg = Image.makeFromEncoded(expectedPng)
        val actualImg = Image.makeFromEncoded(actualPng)
        try {
            assertEquals(expectedImg.width, actualImg.width, "Golden width mismatch")
            assertEquals(expectedImg.height, actualImg.height, "Golden height mismatch")
            val expectedBytes = readRgbaBytes(expectedImg)
            val actualBytes = readRgbaBytes(actualImg)
            var diffPixels = 0
            var maxDelta = 0
            var i = 0
            while (i < expectedBytes.size) {
                val dr = abs((expectedBytes[i].toInt() and 0xFF) - (actualBytes[i].toInt() and 0xFF))
                val dg = abs((expectedBytes[i + 1].toInt() and 0xFF) - (actualBytes[i + 1].toInt() and 0xFF))
                val db = abs((expectedBytes[i + 2].toInt() and 0xFF) - (actualBytes[i + 2].toInt() and 0xFF))
                val da = abs((expectedBytes[i + 3].toInt() and 0xFF) - (actualBytes[i + 3].toInt() and 0xFF))
                val pixelMax = maxOf(dr, dg, db, da)
                if (pixelMax > 0) {
                    diffPixels++
                    if (pixelMax > maxDelta) maxDelta = pixelMax
                }
                i += 4
            }
            return PixelDiffStats(diffPixels = diffPixels, maxDelta = maxDelta)
        } finally {
            expectedImg.close()
            actualImg.close()
        }
    }

    private fun readRgbaBytes(image: Image): ByteArray {
        val info = ImageInfo(image.width, image.height, ColorType.RGBA_8888, ColorAlphaType.PREMUL)
        val bitmap = Bitmap()
        bitmap.allocPixels(info)
        try {
            image.readPixels(bitmap, 0, 0)
            return requireNotNull(bitmap.readPixels(info, info.minRowBytes, 0, 0))
        } finally {
            bitmap.close()
        }
    }
}

@Composable
private fun CanonicalGeometryThemeSample() {
    val colors = MeloColors
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer

    Row(
        modifier =
            Modifier
                .fillMaxSize()
                .background(colors.surface0)
                .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Sidebar token column (pure integer-aligned rectangles for OS-independent Skia goldens)
        Column(
            modifier =
                Modifier
                    .width(96.dp)
                    .fillMaxHeight()
                    .background(colors.glassSurface)
                    .border(1.dp, colors.glassBorder)
                    .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth().height(14.dp).background(primary))
            repeat(3) { index ->
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(16.dp)
                            .background(if (index == 0) primaryContainer else colors.chromePillFill)
                            .border(1.dp, colors.chromePillBorder),
                )
            }
        }

        // Main pane + cards + track row + player bar
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(2) { index ->
                    Column(
                        modifier =
                            Modifier
                                .weight(1f)
                                .background(colors.glassFill)
                                .border(1.dp, colors.border)
                                .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .background(if (index == 0) primary.copy(alpha = 0.45f) else colors.surface2),
                        )
                        Box(modifier = Modifier.fillMaxWidth(0.7f).height(8.dp).background(colors.textPrimary))
                        Box(modifier = Modifier.fillMaxWidth(0.45f).height(6.dp).background(colors.textSecondary))
                    }
                }
            }

            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .background(colors.surface1)
                        .border(1.dp, colors.borderStrong)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.size(20.dp).background(primary))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.width(80.dp).height(8.dp).background(colors.textPrimary))
                    Box(modifier = Modifier.width(36.dp).height(6.dp).background(colors.textMuted))
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .background(colors.playerBarFill)
                        .border(1.dp, colors.playerBarBorder)
                        .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(modifier = Modifier.width(44.dp).height(8.dp).background(colors.textPrimary))
                Box(modifier = Modifier.width(90.dp).height(4.dp).background(primary))
            }
        }
    }
}

@Composable
private fun CanonicalThemeSample() {
    val colors = MeloColors
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer

    Row(
        modifier =
            Modifier
                .fillMaxSize()
                .background(colors.surface0)
                .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Sidebar sample
        Column(
            modifier =
                Modifier
                    .width(96.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.glassSurface)
                    .border(1.dp, colors.glassBorder, RoundedCornerShape(12.dp))
                    .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(primary),
            )
            repeat(3) { index ->
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(16.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (index == 0) primaryContainer else colors.chromePillFill)
                            .border(0.5.dp, colors.chromePillBorder, RoundedCornerShape(6.dp)),
                )
            }
        }

        // Main pane + track rows + player bar
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Card grid sample
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(2) { index ->
                    Column(
                        modifier =
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.glassFill)
                                .border(1.dp, colors.border, RoundedCornerShape(8.dp))
                                .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (index == 0) primary.copy(alpha = 0.45f) else colors.surface2),
                        )
                        Text(
                            text = if (index == 0) "Dos veranos" else "Noche azul",
                            color = colors.textPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Costa Norte",
                            color = colors.textSecondary,
                            fontSize = 8.sp,
                        )
                    }
                }
            }

            // Track row sample
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.surface1)
                        .border(1.dp, colors.borderStrong, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(primary),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Humo azul", color = colors.textPrimary, fontSize = 10.sp)
                    Text(text = "3:42", color = colors.textMuted, fontSize = 8.sp)
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Player bar sample
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.playerBarFill)
                        .border(0.5.dp, colors.playerBarBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(text = "Melo", color = colors.textPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Box(
                    modifier =
                        Modifier
                            .width(90.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(primary),
                )
            }
        }
    }
}
