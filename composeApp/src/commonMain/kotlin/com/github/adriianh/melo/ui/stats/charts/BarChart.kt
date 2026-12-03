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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloMotion
import com.github.adriianh.melo.util.MeloType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

private const val BAR_ANIM_MS = 420
private const val BAR_STAGGER_MS = 40L

@Composable
fun BarChart(
    bars: List<BarDatum>,
    barColor: Color,
    highlightColor: Color,
    labelColor: Color,
    summaryDescription: String,
    modifier: Modifier = Modifier,
    chartHeight: Dp = 156.dp,
    fillAvailableHeight: Boolean = false,
    showValueLabels: Boolean = true,
    reduceMotion: Boolean = false,
    showDataTableFallback: Boolean = false,
    onBarClick: ((Int) -> Unit)? = null,
) {
    if (showDataTableFallback) {
        BarChartDataTable(
            bars = bars,
            labelColor = labelColor,
            highlightColor = highlightColor,
            summaryDescription = summaryDescription,
            modifier = modifier,
        )
        return
    }

    val effectiveReduceMotion = reduceMotion || rememberPrefersReducedMotion()
    val maxValue = remember(bars) { bars.maxOfOrNull { it.value }?.coerceAtLeast(1f) ?: 1f }
    val animatables =
        remember(bars.size, effectiveReduceMotion) {
            List(bars.size) { Animatable(if (effectiveReduceMotion) 1f else 0f) }
        }

    LaunchedEffect(bars, effectiveReduceMotion) {
        if (effectiveReduceMotion) {
            animatables.forEach { it.snapTo(1f) }
        } else {
            animatables.forEachIndexed { index, anim ->
                launch {
                    delay((index * BAR_STAGGER_MS).milliseconds)
                    anim.snapTo(0f)
                    anim.animateTo(
                        targetValue = 1f,
                        animationSpec =
                            tween(
                                durationMillis = BAR_ANIM_MS,
                                easing = MeloMotion.EmphasizedDecelerateEasing,
                            ),
                    )
                }
            }
        }
    }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .then(if (fillAvailableHeight) Modifier.fillMaxHeight() else Modifier)
                .semantics(mergeDescendants = true) { contentDescription = summaryDescription },
    ) {
        if (showValueLabels && bars.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                bars.forEachIndexed { index, bar ->
                    val labelAlpha = animatables.getOrNull(index)?.value ?: 1f
                    Text(
                        text = bar.valueLabel,
                        style = MeloType.labelSmall,
                        fontWeight = if (bar.isHighlighted) FontWeight.Bold else FontWeight.Normal,
                        color = if (bar.isHighlighted) highlightColor else labelColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f).graphicsLayer { alpha = labelAlpha },
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        val baseCanvasModifier =
            if (fillAvailableHeight) {
                Modifier.fillMaxWidth().weight(1f).heightIn(min = chartHeight)
            } else {
                Modifier.fillMaxWidth().height(chartHeight)
            }
        val canvasModifier =
            if (onBarClick != null && bars.isNotEmpty()) {
                baseCanvasModifier.pointerInput(bars.size, onBarClick) {
                    detectTapGestures { offset ->
                        if (size.width > 0) {
                            val ratio = offset.x / size.width.toFloat()
                            val idx = (ratio * bars.size).toInt().coerceIn(0, bars.lastIndex)
                            onBarClick(idx)
                        }
                    }
                }
            } else {
                baseCanvasModifier
            }
        Canvas(modifier = canvasModifier) {
            if (bars.isEmpty()) return@Canvas
            val gapPx = 6.dp.toPx()
            val totalGap = gapPx * (bars.size - 1)
            val barWidth = ((size.width - totalGap) / bars.size).coerceAtLeast(2f)
            val cornerPx = (barWidth * 0.25f).coerceAtMost(8.dp.toPx())
            val minBarPx = 4.dp.toPx()

            bars.forEachIndexed { index, bar ->
                val progress = animatables.getOrNull(index)?.value ?: 1f
                val normalized = (bar.value / maxValue).coerceIn(0f, 1f)
                val targetHeight =
                    if (bar.value > 0f) {
                        (size.height * normalized).coerceAtLeast(minBarPx)
                    } else {
                        2.dp.toPx()
                    }
                val currentHeight = targetHeight * progress
                val left = index * (barWidth + gapPx)
                val top = size.height - currentHeight
                drawRoundRect(
                    color = if (bar.isHighlighted) highlightColor else barColor,
                    topLeft = Offset(left, top),
                    size = Size(barWidth, currentHeight),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                )
                if (bar.isHighlighted && currentHeight > 12.dp.toPx()) {
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.35f),
                        radius = 2.5.dp.toPx(),
                        center = Offset(left + barWidth / 2f, top + 6.dp.toPx()),
                    )
                }
            }
        }

        if (bars.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                bars.forEach { bar ->
                    Text(
                        text = bar.label,
                        style = MeloType.labelSmall,
                        fontWeight = if (bar.isHighlighted) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (bar.isHighlighted) highlightColor else labelColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun BarChartDataTable(
    bars: List<BarDatum>,
    labelColor: Color,
    highlightColor: Color,
    summaryDescription: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .semantics { contentDescription = summaryDescription },
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        bars.forEachIndexed { index, bar ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = bar.label,
                    style = MeloType.body,
                    fontWeight = if (bar.isHighlighted) FontWeight.Bold else FontWeight.Normal,
                    color = if (bar.isHighlighted) highlightColor else MeloColors.textPrimary,
                )
                Text(
                    text = bar.valueLabel,
                    style = MeloType.body,
                    fontWeight = if (bar.isHighlighted) FontWeight.Bold else FontWeight.Normal,
                    color = if (bar.isHighlighted) highlightColor else labelColor,
                )
            }
            if (index < bars.lastIndex) {
                HorizontalDivider(color = MeloColors.border)
            }
        }
    }
}
