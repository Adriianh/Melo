@file:Suppress(
    "FunctionNaming",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.app

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.runtime.Composable
import com.github.adriianh.core.domain.model.update.UpdateChannel
import com.github.adriianh.core.domain.model.update.UpdateState
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.app_update_action
import com.github.adriianh.melo.resources.app_update_available_banner
import com.github.adriianh.melo.ui.components.feedback.MeloBanner
import com.github.adriianh.melo.ui.components.feedback.OfflineModeBanner
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AppBanners(
    isOfflineMode: Boolean,
    isManualOffline: Boolean,
    updateState: UpdateState,
    dismissedUpdateVersion: String?,
    onDisableManualOffline: () -> Unit,
    onRetryNetwork: () -> Unit,
    onOpenSettingsForUpdate: () -> Unit,
    onDismissUpdateBanner: (String) -> Unit,
) {
    OfflineModeBanner(
        visible = isOfflineMode,
        isManualOffline = isManualOffline,
        onDisableManual = onDisableManualOffline,
        onRetry = onRetryNetwork,
    )

    val availableUpdate = updateState as? UpdateState.UpdateAvailable
    MeloBanner(
        visible =
            availableUpdate != null &&
                availableUpdate.release.version != dismissedUpdateVersion,
        title =
            availableUpdate?.let { update ->
                val channelTag =
                    if (update.release.channel == UpdateChannel.NIGHTLY) {
                        " (Nightly)"
                    } else {
                        ""
                    }
                stringResource(
                    Res.string.app_update_available_banner,
                    update.release.version,
                    channelTag,
                )
            } ?: "",
        icon = Icons.Default.SystemUpdate,
        actionLabel = stringResource(Res.string.app_update_action),
        onAction = onOpenSettingsForUpdate,
        onDismiss = {
            availableUpdate?.let { onDismissUpdateBanner(it.release.version) }
        },
    )
}
