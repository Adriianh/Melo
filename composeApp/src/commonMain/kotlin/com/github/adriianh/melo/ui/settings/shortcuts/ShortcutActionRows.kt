@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.settings.shortcuts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.shortcuts.AppAction
import com.github.adriianh.core.domain.model.shortcuts.KeyBinding
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.common_action_cancel
import com.github.adriianh.melo.resources.shortcuts_a11y_edit
import com.github.adriianh.melo.resources.shortcuts_a11y_reset_row
import com.github.adriianh.melo.resources.shortcuts_capture_helper
import com.github.adriianh.melo.resources.shortcuts_capture_live_announcement
import com.github.adriianh.melo.resources.shortcuts_capture_prompt
import com.github.adriianh.melo.resources.shortcuts_conflict_message
import com.github.adriianh.melo.resources.shortcuts_conflict_replace
import com.github.adriianh.melo.resources.shortcuts_or_separator
import com.github.adriianh.melo.resources.shortcuts_unassigned
import com.github.adriianh.melo.shortcuts.ActionIcons
import com.github.adriianh.melo.shortcuts.ActionStrings
import com.github.adriianh.melo.shortcuts.KeyLabelFormatter
import com.github.adriianh.melo.shortcuts.KeyLabels
import com.github.adriianh.melo.ui.components.meloFocusRing
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun DesktopShortcutRow(
    action: AppAction,
    title: String,
    description: String,
    bindings: List<KeyBinding>,
    isCustomized: Boolean,
    isHighlighted: Boolean,
    rowFocusRequester: FocusRequester,
    captureState: CaptureState?,
    isMacOs: Boolean,
    keyLabels: KeyLabels,
    onStartCapture: (slotIndex: Int) -> Unit,
    onReset: () -> Unit,
    onCaptureKeyEvent: (KeyEvent) -> Boolean,
    onConfirmReplace: () -> Unit,
    onCancelCapture: () -> Unit,
) {
    val actionIcon = ActionIcons.iconFor(action.id)
    when (captureState) {
        is CaptureState.Capturing ->
            InPlaceCapturingCard(
                title = title,
                state = captureState,
                isMacOs = isMacOs,
                keyLabels = keyLabels,
                onKeyEvent = onCaptureKeyEvent,
                icon = actionIcon,
            )
        is CaptureState.Conflict ->
            InPlaceConflictCard(
                title = title,
                state = captureState,
                isMacOs = isMacOs,
                keyLabels = keyLabels,
                onKeyEvent = onCaptureKeyEvent,
                onReplace = onConfirmReplace,
                onCancel = onCancelCapture,
                icon = actionIcon,
            )
        is CaptureState.Reserved ->
            InPlaceReservedCard(
                title = title,
                state = captureState,
                isMacOs = isMacOs,
                keyLabels = keyLabels,
                onKeyEvent = onCaptureKeyEvent,
                icon = actionIcon,
            )
        else ->
            NormalShortcutRow(
                title = title,
                description = description,
                bindings = bindings,
                isCustomized = isCustomized,
                editable = action.editable,
                isMacOs = isMacOs,
                keyLabels = keyLabels,
                onStartCapture = onStartCapture,
                onReset = onReset,
                icon = actionIcon,
                isHighlighted = isHighlighted,
                modifier = Modifier.focusRequester(rowFocusRequester),
            )
    }
}

