@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "MatchingDeclarationName",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.wrapped.cards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.melo.ui.wrapped.WrappedCardTheme
import com.github.adriianh.melo.util.MeloMotion
import com.github.adriianh.melo.util.MeloType
import kotlin.math.PI
import kotlin.math.sin

internal enum class WrappedBackgroundPattern {
    VINYL_RINGS,
    DOT_GRID,
    DIAGONAL_WAVES,
}

@Composable
internal fun WrappedAnimatedBackground(
    modifier: Modifier = Modifier,
    theme: WrappedCardTheme,
    pattern: WrappedBackgroundPattern,
    reduceMotion: Boolean,
) {
    val skipMotion = reduceMotion || LocalInspectionMode.current
    val drift =
        if (skipMotion) {
            0.5f
        } else {
            val transition = rememberInfiniteTransition(label = "wrapped-bg-drift")
            val animated by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = 7_500, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                label = "wrapped-bg-phase",
            )
            animated
        }

    Canvas(
        modifier =
            modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(theme.gradientTop, theme.gradientBottom))),
    ) {
        val minDim = size.minDimension
        val orbOneCenter =
            Offset(
                x = size.width * (0.84f - drift * 0.08f),
                y = size.height * (0.24f + drift * 0.06f),
            )
        drawCircle(
            brush =
                Brush.radialGradient(
                    colors =
                        listOf(
                            theme.accent.copy(alpha = 0.24f),
                            theme.accent.copy(alpha = 0.07f),
                            Color.Transparent,
                        ),
                    center = orbOneCenter,
                    radius = minDim * 0.85f,
                ),
            radius = minDim * 0.85f,
            center = orbOneCenter,
        )

        val orbTwoCenter =
            Offset(
                x = size.width * (0.12f + drift * 0.09f),
                y = size.height * (0.78f - drift * 0.06f),
            )
        drawCircle(
            brush =
                Brush.radialGradient(
                    colors =
                        listOf(
                            Color.White.copy(alpha = 0.14f),
                            Color.White.copy(alpha = 0.03f),
                            Color.Transparent,
                        ),
                    center = orbTwoCenter,
                    radius = minDim * 0.72f,
                ),
            radius = minDim * 0.72f,
            center = orbTwoCenter,
        )

        when (pattern) {
            WrappedBackgroundPattern.VINYL_RINGS -> drawVinylRings(theme.onSurface, drift)
            WrappedBackgroundPattern.DOT_GRID -> drawDotGrid(theme.onSurface)
            WrappedBackgroundPattern.DIAGONAL_WAVES -> drawDiagonalWaves(theme.onSurface, drift)
        }
    }
}

private fun DrawScope.drawVinylRings(
    tint: Color,
    drift: Float,
) {
    val center = Offset(size.width * 0.92f, size.height * 0.38f)
    val baseRadius = size.minDimension * 0.24f
    val stroke = Stroke(width = 1.25.dp.toPx())
    repeat(5) { idx ->
        val radius = baseRadius + idx * size.minDimension * 0.11f + drift * 8.dp.toPx()
        val alpha = (0.11f - idx * 0.015f).coerceAtLeast(0.03f)
        drawCircle(
            color = tint.copy(alpha = alpha),
            radius = radius,
            center = center,
            style = stroke,
        )
    }
}

private fun DrawScope.drawDotGrid(tint: Color) {
    val step = 28.dp.toPx()
    val dotRadius = 1.2.dp.toPx()
    val color = tint.copy(alpha = 0.07f)
    var y = step
    while (y < size.height) {
        var x = step * 0.5f
        while (x < size.width) {
            drawCircle(color = color, radius = dotRadius, center = Offset(x, y))
            x += step
        }
        y += step
    }
}

private fun DrawScope.drawDiagonalWaves(
    tint: Color,
    drift: Float,
) {
    val stroke = Stroke(width = 1.4.dp.toPx())
    val steps = 36
    repeat(3) { waveIdx ->
        val path = Path()
        val baseY = size.height * (0.28f + waveIdx * 0.24f)
        val amplitude = (16 + waveIdx * 6).dp.toPx()
        val phaseShift = drift * PI.toFloat() * 0.6f + waveIdx * 1.1f
        for (i in 0..steps) {
            val frac = i.toFloat() / steps
            val x = frac * size.width
            val y = baseY + sin(frac * PI.toFloat() * 2.2f + phaseShift) * amplitude - frac * 32.dp.toPx()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = tint.copy(alpha = 0.07f),
            style = stroke,
        )
    }
}

@Composable
internal fun rememberWrappedRevealProgress(
    isActive: Boolean,
    reduceMotion: Boolean,
    durationMs: Int = 720,
    key: Any = Unit,
): Float {
    val skipMotion = reduceMotion || LocalInspectionMode.current
    val anim = remember(key, skipMotion) { Animatable(if (skipMotion) 1f else 0f) }
    LaunchedEffect(isActive, skipMotion, key) {
        if (skipMotion) {
            anim.snapTo(1f)
        } else if (isActive) {
            anim.snapTo(0f)
            anim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMs, easing = MeloMotion.EmphasizedDecelerateEasing),
            )
        }
    }
    return anim.value
}

internal fun Modifier.wrappedStaggeredReveal(
    progress: Float,
    startFraction: Float = 0f,
    endFraction: Float = 0.55f,
    slideOffsetPx: Float = 26f,
): Modifier {
    val span = (endFraction - startFraction).coerceAtLeast(0.01f)
    val t = ((progress - startFraction) / span).coerceIn(0f, 1f)
    return graphicsLayer {
        alpha = t
        translationY = (1f - t) * slideOffsetPx
    }
}

@Composable
internal fun WrappedGlassPill(
    modifier: Modifier = Modifier,
    text: String,
    theme: WrappedCardTheme,
    highlightAccent: Boolean = false,
) {
    val bgColor = if (highlightAccent) theme.accent.copy(alpha = 0.22f) else theme.cardSurface
    val borderColor = if (highlightAccent) theme.accent.copy(alpha = 0.50f) else theme.onSurface.copy(alpha = 0.16f)
    val textColor = if (highlightAccent) theme.accent else theme.onSurface
    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(999.dp))
                .background(bgColor)
                .border(width = 1.dp, color = borderColor, shape = RoundedCornerShape(999.dp))
                .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(
            text = text,
            style = MeloType.labelMedium.copy(letterSpacing = 0.6.sp),
            fontWeight = FontWeight.Bold,
            color = textColor,
        )
    }
}
