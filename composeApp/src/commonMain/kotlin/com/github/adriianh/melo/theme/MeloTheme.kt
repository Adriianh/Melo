@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import com.github.adriianh.core.domain.model.AccentSource
import com.github.adriianh.core.domain.model.AppearanceState
import com.github.adriianh.core.domain.model.BackgroundMode
import com.github.adriianh.core.domain.model.SurfaceStyle
import com.github.adriianh.core.domain.model.ThemeMode
import com.github.adriianh.core.domain.model.ThemePreset
import com.github.adriianh.melo.ui.components.MeloFocusIndication
import com.github.adriianh.melo.util.AnimatedMeloColors
import com.github.adriianh.melo.util.ColorUtils
import com.github.adriianh.melo.util.DarkMeloColors
import com.github.adriianh.melo.util.LightMeloColors
import com.github.adriianh.melo.util.LocalMeloColors
import com.github.adriianh.melo.util.MeloColorScheme
import com.github.adriianh.melo.util.MeloType

@OptIn(ExperimentalMaterial3Api::class)
val MeloDarkRipple =
    RippleConfiguration(
        color = Color.White.copy(alpha = 0.15f),
        rippleAlpha =
            RippleAlpha(
                draggedAlpha = 0.06f,
                focusedAlpha = 0.08f,
                hoveredAlpha = 0.04f,
                pressedAlpha = 0.12f,
            ),
    )

@OptIn(ExperimentalMaterial3Api::class)
val MeloLightRipple =
    RippleConfiguration(
        color = Color.Black.copy(alpha = 0.12f),
        rippleAlpha =
            RippleAlpha(
                draggedAlpha = 0.04f,
                focusedAlpha = 0.06f,
                hoveredAlpha = 0.03f,
                pressedAlpha = 0.10f,
            ),
    )

fun ThemeMode.resolveDarkTheme(systemDarkTheme: Boolean): Boolean =
    when (this) {
        ThemeMode.SYSTEM -> systemDarkTheme
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

fun ThemePreset.toAccentColor(): Color =
    when (this) {
        ThemePreset.DEFAULT -> Color(0xFFFF2D55)
        ThemePreset.CATPPUCCIN_MOCHA -> Color(0xFFCBA6F7)
        ThemePreset.GRUVBOX -> Color(0xFFD3869B)
        ThemePreset.NORD -> Color(0xFFB48EAD)
        ThemePreset.TOKYO_NIGHT -> Color(0xFFBB9AF7)
    }

private val MeloDarkColorScheme =
    darkColorScheme(
        primary = Color(0xFFFF2D55),
        onPrimary = Color.White,
        primaryContainer = Color(0xFF3A101C),
        onPrimaryContainer = Color(0xFFFFDADE),
        background = DarkMeloColors.surface0,
        onBackground = DarkMeloColors.textPrimary,
        surface = DarkMeloColors.surface0,
        onSurface = DarkMeloColors.textPrimary,
        surfaceVariant = DarkMeloColors.surface1,
        onSurfaceVariant = DarkMeloColors.textSecondary,
        surfaceContainer = DarkMeloColors.surface1,
        surfaceContainerHigh = DarkMeloColors.surface2,
        outline = DarkMeloColors.border,
        outlineVariant = DarkMeloColors.borderStrong,
    )

private val MeloLightColorScheme =
    lightColorScheme(
        primary = Color(0xFFFF2D55),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFE5E9),
        onPrimaryContainer = Color(0xFF9E002B),
        background = LightMeloColors.surface0,
        onBackground = LightMeloColors.textPrimary,
        surface = LightMeloColors.surface0,
        onSurface = LightMeloColors.textPrimary,
        surfaceVariant = LightMeloColors.surface1,
        onSurfaceVariant = LightMeloColors.textSecondary,
        surfaceContainer = LightMeloColors.surface1,
        surfaceContainerHigh = LightMeloColors.surface2,
        outline = LightMeloColors.border,
        outlineVariant = LightMeloColors.borderStrong,
    )

private val OUTLINE_DARK_GLASS_SURFACE = Color(0x59161618)
private val OUTLINE_LIGHT_GLASS_SURFACE = Color(0x26FFFFFF)
private val OUTLINE_DARK_GLASS_FILL = Color(0x45161618)
private val OUTLINE_LIGHT_GLASS_FILL = Color(0x1AFFFFFF)
private val OUTLINE_DARK_BORDER = Color(0x59FFFFFF)
private val OUTLINE_LIGHT_BORDER = Color(0x52000000)
private val OUTLINE_DARK_PLAYER_FILL = Color(0x73141416)
private val OUTLINE_LIGHT_PLAYER_FILL = Color(0x38FFFFFF)
private val OUTLINE_DARK_PILL_FILL = Color(0x5218181B)
private val OUTLINE_LIGHT_PILL_FILL = Color(0x14FFFFFF)

private data class SurfaceColorTargets(
    val surface0: Color,
    val glassSurface: Color,
    val glassFill: Color,
    val glassBorder: Color,
    val playerBarFill: Color,
    val playerBarBorder: Color,
    val chromePillFill: Color,
    val chromePillBorder: Color,
)