@Composable
internal fun NormalShortcutRow(
    title: String,
    description: String,
    bindings: List<KeyBinding>,
    isCustomized: Boolean,
    editable: Boolean,
    isMacOs: Boolean,
    keyLabels: KeyLabels,
    onStartCapture: (slotIndex: Int) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isHighlighted: Boolean = false,
) {
    val editA11y = stringResource(Res.string.shortcuts_a11y_edit, title)
    val resetA11y = stringResource(Res.string.shortcuts_a11y_reset_row, title)
    val highlightBg =
        if (isHighlighted) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
        } else {
            Color.Transparent
        }

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(highlightBg)
                .meloFocusRing(RoundedCornerShape(10.dp))
                .focusable()
                .onPreviewKeyEvent { ev ->
                    val isActivate = ev.type == KeyEventType.KeyDown && (ev.key == Key.Enter || ev.key == Key.Spacebar)
                    if (isActivate && editable) {
                        onStartCapture(0)
                        true
                    } else {
                        false
                    }
                }.padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f).padding(end = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MeloColors.surface2.copy(alpha = 0.8f)),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MeloColors.textSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MeloType.body,
                    fontWeight = FontWeight.Medium,
                    color = MeloColors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = description,
                    style = MeloType.labelSmall,
                    color = MeloColors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isCustomized) {
                CustomizedShortcutBadge()
            }

            if (bindings.isEmpty()) {
                Text(
                    text = stringResource(Res.string.shortcuts_unassigned),
                    style = MeloType.labelSmall,
                    color = MeloColors.textMuted,
                    maxLines = 1,
                )
                if (editable) {
                    AssignShortcutPillButton(onClick = { onStartCapture(0) })
                }
            } else {
                bindings.forEachIndexed { index, binding ->
                    if (index > 0) {
                        Text(
                            text = stringResource(Res.string.shortcuts_or_separator),
                            style = MeloType.labelSmall,
                            color = MeloColors.textMuted,
                        )
                    }
                    KeyCapSequence(
                        binding = binding,
                        isMacOs = isMacOs,
                        labels = keyLabels,
                        modifier =
                            Modifier
                                .meloFocusRing(RoundedCornerShape(8.dp))
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = editable) { onStartCapture(index) }
                                .padding(2.dp),
                    )
                }

                if (isCustomized && editable) {
                    IconButton(
                        onClick = onReset,
                        modifier = Modifier.size(40.dp).meloFocusRing(CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = resetA11y,
                            tint = MeloColors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                if (editable) {
                    IconButton(
                        onClick = { onStartCapture(0) },
                        modifier = Modifier.size(40.dp).meloFocusRing(CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = editA11y,
                            tint = MeloColors.textSecondary,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun InPlaceCapturingCard(
    title: String,
    state: CaptureState.Capturing,
    isMacOs: Boolean,
    keyLabels: KeyLabels,
    onKeyEvent: (KeyEvent) -> Boolean,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val accent = MaterialTheme.colorScheme.primary
    val focusRequester = remember { FocusRequester() }
    val announcement = stringResource(Res.string.shortcuts_capture_live_announcement, title)

    LaunchedEffect(state.actionId, state.slotIndex) {
        runCatching { focusRequester.requestFocus() }
    }

    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent(onKeyEvent)
                .semantics {
                    liveRegion = LiveRegionMode.Polite
                    contentDescription = announcement
                },
        shape = RoundedCornerShape(12.dp),
        color = MeloColors.surface2.copy(alpha = 0.85f),
        border = BorderStroke(1.5.dp, accent),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = title,
                        style = MeloType.body,
                        fontWeight = FontWeight.SemiBold,
                        color = MeloColors.textPrimary,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.shortcuts_capture_prompt),
                        style = MeloType.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = accent,
                    )
                    val pending = state.pendingBinding
                    if (pending != null) {
                        KeyCapSequence(
                            binding = pending,
                            isMacOs = isMacOs,
                            labels = keyLabels,
                            highlighted = true,
                            highlightTone = accent,
                        )
                    } else {
                        KeyLabelFormatter
                            .heldModifierTokens(state.heldModifiers, isMacOs, keyLabels)
                            .forEach { token -> KeyCap(text = token, highlighted = true, highlightTone = accent) }
                        DashedKeySlot(accentColor = accent)
                    }
                }
            }
            Text(
                text = stringResource(Res.string.shortcuts_capture_helper),
                style = MeloType.labelSmall,
                color = MeloColors.textSecondary,
            )
        }
    }
}

