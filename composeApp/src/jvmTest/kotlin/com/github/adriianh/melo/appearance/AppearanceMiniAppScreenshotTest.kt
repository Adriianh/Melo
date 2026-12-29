@file:Suppress("FunctionNaming", "TooManyFunctions", "ktlint:standard:function-naming")

package com.github.adriianh.melo.appearance

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.unit.Density
import com.github.adriianh.core.domain.model.AccentSource
import com.github.adriianh.core.domain.model.AppearanceContrastMath
import com.github.adriianh.core.domain.model.AppearanceState
import com.github.adriianh.core.domain.model.BackgroundImageConfig
import com.github.adriianh.core.domain.model.BackgroundMode
import com.github.adriianh.core.domain.model.CornerShape
import com.github.adriianh.core.domain.model.MIN_WCAG_AA_CONTRAST
import com.github.adriianh.core.domain.model.SurfaceStyle
import com.github.adriianh.core.domain.model.UiDensity
import com.github.adriianh.melo.theme.MeloTheme
import com.github.adriianh.melo.ui.settings.appearance.MiniApp
import com.github.adriianh.melo.ui.settings.appearance.MiniAppSampleTrack
import com.github.adriianh.melo.ui.settings.appearance.MiniSidebarConfig
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppearanceMiniAppScreenshotTest {
    @Test
    fun miniAppRendersAllBackgroundBySurfaceMatrix() {
        val sampleBitmap = createSolidBitmap(width = 64, height = 64, argb = 0xFF3E2C5E.toInt())
        val renderedHashes = mutableSetOf<Int>()

        for (mode in BackgroundMode.entries) {
            for (surface in SurfaceStyle.entries) {
                val state =
                    AppearanceState(
                        backgroundMode = mode,
                        backgroundImage =
                            BackgroundImageConfig(
                                storedPath = "sample.jpg",
                                meanLuminance = 0.18f,
                            ),
                        surfaceStyle = surface,
                        accentSource = AccentSource.FixedColor(0xFF39D98A),
                    )
                val png =
                    renderPng(width = 360, height = 220, density = Density(2f, 1f)) {
                        MeloTheme(state = state, isDarkTheme = true) {
                            MiniApp(
                                isCompactLayout = false,
                                backgroundBitmap = sampleBitmap,
                                animateOrbs = false,
                                contentDescription = "$mode-$surface",
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                assertTrue(png.size > 1_000, "Rendered PNG unexpectedly empty for $mode/$surface")
                renderedHashes += png.contentHashCode()
            }
        }
        assertTrue(renderedHashes.size >= 10, "Expected visually distinct outputs across background×surface matrix")
    }

    @Test
    fun lightModeRendersDistinctSurfacesAndProtectsDarkBackgroundContrast() {
        val darkBitmap = createSolidBitmap(width = 64, height = 64, argb = 0xFF141820.toInt())
        val surfaceOutputs =
            SurfaceStyle.entries.map { style ->
                val state =
                    AppearanceState(
                        backgroundMode = BackgroundMode.OWN_IMAGE,
                        backgroundImage = BackgroundImageConfig(storedPath = "dark.jpg", meanLuminance = 0.04f),
                        scrimAlpha = 0.25f,
                        surfaceStyle = style,
                        accentSource = AccentSource.FixedColor(0xFFE8C858),
                    )
                assertTrue(
                    state.currentContrastRatio(isDarkTheme = false) >= MIN_WCAG_AA_CONTRAST,
                    "Expected light-mode WCAG AA contrast >= 4.5 for $style",
                )
                renderPng(width = 360, height = 220, density = Density(2f, 1f)) {
                    MeloTheme(state = state, isDarkTheme = false) {
                        MiniApp(
                            isCompactLayout = false,
                            backgroundBitmap = darkBitmap,
                            animateOrbs = false,
                            contentDescription = "light-$style",
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        assertFalse(
            surfaceOutputs[0].contentEquals(surfaceOutputs[1]),
            "Light GLASS and SOLID must render distinctly",
        )
        assertFalse(
            surfaceOutputs[0].contentEquals(surfaceOutputs[2]),
            "Light GLASS and OUTLINE must render distinctly",
        )
        assertFalse(
            surfaceOutputs[1].contentEquals(surfaceOutputs[2]),
            "Light SOLID and OUTLINE must render distinctly",
        )
    }

    @Test
    fun miniAppRendersDistinctCornerShapesAndDensities() {
        val shapeOutputs =
            CornerShape.entries.map { shape ->
                val state =
                    AppearanceState(
                        backgroundMode = BackgroundMode.FIXED_GRADIENT,
                        cornerShape = shape,
                    )
                renderPng(width = 360, height = 220, density = Density(2f, 1f)) {
                    MeloTheme(state = state, isDarkTheme = true) {
                        MiniApp(
                            isCompactLayout = false,
                            contentDescription = "shape-$shape",
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        assertFalse(shapeOutputs[0].contentEquals(shapeOutputs[2]), "STRAIGHT and ROUND shapes must differ")

        val densityOutputs =
            UiDensity.entries.map { density ->
                val state =
                    AppearanceState(
                        backgroundMode = BackgroundMode.DYNAMIC,
                        density = density,
                    )
                renderPng(width = 360, height = 220, density = Density(2f, 1f)) {
                    MeloTheme(state = state, isDarkTheme = true) {
                        MiniApp(
                            isCompactLayout = false,
                            contentDescription = "density-$density",
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        assertFalse(densityOutputs[0].contentEquals(densityOutputs[2]), "COMPACT and COMFORTABLE densities must differ")
    }

    @Test
    fun lightVsDarkImageEnforcesScrimGuardAndChromeContrastInvariance() {
        val whiteBitmap = createSolidBitmap(width = 64, height = 64, argb = 0xFFFFFFFF.toInt())
        val darkBitmap = createSolidBitmap(width = 64, height = 64, argb = 0xFF141820.toInt())

        val lightState =
            AppearanceState(
                backgroundMode = BackgroundMode.OWN_IMAGE,
                backgroundImage = BackgroundImageConfig(storedPath = "white.jpg", meanLuminance = 1.0f),
                scrimAlpha = 0.20f,
            )
        val darkState =
            AppearanceState(
                backgroundMode = BackgroundMode.OWN_IMAGE,
                backgroundImage = BackgroundImageConfig(storedPath = "dark.jpg", meanLuminance = 0.04f),
                scrimAlpha = 0.35f,
            )

        assertTrue(lightState.effectiveGuardedScrimAlpha() >= 0.82f)
        assertTrue(lightState.currentContrastRatio() >= MIN_WCAG_AA_CONTRAST)
        assertTrue(darkState.currentContrastRatio() >= MIN_WCAG_AA_CONTRAST)

        val lightPng =
            renderPng(width = 360, height = 220, density = Density(2f, 1f)) {
                MeloTheme(state = lightState, isDarkTheme = true) {
                    MiniApp(
                        isCompactLayout = false,
                        backgroundBitmap = whiteBitmap,
                        contentDescription = "light-image-guard",
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        val darkPng =
            renderPng(width = 360, height = 220, density = Density(2f, 1f)) {
                MeloTheme(state = darkState, isDarkTheme = true) {
                    MiniApp(
                        isCompactLayout = false,
                        backgroundBitmap = darkBitmap,
                        contentDescription = "dark-image",
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        assertTrue(lightPng.size > 1_000)
        assertTrue(darkPng.size > 1_000)

        // Verify card text contrast meets WCAG AA across all 5 background modes
        for (mode in BackgroundMode.entries) {
            val state =
                AppearanceState(
                    backgroundMode = mode,
                    backgroundImage = BackgroundImageConfig(storedPath = "bright.jpg", meanLuminance = 0.90f),
                )
            assertTrue(
                state.currentContrastRatio() >= MIN_WCAG_AA_CONTRAST,
                "Expected contrast >= 4.5 for mode $mode",
            )
            assertTrue(
                AppearanceContrastMath.contrastRatioFromArgb(0xFFFFFFFF.toInt(), 0xFF1C1C1E.toInt()) >= 14f,
            )
        }
    }

    @Test
    fun compactAndWideLongSpanishAndLargeFontScaleRenderCleanly() {
        val longTracks =
            listOf(
                MiniAppSampleTrack(
                    "Una canción con nombre extremadamente largo en español",
                    "Banda Sinfónica Independiente de la Costa Norte",
                    Color(0xFF39D98A),
                    Color(0xFF143528),
                ),
                MiniAppSampleTrack(
                    "Segundo tema de prueba con acentos áéíóú y ñ",
                    "Artista Invitado",
                    Color(0xFFE8C858),
                    Color(0xFF3B2416),
                ),
            )
        val compactPng =
            renderPng(width = 180, height = 360, density = Density(2f, 1.3f)) {
                MeloTheme(state = AppearanceState(backgroundMode = BackgroundMode.FIXED_GRADIENT), isDarkTheme = true) {
                    MiniApp(
                        isCompactLayout = true,
                        sampleTracks = longTracks,
                        contentDescription = "compact-1.3x",
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        val wideCollapsedPng =
            renderPng(width = 360, height = 220, density = Density(2f, 1.3f)) {
                MeloTheme(state = AppearanceState(backgroundMode = BackgroundMode.DYNAMIC), isDarkTheme = true) {
                    MiniApp(
                        isCompactLayout = false,
                        sidebarConfig =
                            MiniSidebarConfig(
                                collapsed = true,
                                showPlaylistsWhenCollapsed = true,
                                atmosphericGlow = true,
                            ),
                        sampleTracks = longTracks,
                        contentDescription = "wide-1.3x",
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        assertTrue(compactPng.size > 1_000)
        assertTrue(wideCollapsedPng.size > 1_000)
    }

    private fun createSolidBitmap(
        width: Int,
        height: Int,
        argb: Int,
    ): ImageBitmap {
        val bitmap = Bitmap().apply { allocN32Pixels(width, height, true) }
        val paint = Paint().apply { color = argb }
        Canvas(bitmap).use { canvas ->
            canvas.drawRect(Rect.makeWH(width.toFloat(), height.toFloat()), paint)
        }
        paint.close()
        bitmap.setImmutable()
        return bitmap.asComposeImageBitmap()
    }

    private fun renderPng(
        width: Int,
        height: Int,
        density: Density,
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
            try {
                requireNotNull(image.encodeToData(EncodedImageFormat.PNG)?.bytes)
            } finally {
                image.close()
            }
        } finally {
            scene.close()
        }
    }
}
