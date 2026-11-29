@file:Suppress(
    "FunctionNaming",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.usecase.settings.UpdateSettingsUseCase
import com.github.adriianh.core.util.MeloVersion
import com.github.adriianh.melo.ui.settings.UpdateViewModel
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
internal fun AppUpdateEffects(
    settings: Settings,
    isOfflineMode: Boolean,
    updateSettingsUseCase: UpdateSettingsUseCase,
    updateViewModel: UpdateViewModel,
) {
    LaunchedEffect(settings.lastSeenVersion, settings.pendingPostUpdateVersion, isOfflineMode) {
        val lastSeen = settings.lastSeenVersion
        val pendingVersion = settings.pendingPostUpdateVersion
        if (lastSeen == null) {
            updateSettingsUseCase { current ->
                current.copy(
                    lastSeenVersion = MeloVersion.CURRENT,
                    pendingPostUpdateVersion = null,
                )
            }
        } else if (lastSeen != MeloVersion.CURRENT) {
            if (pendingVersion != null && !isOfflineMode) {
                updateViewModel.loadInstalledChangelog(
                    version = MeloVersion.CURRENT,
                    channel = settings.updateChannel,
                )
            } else if (pendingVersion == null) {
                updateSettingsUseCase { current ->
                    current.copy(lastSeenVersion = MeloVersion.CURRENT)
                }
            }
        } else if (pendingVersion != null) {
            updateSettingsUseCase { current ->
                current.copy(pendingPostUpdateVersion = null)
            }
        }
    }

    LaunchedEffect(settings.autoCheckUpdates, settings.updateChannel) {
        if (settings.autoCheckUpdates) {
            delay(4000.milliseconds)
            updateViewModel.checkForUpdates(settings.updateChannel)
        }
    }
}
