@file:Suppress("FunctionNaming", "LongMethod", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.settings.entries

import androidx.compose.runtime.Composable
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.model.SidebarStartupBehavior
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.settings_compact_dock_unified_desc
import com.github.adriianh.melo.resources.settings_compact_dock_unified_title
import com.github.adriianh.melo.resources.settings_kw_compact_dock_unified
import com.github.adriianh.melo.resources.settings_kw_sidebar_atmospheric_glow
import com.github.adriianh.melo.resources.settings_kw_sidebar_auto_collapse
import com.github.adriianh.melo.resources.settings_kw_sidebar_collapsed_playlists
import com.github.adriianh.melo.resources.settings_kw_sidebar_startup
import com.github.adriianh.melo.resources.settings_section_sidebar
import com.github.adriianh.melo.resources.settings_sidebar_atmospheric_glow_desc
import com.github.adriianh.melo.resources.settings_sidebar_atmospheric_glow_title
import com.github.adriianh.melo.resources.settings_sidebar_auto_collapse_desc
import com.github.adriianh.melo.resources.settings_sidebar_auto_collapse_title
import com.github.adriianh.melo.resources.settings_sidebar_collapsed_playlists_desc
import com.github.adriianh.melo.resources.settings_sidebar_collapsed_playlists_title
import com.github.adriianh.melo.resources.settings_sidebar_startup_collapsed
import com.github.adriianh.melo.resources.settings_sidebar_startup_desc
import com.github.adriianh.melo.resources.settings_sidebar_startup_expanded
import com.github.adriianh.melo.resources.settings_sidebar_startup_remember
import com.github.adriianh.melo.resources.settings_sidebar_startup_title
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
internal fun MutableList<SettingEntry>.addSidebarEntries(
    settings: Settings,
    actions: SettingsActions,
    categoryTitle: String,
) {
    val context =
        SettingSectionContext(
            category = SettingsCategory.APPEARANCE,
            categoryTitle = categoryTitle,
            section = stringResource(Res.string.settings_section_sidebar),
        )

    addEntry(
        context = context,
        id = "sidebar_startup_behavior",
        text =
            SettingTextRes(
                title = Res.string.settings_sidebar_startup_title,
                description = Res.string.settings_sidebar_startup_desc,
                keywords = Res.string.settings_kw_sidebar_startup,
            ),
    ) { title, desc ->
        val labels =
            mapOf(
                SidebarStartupBehavior.REMEMBER_LAST to
                    stringResource(Res.string.settings_sidebar_startup_remember),
                SidebarStartupBehavior.EXPANDED to
                    stringResource(Res.string.settings_sidebar_startup_expanded),
                SidebarStartupBehavior.COLLAPSED to
                    stringResource(Res.string.settings_sidebar_startup_collapsed),
            )
        SettingChoiceRow(title = title, subtitle = desc) {
            SettingOptionGrid(
                options = SidebarStartupBehavior.entries,
                isSelected = { it == settings.sidebarStartupBehavior },
                onSelect = actions.onSidebarStartupBehaviorSelected,
                title = { labels.getValue(it) },
            )
        }
    }

    addEntry(
        context = context,
        id = "sidebar_auto_collapse",
        text =
            SettingTextRes(
                title = Res.string.settings_sidebar_auto_collapse_title,
                description = Res.string.settings_sidebar_auto_collapse_desc,
                keywords = Res.string.settings_kw_sidebar_auto_collapse,
            ),
    ) { title, desc ->
        SettingToggleRow(
            title = title,
            subtitle = desc,
            checked = settings.sidebarAutoCollapse,
            onCheckedChange = actions.onSidebarAutoCollapseToggle,
        )
    }

    addEntry(
        context = context,
        id = "sidebar_show_playlists_collapsed",
        text =
            SettingTextRes(
                title = Res.string.settings_sidebar_collapsed_playlists_title,
                description = Res.string.settings_sidebar_collapsed_playlists_desc,
                keywords = Res.string.settings_kw_sidebar_collapsed_playlists,
            ),
    ) { title, desc ->
        SettingToggleRow(
            title = title,
            subtitle = desc,
            checked = settings.sidebarShowPlaylistsWhenCollapsed,
            onCheckedChange = actions.onSidebarShowPlaylistsWhenCollapsedToggle,
        )
    }

    addEntry(
        context = context,
        id = "sidebar_atmospheric_glow",
        text =
            SettingTextRes(
                title = Res.string.settings_sidebar_atmospheric_glow_title,
                description = Res.string.settings_sidebar_atmospheric_glow_desc,
                keywords = Res.string.settings_kw_sidebar_atmospheric_glow,
            ),
    ) { title, desc ->
        SettingToggleRow(
            title = title,
            subtitle = desc,
            checked = settings.sidebarAtmosphericGlow && !settings.reduceTransparency,
            enabled = !settings.reduceTransparency,
            onCheckedChange = actions.onSidebarAtmosphericGlowToggle,
        )
    }

    addEntry(
        context = context,
        id = "compact_dock_unified",
        text =
            SettingTextRes(
                title = Res.string.settings_compact_dock_unified_title,
                description = Res.string.settings_compact_dock_unified_desc,
                keywords = Res.string.settings_kw_compact_dock_unified,
            ),
    ) { title, desc ->
        SettingToggleRow(
            title = title,
            subtitle = desc,
            checked = settings.compactDockUnified,
            onCheckedChange = actions.onCompactDockUnifiedToggle,
        )
    }
}
