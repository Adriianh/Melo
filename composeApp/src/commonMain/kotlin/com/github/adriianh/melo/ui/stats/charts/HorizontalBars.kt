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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloMotion
import com.github.adriianh.melo.util.MeloType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

private const val HBAR_ANIM_MS = 420
private const val HBAR_STAGGER_MS = 45L

@Composable
fun HorizontalBars(
    items: List<HorizontalBarDatum>,
    barTrackColor: Color,
    barFillColor: Color,
    titleColor: Color,
    valueColor: Color,
    summaryDescription: String,
    modifier: Modifier = Modifier,
    showRank: Boolean = true,
    artworkShape: Shape = CircleShape,
    onItemClick: ((Int) -> Unit)? = null,
    reduceMotion: Boolean = false,
    showDataTableFallback: Boolean = false,
) {
    if (showDataTableFallback) {
        HorizontalBarsDataTable(
            items = items,
            titleColor = titleColor,
            valueColor = valueColor,
            summaryDescription = summaryDescription,
            modifier = modifier,
        )
        return
    }

    val effectiveReduceMotion = reduceMotion || rememberPrefersReducedMotion()
    val animatables =
        remember(items.size, effectiveReduceMotion) {
            List(items.size) { Animatable(if (effectiveReduceMotion) 1f else 0f) }
        }

    LaunchedEffect(items, effectiveReduceMotion) {
        if (effectiveReduceMotion) {
            animatables.forEach { it.snapTo(1f) }
        } else {
            animatables.forEachIndexed { index, anim ->
                launch {
                    delay((index * HBAR_STAGGER_MS).milliseconds)
                    anim.snapTo(0f)
                    anim.animateTo(
                        targetValue = 1f,
                        animationSpec =
                            tween(
                                durationMillis = HBAR_ANIM_MS,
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
                .semantics(mergeDescendants = true) { contentDescription = summaryDescription },
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        items.forEachIndexed { index, item ->
            val progress = animatables.getOrNull(index)?.value ?: 1f
            HorizontalBarRow(
                item = item,
                progress = progress,
                showRank = showRank,
                artworkShape = artworkShape,
                onClick = onItemClick?.let { handler -> { handler(index) } },
                barTrackColor = barTrackColor,
                barFillColor = barFillColor,
                titleColor = titleColor,
                valueColor = valueColor,
            )
        }
    }
}

@Composable
private fun HorizontalBarRow(
    item: HorizontalBarDatum,
    progress: Float,
    showRank: Boolean,
    artworkShape: Shape,
    onClick: (() -> Unit)?,
    barTrackColor: Color,
    barFillColor: Color,
    titleColor: Color,
    valueColor: Color,
) {
    val rowAlpha = 0.25f + 0.75f * progress
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(vertical = 2.dp)
                .graphicsLayer { alpha = rowAlpha },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showRank) {
            Text(
                text = item.rank.toString(),
                style = MeloType.labelMedium,
                color = valueColor,
                modifier = Modifier.width(20.dp),
            )
        }
        Box(
            modifier =
                Modifier
                    .size(36.dp)
                    .clip(artworkShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(item.fallbackColor, item.fallbackColor.copy(alpha = 0.55f)),
                        ),
                    ),
            contentAlignment = Alignment.Center,
        ) {
            if (!item.artworkUrl.isNullOrBlank()) {
                MeloAsyncImage(
                    url = item.artworkUrl,
                    contentDescription = null,
                    size = 36.dp,
                    shape = artworkShape,
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.title,
                    style = MeloType.body,
                    fontWeight = FontWeight.Medium,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = item.valueLabel,
                    style = MeloType.labelMedium,
                    color = valueColor,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Canvas(modifier = Modifier.fillMaxWidth().height(5.dp)) {
                val radius = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(
                    color = barTrackColor,
                    size = size,
                    cornerRadius = radius,
                )
                val fillWidth = (size.width * item.fraction.coerceIn(0f, 1f) * progress).coerceAtLeast(0f)
                if (fillWidth > 0f) {
                    drawRoundRect(
                        color = barFillColor,
                        size = Size(fillWidth, size.height),
                        cornerRadius = radius,
                    )
                }
            }
        }
    }
}

@Composable
private fun HorizontalBarsDataTable(
    items: List<HorizontalBarDatum>,
    titleColor: Color,
    valueColor: Color,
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
        items.forEachIndexed { index, item ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${item.rank}. ${item.title}",
                    style = MeloType.body,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = item.valueLabel,
                    style = MeloType.body,
                    color = valueColor,
                )
            }
            if (index < items.lastIndex) {
                HorizontalDivider(color = MeloColors.border)
            }
        }
    }
}
