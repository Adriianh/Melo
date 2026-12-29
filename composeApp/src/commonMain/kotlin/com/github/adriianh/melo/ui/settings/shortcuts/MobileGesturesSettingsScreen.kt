@file:Suppress("FunctionNaming", "LongMethod", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.settings.shortcuts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.shortcuts.GestureSurface
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureResolver
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureSlot
import com.github.adriianh.core.domain.shortcuts.ActionRegistry
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.common_action_cancel
import com.github.adriianh.melo.resources.gestures_disabled_action
import com.github.adriianh.melo.resources.gestures_haptic_toggle_desc
import com.github.adriianh.melo.resources.gestures_haptic_toggle_title
import com.github.adriianh.melo.resources.gestures_master_toggle_desc
import com.github.adriianh.melo.resources.gestures_master_toggle_title
import com.github.adriianh.melo.resources.gestures_picker_title
import com.github.adriianh.melo.resources.gestures_reset_all
import com.github.adriianh.melo.resources.gestures_screen_subtitle
import com.github.adriianh.melo.resources.gestures_screen_title
import com.github.adriianh.melo.shortcuts.ActionStrings
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun MobileGesturesSettingsScreen(
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 20.dp,
    viewModel: ShortcutsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val overrides = uiState.gestureOverrides
    val enabled = overrides?.enabled != false
    val hapticEnabled = overrides?.hapticFeedback != false
    var editingSlot by remember { mutableStateOf<MobileGestureSlot?>(null) }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalPadding, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(Res.string.gestures_screen_title),
                style = MeloType.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MeloColors.textPrimary,
            )
            Text(
                text = stringResource(Res.string.gestures_screen_subtitle),
                style = MeloType.labelMedium,
                color = MeloColors.textSecondary,
            )
        }

        GestureToggleCard(
            title = stringResource(Res.string.gestures_master_toggle_title),
            description = stringResource(Res.string.gestures_master_toggle_desc),
            checked = enabled,
            onCheckedChange = viewModel::setMobileGesturesEnabled,
        )

        GestureToggleCard(
            title = stringResource(Res.string.gestures_haptic_toggle_title),
            description = stringResource(Res.string.gestures_haptic_toggle_desc),
            checked = hapticEnabled,
            enabled = enabled,
            onCheckedChange = viewModel::setMobileGesturesHaptic,
        )

        GestureSurface.entries.forEach { surface ->
            val slots = MobileGestureSlot.entries.filter { it.surface == surface }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(ActionStrings.gestureSurfaceTitle(surface)).uppercase(),
                    style = MeloType.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    color = MeloColors.textMuted,
                    modifier = Modifier.padding(top = 6.dp),
                )
                slots.forEach { slot ->
                    val currentActionId = MobileGestureResolver.resolveActionId(slot, overrides)
                    val actionLabel =
                        if (currentActionId != null) {
                            stringResource(ActionStrings.resourcesFor(currentActionId).title)
                        } else {
                            stringResource(Res.string.gestures_disabled_action)
                        }
                    GestureSlotRow(
                        slotTitle = stringResource(ActionStrings.gestureSlotTitle(slot)),
                        actionLabel = actionLabel,
                        isCustomized = MobileGestureResolver.isCustomized(slot, overrides),
                        enabled = enabled,
                        onClick = { editingSlot = slot },
                    )
                }
            }
        }

        OutlinedButton(
            onClick = viewModel::resetMobileGestures,
            modifier = Modifier.heightIn(min = 48.dp),
            border = BorderStroke(1.dp, MeloColors.borderStrong),
        ) {
            Icon(
                imageVector = Icons.Default.RestartAlt,
                contentDescription = null,
                tint = MeloColors.textSecondary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = stringResource(Res.string.gestures_reset_all),
                color = MeloColors.textPrimary,
            )
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    editingSlot?.let { slot ->
        val currentActionId = MobileGestureResolver.resolveActionId(slot, overrides)
        GestureActionPickerDialog(
            slot = slot,
            currentActionId = currentActionId,
            onSelect = { actionId ->
                viewModel.setMobileGestureAction(slot, actionId)
                editingSlot = null
            },
            onDismiss = { editingSlot = null },
        )
    }
}

@Composable
private fun GestureToggleCard(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MeloColors.surface2.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MeloColors.border),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MeloType.body,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) MeloColors.textPrimary else MeloColors.textMuted,
                )
                Text(
                    text = description,
                    style = MeloType.labelSmall,
                    color = MeloColors.textSecondary,
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
            )
        }
    }
}

@Composable
private fun GestureSlotRow(
    slotTitle: String,
    actionLabel: String,
    isCustomized: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MeloColors.surface2.copy(alpha = if (enabled) 0.65f else 0.35f),
        border = BorderStroke(1.dp, MeloColors.border),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = slotTitle,
                    style = MeloType.body,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) MeloColors.textPrimary else MeloColors.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = actionLabel,
                    style = MeloType.labelSmall,
                    color = if (enabled) MaterialTheme.colorScheme.primary else MeloColors.textMuted,
                )
            }
            if (isCustomized) {
                CustomizedShortcutBadge()
            }
        }
    }
}

@Composable
private fun GestureActionPickerDialog(
    slot: MobileGestureSlot,
    currentActionId: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val compatibleActions = remember(slot) { ActionRegistry.compatibleActionsForGesture(slot) }
    val accent = MaterialTheme.colorScheme.primary
    val slotName = stringResource(ActionStrings.gestureSlotTitle(slot))

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MeloColors.modalSurface,
        title = {
            Text(
                text = stringResource(Res.string.gestures_picker_title, slotName),
                style = MeloType.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                GesturePickerOptionRow(
                    label = stringResource(Res.string.gestures_disabled_action),
                    selected = currentActionId == null,
                    accent = accent,
                    onClick = { onSelect(null) },
                )
                compatibleActions.forEach { action ->
                    GesturePickerOptionRow(
                        label = stringResource(ActionStrings.resourcesFor(action.id).title),
                        selected = currentActionId == action.id,
                        accent = accent,
                        onClick = { onSelect(action.id) },
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.common_action_cancel), color = MeloColors.textSecondary)
            }
        },
    )
}

@Composable
private fun GesturePickerOptionRow(
    label: String,
    selected: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(role = Role.RadioButton, onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MeloType.body,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) accent else MeloColors.textPrimary,
        )
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
