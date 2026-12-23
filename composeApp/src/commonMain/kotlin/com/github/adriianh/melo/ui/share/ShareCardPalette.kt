@file:Suppress("TooManyFunctions")

package com.github.adriianh.melo.ui.share

import androidx.compose.ui.graphics.Color
import com.github.adriianh.core.domain.model.DEFAULT_SHARE_CUSTOM_COLOR_ARGB
import com.github.adriianh.core.domain.model.ShareCardStyle
import com.github.adriianh.melo.ui.wrapped.WrappedColors
import com.github.adriianh.melo.util.AccentColorExtractor
import com.github.adriianh.melo.util.AccentPalette
import com.github.adriianh.melo.util.ColorUtils

object ShareCardPalette {
    private const val MIN_CONTRAST = 4.5f
    private const val BRAND_FALLBACK_HUE = 46f

    fun resolve(
        style: ShareCardStyle,
        coverPalette: AccentPalette,
        dynamicAccent: Color? = null,
        customColor: Color? = null,
    ): ShareCardTheme =
        when (style) {
            ShareCardStyle.COVER -> buildCoverTheme(coverPalette, dynamicAccent)
            ShareCardStyle.DARK -> buildDarkTheme(dynamicAccent)
            ShareCardStyle.MINIMAL -> buildMinimalTheme()
            ShareCardStyle.CUSTOM -> buildCustomTheme(customColor ?: Color(DEFAULT_SHARE_CUSTOM_COLOR_ARGB))
        }

    private fun resolveCoverSeed(
        coverPalette: AccentPalette,
        dynamicAccent: Color?,
    ): Triple<Float, Float, Boolean> {
        val isFallback = coverPalette == AccentColorExtractor.fallback
        val hsl = ColorUtils.rgbToHsl(coverPalette.rawDominant)
        val isMuted = isFallback || hsl[1] < 0.12f
        val dynamicHsl = dynamicAccent?.let { ColorUtils.rgbToHsl(it) }
        val useDynamic = isMuted && dynamicHsl != null && dynamicHsl[1] >= 0.12f
        val hue =
            when {
                useDynamic -> dynamicHsl[0]
                isMuted -> BRAND_FALLBACK_HUE
                else -> hsl[0]
            }
        val saturation =
            when {
                useDynamic -> dynamicHsl[1].coerceIn(0.42f, 0.68f)
                isMuted -> 0.42f
                else -> hsl[1].coerceIn(0.45f, 0.72f)
            }
        return Triple(hue, saturation, isMuted && !useDynamic)
    }

    private fun buildCoverTheme(
        coverPalette: AccentPalette,
        dynamicAccent: Color?,
    ): ShareCardTheme {
        val (baseHue, bgSaturation, useMutedAccentSat) = resolveCoverSeed(coverPalette, dynamicAccent)

        val top = ColorUtils.hslToRgb(hue = baseHue, saturation = bgSaturation, lightness = 0.25f)
        val mid =
            ColorUtils.hslToRgb(
                hue = (baseHue + 6f) % 360f,
                saturation = (bgSaturation + 0.05f).coerceAtMost(0.76f),
                lightness = 0.16f,
            )
        val bottom =
            ColorUtils.hslToRgb(
                hue = (baseHue + 12f) % 360f,
                saturation = (bgSaturation + 0.08f).coerceAtMost(0.78f),
                lightness = 0.08f,
            )
        val accentRaw =
            ColorUtils.hslToRgb(
                hue = baseHue,
                saturation = if (useMutedAccentSat) 0.74f else 0.82f,
                lightness = 0.78f,
            )
        val accent = ensureDualContrast(accentRaw, top, bottom)
        val onAccent = pickBestOnColor(accent)
        val onSurface = ensureDualContrast(Color.White, top, bottom)
        val onSurfaceSecondary = ensureDualContrast(Color.White.copy(alpha = 0.84f), top, bottom)
        val onSurfaceMuted = ensureDualContrast(Color(0xFFD0CCE0), top, bottom)

        return ShareCardTheme(
            gradientTop = top,
            gradientMid = mid,
            gradientBottom = bottom,
            glowColor = accent.copy(alpha = 0.28f),
            onSurface = onSurface,
            onSurfaceSecondary = onSurfaceSecondary,
            onSurfaceMuted = onSurfaceMuted,
            accent = accent,
            onAccent = onAccent,
            cardSurface = Color.White.copy(alpha = 0.10f),
            barTrack = Color.White.copy(alpha = 0.14f),
            border = Color.White.copy(alpha = 0.14f),
            isLight = false,
        )
    }

