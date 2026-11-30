@file:Suppress(
    "FunctionNaming",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.settings

import androidx.compose.runtime.Composable
import com.github.adriianh.core.domain.model.AccountProfile
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.model.update.AppRelease
import com.github.adriianh.core.domain.model.update.ReleaseAsset
import com.github.adriianh.core.domain.model.update.UpdateChannel
import com.github.adriianh.core.domain.model.update.UpdateState
import com.github.adriianh.core.domain.player.AudioOutputDevice
import com.github.adriianh.core.util.MeloVersion
import com.github.adriianh.melo.ui.i18n.UiText
import com.github.adriianh.melo.ui.settings.entries.addAccountEntries
import com.github.adriianh.melo.ui.settings.entries.addAppearanceEntries
import com.github.adriianh.melo.ui.settings.entries.addGeneralEntries
import com.github.adriianh.melo.ui.settings.entries.addIntegrationsEntries
import com.github.adriianh.melo.ui.settings.entries.addLibraryEntries
import com.github.adriianh.melo.ui.settings.entries.addNowPlayingEntries
import com.github.adriianh.melo.ui.settings.entries.addPlaybackEntries
import com.github.adriianh.melo.ui.settings.entries.addUpdateEntries
import com.github.adriianh.melo.util.PlatformType

@Composable
internal fun rememberSettingEntries(
    settings: Settings,
    isLoggedIn: Boolean,
    profiles: List<AccountProfile>,
    activePageId: String?,
    isLoadingProfiles: Boolean,
    isSwitchingProfile: Boolean,
    profilesError: UiText?,
    actions: SettingsActions,
    platformType: PlatformType,
    updateState: UpdateState,
    onCheckForUpdates: (UpdateChannel) -> Unit,
    onUpdateChannelSelected: (UpdateChannel) -> Unit,
    onStartUpdateDownload: (AppRelease, ReleaseAsset) -> Unit,
    onCancelUpdateDownload: () -> Unit,
    onInstallUpdate: (String) -> Unit,
    audioOutputs: List<AudioOutputDevice> = emptyList(),
    selectedAudioOutputId: String? = settings.preferredAudioOutputId,
    onRefreshAudioOutputs: () -> Unit = {},
    onSelectAudioOutput: (String?) -> Unit = {},
    currentVersion: String = MeloVersion.CURRENT,
    initialManualFolderExpanded: Boolean = false,
): List<SettingEntry> =
    buildList {
        addAppearanceEntries(
            settings = settings,
            actions = actions,
            platformType = platformType,
        )
        addNowPlayingEntries(
            settings = settings,
            actions = actions,
            platformType = platformType,
        )
        addPlaybackEntries(
            settings = settings,
            actions = actions,
            platformType = platformType,
            audioOutputs = audioOutputs,
            selectedAudioOutputId = selectedAudioOutputId,
            onRefreshAudioOutputs = onRefreshAudioOutputs,
            onSelectAudioOutput = onSelectAudioOutput,
        )
        addLibraryEntries(
            settings = settings,
            actions = actions,
            initialManualFolderExpanded = initialManualFolderExpanded,
        )
        addAccountEntries(
            settings = settings,
            isLoggedIn = isLoggedIn,
            profiles = profiles,
            activePageId = activePageId,
            isLoadingProfiles = isLoadingProfiles,
            isSwitchingProfile = isSwitchingProfile,
            profilesError = profilesError,
            actions = actions,
        )
        addIntegrationsEntries(
            settings = settings,
            actions = actions,
            platformType = platformType,
        )
        addGeneralEntries(
            settings = settings,
            actions = actions,
        )
        addUpdateEntries(
            autoCheckUpdates = settings.autoCheckUpdates,
            updateChannel = settings.updateChannel,
            updateState = updateState,
            currentVersion = currentVersion,
            onToggleAutoCheckUpdates = actions.onToggleAutoCheckUpdates,
            onUpdateChannelSelected = onUpdateChannelSelected,
            onCheckForUpdates = onCheckForUpdates,
            onStartDownload = onStartUpdateDownload,
            onCancelDownload = onCancelUpdateDownload,
            onInstallUpdate = onInstallUpdate,
        )
    }

@Composable
internal fun rememberUpdateSettingEntries(
    autoCheckUpdates: Boolean,
    updateChannel: UpdateChannel,
    updateState: UpdateState,
    onToggleAutoCheckUpdates: (Boolean) -> Unit,
    onUpdateChannelSelected: (UpdateChannel) -> Unit,
    onCheckForUpdates: (UpdateChannel) -> Unit,
    onStartDownload: (AppRelease, ReleaseAsset) -> Unit,
    onCancelDownload: () -> Unit,
    onInstallUpdate: (String) -> Unit,
    currentVersion: String = MeloVersion.CURRENT,
): List<SettingEntry> =
    buildList {
        addUpdateEntries(
            autoCheckUpdates = autoCheckUpdates,
            updateChannel = updateChannel,
            updateState = updateState,
            currentVersion = currentVersion,
            onToggleAutoCheckUpdates = onToggleAutoCheckUpdates,
            onUpdateChannelSelected = onUpdateChannelSelected,
            onCheckForUpdates = onCheckForUpdates,
            onStartDownload = onStartDownload,
            onCancelDownload = onCancelDownload,
            onInstallUpdate = onInstallUpdate,
        )
    }
