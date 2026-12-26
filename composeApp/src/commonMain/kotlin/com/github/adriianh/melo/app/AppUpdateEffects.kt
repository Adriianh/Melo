@file:Suppress(
    "FunctionNaming",
    "MatchingDeclarationName",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.usecase.settings.UpdateSettingsUseCase
import com.github.adriianh.core.util.MeloVersion
import com.github.adriianh.melo.ui.settings.UpdateViewModel
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

internal enum class PostUpdateAction {
    NONE,
    INITIALIZE_VERSION,
    LOAD_CHANGELOG,
    SYNC_LAST_SEEN_VERSION,
    CLEAR_STALE_PENDING,
}

internal fun resolvePostUpdateAction(
    lastSeenVersion: String?,
    pendingPostUpdateVersion: String?,
    currentVersion: String,
    isOfflineMode: Boolean,
    isInitialCheck: Boolean,
): PostUpdateAction =
    when {
        lastSeenVersion == null -> PostUpdateAction.INITIALIZE_VERSION
        lastSeenVersion != currentVersion && pendingPostUpdateVersion != null && !isOfflineMode ->
            PostUpdateAction.LOAD_CHANGELOG
        lastSeenVersion != currentVersion && pendingPostUpdateVersion == null ->
            PostUpdateAction.SYNC_LAST_SEEN_VERSION
        lastSeenVersion == currentVersion && pendingPostUpdateVersion != null && isInitialCheck ->
            PostUpdateAction.CLEAR_STALE_PENDING
        else -> PostUpdateAction.NONE
    }

@Composable
internal fun AppUpdateEffects(
    settings: Settings,
    isOfflineMode: Boolean,
    updateSettingsUseCase: UpdateSettingsUseCase,
    updateViewModel: UpdateViewModel,
) {
    var isInitialCheck by remember { mutableStateOf(true) }

    LaunchedEffect(settings.lastSeenVersion, settings.pendingPostUpdateVersion, isOfflineMode) {
        val action =
            resolvePostUpdateAction(
                lastSeenVersion = settings.lastSeenVersion,
                pendingPostUpdateVersion = settings.pendingPostUpdateVersion,
                currentVersion = MeloVersion.CURRENT,
                isOfflineMode = isOfflineMode,
                isInitialCheck = isInitialCheck,
            )
        isInitialCheck = false
        when (action) {
            PostUpdateAction.INITIALIZE_VERSION ->
                updateSettingsUseCase { current ->
                    current.copy(
                        lastSeenVersion = MeloVersion.CURRENT,
                        pendingPostUpdateVersion = null,
                    )
                }

            PostUpdateAction.LOAD_CHANGELOG ->
                updateViewModel.loadInstalledChangelog(
                    version = MeloVersion.CURRENT,
                    channel = settings.updateChannel,
                )

            PostUpdateAction.SYNC_LAST_SEEN_VERSION ->
                updateSettingsUseCase { current ->
                    current.copy(lastSeenVersion = MeloVersion.CURRENT)
                }

            PostUpdateAction.CLEAR_STALE_PENDING ->
                updateSettingsUseCase { current ->
                    current.copy(pendingPostUpdateVersion = null)
                }

            PostUpdateAction.NONE -> Unit
        }
    }

    LaunchedEffect(settings.autoCheckUpdates, settings.updateChannel) {
        if (settings.autoCheckUpdates) {
            delay(4000.milliseconds)
            updateViewModel.checkForUpdates(settings.updateChannel)
        }
    }
}