@Composable
internal fun InPlaceConflictCard(
    title: String,
    state: CaptureState.Conflict,
    isMacOs: Boolean,
    keyLabels: KeyLabels,
    onKeyEvent: (KeyEvent) -> Boolean,
    onReplace: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val warning = shortcutWarningColor()
    val focusRequester = remember { FocusRequester() }
    val conflictingTitle = stringResource(ActionStrings.resourcesFor(state.conflictingActionId).title)

    LaunchedEffect(state.candidate) {
        runCatching { focusRequester.requestFocus() }
    }

    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent(onKeyEvent),
        shape = RoundedCornerShape(12.dp),
        color = warning.copy(alpha = 0.08f),
        border = BorderStroke(1.5.dp, warning.copy(alpha = 0.85f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MeloColors.textPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = title,
                        style = MeloType.body,
                        fontWeight = FontWeight.SemiBold,
                        color = MeloColors.textPrimary,
                    )
                }
                KeyCapSequence(
                    binding = state.candidate,
                    isMacOs = isMacOs,
                    labels = keyLabels,
                    highlighted = true,
                    highlightTone = warning,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.WarningAmber,
                    contentDescription = null,
                    tint = warning,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(Res.string.shortcuts_conflict_message, conflictingTitle),
                    style = MeloType.labelMedium,
                    color = MeloColors.textPrimary,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onReplace,
                    modifier = Modifier.heightIn(min = 40.dp).meloFocusRing(RoundedCornerShape(999.dp)),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = warning,
                            contentColor = Color(0xFF14110A),
                        ),
                ) {
                    Text(
                        text = stringResource(Res.string.shortcuts_conflict_replace),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                TextButton(
                    onClick = onCancel,
                    modifier = Modifier.heightIn(min = 40.dp).meloFocusRing(RoundedCornerShape(999.dp)),
                ) {
                    Text(
                        text = stringResource(Res.string.common_action_cancel),
                        color = MeloColors.textPrimary,
                    )
                }
            }
        }
    }
}

@Composable
internal fun InPlaceReservedCard(
    title: String,
    state: CaptureState.Reserved,
    isMacOs: Boolean,
    keyLabels: KeyLabels,
    onKeyEvent: (KeyEvent) -> Boolean,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val errorColor = MaterialTheme.colorScheme.error
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(state.rejectedBinding) {
        runCatching { focusRequester.requestFocus() }
    }

    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent(onKeyEvent),
        shape = RoundedCornerShape(12.dp),
        color = errorColor.copy(alpha = 0.08f),
        border = BorderStroke(1.5.dp, errorColor.copy(alpha = 0.85f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MeloColors.textPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = title,
                        style = MeloType.body,
                        fontWeight = FontWeight.SemiBold,
                        color = MeloColors.textPrimary,
                    )
                }
                KeyCapSequence(
                    binding = state.rejectedBinding,
                    isMacOs = isMacOs,
                    labels = keyLabels,
                    highlighted = true,
                    highlightTone = errorColor,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = null,
                    tint = errorColor,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(ActionStrings.reservedReasonMessage(state.reason)),
                    style = MeloType.labelMedium,
                    color = errorColor,
                )
            }
        }
    }
}

@Composable
internal fun CompactShortcutCard(
    actionId: String,
    title: String,
    bindings: List<KeyBinding>,
    isCustomized: Boolean,
    isMacOs: Boolean,
    keyLabels: KeyLabels,
    onEdit: () -> Unit,
) {
    val editA11y = stringResource(Res.string.shortcuts_a11y_edit, title)
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .meloFocusRing(RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.Button, onClick = onEdit),
        shape = RoundedCornerShape(14.dp),
        color = MeloColors.surface2.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MeloColors.border),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = ActionIcons.iconFor(actionId),
                    contentDescription = null,
                    tint = MeloColors.textSecondary,
                    modifier = Modifier.size(20.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = title,
                        style = MeloType.body,
                        fontWeight = FontWeight.Medium,
                        color = MeloColors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (bindings.isEmpty()) {
                            Text(
                                text = stringResource(Res.string.shortcuts_unassigned),
                                style = MeloType.labelSmall,
                                color = MeloColors.textMuted,
                            )
                        } else {
                            KeyCapSequence(
                                binding = bindings.first(),
                                isMacOs = isMacOs,
                                labels = keyLabels,
                                compact = true,
                            )
                        }
                        if (isCustomized) {
                            CustomizedShortcutBadge()
                        }
                    }
                }
            }
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = editA11y,
                tint = MeloColors.textSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
