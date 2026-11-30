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
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.nav_settings
import com.github.adriianh.melo.resources.nav_settings_update_available
import com.github.adriianh.melo.ui.settings.LocalHasAvailableUpdate
import com.github.adriianh.melo.ui.settings.SettingsEntryUpdateBadge
import com.github.adriianh.melo.util.LocalMeloColors
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

internal val SidebarFocusRingWidth = 2.dp
internal val SidebarNavItemHeight = 44.dp
internal val SidebarRailItemSize = 48.dp
internal val SidebarNavIconSize = 20.dp
internal val SidebarPlaylistCoverExpandedSize = 32.dp
internal val SidebarPlaylistCoverRailSize = 40.dp
internal const val SIDEBAR_ACTIVE_PILL_ALPHA = 0.14f
internal const val SIDEBAR_HOVER_BG_ALPHA = 0.08f
internal val SidebarNavItemShape = RoundedCornerShape(12.dp)
internal val SidebarPlaylistRowShape = RoundedCornerShape(10.dp)

private val SidebarDarkSurfaceTop = Color(0xFF12141C)
private val SidebarDarkSurfaceBottom = Color(0xFF0A0B10)
private val SidebarLightSurfaceTop = Color(0xFFF3F5F9)
private val SidebarLightSurfaceBottom = Color(0xFFE7EBF2)

private fun resolveSidebarSurfaceBrush(
    isDarkTheme: Boolean,
    reduceTransparency: Boolean,
    fallbackSurface: Color,
): Brush =
    when {
        reduceTransparency -> SolidColor(fallbackSurface)
        isDarkTheme ->
            Brush.verticalGradient(
                colors =
                    listOf(
                        SidebarDarkSurfaceTop.copy(alpha = 0.44f),
                        SidebarDarkSurfaceBottom.copy(alpha = 0.58f),
                    ),
            )
        else ->
            Brush.verticalGradient(
                colors =
                    listOf(
                        SidebarLightSurfaceTop.copy(alpha = 0.52f),
                        SidebarLightSurfaceBottom.copy(alpha = 0.66f),
                    ),
            )
    }

private fun resolveSidebarBorderBrush(
    accent: Color,
    isDarkTheme: Boolean,
    reduceTransparency: Boolean,
    fallbackBorder: Color,
    glowFactor: Float,
): Brush =
    when {
        reduceTransparency -> SolidColor(fallbackBorder)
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
): Modifier {
    val surfaceBrush = resolveSidebarSurfaceBrush(isDarkTheme, reduceTransparency, fallbackSurface)
    val borderBrush = resolveSidebarBorderBrush(accent, isDarkTheme, reduceTransparency, fallbackBorder, glowFactor)
    val primaryGlowAlpha =
        if (isDarkTheme) {
            (0.14f * glowFactor).coerceAtMost(0.24f)
        } else {
            (0.09f * glowFactor).coerceAtMost(0.16f)
        }
    val secondaryGlowAlpha =
        if (isDarkTheme) {
            (0.05f * glowFactor).coerceAtMost(0.10f)
        } else {
            (0.03f * glowFactor).coerceAtMost(0.06f)
        }
    val sheenColor = if (isDarkTheme) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.30f)

    return this
        .clip(shape)
        .background(surfaceBrush)
        .drawBehind {
            if (!reduceTransparency) {
                drawRect(
                    brush =
                        Brush.verticalGradient(
                            colors = listOf(sheenColor, Color.Transparent),
                            startY = 0f,
                            endY = size.height * 0.28f,
                        ),
                )
            }
            if (!reduceTransparency && glowFactor > 0f) {
                drawRect(
                    brush =
                        Brush.radialGradient(
                            colors =
                                listOf(
                                    accent.copy(alpha = primaryGlowAlpha),
                                    accent.copy(alpha = secondaryGlowAlpha),
                                    Color.Transparent,
                                ),
                            center = Offset(x = size.width * 0.25f, y = size.height * 0.12f),
                            radius = size.width * 1.35f,
                        ),
                )
                drawRect(
                    brush =
                        Brush.radialGradient(
                            colors =
                                listOf(
                                    accent.copy(alpha = secondaryGlowAlpha),
                                    Color.Transparent,
                                ),
                            center = Offset(x = size.width * 0.8f, y = size.height * 0.88f),
                            radius = size.width * 1.1f,
                        ),
                )
            }
        }.border(1.dp, borderBrush, shape)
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
internal fun SidebarPlaylistArtwork(
    title: String,
    artworkUrl: String?,
    size: Dp,
    cornerRadius: Dp,
) {
    val shape = RoundedCornerShape(cornerRadius)
    if (!artworkUrl.isNullOrBlank()) {
        MeloAsyncImage(
            url = artworkUrl,
            contentDescription = title,
            size = size,
            shape = shape,
        )
    } else {
        Surface(
            shape = shape,
            color = MeloColors.surface2,
            modifier = Modifier.size(size),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                    contentDescription = null,
                    tint = MeloColors.textMuted,
                    modifier = Modifier.size(size * 0.52f),
                )
            }
        }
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
