@file:Suppress("FunctionNaming", "LongMethod", "TooManyFunctions", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.settings.shortcuts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.shortcuts.AppAction
import com.github.adriianh.core.domain.model.shortcuts.GestureSurface
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureOverrides
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureResolver
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureSlot
import com.github.adriianh.core.domain.model.shortcuts.ShakeSensitivity
import com.github.adriianh.core.domain.model.shortcuts.ShortcutCategory
import com.github.adriianh.core.domain.shortcuts.ActionRegistry
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.gestures_assign_button
import com.github.adriianh.melo.resources.gestures_filter_all
import com.github.adriianh.melo.resources.gestures_haptic_toggle_desc
import com.github.adriianh.melo.resources.gestures_haptic_toggle_title
import com.github.adriianh.melo.resources.gestures_master_toggle_desc
import com.github.adriianh.melo.resources.gestures_master_toggle_title
import com.github.adriianh.melo.resources.gestures_none_assigned
import com.github.adriianh.melo.resources.gestures_reset_action_a11y
import com.github.adriianh.melo.resources.gestures_reset_all
import com.github.adriianh.melo.resources.gestures_screen_subtitle
import com.github.adriianh.melo.resources.gestures_screen_title
import com.github.adriianh.melo.resources.gestures_shake_sensitivity_desc
import com.github.adriianh.melo.resources.gestures_shake_sensitivity_title
import com.github.adriianh.melo.shortcuts.ActionIcons
import com.github.adriianh.melo.shortcuts.ActionStrings
import com.github.adriianh.melo.ui.components.meloFocusRing
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val GESTURE_CHIP_SHAPE = RoundedCornerShape(999.dp)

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
    val shakeSensitivity = overrides?.shakeSensitivity ?: ShakeSensitivity.MEDIUM
    var selectedSurface by remember { mutableStateOf<GestureSurface?>(null) }
    var editingAction by remember { mutableStateOf<AppAction?>(null) }

    val gestureActions =
        remember(selectedSurface) {
            ActionRegistry.actions.filter { action ->
                action.supportedGestureSlots.isNotEmpty() &&
                    (selectedSurface == null || action.supportedGestureSlots.any { it.surface == selectedSurface })
            }
        }
    val groupedActions =
        remember(gestureActions) {
            ShortcutCategory.entries.mapNotNull { cat ->
                val list = gestureActions.filter { it.category == cat }
                if (list.isEmpty()) null else cat to list
            }
        }
    val shakeAssigned =
        MobileGestureResolver.resolveConfiguredActionId(MobileGestureSlot.SENSOR_SHAKE, overrides) != null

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

        GestureGeneralOptionsCard(
            enabled = enabled,
            hapticEnabled = hapticEnabled,
            showShakeSensitivity = shakeAssigned || selectedSurface == GestureSurface.HARDWARE_SENSORS,
            shakeSensitivity = shakeSensitivity,
            onEnabledChange = viewModel::setMobileGesturesEnabled,
            onHapticChange = viewModel::setMobileGesturesHaptic,
            onShakeSensitivityChange = viewModel::setShakeSensitivity,
        )

        GestureSurfaceFilterBar(
            selectedSurface = selectedSurface,
            onSelectSurface = { selectedSurface = it },
        )

        groupedActions.forEach { (category, actions) ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(ActionStrings.categoryTitle(category)).uppercase(),
                    style = MeloType.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    color = MeloColors.textMuted,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MeloColors.surface1.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MeloColors.border),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        actions.forEachIndexed { index, action ->
                            if (index > 0) {
                                HorizontalDivider(color = MeloColors.border.copy(alpha = 0.55f))
                            }
                            GestureActionRow(
                                action = action,
                                overrides = overrides,
                                filterSurface = selectedSurface,
                                enabled = enabled,
                                onEdit = { editingAction = action },
                                onResetAction = { viewModel.resetMobileGestureAction(action.id) },
                            )
                        }
                    }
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

    editingAction?.let { action ->
        ActionGesturePickerSheet(
            action = action,
            overrides = overrides,
            onAssignSlot = { slot -> viewModel.setMobileGestureAction(slot, action.id) },
            onRemoveSlot = { slot -> viewModel.setMobileGestureAction(slot, null) },
            onDismiss = { editingAction = null },
        )
    }
}

@Composable
private fun GestureGeneralOptionsCard(
    enabled: Boolean,
    hapticEnabled: Boolean,
    showShakeSensitivity: Boolean,
    shakeSensitivity: ShakeSensitivity,
    onEnabledChange: (Boolean) -> Unit,
    onHapticChange: (Boolean) -> Unit,
    onShakeSensitivityChange: (ShakeSensitivity) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MeloColors.surface1.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MeloColors.border),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            GestureToggleRow(
                title = stringResource(Res.string.gestures_master_toggle_title),
                description = stringResource(Res.string.gestures_master_toggle_desc),
                checked = enabled,
                enabled = true,
                onCheckedChange = onEnabledChange,
            )
            HorizontalDivider(color = MeloColors.border.copy(alpha = 0.55f))
            GestureToggleRow(
                title = stringResource(Res.string.gestures_haptic_toggle_title),
                description = stringResource(Res.string.gestures_haptic_toggle_desc),
                checked = hapticEnabled,
                enabled = enabled,
                onCheckedChange = onHapticChange,
            )
            if (showShakeSensitivity) {
                HorizontalDivider(color = MeloColors.border.copy(alpha = 0.55f))
                ShakeSensitivityRow(
                    selected = shakeSensitivity,
                    enabled = enabled,
                    onSelect = onShakeSensitivityChange,
                )
            }
        }
    }
}

