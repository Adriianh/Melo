@file:Suppress(
    "FunctionNaming",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.settings.entries

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.github.adriianh.core.domain.model.AccountProfile
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.settings_account_channels_desc
import com.github.adriianh.melo.resources.settings_account_channels_title
import com.github.adriianh.melo.resources.settings_account_connected_desc
import com.github.adriianh.melo.resources.settings_account_connected_title
import com.github.adriianh.melo.resources.settings_account_disconnected_desc
import com.github.adriianh.melo.resources.settings_account_disconnected_title
import com.github.adriianh.melo.resources.settings_auto_sync_local_likes_desc
import com.github.adriianh.melo.resources.settings_auto_sync_local_likes_disabled
import com.github.adriianh.melo.resources.settings_auto_sync_local_likes_title
import com.github.adriianh.melo.resources.settings_kw_account_channels
import com.github.adriianh.melo.resources.settings_kw_account_session
import com.github.adriianh.melo.resources.settings_kw_auto_sync_local_likes
import com.github.adriianh.melo.resources.settings_kw_sync_history
import com.github.adriianh.melo.resources.settings_kw_sync_likes
import com.github.adriianh.melo.resources.settings_login_action
import com.github.adriianh.melo.resources.settings_logout_action
import com.github.adriianh.melo.resources.settings_logout_confirm_message
import com.github.adriianh.melo.resources.settings_logout_confirm_title
import com.github.adriianh.melo.resources.settings_section_account
import com.github.adriianh.melo.resources.settings_sync_history_desc
import com.github.adriianh.melo.resources.settings_sync_history_disabled
import com.github.adriianh.melo.resources.settings_sync_history_title
import com.github.adriianh.melo.resources.settings_sync_likes_desc
import com.github.adriianh.melo.resources.settings_sync_likes_title
import com.github.adriianh.melo.ui.i18n.UiText
import com.github.adriianh.melo.ui.settings.AccountProfilesList
import com.github.adriianh.melo.ui.settings.SettingActionButton
import com.github.adriianh.melo.ui.settings.SettingActionEmphasis
import com.github.adriianh.melo.ui.settings.SettingActionRow
import com.github.adriianh.melo.ui.settings.SettingEntry
import com.github.adriianh.melo.ui.settings.SettingSearchDisplay
import com.github.adriianh.melo.ui.settings.SettingSectionContext
import com.github.adriianh.melo.ui.settings.SettingTextRes
import com.github.adriianh.melo.ui.settings.SettingToggleRow
import com.github.adriianh.melo.ui.settings.SettingsActions
import com.github.adriianh.melo.ui.settings.SettingsCategory
import com.github.adriianh.melo.ui.settings.SettingsConfirmDialog
import com.github.adriianh.melo.ui.settings.addEntry
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun MutableList<SettingEntry>.addAccountEntries(
    settings: Settings,
    isLoggedIn: Boolean,
    profiles: List<AccountProfile>,
    activePageId: String?,
    isLoadingProfiles: Boolean,
    isSwitchingProfile: Boolean,
    profilesError: UiText?,
    actions: SettingsActions,
) {
    val context =
        SettingSectionContext(
            category = SettingsCategory.ACCOUNT,
            categoryTitle = stringResource(SettingsCategory.ACCOUNT.titleRes),
            section = stringResource(Res.string.settings_section_account),
        )
    addAccountSessionEntry(
        context = context,
        isLoggedIn = isLoggedIn,
        actions = actions,
    )
    addEntry(
        context = context,
        id = "account_profiles",
        text =
            SettingTextRes(
                title = Res.string.settings_account_channels_title,
                description = Res.string.settings_account_channels_desc,
                keywords = Res.string.settings_kw_account_channels,
            ),
        visible = isLoggedIn,
        searchDisplay = SettingSearchDisplay.LINK,
    ) { _, _ ->
        AccountProfilesList(
            profiles = profiles,
            activePageId = activePageId,
            isLoading = isLoadingProfiles,
            isSwitching = isSwitchingProfile,
            error = profilesError,
            onSelect = actions.onSelectAccountProfile,
            onRefresh = actions.onRefreshAccountProfiles,
        )
    }
    addAccountSyncEntries(
        context = context,
        settings = settings,
        isLoggedIn = isLoggedIn,
        actions = actions,
    )
}

@Composable
private fun MutableList<SettingEntry>.addAccountSyncEntries(
    context: SettingSectionContext,
    settings: Settings,
    isLoggedIn: Boolean,
    actions: SettingsActions,
) {
    addEntry(
        context = context,
        id = "account_sync_history",
        text =
            SettingTextRes(
                title = Res.string.settings_sync_history_title,
                description = Res.string.settings_sync_history_desc,
                keywords = Res.string.settings_kw_sync_history,
            ),
    ) { title, desc ->
        SettingToggleRow(
            title = title,
            subtitle = desc,
            checked = settings.syncHistoryToYouTube,
            onCheckedChange = actions.onSyncHistoryToYouTubeChanged,
            enabled = isLoggedIn,
            disabledNote = stringResource(Res.string.settings_sync_history_disabled),
        )
    }
    addEntry(
        context = context,
        id = "account_sync_likes",
        text =
            SettingTextRes(
                title = Res.string.settings_sync_likes_title,
                description = Res.string.settings_sync_likes_desc,
                keywords = Res.string.settings_kw_sync_likes,
            ),
    ) { title, desc ->
        SettingToggleRow(
            title = title,
            subtitle = desc,
            checked = settings.syncLikesToYouTube,
            onCheckedChange = actions.onSyncLikesToYouTubeChanged,
            enabled = isLoggedIn,
            disabledNote = stringResource(Res.string.settings_sync_history_disabled),
        )
    }
    addEntry(
        context = context,
        id = "account_auto_sync_local_likes",
        text =
            SettingTextRes(
                title = Res.string.settings_auto_sync_local_likes_title,
                description = Res.string.settings_auto_sync_local_likes_desc,
                keywords = Res.string.settings_kw_auto_sync_local_likes,
            ),
    ) { title, desc ->
        SettingToggleRow(
            title = title,
            subtitle = desc,
            checked = settings.autoSyncLocalLikesToYouTube,
            onCheckedChange = actions.onAutoSyncLocalLikesToYouTubeChanged,
            enabled = isLoggedIn && settings.syncLikesToYouTube,
            disabledNote = stringResource(Res.string.settings_auto_sync_local_likes_disabled),
        )
    }
}

@Composable
private fun MutableList<SettingEntry>.addAccountSessionEntry(
    context: SettingSectionContext,
    isLoggedIn: Boolean,
    actions: SettingsActions,
) {
    addEntry(
        context = context,
        id = "account_session",
        text =
            SettingTextRes(
                title =
                    if (isLoggedIn) {
                        Res.string.settings_account_connected_title
                    } else {
                        Res.string.settings_account_disconnected_title
                    },
                description =
                    if (isLoggedIn) {
                        Res.string.settings_account_connected_desc
                    } else {
                        Res.string.settings_account_disconnected_desc
                    },
                keywords = Res.string.settings_kw_account_session,
            ),
    ) { _, _ ->
        AccountSessionEntryRow(
            isLoggedIn = isLoggedIn,
            onLogout = actions.onLogout,
            onOpenLogin = actions.onOpenLogin,
        )
    }
}

@Composable
private fun AccountSessionEntryRow(
    isLoggedIn: Boolean,
    onLogout: () -> Unit,
    onOpenLogin: () -> Unit,
) {
    var showLogoutConfirm by rememberSaveable { mutableStateOf(false) }

    if (showLogoutConfirm) {
        SettingsConfirmDialog(
            title = stringResource(Res.string.settings_logout_confirm_title),
            message = stringResource(Res.string.settings_logout_confirm_message),
            confirmText = stringResource(Res.string.settings_logout_action),
            icon = Icons.AutoMirrored.Filled.Logout,
            onConfirm = {
                showLogoutConfirm = false
                onLogout()
            },
            onDismiss = { showLogoutConfirm = false },
        )
    }

    SettingActionRow(
        title =
            stringResource(
                if (isLoggedIn) {
                    Res.string.settings_account_connected_title
                } else {
                    Res.string.settings_account_disconnected_title
                },
            ),
        subtitle =
            stringResource(
                if (isLoggedIn) {
                    Res.string.settings_account_connected_desc
                } else {
                    Res.string.settings_account_disconnected_desc
                },
            ),
    ) {
        if (isLoggedIn) {
            SettingActionButton(
                text = stringResource(Res.string.settings_logout_action),
                onClick = { showLogoutConfirm = true },
                emphasis = SettingActionEmphasis.DESTRUCTIVE,
                icon = Icons.AutoMirrored.Filled.Logout,
                modifier = Modifier.actionWidth(),
            )
        } else {
            SettingActionButton(
                text = stringResource(Res.string.settings_login_action),
                onClick = onOpenLogin,
                emphasis = SettingActionEmphasis.PRIMARY,
                icon = Icons.AutoMirrored.Filled.Login,
                modifier = Modifier.actionWidth(),
            )
        }
    }
}
