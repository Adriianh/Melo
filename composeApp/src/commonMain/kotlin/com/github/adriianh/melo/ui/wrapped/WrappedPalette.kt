package com.github.adriianh.melo.ui.wrapped

import androidx.compose.ui.graphics.Color
import com.github.adriianh.melo.util.AccentColorExtractor
import com.github.adriianh.melo.util.AccentPalette
import com.github.adriianh.melo.util.ColorUtils

data class WrappedCardTheme(
    val gradientTop: Color,
    val gradientBottom: Color,
    val onSurface: Color,
    val onSurfaceSecondary: Color,
    val accent: Color,
    val cardSurface: Color,
)

enum class WrappedSummaryPreset {
    AUTO,
    OBSIDIAN,
    AURORA,
    SUNSET,
    CYBER,
    PAPER,
    CUSTOM,
}

data class WrappedSummaryConfig(
    val showCoverArt: Boolean = true,
    val showTopArtists: Boolean = true,
    val showTopSongs: Boolean = true,
    val showMinutes: Boolean = true,
    val showTopGenre: Boolean = true,
    val showPeakHour: Boolean = true,
    val showMonthlyChart: Boolean = true,
) {
    val hasAnyLists: Boolean
        get() = showTopArtists || showTopSongs

    val hasAnyMetrics: Boolean
        get() = showMinutes || showTopGenre || showPeakHour

    val activeSectionCount: Int
        get() =
            listOf(
                showTopArtists,
                showTopSongs,
                showMinutes,
                showTopGenre,
                showPeakHour,
                showMonthlyChart,
            ).count { it }

    fun canDisable(currentlyEnabled: Boolean): Boolean = !currentlyEnabled || activeSectionCount > 1
}

