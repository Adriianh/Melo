@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.palette

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.palette_actions_footer_hints
import com.github.adriianh.melo.resources.palette_back_a11y
import com.github.adriianh.melo.resources.palette_esc_badge
import com.github.adriianh.melo.ui.i18n.resolve
import com.github.adriianh.melo.util.MeloColors
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PaletteActionsHeader(
    target: PaletteResult,
    tokens: PaletteSurfaceTokens,
    onBack: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = PALETTE_HEADER_HEIGHT)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(Res.string.palette_back_a11y),
                tint = MeloColors.textPrimary,
                modifier = Modifier.size(18.dp),
            )
        }

        PaletteResultLeadingIcon(icon = target.icon, isSelected = false, tokens = tokens)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = target.title,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = MeloColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!target.subtitle.isNullOrBlank()) {
                Text(
                    text = target.subtitle,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = MeloColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        PaletteKeyBadge(
            label = stringResource(Res.string.palette_esc_badge),
            tokens = tokens,
            onClick = onBack,
        )
    }
}

@Composable
internal fun PaletteActionsList(
    actions: List<ResultAction>,
    selectedActionIndex: Int,
    reduceMotion: Boolean,
    tokens: PaletteSurfaceTokens,
    onHoverAction: (Int) -> Unit,
    onExecuteAction: (ResultAction) -> Unit,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(selectedActionIndex, reduceMotion) {
        if (selectedActionIndex in actions.indices) {
            if (reduceMotion) {
                listState.scrollToItem(selectedActionIndex)
            } else {
                listState.animateScrollToItem(selectedActionIndex)
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(max = PALETTE_LIST_MAX_HEIGHT)
                .padding(vertical = 8.dp),
    ) {
        itemsIndexed(actions, key = { _, action -> action.id }) { index, action ->
            PaletteActionRow(
                action = action,
                isSelected = index == selectedActionIndex,
                tokens = tokens,
                onHover = { onHoverAction(index) },
                onClick = { onExecuteAction(action) },
            )
        }
    }
}

@Composable
private fun PaletteActionRow(
    action: ResultAction,
    isSelected: Boolean,
    tokens: PaletteSurfaceTokens,
    onHover: () -> Unit,
    onClick: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val rowShape = RoundedCornerShape(10.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    LaunchedEffect(isHovered) {
        if (isHovered) onHover()
    }
    val backgroundColor =
        if (isSelected) primary.copy(alpha = SELECTED_TINT_ALPHA) else Color.Transparent
    val borderModifier =
        if (isSelected) {
            Modifier.border(1.dp, primary.copy(alpha = SELECTED_BORDER_ALPHA), rowShape)
        } else {
            Modifier
        }
    val labelColor =
        when {
            !action.enabled -> MeloColors.textMuted
            action.isDestructive -> MeloColors.menuDestructive
            else -> MeloColors.textPrimary
        }
    val iconTint =
        when {
            !action.enabled -> MeloColors.textMuted
            action.isDestructive -> MeloColors.menuDestructive
            isSelected -> primary
            else -> MeloColors.textSecondary
        }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 1.dp)
                .heightIn(min = PALETTE_ROW_MIN_HEIGHT)
                .clip(rowShape)
                .background(backgroundColor)
                .then(borderModifier)
                .hoverable(interactionSource = interactionSource)
                .clickable(
                    enabled = action.enabled,
                    role = Role.Button,
                    onClick = onClick,
                ).semantics { selected = isSelected }
                .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = action.icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = action.label.resolve(),
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (!action.shortcutHint.isNullOrBlank()) {
            PaletteKeyBadge(label = action.shortcutHint, tokens = tokens)
        }
    }
}

@Composable
internal fun PaletteActionsFooter() {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = PALETTE_FOOTER_HEIGHT)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(Res.string.palette_actions_footer_hints),
            fontSize = 11.5.sp,
            color = MeloColors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
