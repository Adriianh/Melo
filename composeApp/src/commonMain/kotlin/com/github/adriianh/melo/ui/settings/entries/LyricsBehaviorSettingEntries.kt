@file:Suppress(
    "FunctionNaming",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.settings.entries

import androidx.compose.runtime.Composable
import com.github.adriianh.core.domain.model.LyricsAnchorPosition
import com.github.adriianh.core.domain.model.LyricsAutoResumeDelay
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.settings_kw_lyrics_anchor
import com.github.adriianh.melo.resources.settings_kw_lyrics_auto_resume
import com.github.adriianh.melo.resources.settings_kw_lyrics_auto_translate
import com.github.adriianh.melo.resources.settings_kw_lyrics_compact_preview
import com.github.adriianh.melo.resources.settings_kw_lyrics_instrumental_breaks
import com.github.adriianh.melo.resources.settings_kw_lyrics_keep_sync_button
import com.github.adriianh.melo.resources.settings_kw_lyrics_offset
import com.github.adriianh.melo.resources.settings_kw_lyrics_source_badge
import com.github.adriianh.melo.resources.settings_kw_lyrics_target_language
import com.github.adriianh.melo.resources.settings_lyrics_anchor_desc
import com.github.adriianh.melo.resources.settings_lyrics_anchor_title
import com.github.adriianh.melo.resources.settings_lyrics_auto_resume_desc
import com.github.adriianh.melo.resources.settings_lyrics_auto_resume_title
import com.github.adriianh.melo.resources.settings_lyrics_auto_translate_desc
import com.github.adriianh.melo.resources.settings_lyrics_auto_translate_title
import com.github.adriianh.melo.resources.settings_lyrics_compact_preview_desc
import com.github.adriianh.melo.resources.settings_lyrics_compact_preview_title
import com.github.adriianh.melo.resources.settings_lyrics_instrumental_breaks_desc
import com.github.adriianh.melo.resources.settings_lyrics_instrumental_breaks_title
import com.github.adriianh.melo.resources.settings_lyrics_keep_sync_button_desc
import com.github.adriianh.melo.resources.settings_lyrics_keep_sync_button_disabled
import com.github.adriianh.melo.resources.settings_lyrics_keep_sync_button_title
import com.github.adriianh.melo.resources.settings_lyrics_offset_desc
import com.github.adriianh.melo.resources.settings_lyrics_offset_title
import com.github.adriianh.melo.resources.settings_lyrics_source_badge_desc
import com.github.adriianh.melo.resources.settings_lyrics_source_badge_title
import com.github.adriianh.melo.resources.settings_lyrics_target_language_desc
import com.github.adriianh.melo.resources.settings_lyrics_target_language_disabled
import com.github.adriianh.melo.resources.settings_lyrics_target_language_title
import com.github.adriianh.melo.resources.settings_section_lyrics_behavior
import com.github.adriianh.melo.ui.components.controls.SegmentedControl
import com.github.adriianh.melo.ui.i18n.uiLabel
import com.github.adriianh.melo.ui.player.components.SUPPORTED_LYRICS_LANGUAGES
import com.github.adriianh.melo.ui.settings.SettingChoiceRow
import com.github.adriianh.melo.ui.settings.SettingEntry
import com.github.adriianh.melo.ui.settings.SettingInlineChoiceRow
import com.github.adriianh.melo.ui.settings.SettingOptionGrid
import com.github.adriianh.melo.ui.settings.SettingPresetWithCustomRow
import com.github.adriianh.melo.ui.settings.SettingSectionContext
import com.github.adriianh.melo.ui.settings.SettingSliderRow
import com.github.adriianh.melo.ui.settings.SettingTextRes
import com.github.adriianh.melo.ui.settings.SettingToggleRow
import com.github.adriianh.melo.ui.settings.SettingsActions
import com.github.adriianh.melo.ui.settings.SettingsCategory
import com.github.adriianh.melo.ui.settings.addEntry
import com.github.adriianh.melo.ui.settings.addToggleEntry
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@Composable
internal fun MutableList<SettingEntry>.addLyricsBehaviorEntries(
    settings: Settings,
    actions: SettingsActions,
    categoryTitle: String,
) {
    val context =
        SettingSectionContext(
            category = SettingsCategory.NOW_PLAYING,
            categoryTitle = categoryTitle,
            section = stringResource(Res.string.settings_section_lyrics_behavior),
        )
    addLyricsAnchorAndOffsetEntries(settings = settings, actions = actions, context = context)
    addLyricsDisplayToggleEntries(settings = settings, actions = actions, context = context)
    addLyricsAutoResumeEntries(settings = settings, actions = actions, context = context)
    addLyricsTranslationEntries(settings = settings, actions = actions, context = context)
}

@Composable
private fun MutableList<SettingEntry>.addLyricsAnchorAndOffsetEntries(
    settings: Settings,
    actions: SettingsActions,
    context: SettingSectionContext,
) {
    addEntry(
        context = context,
        id = "now_playing_lyrics_anchor",
        text =
            SettingTextRes(
                title = Res.string.settings_lyrics_anchor_title,
                description = Res.string.settings_lyrics_anchor_desc,
                keywords = Res.string.settings_kw_lyrics_anchor,
            ),
    ) { title, desc ->
        SettingInlineChoiceRow(title = title, subtitle = desc) { isInline ->
            val labels = LyricsAnchorPosition.entries.associateWith { it.uiLabel() }
            SegmentedControl(
                options = LyricsAnchorPosition.entries,
                selected = settings.lyricsAnchorPosition,
                onSelect = actions.onLyricsAnchorPositionSelected,
                label = { labels.getValue(it) },
                fillMaxWidth = !isInline,
            )
        }
    }
    addEntry(
        context = context,
        id = "now_playing_lyrics_offset",
        text =
            SettingTextRes(
                title = Res.string.settings_lyrics_offset_title,
                description = Res.string.settings_lyrics_offset_desc,
                keywords = Res.string.settings_kw_lyrics_offset,
            ),
    ) { title, desc ->
        SettingSliderRow(
            title = title,
            subtitle = desc,
            value = settings.lyricsSyncOffsetMs.toFloat(),
            valueRange = -2_000f..2_000f,
            step = 100f,
            valueLabel = { raw ->
                val ms = raw.roundToInt()
                if (ms > 0) "+$ms ms" else "$ms ms"
            },
            onValueChange = { actions.onLyricsSyncOffsetChanged(it.roundToInt()) },
            onReset =
                if (settings.lyricsSyncOffsetMs != 0) {
                    { actions.onLyricsSyncOffsetChanged(0) }
                } else {
                    null
                },
        )
    }
}

@Composable
private fun MutableList<SettingEntry>.addLyricsDisplayToggleEntries(
    settings: Settings,
    actions: SettingsActions,
    context: SettingSectionContext,
) {
    addToggleEntry(
        context = context,
        id = "now_playing_lyrics_source_badge",
        text =
            SettingTextRes(
                title = Res.string.settings_lyrics_source_badge_title,
                description = Res.string.settings_lyrics_source_badge_desc,
                keywords = Res.string.settings_kw_lyrics_source_badge,
            ),
        checked = settings.lyricsShowSourceBadge,
        onCheckedChange = actions.onLyricsShowSourceBadgeToggle,
    )
    addToggleEntry(
        context = context,
        id = "now_playing_lyrics_instrumental_breaks",
        text =
            SettingTextRes(
                title = Res.string.settings_lyrics_instrumental_breaks_title,
                description = Res.string.settings_lyrics_instrumental_breaks_desc,
                keywords = Res.string.settings_kw_lyrics_instrumental_breaks,
            ),
        checked = settings.lyricsShowInstrumentalBreaks,
        onCheckedChange = actions.onLyricsShowInstrumentalBreaksToggle,
    )
    addToggleEntry(
        context = context,
        id = "now_playing_lyrics_compact_preview",
        text =
            SettingTextRes(
                title = Res.string.settings_lyrics_compact_preview_title,
                description = Res.string.settings_lyrics_compact_preview_desc,
                keywords = Res.string.settings_kw_lyrics_compact_preview,
            ),
        checked = settings.lyricsShowCompactPreviewLine,
        onCheckedChange = actions.onLyricsShowCompactPreviewLineToggle,
    )
}

@Composable
private fun MutableList<SettingEntry>.addLyricsAutoResumeEntries(
    settings: Settings,
    actions: SettingsActions,
    context: SettingSectionContext,
) {
    addEntry(
        context = context,
        id = "now_playing_lyrics_auto_resume",
        text =
            SettingTextRes(
                title = Res.string.settings_lyrics_auto_resume_title,
                description = Res.string.settings_lyrics_auto_resume_desc,
                keywords = Res.string.settings_kw_lyrics_auto_resume,
            ),
    ) { title, desc ->
        val labels = LyricsAutoResumeDelay.entries.associateWith { it.uiLabel() }
        SettingPresetWithCustomRow(
            title = title,
            subtitle = desc,
            options = LyricsAutoResumeDelay.entries,
            selected = settings.lyricsAutoResumeDelay,
            isCustomSelected = settings.lyricsAutoResumeDelay == LyricsAutoResumeDelay.CUSTOM,
            onSelect = actions.onLyricsAutoResumeDelaySelected,
            optionLabel = { labels.getValue(it) },
            customValue = settings.lyricsCustomAutoResumeSeconds.toFloat(),
            valueRange = 1f..30f,
            step = 1f,
            valueLabel = { "${it.roundToInt()}s" },
            onCustomValueChange = { actions.onLyricsCustomAutoResumeSecondsChanged(it.roundToInt()) },
            onResetCustom = { actions.onLyricsCustomAutoResumeSecondsChanged(4) },
        )
    }
    addEntry(
        context = context,
        id = "now_playing_lyrics_keep_sync_button",
        text =
            SettingTextRes(
                title = Res.string.settings_lyrics_keep_sync_button_title,
                description = Res.string.settings_lyrics_keep_sync_button_desc,
                keywords = Res.string.settings_kw_lyrics_keep_sync_button,
            ),
    ) { title, desc ->
        SettingToggleRow(
            title = title,
            subtitle = desc,
            checked = settings.lyricsKeepSyncButtonOnIdle,
            onCheckedChange = actions.onLyricsKeepSyncButtonOnIdleToggle,
            enabled = settings.lyricsAutoResumeDelay == LyricsAutoResumeDelay.OFF,
            disabledNote = stringResource(Res.string.settings_lyrics_keep_sync_button_disabled),
        )
    }
}

@Composable
private fun MutableList<SettingEntry>.addLyricsTranslationEntries(
    settings: Settings,
    actions: SettingsActions,
    context: SettingSectionContext,
) {
    addToggleEntry(
        context = context,
        id = "now_playing_lyrics_auto_translate",
        text =
            SettingTextRes(
                title = Res.string.settings_lyrics_auto_translate_title,
                description = Res.string.settings_lyrics_auto_translate_desc,
                keywords = Res.string.settings_kw_lyrics_auto_translate,
            ),
        checked = settings.lyricsAutoTranslate,
        onCheckedChange = actions.onLyricsAutoTranslateToggle,
    )
    addEntry(
        context = context,
        id = "now_playing_lyrics_target_language",
        text =
            SettingTextRes(
                title = Res.string.settings_lyrics_target_language_title,
                description = Res.string.settings_lyrics_target_language_desc,
                keywords = Res.string.settings_kw_lyrics_target_language,
            ),
    ) { title, desc ->
        val targetLangEnabled = settings.lyricsAutoTranslate
        SettingChoiceRow(
            title = title,
            subtitle = desc,
            enabled = targetLangEnabled,
            disabledNote = stringResource(Res.string.settings_lyrics_target_language_disabled),
        ) {
            SettingOptionGrid(
                options = SUPPORTED_LYRICS_LANGUAGES,
                isSelected = { (code, _) -> code == settings.lyricsDefaultTargetLanguage },
                onSelect = { (code, _) -> actions.onLyricsDefaultTargetLanguageSelected(code) },
                title = { (_, label) -> label },
                enabled = targetLangEnabled,
            )
        }
    }
}
