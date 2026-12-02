@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.stats.charts

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.github.adriianh.melo.util.MeloColors

private val sampleDonutSlices =
    listOf(
        DonutSlice(label = "Rock", valueLabel = "45 %", fraction = 0.45f, color = Color(0xFFE5C853)),
        DonutSlice(label = "Pop", valueLabel = "30 %", fraction = 0.30f, color = Color(0xFFF43F7A)),
        DonutSlice(label = "Indie", valueLabel = "15 %", fraction = 0.15f, color = Color(0xFF3B82F6)),
        DonutSlice(label = "Otros", valueLabel = "10 %", fraction = 0.10f, color = Color(0xFF10B981)),
    )

private val sampleBarData =
    listOf(
        BarDatum(label = "Ene", value = 30f, valueLabel = "30h"),
        BarDatum(label = "Feb", value = 45f, valueLabel = "45h"),
        BarDatum(label = "Mar", value = 90f, valueLabel = "90h", isHighlighted = true),
        BarDatum(label = "Abr", value = 60f, valueLabel = "60h"),
        BarDatum(label = "May", value = 75f, valueLabel = "75h"),
        BarDatum(label = "Jun", value = 40f, valueLabel = "40h"),
    )

private val sampleHeatmapCells =
    buildList {
        for (day in 0..6) {
            for (bucket in 0..11) {
                val intensity =
                    if ((day in 1..5) && (bucket in 4..9)) {
                        ((day + bucket) % 5 + 1) * 0.18f
                    } else {
                        0f
                    }
                add(
                    HeatmapDatum(
                        weekday = day,
                        twoHourBucket = bucket,
                        intensity = intensity,
                        valueLabel = "${(intensity * 100).toInt()} min",
                    ),
                )
            }
        }
    }

private val sampleHorizontalBars =
    listOf(
        HorizontalBarDatum(
            rank = 1,
            title = "Radiohead",
            valueLabel = "120h",
            fraction = 1.0f,
            artworkUrl = null,
            fallbackColor = Color(0xFFE5C853),
        ),
        HorizontalBarDatum(
            rank = 2,
            title = "The Beatles",
            valueLabel = "85h",
            fraction = 0.7f,
            artworkUrl = null,
            fallbackColor = Color(0xFF38BDF8),
        ),
        HorizontalBarDatum(
            rank = 3,
            title = "Pink Floyd",
            valueLabel = "64h",
            fraction = 0.53f,
            artworkUrl = null,
            fallbackColor = Color(0xFFF472B6),
        ),
        HorizontalBarDatum(
            rank = 4,
            title = "Daft Punk",
            valueLabel = "42h",
            fraction = 0.35f,
            artworkUrl = null,
            fallbackColor = Color(0xFF34D399),
        ),
        HorizontalBarDatum(
            rank = 5,
            title = "Arctic Monkeys",
            valueLabel = "30h",
            fraction = 0.25f,
            artworkUrl = null,
            fallbackColor = Color(0xFFA78BFA),
        ),
    )

@Preview(widthDp = 420)
@Composable
private fun DonutChartHorizontalPreview() {
    Surface(color = MeloColors.surface1) {
        Column(modifier = Modifier.padding(16.dp)) {
            DonutChart(
                slices = sampleDonutSlices,
                centerTitle = "Rock",
                centerSubtitle = "45 %",
                labelColor = MeloColors.textPrimary,
                secondaryLabelColor = MeloColors.textSecondary,
                summaryDescription = "Gráfico de dona de géneros musicales",
                horizontalLayout = true,
                reduceMotion = true,
            )
        }
    }
}

@Preview(widthDp = 360)
@Composable
private fun DonutChartVerticalPreview() {
    Surface(color = MeloColors.surface1) {
        Column(modifier = Modifier.padding(16.dp)) {
            DonutChart(
                slices = sampleDonutSlices,
                centerTitle = "Rock",
                centerSubtitle = "45 %",
                labelColor = MeloColors.textPrimary,
                secondaryLabelColor = MeloColors.textSecondary,
                summaryDescription = "Gráfico de dona vertical",
                horizontalLayout = false,
                reduceMotion = true,
            )
        }
    }
}

