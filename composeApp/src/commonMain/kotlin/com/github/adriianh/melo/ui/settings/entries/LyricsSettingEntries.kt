@file:Suppress(
    "FunctionNaming",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.settings.entries

import androidx.compose.runtime.Composable
import com.github.adriianh.core.domain.model.LyricsActiveLineColor
import com.github.adriianh.core.domain.model.LyricsActiveLineWeight
import com.github.adriianh.core.domain.model.LyricsAlignment
import com.github.adriianh.core.domain.model.LyricsFontScale
import com.github.adriianh.core.domain.model.LyricsInactiveOpacity
import com.github.adriianh.core.domain.model.LyricsLineSpacing
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.settings_kw_lyrics_alignment
import com.github.adriianh.melo.resources.settings_kw_lyrics_blur
import com.github.adriianh.melo.resources.settings_kw_lyrics_color
import com.github.adriianh.melo.resources.settings_kw_lyrics_opacity
import com.github.adriianh.melo.resources.settings_kw_lyrics_scale
import com.github.adriianh.melo.resources.settings_kw_lyrics_spacing
import com.github.adriianh.melo.resources.settings_kw_lyrics_weight
import com.github.adriianh.melo.resources.settings_kw_lyrics_zoom
import com.github.adriianh.melo.resources.settings_lyrics_alignment_desc
import com.github.adriianh.melo.resources.settings_lyrics_alignment_title
import com.github.adriianh.melo.resources.settings_lyrics_blur_desc
import com.github.adriianh.melo.resources.settings_lyrics_blur_disabled_motion
import com.github.adriianh.melo.resources.settings_lyrics_blur_title
import com.github.adriianh.melo.resources.settings_lyrics_color_desc
import com.github.adriianh.melo.resources.settings_lyrics_color_title
import com.github.adriianh.melo.resources.settings_lyrics_opacity_desc
import com.github.adriianh.melo.resources.settings_lyrics_opacity_title
import com.github.adriianh.melo.resources.settings_lyrics_scale_desc
import com.github.adriianh.melo.resources.settings_lyrics_scale_title
import com.github.adriianh.melo.resources.settings_lyrics_spacing_desc
import com.github.adriianh.melo.resources.settings_lyrics_spacing_title
import com.github.adriianh.melo.resources.settings_lyrics_weight_desc
import com.github.adriianh.melo.resources.settings_lyrics_weight_title
import com.github.adriianh.melo.resources.settings_lyrics_zoom_desc
import com.github.adriianh.melo.resources.settings_lyrics_zoom_title
import com.github.adriianh.melo.resources.settings_section_lyrics_appearance
import com.github.adriianh.melo.ui.components.controls.SegmentedControl
import com.github.adriianh.melo.ui.i18n.uiLabel
import com.github.adriianh.melo.ui.settings.SettingEntry
import com.github.adriianh.melo.ui.settings.SettingInlineChoiceRow
import com.github.adriianh.melo.ui.settings.SettingPresetWithCustomRow
import com.github.adriianh.melo.ui.settings.SettingSectionContext
import com.github.adriianh.melo.ui.settings.SettingTextRes
import com.github.adriianh.melo.ui.settings.SettingToggleRow
import com.github.adriianh.melo.ui.settings.SettingsActions
import com.github.adriianh.melo.ui.settings.SettingsCategory
import com.github.adriianh.melo.ui.settings.addEntry
import com.github.adriianh.melo.ui.settings.addToggleEntry
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@Composable
internal fun MutableList<SettingEntry>.addLyricsAppearanceEntries(
    settings: Settings,
    actions: SettingsActions,
    categoryTitle: String,
) {
    val context =
        SettingSectionContext(
            category = SettingsCategory.NOW_PLAYING,
            categoryTitle = categoryTitle,
            section = stringResource(Res.string.settings_section_lyrics_appearance),
        )
    addLyricsScaleAndSpacingEntries(settings = settings, actions = actions, context = context)
    addLyricsEmphasisEntries(settings = settings, actions = actions, context = context)
    addLyricsColorAndOpacityEntries(settings = settings, actions = actions, context = context)
    addLyricsBlurAndAlignEntries(settings = settings, actions = actions, context = context)
}

@Composable
private fun MutableList<SettingEntry>.addLyricsScaleAndSpacingEntries(
    settings: Settings,
    actions: SettingsActions,
    context: SettingSectionContext,
) {
    addEntry(
        context = context,
        id = "now_playing_lyrics_font_scale",
        text =
            SettingTextRes(
                title = Res.string.settings_lyrics_scale_title,
                description = Res.string.settings_lyrics_scale_desc,
                keywords = Res.string.settings_kw_lyrics_scale,
            ),
    ) { title, desc ->
        val labels = LyricsFontScale.entries.associateWith { it.uiLabel() }
        SettingPresetWithCustomRow(
            title = title,
            subtitle = desc,
            options = LyricsFontScale.entries,
            selected = settings.lyricsFontScale,
            isCustomSelected = settings.lyricsFontScale == LyricsFontScale.CUSTOM,
            onSelect = actions.onLyricsFontScaleSelected,
            optionLabel = { labels.getValue(it) },
            customValue = settings.lyricsCustomFontScale,
            valueRange = 0.75f..1.40f,
            step = 0.05f,
            valueLabel = { "${(it * 100).roundToInt()}%" },
            onCustomValueChange = actions.onLyricsCustomFontScaleChanged,
            onResetCustom = { actions.onLyricsCustomFontScaleChanged(LyricsFontScale.NORMAL.scaleFactor) },
        )
    }
    addEntry(
        context = context,
        id = "now_playing_lyrics_spacing",
        text =
            SettingTextRes(
                title = Res.string.settings_lyrics_spacing_title,
                description = Res.string.settings_lyrics_spacing_desc,
                keywords = Res.string.settings_kw_lyrics_spacing,
            ),
    ) { title, desc ->
        val labels = LyricsLineSpacing.entries.associateWith { it.uiLabel() }
        SettingPresetWithCustomRow(
            title = title,
            subtitle = desc,
            options = LyricsLineSpacing.entries,
            selected = settings.lyricsLineSpacing,
            isCustomSelected = settings.lyricsLineSpacing == LyricsLineSpacing.CUSTOM,
            onSelect = actions.onLyricsLineSpacingSelected,
            optionLabel = { labels.getValue(it) },
            customValue = settings.lyricsCustomLineSpacingDp.toFloat(),
            valueRange = 8f..40f,
            step = 2f,
            valueLabel = { "${it.roundToInt()} dp" },
            onCustomValueChange = { actions.onLyricsCustomLineSpacingChanged(it.roundToInt()) },
            onResetCustom = { actions.onLyricsCustomLineSpacingChanged(LyricsLineSpacing.NORMAL.spacingDp) },
        )
    }
}

@Composable
private fun MutableList<SettingEntry>.addLyricsEmphasisEntries(
    settings: Settings,
    actions: SettingsActions,
    context: SettingSectionContext,
) {
    addEntry(
        context = context,
        id = "now_playing_lyrics_weight",
        text =
            SettingTextRes(
                title = Res.string.settings_lyrics_weight_title,
                description = Res.string.settings_lyrics_weight_desc,
                keywords = Res.string.settings_kw_lyrics_weight,
            ),
    ) { title, desc ->
        SettingInlineChoiceRow(title = title, subtitle = desc) { isInline ->
            val labels = LyricsActiveLineWeight.entries.associateWith { it.uiLabel() }
            SegmentedControl(
                options = LyricsActiveLineWeight.entries,
                selected = settings.lyricsActiveLineWeight,
                onSelect = actions.onLyricsActiveLineWeightSelected,
                label = { labels.getValue(it) },
                fillMaxWidth = !isInline,
            )
        }
    }
    addToggleEntry(
        context = context,
        id = "now_playing_lyrics_zoom",
        text =
            SettingTextRes(
                title = Res.string.settings_lyrics_zoom_title,
                description = Res.string.settings_lyrics_zoom_desc,
                keywords = Res.string.settings_kw_lyrics_zoom,
            ),
        checked = settings.lyricsActiveLineZoom,
        onCheckedChange = actions.onLyricsActiveLineZoomToggle,
    )
}

@Composable
private fun MutableList<SettingEntry>.addLyricsColorAndOpacityEntries(
    settings: Settings,
    actions: SettingsActions,
    context: SettingSectionContext,
) {
    addEntry(
        context = context,
        id = "now_playing_lyrics_color",
        text =
            SettingTextRes(
                title = Res.string.settings_lyrics_color_title,
                description = Res.string.settings_lyrics_color_desc,
                keywords = Res.string.settings_kw_lyrics_color,
            ),
    ) { title, desc ->
        SettingInlineChoiceRow(title = title, subtitle = desc) { isInline ->
            val labels = LyricsActiveLineColor.entries.associateWith { it.uiLabel() }
            SegmentedControl(
                options = LyricsActiveLineColor.entries,
                selected = settings.lyricsActiveLineColor,
                onSelect = actions.onLyricsActiveLineColorSelected,
                label = { labels.getValue(it) },
                fillMaxWidth = !isInline,
            )
        }
    }
    addEntry(
        context = context,
        id = "now_playing_lyrics_opacity",
        text =
            SettingTextRes(
                title = Res.string.settings_lyrics_opacity_title,
                description = Res.string.settings_lyrics_opacity_desc,
                keywords = Res.string.settings_kw_lyrics_opacity,
            ),
    ) { title, desc ->
        val labels = LyricsInactiveOpacity.entries.associateWith { it.uiLabel() }
        SettingPresetWithCustomRow(
            title = title,
            subtitle = desc,
            options = LyricsInactiveOpacity.entries,
            selected = settings.lyricsInactiveOpacity,
            isCustomSelected = settings.lyricsInactiveOpacity == LyricsInactiveOpacity.CUSTOM,
            onSelect = actions.onLyricsInactiveOpacitySelected,
            optionLabel = { labels.getValue(it) },
            customValue = settings.lyricsCustomInactiveOpacity,
            valueRange = 0.20f..0.85f,
            step = 0.05f,
            valueLabel = { "${(it * 100).roundToInt()}%" },
            onCustomValueChange = actions.onLyricsCustomInactiveOpacityChanged,
            onResetCustom = {
                actions.onLyricsCustomInactiveOpacityChanged(LyricsInactiveOpacity.NORMAL.baseAlpha)
            },
        )
    }
}

@Composable
private fun MutableList<SettingEntry>.addLyricsBlurAndAlignEntries(
    settings: Settings,
    actions: SettingsActions,
    context: SettingSectionContext,
) {
    addEntry(
        context = context,
        id = "now_playing_lyrics_blur",
        text =
            SettingTextRes(
                title = Res.string.settings_lyrics_blur_title,
                description = Res.string.settings_lyrics_blur_desc,
                keywords = Res.string.settings_kw_lyrics_blur,
            ),
    ) { title, desc ->
        SettingToggleRow(
            title = title,
            subtitle = desc,
            checked = settings.lyricsBlurEnabled,
            onCheckedChange = actions.onLyricsBlurToggle,
            enabled = !settings.reduceMotion,
            disabledNote = stringResource(Res.string.settings_lyrics_blur_disabled_motion),
        )
    }
    addEntry(
        context = context,
        id = "now_playing_lyrics_alignment",
        text =
            SettingTextRes(
                title = Res.string.settings_lyrics_alignment_title,
                description = Res.string.settings_lyrics_alignment_desc,
                keywords = Res.string.settings_kw_lyrics_alignment,
            ),
    ) { title, desc ->
        SettingInlineChoiceRow(title = title, subtitle = desc) { isInline ->
            val labels = LyricsAlignment.entries.associateWith { it.uiLabel() }
            SegmentedControl(
                options = LyricsAlignment.entries,
                selected = settings.lyricsAlignment,
                onSelect = actions.onLyricsAlignmentSelected,
                label = { labels.getValue(it) },
                fillMaxWidth = !isInline,
            )
        }
    }
}
