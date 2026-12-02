@file:Suppress(
    "FunctionNaming",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.settings.entries

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.CacheSizeLimit
import com.github.adriianh.core.domain.model.DownloadFormat
import com.github.adriianh.core.domain.model.DownloadQuality
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.common_action_cancel
import com.github.adriianh.melo.resources.settings_cache_size_desc
import com.github.adriianh.melo.resources.settings_cache_size_title
import com.github.adriianh.melo.resources.settings_clear_cache_action
import com.github.adriianh.melo.resources.settings_clear_cache_desc
import com.github.adriianh.melo.resources.settings_clear_cache_title
import com.github.adriianh.melo.resources.settings_clear_history_action
import com.github.adriianh.melo.resources.settings_clear_history_confirm_action
import com.github.adriianh.melo.resources.settings_clear_history_confirm_body
import com.github.adriianh.melo.resources.settings_clear_history_confirm_title
import com.github.adriianh.melo.resources.settings_clear_history_desc
import com.github.adriianh.melo.resources.settings_clear_history_title
import com.github.adriianh.melo.resources.settings_download_format_desc
import com.github.adriianh.melo.resources.settings_download_format_title
import com.github.adriianh.melo.resources.settings_download_quality_desc
import com.github.adriianh.melo.resources.settings_download_quality_title
import com.github.adriianh.melo.resources.settings_kw_cache_size
import com.github.adriianh.melo.resources.settings_kw_clear_cache
import com.github.adriianh.melo.resources.settings_kw_clear_history
import com.github.adriianh.melo.resources.settings_kw_download_format
import com.github.adriianh.melo.resources.settings_kw_download_quality
import com.github.adriianh.melo.resources.settings_kw_local_folders
import com.github.adriianh.melo.resources.settings_kw_offline_mode
import com.github.adriianh.melo.resources.settings_kw_pause_history
import com.github.adriianh.melo.resources.settings_local_folders_desc
import com.github.adriianh.melo.resources.settings_local_folders_title
import com.github.adriianh.melo.resources.settings_offline_mode_desc
import com.github.adriianh.melo.resources.settings_offline_mode_title
import com.github.adriianh.melo.resources.settings_pause_history_desc
import com.github.adriianh.melo.resources.settings_pause_history_title
import com.github.adriianh.melo.resources.settings_section_downloads
import com.github.adriianh.melo.resources.settings_section_listening_history
import com.github.adriianh.melo.ui.components.LocalFolderPathsEditor
import com.github.adriianh.melo.ui.i18n.uiHint
import com.github.adriianh.melo.ui.i18n.uiTitle
import com.github.adriianh.melo.ui.settings.SettingActionButton
import com.github.adriianh.melo.ui.settings.SettingActionEmphasis
import com.github.adriianh.melo.ui.settings.SettingActionRow
import com.github.adriianh.melo.ui.settings.SettingChoiceRow
import com.github.adriianh.melo.ui.settings.SettingEntry
import com.github.adriianh.melo.ui.settings.SettingOptionGrid
import com.github.adriianh.melo.ui.settings.SettingSearchDisplay
import com.github.adriianh.melo.ui.settings.SettingSectionContext
import com.github.adriianh.melo.ui.settings.SettingTextRes
import com.github.adriianh.melo.ui.settings.SettingToggleRow
import com.github.adriianh.melo.ui.settings.SettingsActions
import com.github.adriianh.melo.ui.settings.SettingsCategory
import com.github.adriianh.melo.ui.settings.addEntry
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun MutableList<SettingEntry>.addLibraryEntries(
    settings: Settings,
    actions: SettingsActions,
    initialManualFolderExpanded: Boolean,
) {
    val categoryTitle = stringResource(SettingsCategory.LIBRARY.titleRes)
    val downloadsContext =
        SettingSectionContext(
            category = SettingsCategory.LIBRARY,
            categoryTitle = categoryTitle,
            section = stringResource(Res.string.settings_section_downloads),
        )
    addOfflineAndCacheEntries(settings = settings, actions = actions, context = downloadsContext)
    addDownloadEntries(settings = settings, actions = actions, context = downloadsContext)
    addClearCacheEntry(actions = actions, context = downloadsContext)
    addListeningHistoryEntries(
        settings = settings,
        actions = actions,
        categoryTitle = categoryTitle,
    )
    addLocalFoldersEntry(
        settings = settings,
        actions = actions,
        categoryTitle = categoryTitle,
        initialManualFolderExpanded = initialManualFolderExpanded,
    )
}

@Composable
private fun MutableList<SettingEntry>.addOfflineAndCacheEntries(
    settings: Settings,
    actions: SettingsActions,
    context: SettingSectionContext,
) {
    addEntry(
        context = context,
        id = "library_offline_mode",
        text =
            SettingTextRes(
                title = Res.string.settings_offline_mode_title,
                description = Res.string.settings_offline_mode_desc,
                keywords = Res.string.settings_kw_offline_mode,
            ),
    ) { title, desc ->
        SettingToggleRow(
            title = title,
            subtitle = desc,
            checked = settings.offlineMode,
            onCheckedChange = actions.onOfflineModeToggle,
        )
    }
    addEntry(
        context = context,
        id = "library_cache_size",
        text =
            SettingTextRes(
                title = Res.string.settings_cache_size_title,
                description = Res.string.settings_cache_size_desc,
                keywords = Res.string.settings_kw_cache_size,
            ),
    ) { title, desc ->
        SettingChoiceRow(title = title, subtitle = desc) {
            val cacheSizeTitles = CacheSizeLimit.entries.associateWith { it.uiTitle() }
            val cacheSizeHints = CacheSizeLimit.entries.associateWith { it.uiHint() }
            SettingOptionGrid(
                options = CacheSizeLimit.entries,
                isSelected = { it.sizeMb == settings.maxOfflineSizeMb },
                onSelect = actions.onCacheSizeLimitSelected,
                title = { cacheSizeTitles.getValue(it) },
                hint = { cacheSizeHints.getValue(it) },
            )
        }
    }
}

@Composable
private fun MutableList<SettingEntry>.addClearCacheEntry(
    actions: SettingsActions,
    context: SettingSectionContext,
) {
    addEntry(
        context = context,
        id = "library_clear_cache",
        text =
            SettingTextRes(
                title = Res.string.settings_clear_cache_title,
                description = Res.string.settings_clear_cache_desc,
                keywords = Res.string.settings_kw_clear_cache,
            ),
    ) { title, desc ->
        SettingActionRow(title = title, subtitle = desc) {
            SettingActionButton(
                text = stringResource(Res.string.settings_clear_cache_action),
                onClick = actions.onClearCache,
                emphasis = SettingActionEmphasis.DESTRUCTIVE,
                icon = Icons.Default.DeleteSweep,
                modifier = Modifier.actionWidth(),
            )
        }
    }
}

@Composable
private fun MutableList<SettingEntry>.addDownloadEntries(
    settings: Settings,
    actions: SettingsActions,
    context: SettingSectionContext,
) {
    addEntry(
        context = context,
        id = "library_download_format",
        text =
            SettingTextRes(
                title = Res.string.settings_download_format_title,
                description = Res.string.settings_download_format_desc,
                keywords = Res.string.settings_kw_download_format,
            ),
    ) { title, desc ->
        SettingChoiceRow(title = title, subtitle = desc) {
            SettingOptionGrid(
                options = DownloadFormat.entries,
                isSelected = { it == settings.downloadFormat },
                onSelect = actions.onDownloadFormatSelected,
                title = { it.name },
                hint = { ".${it.displayName}" },
            )
        }
    }
    addEntry(
        context = context,
        id = "library_download_quality",
        text =
            SettingTextRes(
                title = Res.string.settings_download_quality_title,
                description = Res.string.settings_download_quality_desc,
                keywords = Res.string.settings_kw_download_quality,
            ),
    ) { title, desc ->
        SettingChoiceRow(title = title, subtitle = desc) {
            SettingOptionGrid(
                options = DownloadQuality.entries,
                isSelected = { it == settings.downloadQuality },
                onSelect = actions.onDownloadQualitySelected,
                title = { it.name },
                hint = { it.displayName },
            )
        }
    }
}

@Composable
private fun MutableList<SettingEntry>.addLocalFoldersEntry(
    settings: Settings,
    actions: SettingsActions,
    categoryTitle: String,
    initialManualFolderExpanded: Boolean,
) {
    val localFoldersTitle = stringResource(Res.string.settings_local_folders_title)
    val context =
        SettingSectionContext(
            category = SettingsCategory.LIBRARY,
            categoryTitle = categoryTitle,
            section = localFoldersTitle,
        )
    addEntry(
        context = context,
        id = "library_local_folders",
        text =
            SettingTextRes(
                title = Res.string.settings_local_folders_title,
                description = Res.string.settings_local_folders_desc,
                keywords = Res.string.settings_kw_local_folders,
            ),
        searchDisplay = SettingSearchDisplay.LINK,
    ) { _, desc ->
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = desc,
                style = MeloType.labelSmall,
                color = MeloColors.textSecondary,
            )

            LocalFolderPathsEditor(
                configuredPaths = settings.localLibraryPaths,
                onAddPath = actions.onAddLocalPath,
                onRemovePath = actions.onRemoveLocalPath,
                initialManualExpanded = initialManualFolderExpanded,
            )
        }
    }
}

