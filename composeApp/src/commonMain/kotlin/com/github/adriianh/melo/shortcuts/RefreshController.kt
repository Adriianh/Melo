@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.shortcuts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberUpdatedState

/**
 * LIFO registry of active refreshable screens.
 * Pressing the refresh shortcut (F5) or invoking Reload from the Command Palette
 * triggers the top-most registered screen's refresh callback.
 */
@Stable
class RefreshController {
    private val entries = mutableStateListOf<Entry>()

    val hasActiveTarget: Boolean
        get() = entries.isNotEmpty()

    fun register(onRefresh: () -> Unit): Any {
        val entry = Entry(onRefresh = onRefresh)
        entries.add(entry)
        return entry
    }

    fun unregister(token: Any) {
        entries.remove(token)
    }

    fun triggerRefresh(): Boolean {
        val target = entries.lastOrNull() ?: return false
        target.onRefresh()
        return true
    }

    private class Entry(
        val onRefresh: () -> Unit,
    )
}

val LocalRefreshController = compositionLocalOf { RefreshController() }

/**
 * Registers the current screen's reload action with [LocalRefreshController].
 */
@Composable
fun RegisterRefreshTarget(
    enabled: Boolean = true,
    onRefresh: () -> Unit,
) {
    val controller = LocalRefreshController.current
    val latestRefresh by rememberUpdatedState(onRefresh)

    DisposableEffect(controller, enabled) {
        if (!enabled) {
            onDispose { }
        } else {
            val token = controller.register { latestRefresh() }
            onDispose { controller.unregister(token) }
        }
    }
}
