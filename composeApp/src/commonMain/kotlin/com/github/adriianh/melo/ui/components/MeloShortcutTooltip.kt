@file:Suppress("FunctionNaming", "LongParameterList", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TooltipState
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.shortcuts.KeyBinding
import com.github.adriianh.melo.shortcuts.KeyLabels
import com.github.adriianh.melo.shortcuts.LocalKeymap
import com.github.adriianh.melo.shortcuts.rememberKeyLabels
import com.github.adriianh.melo.ui.settings.shortcuts.KeyCapSequence
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.isMacOsPlatform
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

private const val HOVER_TOOLTIP_DELAY_MS = 600L

/**
 * Unified shortcut-aware tooltip that displays a control's label alongside the live primary
 * keybinding from [LocalKeymap]. If the action is unassigned or [actionId] is null, only [label]
 * is rendered. Opens after ~600 ms hover or on keyboard focus.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeloShortcutTooltip(
    label: String,
    actionId: String? = null,
    anchor: TooltipAnchorPosition = TooltipAnchorPosition.Above,
    interactionSource: MutableInteractionSource? = null,
    tooltipState: TooltipState = rememberTooltipState(),
    content: @Composable () -> Unit,
) {
    val keymap = LocalKeymap.current
    val binding = actionId?.let { keymap[it]?.firstOrNull() }
    val isMacOs = remember { isMacOsPlatform() }
    val keyLabels = rememberKeyLabels()

    DisposableEffect(tooltipState) {
        onDispose { tooltipState.dismiss() }
    }

    if (interactionSource != null) {
        val isHovered by interactionSource.collectIsHoveredAsState()
        val isFocused by interactionSource.collectIsFocusedAsState()
        LaunchedEffect(isHovered, isFocused) {
            when {
                isFocused -> tooltipState.show()
                isHovered -> {
                    delay(HOVER_TOOLTIP_DELAY_MS.milliseconds)
                    tooltipState.show()
                }
                else -> tooltipState.dismiss()
            }
        }
    }

    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(anchor),
        tooltip = {
            MeloShortcutTooltipBubble(
                label = label,
                binding = binding,
                isMacOs = isMacOs,
                keyLabels = keyLabels,
            )
        },
        state = tooltipState,
    ) {
        content()
    }
}

@Composable
internal fun MeloShortcutTooltipBubble(
    modifier: Modifier = Modifier,
    label: String,
    binding: KeyBinding?,
    isMacOs: Boolean,
    keyLabels: KeyLabels,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MeloColors.modalSurface,
        border = BorderStroke(1.dp, MeloColors.borderStrong),
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MeloType.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MeloColors.textPrimary,
                maxLines = 1,
            )
            if (binding != null) {
                KeyCapSequence(
                    binding = binding,
                    isMacOs = isMacOs,
                    labels = keyLabels,
                    compact = true,
                )
            }
        }
    }
}
