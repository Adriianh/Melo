@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.dock

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.SurfaceStyle
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.sidebar_nav_landmark
import com.github.adriianh.melo.ui.navigation.MainTab
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.util.LocalMeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

private val DockContainerShape = RoundedCornerShape(DockCornerRadius)
private val NavActivePillShape = RoundedCornerShape(15.dp)
private val NavActivePillWidth = 56.dp
private val NavActivePillHeight = 30.dp
private val DockGlassDarkTop = Color(0xFF141620)
private val DockGlassDarkBottom = Color(0xFF0C0E15)
private val DockGlassLightTop = Color(0xFFF5F7FB)
private val DockGlassLightBottom = Color(0xFFE9EDF5)
private const val NAV_COLOR_ANIM_MS = 180
internal const val DOCK_NAV_VISIBILITY_ANIM_MS = 420
private const val DOCK_NAV_FADE_ANIM_MS = 340

private fun resolveDockGlassSurfaceBrush(
    isDarkTheme: Boolean,
    surfaceStyle: SurfaceStyle,
    fallbackSurface: Color,
): Brush {
    if (surfaceStyle == SurfaceStyle.SOLID) return SolidColor(fallbackSurface)
    val isOutline = surfaceStyle == SurfaceStyle.OUTLINE
    val (topAlpha, bottomAlpha) =
        when {
            isOutline -> if (isDarkTheme) 0.68f to 0.78f else 0.72f to 0.82f
            else -> if (isDarkTheme) 0.78f to 0.88f else 0.82f to 0.90f
        }
    val topColor = if (isDarkTheme) DockGlassDarkTop else DockGlassLightTop
    val bottomColor = if (isDarkTheme) DockGlassDarkBottom else DockGlassLightBottom
    return Brush.verticalGradient(
        colors = listOf(topColor.copy(alpha = topAlpha), bottomColor.copy(alpha = bottomAlpha)),
    )
}

private fun resolveDockGlassBorderBrush(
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
                        Color.White.copy(alpha = 0.20f),
                        accent.copy(alpha = (0.24f * glowFactor).coerceAtMost(0.36f)),
                        Color.White.copy(alpha = 0.09f),
                        Color.White.copy(alpha = 0.05f),
                    ),
            )
        glowFactor > 0f ->
            Brush.linearGradient(
                colors =
                    listOf(
                        Color.White.copy(alpha = 0.60f),
                        accent.copy(alpha = (0.18f * glowFactor).coerceAtMost(0.28f)),
                        Color.Black.copy(alpha = 0.09f),
                    ),
            )
        isDarkTheme ->
            Brush.verticalGradient(
                colors =
                    listOf(
                        Color.White.copy(alpha = 0.16f),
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
internal fun Modifier.mobileDockGlassSurface(
    shape: RoundedCornerShape,
    accent: Color,
    isDarkTheme: Boolean,
    reduceTransparency: Boolean,
    fallbackSurface: Color,
    fallbackBorder: Color,
    glowFactor: Float = 1f,
    surfaceStyle: SurfaceStyle = if (reduceTransparency) SurfaceStyle.SOLID else SurfaceStyle.GLASS,
    outlineBorder: Color = fallbackBorder,
): Modifier {
    val effectiveStyle = if (reduceTransparency) SurfaceStyle.SOLID else surfaceStyle
    val isSolid = effectiveStyle == SurfaceStyle.SOLID
    val surfaceBrush = resolveDockGlassSurfaceBrush(isDarkTheme, effectiveStyle, fallbackSurface)
    val borderBrush =
        resolveDockGlassBorderBrush(accent, isDarkTheme, effectiveStyle, fallbackBorder, outlineBorder, glowFactor)
    val borderWidth = if (effectiveStyle == SurfaceStyle.OUTLINE) 1.5.dp else 1.dp
    val primaryGlowAlpha =
        if (isDarkTheme) {
            (0.18f * glowFactor).coerceAtMost(0.30f)
        } else {
            (0.10f * glowFactor).coerceAtMost(0.18f)
        }
    val secondaryGlowAlpha =
        if (isDarkTheme) {
            (0.06f * glowFactor).coerceAtMost(0.12f)
        } else {
            (0.03f * glowFactor).coerceAtMost(0.07f)
        }
    val sheenColor = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.34f)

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
                            endY = size.height * 0.32f,
                        ),
                )
            }
            if (!isSolid && glowFactor > 0f) {
                drawRect(
                    brush =
                        Brush.radialGradient(
                            colors =
                                listOf(
                                    accent.copy(alpha = primaryGlowAlpha),
                                    accent.copy(alpha = secondaryGlowAlpha),
                                    Color.Transparent,
                                ),
                            center = Offset(x = size.width * 0.25f, y = size.height * 0.15f),
                            radius = size.width * 1.15f,
                        ),
                )
            }
        }.border(borderWidth, borderBrush, shape)
}

