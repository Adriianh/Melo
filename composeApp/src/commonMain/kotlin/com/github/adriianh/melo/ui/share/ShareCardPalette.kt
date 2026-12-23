package com.github.adriianh.melo.ui.share

import androidx.compose.ui.graphics.Color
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
    ): ShareCardTheme =
        when (style) {
            ShareCardStyle.COVER -> buildCoverTheme(coverPalette, dynamicAccent)
            ShareCardStyle.DARK -> buildDarkTheme(dynamicAccent)
            ShareCardStyle.MINIMAL -> buildMinimalTheme()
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