@Composable
private fun GestureToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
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

@Composable
private fun ShakeSensitivityRow(
    selected: ShakeSensitivity,
    enabled: Boolean,
    onSelect: (ShakeSensitivity) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(Res.string.gestures_shake_sensitivity_title),
                style = MeloType.body,
                fontWeight = FontWeight.Medium,
                color = if (enabled) MeloColors.textPrimary else MeloColors.textMuted,
            )
            Text(
                text = stringResource(Res.string.gestures_shake_sensitivity_desc),
                style = MeloType.labelSmall,
                color = MeloColors.textSecondary,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShakeSensitivity.entries.forEach { level ->
                val isSelected = level == selected
                Surface(
                    modifier =
                        Modifier
                            .heightIn(min = 36.dp)
                            .meloFocusRing(GESTURE_CHIP_SHAPE)
                            .clip(GESTURE_CHIP_SHAPE)
                            .clickable(enabled = enabled, role = Role.RadioButton) { onSelect(level) },
                    shape = GESTURE_CHIP_SHAPE,
                    color = if (isSelected) MeloColors.surface2 else MeloColors.surface1.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, if (isSelected) MeloColors.borderStrong else MeloColors.border),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            text = stringResource(ActionStrings.shakeSensitivityTitle(level)),
                            style = MeloType.labelMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) MeloColors.textPrimary else MeloColors.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GestureSurfaceFilterBar(
    selectedSurface: GestureSurface?,
    onSelectSurface: (GestureSurface?) -> Unit,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SurfaceFilterChip(
            label = stringResource(Res.string.gestures_filter_all),
            isSelected = selectedSurface == null,
            onClick = { onSelectSurface(null) },
        )
        GestureSurface.entries.forEach { surface ->
            SurfaceFilterChip(
                label = stringResource(ActionStrings.gestureSurfaceTitle(surface)),
                isSelected = selectedSurface == surface,
                onClick = { onSelectSurface(surface) },
            )
        }
    }
}

@Composable
private fun SurfaceFilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        modifier =
            Modifier
                .heightIn(min = 38.dp)
                .meloFocusRing(GESTURE_CHIP_SHAPE)
                .clip(GESTURE_CHIP_SHAPE)
                .clickable(role = Role.Tab, onClick = onClick)
                .semantics { selected = isSelected },
        shape = GESTURE_CHIP_SHAPE,
        color = if (isSelected) MeloColors.surface2 else MeloColors.surface1.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, if (isSelected) MeloColors.borderStrong else MeloColors.border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = label,
                style = MeloType.labelMedium,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (isSelected) MeloColors.textPrimary else MeloColors.textSecondary,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GestureActionRow(
    action: AppAction,
    overrides: MobileGestureOverrides?,
    filterSurface: GestureSurface?,
    enabled: Boolean,
    onEdit: () -> Unit,
    onResetAction: () -> Unit,
) {
    val labels = ActionStrings.resourcesFor(action.id)
    val title = stringResource(labels.title)
    val description = stringResource(labels.description)
    val assignedSlots =
        remember(action.id, overrides, filterSurface) {
            MobileGestureResolver.slotsForAction(action.id, overrides).filter {
                filterSurface == null || it.surface == filterSurface
            }
        }
    val isCustomized = remember(action, overrides) { MobileGestureResolver.isActionCustomized(action, overrides) }

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .meloFocusRing(RoundedCornerShape(10.dp))
                .clickable(enabled = enabled, role = Role.Button, onClick = onEdit)
                .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier.size(32.dp),
                shape = RoundedCornerShape(8.dp),
                color = MeloColors.surface2.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, MeloColors.border),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = ActionIcons.iconFor(action.id),
                        contentDescription = null,
                        tint = if (enabled) MeloColors.textSecondary else MeloColors.textMuted,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MeloType.body,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) MeloColors.textPrimary else MeloColors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = description,
                    style = MeloType.labelSmall,
                    color = MeloColors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (isCustomized && enabled) {
                IconButton(
                    onClick = onResetAction,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.RestartAlt,
                        contentDescription = stringResource(Res.string.gestures_reset_action_a11y, title),
                        tint = MeloColors.textSecondary,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }

        if (assignedSlots.isEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 44.dp),
            ) {
                Text(
                    text = stringResource(Res.string.gestures_none_assigned),
                    style = MeloType.labelSmall,
                    color = MeloColors.textMuted,
                )
                if (enabled) {
                    Surface(
                        shape = GESTURE_CHIP_SHAPE,
                        color = MeloColors.surface2,
                        border = BorderStroke(1.dp, MeloColors.borderStrong),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = MeloColors.textPrimary,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = stringResource(Res.string.gestures_assign_button),
                                style = MeloType.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MeloColors.textPrimary,
                            )
                        }
                    }
                }
            }
        } else {
            FlowRow(
                modifier = Modifier.padding(start = 44.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                assignedSlots.forEach { slot ->
                    GestureSlotBadgePill(slot = slot, enabled = enabled)
                }
            }
        }
    }
}

@Composable
private fun GestureSlotBadgePill(
    slot: MobileGestureSlot,
    enabled: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MeloColors.surface2.copy(alpha = if (enabled) 0.9f else 0.45f),
        border = BorderStroke(1.dp, MeloColors.borderStrong.copy(alpha = if (enabled) 1f else 0.5f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = gestureSlotIcon(slot),
                contentDescription = null,
                tint = if (enabled) MeloColors.textSecondary else MeloColors.textMuted,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = stringResource(ActionStrings.gestureSlotTitle(slot)),
                style = MeloType.labelSmall,
                color = if (enabled) MeloColors.textPrimary else MeloColors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
