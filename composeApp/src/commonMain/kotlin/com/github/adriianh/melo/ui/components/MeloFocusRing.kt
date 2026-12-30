package com.github.adriianh.melo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.adriianh.melo.shortcuts.LocalKeyboardNavigationController

private const val FOCUS_RING_BG_ALPHA = 0.10f

/**
 * Draws a consistent high-contrast focus ring whenever the modified composable holds keyboard
 * focus during keyboard navigation (`Tab` / arrows / `hjkl`).
 */
fun Modifier.meloFocusRing(
    shape: Shape = RoundedCornerShape(10.dp),
    color: Color? = null,
    width: Dp = 2.dp,
): Modifier =
    composed {
        var isFocused by remember { mutableStateOf(false) }
        val keyboardNav = LocalKeyboardNavigationController.current
        val ringColor = color ?: MaterialTheme.colorScheme.primary
        this
            .onFocusChanged { isFocused = it.isFocused }
            .then(
                if (isFocused && keyboardNav.isActive) {
                    Modifier
                        .background(ringColor.copy(alpha = FOCUS_RING_BG_ALPHA), shape)
                        .border(width, ringColor, shape)
                } else {
                    Modifier
                },
            )
    }
