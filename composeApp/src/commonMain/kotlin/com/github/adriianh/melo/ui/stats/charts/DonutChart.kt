@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.stats.charts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloMotion
import com.github.adriianh.melo.util.MeloType

private const val DONUT_SWEEP_ANIM_MS = 650
private const val START_ANGLE_TOP = -90f
private const val FULL_CIRCLE_DEGREES = 360f

@Composable
fun DonutChart(
    slices: List<DonutSlice>,
    centerTitle: String,
    centerSubtitle: String,
    labelColor: Color,
    secondaryLabelColor: Color,
    summaryDescription: String,
    modifier: Modifier = Modifier,
    ringSize: Dp = 148.dp,
    strokeWidth: Dp = 22.dp,
    horizontalLayout: Boolean = true,
    reduceMotion: Boolean = false,
    showDataTableFallback: Boolean = false,
) {
    if (showDataTableFallback) {
        DonutDataTable(
            slices = slices,
            labelColor = labelColor,
            secondaryLabelColor = secondaryLabelColor,
            summaryDescription = summaryDescription,
            modifier = modifier,
        )
        return
    }

    val effectiveReduceMotion = reduceMotion || rememberPrefersReducedMotion()
    val sweepProgress = remember(effectiveReduceMotion) { Animatable(if (effectiveReduceMotion) 1f else 0f) }

    LaunchedEffect(slices, effectiveReduceMotion) {
        if (effectiveReduceMotion) {
            sweepProgress.snapTo(1f)
        } else {
            sweepProgress.snapTo(0f)
            sweepProgress.animateTo(
                targetValue = 1f,
                animationSpec =
                    tween(
                        durationMillis = DONUT_SWEEP_ANIM_MS,
                        easing = MeloMotion.EmphasizedDecelerateEasing,
                    ),
            )
        }
    }

    val semanticsModifier =
        modifier.semantics(mergeDescendants = true) { contentDescription = summaryDescription }

    if (horizontalLayout) {
        Row(
            modifier = semanticsModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            DonutRing(
                slices = slices,
                sweepProgress = sweepProgress.value,
                centerTitle = centerTitle,
                centerSubtitle = centerSubtitle,
                labelColor = labelColor,
                secondaryLabelColor = secondaryLabelColor,
                ringSize = ringSize,
                strokeWidth = strokeWidth,
            )
            DonutLegendColumn(
                slices = slices,
                sweepProgress = sweepProgress.value,
                labelColor = labelColor,
                secondaryLabelColor = secondaryLabelColor,
                modifier = Modifier.weight(1f),
            )
        }
    } else {
        Column(
            modifier = semanticsModifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            DonutRing(
                slices = slices,
                sweepProgress = sweepProgress.value,
                centerTitle = centerTitle,
                centerSubtitle = centerSubtitle,
                labelColor = labelColor,
                secondaryLabelColor = secondaryLabelColor,
                ringSize = ringSize,
                strokeWidth = strokeWidth,
            )
            DonutLegendGrid(
                slices = slices,
                sweepProgress = sweepProgress.value,
                labelColor = labelColor,
                secondaryLabelColor = secondaryLabelColor,
            )
        }
    }
}

@Composable
private fun DonutRing(
    slices: List<DonutSlice>,
    sweepProgress: Float,
    centerTitle: String,
    centerSubtitle: String,
    labelColor: Color,
    secondaryLabelColor: Color,
    ringSize: Dp,
    strokeWidth: Dp,
) {
    Box(
        modifier = Modifier.size(ringSize),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(ringSize)) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(inset, inset)
            val stroke = Stroke(width = strokePx, cap = StrokeCap.Butt)

            var currentAngle = START_ANGLE_TOP
            slices.forEach { slice ->
                val sweep = (slice.fraction.coerceIn(0f, 1f) * FULL_CIRCLE_DEGREES) * sweepProgress
                if (sweep > 0.2f) {
                    drawArc(
                        color = slice.color,
                        startAngle = currentAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = stroke,
                    )
                    currentAngle += sweep
                }
            }
        }
        val titleStyle =
            if (centerTitle.length > 10) {
                MeloType.labelMedium.copy(fontSize = 12.sp, lineHeight = 14.sp)
            } else {
                MeloType.titleSmall.copy(lineHeight = 18.sp)
            }
        val centerScale = 0.88f + 0.12f * sweepProgress
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier =
                Modifier
                    .padding(horizontal = strokeWidth + 2.dp)
                    .graphicsLayer {
                        alpha = sweepProgress
                        scaleX = centerScale
                        scaleY = centerScale
                    },
        ) {
            Text(
                text = centerTitle,
                style = titleStyle,
                fontWeight = FontWeight.Bold,
                color = labelColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = centerSubtitle,
                style = MeloType.labelSmall,
                color = secondaryLabelColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DonutLegendColumn(
    slices: List<DonutSlice>,
    sweepProgress: Float,
    labelColor: Color,
    secondaryLabelColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        slices.forEachIndexed { index, slice ->
            val itemAlpha = ((sweepProgress - index * 0.08f) / 0.55f).coerceIn(0f, 1f)
            DonutLegendItem(
                slice = slice,
                labelColor = labelColor,
                secondaryLabelColor = secondaryLabelColor,
                modifier = Modifier.graphicsLayer { alpha = itemAlpha },
            )
        }
    }
}

@Composable
private fun DonutLegendGrid(
    slices: List<DonutSlice>,
    sweepProgress: Float,
    labelColor: Color,
    secondaryLabelColor: Color,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        slices.chunked(2).forEachIndexed { rowIdx, pair ->
            val rowAlpha = ((sweepProgress - rowIdx * 0.1f) / 0.55f).coerceIn(0f, 1f)
            Row(
                modifier = Modifier.fillMaxWidth().graphicsLayer { alpha = rowAlpha },
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                pair.forEach { slice ->
                    DonutLegendItem(
                        slice = slice,
                        labelColor = labelColor,
                        secondaryLabelColor = secondaryLabelColor,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DonutLegendItem(
    slice: DonutSlice,
    labelColor: Color,
    secondaryLabelColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(slice.color),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = slice.label,
            style = MeloType.body,
            fontWeight = FontWeight.Medium,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = slice.valueLabel,
            style = MeloType.body,
            color = secondaryLabelColor,
        )
    }
}

@Composable
private fun DonutDataTable(
    slices: List<DonutSlice>,
    labelColor: Color,
    secondaryLabelColor: Color,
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
        slices.forEachIndexed { index, slice ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = slice.label,
                    style = MeloType.body,
                    fontWeight = FontWeight.Medium,
                    color = labelColor,
                )
                Text(
                    text = slice.valueLabel,
                    style = MeloType.body,
                    color = secondaryLabelColor,
                )
            }
            if (index < slices.lastIndex) {
                HorizontalDivider(color = MeloColors.border)
            }
        }
    }
}
