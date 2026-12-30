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
import com.github.adriianh.core.domain.shortcuts.ActionRegistry
import com.github.adriianh.core.domain.shortcuts.KeymapResolver
import com.github.adriianh.core.util.MeloVersion
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.gestures_screen_subtitle
import com.github.adriianh.melo.resources.gestures_screen_title
import com.github.adriianh.melo.resources.settings_cat_gestures
import com.github.adriianh.melo.resources.settings_cat_shortcuts
import com.github.adriianh.melo.resources.shortcuts_screen_subtitle
import com.github.adriianh.melo.resources.shortcuts_screen_title
import com.github.adriianh.melo.shortcuts.ActionStrings
import com.github.adriianh.melo.shortcuts.KeyLabelFormatter
import com.github.adriianh.melo.shortcuts.rememberKeyLabels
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
import com.github.adriianh.melo.util.isMacOsPlatform
import com.github.adriianh.melo.util.rememberHasPhysicalKeyboard
import com.github.adriianh.melo.util.rememberMeloWindowSizeClass
import org.jetbrains.compose.resources.stringResource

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
        addShortcutAndGestureEntries(platformType = platformType, settings = settings)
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
private fun MutableList<SettingEntry>.addShortcutAndGestureEntries(
    platformType: PlatformType,
    settings: Settings,
) {
    val sizeClass = rememberMeloWindowSizeClass()
    val hasPhysicalKeyboard = rememberHasPhysicalKeyboard()
    val shortcutsVisible = platformType != PlatformType.IOS && (!sizeClass.isCompact || hasPhysicalKeyboard)
    val gesturesVisible = platformType != PlatformType.DESKTOP || sizeClass.isCompact
    val shortcutsCatTitle = stringResource(Res.string.settings_cat_shortcuts)
    val gesturesCatTitle = stringResource(Res.string.settings_cat_gestures)

    add(
        SettingEntry(
            id = "shortcuts_custom_keybinds",
            category = SettingsCategory.SHORTCUTS,
            section = shortcutsCatTitle,
            categoryTitle = shortcutsCatTitle,
            title = stringResource(Res.string.shortcuts_screen_title),
            description = stringResource(Res.string.shortcuts_screen_subtitle),
            keywords = listOf("shortcuts", "keybinds", "keyboard", "atajos", "teclado", "hotkeys", "ctrl", "cmd"),
            searchDisplay = SettingSearchDisplay.LINK,
            visible = shortcutsVisible,
            content = {},
        ),
    )

    if (shortcutsVisible) {
        addShortcutActionSearchEntries(
            platformType = platformType,
            settings = settings,
            shortcutsCatTitle = shortcutsCatTitle,
        )
    }

    add(
        SettingEntry(
            id = "mobile_touch_gestures",
            category = SettingsCategory.GESTURES,
            section = gesturesCatTitle,
            categoryTitle = gesturesCatTitle,
            title = stringResource(Res.string.gestures_screen_title),
            description = stringResource(Res.string.gestures_screen_subtitle),
            keywords = listOf("gestures", "swipe", "touch", "double tap", "gestos", "deslizar", "tactil"),
            searchDisplay = SettingSearchDisplay.LINK,
            visible = gesturesVisible,
            content = {},
        ),
    )
}

@Composable
private fun MutableList<SettingEntry>.addShortcutActionSearchEntries(
    platformType: PlatformType,
    settings: Settings,
    shortcutsCatTitle: String,
) {
    val isMacOs = isMacOsPlatform()
    val keyLabels = rememberKeyLabels()
    val resolvedKeymap = KeymapResolver.resolveAll(settings.keybinds)

    ActionRegistry.actions
        .filter { !it.gestureOnly && (platformType == PlatformType.DESKTOP || !it.desktopOnly) }
        .forEach { action ->
            val res = ActionStrings.resourcesFor(action.id)
            val title = stringResource(res.title)
            val desc = stringResource(res.description)
            val catLabel = stringResource(ActionStrings.categoryTitle(action.category))
            val bindings = resolvedKeymap[action.id].orEmpty()
            val formattedKeys =
                bindings.joinToString(" · ") { binding ->
                    KeyLabelFormatter.compactShortcutLabel(binding, isMacOs = isMacOs, labels = keyLabels)
                }
            val keyKeywords =
                bindings.flatMap { binding ->
                    KeyLabelFormatter.searchableText(binding, isMacOs = isMacOs, labels = keyLabels).split(' ')
                }
            val fullDescription = if (formattedKeys.isNotBlank()) "$desc · $formattedKeys" else desc

            add(
                SettingEntry(
                    id = "shortcut:${action.id}",
                    category = SettingsCategory.SHORTCUTS,
                    section = catLabel,
                    categoryTitle = shortcutsCatTitle,
                    title = title,
                    description = fullDescription,
                    keywords = listOf(action.id, catLabel, "atajo", "shortcut", "teclado") + keyKeywords,
                    searchDisplay = SettingSearchDisplay.LINK,
                    visible = true,
                    content = {},
                ),
            )
        }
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