data class WrappedPalette(
    val intro: WrappedCardTheme,
    val minutes: WrappedCardTheme,
    val topSongs: WrappedCardTheme,
    val peakHour: WrappedCardTheme,
    val genres: WrappedCardTheme,
    val summary: WrappedCardTheme,
) {
    fun allCards(): List<WrappedCardTheme> = listOf(intro, minutes, topSongs, peakHour, genres, summary)

    fun summaryThemeFor(
        preset: WrappedSummaryPreset,
        customHue: Float = 260f,
        customDark: Boolean = false,
    ): WrappedCardTheme =
        when (preset) {
            WrappedSummaryPreset.AUTO -> summary
            WrappedSummaryPreset.OBSIDIAN -> buildObsidianTheme()
            WrappedSummaryPreset.AURORA -> buildDeepCardTheme(bgHue = 166f, accentHue = 158f)
            WrappedSummaryPreset.SUNSET -> buildBrightCardTheme(hueA = 16f, hueB = 344f)
            WrappedSummaryPreset.CYBER -> buildDeepCardTheme(bgHue = 264f, accentHue = 292f)
            WrappedSummaryPreset.PAPER -> buildPaperTheme()
            WrappedSummaryPreset.CUSTOM -> fromCustomHue(hue = customHue, isDark = customDark)
        }

    companion object {
        private const val MIN_CONTRAST = 4.5f

        val default: WrappedPalette = fromSeed(AccentColorExtractor.fallback)

        fun fromSeed(seed: AccentPalette): WrappedPalette {
            val hsl = ColorUtils.rgbToHsl(seed.rawDominant)
            val baseHue = if (hsl[1] < 0.12f) 46f else hsl[0]

            val introTheme = buildBrightCardTheme(hueA = (baseHue + 6f) % 360f, hueB = (baseHue + 328f) % 360f)
            val minutesTheme = buildDeepCardTheme(bgHue = (baseHue + 165f) % 360f, accentHue = (baseHue + 160f) % 360f)
            val topSongsTheme = buildDeepCardTheme(bgHue = (baseHue + 230f) % 360f, accentHue = (baseHue + 6f) % 360f)
            val peakHourTheme = buildDeepCardTheme(bgHue = (baseHue + 195f) % 360f, accentHue = (baseHue + 356f) % 360f)
            val genresTheme = buildDeepCardTheme(bgHue = (baseHue + 115f) % 360f, accentHue = (baseHue + 44f) % 360f)

            return WrappedPalette(
                intro = introTheme,
                minutes = minutesTheme,
                topSongs = topSongsTheme,
                peakHour = peakHourTheme,
                genres = genresTheme,
                summary = introTheme,
            )
        }

        fun fromCustomHue(
            hue: Float,
            isDark: Boolean,
        ): WrappedCardTheme {
            val normalizedHue = ((hue % 360f) + 360f) % 360f
            return if (isDark) {
                buildDeepCardTheme(bgHue = normalizedHue, accentHue = (normalizedHue + 28f) % 360f)
            } else {
                buildBrightCardTheme(hueA = normalizedHue, hueB = (normalizedHue + 34f) % 360f)
            }
        }

        private fun buildObsidianTheme(): WrappedCardTheme {
            val top = Color(0xFF1E1E24)
            val bottom = Color(0xFF0E0E12)
            val onSurface = ensureDualContrast(Color(0xFFF6F6F8), top, bottom)
            val onSurfaceSecondary = ensureDualContrast(Color(0xFFC8CBD4), top, bottom)
            val accent = ensureDualContrast(Color(0xFFF5C451), top, bottom)
            return WrappedCardTheme(
                gradientTop = top,
                gradientBottom = bottom,
                onSurface = onSurface,
                onSurfaceSecondary = onSurfaceSecondary,
                accent = accent,
                cardSurface = Color.White.copy(alpha = 0.08f),
            )
        }

        private fun buildPaperTheme(): WrappedCardTheme {
            val top = Color(0xFFF5EFE3)
            val bottom = Color(0xFFE7DEC9)
            val onSurface = ensureDualContrast(Color(0xFF1A1712), top, bottom)
            val onSurfaceSecondary = ensureDualContrast(Color(0xFF3E382D), top, bottom)
            val accent = ensureDualContrast(Color(0xFF2B2419), top, bottom)
            return WrappedCardTheme(
                gradientTop = top,
                gradientBottom = bottom,
                onSurface = onSurface,
                onSurfaceSecondary = onSurfaceSecondary,
                accent = accent,
                cardSurface = Color.Black.copy(alpha = 0.08f),
            )
        }

        private fun buildBrightCardTheme(
            hueA: Float,
            hueB: Float,
        ): WrappedCardTheme {
            val top = ensureBrightBackground(hue = hueA, saturation = 0.78f, initialLightness = 0.68f)
            val bottom = ensureBrightBackground(hue = hueB, saturation = 0.80f, initialLightness = 0.65f)
            val darkInk = Color(0xFF141108)
            val onSurface = ensureDualContrast(darkInk, top, bottom)
            val onSurfaceSecondary = ensureDualContrast(Color(0xFF231D0F), top, bottom)
            val accent = ensureDualContrast(Color(0xFF1A1508), top, bottom)
            return WrappedCardTheme(
                gradientTop = top,
                gradientBottom = bottom,
                onSurface = onSurface,
                onSurfaceSecondary = onSurfaceSecondary,
                accent = accent,
                cardSurface = Color.Black.copy(alpha = 0.12f),
            )
        }

        private fun ensureBrightBackground(
            hue: Float,
            saturation: Float,
            initialLightness: Float,
        ): Color {
            var lightness = initialLightness
            var candidate = ColorUtils.hslToRgb(hue = hue, saturation = saturation, lightness = lightness)
            while (ColorUtils.contrastRatio(Color.Black, candidate) < MIN_CONTRAST + 0.8f && lightness < 0.88f) {
                lightness += 0.04f
                candidate = ColorUtils.hslToRgb(hue = hue, saturation = saturation, lightness = lightness)
            }
            return candidate
        }

        private fun buildDeepCardTheme(
            bgHue: Float,
            accentHue: Float,
        ): WrappedCardTheme {
            val top = ColorUtils.hslToRgb(hue = bgHue, saturation = 0.52f, lightness = 0.13f)
            val bottom = ColorUtils.hslToRgb(hue = (bgHue + 12f) % 360f, saturation = 0.58f, lightness = 0.08f)
            val rawAccent = ColorUtils.hslToRgb(hue = accentHue, saturation = 0.88f, lightness = 0.64f)
            val onSurface = ensureDualContrast(Color.White, top, bottom)
            val onSurfaceSecondary = ensureDualContrast(Color(0xFFD6E4F0), top, bottom)
            val accent = ensureDualContrast(rawAccent, top, bottom)
            return WrappedCardTheme(
                gradientTop = top,
                gradientBottom = bottom,
                onSurface = onSurface,
                onSurfaceSecondary = onSurfaceSecondary,
                accent = accent,
                cardSurface = Color.White.copy(alpha = 0.08f),
            )
        }

        private fun ensureDualContrast(
            foreground: Color,
            bgA: Color,
            bgB: Color,
        ): Color {
            val first = ColorUtils.ensureContrast(foreground, bgA, minContrast = MIN_CONTRAST)
            val second = ColorUtils.ensureContrast(first, bgB, minContrast = MIN_CONTRAST)
            return if (
                ColorUtils.contrastRatio(second, bgA) >= MIN_CONTRAST &&
                ColorUtils.contrastRatio(second, bgB) >= MIN_CONTRAST
            ) {
                second
            } else {
                val darkContrast =
                    minOf(
                        ColorUtils.contrastRatio(Color.Black, bgA),
                        ColorUtils.contrastRatio(Color.Black, bgB),
                    )
                val lightContrast =
                    minOf(
                        ColorUtils.contrastRatio(Color.White, bgA),
                        ColorUtils.contrastRatio(Color.White, bgB),
                    )
                if (darkContrast >= lightContrast) Color.Black else Color.White
            }
        }
    }
}
