@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.components.controls

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType

@Composable
fun <T> SegmentedControl(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    fillMaxWidth: Boolean = true,
) {
    val widthModifier =
        if (fillMaxWidth) {
            modifier.fillMaxWidth()
        } else {
            modifier.width(IntrinsicSize.Max)
        }
    val containerShape = RoundedCornerShape(14.dp)
    Row(
        modifier =
            widthModifier
                .clip(containerShape)
                .background(MeloColors.pillSurface)
                .border(MeloColors.surfaceBorderWidth, MeloColors.pillBorder, containerShape)
                .padding(3.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (isSelected) MeloColors.pillElevatedSurface else Color.Transparent)
                        .clickable { onSelect(option) }
                        .padding(
                            horizontal = if (fillMaxWidth) 6.dp else 12.dp,
                            vertical = 7.dp,
                        ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label(option),
                    style = MeloType.labelSmall,
                    color = if (isSelected) MeloColors.textPrimary else MeloColors.textMuted,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}
