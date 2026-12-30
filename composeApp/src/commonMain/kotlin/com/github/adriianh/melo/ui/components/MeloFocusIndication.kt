package com.github.adriianh.melo.ui.components

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.dp
import com.github.adriianh.melo.shortcuts.LocalKeyboardNavigationController
import kotlinx.coroutines.launch
import kotlin.math.abs

private val FOCUS_RING_STROKE = 2.dp
private val FOCUS_RING_MAX_CORNER = 10.dp
private val SQUARE_PILL_MAX_SIZE = 48.dp
private val SQUARE_TOLERANCE = 4.dp
private const val FOCUS_FILL_ALPHA = 0.12f

/**
 * Global [IndicationNodeFactory] wrapping the default Material 3 ripple so every focusable
 * interactive composable draws a clear accent focus outline whenever keyboard navigation (`Tab` /
 * arrows / `hjkl`) is active, without interfering with normal mouse clicks.
 */
internal class MeloFocusIndication(
    private val base: IndicationNodeFactory,
    private val ringColor: Color,
) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        MeloFocusIndicationNode(
            baseNode = base.create(interactionSource),
            interactionSource = interactionSource,
            ringColor = ringColor,
        )

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MeloFocusIndication) return false
        return base == other.base && ringColor == other.ringColor
    }

    override fun hashCode(): Int = 31 * base.hashCode() + ringColor.hashCode()
}

private class MeloFocusIndicationNode(
    baseNode: DelegatableNode,
    private val interactionSource: InteractionSource,
    private val ringColor: Color,
) : DelegatingNode(),
    DrawModifierNode,
    CompositionLocalConsumerModifierNode {
    private var isFocused = false

    init {
        delegate(baseNode)
    }

    override fun onAttach() {
        coroutineScope.launch {
            var focusCount = 0
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is FocusInteraction.Focus -> focusCount++
                    is FocusInteraction.Unfocus -> focusCount = (focusCount - 1).coerceAtLeast(0)
                }
                val nextFocused = focusCount > 0
                if (nextFocused != isFocused) {
                    isFocused = nextFocused
                    invalidateDraw()
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val isKeyboardNavActive = currentValueOf(LocalKeyboardNavigationController).isActive
        if (!isFocused || !isKeyboardNavActive) return

        val strokePx = FOCUS_RING_STROKE.toPx()
        val halfStroke = strokePx / 2f
        val minDim = minOf(size.width, size.height)
        val maxDim = maxOf(size.width, size.height)
        val isSmallSquare =
            maxDim <= SQUARE_PILL_MAX_SIZE.toPx() && abs(size.width - size.height) <= SQUARE_TOLERANCE.toPx()
        val radiusPx = if (isSmallSquare) minDim / 2f else minOf(FOCUS_RING_MAX_CORNER.toPx(), minDim / 2f)
        val cornerRadius = CornerRadius(radiusPx, radiusPx)

        drawRoundRect(
            color = ringColor.copy(alpha = FOCUS_FILL_ALPHA),
            cornerRadius = cornerRadius,
        )
        drawRoundRect(
            color = ringColor,
            topLeft = Offset(halfStroke, halfStroke),
            size = Size((size.width - strokePx).coerceAtLeast(0f), (size.height - strokePx).coerceAtLeast(0f)),
            cornerRadius = cornerRadius,
            style = Stroke(width = strokePx),
        )
    }
}
