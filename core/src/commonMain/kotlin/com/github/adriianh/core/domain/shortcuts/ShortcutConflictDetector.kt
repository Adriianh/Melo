package com.github.adriianh.core.domain.shortcuts

import com.github.adriianh.core.domain.model.shortcuts.KeyBinding
import com.github.adriianh.core.domain.model.shortcuts.KeybindExportEnvelope
import com.github.adriianh.core.domain.model.shortcuts.KeybindOverrides
import com.github.adriianh.core.domain.model.shortcuts.MAX_BINDINGS_PER_ACTION
import com.github.adriianh.core.domain.model.shortcuts.ShortcutContext

data class ShortcutConflict(
    val conflictingActionId: String,
    val binding: KeyBinding,
)

data class KeybindImportPreview(
    val mergedOverrides: KeybindOverrides,
    val appliedCount: Int,
    val ignoredUnknownIds: List<String>,
    val droppedReservedCount: Int,
    val overwrittenConflictsCount: Int,
)

object ShortcutConflictDetector {
    fun contextsOverlap(
        a: ShortcutContext,
        b: ShortcutContext,
    ): Boolean = a == b || a == ShortcutContext.APP_WIDE || b == ShortcutContext.APP_WIDE

    fun findConflict(
        actionId: String,
        candidate: KeyBinding,
        resolvedKeymap: Map<String, List<KeyBinding>>,
    ): ShortcutConflict? {
        val targetAction = ActionRegistry.findById(actionId) ?: return null
        return ActionRegistry.actions
            .firstOrNull { other ->
                other.id != actionId &&
                    contextsOverlap(targetAction.context, other.context) &&
                    candidate in resolvedKeymap[other.id].orEmpty()
            }?.let { conflicting ->
                ShortcutConflict(conflictingActionId = conflicting.id, binding = candidate)
            }
    }

    /**
     * Validates an imported [KeybindExportEnvelope] against [ActionRegistry] and [ReservedShortcuts],
     * applying an imported-file-wins policy for conflicting bindings and returning a pre-apply summary.
     */
    fun validateImport(
        envelope: KeybindExportEnvelope,
        currentOverrides: KeybindOverrides?,
        os: DesktopOs,
    ): KeybindImportPreview {
        val unknownIds = mutableListOf<String>()
        var droppedReserved = 0
        var appliedCount = 0
        var overwrittenConflicts = 0

        var workingOverrides = currentOverrides ?: KeybindOverrides()

        for ((actionId, rawBindings) in envelope.overrides) {
            if (ActionRegistry.findById(actionId) == null) {
                unknownIds += actionId
            } else {
                val validBindings = mutableListOf<KeyBinding>()
                for (binding in rawBindings.distinct()) {
                    if (ReservedShortcuts.check(binding, os) != null) {
                        droppedReserved++
                    } else if (validBindings.size < MAX_BINDINGS_PER_ACTION) {
                        validBindings += binding
                    }
                }

                // If every binding in a non-empty entry was reserved, keep the existing action intact.
                val shouldApply = rawBindings.isEmpty() || validBindings.isNotEmpty()
                if (shouldApply) {
                    val conflictResolution = resolveImportConflicts(actionId, validBindings, workingOverrides)
                    workingOverrides =
                        KeymapResolver.withOverride(conflictResolution.first, actionId, validBindings)
                    overwrittenConflicts += conflictResolution.second
                    appliedCount++
                }
            }
        }

        return KeybindImportPreview(
            mergedOverrides = workingOverrides,
            appliedCount = appliedCount,
            ignoredUnknownIds = unknownIds,
            droppedReservedCount = droppedReserved,
            overwrittenConflictsCount = overwrittenConflicts,
        )
    }

    private fun resolveImportConflicts(
        actionId: String,
        accepted: List<KeyBinding>,
        current: KeybindOverrides,
    ): Pair<KeybindOverrides, Int> {
        var updated = current
        var conflicts = 0
        for (binding in accepted) {
            val resolved = KeymapResolver.resolveAll(updated)
            val conflict = findConflict(actionId, binding, resolved)
            if (conflict != null) {
                val remaining = resolved[conflict.conflictingActionId].orEmpty().filterNot { it == binding }
                updated = KeymapResolver.withOverride(updated, conflict.conflictingActionId, remaining)
                conflicts++
            }
        }
        return updated to conflicts
    }
}
