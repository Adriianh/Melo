package com.github.adriianh.core.domain.shortcuts

import com.github.adriianh.core.domain.model.shortcuts.AppAction
import com.github.adriianh.core.domain.model.shortcuts.KeyBinding
import com.github.adriianh.core.domain.model.shortcuts.KeybindOverrides
import com.github.adriianh.core.domain.model.shortcuts.MAX_BINDINGS_PER_ACTION
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureSlot
import com.github.adriianh.core.domain.model.shortcuts.ShortcutCategory

object ActionRegistry {
    val actions: List<AppAction> = GeneratedActionCatalog.actions

    private val byId: Map<String, AppAction> = actions.associateBy { it.id }

    fun findById(id: String): AppAction? = byId[id]

    fun defaultBindingsFor(id: String): List<KeyBinding> = byId[id]?.defaultBindings.orEmpty()

    fun byCategory(category: ShortcutCategory): List<AppAction> = actions.filter { it.category == category }

    fun compatibleActionsForGesture(slot: MobileGestureSlot): List<AppAction> =
        actions.filter { action ->
            slot in action.supportedGestureSlots
        }
}

object KeymapResolver {
    fun resolve(
        action: AppAction,
        overrides: KeybindOverrides?,
    ): List<KeyBinding> {
        val overrideMap = overrides?.overrides ?: return action.defaultBindings
        return if (action.id in overrideMap) {
            overrideMap[action.id].orEmpty().distinct().take(MAX_BINDINGS_PER_ACTION)
        } else {
            action.defaultBindings
        }
    }

    fun resolve(
        actionId: String,
        overrides: KeybindOverrides?,
    ): List<KeyBinding> {
        val action = ActionRegistry.findById(actionId) ?: return emptyList()
        return resolve(action, overrides)
    }

    fun resolveAll(overrides: KeybindOverrides?): Map<String, List<KeyBinding>> =
        ActionRegistry.actions.associate { action ->
            action.id to resolve(action, overrides)
        }

    fun isModifiedFromDefault(
        actionId: String,
        overrides: KeybindOverrides?,
    ): Boolean {
        val action = ActionRegistry.findById(actionId) ?: return false
        return resolve(action, overrides) != action.defaultBindings
    }

    fun isCustomized(
        actionId: String,
        overrides: KeybindOverrides?,
    ): Boolean {
        val resolved = resolve(actionId, overrides)
        return resolved.isNotEmpty() && isModifiedFromDefault(actionId, overrides)
    }

    fun withOverride(
        current: KeybindOverrides?,
        actionId: String,
        bindings: List<KeyBinding>,
    ): KeybindOverrides {
        val action = ActionRegistry.findById(actionId) ?: return current ?: KeybindOverrides()
        val sanitized = bindings.distinct().take(MAX_BINDINGS_PER_ACTION)
        val base = current ?: KeybindOverrides()
        val updated = base.overrides.toMutableMap()
        if (sanitized == action.defaultBindings) {
            updated.remove(actionId)
        } else {
            updated[actionId] = sanitized
        }
        return base.copy(overrides = updated)
    }

    fun buildReverseIndex(resolvedKeymap: Map<String, List<KeyBinding>>): Map<KeyBinding, List<AppAction>> {
        val index = mutableMapOf<KeyBinding, MutableList<AppAction>>()
        for (action in ActionRegistry.actions) {
            val bindings = resolvedKeymap[action.id].orEmpty()
            for (binding in bindings) {
                index.getOrPut(binding) { mutableListOf() }.add(action)
            }
        }
        return index
    }
}
