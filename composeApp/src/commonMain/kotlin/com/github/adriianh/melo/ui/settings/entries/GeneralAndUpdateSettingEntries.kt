@file:Suppress(
    "FunctionNaming",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.settings.entries

import androidx.compose.runtime.Composable
import com.github.adriianh.core.domain.model.AppLanguage
import com.github.adriianh.core.domain.model.RankingSort
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.model.StatsDefaultPeriod
import com.github.adriianh.core.domain.model.update.AppRelease
import com.github.adriianh.core.domain.model.update.ReleaseAsset
import com.github.adriianh.core.domain.model.update.UpdateChannel
import com.github.adriianh.core.domain.model.update.UpdateState
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.settings_app_language_desc
import com.github.adriianh.melo.resources.settings_app_language_title
import com.github.adriianh.melo.resources.settings_auto_check_desc
import com.github.adriianh.melo.resources.settings_auto_check_title
import com.github.adriianh.melo.resources.settings_installed_version_title
import com.github.adriianh.melo.resources.settings_kw_app_language
import com.github.adriianh.melo.resources.settings_kw_auto_check
import com.github.adriianh.melo.resources.settings_kw_installed_version
import com.github.adriianh.melo.resources.settings_kw_rankings_default_sort
import com.github.adriianh.melo.resources.settings_kw_rankings_open_detail
import com.github.adriianh.melo.resources.settings_kw_stats_default_period
import com.github.adriianh.melo.resources.settings_kw_update_channel
import com.github.adriianh.melo.resources.settings_kw_update_status
import com.github.adriianh.melo.resources.settings_rankings_default_sort_desc
import com.github.adriianh.melo.resources.settings_rankings_default_sort_title
import com.github.adriianh.melo.resources.settings_rankings_open_detail_desc
import com.github.adriianh.melo.resources.settings_rankings_open_detail_title
import com.github.adriianh.melo.resources.settings_section_channel
import com.github.adriianh.melo.resources.settings_section_language
import com.github.adriianh.melo.resources.settings_section_stats_rankings
import com.github.adriianh.melo.resources.settings_section_version
import com.github.adriianh.melo.resources.settings_stats_default_period_desc
import com.github.adriianh.melo.resources.settings_stats_default_period_title
import com.github.adriianh.melo.resources.settings_update_channel_nightly_desc
import com.github.adriianh.melo.resources.settings_update_channel_stable_desc
import com.github.adriianh.melo.resources.settings_update_channel_title
import com.github.adriianh.melo.resources.settings_update_status_desc
import com.github.adriianh.melo.resources.settings_update_status_title
import com.github.adriianh.melo.ui.components.controls.SegmentedControl
import com.github.adriianh.melo.ui.i18n.uiLabel
import com.github.adriianh.melo.ui.settings.SettingChoiceRow
import com.github.adriianh.melo.ui.settings.SettingEntry
import com.github.adriianh.melo.ui.settings.SettingInlineChoiceRow
import com.github.adriianh.melo.ui.settings.SettingOptionGrid
import com.github.adriianh.melo.ui.settings.SettingSearchDisplay
import com.github.adriianh.melo.ui.settings.SettingSectionContext
import com.github.adriianh.melo.ui.settings.SettingTextRes
import com.github.adriianh.melo.ui.settings.SettingsActions
import com.github.adriianh.melo.ui.settings.SettingsCategory
import com.github.adriianh.melo.ui.settings.UpdateStatusContent
import com.github.adriianh.melo.ui.settings.UpdateVersionHeaderRow
import com.github.adriianh.melo.ui.settings.addEntry
import com.github.adriianh.melo.ui.settings.addToggleEntry
import com.github.adriianh.melo.ui.settings.keywordsResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun MutableList<SettingEntry>.addGeneralEntries(
    settings: Settings,
    actions: SettingsActions,
) {
    val categoryTitle = stringResource(SettingsCategory.GENERAL.titleRes)
    val context =
        SettingSectionContext(
            category = SettingsCategory.GENERAL,
            categoryTitle = categoryTitle,
            section = stringResource(Res.string.settings_section_language),
        )
    addEntry(
        context = context,
        id = "general_app_language",
        text =
            SettingTextRes(
                title = Res.string.settings_app_language_title,
                description = Res.string.settings_app_language_desc,
                keywords = Res.string.settings_kw_app_language,
            ),
    ) { title, desc ->
        SettingInlineChoiceRow(title = title, subtitle = desc) { isInline ->
            val languageLabels = AppLanguage.entries.associateWith { it.uiLabel() }
            SegmentedControl(
                options = AppLanguage.entries,
                selected = settings.appLanguage,
                onSelect = actions.onAppLanguageSelected,
                label = { languageLabels.getValue(it) },
                fillMaxWidth = !isInline,
            )
        }
    }
    addStatsAndRankingsGeneralEntries(
        settings = settings,
        actions = actions,
        context =
            SettingSectionContext(
                category = SettingsCategory.GENERAL,
                categoryTitle = categoryTitle,
                section = stringResource(Res.string.settings_section_stats_rankings),
            ),
    )
}

@Composable
private fun MutableList<SettingEntry>.addStatsAndRankingsGeneralEntries(
    settings: Settings,
    actions: SettingsActions,
    context: SettingSectionContext,
) {
    addEntry(
        context = context,
        id = "general_stats_default_period",
        text =
            SettingTextRes(
                title = Res.string.settings_stats_default_period_title,
                description = Res.string.settings_stats_default_period_desc,
                keywords = Res.string.settings_kw_stats_default_period,
            ),
    ) { title, desc ->
        SettingChoiceRow(title = title, subtitle = desc) {
            val periodLabels = StatsDefaultPeriod.entries.associateWith { it.uiLabel() }
            SettingOptionGrid(
                options = StatsDefaultPeriod.entries,
                isSelected = { it == settings.statsDefaultPeriod },
                onSelect = actions.onStatsDefaultPeriodSelected,
                title = { periodLabels.getValue(it) },
            )
        }
    }
    addEntry(
        context = context,
        id = "general_rankings_default_sort",
        text =
            SettingTextRes(
                title = Res.string.settings_rankings_default_sort_title,
                description = Res.string.settings_rankings_default_sort_desc,
                keywords = Res.string.settings_kw_rankings_default_sort,
            ),
    ) { title, desc ->
        SettingInlineChoiceRow(title = title, subtitle = desc) { isInline ->
            val sortLabels = RankingSort.entries.associateWith { it.uiLabel() }
            SegmentedControl(
                options = RankingSort.entries,
                selected = settings.rankingsDefaultSort,
                onSelect = actions.onRankingsDefaultSortSelected,
                label = { sortLabels.getValue(it) },
                fillMaxWidth = !isInline,
            )
        }
    }
    addToggleEntry(
        context = context,
        id = "general_rankings_open_detail_by_default",
        text =
            SettingTextRes(
                title = Res.string.settings_rankings_open_detail_title,
                description = Res.string.settings_rankings_open_detail_desc,
                keywords = Res.string.settings_kw_rankings_open_detail,
            ),
        checked = settings.rankingsOpenDetailByDefault,
        onCheckedChange = actions.onRankingsOpenDetailByDefaultToggle,
    )
}

@Composable
internal fun MutableList<SettingEntry>.addUpdateEntries(
    autoCheckUpdates: Boolean,
    updateChannel: UpdateChannel,
    updateState: UpdateState,
    currentVersion: String,
    onToggleAutoCheckUpdates: (Boolean) -> Unit,
    onUpdateChannelSelected: (UpdateChannel) -> Unit,
    onCheckForUpdates: (UpdateChannel) -> Unit,
    onStartDownload: (AppRelease, ReleaseAsset) -> Unit,
    onCancelDownload: () -> Unit,
    onInstallUpdate: (String) -> Unit,
) {
    val categoryTitle = stringResource(SettingsCategory.UPDATES.titleRes)
    addUpdateVersionEntries(
        categoryTitle = categoryTitle,
        autoCheckUpdates = autoCheckUpdates,
        updateChannel = updateChannel,
        updateState = updateState,
        currentVersion = currentVersion,
        onToggleAutoCheckUpdates = onToggleAutoCheckUpdates,
        onCheckForUpdates = onCheckForUpdates,
    )
    addUpdateChannelEntry(
        categoryTitle = categoryTitle,
        updateChannel = updateChannel,
        onUpdateChannelSelected = onUpdateChannelSelected,
    )
    addEntry(
        context =
            SettingSectionContext(
                category = SettingsCategory.UPDATES,
                categoryTitle = categoryTitle,
                section = null,
            ),
        id = "updates_status_banner",
        text =
            SettingTextRes(
                title = Res.string.settings_update_status_title,
                description = Res.string.settings_update_status_desc,
                keywords = Res.string.settings_kw_update_status,
            ),
        visible = updateState !is UpdateState.Idle,
        searchDisplay = SettingSearchDisplay.LINK,
    ) { _, _ ->
        UpdateStatusContent(
            state = updateState,
            currentVersion = currentVersion,
            updateChannel = updateChannel,
            onCheckForUpdates = onCheckForUpdates,
            onStartDownload = onStartDownload,
            onCancelDownload = onCancelDownload,
            onInstallUpdate = onInstallUpdate,
        )
    }
}

@Composable
private fun MutableList<SettingEntry>.addUpdateVersionEntries(
    categoryTitle: String,
    autoCheckUpdates: Boolean,
    updateChannel: UpdateChannel,
    updateState: UpdateState,
    currentVersion: String,
    onToggleAutoCheckUpdates: (Boolean) -> Unit,
    onCheckForUpdates: (UpdateChannel) -> Unit,
) {
    val versionSection = stringResource(Res.string.settings_section_version)
    val versionContext =
        SettingSectionContext(
            category = SettingsCategory.UPDATES,
            categoryTitle = categoryTitle,
            section = versionSection,
        )
    add(
        SettingEntry(
            id = "updates_installed_version",
            category = SettingsCategory.UPDATES,
            section = versionSection,
            title = stringResource(Res.string.settings_installed_version_title),
            description = "v$currentVersion",
            keywords = keywordsResource(Res.string.settings_kw_installed_version),
            categoryTitle = categoryTitle,
        ) {
            UpdateVersionHeaderRow(
                currentVersion = currentVersion,
                canCheck = updateState !is UpdateState.Checking && updateState !is UpdateState.Downloading,
                onCheckForUpdates = { onCheckForUpdates(updateChannel) },
            )
        },
    )
    addToggleEntry(
        context = versionContext,
        id = "updates_auto_check",
        text =
            SettingTextRes(
                title = Res.string.settings_auto_check_title,
                description = Res.string.settings_auto_check_desc,
                keywords = Res.string.settings_kw_auto_check,
            ),
        checked = autoCheckUpdates,
        onCheckedChange = onToggleAutoCheckUpdates,
    )
}

@Composable
private fun MutableList<SettingEntry>.addUpdateChannelEntry(
    categoryTitle: String,
    updateChannel: UpdateChannel,
    onUpdateChannelSelected: (UpdateChannel) -> Unit,
) {
    val channelContext =
        SettingSectionContext(
            category = SettingsCategory.UPDATES,
            categoryTitle = categoryTitle,
            section = stringResource(Res.string.settings_section_channel),
        )
    addEntry(
        context = channelContext,
        id = "updates_channel",
        text =
            SettingTextRes(
                title = Res.string.settings_update_channel_title,
                description =
                    if (updateChannel == UpdateChannel.NIGHTLY) {
                        Res.string.settings_update_channel_nightly_desc
                    } else {
                        Res.string.settings_update_channel_stable_desc
                    },
                keywords = Res.string.settings_kw_update_channel,
            ),
    ) { title, desc ->
        SettingInlineChoiceRow(title = title, subtitle = desc) { isInline ->
            val updateChannelLabels = UpdateChannel.entries.associateWith { it.uiLabel() }
            SegmentedControl(
                options = UpdateChannel.entries,
                selected = updateChannel,
                onSelect = { channel ->
                    if (channel != updateChannel) {
                        onUpdateChannelSelected(channel)
                    }
                },
                label = { updateChannelLabels.getValue(it) },
                fillMaxWidth = !isInline,
            )
        }
    }
}