private fun resolveSurfaceColorTargets(
    state: AppearanceState,
    isDarkTheme: Boolean,
    targetColors: MeloColorScheme,
): SurfaceColorTargets {
    val surface0 =
        if (isDarkTheme && state.backgroundMode == BackgroundMode.SOLID_AMOLED) {
            Color.Black
        } else {
            targetColors.surface0
        }
    return when (state.surfaceStyle) {
        SurfaceStyle.GLASS ->
            SurfaceColorTargets(
                surface0 = surface0,
                glassSurface = targetColors.glassSurface,
                glassFill = targetColors.glassFill,
                glassBorder = targetColors.glassBorder,
                playerBarFill = targetColors.playerBarFill,
                playerBarBorder = targetColors.playerBarBorder,
                chromePillFill = targetColors.chromePillFill,
                chromePillBorder = targetColors.chromePillBorder,
            )
        SurfaceStyle.SOLID ->
            SurfaceColorTargets(
                surface0 = surface0,
                glassSurface = targetColors.surface1,
                glassFill = targetColors.surface1,
                glassBorder = if (isDarkTheme) targetColors.glassBorder else targetColors.border,
                playerBarFill = if (isDarkTheme) targetColors.surface2 else targetColors.surface1,
                playerBarBorder = targetColors.playerBarBorder,
                chromePillFill = targetColors.surface2,
                chromePillBorder = targetColors.chromePillBorder,
            )
        SurfaceStyle.OUTLINE -> resolveOutlineSurfaceColorTargets(surface0, isDarkTheme)
    }
}

