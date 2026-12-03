@file:Suppress(
    "FunctionNaming",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.settings.entries

import androidx.compose.runtime.Composable
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.model.ThemeMode
import com.github.adriianh.core.domain.model.ThemePreset
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.settings_ambient_motion_desc
import com.github.adriianh.melo.resources.settings_ambient_motion_title
import com.github.adriianh.melo.resources.settings_compact_dock_unified_desc
import com.github.adriianh.melo.resources.settings_compact_dock_unified_title
import com.github.adriianh.melo.resources.settings_dynamic_color_desc
import com.github.adriianh.melo.resources.settings_dynamic_color_required
import com.github.adriianh.melo.resources.settings_dynamic_color_title
import com.github.adriianh.melo.resources.settings_kw_ambient_motion
import com.github.adriianh.melo.resources.settings_kw_compact_dock_unified
import com.github.adriianh.melo.resources.settings_kw_dynamic_color
import com.github.adriianh.melo.resources.settings_kw_rankings_pane_dynamic_color
import com.github.adriianh.melo.resources.settings_kw_reduce_motion
import com.github.adriianh.melo.resources.settings_kw_reduce_transparency
import com.github.adriianh.melo.resources.settings_kw_stats_detail_dynamic_color
import com.github.adriianh.melo.resources.settings_kw_theme_mode
import com.github.adriianh.melo.resources.settings_kw_theme_preset
import com.github.adriianh.melo.resources.settings_rankings_pane_dynamic_color_desc
import com.github.adriianh.melo.resources.settings_rankings_pane_dynamic_color_title
import com.github.adriianh.melo.resources.settings_reduce_motion_desc
import com.github.adriianh.melo.resources.settings_reduce_motion_title
import com.github.adriianh.melo.resources.settings_reduce_transparency_desc
import com.github.adriianh.melo.resources.settings_reduce_transparency_title
import com.github.adriianh.melo.resources.settings_section_effects
import com.github.adriianh.melo.resources.settings_section_theme_color
import com.github.adriianh.melo.resources.settings_stats_detail_dynamic_color_desc
import com.github.adriianh.melo.resources.settings_stats_detail_dynamic_color_title
import com.github.adriianh.melo.resources.settings_theme_mode_desc
import com.github.adriianh.melo.resources.settings_theme_mode_title
import com.github.adriianh.melo.resources.settings_theme_preset_desc
import com.github.adriianh.melo.resources.settings_theme_preset_disabled
import com.github.adriianh.melo.resources.settings_theme_preset_title
import com.github.adriianh.melo.ui.components.controls.SegmentedControl
import com.github.adriianh.melo.ui.i18n.uiLabel
import com.github.adriianh.melo.ui.settings.SettingChoiceRow
import com.github.adriianh.melo.ui.settings.SettingEntry
import com.github.adriianh.melo.ui.settings.SettingInlineChoiceRow
import com.github.adriianh.melo.ui.settings.SettingOptionGrid
import com.github.adriianh.melo.ui.settings.SettingSectionContext
import com.github.adriianh.melo.ui.settings.SettingTextRes
import com.github.adriianh.melo.ui.settings.SettingToggleRow
import com.github.adriianh.melo.ui.settings.SettingsActions
import com.github.adriianh.melo.ui.settings.SettingsCategory
import com.github.adriianh.melo.ui.settings.addEntry
import com.github.adriianh.melo.ui.settings.addToggleEntry
import com.github.adriianh.melo.util.PlatformType
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun MutableList<SettingEntry>.addAppearanceEntries(
    settings: Settings,
    actions: SettingsActions,
    platformType: PlatformType = PlatformType.DESKTOP,
) {
    val categoryTitle = stringResource(SettingsCategory.APPEARANCE.titleRes)
    addThemeColorEntries(
        settings = settings,
        actions = actions,
        context =
            SettingSectionContext(
                category = SettingsCategory.APPEARANCE,
                categoryTitle = categoryTitle,
                section = stringResource(Res.string.settings_section_theme_color),
            ),
    )
    addEffectsEntries(
        settings = settings,
        actions = actions,
        context =
            SettingSectionContext(
                category = SettingsCategory.APPEARANCE,
                categoryTitle = categoryTitle,
                section = stringResource(Res.string.settings_section_effects),
            ),
    )
    if (platformType == PlatformType.DESKTOP) {
        addSidebarEntries(
            settings = settings,
            actions = actions,
            categoryTitle = categoryTitle,
        )
    }
}

@Composable
private fun MutableList<SettingEntry>.addThemeColorEntries(
    settings: Settings,
    actions: SettingsActions,
    context: SettingSectionContext,
) {
    addEntry(
        context = context,
        id = "appearance_theme_mode",
        text =
            SettingTextRes(
                title = Res.string.settings_theme_mode_title,
                description = Res.string.settings_theme_mode_desc,
                keywords = Res.string.settings_kw_theme_mode,
            ),
    ) { title, desc ->
        SettingInlineChoiceRow(title = title, subtitle = desc) { isInline ->
            val themeModeLabels = ThemeMode.entries.associateWith { it.uiLabel() }
            SegmentedControl(
                options = ThemeMode.entries,
                selected = settings.themeMode,
                onSelect = actions.onThemeModeSelected,
                label = { themeModeLabels.getValue(it) },
                fillMaxWidth = !isInline,
            )
        }
    }
    addToggleEntry(
        context = context,
        id = "appearance_dynamic_color",
        text =
            SettingTextRes(
                title = Res.string.settings_dynamic_color_title,
                description = Res.string.settings_dynamic_color_desc,
                keywords = Res.string.settings_kw_dynamic_color,
            ),
        checked = settings.dynamicColor,
        onCheckedChange = actions.onDynamicColorToggle,
    )
    addStatsDynamicColorEntries(settings = settings, actions = actions, context = context)
    addThemePresetEntry(settings = settings, actions = actions, context = context)
}

@Composable
private fun MutableList<SettingEntry>.addStatsDynamicColorEntries(
    settings: Settings,
    actions: SettingsActions,
    context: SettingSectionContext,
) {
    val dynamicRequiredNote = stringResource(Res.string.settings_dynamic_color_required)
    addEntry(
        context = context,
        id = "appearance_stats_detail_dynamic_color",
        text =
            SettingTextRes(
                title = Res.string.settings_stats_detail_dynamic_color_title,
                description = Res.string.settings_stats_detail_dynamic_color_desc,
                keywords = Res.string.settings_kw_stats_detail_dynamic_color,
            ),
    ) { title, desc ->
        SettingToggleRow(
            title = title,
            subtitle = desc,
            checked = settings.resolvedStatsDetailDynamicColor(),
            onCheckedChange = actions.onStatsDetailDynamicColorToggle,
            enabled = settings.dynamicColor,
            disabledNote = dynamicRequiredNote,
        )
    }
    addEntry(
        context = context,
        id = "appearance_rankings_pane_dynamic_color",
        text =
            SettingTextRes(
                title = Res.string.settings_rankings_pane_dynamic_color_title,
                description = Res.string.settings_rankings_pane_dynamic_color_desc,
                keywords = Res.string.settings_kw_rankings_pane_dynamic_color,
            ),
    ) { title, desc ->
        SettingToggleRow(
            title = title,
            subtitle = desc,
            checked = settings.resolvedRankingsPaneDynamicColor(),
            onCheckedChange = actions.onRankingsPaneDynamicColorToggle,
            enabled = settings.dynamicColor,
            disabledNote = dynamicRequiredNote,
        )
    }
}

@Composable
private fun MutableList<SettingEntry>.addThemePresetEntry(
    settings: Settings,
    actions: SettingsActions,
    context: SettingSectionContext,
) {
    addEntry(
        context = context,
        id = "appearance_theme_preset",
        text =
            SettingTextRes(
                title = Res.string.settings_theme_preset_title,
                description = Res.string.settings_theme_preset_desc,
                keywords = Res.string.settings_kw_theme_preset,
            ),
    ) { title, desc ->
        val paletteEnabled = !settings.dynamicColor
        SettingChoiceRow(
            title = title,
            subtitle = desc,
            enabled = paletteEnabled,
            disabledNote = stringResource(Res.string.settings_theme_preset_disabled),
        ) {
            SettingOptionGrid(
                options = ThemePreset.entries,
                isSelected = { it == settings.theme },
                onSelect = actions.onThemePresetSelected,
                title = { it.displayName },
                enabled = paletteEnabled,
            )
        }
    }
}

@Composable
private fun MutableList<SettingEntry>.addEffectsEntries(
    settings: Settings,
    actions: SettingsActions,
    context: SettingSectionContext,
) {
    addEntry(
        context = context,
        id = "appearance_ambient_motion",
        text =
            SettingTextRes(
                title = Res.string.settings_ambient_motion_title,
                description = Res.string.settings_ambient_motion_desc,
                keywords = Res.string.settings_kw_ambient_motion,
            ),
    ) { title, desc ->
        SettingToggleRow(
            title = title,
            subtitle = desc,
            checked = settings.ambientMotion,
            onCheckedChange = actions.onAmbientMotionToggle,
        )
    }
    addEntry(
        context = context,
        id = "appearance_reduce_motion",
        text =
            SettingTextRes(
                title = Res.string.settings_reduce_motion_title,
                description = Res.string.settings_reduce_motion_desc,
                keywords = Res.string.settings_kw_reduce_motion,
            ),
    ) { title, desc ->
        SettingToggleRow(
            title = title,
            subtitle = desc,
            checked = settings.reduceMotion,
            onCheckedChange = actions.onReduceMotionToggle,
        )
    }
    addEntry(
        context = context,
        id = "appearance_reduce_transparency",
        text =
            SettingTextRes(
                title = Res.string.settings_reduce_transparency_title,
                description = Res.string.settings_reduce_transparency_desc,
                keywords = Res.string.settings_kw_reduce_transparency,
            ),
    ) { title, desc ->
        SettingToggleRow(
            title = title,
            subtitle = desc,
            checked = settings.reduceTransparency,
            onCheckedChange = actions.onReduceTransparencyToggle,
        )
    }
    addCompactDockEntry(settings = settings, actions = actions, context = context)
}

@Composable
private fun MutableList<SettingEntry>.addCompactDockEntry(
    settings: Settings,
    actions: SettingsActions,
    context: SettingSectionContext,
) {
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
