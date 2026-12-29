package com.github.adriianh.core.domain.model

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

private const val SRGB_THRESHOLD = 0.03928f
private const val SRGB_LINEAR_THRESHOLD = 0.0031308f
private const val SRGB_LOW_DIVISOR = 12.92f
private const val SRGB_OFFSET = 0.055f
private const val SRGB_HIGH_DIVISOR = 1.055f
private const val SRGB_GAMMA = 2.4f
private const val LUMA_RED = 0.2126f
private const val LUMA_GREEN = 0.7152f
private const val LUMA_BLUE = 0.0722f
private const val WCAG_OFFSET = 0.05f
private const val MIN_LUMINANCE_EPSILON = 0.0001f
private const val LIGHT_TEXT_LUMINANCE = 0.0056f
private const val LIGHT_SCRIM_SRGB = 0.96f

@Suppress("TooManyFunctions")
object AppearanceContrastMath {
    fun srgbChannelToLinear(channel: Float): Float {
        val clamped = channel.coerceIn(0f, 1f)
        return if (clamped <= SRGB_THRESHOLD) {
            clamped / SRGB_LOW_DIVISOR
        } else {
            ((clamped + SRGB_OFFSET) / SRGB_HIGH_DIVISOR).pow(SRGB_GAMMA)
        }
    }

    fun linearToSrgbChannel(linear: Float): Float {
        val clamped = linear.coerceIn(0f, 1f)
        return if (clamped <= SRGB_LINEAR_THRESHOLD) {
            clamped * SRGB_LOW_DIVISOR
        } else {
            (SRGB_HIGH_DIVISOR * clamped.pow(1f / SRGB_GAMMA)) - SRGB_OFFSET
        }
    }

    fun relativeLuminance(
        red: Float,
        green: Float,
        blue: Float,
    ): Float =
        LUMA_RED * srgbChannelToLinear(red) +
            LUMA_GREEN * srgbChannelToLinear(green) +
            LUMA_BLUE * srgbChannelToLinear(blue)

    fun relativeLuminanceFromArgb(argb: Int): Float {
        val r = ((argb ushr 16) and 0xFF) / 255f
        val g = ((argb ushr 8) and 0xFF) / 255f
        val b = (argb and 0xFF) / 255f
        return relativeLuminance(r, g, b)
    }

    fun meanRelativeLuminance(argbPixels: IntArray): Float {
        if (argbPixels.isEmpty()) return 0f
        var sum = 0.0
        for (pixel in argbPixels) {
            sum += relativeLuminanceFromArgb(pixel).toDouble()
        }
        return (sum / argbPixels.size).toFloat().coerceIn(0f, 1f)
    }

    fun contrastRatio(
        luminanceA: Float,
        luminanceB: Float,
    ): Float {
        val lighter = max(luminanceA, luminanceB).coerceIn(0f, 1f)
        val darker = minOf(luminanceA, luminanceB).coerceIn(0f, 1f)
        return (lighter + WCAG_OFFSET) / (darker + WCAG_OFFSET)
    }

    fun contrastRatioFromArgb(
        foregroundArgb: Int,
        backgroundArgb: Int,
    ): Float =
        contrastRatio(
            relativeLuminanceFromArgb(foregroundArgb),
            relativeLuminanceFromArgb(backgroundArgb),
        )

    fun effectiveScrimmedLuminance(
        imageLuminance: Float,
        scrimAlpha: Float,
    ): Float {
        val clampedLum = imageLuminance.coerceIn(0f, 1f)
        val clampedScrim = scrimAlpha.coerceIn(0f, 1f)
        return (clampedLum * (1f - clampedScrim)).coerceIn(0f, 1f)
    }

