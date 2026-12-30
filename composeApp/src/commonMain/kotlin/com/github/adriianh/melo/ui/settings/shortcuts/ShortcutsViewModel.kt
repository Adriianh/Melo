@file:Suppress("TooManyFunctions")

package com.github.adriianh.melo.ui.settings.shortcuts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.adriianh.core.domain.model.shortcuts.KeyBinding
import com.github.adriianh.core.domain.model.shortcuts.KeybindOverrides
import com.github.adriianh.core.domain.model.shortcuts.KeybindSerializer
import com.github.adriianh.core.domain.model.shortcuts.MAX_BINDINGS_PER_ACTION
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureOverrides
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureResolver
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureSlot
import com.github.adriianh.core.domain.model.shortcuts.ShakeSensitivity
import com.github.adriianh.core.domain.shortcuts.DesktopOs
import com.github.adriianh.core.domain.shortcuts.KeybindImportPreview
import com.github.adriianh.core.domain.shortcuts.KeymapResolver
import com.github.adriianh.core.domain.shortcuts.ShortcutConflictDetector
import com.github.adriianh.core.domain.usecase.settings.GetSettingsUseCase
import com.github.adriianh.core.domain.usecase.settings.UpdateSettingsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock

data class ConflictUndoSnapshot(
    val previousOverrides: KeybindOverrides?,
    val fromActionId: String,
    val toActionId: String,
)

sealed interface ShortcutsUiEvent {
    data class ConflictMoved(
        val fromActionId: String,
        val toActionId: String,
    ) : ShortcutsUiEvent

    data class ImportApplied(
        val count: Int,
    ) : ShortcutsUiEvent

    data object ImportInvalid : ShortcutsUiEvent
}

data class ShortcutsUiState(
    val overrides: KeybindOverrides? = null,
    val resolvedKeymap: Map<String, List<KeyBinding>> = KeymapResolver.resolveAll(null),
    val gestureOverrides: MobileGestureOverrides? = null,
    val lastConflictUndo: ConflictUndoSnapshot? = null,
    val pendingImportPreview: KeybindImportPreview? = null,
    val pendingEvent: ShortcutsUiEvent? = null,
)

