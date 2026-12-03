package com.github.adriianh.melo.ui.stats

import androidx.compose.ui.graphics.Color
import com.github.adriianh.core.domain.model.CurrentStatsDate
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.TimeBucketStat
import com.github.adriianh.melo.ui.stats.charts.BarDatum
import com.github.adriianh.melo.ui.stats.charts.DonutSlice
import com.github.adriianh.melo.ui.stats.charts.HeatmapDatum
import com.github.adriianh.melo.ui.stats.charts.HorizontalBarDatum
import com.github.adriianh.melo.ui.stats.charts.buildBarChartSummary
import com.github.adriianh.melo.ui.stats.charts.buildDonutChartSummary
import com.github.adriianh.melo.ui.stats.charts.buildHeatmapSummary
import com.github.adriianh.melo.ui.stats.charts.buildHorizontalBarsSummary
import com.github.adriianh.melo.ui.wrapped.WrappedPalette
import com.github.adriianh.melo.ui.wrapped.WrappedSummaryConfig
import com.github.adriianh.melo.ui.wrapped.WrappedSummaryPreset
import com.github.adriianh.melo.util.AccentPalette
import com.github.adriianh.melo.util.ColorUtils
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ChartSemanticsTest {
    @Test
    fun barChartSummaryDescribesPeakBucket() {
        val bars =
            listOf(
                BarDatum(label = "O", value = 80f, valueLabel = "80"),
                BarDatum(label = "N", value = 92f, valueLabel = "92", isHighlighted = true),
                BarDatum(label = "D", value = 74f, valueLabel = "74"),
            )
        val summary = buildBarChartSummary(bars, "Empty") { label, value -> "Peak $label: $value h" }
        assertEquals("Peak N: 92 h", summary)
    }

    @Test
    fun donutChartSummaryDescribesTopGenre() {
        val slices =
            listOf(
                DonutSlice("Indie", "34 %", 0.34f, Color.Yellow),
                DonutSlice("Pop", "22 %", 0.22f, Color.Cyan),
            )
        val summary = buildDonutChartSummary(slices, "Empty") { g, p, c -> "$g ($p) of $c" }
        assertEquals("Indie (34 %) of 2", summary)
    }

    @Test
    fun heatmapSummaryDescribesPeakHourAndDay() {
        val cells =
            listOf(
                HeatmapDatum(weekday = 0, twoHourBucket = 5, intensity = 0.3f, valueLabel = "15 min"),
                HeatmapDatum(weekday = 4, twoHourBucket = 11, intensity = 1.0f, valueLabel = "90 min"),
            )
        val weekdays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
        val summary = buildHeatmapSummary(cells, weekdays, "Empty") { d, h, v -> "$d $h ($v)" }
        assertEquals("Fri 22h–24h (90 min)", summary)
    }

    @Test
    fun horizontalBarsSummaryDescribesTopArtist() {
        val items =
            listOf(
                HorizontalBarDatum(1, "Costa Norte", "94 h", 1f, null, Color.Magenta),
                HorizontalBarDatum(2, "Halcyon Bay", "81 h", 0.86f, null, Color.Green),
            )
        val summary = buildHorizontalBarsSummary(items, "Empty") { t, v, c -> "$t $v ($c)" }
        assertEquals("Costa Norte 94 h (2)", summary)
    }

    @Test
    fun wrappedPaletteEnforcesMinimum45ContrastOnEveryCard() {
        val seeds =
            listOf(
                AccentPalette(Color(0xFFFF2D55), Color.White, Color(0xFFFF2D55)),
                AccentPalette(Color(0xFFE5C853), Color.Black, Color(0xFFE5C853)),
                AccentPalette(Color(0xFF1E3A8A), Color.White, Color(0xFF1E3A8A)),
                AccentPalette(Color(0xFF888888), Color.Black, Color(0xFF888888)),
            )
        seeds.forEach { seed ->
            val palette = WrappedPalette.fromSeed(seed)
            palette.allCards().forEach { card ->
                assertTrue(ColorUtils.contrastRatio(card.onSurface, card.gradientTop) >= 4.5f)
                assertTrue(ColorUtils.contrastRatio(card.onSurface, card.gradientBottom) >= 4.5f)
                assertTrue(ColorUtils.contrastRatio(card.accent, card.gradientTop) >= 4.5f)
                assertTrue(ColorUtils.contrastRatio(card.accent, card.gradientBottom) >= 4.5f)
            }
        }
    }

    @Test
    fun wrappedSummaryPresetsAndCustomHuesEnforceMinimum45Contrast() {
        val palette = WrappedPalette.default
        WrappedSummaryPreset.entries.forEach { preset ->
            val card = palette.summaryThemeFor(preset, customHue = 210f, customDark = false)
            assertTrue(ColorUtils.contrastRatio(card.onSurface, card.gradientTop) >= 4.5f)
            assertTrue(ColorUtils.contrastRatio(card.onSurface, card.gradientBottom) >= 4.5f)
            assertTrue(ColorUtils.contrastRatio(card.accent, card.gradientTop) >= 4.5f)
            assertTrue(ColorUtils.contrastRatio(card.accent, card.gradientBottom) >= 4.5f)
        }
        listOf(0f, 60f, 120f, 180f, 240f, 300f).forEach { hue ->
            listOf(false, true).forEach { isDark ->
                val card = WrappedPalette.fromCustomHue(hue, isDark)
                assertTrue(ColorUtils.contrastRatio(card.onSurface, card.gradientTop) >= 4.5f)
                assertTrue(ColorUtils.contrastRatio(card.onSurface, card.gradientBottom) >= 4.5f)
            }
        }
    }

    @Test
    fun wrappedSummaryConfigPreventsDisablingLastActiveSection() {
        val singleOnly =
            WrappedSummaryConfig(
                showCoverArt = false,
                showTopArtists = true,
                showTopSongs = false,
                showMinutes = false,
                showTopGenre = false,
                showPeakHour = false,
                showMonthlyChart = false,
            )
        assertEquals(1, singleOnly.activeSectionCount)
        assertTrue(!singleOnly.canDisable(singleOnly.showTopArtists))
        assertTrue(singleOnly.canDisable(singleOnly.showTopSongs))
    }

    @Test
    fun formatDurationForUnitAvoidsZeroHourTruncation() {
        val fortyFiveMinMs = 45L * 60_000L
        assertEquals("45 min", formatDurationForUnit(fortyFiveMinMs, StatsTimeUnit.AUTO))
        assertEquals("45 min", formatDurationForUnit(fortyFiveMinMs, StatsTimeUnit.MINUTES))
        assertEquals("0.8 h", formatDurationForUnit(fortyFiveMinMs, StatsTimeUnit.HOURS))
        assertEquals("0.1 d", formatDurationForUnit(fortyFiveMinMs, StatsTimeUnit.DAYS))
        assertEquals("2.5 d", formatDurationForUnit(60L * 3_600_000L, StatsTimeUnit.AUTO))
    }

    @Test
    fun buildMonthlyTimelineFillsAllMonthsForPeriod() {
        val singleBucket = listOf(TimeBucketStat("2026-12", 3_600_000L, 5))
        val date = CurrentStatsDate(year = 2026, monthNumber = 12)

        val yearBars = buildMonthlyTimeline(StatsPeriod.Year(2026), singleBucket, date)
        assertEquals(12, yearBars.size)
        assertEquals("2026-01", yearBars.first().bucketKey)
        assertEquals(0L, yearBars.first().totalMs)
        assertEquals(3_600_000L, yearBars.last().totalMs)

        val sixMonthBars = buildMonthlyTimeline(StatsPeriod.Last6Months, singleBucket, date)
        assertEquals(6, sixMonthBars.size)
        assertEquals("2026-07", sixMonthBars.first().bucketKey)
        assertEquals("2026-12", sixMonthBars.last().bucketKey)
    }
}
