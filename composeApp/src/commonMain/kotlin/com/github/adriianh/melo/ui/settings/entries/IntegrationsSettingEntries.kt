@file:Suppress(
    "FunctionNaming",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.settings.entries

import androidx.compose.runtime.Composable
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.settings_discord_account_title
import com.github.adriianh.melo.resources.settings_discord_linked_desc
import com.github.adriianh.melo.resources.settings_discord_rpc_android_desc
import com.github.adriianh.melo.resources.settings_discord_rpc_desktop_desc
import com.github.adriianh.melo.resources.settings_discord_rpc_disabled
import com.github.adriianh.melo.resources.settings_discord_rpc_title
import com.github.adriianh.melo.resources.settings_discord_unlinked_desc
import com.github.adriianh.melo.resources.settings_kw_discord_account
import com.github.adriianh.melo.resources.settings_kw_discord_rpc
import com.github.adriianh.melo.resources.settings_section_discord
import com.github.adriianh.melo.ui.settings.DiscordRpcAccountEntry
import com.github.adriianh.melo.ui.settings.SettingEntry
import com.github.adriianh.melo.ui.settings.SettingSectionContext
import com.github.adriianh.melo.ui.settings.SettingTextRes
import com.github.adriianh.melo.ui.settings.SettingToggleRow
import com.github.adriianh.melo.ui.settings.SettingsActions
import com.github.adriianh.melo.ui.settings.SettingsCategory
import com.github.adriianh.melo.ui.settings.addEntry
import com.github.adriianh.melo.util.PlatformType
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun MutableList<SettingEntry>.addIntegrationsEntries(
    settings: Settings,
    actions: SettingsActions,
    platformType: PlatformType,
) {
    val context =
        SettingSectionContext(
            category = SettingsCategory.INTEGRATIONS,
            categoryTitle = stringResource(SettingsCategory.INTEGRATIONS.titleRes),
            section = stringResource(Res.string.settings_section_discord),
        )
    val isVisible = platformType != PlatformType.IOS
    val isLinked = !settings.discordRpcToken.isNullOrBlank()

    addEntry(
        context = context,
        id = "integrations_discord_account",
        text =
            SettingTextRes(
                title = Res.string.settings_discord_account_title,
                description =
                    if (isLinked) {
                        Res.string.settings_discord_linked_desc
                    } else {
                        Res.string.settings_discord_unlinked_desc
                    },
                keywords = Res.string.settings_kw_discord_account,
            ),
        visible = isVisible && platformType == PlatformType.ANDROID,
    ) { _, _ ->
        DiscordRpcAccountEntry(
            token = settings.discordRpcToken,
            onTokenChanged = actions.onDiscordTokenChanged,
        )
    }
    addEntry(
        context = context,
        id = "integrations_discord_rpc",
        text =
            SettingTextRes(
                title = Res.string.settings_discord_rpc_title,
                description =
                    if (platformType == PlatformType.ANDROID) {
                        Res.string.settings_discord_rpc_android_desc
                    } else {
                        Res.string.settings_discord_rpc_desktop_desc
                    },
                keywords = Res.string.settings_kw_discord_rpc,
            ),
        visible = isVisible,
    ) { title, desc ->
        SettingToggleRow(
            title = title,
            subtitle = desc,
            checked = settings.discordRpcEnabled,
            onCheckedChange = actions.onDiscordRpcToggle,
            enabled = platformType != PlatformType.ANDROID || isLinked,
            disabledNote = stringResource(Res.string.settings_discord_rpc_disabled),
        )
    }
}
