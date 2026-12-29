@file:Suppress("FunctionNaming", "LongMethod", "LongParameterList", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.settings.shortcuts

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.shortcuts.KeyBinding
import com.github.adriianh.core.domain.model.shortcuts.LogicalKey
import com.github.adriianh.core.domain.model.shortcuts.NamedKey
import com.github.adriianh.core.domain.shortcuts.DesktopOs
import com.github.adriianh.core.domain.shortcuts.ReservedReason
import com.github.adriianh.core.domain.shortcuts.ReservedShortcuts
import com.github.adriianh.core.domain.shortcuts.ShortcutConflictDetector
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.common_action_cancel
import com.github.adriianh.melo.resources.shortcuts_capture_live_announcement
import com.github.adriianh.melo.resources.shortcuts_capture_sheet_hint
import com.github.adriianh.melo.resources.shortcuts_capture_sheet_remove
import com.github.adriianh.melo.resources.shortcuts_capture_sheet_subtitle
import com.github.adriianh.melo.resources.shortcuts_conflict_message
import com.github.adriianh.melo.resources.shortcuts_conflict_replace
import com.github.adriianh.melo.shortcuts.ActionStrings
import com.github.adriianh.melo.shortcuts.HeldModifiers
import com.github.adriianh.melo.shortcuts.KeyLabelFormatter
import com.github.adriianh.melo.shortcuts.KeyLabels
import com.github.adriianh.melo.shortcuts.extractHeldModifiers
import com.github.adriianh.melo.shortcuts.isModifierOnlyKey
import com.github.adriianh.melo.shortcuts.normalizeKeyEvent
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

sealed interface CaptureState {
    data object Idle : CaptureState

    data class Capturing(
        val actionId: String,
        val slotIndex: Int,
        val heldModifiers: HeldModifiers = HeldModifiers(),
        val pendingBinding: KeyBinding? = null,
    ) : CaptureState

    data class Conflict(
        val actionId: String,
        val slotIndex: Int,
        val candidate: KeyBinding,
        val conflictingActionId: String,
    ) : CaptureState

    data class Reserved(
        val actionId: String,
        val slotIndex: Int,
        val rejectedBinding: KeyBinding,
        val reason: ReservedReason,
    ) : CaptureState
}

sealed interface CaptureEffect {
    data object None : CaptureEffect

    data class ApplyBinding(
        val actionId: String,
        val slotIndex: Int,
        val binding: KeyBinding,
    ) : CaptureEffect

    data class ClearSlot(
        val actionId: String,
        val slotIndex: Int,
    ) : CaptureEffect

    data class ReplaceConflict(
        val actionId: String,
        val slotIndex: Int,
        val binding: KeyBinding,
        val conflictingActionId: String,
    ) : CaptureEffect
}

data class CaptureTransition(
    val nextState: CaptureState,
    val effect: CaptureEffect = CaptureEffect.None,
    val consumed: Boolean = true,
)

/**
 * Pure, deterministic state machine for in-place and bottom-sheet shortcut capture.
 * - Captures on KeyUp so users can adjust modifiers before releasing.
 * - Esc ALWAYS cancels (never traps focus).
 * - Unmodified Backspace clears/unassigns the slot.
 * - Reserved combos keep capture active so the next keypress immediately retries.
 */
object ShortcutCaptureStateMachine {
    fun startCapture(
        actionId: String,
        slotIndex: Int,
    ): CaptureState = CaptureState.Capturing(actionId = actionId, slotIndex = slotIndex)

    fun cancel(): CaptureTransition = CaptureTransition(nextState = CaptureState.Idle)

    fun confirmReplace(state: CaptureState): CaptureTransition =
        when (state) {
            is CaptureState.Conflict ->
                CaptureTransition(
                    nextState = CaptureState.Idle,
                    effect =
                        CaptureEffect.ReplaceConflict(
                            actionId = state.actionId,
                            slotIndex = state.slotIndex,
                            binding = state.candidate,
                            conflictingActionId = state.conflictingActionId,
                        ),
                )
            else -> CaptureTransition(nextState = state, consumed = false)
        }

    fun onKeyDown(
        state: CaptureState,
        isModifierOnly: Boolean,
        heldModifiers: HeldModifiers,
        normalizedBinding: KeyBinding?,
    ): CaptureTransition =
        when (state) {
            CaptureState.Idle -> CaptureTransition(nextState = state, consumed = false)
            is CaptureState.Conflict -> handleConflictKeyDown(state, normalizedBinding)
            is CaptureState.Reserved ->
                handleCapturingKeyDown(
                    capturing = CaptureState.Capturing(state.actionId, state.slotIndex),
                    isModifierOnly = isModifierOnly,
                    heldModifiers = heldModifiers,
                    normalizedBinding = normalizedBinding,
                )
            is CaptureState.Capturing ->
                handleCapturingKeyDown(state, isModifierOnly, heldModifiers, normalizedBinding)
        }

    fun onKeyUp(
        state: CaptureState,
        isModifierOnly: Boolean,
        heldModifiers: HeldModifiers,
        resolvedKeymap: Map<String, List<KeyBinding>>,
        os: DesktopOs,
    ): CaptureTransition =
        when (state) {
            is CaptureState.Capturing ->
                handleCapturingKeyUp(state, isModifierOnly, heldModifiers, resolvedKeymap, os)
            else -> CaptureTransition(nextState = state, consumed = false)
        }

    private fun handleConflictKeyDown(
        state: CaptureState.Conflict,
        normalizedBinding: KeyBinding?,
    ): CaptureTransition {
        val isEscape =
            normalizedBinding != null &&
                normalizedBinding.key == LogicalKey.Named(NamedKey.ESCAPE) &&
                !normalizedBinding.hasPrimaryOrAltModifier
        return if (isEscape) {
            CaptureTransition(nextState = CaptureState.Idle)
        } else {
            CaptureTransition(nextState = state, consumed = false)
        }
    }

    private fun handleCapturingKeyDown(
        capturing: CaptureState.Capturing,
        isModifierOnly: Boolean,
        heldModifiers: HeldModifiers,
        normalizedBinding: KeyBinding?,
    ): CaptureTransition {
        val isUnmodifiedEscape =
            normalizedBinding == KeyBinding.named(NamedKey.ESCAPE)
        val isUnmodifiedBackspace =
            normalizedBinding == KeyBinding.named(NamedKey.BACKSPACE)

        return when {
            isUnmodifiedEscape -> CaptureTransition(nextState = CaptureState.Idle)
            isUnmodifiedBackspace ->
                CaptureTransition(
                    nextState = CaptureState.Idle,
                    effect = CaptureEffect.ClearSlot(capturing.actionId, capturing.slotIndex),
                )
            isModifierOnly ->
                CaptureTransition(
                    nextState = capturing.copy(heldModifiers = heldModifiers),
                )
            normalizedBinding != null ->
                CaptureTransition(
                    nextState =
                        capturing.copy(
                            heldModifiers = heldModifiers,
                            pendingBinding = normalizedBinding,
                        ),
                )
            else -> CaptureTransition(nextState = capturing)
        }
    }

    private fun handleCapturingKeyUp(
        capturing: CaptureState.Capturing,
        isModifierOnly: Boolean,
        heldModifiers: HeldModifiers,
        resolvedKeymap: Map<String, List<KeyBinding>>,
        os: DesktopOs,
    ): CaptureTransition {
        val candidate = capturing.pendingBinding
        return when {
            candidate == null ->
                CaptureTransition(nextState = capturing.copy(heldModifiers = heldModifiers))
            isModifierOnly ->
                CaptureTransition(nextState = capturing.copy(heldModifiers = heldModifiers))
            else -> evaluateCandidate(capturing, candidate, resolvedKeymap, os)
        }
    }

    private fun evaluateCandidate(
        capturing: CaptureState.Capturing,
        candidate: KeyBinding,
        resolvedKeymap: Map<String, List<KeyBinding>>,
        os: DesktopOs,
    ): CaptureTransition {
        val reservedReason = ReservedShortcuts.check(candidate, os)
        val conflict =
            if (reservedReason == null) {
                ShortcutConflictDetector.findConflict(capturing.actionId, candidate, resolvedKeymap)
            } else {
                null
            }
        return when {
            reservedReason != null ->
                CaptureTransition(
                    nextState =
                        CaptureState.Reserved(
                            actionId = capturing.actionId,
                            slotIndex = capturing.slotIndex,
                            rejectedBinding = candidate,
                            reason = reservedReason,
                        ),
                )
            conflict != null ->
                CaptureTransition(
                    nextState =
                        CaptureState.Conflict(
                            actionId = capturing.actionId,
                            slotIndex = capturing.slotIndex,
                            candidate = candidate,
                            conflictingActionId = conflict.conflictingActionId,
                        ),
                )
            else ->
                CaptureTransition(
                    nextState = CaptureState.Idle,
                    effect = CaptureEffect.ApplyBinding(capturing.actionId, capturing.slotIndex, candidate),
                )
        }
    }
}

internal fun processCaptureKeyEvent(
    event: KeyEvent,
    state: CaptureState,
    resolvedKeymap: Map<String, List<KeyBinding>>,
    isMacOs: Boolean,
    os: DesktopOs,
): CaptureTransition {
    val isModOnly = isModifierOnlyKey(event.key)
    val held = extractHeldModifiers(event, isMacOs = isMacOs)
    val normalized = normalizeKeyEvent(event, isMacOs = isMacOs)
    return when (event.type) {
        KeyEventType.KeyDown -> ShortcutCaptureStateMachine.onKeyDown(state, isModOnly, held, normalized)
        KeyEventType.KeyUp -> ShortcutCaptureStateMachine.onKeyUp(state, isModOnly, held, resolvedKeymap, os)
        else -> CaptureTransition(nextState = state, consumed = false)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShortcutCaptureBottomSheet(
    captureState: CaptureState,
    actionTitle: String,
    isMacOs: Boolean,
    keyLabels: KeyLabels,
    onKeyEvent: (KeyEvent) -> Boolean,
    onRemove: () -> Unit,
    onConfirmReplace: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusRequester = remember { FocusRequester() }
    val announcement = stringResource(Res.string.shortcuts_capture_live_announcement, actionTitle)

    LaunchedEffect(captureState) {
        runCatching { focusRequester.requestFocus() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MeloColors.modalSurface,
    ) {
        ShortcutCaptureSheetBody(
            captureState = captureState,
            actionTitle = actionTitle,
            announcement = announcement,
            isMacOs = isMacOs,
            keyLabels = keyLabels,
            onRemove = onRemove,
            onConfirmReplace = onConfirmReplace,
            onDismiss = onDismiss,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .focusable()
                    .onPreviewKeyEvent(onKeyEvent),
        )
    }
}

@Composable
internal fun ShortcutCaptureSheetBody(
    captureState: CaptureState,
    actionTitle: String,
    announcement: String,
    isMacOs: Boolean,
    keyLabels: KeyLabels,
    onRemove: () -> Unit,
    onConfirmReplace: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    Column(
        modifier =
            modifier
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            modifier =
                Modifier.semantics {
                    liveRegion = LiveRegionMode.Polite
                    contentDescription = announcement
                },
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = actionTitle,
                style = MeloType.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MeloColors.textPrimary,
            )
            Text(
                text = stringResource(Res.string.shortcuts_capture_sheet_subtitle),
                style = MeloType.body,
                color = MeloColors.textSecondary,
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth().heightIn(min = 84.dp),
            shape = RoundedCornerShape(16.dp),
            color = accent.copy(alpha = 0.08f),
            border = BorderStroke(1.5.dp, accent),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(16.dp)) {
                when (captureState) {
                    is CaptureState.Capturing -> {
                        val pending = captureState.pendingBinding
                        if (pending != null) {
                            KeyCapSequence(binding = pending, isMacOs = isMacOs, labels = keyLabels, highlighted = true)
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                KeyLabelFormatter
                                    .heldModifierTokens(captureState.heldModifiers, isMacOs, keyLabels)
                                    .forEach { token -> KeyCap(text = token, highlighted = true) }
                                DashedKeySlot(placeholder = "", accentColor = accent)
                            }
                        }
                    }
                    is CaptureState.Conflict -> {
                        KeyCapSequence(
                            binding = captureState.candidate,
                            isMacOs = isMacOs,
                            labels = keyLabels,
                            highlighted = true,
                        )
                    }
                    is CaptureState.Reserved -> {
                        KeyCapSequence(
                            binding = captureState.rejectedBinding,
                            isMacOs = isMacOs,
                            labels = keyLabels,
                            highlighted = true,
                        )
                    }
                    CaptureState.Idle -> DashedKeySlot(accentColor = accent)
                }
            }
        }

        when (captureState) {
            is CaptureState.Conflict -> {
                val otherTitle = stringResource(ActionStrings.resourcesFor(captureState.conflictingActionId).title)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = accent,
                    )
                    Text(
                        text = stringResource(Res.string.shortcuts_conflict_message, otherTitle),
                        style = MeloType.labelMedium,
                        color = accent,
                    )
                }
            }
            is CaptureState.Reserved -> {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                    )
                    Text(
                        text = stringResource(ActionStrings.reservedReasonMessage(captureState.reason)),
                        style = MeloType.labelMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            else -> {
                Text(
                    text = stringResource(Res.string.shortcuts_capture_sheet_hint),
                    style = MeloType.labelMedium,
                    color = MeloColors.textSecondary,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (captureState is CaptureState.Conflict) {
                Button(
                    onClick = onConfirmReplace,
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                ) {
                    Text(text = stringResource(Res.string.shortcuts_conflict_replace))
                }
            } else {
                OutlinedButton(
                    onClick = onRemove,
                    modifier = Modifier.heightIn(min = 48.dp),
                    border = BorderStroke(1.dp, MeloColors.borderStrong),
                ) {
                    Text(
                        text = stringResource(Res.string.shortcuts_capture_sheet_remove),
                        color = MeloColors.textPrimary,
                    )
                }
            }

            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
                border = BorderStroke(1.dp, MeloColors.borderStrong),
            ) {
                Text(
                    text = stringResource(Res.string.common_action_cancel),
                    color = MeloColors.textPrimary,
                )
            }
        }
    }
}
