@file:Suppress(
    "FunctionNaming",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_decrease_value
import com.github.adriianh.melo.resources.a11y_increase_value
import com.github.adriianh.melo.resources.settings_custom_reset
import com.github.adriianh.melo.ui.components.controls.MeloSlider
import com.github.adriianh.melo.ui.components.controls.SegmentedControl
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@Composable
internal fun <T> SettingOptionGrid(
    options: List<T>,
    isSelected: (T) -> Boolean,
    onSelect: (T) -> Unit,
    title: (T) -> String,
    modifier: Modifier = Modifier,
    hint: (T) -> String? = { null },
    minCellWidth: Dp = 104.dp,
    enabled: Boolean = true,
) {
    if (options.isEmpty()) return
    val gap = 8.dp

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth().selectableGroup(),
    ) {
        val maxCols = ((maxWidth + gap) / (minCellWidth + gap)).toInt().coerceIn(1, options.size)
        val cols =
            if (maxCols <= 1) {
                1
            } else {
                (maxCols downTo 2).firstOrNull { options.size % it == 0 } ?: maxCols
            }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            options.chunked(cols).forEach { rowOptions ->
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    rowOptions.forEach { option ->
                        val selected = isSelected(option)
                        SettingOptionCell(
                            title = title(option),
                            hint = hint(option),
                            selected = selected,
                            enabled = enabled,
                            onClick = { onSelect(option) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                    repeat(cols - rowOptions.size) {
                        Spacer(modifier = Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingOptionCell(
    title: String,
    hint: String?,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(12.dp)
    val cellModifier =
        modifier
            .heightIn(min = 56.dp)
            .clip(shape)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)

    Surface(
        shape = shape,
        color = if (selected) accent.copy(alpha = 0.2f) else MeloColors.surface2,
        border = BorderStroke(1.dp, if (selected) accent else MeloColors.border),
        modifier = cellModifier,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            SettingOptionCellText(
                title = title,
                hint = hint,
                selected = selected,
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = accent,
                    modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun SettingOptionCellText(
    title: String,
    hint: String?,
    selected: Boolean,
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = title,
            style = MeloType.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) accent else MeloColors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (!hint.isNullOrBlank()) {
            Text(
                text = hint,
                style = MeloType.labelSmall,
                color = if (selected) accent.copy(alpha = 0.85f) else MeloColors.textSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun <T> SettingPresetWithCustomRow(
    title: String,
    subtitle: String,
    options: List<T>,
    selected: T,
    isCustomSelected: Boolean,
    onSelect: (T) -> Unit,
    optionLabel: (T) -> String,
    customValue: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    step: Float,
    valueLabel: (Float) -> String,
    onCustomValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    disabledNote: String? = null,
    onResetCustom: (() -> Unit)? = null,
) {
    SettingChoiceRow(
        title = title,
        subtitle = subtitle,
        enabled = enabled,
        disabledNote = disabledNote,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SegmentedControl(
                options = options,
                selected = selected,
                onSelect = { option ->
                    if (enabled) onSelect(option)
                },
                label = optionLabel,
                fillMaxWidth = true,
            )

            AnimatedVisibility(
                visible = isCustomSelected && enabled,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                SettingSliderControl(
                    value = customValue,
                    valueRange = valueRange,
                    step = step,
                    valueLabel = valueLabel(customValue),
                    a11yLabel = title,
                    onValueChange = onCustomValueChange,
                    onReset = onResetCustom,
                )
            }
        }
    }
}

@Composable
internal fun SettingSliderRow(
    title: String,
    subtitle: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    step: Float,
    valueLabel: (Float) -> String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    disabledNote: String? = null,
    onReset: (() -> Unit)? = null,
) {
    SettingChoiceRow(
        title = title,
        subtitle = subtitle,
        enabled = enabled,
        disabledNote = disabledNote,
        modifier = modifier,
    ) {
        SettingSliderControl(
            value = value,
            valueRange = valueRange,
            step = step,
            valueLabel = valueLabel(value),
            a11yLabel = title,
            onValueChange = onValueChange,
            enabled = enabled,
            onReset = onReset,
        )
    }
}

@Suppress("LongMethod")
@Composable
internal fun SettingSliderControl(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    step: Float,
    valueLabel: String,
    a11yLabel: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onReset: (() -> Unit)? = null,
) {
    val accent = MaterialTheme.colorScheme.primary
    val safeStep = step.coerceAtLeast(0.001f)

    fun snap(raw: Float): Float {
        val clamped = raw.coerceIn(valueRange)
        val steps = ((clamped - valueRange.start) / safeStep).roundToInt()
        return (valueRange.start + steps * safeStep).coerceIn(valueRange)
    }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MeloColors.surface2.copy(alpha = 0.55f))
                .border(1.dp, MeloColors.border, RoundedCornerShape(10.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IconButton(
            onClick = { onValueChange(snap(value - safeStep)) },
            enabled = enabled && value > valueRange.start + safeStep * 0.25f,
            modifier = Modifier.size(32.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Remove,
                contentDescription = stringResource(Res.string.a11y_decrease_value),
                tint = MeloColors.textPrimary,
                modifier = Modifier.size(16.dp),
            )
        }

        MeloSlider(
            value = value.coerceIn(valueRange),
            onValueChange = { onValueChange(snap(it)) },
            enabled = enabled,
            valueRange = valueRange,
            activeColor = accent,
            inactiveColor = MeloColors.borderStrong,
            thumbColor = Color.White,
            alwaysShowThumb = true,
            trackHeight = 4.dp,
            hoverTrackHeight = 5.dp,
            thumbRadius = 5.dp,
            hitTargetHeight = 28.dp,
            a11yLabel = a11yLabel,
            a11yValueDescription = valueLabel,
            modifier = Modifier.weight(1f),
        )

        IconButton(
            onClick = { onValueChange(snap(value + safeStep)) },
            enabled = enabled && value < valueRange.endInclusive - safeStep * 0.25f,
            modifier = Modifier.size(32.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = stringResource(Res.string.a11y_increase_value),
                tint = MeloColors.textPrimary,
                modifier = Modifier.size(16.dp),
            )
        }

        Surface(
            shape = RoundedCornerShape(6.dp),
            color = accent.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        ) {
            Text(
                text = valueLabel,
                style = MeloType.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accent,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }

        if (onReset != null) {
            IconButton(
                onClick = onReset,
                enabled = enabled,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.RestartAlt,
                    contentDescription = stringResource(Res.string.settings_custom_reset),
                    tint = MeloColors.textSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