    private fun buildDarkTheme(dynamicAccent: Color?): ShareCardTheme {
        val top = Color(0xFF21201D)
        val mid = Color(0xFF171614)
        val bottom = Color(0xFF0E0D0C)
        val accent = ensureDualContrast(dynamicAccent ?: WrappedColors.AccentYellow, top, bottom)
        val onAccent = pickBestOnColor(accent)
        return ShareCardTheme(
            gradientTop = top,
            gradientMid = mid,
            gradientBottom = bottom,
            glowColor = accent.copy(alpha = 0.16f),
            onSurface = ensureDualContrast(WrappedColors.TextPrimary, top, bottom),
            onSurfaceSecondary = ensureDualContrast(WrappedColors.TextSecondary, top, bottom),
            onSurfaceMuted = ensureDualContrast(WrappedColors.TextTertiary, top, bottom),
            accent = accent,
            onAccent = onAccent,
            cardSurface = Color.White.copy(alpha = 0.07f),
            barTrack = Color.White.copy(alpha = 0.12f),
            border = WrappedColors.BorderSubtle,
            isLight = false,
        )
    }

    private fun buildMinimalTheme(): ShareCardTheme {
        val top = Color(0xFFF8F5EE)
        val mid = Color(0xFFF2ECE0)
        val bottom = Color(0xFFE9E1D1)
        val onSurface = ensureDualContrast(Color(0xFF1A1917), top, bottom)
        val onSurfaceSecondary = ensureDualContrast(Color(0xFF47433B), top, bottom)
        val onSurfaceMuted = ensureDualContrast(Color(0xFF666156), top, bottom)
        val accent = ensureDualContrast(Color(0xFF2B2720), top, bottom)
        return ShareCardTheme(
            gradientTop = top,
            gradientMid = mid,
            gradientBottom = bottom,
            glowColor = Color(0x14B89B5E),
            onSurface = onSurface,
            onSurfaceSecondary = onSurfaceSecondary,
            onSurfaceMuted = onSurfaceMuted,
            accent = accent,
            onAccent = Color(0xFFF8F5EE),
            cardSurface = Color.Black.copy(alpha = 0.055f),
            barTrack = Color.Black.copy(alpha = 0.10f),
            border = Color.Black.copy(alpha = 0.13f),
            isLight = true,
        )
    }

    private fun buildCustomTheme(seed: Color): ShareCardTheme {
        val opaque = seed.copy(alpha = 1f)
        val hsl = ColorUtils.rgbToHsl(opaque)
        val blackContrast = ColorUtils.contrastRatio(Color.Black, opaque)
        val whiteContrast = ColorUtils.contrastRatio(Color.White, opaque)
        val isLightCard = blackContrast >= MIN_CONTRAST && blackContrast >= whiteContrast
        return if (isLightCard) {
            buildLightCustomTheme(hue = hsl[0], saturation = hsl[1], lightness = hsl[2])
        } else {
            buildDarkCustomTheme(hue = hsl[0], saturation = hsl[1], lightness = hsl[2])
        }
    }

    private fun buildLightCustomTheme(
        hue: Float,
        saturation: Float,
        lightness: Float,
    ): ShareCardTheme {
        val safeLightness = ensureBrightLightness(hue, saturation, lightness.coerceIn(0.60f, 0.94f))
        val top = ColorUtils.hslToRgb(hue = hue, saturation = saturation, lightness = safeLightness)
        val mid =
            ColorUtils.hslToRgb(
                hue = (hue + 8f) % 360f,
                saturation = saturation,
                lightness = (safeLightness - 0.04f).coerceAtLeast(0.54f),
            )
        val bottom =
            ColorUtils.hslToRgb(
                hue = (hue + 16f) % 360f,
                saturation = (saturation + 0.04f).coerceAtMost(0.92f),
                lightness = (safeLightness - 0.08f).coerceAtLeast(0.50f),
            )
        val onSurface = ensureDualContrast(Color(0xFF14110B), top, bottom)
        val onSurfaceSecondary = ensureDualContrast(Color(0xFF2D271C), top, bottom)
        val onSurfaceMuted = ensureDualContrast(Color(0xFF474033), top, bottom)
        val accentRaw =
            if (saturation < 0.12f) {
                Color(0xFF24211B)
            } else {
                ColorUtils.hslToRgb(hue = hue, saturation = saturation.coerceIn(0.55f, 0.90f), lightness = 0.24f)
            }
        val accent = ensureDualContrast(accentRaw, top, bottom)
        return ShareCardTheme(
            gradientTop = top,
            gradientMid = mid,
            gradientBottom = bottom,
            glowColor = Color.White.copy(alpha = 0.28f),
            onSurface = onSurface,
            onSurfaceSecondary = onSurfaceSecondary,
            onSurfaceMuted = onSurfaceMuted,
            accent = accent,
            onAccent = pickBestOnColor(accent),
            cardSurface = Color.Black.copy(alpha = 0.08f),
            barTrack = Color.Black.copy(alpha = 0.13f),
            border = Color.Black.copy(alpha = 0.15f),
            isLight = true,
        )
    }

