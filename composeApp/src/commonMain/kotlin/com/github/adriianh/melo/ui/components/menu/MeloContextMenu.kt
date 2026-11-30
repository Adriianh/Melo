@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.components.menu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType

/**
 * Unified Melo-styled floating context menu (`Popup` + `Surface` 12dp + subtle border)
 * used across detail screens, library, search, and sidebar menus.
 */
@Composable
fun MeloContextMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.TopEnd,
    offset: IntOffset = IntOffset(0, 8),
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!expanded) return
    val bgColor =
        if (MeloColors.reduceTransparency) {
            MeloColors.surface1
        } else {
            MeloColors.glassSurface.copy(alpha = 0.96f)
        }
    Popup(
        alignment = alignment,
        offset = offset,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = bgColor,
            tonalElevation = 8.dp,
            shadowElevation = 14.dp,
            border = BorderStroke(1.dp, MeloColors.borderStrong),
            modifier = modifier.widthIn(min = 210.dp, max = 280.dp),
        ) {
            Column(
                modifier = Modifier.padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                content = content,
            )
        }
    }
}

@Composable
fun MeloContextMenuItem(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MeloColors.textPrimary,
    iconTint: Color = tint,
    destructive: Boolean = false,
) {
    val hoverSource = remember { MutableInteractionSource() }
    val isHovered by hoverSource.collectIsHoveredAsState()
    val effectiveTextColor = if (destructive) MaterialTheme.colorScheme.error else tint
    val effectiveIconColor = if (destructive) MaterialTheme.colorScheme.error else iconTint
    val hoverBg =
        when {
            !isHovered -> Color.Transparent
            destructive -> MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
            else -> MeloColors.surface2.copy(alpha = 0.85f)
        }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(hoverBg)
                .hoverable(hoverSource)
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = effectiveIconColor,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = text,
            style = MeloType.body,
            color = effectiveTextColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun MeloContextMenuDivider() {
    HorizontalDivider(
        color = MeloColors.border.copy(alpha = 0.3f),
        modifier = Modifier.padding(vertical = 4.dp, horizontal = 6.dp),
    )
}
