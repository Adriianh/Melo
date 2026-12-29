@file:OptIn(ExperimentalMaterial3Api::class)
@file:Suppress(
    "FunctionNaming",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.sidebar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.SurfaceStyle
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.nav_settings
import com.github.adriianh.melo.resources.nav_settings_update_available
import com.github.adriianh.melo.ui.settings.LocalHasAvailableUpdate
import com.github.adriianh.melo.ui.settings.SettingsEntryUpdateBadge
import com.github.adriianh.melo.util.LocalMeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

internal val SidebarFocusRingWidth = 2.dp
internal val SidebarNavItemHeight = 44.dp
internal val SidebarCompactNavItemHeight = 36.dp
internal val SidebarRailItemSize = 48.dp
internal val SidebarCompactRailItemSize = 40.dp
internal val SidebarCompactHeightThreshold = 620.dp
internal val SidebarNavIconSize = 20.dp
internal val SidebarPlaylistCoverExpandedSize = 32.dp
internal val SidebarCompactPlaylistCoverExpandedSize = 28.dp
internal val SidebarPlaylistCoverRailSize = 40.dp
internal val SidebarCompactPlaylistCoverRailSize = 34.dp
internal const val SIDEBAR_ACTIVE_PILL_ALPHA = 0.14f
internal const val SIDEBAR_HOVER_BG_ALPHA = 0.08f
internal val SidebarNavItemShape = RoundedCornerShape(12.dp)
internal val SidebarPlaylistRowShape = RoundedCornerShape(10.dp)

private val SidebarDarkSurfaceTop = Color(0xFF12141C)
private val SidebarDarkSurfaceBottom = Color(0xFF0A0B10)
private val SidebarLightSurfaceTop = Color(0xFFF3F5F9)
private val SidebarLightSurfaceBottom = Color(0xFFE7EBF2)

private fun resolveAtmosphericSurfaceAlphas(
    isDarkTheme: Boolean,
    isOutline: Boolean,
    isOverlay: Boolean,
    isBottomBar: Boolean = false,
): Pair<Float, Float> =
    when {
        isOverlay ->
            if (isOutline) {
                if (isDarkTheme) 0.80f to 0.86f else 0.82f to 0.88f
            } else {
                if (isDarkTheme) 0.86f to 0.92f else 0.88f to 0.94f
            }
        isBottomBar ->
            if (isOutline) {
                if (isDarkTheme) 0.36f to 0.44f else 0.40f to 0.48f
            } else {
                if (isDarkTheme) 0.56f to 0.66f else 0.60f to 0.68f
            }
        isOutline -> if (isDarkTheme) 0.28f to 0.38f else 0.34f to 0.44f
        else -> if (isDarkTheme) 0.44f to 0.58f else 0.52f to 0.66f
    }

private fun resolveSidebarSurfaceBrush(
    isDarkTheme: Boolean,
    surfaceStyle: SurfaceStyle,
    fallbackSurface: Color,
    isOverlay: Boolean = false,
    isBottomBar: Boolean = false,
): Brush {
    if (surfaceStyle == SurfaceStyle.SOLID) return SolidColor(fallbackSurface)
    val (topAlpha, bottomAlpha) =
        resolveAtmosphericSurfaceAlphas(
            isDarkTheme = isDarkTheme,
            isOutline = surfaceStyle == SurfaceStyle.OUTLINE,
            isOverlay = isOverlay,
            isBottomBar = isBottomBar,
        )
    val topColor = if (isDarkTheme) SidebarDarkSurfaceTop else SidebarLightSurfaceTop
    val bottomColor = if (isDarkTheme) SidebarDarkSurfaceBottom else SidebarLightSurfaceBottom
    return Brush.verticalGradient(
        colors = listOf(topColor.copy(alpha = topAlpha), bottomColor.copy(alpha = bottomAlpha)),
    )
}

private fun resolveSidebarBorderBrush(
    accent: Color,
    isDarkTheme: Boolean,
    surfaceStyle: SurfaceStyle,
    fallbackBorder: Color,
    outlineBorder: Color,
    glowFactor: Float,
): Brush =
    when {
        surfaceStyle == SurfaceStyle.SOLID -> SolidColor(fallbackBorder)
        surfaceStyle == SurfaceStyle.OUTLINE -> SolidColor(outlineBorder)
        glowFactor > 0f && isDarkTheme ->
            Brush.linearGradient(
                colors =
                    listOf(
                        Color.White.copy(alpha = 0.16f),
                        accent.copy(alpha = (0.18f * glowFactor).coerceAtMost(0.26f)),
                        Color.White.copy(alpha = 0.08f),
                        Color.White.copy(alpha = 0.05f),
                    ),
            )
        glowFactor > 0f ->
            Brush.linearGradient(
                colors =
                    listOf(
                        Color.White.copy(alpha = 0.55f),
                        accent.copy(alpha = (0.16f * glowFactor).coerceAtMost(0.22f)),
                        Color.Black.copy(alpha = 0.08f),
                    ),
            )
        isDarkTheme ->
            Brush.verticalGradient(
                colors =
                    listOf(
                        Color.White.copy(alpha = 0.15f),
                        Color.White.copy(alpha = 0.07f),
                        Color.White.copy(alpha = 0.04f),
                    ),
            )
        else ->
            Brush.verticalGradient(
                colors =
                    listOf(
                        Color.White.copy(alpha = 0.60f),
                        Color.Black.copy(alpha = 0.09f),
                    ),
            )
    }

@Suppress("LongParameterList")
internal fun Modifier.sidebarAtmosphericSurface(
    shape: RoundedCornerShape,
    accent: Color,
    isDarkTheme: Boolean,
    reduceTransparency: Boolean,
    fallbackSurface: Color,
    fallbackBorder: Color,
    glowFactor: Float,
    surfaceStyle: SurfaceStyle = if (reduceTransparency) SurfaceStyle.SOLID else SurfaceStyle.GLASS,
    outlineBorder: Color = fallbackBorder,
    isOverlay: Boolean = false,
    isLyricsTab: Boolean = false,
    isBottomBar: Boolean = false,
): Modifier {
    val effectiveStyle = if (reduceTransparency) SurfaceStyle.SOLID else surfaceStyle
    val isSolid = effectiveStyle == SurfaceStyle.SOLID
    val surfaceBrush =
        resolveSidebarSurfaceBrush(isDarkTheme, effectiveStyle, fallbackSurface, isOverlay, isBottomBar)
    val borderBrush =
        resolveSidebarBorderBrush(accent, isDarkTheme, effectiveStyle, fallbackBorder, outlineBorder, glowFactor)
    val borderWidth = if (effectiveStyle == SurfaceStyle.OUTLINE) 1.5.dp else 1.dp
    val sheenAlpha =
        when {
            isDarkTheme && isBottomBar -> 0.04f
            isDarkTheme -> 0.07f
            isBottomBar -> 0.20f
            else -> 0.30f
        }
    val sheenColor = Color.White.copy(alpha = sheenAlpha)

    return this
        .clip(shape)
        .background(surfaceBrush)
        .drawBehind {
            if (!isSolid) {
                drawRect(
                    brush =
                        Brush.verticalGradient(
                            colors = listOf(sheenColor, Color.Transparent),
                            startY = 0f,
                            endY = size.height * 0.28f,
                        ),
                )
            }
            if (!isSolid && glowFactor > 0f) {
                drawAtmosphericGlow(accent, isDarkTheme, glowFactor, isLyricsTab, isBottomBar)
            }
        }.border(borderWidth, borderBrush, shape)
}

private fun DrawScope.drawAtmosphericGlow(
    accent: Color,
    isDarkTheme: Boolean,
    glowFactor: Float,
    isLyricsTab: Boolean,
    isBottomBar: Boolean = false,
) {
    val scale = glowFactor * if (isBottomBar) 0.72f else 1f
    val primaryAlpha =
        (if (isDarkTheme) 0.14f else 0.09f)
            .times(scale)
            .coerceAtMost(if (isDarkTheme) 0.24f else 0.16f)
    val secondaryAlpha =
        (if (isDarkTheme) 0.05f else 0.03f)
            .times(scale)
            .coerceAtMost(if (isDarkTheme) 0.10f else 0.06f)
    val primaryCenter =
        Offset(
            x = size.width * if (isBottomBar) 0.14f else 0.25f,
            y = size.height * if (isBottomBar) 0.50f else 0.12f,
        )
    val secondaryCenter =
        Offset(
            x = size.width * if (isBottomBar) 0.86f else 0.80f,
            y = size.height * if (isBottomBar) 0.50f else 0.88f,
        )
    drawRect(
        brush =
            Brush.radialGradient(
                colors =
                    listOf(
                        accent.copy(alpha = primaryAlpha),
                        accent.copy(alpha = secondaryAlpha),
                        Color.Transparent,
                    ),
                center = primaryCenter,
                radius = minOf(size.width * 1.35f, size.height * 4.5f),
            ),
    )
    drawRect(
        brush =
            Brush.radialGradient(
                colors = listOf(accent.copy(alpha = secondaryAlpha), Color.Transparent),
                center = secondaryCenter,
                radius = minOf(size.width * 1.1f, size.height * 3.5f),
            ),
    )
    if (isLyricsTab) {
        drawRect(
            brush =
                Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = primaryAlpha * 0.85f), Color.Transparent),
                    center = Offset(x = size.width * 0.5f, y = size.height * 0.56f),
                    radius = size.width * 1.1f,
                ),
        )
    }
}

