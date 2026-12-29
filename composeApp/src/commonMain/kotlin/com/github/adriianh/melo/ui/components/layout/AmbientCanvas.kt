@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.components.layout

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import com.github.adriianh.melo.util.ColorUtils
import com.github.adriianh.melo.util.LocalMeloColors
import com.github.adriianh.melo.util.LocalWindowActivity
import com.github.adriianh.melo.util.rememberSharedAnimationTime
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

private const val TWO_PI = (2.0 * PI).toFloat()

@Composable
fun AmbientCanvas(
    accentColor: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    animate: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val meloColors = LocalMeloColors.current
    val isDark = meloColors.isDark
    val isWindowVisible = LocalWindowActivity.current.isVisible

    Box(modifier = modifier.fillMaxSize()) {
        if (enabled) {
            val animatedAccent by animateColorAsState(
                targetValue = accentColor,
                animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                label = "AmbientCanvasAccent",
            )
            val shouldAnimate = animate && isWindowVisible
            val sharedTime = rememberSharedAnimationTime(enabled = shouldAnimate)

            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .ambientBaseBackground(
                            isDark = isDark,
                            surface0 = meloColors.surface0,
                            surface2 = meloColors.surface2,
                            accentColor = animatedAccent,
                        ).ambientOrbsOverlay(
                            animatedAccent = animatedAccent,
                            isDark = isDark,
                            elapsedSeconds = if (shouldAnimate) sharedTime else null,
                        ),
            )
        } else {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .ambientBaseBackground(
                            isDark = isDark,
                            surface0 = meloColors.surface0,
                            surface2 = meloColors.surface2,
                            accentColor = null,
                        ),
            )
        }
        content()
    }
}

private fun liftAccentForLightBackdrop(
    color: Color,
    hueShiftDegrees: Float = 0f,
): Color {
    val hsl = ColorUtils.rgbToHsl(color)
    val hue = (hsl[0] + hueShiftDegrees + 360f) % 360f
    val saturation = hsl[1].coerceIn(0.68f, 0.92f)
    val lightness = hsl[2].coerceIn(0.60f, 0.72f)
    return ColorUtils.hslToRgb(hue = hue, saturation = saturation, lightness = lightness)
}

private fun Modifier.ambientBaseBackground(
    isDark: Boolean,
    surface0: Color,
    surface2: Color,
    accentColor: Color?,
): Modifier =
    background(
        when {
            isDark -> SolidColor(surface0)
            accentColor != null -> {
                val aura = liftAccentForLightBackdrop(accentColor)
                val companion = liftAccentForLightBackdrop(accentColor, hueShiftDegrees = 24f)
                Brush.linearGradient(
                    colors =
                        listOf(
                            lerp(surface0, aura, 0.16f),
                            lerp(surface0, aura, 0.08f),
                            lerp(surface2, companion, 0.18f),
                        ),
                )
            }
            else -> Brush.verticalGradient(listOf(surface0, surface2.copy(alpha = 0.9f)))
        },
    )

internal fun Modifier.ambientOrbsOverlay(
    animatedAccent: Color,
    isDark: Boolean,
    elapsedSeconds: FloatState?,
): Modifier =
    drawWithCache {
        val orb1Radius = max(size.width, size.height) * 0.65f
        val orb2Radius = orb1Radius * 0.9f
        val orb1Color = if (isDark) animatedAccent else liftAccentForLightBackdrop(animatedAccent)
        val orb2Color =
            if (isDark) animatedAccent else liftAccentForLightBackdrop(animatedAccent, hueShiftDegrees = 26f)
        val orb1Alpha = if (isDark) 0.30f else 0.44f
        val orb2Alpha = if (isDark) 0.20f else 0.34f
        val midStopScale = if (isDark) 0.35f else 0.50f
        val baseOrb1X = size.width * 0.72f
        val baseOrb1Y = size.height * 0.28f
        val baseOrb2X = size.width * 0.24f
        val baseOrb2Y = size.height * 0.76f

        val orb1Brush =
            Brush.radialGradient(
                colors =
                    listOf(
                        orb1Color.copy(alpha = orb1Alpha),
                        orb1Color.copy(alpha = orb1Alpha * midStopScale),
                        Color.Transparent,
                    ),
                center = Offset.Zero,
                radius = orb1Radius,
            )
        val orb2Brush =
            Brush.radialGradient(
                colors =
                    listOf(
                        orb2Color.copy(alpha = orb2Alpha),
                        orb2Color.copy(alpha = orb2Alpha * midStopScale),
                        Color.Transparent,
                    ),
                center = Offset.Zero,
                radius = orb2Radius,
            )

        onDrawBehind {
            val t = elapsedSeconds?.floatValue ?: 0f
            val dx1 = size.width * 0.22f * sin(t * (TWO_PI / 18f))
            val dy1 = size.height * 0.20f * sin(t * (TWO_PI / 24f) + 0.4f)
            val scale1 = 1f + 0.14f * (0.5f + 0.5f * sin(t * (TWO_PI / 7f)))

            val dx2 = size.width * -0.20f * sin(t * (TWO_PI / 24f) + 1.2f)
            val dy2 = size.height * 0.22f * sin(t * (TWO_PI / 18f) + 0.3f)
            val scale2 = 1f + 0.12f * (0.5f + 0.5f * sin(t * (TWO_PI / 10f)))

            withTransform({
                translate(left = baseOrb1X + dx1, top = baseOrb1Y + dy1)
                scale(scaleX = scale1, scaleY = scale1, pivot = Offset.Zero)
            }) {
                drawCircle(brush = orb1Brush, radius = orb1Radius, center = Offset.Zero)
            }

            withTransform({
                translate(left = baseOrb2X + dx2, top = baseOrb2Y + dy2)
                scale(scaleX = scale2, scaleY = scale2, pivot = Offset.Zero)
            }) {
                drawCircle(brush = orb2Brush, radius = orb2Radius, center = Offset.Zero)
            }
        }
    }