@Preview(widthDp = 360)
@Composable
private fun DonutChartDataTablePreview() {
    Surface(color = MeloColors.surface1) {
        Column(modifier = Modifier.padding(16.dp)) {
            DonutChart(
                slices = sampleDonutSlices,
                centerTitle = "Rock",
                centerSubtitle = "45 %",
                labelColor = MeloColors.textPrimary,
                secondaryLabelColor = MeloColors.textSecondary,
                summaryDescription = "Tabla de datos de géneros",
                showDataTableFallback = true,
            )
        }
    }
}

@Preview(widthDp = 400)
@Composable
private fun BarChartPreview() {
    Surface(color = MeloColors.surface1) {
        Column(modifier = Modifier.padding(16.dp)) {
            BarChart(
                bars = sampleBarData,
                barColor = Color(0xFF38BDF8).copy(alpha = 0.35f),
                highlightColor = Color(0xFF38BDF8),
                labelColor = MeloColors.textMuted,
                summaryDescription = "Gráfico de barras de escucha por mes",
                showValueLabels = true,
                reduceMotion = true,
            )
        }
    }
}

@Preview(widthDp = 400)
@Composable
private fun BarChartDataTablePreview() {
    Surface(color = MeloColors.surface1) {
        Column(modifier = Modifier.padding(16.dp)) {
            BarChart(
                bars = sampleBarData,
                barColor = Color(0xFF38BDF8).copy(alpha = 0.35f),
                highlightColor = Color(0xFF38BDF8),
                labelColor = MeloColors.textMuted,
                summaryDescription = "Tabla de datos de barras",
                showDataTableFallback = true,
            )
        }
    }
}

@Preview(widthDp = 450)
@Composable
private fun HeatmapGridPreview() {
    Surface(color = MeloColors.surface1) {
        Column(modifier = Modifier.padding(16.dp)) {
            HeatmapGrid(
                cells = sampleHeatmapCells,
                weekdayLabels = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"),
                hourAxisLabels = listOf("0 h", "6 h", "12 h", "24 h"),
                baseCellColor = MeloColors.surface2,
                activeColor = Color(0xFFE5C853),
                labelColor = MeloColors.textMuted,
                summaryDescription = "Mapa de calor de hábitos de escucha",
                reduceMotion = true,
            )
        }
    }
}

@Preview(widthDp = 400)
@Composable
private fun HeatmapGridDataTablePreview() {
    Surface(color = MeloColors.surface1) {
        Column(modifier = Modifier.padding(16.dp)) {
            HeatmapGrid(
                cells = sampleHeatmapCells,
                weekdayLabels = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"),
                hourAxisLabels = listOf("0 h", "6 h", "12 h", "24 h"),
                baseCellColor = MeloColors.surface2,
                activeColor = Color(0xFFE5C853),
                labelColor = MeloColors.textMuted,
                summaryDescription = "Tabla de datos del mapa de calor",
                showDataTableFallback = true,
            )
        }
    }
}

@Preview(widthDp = 400)
@Composable
private fun HorizontalBarsPreview() {
    Surface(color = MeloColors.surface1) {
        Column(modifier = Modifier.padding(16.dp)) {
            HorizontalBars(
                items = sampleHorizontalBars,
                barTrackColor = MeloColors.surface2,
                barFillColor = Color(0xFFE5C853),
                titleColor = MeloColors.textPrimary,
                valueColor = MeloColors.textSecondary,
                summaryDescription = "Artistas principales",
                showRank = true,
                reduceMotion = true,
            )
        }
    }
}

@Preview(widthDp = 400)
@Composable
private fun HorizontalBarsDataTablePreview() {
    Surface(color = MeloColors.surface1) {
        Column(modifier = Modifier.padding(16.dp)) {
            HorizontalBars(
                items = sampleHorizontalBars,
                barTrackColor = MeloColors.surface2,
                barFillColor = Color(0xFFE5C853),
                titleColor = MeloColors.textPrimary,
                valueColor = MeloColors.textSecondary,
                summaryDescription = "Tabla de datos de artistas principales",
                showDataTableFallback = true,
            )
        }
    }
}
