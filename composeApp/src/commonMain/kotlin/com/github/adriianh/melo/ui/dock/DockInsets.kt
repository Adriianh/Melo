package com.github.adriianh.melo.ui.dock

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal val DockMiniPlayerHeight = 64.dp
internal val DockNavigationHeight = 64.dp
internal val DockDividerHeight = 1.dp
internal val DockDetachedSpacing = 10.dp
internal val DockBottomMargin = 8.dp
internal val DockHorizontalMargin = 8.dp
internal val DockCornerRadius = 12.dp
internal val DockSelectionBarClearance = 96.dp
internal val DockContentExtraPadding = 16.dp

@Immutable
data class DockInsets(
    val dockHeight: Dp = 0.dp,
    val systemBottomInset: Dp = 0.dp,
    val bottomMargin: Dp = DockBottomMargin,
) {
    val totalBottomInset: Dp
        get() =
            if (dockHeight > 0.dp) {
                dockHeight + bottomMargin + systemBottomInset
            } else {
                systemBottomInset
            }

    val contentBottomPadding: Dp
        get() = totalBottomInset + DockContentExtraPadding
}

@Stable
internal class DockInsetsHolder(
    initial: DockInsets = DockInsets(),
) {
    var insets: DockInsets by mutableStateOf(initial)
}

internal val LocalDockInsetsHolder = compositionLocalOf<DockInsetsHolder?> { null }

val LocalDockInsets = compositionLocalOf { DockInsets() }

val LocalAppAccent = compositionLocalOf<Color?> { null }

internal fun resolveDockHeight(
    hasTrack: Boolean,
    isNavVisible: Boolean,
    isUnified: Boolean,
    isDockHidden: Boolean = false,
): Dp {
    if (isDockHidden) return 0.dp
    return when {
        hasTrack && isNavVisible -> {
            val separator = if (isUnified) DockDividerHeight else DockDetachedSpacing
            DockMiniPlayerHeight + separator + DockNavigationHeight
        }
        hasTrack -> DockMiniPlayerHeight
        isNavVisible -> DockNavigationHeight
        else -> 0.dp
    }
}