@Composable
private fun MutableList<SettingEntry>.addListeningHistoryEntries(
    settings: Settings,
    actions: SettingsActions,
    categoryTitle: String,
) {
    val historyContext =
        SettingSectionContext(
            category = SettingsCategory.LIBRARY,
            categoryTitle = categoryTitle,
            section = stringResource(Res.string.settings_section_listening_history),
        )
    addEntry(
        context = historyContext,
        id = "library_pause_history",
        text =
            SettingTextRes(
                title = Res.string.settings_pause_history_title,
                description = Res.string.settings_pause_history_desc,
                keywords = Res.string.settings_kw_pause_history,
            ),
    ) { title, desc ->
        SettingToggleRow(
            title = title,
            subtitle = desc,
            checked = settings.listeningHistoryPaused,
            onCheckedChange = actions.onListeningHistoryPausedToggle,
        )
    }
    addEntry(
        context = historyContext,
        id = "library_clear_history",
        text =
            SettingTextRes(
                title = Res.string.settings_clear_history_title,
                description = Res.string.settings_clear_history_desc,
                keywords = Res.string.settings_kw_clear_history,
            ),
    ) { title, desc ->
        var showConfirmDialog by remember { mutableStateOf(false) }
        SettingActionRow(title = title, subtitle = desc) {
            SettingActionButton(
                text = stringResource(Res.string.settings_clear_history_action),
                onClick = { showConfirmDialog = true },
                emphasis = SettingActionEmphasis.DESTRUCTIVE,
                icon = Icons.Default.DeleteSweep,
                modifier = Modifier.actionWidth(),
            )
        }
        if (showConfirmDialog) {
            ClearListeningHistoryConfirmDialog(
                onConfirm = {
                    showConfirmDialog = false
                    actions.onClearListeningHistory()
                },
                onDismiss = { showConfirmDialog = false },
            )
        }
    }
}

@Composable
private fun ClearListeningHistoryConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MeloColors.surface1,
        title = {
            Text(
                text = stringResource(Res.string.settings_clear_history_confirm_title),
                style = MeloType.titleMedium,
                color = MeloColors.textPrimary,
            )
        },
        text = {
            Text(
                text = stringResource(Res.string.settings_clear_history_confirm_body),
                style = MeloType.bodyMedium,
                color = MeloColors.textSecondary,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = stringResource(Res.string.settings_clear_history_confirm_action),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(Res.string.common_action_cancel),
                    color = MeloColors.textSecondary,
                )
            }
        },
    )
}