class ShortcutsViewModel(
    private val getSettingsUseCase: GetSettingsUseCase,
    private val updateSettingsUseCase: UpdateSettingsUseCase,
    private val isoTimestampProvider: () -> String = { Clock.System.now().toString() },
) : ViewModel() {
    private val _uiState = MutableStateFlow(buildInitialState())
    val uiState: StateFlow<ShortcutsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            getSettingsUseCase().collect { settings ->
                _uiState.update { current ->
                    current.copy(
                        overrides = settings.keybinds,
                        resolvedKeymap = KeymapResolver.resolveAll(settings.keybinds),
                        gestureOverrides = settings.mobileGestures,
                    )
                }
            }
        }
    }

    private fun buildInitialState(): ShortcutsUiState {
        val initial = getSettingsUseCase.getInitial()
        return ShortcutsUiState(
            overrides = initial.keybinds,
            resolvedKeymap = KeymapResolver.resolveAll(initial.keybinds),
            gestureOverrides = initial.mobileGestures,
        )
    }

    fun assignBinding(
        actionId: String,
        slotIndex: Int,
        binding: KeyBinding,
    ) {
        val current = _uiState.value.overrides
        val existing = KeymapResolver.resolve(actionId, current).toMutableList()
        val clampedSlot = slotIndex.coerceIn(0, MAX_BINDINGS_PER_ACTION - 1)
        if (clampedSlot < existing.size) {
            existing[clampedSlot] = binding
        } else {
            existing.add(binding)
        }
        persistOverrides(KeymapResolver.withOverride(current, actionId, existing))
    }

    fun clearBinding(
        actionId: String,
        slotIndex: Int,
    ) {
        val current = _uiState.value.overrides
        val existing = KeymapResolver.resolve(actionId, current).toMutableList()
        if (slotIndex in existing.indices) {
            existing.removeAt(slotIndex)
        } else {
            existing.clear()
        }
        persistOverrides(KeymapResolver.withOverride(current, actionId, existing))
    }

    fun replaceConflict(
        actionId: String,
        slotIndex: Int,
        binding: KeyBinding,
        conflictingActionId: String,
    ) {
        val previous = _uiState.value.overrides
        val otherRemaining =
            KeymapResolver.resolve(conflictingActionId, previous).filterNot { it == binding }
        val afterClear = KeymapResolver.withOverride(previous, conflictingActionId, otherRemaining)

        val targetExisting = KeymapResolver.resolve(actionId, afterClear).toMutableList()
        val clampedSlot = slotIndex.coerceIn(0, MAX_BINDINGS_PER_ACTION - 1)
        if (clampedSlot < targetExisting.size) {
            targetExisting[clampedSlot] = binding
        } else {
            targetExisting.add(binding)
        }
        val finalOverrides = KeymapResolver.withOverride(afterClear, actionId, targetExisting)

        _uiState.update { state ->
            state.copy(
                lastConflictUndo =
                    ConflictUndoSnapshot(
                        previousOverrides = previous,
                        fromActionId = conflictingActionId,
                        toActionId = actionId,
                    ),
                pendingEvent =
                    ShortcutsUiEvent.ConflictMoved(
                        fromActionId = conflictingActionId,
                        toActionId = actionId,
                    ),
            )
        }
        persistOverrides(finalOverrides)
    }

    fun undoLastConflictMove() {
        val snapshot = _uiState.value.lastConflictUndo ?: return
        _uiState.update { it.copy(lastConflictUndo = null) }
        persistOverrides(snapshot.previousOverrides)
    }

    fun resetAction(actionId: String) {
        val current = _uiState.value.overrides ?: return
        val updated = current.copy(overrides = current.overrides - actionId)
        persistOverrides(updated.takeIf { it.overrides.isNotEmpty() })
    }

    fun resetAllShortcuts() {
        _uiState.update { it.copy(lastConflictUndo = null) }
        persistOverrides(null)
    }

    fun exportKeybindsJson(): String =
        KeybindSerializer.encodeExport(
            overrides = _uiState.value.overrides,
            exportedAtIso = isoTimestampProvider(),
        )

    fun prepareImport(
        rawJson: String,
        os: DesktopOs,
    ) {
        val decoded = KeybindSerializer.decodeExport(rawJson)
        if (decoded.isFailure) {
            _uiState.update { it.copy(pendingEvent = ShortcutsUiEvent.ImportInvalid) }
            return
        }
        val preview =
            ShortcutConflictDetector.validateImport(
                envelope = decoded.getOrThrow(),
                currentOverrides = _uiState.value.overrides,
                os = os,
            )
        _uiState.update { it.copy(pendingImportPreview = preview) }
    }

    fun confirmImport() {
        val preview = _uiState.value.pendingImportPreview ?: return
        _uiState.update {
            it.copy(
                pendingImportPreview = null,
                pendingEvent = ShortcutsUiEvent.ImportApplied(preview.appliedCount),
            )
        }
        persistOverrides(preview.mergedOverrides.takeIf { it.overrides.isNotEmpty() })
    }

    fun dismissImportPreview() {
        _uiState.update { it.copy(pendingImportPreview = null) }
    }

    fun consumeEvent() {
        _uiState.update { it.copy(pendingEvent = null) }
    }

    fun setMobileGesturesEnabled(enabled: Boolean) {
        val next = (_uiState.value.gestureOverrides ?: MobileGestureOverrides()).copy(enabled = enabled)
        persistGestureOverrides(next)
    }

    fun setMobileGesturesHaptic(enabled: Boolean) {
        val next = (_uiState.value.gestureOverrides ?: MobileGestureOverrides()).copy(hapticFeedback = enabled)
        persistGestureOverrides(next)
    }

    fun setMobileGestureAction(
        slot: MobileGestureSlot,
        actionId: String?,
    ) {
        val next = MobileGestureResolver.withOverride(_uiState.value.gestureOverrides, slot, actionId)
        persistGestureOverrides(next)
    }

    fun setShakeSensitivity(sensitivity: ShakeSensitivity) {
        val next =
            (_uiState.value.gestureOverrides ?: MobileGestureOverrides()).copy(shakeSensitivity = sensitivity)
        persistGestureOverrides(next)
    }

    fun resetMobileGestureAction(actionId: String) {
        val next = MobileGestureResolver.resetAction(_uiState.value.gestureOverrides, actionId)
        persistGestureOverrides(next)
    }

    fun resetMobileGestures() {
        persistGestureOverrides(null)
    }

    private fun persistOverrides(next: KeybindOverrides?) {
        val sanitized = next?.takeIf { it.overrides.isNotEmpty() }
        _uiState.update {
            it.copy(
                overrides = sanitized,
                resolvedKeymap = KeymapResolver.resolveAll(sanitized),
            )
        }
        viewModelScope.launch {
            updateSettingsUseCase { settings -> settings.copy(keybinds = sanitized) }
        }
    }

    private fun persistGestureOverrides(next: MobileGestureOverrides?) {
        _uiState.update { it.copy(gestureOverrides = next) }
        viewModelScope.launch {
            updateSettingsUseCase { settings -> settings.copy(mobileGestures = next) }
        }
    }
}
