@file:Suppress("FunctionNaming", "LongMethod", "TooManyFunctions", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.settings.shortcuts

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.shortcuts.AppAction
import com.github.adriianh.core.domain.model.shortcuts.GestureSurface
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureOverrides
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureResolver
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureSlot
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.common_action_cancel
import com.github.adriianh.melo.resources.gestures_sheet_assigned_section
import com.github.adriianh.melo.resources.gestures_sheet_available_section
import com.github.adriianh.melo.resources.gestures_sheet_in_use_toggle
import com.github.adriianh.melo.resources.gestures_sheet_no_available
import com.github.adriianh.melo.resources.gestures_sheet_reassign
import com.github.adriianh.melo.resources.gestures_sheet_reassign_message
import com.github.adriianh.melo.resources.gestures_sheet_reassign_title
import com.github.adriianh.melo.resources.gestures_sheet_remove_a11y
import com.github.adriianh.melo.resources.gestures_sheet_title
import com.github.adriianh.melo.resources.gestures_sheet_used_by
import com.github.adriianh.melo.shortcuts.ActionIcons
import com.github.adriianh.melo.shortcuts.ActionStrings
import com.github.adriianh.melo.ui.components.meloFocusRing
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

internal fun gestureSlotIcon(slot: MobileGestureSlot): ImageVector =
    when (slot) {
        MobileGestureSlot.MINI_PLAYER_SWIPE_LEFT,
        MobileGestureSlot.NOW_PLAYING_ARTWORK_SWIPE_LEFT,
        MobileGestureSlot.TRACK_ROW_SWIPE_LEFT_PRIMARY,
        MobileGestureSlot.TRACK_ROW_SWIPE_LEFT_SECONDARY,
        MobileGestureSlot.COLLECTION_ROW_SWIPE_LEFT_PRIMARY,
        MobileGestureSlot.COLLECTION_ROW_SWIPE_LEFT_SECONDARY,
        -> Icons.AutoMirrored.Filled.ArrowBack

        MobileGestureSlot.MINI_PLAYER_SWIPE_RIGHT,
        MobileGestureSlot.NOW_PLAYING_ARTWORK_SWIPE_RIGHT,
        MobileGestureSlot.TRACK_ROW_SWIPE_RIGHT,
        MobileGestureSlot.COLLECTION_ROW_SWIPE_RIGHT,
        -> Icons.AutoMirrored.Filled.ArrowForward

        MobileGestureSlot.MINI_PLAYER_SWIPE_UP,
        MobileGestureSlot.NOW_PLAYING_ARTWORK_SWIPE_UP,
        -> Icons.Default.ArrowUpward

        MobileGestureSlot.MINI_PLAYER_SWIPE_DOWN,
        MobileGestureSlot.NOW_PLAYING_ARTWORK_SWIPE_DOWN,
        -> Icons.Default.ArrowDownward

        MobileGestureSlot.MINI_PLAYER_LONG_PRESS,
        MobileGestureSlot.NOW_PLAYING_ARTWORK_DOUBLE_TAP,
        MobileGestureSlot.NOW_PLAYING_ARTWORK_DOUBLE_TAP_LEFT,
        MobileGestureSlot.NOW_PLAYING_ARTWORK_DOUBLE_TAP_RIGHT,
        MobileGestureSlot.NOW_PLAYING_ARTWORK_LONG_PRESS,
        -> Icons.Default.TouchApp

        MobileGestureSlot.SENSOR_SHAKE -> Icons.Default.Vibration
        MobileGestureSlot.SENSOR_FLIP_FACE_DOWN -> Icons.Default.ScreenRotation
        MobileGestureSlot.HARDWARE_VOLUME_UP_LONG_PRESS -> Icons.AutoMirrored.Filled.VolumeUp
        MobileGestureSlot.HARDWARE_VOLUME_DOWN_LONG_PRESS -> Icons.AutoMirrored.Filled.VolumeDown
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ActionGesturePickerSheet(
    action: AppAction,
    overrides: MobileGestureOverrides?,
    onAssignSlot: (MobileGestureSlot) -> Unit,
    onRemoveSlot: (MobileGestureSlot) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pendingReassign by remember { mutableStateOf<Pair<MobileGestureSlot, String>?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MeloColors.modalSurface,
    ) {
        ActionGesturePickerBody(
            action = action,
            overrides = overrides,
            onAssignAvailable = onAssignSlot,
            onRemoveAssigned = onRemoveSlot,
            onRequestReassign = { slot, ownerActionId -> pendingReassign = slot to ownerActionId },
        )
    }

    pendingReassign?.let { (slot, ownerActionId) ->
        GestureReassignConfirmDialog(
            slot = slot,
            ownerActionId = ownerActionId,
            onConfirm = {
                onAssignSlot(slot)
                pendingReassign = null
            },
            onDismiss = { pendingReassign = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ActionGesturePickerBody(
    action: AppAction,
    overrides: MobileGestureOverrides?,
    onAssignAvailable: (MobileGestureSlot) -> Unit,
    onRemoveAssigned: (MobileGestureSlot) -> Unit,
    onRequestReassign: (MobileGestureSlot, String) -> Unit,
) {
    val actionTitle = stringResource(ActionStrings.resourcesFor(action.id).title)
    val assignedSlots =
        remember(action.id, overrides) {
            MobileGestureResolver.slotsForAction(action.id, overrides)
        }
    val availableSlots =
        remember(action, overrides) {
            MobileGestureResolver.availableSlotsForAction(action, overrides)
        }
    val inUseSlots =
        remember(action, overrides) {
            MobileGestureResolver.inUseSlotsForAction(action, overrides)
        }
    var showInUse by remember(action.id) { mutableStateOf(false) }

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier.size(36.dp),
                shape = RoundedCornerShape(10.dp),
                color = MeloColors.surface2,
                border = BorderStroke(1.dp, MeloColors.border),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = ActionIcons.iconFor(action.id),
                        contentDescription = null,
                        tint = MeloColors.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                text = stringResource(Res.string.gestures_sheet_title, actionTitle),
                style = MeloType.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MeloColors.textPrimary,
            )
        }

        if (assignedSlots.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SheetSectionCaption(stringResource(Res.string.gestures_sheet_assigned_section))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    assignedSlots.forEach { slot ->
                        AssignedGestureChip(slot = slot, onRemove = { onRemoveAssigned(slot) })
                    }
                }
            }
        }

        AvailableGesturesSection(
            availableSlots = availableSlots,
            onAssign = onAssignAvailable,
        )

        if (inUseSlots.isNotEmpty()) {
            InUseGesturesCollapsibleSection(
                inUseSlots = inUseSlots,
                expanded = showInUse,
                onToggleExpanded = { showInUse = !showInUse },
                onRequestReassign = onRequestReassign,
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun SheetSectionCaption(text: String) {
    Text(
        text = text.uppercase(),
        style = MeloType.labelSmall,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        color = MeloColors.textMuted,
    )
}

@Composable
private fun AssignedGestureChip(
    slot: MobileGestureSlot,
    onRemove: () -> Unit,
) {
    val label = stringResource(ActionStrings.gestureSlotTitle(slot))
    val removeDesc = stringResource(Res.string.gestures_sheet_remove_a11y, label)
    val shape = RoundedCornerShape(10.dp)
    Surface(
        modifier =
            Modifier
                .meloFocusRing(shape)
                .clip(shape)
                .clickable(role = Role.Button, onClick = onRemove)
                .semantics { contentDescription = removeDesc },
        shape = shape,
        color = MeloColors.surface2,
        border = BorderStroke(1.dp, MeloColors.borderStrong),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = gestureSlotIcon(slot),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = MeloType.labelMedium,
                color = MeloColors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = null,
                tint = MeloColors.textMuted,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun AvailableGesturesSection(
    availableSlots: List<MobileGestureSlot>,
    onAssign: (MobileGestureSlot) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SheetSectionCaption(stringResource(Res.string.gestures_sheet_available_section))
        if (availableSlots.isEmpty()) {
            Text(
                text = stringResource(Res.string.gestures_sheet_no_available),
                style = MeloType.labelMedium,
                color = MeloColors.textMuted,
                modifier = Modifier.padding(vertical = 6.dp),
            )
        } else {
            val grouped =
                remember(availableSlots) {
                    GestureSurface.entries
                        .associateWith { surface -> availableSlots.filter { it.surface == surface } }
                        .filterValues { it.isNotEmpty() }
                }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MeloColors.surface1.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, MeloColors.border),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    var renderedRows = 0
                    grouped.forEach { (surface, slots) ->
                        val surfaceLabel = stringResource(ActionStrings.gestureSurfaceTitle(surface))
                        slots.forEach { slot ->
                            if (renderedRows > 0) {
                                HorizontalDivider(color = MeloColors.border.copy(alpha = 0.55f))
                            }
                            AvailableGestureOptionRow(
                                slot = slot,
                                surfaceLabel = surfaceLabel,
                                onClick = { onAssign(slot) },
                            )
                            renderedRows++
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AvailableGestureOptionRow(
    slot: MobileGestureSlot,
    surfaceLabel: String,
    onClick: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .meloFocusRing(RoundedCornerShape(10.dp))
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = gestureSlotIcon(slot),
            contentDescription = null,
            tint = MeloColors.textSecondary,
            modifier = Modifier.size(18.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(ActionStrings.gestureSlotTitle(slot)),
                style = MeloType.body,
                fontWeight = FontWeight.Medium,
                color = MeloColors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = surfaceLabel,
                style = MeloType.labelSmall,
                color = MeloColors.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = null,
            tint = MeloColors.textSecondary,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun InUseGesturesCollapsibleSection(
    inUseSlots: List<Pair<MobileGestureSlot, String>>,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onRequestReassign: (MobileGestureSlot, String) -> Unit,
) {
    val toggleShape = RoundedCornerShape(10.dp)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(toggleShape)
                    .clickable(role = Role.Button, onClick = onToggleExpanded)
                    .padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.gestures_sheet_in_use_toggle, inUseSlots.size),
                style = MeloType.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MeloColors.textSecondary,
            )
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = MeloColors.textMuted,
                modifier = Modifier.size(18.dp),
            )
        }

        AnimatedVisibility(visible = expanded) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MeloColors.surface1.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, MeloColors.border),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    inUseSlots.forEachIndexed { index, (slot, ownerActionId) ->
                        if (index > 0) {
                            HorizontalDivider(color = MeloColors.border.copy(alpha = 0.55f))
                        }
                        InUseGestureOptionRow(
                            slot = slot,
                            ownerActionId = ownerActionId,
                            onClick = { onRequestReassign(slot, ownerActionId) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InUseGestureOptionRow(
    slot: MobileGestureSlot,
    ownerActionId: String,
    onClick: () -> Unit,
) {
    val ownerTitle = stringResource(ActionStrings.resourcesFor(ownerActionId).title)
    val warnColor = shortcutWarningColor()

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = gestureSlotIcon(slot),
            contentDescription = null,
            tint = MeloColors.textMuted,
            modifier = Modifier.size(18.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(ActionStrings.gestureSlotTitle(slot)),
                style = MeloType.body,
                color = MeloColors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(Res.string.gestures_sheet_used_by, ownerTitle),
                style = MeloType.labelSmall,
                color = warnColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = stringResource(Res.string.gestures_sheet_reassign),
            style = MeloType.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = warnColor,
        )
    }
}

@Composable
private fun GestureReassignConfirmDialog(
    slot: MobileGestureSlot,
    ownerActionId: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val slotTitle = stringResource(ActionStrings.gestureSlotTitle(slot))
    val ownerTitle = stringResource(ActionStrings.resourcesFor(ownerActionId).title)
    val warnColor = shortcutWarningColor()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MeloColors.modalSurface,
        title = {
            Text(
                text = stringResource(Res.string.gestures_sheet_reassign_title),
                style = MeloType.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Text(
                text = stringResource(Res.string.gestures_sheet_reassign_message, slotTitle, ownerTitle),
                style = MeloType.body,
                color = MeloColors.textSecondary,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = warnColor),
            ) {
                Text(stringResource(Res.string.gestures_sheet_reassign))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.common_action_cancel), color = MeloColors.textSecondary)
            }
        },
    )
}
