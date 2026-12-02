@file:Suppress(
    "CyclomaticComplexMethod",
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.stats.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloMotion
import com.github.adriianh.melo.util.MeloType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

private const val HEATMAP_ROWS = 7
private const val HEATMAP_COLS = 12
private const val HEATMAP_ANIM_MS = 300
private const val HEATMAP_STAGGER_MS = 30L
private const val PEAK_PATTERN_THRESHOLD = 0.75f

@Composable
fun HeatmapGrid(
    cells: List<HeatmapDatum>,
    weekdayLabels: List<String>,
    hourAxisLabels: List<String>,
    baseCellColor: Color,
    activeColor: Color,
    labelColor: Color,
    summaryDescription: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    reduceMotion: Boolean = false,
    showDataTableFallback: Boolean = false,
) {
    if (showDataTableFallback) {
        HeatmapDataTable(
            cells = cells,
            weekdayLabels = weekdayLabels,
            labelColor = labelColor,
            summaryDescription = summaryDescription,
            modifier = modifier,
        )
        return
    }

    val effectiveReduceMotion = reduceMotion || rememberPrefersReducedMotion()
    val columnAnimatables =
        remember(effectiveReduceMotion) {
            List(HEATMAP_COLS) { Animatable(if (effectiveReduceMotion) 1f else 0f) }
        }
    val cellLookup = remember(cells) { cells.associateBy { it.weekday to it.twoHourBucket } }

    LaunchedEffect(cells, effectiveReduceMotion) {
        if (effectiveReduceMotion) {
            columnAnimatables.forEach { it.snapTo(1f) }
        } else {
            columnAnimatables.forEachIndexed { col, anim ->
                launch {
                    delay((col * HEATMAP_STAGGER_MS).milliseconds)
                    anim.snapTo(0f)
                    anim.animateTo(
                        targetValue = 1f,
                        animationSpec =
                            tween(
                                durationMillis = HEATMAP_ANIM_MS,
                                easing = MeloMotion.EmphasizedDecelerateEasing,
                            ),
                    )
                }
            }
        }
    }

    val labelWidth = 34.dp
    val labelSpacer = 6.dp
    val cellGap = if (compact) 2.5.dp else 3.5.dp
    val cellHeightDp = if (compact) 15.dp else 18.dp
    val totalGridHeight = cellHeightDp * HEATMAP_ROWS + cellGap * (HEATMAP_ROWS - 1)

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) { contentDescription = summaryDescription },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.width(labelWidth),
                verticalArrangement = Arrangement.spacedBy(cellGap),
            ) {
                for (row in 0 until HEATMAP_ROWS) {
                    Box(
                        modifier = Modifier.height(cellHeightDp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Text(
                            text = weekdayLabels.getOrElse(row) { "" },
                            style = MeloType.labelSmall,
                            color = labelColor,
                            maxLines = 1,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(labelSpacer))
            Canvas(modifier = Modifier.weight(1f).height(totalGridHeight)) {
                val gapPx = cellGap.toPx()
                val cellWidth = ((size.width - gapPx * (HEATMAP_COLS - 1)) / HEATMAP_COLS).coerceAtLeast(4f)
                val cellHeight = ((size.height - gapPx * (HEATMAP_ROWS - 1)) / HEATMAP_ROWS).coerceAtLeast(4f)
                val radiusPx = (cellWidth * 0.22f).coerceIn(2.dp.toPx(), 4.dp.toPx())

                for (row in 0 until HEATMAP_ROWS) {
                    for (col in 0 until HEATMAP_COLS) {
                        val intensity = cellLookup[row to col]?.intensity?.coerceIn(0f, 1f) ?: 0f
                        val colAlpha = columnAnimatables[col].value
                        val scale = 0.82f + 0.18f * colAlpha
                        val scaledW = cellWidth * scale
                        val scaledH = cellHeight * scale
                        val topLeft =
                            Offset(
                                x = col * (cellWidth + gapPx) + (cellWidth - scaledW) / 2f,
                                y = row * (cellHeight + gapPx) + (cellHeight - scaledH) / 2f,
                            )
                        val cellSize = Size(scaledW, scaledH)
                        val fillColor =
                            if (intensity <= 0.01f) {
                                baseCellColor
                            } else {
                                activeColor.copy(alpha = (0.14f + intensity * 0.86f) * colAlpha)
                            }
                        drawRoundRect(
                            color = fillColor,
                            topLeft = topLeft,
                            size = cellSize,
                            cornerRadius = CornerRadius(radiusPx, radiusPx),
                        )
                        // Non-color-only visual indicator for peak intensity cells.
                        if (intensity >= PEAK_PATTERN_THRESHOLD && colAlpha > 0.5f) {
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.45f * colAlpha),
                                topLeft = topLeft,
                                size = cellSize,
                                cornerRadius = CornerRadius(radiusPx, radiusPx),
                                style = Stroke(width = 1.dp.toPx()),
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = labelWidth + labelSpacer),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            hourAxisLabels.forEach { label ->
                Text(
                    text = label,
                    style = MeloType.labelSmall,
                    color = labelColor,
                )
            }
        }
    }
}

@Composable
private fun HeatmapDataTable(
    cells: List<HeatmapDatum>,
    weekdayLabels: List<String>,
    labelColor: Color,
    summaryDescription: String,
    modifier: Modifier = Modifier,
) {
    val activeCells =
        remember(cells) {
            cells
                .filter { it.intensity > 0f }
                .sortedByDescending { it.intensity }
                .take(10)
        }
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .semantics { contentDescription = summaryDescription },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        activeCells.forEachIndexed { index, cell ->
            val day = weekdayLabels.getOrElse(cell.weekday) { "" }
            val startHour = cell.twoHourBucket * 2
            val endHour = startHour + 2
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$day · ${startHour}h–${endHour}h",
                    style = MeloType.body,
                    fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Normal,
                    color = MeloColors.textPrimary,
                )
                Text(
                    text = cell.valueLabel,
                    style = MeloType.body,
                    color = labelColor,
                )
            }
            if (index < activeCells.lastIndex) {
                HorizontalDivider(color = MeloColors.border)
            }
        }
    }
}
