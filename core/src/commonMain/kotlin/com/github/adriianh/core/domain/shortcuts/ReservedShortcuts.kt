package com.github.adriianh.core.domain.shortcuts

import com.github.adriianh.core.domain.model.shortcuts.KeyBinding
import com.github.adriianh.core.domain.model.shortcuts.LogicalKey
import com.github.adriianh.core.domain.model.shortcuts.NamedKey

enum class DesktopOs {
    WINDOWS,
    LINUX,
    MACOS,
    ANDROID,
    IOS,
    OTHER,
}

enum class ReservedReason {
    MODIFIER_ONLY,
    FOCUS_NAVIGATION,
    DISMISS_CANCEL,
    CONFIRM_ACTION,
    TEXT_EDITING,
    OS_WINDOWS_LINUX,
    OS_MACOS,
    OS_ANDROID,
}

object ReservedShortcuts {
    private val commonTextEditBindings: Set<KeyBinding> =
        setOf(
            KeyBinding.char("c", mod = true),
            KeyBinding.char("v", mod = true),
            KeyBinding.char("x", mod = true),
            KeyBinding.char("a", mod = true),
            KeyBinding.char("z", mod = true),
            KeyBinding.char("z", mod = true, shift = true),
        )

    private val nonMacTextEditRedo: KeyBinding = KeyBinding.char("y", mod = true)

    private val windowsLinuxOsBindings: Set<KeyBinding> =
        setOf(
            KeyBinding.named(NamedKey.F4, alt = true),
            KeyBinding.named(NamedKey.TAB, alt = true),
            KeyBinding.named(NamedKey.TAB, alt = true, shift = true),
            KeyBinding.named(NamedKey.DELETE, mod = true, alt = true),
            KeyBinding.named(NamedKey.DELETE, ctrl = true, alt = true),
        )

    private val macOsBindings: Set<KeyBinding> =
        setOf(
            KeyBinding.char("q", mod = true),
            KeyBinding.char("w", mod = true),
            KeyBinding.char("h", mod = true),
            KeyBinding.char("m", mod = true),
            KeyBinding.named(NamedKey.TAB, mod = true),
            KeyBinding.named(NamedKey.SPACE, mod = true),
            KeyBinding.named(NamedKey.ESCAPE, mod = true, alt = true),
        )

    private val androidOsBindings: Set<KeyBinding> =
        setOf(
            KeyBinding.named(NamedKey.TAB, alt = true),
            KeyBinding.named(NamedKey.ENTER, mod = true, alt = true),
            KeyBinding.named(NamedKey.BACKSPACE, mod = true, alt = true),
        )

    private val textNavigationNeverIntercept: Set<KeyBinding> =
        setOf(
            KeyBinding.named(NamedKey.ARROW_LEFT, mod = true),
            KeyBinding.named(NamedKey.ARROW_RIGHT, mod = true),
            KeyBinding.named(NamedKey.ARROW_LEFT, mod = true, shift = true),
            KeyBinding.named(NamedKey.ARROW_RIGHT, mod = true, shift = true),
            KeyBinding.named(NamedKey.BACKSPACE, mod = true),
            KeyBinding.named(NamedKey.DELETE, mod = true),
            KeyBinding.named(NamedKey.ARROW_LEFT, shift = true),
            KeyBinding.named(NamedKey.ARROW_RIGHT, shift = true),
            KeyBinding.named(NamedKey.ARROW_UP, shift = true),
            KeyBinding.named(NamedKey.ARROW_DOWN, shift = true),
            KeyBinding.named(NamedKey.HOME, shift = true),
            KeyBinding.named(NamedKey.END, shift = true),
        )

    fun check(
        binding: KeyBinding,
        os: DesktopOs,
    ): ReservedReason? =
        when {
            isFocusNavigation(binding) -> ReservedReason.FOCUS_NAVIGATION
            isDismissCancel(binding) -> ReservedReason.DISMISS_CANCEL
            isConfirmAction(binding) -> ReservedReason.CONFIRM_ACTION
            isTextEditing(binding, os) -> ReservedReason.TEXT_EDITING
            else -> checkOsReserved(binding, os)
        }

    fun isNeverInterceptInTextField(
        binding: KeyBinding,
        isMacOs: Boolean,
    ): Boolean {
        val os = if (isMacOs) DesktopOs.MACOS else DesktopOs.WINDOWS
        return isTextEditing(binding, os) || binding in textNavigationNeverIntercept
    }

    private fun isFocusNavigation(binding: KeyBinding): Boolean =
        binding.key == LogicalKey.Named(NamedKey.TAB) && !binding.hasPrimaryOrAltModifier

    private fun isDismissCancel(binding: KeyBinding): Boolean =
        binding.key == LogicalKey.Named(NamedKey.ESCAPE) && !binding.hasPrimaryOrAltModifier && !binding.shift

    private fun isConfirmAction(binding: KeyBinding): Boolean =
        binding.key == LogicalKey.Named(NamedKey.ENTER) && !binding.hasPrimaryOrAltModifier

    private fun isTextEditing(
        binding: KeyBinding,
        os: DesktopOs,
    ): Boolean {
        val isNonMacRedo = os != DesktopOs.MACOS && binding == nonMacTextEditRedo
        return binding in commonTextEditBindings || isNonMacRedo
    }

    private fun checkOsReserved(
        binding: KeyBinding,
        os: DesktopOs,
    ): ReservedReason? =
        when (os) {
            DesktopOs.WINDOWS, DesktopOs.LINUX ->
                if (binding in windowsLinuxOsBindings) ReservedReason.OS_WINDOWS_LINUX else null
            DesktopOs.MACOS ->
                if (binding in macOsBindings) ReservedReason.OS_MACOS else null
            DesktopOs.ANDROID ->
                if (binding in androidOsBindings) ReservedReason.OS_ANDROID else null
            DesktopOs.IOS, DesktopOs.OTHER -> null
        }
}