    fun minimumScrimForContrast(
        imageLuminance: Float,
        minContrast: Float = MIN_WCAG_AA_CONTRAST,
    ): Float {
        val clampedLum = imageLuminance.coerceIn(0f, 1f)
        val maxEffectiveLuminance = ((1f + WCAG_OFFSET) / minContrast) - WCAG_OFFSET
        if (clampedLum <= maxEffectiveLuminance) {
            return MIN_BACKGROUND_SCRIM
        }
        val rawGuard = 1f - (maxEffectiveLuminance / max(clampedLum, MIN_LUMINANCE_EPSILON))
        val roundedUp = ceil(rawGuard * 100f) / 100f
        return roundedUp.coerceIn(MIN_BACKGROUND_SCRIM, MAX_GUARD_SCRIM)
    }

    fun whiteTextContrastOverScrim(
        imageLuminance: Float,
        scrimAlpha: Float,
    ): Float {
        val effectiveBg = effectiveScrimmedLuminance(imageLuminance, scrimAlpha)
        return contrastRatio(luminanceA = 1f, luminanceB = effectiveBg)
    }

    fun effectiveLightScrimmedLuminance(
        imageLuminance: Float,
        scrimAlpha: Float,
    ): Float {
        val clampedScrim = scrimAlpha.coerceIn(0f, 1f)
        val imgSrgb = linearToSrgbChannel(imageLuminance)
        val blendedSrgb = (imgSrgb * (1f - clampedScrim) + LIGHT_SCRIM_SRGB * clampedScrim).coerceIn(0f, 1f)
        return srgbChannelToLinear(blendedSrgb).coerceIn(0f, 1f)
    }

    fun minimumLightScrimForContrast(
        imageLuminance: Float,
        minContrast: Float = MIN_WCAG_AA_CONTRAST,
    ): Float {
        val minEffectiveLum = (minContrast * (LIGHT_TEXT_LUMINANCE + WCAG_OFFSET)) - WCAG_OFFSET
        val minEffectiveSrgb = linearToSrgbChannel(minEffectiveLum)
        val imgSrgb = linearToSrgbChannel(imageLuminance)
        if (imgSrgb >= minEffectiveSrgb) {
            return MIN_BACKGROUND_SCRIM
        }
        val denom = max(LIGHT_SCRIM_SRGB - imgSrgb, MIN_LUMINANCE_EPSILON)
        val rawGuard = (minEffectiveSrgb - imgSrgb) / denom
        val roundedUp = ceil(rawGuard * 100f) / 100f
        return roundedUp.coerceIn(MIN_BACKGROUND_SCRIM, MAX_GUARD_SCRIM)
    }

    fun darkTextContrastOverLightScrim(
        imageLuminance: Float,
        scrimAlpha: Float,
    ): Float {
        val effectiveBg = effectiveLightScrimmedLuminance(imageLuminance, scrimAlpha)
        return contrastRatio(luminanceA = LIGHT_TEXT_LUMINANCE, luminanceB = effectiveBg)
    }

    fun minimumScrimForTheme(
        imageLuminance: Float,
        isDarkTheme: Boolean,
        minContrast: Float = MIN_WCAG_AA_CONTRAST,
    ): Float =
        if (isDarkTheme) {
            minimumScrimForContrast(imageLuminance, minContrast)
        } else {
            minimumLightScrimForContrast(imageLuminance, minContrast)
        }

    fun textContrastOverScrim(
        imageLuminance: Float,
        scrimAlpha: Float,
        isDarkTheme: Boolean,
    ): Float =
        if (isDarkTheme) {
            whiteTextContrastOverScrim(imageLuminance, scrimAlpha)
        } else {
            darkTextContrastOverLightScrim(imageLuminance, scrimAlpha)
        }

    fun formatContrastRatio(
        ratio: Float,
        useCommaDecimal: Boolean = true,
    ): String {
        val tenths = (ratio.coerceAtLeast(1f) * 10f).roundToInt()
        val whole = tenths / 10
        val frac = tenths % 10
        val sep = if (useCommaDecimal) "," else "."
        return "$whole$sep$frac:1"
    }
}
