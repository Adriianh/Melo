@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.shortcuts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import kotlinx.coroutines.launch

/**
 * LIFO registry of active search inputs across screens and modal surfaces (such as Settings).
 * Pressing the focus-search shortcut (`/`) focuses the top-most registered search bar in the
 * current view first, falling back to navigating to the Search tab only when none is available.
 */
@Stable
class SearchFocusController {
    private val entries = mutableStateListOf<Entry>()

    var pendingNavigateToSearchFocus by mutableStateOf(false)

    fun register(
        isModal: Boolean = false,
        onFocus: () -> Boolean,
    ): Any {
        val entry = Entry(isModal = isModal, onFocus = onFocus)
        entries.add(entry)
        return entry
    }

    fun unregister(token: Any) {
        entries.remove(token)
    }

    fun focusActiveSearch(modalOnly: Boolean = false): Boolean {
        val candidates =
            if (modalOnly) {
                entries.asReversed().filter { it.isModal }
            } else {
                entries.asReversed()
            }
        return candidates.any { it.onFocus() }
    }

    fun consumePendingNavigateToSearchFocus(): Boolean {
        if (!pendingNavigateToSearchFocus) return false
        pendingNavigateToSearchFocus = false
        return true
    }

    private class Entry(
        val isModal: Boolean,
        val onFocus: () -> Boolean,
    )
}

val LocalSearchFocusController = compositionLocalOf { SearchFocusController() }

/**
 * Registers a search bar's [FocusRequester] with [LocalSearchFocusController].
 * Focus is requested after the current frame so the `/` keydown never leaks into the input field.
 */
@Composable
fun RegisterSearchFocusTarget(
    focusRequester: FocusRequester,
    isModal: Boolean = false,
    enabled: Boolean = true,
    needsExpandBeforeFocus: Boolean = false,
    onPrepareFocus: (() -> Unit)? = null,
) {
    val controller = LocalSearchFocusController.current
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val latestPrepare by rememberUpdatedState(onPrepareFocus)
    val latestNeedsExpand by rememberUpdatedState(needsExpandBeforeFocus)

    DisposableEffect(controller, focusRequester, isModal, enabled) {
        if (!enabled) {
            onDispose { }
        } else {
            val token =
                controller.register(isModal = isModal) {
                    val expandFirst = latestNeedsExpand
                    latestPrepare?.invoke()
                    scope.launch {
                        withFrameNanos { }
                        if (expandFirst) {
                            withFrameNanos { }
                        }
                        runCatching { focusRequester.requestFocus() }
                        keyboardController?.show()
                    }
                    true
                }
            onDispose { controller.unregister(token) }
        }
    }
}
