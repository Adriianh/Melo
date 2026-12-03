package com.github.adriianh.melo.ui.stats

import androidx.compose.ui.graphics.Color
import com.github.adriianh.melo.ui.stats.detail.detailPrimaryButtonContentColor
import com.github.adriianh.melo.ui.stats.detail.formatTime12Hour
import com.github.adriianh.melo.ui.stats.detail.resolveDetailHeaderColors
import com.github.adriianh.melo.ui.stats.rankings.buildHighlightedText
import com.github.adriianh.melo.util.ColorUtils
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RankingAccessibilityTest {
    @Test
    fun detailHeaderColorsMeetWcagContrastAcrossTints() {
        val baseSurface = Color(0xFF121212)
        val basePrimary = Color(0xFFF5F5F5)
        val baseSecondary = Color(0xFFB3B3B3)
        val tints =
            listOf(
                Color(0xFF000000),
                Color(0xFFFFFFFF),
                Color(0xFF1DB954),
                Color(0xFFFACC15),
                Color(0xFF7C3AED),
                Color(0xFFEC4899),
                Color(0xFF0EA5E9),
            )

        tints.forEach { tint ->
            val resolved =
                resolveDetailHeaderColors(
                    tint = tint,
                    baseSurface = baseSurface,
                    baseTextPrimary = basePrimary,
                    baseTextSecondary = baseSecondary,
                )
            val titleRatio = ColorUtils.contrastRatio(resolved.titleColor, resolved.headerTopBg)
            val subtitleRatio = ColorUtils.contrastRatio(resolved.subtitleColor, resolved.headerTopBg)
            val accentRatio = ColorUtils.contrastRatio(resolved.accentColor, resolved.headerTopBg)

            assertTrue(titleRatio >= 4.5f, "Title contrast $titleRatio below 4.5 for tint $tint")
            assertTrue(subtitleRatio >= 4.5f, "Subtitle contrast $subtitleRatio below 4.5 for tint $tint")
            assertTrue(accentRatio >= 4.5f, "Accent contrast $accentRatio below 4.5 for tint $tint")
        }
    }

    @Test
    fun primaryButtonContentColorMaintainsReadableContrast() {
        val accents =
            listOf(
                Color(0xFFFACC15),
                Color(0xFFFFFFFF),
                Color(0xFF1E3A8A),
                Color(0xFF7C3AED),
                Color(0xFF111111),
            )
        accents.forEach { accent ->
            val content = detailPrimaryButtonContentColor(accent)
            val ratio = ColorUtils.contrastRatio(content, accent)
            assertTrue(ratio >= 4.5f, "Button content contrast $ratio below 4.5 for accent $accent")
        }
    }

    @Test
    fun highlightedTextMarksCaseInsensitiveMatches() {
        val accent = Color(0xFFFACC15)
        val result = buildHighlightedText("Humo Azul", "azul", accent)
        assertEquals("Humo Azul", result.text)
        assertEquals(1, result.spanStyles.size)
        assertEquals(5, result.spanStyles.first().start)
        assertEquals(9, result.spanStyles.first().end)

        val empty = buildHighlightedText("Humo Azul", "   ", accent)
        assertTrue(empty.spanStyles.isEmpty())

        val noMatch = buildHighlightedText("Humo Azul", "xyz", accent)
        assertTrue(noMatch.spanStyles.isEmpty())
    }

    @Test
    fun formats12HourWallClockTimeCorrectly() {
        assertEquals("12:05 am", formatTime12Hour(0, 5))
        assertEquals("5:00 am", formatTime12Hour(5, 0))
        assertEquals("12:30 pm", formatTime12Hour(12, 30))
        assertEquals("11:42 pm", formatTime12Hour(23, 42))
    }
}
