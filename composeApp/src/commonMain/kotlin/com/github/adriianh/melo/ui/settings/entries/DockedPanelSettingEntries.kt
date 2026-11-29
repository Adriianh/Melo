@file:Suppress("FunctionNaming", "LongMethod", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.settings.entries

import androidx.compose.runtime.Composable
import com.github.adriianh.core.domain.model.DockedCollapsedArtworkMode
import com.github.adriianh.core.domain.model.DockedInitialTab
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.player_tab_artist
import com.github.adriianh.melo.resources.player_tab_lyrics
import com.github.adriianh.melo.resources.player_tab_queue
import com.github.adriianh.melo.resources.settings_dock_artwork_compact
import com.github.adriianh.melo.resources.settings_dock_artwork_hidden
import com.github.adriianh.melo.resources.settings_dock_collapsed_artwork_desc
import com.github.adriianh.melo.resources.settings_dock_collapsed_artwork_title
import com.github.adriianh.melo.resources.settings_dock_expand_queue_desc
import com.github.adriianh.melo.resources.settings_dock_expand_queue_title
import com.github.adriianh.melo.resources.settings_dock_initial_tab_desc
import com.github.adriianh.melo.resources.settings_dock_initial_tab_title
import com.github.adriianh.melo.resources.settings_dock_show_startup_desc
import com.github.adriianh.melo.resources.settings_dock_show_startup_title
import com.github.adriianh.melo.resources.settings_dock_show_suggestions_desc
import com.github.adriianh.melo.resources.settings_dock_show_suggestions_title
import com.github.adriianh.melo.resources.settings_dock_tab_remember
import com.github.adriianh.melo.resources.settings_kw_dock_collapsed_artwork
import com.github.adriianh.melo.resources.settings_kw_dock_expand_queue
import com.github.adriianh.melo.resources.settings_kw_dock_initial_tab
import com.github.adriianh.melo.resources.settings_kw_dock_show_startup
import com.github.adriianh.melo.resources.settings_kw_dock_show_suggestions
import com.github.adriianh.melo.resources.settings_section_docked_panel
import com.github.adriianh.melo.ui.settings.SettingChoiceRow
import com.github.adriianh.melo.ui.settings.SettingEntry
import com.github.adriianh.melo.ui.settings.SettingOptionGrid
import com.github.adriianh.melo.ui.settings.SettingSectionContext
import com.github.adriianh.melo.ui.settings.SettingTextRes
import com.github.adriianh.melo.ui.settings.SettingToggleRow
import com.github.adriianh.melo.ui.settings.SettingsActions
import com.github.adriianh.melo.ui.settings.SettingsCategory
import com.github.adriianh.melo.ui.settings.addEntry
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun MutableList<SettingEntry>.addDockedPanelEntries(
    settings: Settings,
    actions: SettingsActions,
    categoryTitle: String,
) {
    val context =
        SettingSectionContext(
            category = SettingsCategory.NOW_PLAYING,
            categoryTitle = categoryTitle,
            section = stringResource(Res.string.settings_section_docked_panel),
        )

    addEntry(
        context = context,
        id = "dock_show_on_startup",
        text =
            SettingTextRes(
                title = Res.string.settings_dock_show_startup_title,
                description = Res.string.settings_dock_show_startup_desc,
                keywords = Res.string.settings_kw_dock_show_startup,
            ),
    ) { title, desc ->
        SettingToggleRow(
            title = title,
            subtitle = desc,
            checked = settings.dockShowOnStartup,
            onCheckedChange = actions.onDockShowOnStartupToggle,
        )
    }

    addEntry(
        context = context,
        id = "dock_initial_tab",
        text =
            SettingTextRes(
                title = Res.string.settings_dock_initial_tab_title,
                description = Res.string.settings_dock_initial_tab_desc,
                keywords = Res.string.settings_kw_dock_initial_tab,
            ),
    ) { title, desc ->
        val labels =
            mapOf(
                DockedInitialTab.REMEMBER_LAST to stringResource(Res.string.settings_dock_tab_remember),
                DockedInitialTab.QUEUE to stringResource(Res.string.player_tab_queue),
                DockedInitialTab.LYRICS to stringResource(Res.string.player_tab_lyrics),
                DockedInitialTab.ARTIST to stringResource(Res.string.player_tab_artist),
            )
        SettingChoiceRow(title = title, subtitle = desc) {
            SettingOptionGrid(
                options = DockedInitialTab.entries,
                isSelected = { it == settings.dockInitialTab },
                onSelect = actions.onDockInitialTabSelected,
                title = { labels.getValue(it) },
            )
        }
    }

    addEntry(
        context = context,
        id = "dock_expand_queue_by_default",
        text =
            SettingTextRes(
                title = Res.string.settings_dock_expand_queue_title,
                description = Res.string.settings_dock_expand_queue_desc,
                keywords = Res.string.settings_kw_dock_expand_queue,
            ),
    ) { title, desc ->
        SettingToggleRow(
            title = title,
            subtitle = desc,
            checked = settings.dockExpandQueueByDefault,
            onCheckedChange = actions.onDockExpandQueueByDefaultToggle,
        )
    }

    addEntry(
        context = context,
        id = "dock_show_suggestions",
        text =
            SettingTextRes(
                title = Res.string.settings_dock_show_suggestions_title,
                description = Res.string.settings_dock_show_suggestions_desc,
                keywords = Res.string.settings_kw_dock_show_suggestions,
            ),
    ) { title, desc ->
        SettingToggleRow(
            title = title,
            subtitle = desc,
            checked = settings.dockShowSuggestions,
            onCheckedChange = actions.onDockShowSuggestionsToggle,
        )
    }

    addEntry(
        context = context,
        id = "dock_collapsed_artwork_mode",
        text =
            SettingTextRes(
                title = Res.string.settings_dock_collapsed_artwork_title,
                description = Res.string.settings_dock_collapsed_artwork_desc,
                keywords = Res.string.settings_kw_dock_collapsed_artwork,
            ),
    ) { title, desc ->
        val labels =
            mapOf(
                DockedCollapsedArtworkMode.COMPACT to
                    stringResource(Res.string.settings_dock_artwork_compact),
                DockedCollapsedArtworkMode.HIDDEN to
                    stringResource(Res.string.settings_dock_artwork_hidden),
            )
        SettingChoiceRow(title = title, subtitle = desc) {
            SettingOptionGrid(
                options = DockedCollapsedArtworkMode.entries,
                isSelected = { it == settings.dockCollapsedArtworkMode },
                onSelect = actions.onDockCollapsedArtworkModeSelected,
                title = { labels.getValue(it) },
            )
        }
    }
}
