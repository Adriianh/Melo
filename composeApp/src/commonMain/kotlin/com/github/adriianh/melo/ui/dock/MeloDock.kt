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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
private const val NAV_COLOR_ANIM_MS = 180
internal const val DOCK_NAV_VISIBILITY_ANIM_MS = 420
private const val DOCK_NAV_FADE_ANIM_MS = 340

@Composable
internal fun MeloDock(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    hasTrack: Boolean,
    isNavVisible: Boolean,
    isUnified: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    appAccent: Color = LocalAppAccent.current ?: MaterialTheme.colorScheme.primary,
    miniPlayerContent: @Composable (Modifier) -> Unit,
) {
    val effectiveReduceMotion = reduceMotion || rememberPrefersReducedMotion()
    val meloColors = LocalMeloColors.current
    val surfaceColor = meloColors.surface1
    val borderColor = meloColors.playerBarBorder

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
                        .clip(DockContainerShape)
                        .background(surfaceColor)
                        .border(1.dp, borderColor, DockContainerShape),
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
                                color = borderColor.copy(alpha = 0.65f),
                            )
                        }
                        DockNavigationRow(
                            selectedTab = selectedTab,
                            onTabSelected = onTabSelected,
                            appAccent = appAccent,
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
                                .clip(DockContainerShape)
                                .background(surfaceColor)
                                .border(1.dp, borderColor, DockContainerShape),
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
                                .clip(DockContainerShape)
                                .background(surfaceColor)
                                .border(1.dp, borderColor, DockContainerShape),
                    ) {
                        DockNavigationRow(
                            selectedTab = selectedTab,
                            onTabSelected = onTabSelected,
                            appAccent = appAccent,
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
    appAccent: Color,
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
                appAccent = appAccent,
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
    appAccent: Color,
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
        targetValue = if (selected) appAccent.copy(alpha = 0.16f) else Color.Transparent,
        animationSpec = animSpec,
        label = "dockNavPillColor",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) appAccent else meloColors.textSecondary,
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