    private fun buildDarkCustomTheme(
        hue: Float,
        saturation: Float,
        lightness: Float,
    ): ShareCardTheme {
        val bgSat = saturation.coerceAtMost(0.84f)
        val topL =
            ensureDarkLightness(
                hue = hue,
                saturation = bgSat,
                initialLightness = lightness.coerceIn(0.14f, 0.34f),
            )
        val top = ColorUtils.hslToRgb(hue = hue, saturation = bgSat, lightness = topL)
        val mid =
            ColorUtils.hslToRgb(
                hue = (hue + 7f) % 360f,
                saturation = (bgSat + 0.04f).coerceAtMost(0.86f),
                lightness = (topL * 0.68f).coerceIn(0.10f, 0.23f),
            )
        val bottom =
            ColorUtils.hslToRgb(
                hue = (hue + 14f) % 360f,
                saturation = (bgSat + 0.06f).coerceAtMost(0.88f),
                lightness = (topL * 0.38f).coerceIn(0.06f, 0.14f),
            )
        val accentRaw =
            if (saturation < 0.10f) {
                Color(0xFFEAE5DC)
            } else {
                ColorUtils.hslToRgb(hue = hue, saturation = saturation.coerceIn(0.68f, 0.92f), lightness = 0.76f)
            }
        val accent = ensureDualContrast(accentRaw, top, bottom)
        return ShareCardTheme(
            gradientTop = top,
            gradientMid = mid,
            gradientBottom = bottom,
            glowColor = accent.copy(alpha = 0.28f),
            onSurface = ensureDualContrast(Color.White, top, bottom),
            onSurfaceSecondary = ensureDualContrast(Color.White.copy(alpha = 0.86f), top, bottom),
            onSurfaceMuted = ensureDualContrast(Color(0xFFD5D1E2), top, bottom),
            accent = accent,
            onAccent = pickBestOnColor(accent),
            cardSurface = Color.White.copy(alpha = 0.10f),
            barTrack = Color.White.copy(alpha = 0.15f),
            border = Color.White.copy(alpha = 0.15f),
            isLight = false,
        )
    }

    private fun ensureDarkLightness(
        hue: Float,
        saturation: Float,
        initialLightness: Float,
    ): Float {
        var lightness = initialLightness
        var candidate = ColorUtils.hslToRgb(hue = hue, saturation = saturation, lightness = lightness)
        while (ColorUtils.contrastRatio(Color.White, candidate) < MIN_CONTRAST + 1.5f && lightness > 0.08f) {
            lightness -= 0.03f
            candidate = ColorUtils.hslToRgb(hue = hue, saturation = saturation, lightness = lightness)
        }
        return lightness
    }

    private fun ensureBrightLightness(
        hue: Float,
        saturation: Float,
        initialLightness: Float,
    ): Float {
        var lightness = initialLightness
        var candidate = ColorUtils.hslToRgb(hue = hue, saturation = saturation, lightness = lightness)
        while (ColorUtils.contrastRatio(Color.Black, candidate) < MIN_CONTRAST + 0.8f && lightness < 0.90f) {
            lightness += 0.04f
            candidate = ColorUtils.hslToRgb(hue = hue, saturation = saturation, lightness = lightness)
        }
        return lightness
    }

    private fun pickBestOnColor(background: Color): Color {
        val dark = Color(0xFF141311)
        val light = Color(0xFFFAF8F4)
        return if (ColorUtils.contrastRatio(dark, background) >= ColorUtils.contrastRatio(light, background)) {
            dark
        } else {
            light
        }
    }

    private fun ensureDualContrast(
        foreground: Color,
        bgA: Color,
        bgB: Color,
    ): Color {
        val opaque = foreground.copy(alpha = 1f)
        val first = ColorUtils.ensureContrast(opaque, bgA, minContrast = MIN_CONTRAST)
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

internal fun parseShareHexColor(raw: String): Long? =
    raw
        .trim()
        .removePrefix("#")
        .uppercase()
        .takeIf { it.length == 6 && it.all { ch -> ch in '0'..'9' || ch in 'A'..'F' } }
        ?.toLongOrNull(16)
        ?.let { 0xFF000000L or it }

internal fun formatShareHexColor(argb: Long): String {
    val rgb = (argb and 0xFFFFFFL).toString(16).uppercase().padStart(6, '0')
    return "#$rgb"
}