private fun resolveOutlineSurfaceColorTargets(
    surface0: Color,
    isDarkTheme: Boolean,
): SurfaceColorTargets =
    if (isDarkTheme) {
        SurfaceColorTargets(
            surface0 = surface0,
            glassSurface = OUTLINE_DARK_GLASS_SURFACE,
            glassFill = OUTLINE_DARK_GLASS_FILL,
            glassBorder = OUTLINE_DARK_BORDER,
            playerBarFill = OUTLINE_DARK_PLAYER_FILL,
            playerBarBorder = OUTLINE_DARK_BORDER,
            chromePillFill = OUTLINE_DARK_PILL_FILL,
            chromePillBorder = OUTLINE_DARK_BORDER,
        )
    } else {
        SurfaceColorTargets(
            surface0 = surface0,
            glassSurface = OUTLINE_LIGHT_GLASS_SURFACE,
            glassFill = OUTLINE_LIGHT_GLASS_FILL,
            glassBorder = OUTLINE_LIGHT_BORDER,
            playerBarFill = OUTLINE_LIGHT_PLAYER_FILL,
            playerBarBorder = OUTLINE_LIGHT_BORDER,
            chromePillFill = OUTLINE_LIGHT_PILL_FILL,
            chromePillBorder = OUTLINE_LIGHT_BORDER,
        )
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeloTheme(
    accentColor: Color? = null,
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    reduceTransparency: Boolean = false,
    content: @Composable () -> Unit,
) {
    val state =
        remember(accentColor, reduceTransparency) {
            AppearanceState(
                accentSource =
                    if (accentColor != null) {
                        AccentSource.FixedColor(accentColor.toArgb().toLong() and 0xFFFFFFFFL)
                    } else {
                        AccentSource.AutoFromCover
                    },
                surfaceStyle = if (reduceTransparency) SurfaceStyle.SOLID else SurfaceStyle.GLASS,
            )
        }
    MeloTheme(
        state = state,
        runtimeAccent = accentColor,
        isDarkTheme = isDarkTheme,
        content = content,
    )
}

@Suppress("LongMethod")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeloTheme(
    state: AppearanceState,
    runtimeAccent: Color? = null,
    isDarkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val targetColors = if (isDarkTheme) DarkMeloColors else LightMeloColors
    val colorAnimSpec =
        if (state.isReducedMotion) {
            snap()
        } else {
            tween<Color>(durationMillis = 360, easing = FastOutSlowInEasing)
        }
    val reduceTransparency = state.surfaceStyle == SurfaceStyle.SOLID
    val surfaceTargets =
        remember(state.backgroundMode, state.surfaceStyle, isDarkTheme, targetColors) {
            resolveSurfaceColorTargets(state, isDarkTheme, targetColors)
        }

    val surface0 by animateColorAsState(surfaceTargets.surface0, colorAnimSpec, label = "surface0")
    val surface1 by animateColorAsState(targetColors.surface1, colorAnimSpec, label = "surface1")
    val surface2 by animateColorAsState(targetColors.surface2, colorAnimSpec, label = "surface2")
    val border by animateColorAsState(targetColors.border, colorAnimSpec, label = "border")
    val borderStrong by animateColorAsState(targetColors.borderStrong, colorAnimSpec, label = "borderStrong")
    val textPrimary by animateColorAsState(targetColors.textPrimary, colorAnimSpec, label = "textPrimary")
    val textSecondary by animateColorAsState(targetColors.textSecondary, colorAnimSpec, label = "textSecondary")
    val textMuted by animateColorAsState(targetColors.textMuted, colorAnimSpec, label = "textMuted")
    val glassSurface by animateColorAsState(surfaceTargets.glassSurface, colorAnimSpec, label = "glassSurface")
    val glassFill by animateColorAsState(surfaceTargets.glassFill, colorAnimSpec, label = "glassFill")
    val glassBorder by animateColorAsState(surfaceTargets.glassBorder, colorAnimSpec, label = "glassBorder")
    val playerBarFill by animateColorAsState(surfaceTargets.playerBarFill, colorAnimSpec, label = "playerBarFill")
    val playerBarBorder by animateColorAsState(surfaceTargets.playerBarBorder, colorAnimSpec, label = "playerBarBorder")
    val chromePillFill by animateColorAsState(surfaceTargets.chromePillFill, colorAnimSpec, label = "chromePillFill")
    val chromePillBorder by animateColorAsState(
        surfaceTargets.chromePillBorder,
        colorAnimSpec,
        label = "chromePillBorder",
    )

    val meloColors =
        remember(
            surface0,
            surface1,
            surface2,
            border,
            borderStrong,
            textPrimary,
            textSecondary,
            textMuted,
            glassSurface,
            glassFill,
            glassBorder,
            playerBarFill,
            playerBarBorder,
            chromePillFill,
            chromePillBorder,
            isDarkTheme,
            reduceTransparency,
            state.surfaceStyle,
        ) {
            AnimatedMeloColors(
                isDark = isDarkTheme,
                surface0 = surface0,
                surface1 = surface1,
                surface2 = surface2,
                border = border,
                borderStrong = borderStrong,
                textPrimary = textPrimary,
                textSecondary = textSecondary,
                textMuted = textMuted,
                glassSurface = glassSurface,
                glassFill = glassFill,
                glassBorder = glassBorder,
                playerBarFill = playerBarFill,
                playerBarBorder = playerBarBorder,
                chromePillFill = chromePillFill,
                chromePillBorder = chromePillBorder,
                reduceTransparency = reduceTransparency,
                surfaceStyle = state.surfaceStyle,
            )
        }

    val resolvedAccent =
        when (val source = state.accentSource) {
            AccentSource.AutoFromCover -> runtimeAccent ?: Color(0xFFFF2D55)
            is AccentSource.FixedColor -> Color(source.argb)
        }
    val harmonizedPrimary = ColorUtils.harmonize(resolvedAccent, isDarkTheme)
    val primary by animateColorAsState(harmonizedPrimary, colorAnimSpec, label = "primary")
    val primaryContainer by animateColorAsState(
        if (isDarkTheme) primary.copy(alpha = 0.25f) else primary.copy(alpha = 0.15f),
        colorAnimSpec,
        label = "primaryContainer",
    )

    val baseColorScheme = if (isDarkTheme) MeloDarkColorScheme else MeloLightColorScheme
    val colorScheme =
        baseColorScheme.copy(
            primary = primary,
            primaryContainer = primaryContainer,
            background = surface0,
            surface = surface0,
            onBackground = textPrimary,
            onSurface = textPrimary,
            surfaceVariant = surface1,
            onSurfaceVariant = textSecondary,
            surfaceContainer = surface1,
            surfaceContainerHigh = surface2,
            outline = border,
            outlineVariant = borderStrong,
        )

    val rippleConfiguration = if (isDarkTheme) MeloDarkRipple else MeloLightRipple
    val dpAnimSpec =
        if (state.isReducedMotion) {
            snap()
        } else {
            tween<Dp>(durationMillis = 300, easing = FastOutSlowInEasing)
        }
    val targetShapes = remember(state.cornerShape) { MeloShapes.from(state.cornerShape) }
    val cardRadius by animateDpAsState(targetShapes.cardRadius, dpAnimSpec, label = "cardRadius")
    val controlRadius by animateDpAsState(targetShapes.controlRadius, dpAnimSpec, label = "controlRadius")
    val meloShapes =
        remember(cardRadius, controlRadius) {
            MeloShapes(
                cardRadius = cardRadius,
                controlRadius = controlRadius,
                cardShape = RoundedCornerShape(cardRadius),
                controlShape = RoundedCornerShape(controlRadius),
            )
        }
    val meloDensity = remember(state.density) { MeloDensityTokens.from(state.density) }

    CompositionLocalProvider(
        LocalAppearanceState provides state,
        LocalMeloColors provides meloColors,
        LocalMeloShapes provides meloShapes,
        LocalMeloDensity provides meloDensity,
        LocalRippleConfiguration provides rippleConfiguration,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MeloType.meloTypography,
        ) {
            val baseIndication = LocalIndication.current
            val focusIndication =
                remember(baseIndication, colorScheme.primary) {
                    if (baseIndication is IndicationNodeFactory) {
                        MeloFocusIndication(
                            base = baseIndication,
                            ringColor = colorScheme.primary,
                        )
                    } else {
                        baseIndication
                    }
                }
            CompositionLocalProvider(
                LocalIndication provides focusIndication,
                content = content,
            )
        }
    }
}
