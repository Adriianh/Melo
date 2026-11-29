@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.sidebar_nav_landmark
import com.github.adriianh.melo.ui.navigation.MainTab
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.util.LocalMeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

internal val CompactBottomNavHeight = 72.dp
private val CompactNavCapsuleShape = RoundedCornerShape(36.dp)
private val CompactNavActivePillShape = RoundedCornerShape(15.dp)
private val CompactNavActivePillWidth = 56.dp
private val CompactNavActivePillHeight = 30.dp
private val CompactNavDarkTop = Color(0xFF141722)
private val CompactNavDarkBottom = Color(0xFF0B0D14)
private val CompactNavLightTop = Color(0xFFF5F7FB)
private val CompactNavLightBottom = Color(0xFFE8ECF4)
private const val NAV_ANIM_MS = 180

@Composable
internal fun FloatingNavigationBar(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = true,
    reduceMotion: Boolean = false,
) {
    val meloColors = LocalMeloColors.current
    val effectiveReduceMotion = reduceMotion || rememberPrefersReducedMotion()
    val navLandmark = stringResource(Res.string.sidebar_nav_landmark)

    val surfaceBrush =
        when {
            meloColors.reduceTransparency -> SolidColor(meloColors.surface0)
            isDarkTheme ->
                Brush.verticalGradient(
                    listOf(
                        CompactNavDarkTop.copy(alpha = 0.86f),
                        CompactNavDarkBottom.copy(alpha = 0.94f),
                    ),
                )
            else ->
                Brush.verticalGradient(
                    listOf(
                        CompactNavLightTop.copy(alpha = 0.90f),
                        CompactNavLightBottom.copy(alpha = 0.96f),
                    ),
                )
        }
    val borderColor =
        when {
            meloColors.reduceTransparency -> meloColors.border
            isDarkTheme -> Color.White.copy(alpha = 0.14f)
            else -> Color.Black.copy(alpha = 0.10f)
        }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 360.dp)
                .height(CompactBottomNavHeight)
                .shadow(elevation = 10.dp, shape = CompactNavCapsuleShape)
                .clip(CompactNavCapsuleShape)
                .background(surfaceBrush)
                .border(1.dp, borderColor, CompactNavCapsuleShape)
                .semantics { contentDescription = navLandmark },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MainTab.entries.forEach { tab ->
                CompactFloatingNavItem(
                    selected = selectedTab == tab,
                    onClick = { onTabSelected(tab) },
                    icon = tab.icon,
                    label = stringResource(tab.titleRes),
                    reduceMotion = effectiveReduceMotion,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun CompactFloatingNavItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector,
    label: String,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val meloColors = LocalMeloColors.current
    val accent = MaterialTheme.colorScheme.primary
    val interactionSource = remember { MutableInteractionSource() }
    val animSpec =
        if (reduceMotion) snap<Color>() else tween(durationMillis = NAV_ANIM_MS, easing = FastOutSlowInEasing)

    val pillColor by animateColorAsState(
        targetValue = if (selected) accent.copy(alpha = 0.16f) else Color.Transparent,
        animationSpec = animSpec,
        label = "compactNavPillColor",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) accent else meloColors.textSecondary,
        animationSpec = animSpec,
        label = "compactNavContentColor",
    )

    Column(
        modifier =
            modifier
                .fillMaxHeight()
                .clip(RoundedCornerShape(24.dp))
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
                    .width(CompactNavActivePillWidth)
                    .height(CompactNavActivePillHeight)
                    .clip(CompactNavActivePillShape)
                    .background(pillColor),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            text = label,
            style = MeloType.labelSmall.copy(fontSize = 12.sp),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
