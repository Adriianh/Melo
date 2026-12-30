@file:OptIn(ExperimentalMaterial3Api::class)
@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.sidebar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewSidebar
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.shortcuts.ActionIds
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_melo_logo
import com.github.adriianh.melo.resources.ic_melo_mark
import com.github.adriianh.melo.resources.shortcut_action_window_toggle_sidebar_title
import com.github.adriianh.melo.resources.sidebar_collapse_tooltip
import com.github.adriianh.melo.resources.sidebar_search
import com.github.adriianh.melo.resources.sidebar_search_tooltip
import com.github.adriianh.melo.resources.sidebar_state_expanded
import com.github.adriianh.melo.shortcuts.KeyLabelFormatter
import com.github.adriianh.melo.shortcuts.LocalKeymap
import com.github.adriianh.melo.shortcuts.rememberKeyLabels
import com.github.adriianh.melo.util.LocalMeloColors
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.isMacOsPlatform
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SidebarExpandedHeader(
    onLogoClick: () -> Unit,
    onToggleCollapsed: () -> Unit,
    compactVertical: Boolean = false,
) {
    val accent = MaterialTheme.colorScheme.primary
    val keymap = LocalKeymap.current
    val isMacOs = remember { isMacOsPlatform() }
    val keyLabels = rememberKeyLabels()
    val shortcut =
        keymap[ActionIds.WINDOW_TOGGLE_SIDEBAR]
            ?.firstOrNull()
            ?.let { KeyLabelFormatter.compactShortcutLabel(it, isMacOs, keyLabels) }
    val collapseTooltip =
        if (shortcut != null) {
            stringResource(Res.string.sidebar_collapse_tooltip, shortcut)
        } else {
            stringResource(Res.string.shortcut_action_window_toggle_sidebar_title)
        }
    val expandedStateText = stringResource(Res.string.sidebar_state_expanded)
    val toggleInteraction = remember { MutableInteractionSource() }
    val isToggleHovered by toggleInteraction.collectIsHoveredAsState()
    val isToggleFocused by toggleInteraction.collectIsFocusedAsState()
    val buttonSize = if (compactVertical) SidebarCompactNavItemHeight else SidebarNavItemHeight

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (compactVertical) 6.dp else 10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier =
                Modifier
                    .weight(1f, fill = false)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onLogoClick)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
        ) {
            Icon(
                painter = painterResource(Res.drawable.ic_melo_mark),
                contentDescription = stringResource(Res.string.a11y_melo_logo),
                tint = accent,
                modifier = Modifier.size(if (compactVertical) 24.dp else 26.dp),
            )
            Text(
                text = "Melo",
                style = MeloType.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MeloColors.textPrimary,
                maxLines = 1,
            )
        }

        SidebarTooltip(text = collapseTooltip, anchor = TooltipAnchorPosition.Above) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(buttonSize)
                        .clip(SidebarNavItemShape)
                        .background(
                            if (isToggleHovered) {
                                MeloColors.textPrimary.copy(alpha = SIDEBAR_HOVER_BG_ALPHA)
                            } else {
                                Color.Transparent
                            },
                        ).sidebarFocusRing(isToggleFocused, accent)
                        .hoverable(toggleInteraction)
                        .semantics {
                            contentDescription = collapseTooltip
                            stateDescription = expandedStateText
                        }.clickable(
                            interactionSource = toggleInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = onToggleCollapsed,
                        ),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ViewSidebar,
                    contentDescription = null,
                    tint = if (isToggleHovered) MeloColors.textPrimary else MeloColors.textSecondary,
                    modifier = Modifier.size(SidebarNavIconSize),
                )
            }
        }
    }
}

@Composable
internal fun SidebarSearchButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compactVertical: Boolean = false,
) {
    val accent = MaterialTheme.colorScheme.primary
    val meloColors = LocalMeloColors.current
    val keymap = LocalKeymap.current
    val isMacOs = remember { isMacOsPlatform() }
    val keyLabels = rememberKeyLabels()
    val shortcut =
        keymap[ActionIds.NAV_COMMAND_PALETTE]
            ?.firstOrNull()
            ?.let { KeyLabelFormatter.keyCapTokens(it, isMacOs, keyLabels).joinToString(" ") }
    val searchLabel = stringResource(Res.string.sidebar_search)
    val tooltipText =
        if (shortcut != null) {
            stringResource(Res.string.sidebar_search_tooltip, shortcut)
        } else {
            searchLabel
        }
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    val itemHeight = if (compactVertical) SidebarCompactNavItemHeight else SidebarNavItemHeight

    val bgColor =
        if (isHovered) {
            meloColors.textPrimary.copy(alpha = 0.11f)
        } else {
            meloColors.textPrimary.copy(alpha = 0.06f)
        }
    val borderColor =
        if (meloColors.isDark) {
            Color.White.copy(alpha = 0.08f)
        } else {
            Color.Black.copy(alpha = 0.08f)
        }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier =
            modifier
                .fillMaxWidth()
                .height(itemHeight)
                .clip(SidebarNavItemShape)
                .background(bgColor)
                .border(1.dp, borderColor, SidebarNavItemShape)
                .sidebarFocusRing(isFocused, accent)
                .hoverable(interactionSource)
                .semantics { contentDescription = tooltipText }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ).padding(horizontal = 12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = if (isHovered) meloColors.textPrimary else meloColors.textSecondary,
                modifier = Modifier.size(SidebarNavIconSize),
            )
            Text(
                text = searchLabel,
                style = MeloType.body.copy(fontSize = 15.sp),
                color = if (isHovered) meloColors.textPrimary else meloColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (shortcut != null) {
            Box(
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(meloColors.textPrimary.copy(alpha = 0.08f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = shortcut,
                    style = MeloType.labelSmall.copy(fontSize = 11.sp),
                    color = meloColors.textMuted,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun SidebarNavItem(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compactVertical: Boolean = false,
) {
    val accent = MaterialTheme.colorScheme.primary
    val meloColors = LocalMeloColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    val itemHeight = if (compactVertical) SidebarCompactNavItemHeight else SidebarNavItemHeight

    val backgroundColor =
        when {
            isSelected -> accent.copy(alpha = SIDEBAR_ACTIVE_PILL_ALPHA)
            isHovered -> meloColors.textPrimary.copy(alpha = SIDEBAR_HOVER_BG_ALPHA)
            else -> Color.Transparent
        }
    val contentColor =
        when {
            isSelected -> accent
            isHovered -> meloColors.textPrimary
            else -> meloColors.textSecondary
        }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier =
            modifier
                .fillMaxWidth()
                .height(itemHeight)
                .clip(SidebarNavItemShape)
                .background(backgroundColor)
                .sidebarFocusRing(isFocused, accent)
                .hoverable(interactionSource)
                .semantics { selected = isSelected }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Tab,
                    onClick = onClick,
                ).padding(horizontal = 12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(SidebarNavIconSize),
        )
        Text(
            text = label,
            style = MeloType.body.copy(fontSize = 15.sp),
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