internal fun Modifier.sidebarFocusRing(
    isFocused: Boolean,
    accent: Color,
    shape: Shape = SidebarNavItemShape,
): Modifier = if (isFocused) this.border(SidebarFocusRingWidth, accent, shape) else this

@Composable
internal fun SidebarTooltip(
    text: String,
    anchor: TooltipAnchorPosition = TooltipAnchorPosition.End,
    content: @Composable () -> Unit,
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(anchor),
        tooltip = {
            PlainTooltip {
                Text(text = text, style = MeloType.labelSmall)
            }
        },
        state = rememberTooltipState(),
    ) {
        content()
    }
}

@Composable
internal fun SidebarSettingsButton(
    onOpenSettings: () -> Unit,
    buttonSize: Dp,
    tooltipAnchor: TooltipAnchorPosition,
) {
    val accent = MaterialTheme.colorScheme.primary
    val meloColors = LocalMeloColors.current
    val hasAvailableUpdate = LocalHasAvailableUpdate.current
    val settingsDescription =
        stringResource(
            if (hasAvailableUpdate) Res.string.nav_settings_update_available else Res.string.nav_settings,
        )
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()

    SidebarTooltip(text = settingsDescription, anchor = tooltipAnchor) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(buttonSize)
                    .clip(SidebarNavItemShape)
                    .background(
                        if (isHovered) {
                            meloColors.textPrimary.copy(alpha = SIDEBAR_HOVER_BG_ALPHA)
                        } else {
                            Color.Transparent
                        },
                    ).sidebarFocusRing(isFocused, accent)
                    .hoverable(interactionSource)
                    .semantics { contentDescription = settingsDescription }
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onOpenSettings,
                    ),
        ) {
            SettingsEntryUpdateBadge(showDot = hasAvailableUpdate, dotSize = 7.dp) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = null,
                    tint = if (isHovered) meloColors.textPrimary else meloColors.textSecondary,
                    modifier = Modifier.size(SidebarNavIconSize),
                )
            }
        }
    }
}
