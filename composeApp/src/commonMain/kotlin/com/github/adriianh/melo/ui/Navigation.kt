@file:Suppress(
    "FunctionNaming",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import com.github.adriianh.melo.theme.LocalAppearanceState
import com.github.adriianh.melo.ui.dock.DockCornerRadius
import com.github.adriianh.melo.ui.dock.DockHorizontalMargin
import com.github.adriianh.melo.ui.dock.DockNavigationHeight
import com.github.adriianh.melo.ui.dock.DockNavigationRow
import com.github.adriianh.melo.ui.dock.mobileDockGlassSurface
import com.github.adriianh.melo.ui.navigation.MainTab
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.util.LocalMeloColors

internal val CompactBottomNavHeight = DockNavigationHeight
private val CompactNavCardShape = RoundedCornerShape(DockCornerRadius)

@Composable
internal fun FloatingNavigationBar(
    selectedTab: MainTab,
    onTabSelected: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean = true,
    reduceMotion: Boolean = false,
) {
    val meloColors = LocalMeloColors.current
    val effectiveReduceMotion =
        reduceMotion || LocalAppearanceState.current.isReducedMotion || rememberPrefersReducedMotion()
    val accent = MaterialTheme.colorScheme.primary

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = DockHorizontalMargin)
                .shadow(elevation = 6.dp, shape = CompactNavCardShape)
                .mobileDockGlassSurface(
                    shape = CompactNavCardShape,
                    accent = accent,
                    isDarkTheme = isDarkTheme,
                    reduceTransparency = meloColors.reduceTransparency,
                    fallbackSurface = meloColors.surface1,
                    fallbackBorder = meloColors.playerBarBorder,
                ),
        contentAlignment = Alignment.Center,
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
