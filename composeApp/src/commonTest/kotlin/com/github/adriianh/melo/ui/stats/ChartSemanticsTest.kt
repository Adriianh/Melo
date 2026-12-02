package com.github.adriianh.melo.ui.stats

import androidx.compose.ui.graphics.Color
import com.github.adriianh.melo.ui.stats.charts.BarDatum
import com.github.adriianh.melo.ui.stats.charts.DonutSlice
import com.github.adriianh.melo.ui.stats.charts.HeatmapDatum
import com.github.adriianh.melo.ui.stats.charts.HorizontalBarDatum
import com.github.adriianh.melo.ui.stats.charts.buildBarChartSummary
import com.github.adriianh.melo.ui.stats.charts.buildDonutChartSummary
import com.github.adriianh.melo.ui.stats.charts.buildHeatmapSummary
import com.github.adriianh.melo.ui.stats.charts.buildHorizontalBarsSummary
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
