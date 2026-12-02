package com.github.adriianh.melo.ui.stats.charts

import androidx.compose.ui.graphics.Color

data class BarDatum(
    val label: String,
    val value: Float,
    val valueLabel: String,
    val isHighlighted: Boolean = false,
)

data class DonutSlice(
    val label: String,
    val valueLabel: String,
    val fraction: Float,
    val color: Color,
)

data class HeatmapDatum(
    val weekday: Int,
    val twoHourBucket: Int,
    val intensity: Float,
    val valueLabel: String,
)

data class HorizontalBarDatum(
    val rank: Int,
    val title: String,
    val valueLabel: String,
    val fraction: Float,
    val artworkUrl: String?,
    val fallbackColor: Color,
)

fun statsChartPalette(primaryAccent: Color): List<Color> =
    listOf(
        primaryAccent,
        Color(0xFF38BDF8),
        Color(0xFFF472B6),
        Color(0xFF34D399),
        Color(0xFFA78BFA),
        Color(0xFFFB923C),
    )

fun buildBarChartSummary(
    bars: List<BarDatum>,
    emptyText: String,
    peakTemplate: (label: String, valueLabel: String) -> String,
): String {
    val peak = bars.maxByOrNull { it.value }?.takeIf { it.value > 0f } ?: return emptyText
    return peakTemplate(peak.label, peak.valueLabel)
}

fun buildDonutChartSummary(
    slices: List<DonutSlice>,
    emptyText: String,
    topTemplate: (label: String, valueLabel: String, count: Int) -> String,
): String {
    val top = slices.firstOrNull() ?: return emptyText
    return topTemplate(top.label, top.valueLabel, slices.size)
}

fun buildHeatmapSummary(
    cells: List<HeatmapDatum>,
    weekdayLabels: List<String>,
    emptyText: String,
    peakTemplate: (weekday: String, hourRange: String, valueLabel: String) -> String,
): String {
    val peak = cells.maxByOrNull { it.intensity }?.takeIf { it.intensity > 0f } ?: return emptyText
    val dayLabel = weekdayLabels.getOrElse(peak.weekday) { "" }
    val startHour = peak.twoHourBucket * 2
    val endHour = startHour + 2
    return peakTemplate(dayLabel, "${startHour}h–${endHour}h", peak.valueLabel)
}

fun buildHorizontalBarsSummary(
    items: List<HorizontalBarDatum>,
    emptyText: String,
    topTemplate: (title: String, valueLabel: String, count: Int) -> String,
): String {
    val top = items.firstOrNull() ?: return emptyText
    return topTemplate(top.title, top.valueLabel, items.size)
}
