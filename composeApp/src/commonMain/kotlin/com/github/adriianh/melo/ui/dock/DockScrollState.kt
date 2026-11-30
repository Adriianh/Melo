package com.github.adriianh.melo.ui.dock

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal val DockScrollHideThreshold: Dp = 84.dp
internal val DockScrollShowThreshold: Dp = 36.dp

@Stable
internal class DockScrollState(
    initialNavVisible: Boolean = true,
    private val hideThresholdPx: Float = 84f,
    private val showThresholdPx: Float = 36f,
) {
    var isNavVisible: Boolean by mutableStateOf(initialNavVisible)
        private set

    private var accumulatedDeltaPx: Float = 0f

    val nestedScrollConnection: NestedScrollConnection =
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (available.y != 0f) {
                    onScrollDelta(deltaY = available.y, isAtTop = false)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                // Reaching the top of the list (unconsumed downward drag) always reveals navigation.
                if (available.y > 0f && consumed.y == 0f) {
                    show()
                }
                return Offset.Zero
            }
        }

    fun show() {
        isNavVisible = true
        accumulatedDeltaPx = 0f
    }

    /**
     * Processes a vertical scroll delta following Compose [NestedScrollConnection] sign convention:
     * negative [deltaY] scrolls down (content moves up -> hide nav),
     * positive [deltaY] scrolls up (content moves down -> show nav).
     */
    fun onScrollDelta(
        deltaY: Float,
        isAtTop: Boolean = false,
    ) {
        if (isAtTop) {
            show()
            return
        }
        if (deltaY == 0f) return

        val reversedDirection =
            (deltaY > 0f && accumulatedDeltaPx < 0f) ||
                (deltaY < 0f && accumulatedDeltaPx > 0f)
        if (reversedDirection) {
            accumulatedDeltaPx = 0f
        }

        accumulatedDeltaPx += deltaY

        when {
            accumulatedDeltaPx <= -hideThresholdPx -> {
                isNavVisible = false
                accumulatedDeltaPx = 0f
            }
            accumulatedDeltaPx >= showThresholdPx -> {
                isNavVisible = true
                accumulatedDeltaPx = 0f
            }
        }
    }

    companion object {
        fun saver(
            hideThresholdPx: Float,
            showThresholdPx: Float,
        ): Saver<DockScrollState, Boolean> =
            Saver(
                save = { it.isNavVisible },
                restore = { savedVisible ->
                    DockScrollState(
                        initialNavVisible = savedVisible,
                        hideThresholdPx = hideThresholdPx,
                        showThresholdPx = showThresholdPx,
                    )
                },
            )
    }
}

@Composable
internal fun rememberDockScrollState(
    hideThreshold: Dp = DockScrollHideThreshold,
    showThreshold: Dp = DockScrollShowThreshold,
): DockScrollState {
    val density = LocalDensity.current
    val hideThresholdPx = with(density) { hideThreshold.toPx() }
    val showThresholdPx = with(density) { showThreshold.toPx() }
    return rememberSaveable(
        hideThresholdPx,
        showThresholdPx,
        saver = DockScrollState.saver(hideThresholdPx, showThresholdPx),
    ) {
        DockScrollState(
            initialNavVisible = true,
            hideThresholdPx = hideThresholdPx,
            showThresholdPx = showThresholdPx,
        )
    }
}