@Composable
internal fun MeloDock(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    hasTrack: Boolean,
    isNavVisible: Boolean,
    isUnified: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = LocalMeloColors.current.isDark,
    glowFactor: Float = 1f,
    accent: Color = MaterialTheme.colorScheme.primary,
    miniPlayerContent: @Composable (Modifier) -> Unit,
) {
    val effectiveReduceMotion = reduceMotion || rememberPrefersReducedMotion()
    val meloColors = LocalMeloColors.current
    val surfaceColor = meloColors.surface1
    val borderColor = meloColors.playerBarBorder
    val effectiveGlow = if (meloColors.reduceTransparency) 0f else glowFactor

    if (!hasTrack && !isNavVisible) return

    val navEnter =
        if (effectiveReduceMotion) {
            EnterTransition.None
        } else {
            expandVertically(
                expandFrom = Alignment.Bottom,
                animationSpec = tween(durationMillis = DOCK_NAV_VISIBILITY_ANIM_MS, easing = FastOutSlowInEasing),
            ) + fadeIn(animationSpec = tween(durationMillis = DOCK_NAV_FADE_ANIM_MS, easing = FastOutSlowInEasing))
        }
    val navExit =
        if (effectiveReduceMotion) {
            ExitTransition.None
        } else {
            shrinkVertically(
                shrinkTowards = Alignment.Bottom,
                animationSpec = tween(durationMillis = DOCK_NAV_VISIBILITY_ANIM_MS, easing = FastOutSlowInEasing),
            ) + fadeOut(animationSpec = tween(durationMillis = DOCK_NAV_FADE_ANIM_MS, easing = FastOutSlowInEasing))
        }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = DockHorizontalMargin)
                .padding(bottom = DockBottomMargin),
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (isUnified) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .shadow(elevation = 8.dp, shape = DockContainerShape)
                        .mobileDockGlassSurface(
                            shape = DockContainerShape,
                            accent = accent,
                            isDarkTheme = isDarkTheme,
                            reduceTransparency = meloColors.reduceTransparency,
                            fallbackSurface = surfaceColor,
                            fallbackBorder = borderColor,
                            glowFactor = effectiveGlow,
                            surfaceStyle = meloColors.surfaceStyle,
                            outlineBorder = meloColors.glassBorder,
                        ),
            ) {
                if (hasTrack) {
                    miniPlayerContent(Modifier.fillMaxWidth())
                }
                AnimatedVisibility(
                    visible = isNavVisible,
                    enter = navEnter,
                    exit = navExit,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (hasTrack) {
                            HorizontalDivider(
                                thickness = DockDividerHeight,
                                color = borderColor.copy(alpha = 0.55f),
                            )
                        }
                        DockNavigationRow(
                            selectedTab = selectedTab,
                            onTabSelected = onTabSelected,
                            accent = accent,
                            reduceMotion = effectiveReduceMotion,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(DockDetachedSpacing),
            ) {
                if (hasTrack) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .shadow(elevation = 6.dp, shape = DockContainerShape)
                                .mobileDockGlassSurface(
                                    shape = DockContainerShape,
                                    accent = accent,
                                    isDarkTheme = isDarkTheme,
                                    reduceTransparency = meloColors.reduceTransparency,
                                    fallbackSurface = surfaceColor,
                                    fallbackBorder = borderColor,
                                    glowFactor = effectiveGlow,
                                    surfaceStyle = meloColors.surfaceStyle,
                                    outlineBorder = meloColors.glassBorder,
                                ),
                    ) {
                        miniPlayerContent(Modifier.fillMaxWidth())
                    }
                }
                AnimatedVisibility(
                    visible = isNavVisible,
                    enter = navEnter,
                    exit = navExit,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .shadow(elevation = 6.dp, shape = DockContainerShape)
                                .mobileDockGlassSurface(
                                    shape = DockContainerShape,
                                    accent = accent,
                                    isDarkTheme = isDarkTheme,
                                    reduceTransparency = meloColors.reduceTransparency,
                                    fallbackSurface = surfaceColor,
                                    fallbackBorder = borderColor,
                                    glowFactor = effectiveGlow,
                                    surfaceStyle = meloColors.surfaceStyle,
                                    outlineBorder = meloColors.glassBorder,
                                ),
                    ) {
                        DockNavigationRow(
                            selectedTab = selectedTab,
                            onTabSelected = onTabSelected,
                            accent = accent,
                            reduceMotion = effectiveReduceMotion,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun DockNavigationRow(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    accent: Color,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val navLandmark = stringResource(Res.string.sidebar_nav_landmark)

    Row(
        modifier =
            modifier
                .height(DockNavigationHeight)
                .padding(horizontal = 8.dp)
                .semantics { contentDescription = navLandmark },
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MainTab.entries.forEach { tab ->
            DockNavigationItem(
                selected = selectedTab == tab,
                onClick = { onTabSelected(tab) },
                icon = tab.icon,
                label = stringResource(tab.titleRes),
                accent = accent,
                reduceMotion = reduceMotion,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DockNavigationItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
    accent: Color,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val meloColors = LocalMeloColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val animSpec =
        if (reduceMotion) {
            snap<Color>()
        } else {
            tween(durationMillis = NAV_COLOR_ANIM_MS, easing = FastOutSlowInEasing)
        }

    val pillColor by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.16f) else Color.Transparent,
        animationSpec = animSpec,
        label = "dockNavPillColor",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) accent else meloColors.textSecondary,
        animationSpec = animSpec,
        label = "dockNavContentColor",
    )

    Column(
        modifier =
            modifier
                .fillMaxHeight()
                .clip(DockContainerShape)
                .semantics {
                    this.selected = selected
                    contentDescription = label
                }.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Tab,
                    onClick = onClick,
                ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .width(NavActivePillWidth)
                    .height(NavActivePillHeight)
                    .clip(NavActivePillShape)
                    .background(pillColor),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            text = label,
            style = MeloType.labelSmall.copy(fontSize = 12.sp),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
