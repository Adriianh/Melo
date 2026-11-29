@file:Suppress(
    "FunctionNaming",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.settings.entries

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.github.adriianh.core.domain.model.ArtworkCornerStyle
import com.github.adriianh.core.domain.model.FullscreenIdleHideDelay
import com.github.adriianh.core.domain.model.NowPlayingBackdropScrim
import com.github.adriianh.core.domain.model.NowPlayingBlurIntensity
import com.github.adriianh.core.domain.model.NowPlayingInitialPanel
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.settings_artwork_corners_desc
import com.github.adriianh.melo.resources.settings_artwork_corners_title
import com.github.adriianh.melo.resources.settings_backdrop_scrim_desc
import com.github.adriianh.melo.resources.settings_backdrop_scrim_disabled
import com.github.adriianh.melo.resources.settings_backdrop_scrim_title
import com.github.adriianh.melo.resources.settings_blur_intensity_desc
import com.github.adriianh.melo.resources.settings_blur_intensity_title
import com.github.adriianh.melo.resources.settings_idle_hide_desc
import com.github.adriianh.melo.resources.settings_idle_hide_title
import com.github.adriianh.melo.resources.settings_initial_panel_desc
import com.github.adriianh.melo.resources.settings_initial_panel_title
import com.github.adriianh.melo.resources.settings_keep_screen_on_desc
import com.github.adriianh.melo.resources.settings_keep_screen_on_title
import com.github.adriianh.melo.resources.settings_kw_artwork_corners
import com.github.adriianh.melo.resources.settings_kw_backdrop_scrim
import com.github.adriianh.melo.resources.settings_kw_blur_intensity
import com.github.adriianh.melo.resources.settings_kw_idle_hide
import com.github.adriianh.melo.resources.settings_kw_initial_panel
import com.github.adriianh.melo.resources.settings_kw_keep_screen_on
import com.github.adriianh.melo.resources.settings_kw_reset_now_playing
import com.github.adriianh.melo.resources.settings_kw_show_remaining_time
import com.github.adriianh.melo.resources.settings_reset_now_playing_action
import com.github.adriianh.melo.resources.settings_reset_now_playing_confirm_message
import com.github.adriianh.melo.resources.settings_reset_now_playing_confirm_title
import com.github.adriianh.melo.resources.settings_reset_now_playing_desc
import com.github.adriianh.melo.resources.settings_reset_now_playing_title
import com.github.adriianh.melo.resources.settings_section_now_playing_backdrop
import com.github.adriianh.melo.resources.settings_section_now_playing_reset
import com.github.adriianh.melo.resources.settings_show_remaining_time_desc
import com.github.adriianh.melo.resources.settings_show_remaining_time_title
import com.github.adriianh.melo.ui.components.controls.SegmentedControl
import com.github.adriianh.melo.ui.i18n.uiLabel
import com.github.adriianh.melo.ui.settings.SettingActionButton
import com.github.adriianh.melo.ui.settings.SettingActionEmphasis
import com.github.adriianh.melo.ui.settings.SettingActionRow
import com.github.adriianh.melo.ui.settings.SettingEntry
import com.github.adriianh.melo.ui.settings.SettingInlineChoiceRow
import com.github.adriianh.melo.ui.settings.SettingPresetWithCustomRow
import com.github.adriianh.melo.ui.settings.SettingSectionContext
import com.github.adriianh.melo.ui.settings.SettingTextRes
import com.github.adriianh.melo.ui.settings.SettingsActions
import com.github.adriianh.melo.ui.settings.SettingsCategory
import com.github.adriianh.melo.ui.settings.SettingsConfirmDialog
import com.github.adriianh.melo.ui.settings.addEntry
import com.github.adriianh.melo.ui.settings.addToggleEntry
import com.github.adriianh.melo.util.PlatformType
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@Composable
internal fun MutableList<SettingEntry>.addNowPlayingEntries(
    settings: Settings,
    actions: SettingsActions,
    platformType: PlatformType,
) {
    val categoryTitle = stringResource(SettingsCategory.NOW_PLAYING.titleRes)
    val backdropContext =
        SettingSectionContext(
            category = SettingsCategory.NOW_PLAYING,
            categoryTitle = categoryTitle,
            section = stringResource(Res.string.settings_section_now_playing_backdrop),
        )
    addNowPlayingBlurEntries(settings = settings, actions = actions, context = backdropContext)
    addNowPlayingArtworkAndPanelEntries(settings = settings, actions = actions, context = backdropContext)
    addNowPlayingDisplayEntries(
        settings = settings,
        actions = actions,
        platformType = platformType,
        context = backdropContext,
    )
    addLyricsAppearanceEntries(
        settings = settings,
        actions = actions,
        categoryTitle = categoryTitle,
    )
    addLyricsBehaviorEntries(
        settings = settings,
        actions = actions,
        categoryTitle = categoryTitle,
    )
    if (platformType == PlatformType.DESKTOP) {
        addDockedPanelEntries(
            settings = settings,
            actions = actions,
            categoryTitle = categoryTitle,
        )
    }
    addNowPlayingResetEntry(
        actions = actions,
        categoryTitle = categoryTitle,
    )
}

@Composable
private fun MutableList<SettingEntry>.addNowPlayingBlurEntries(
    settings: Settings,
    actions: SettingsActions,
    context: SettingSectionContext,
) {
    val effectiveBlurIntensity =
        if (!settings.nowPlayingBlur || settings.nowPlayingBlurIntensity == NowPlayingBlurIntensity.OFF) {
            NowPlayingBlurIntensity.OFF
        } else {
            settings.nowPlayingBlurIntensity
        }
    val isNowPlayingBlurEnabled = effectiveBlurIntensity != NowPlayingBlurIntensity.OFF

    addEntry(
        context = context,
        id = "now_playing_blur_intensity",
        text =
            SettingTextRes(
                title = Res.string.settings_blur_intensity_title,
                description = Res.string.settings_blur_intensity_desc,
                keywords = Res.string.settings_kw_blur_intensity,
            ),
    ) { title, desc ->
        SettingInlineChoiceRow(title = title, subtitle = desc) { isInline ->
            val blurLabels = NowPlayingBlurIntensity.entries.associateWith { it.uiLabel() }
            SegmentedControl(
                options = NowPlayingBlurIntensity.entries,
                selected = effectiveBlurIntensity,
                onSelect = actions.onNowPlayingBlurIntensitySelected,
                label = { blurLabels.getValue(it) },
                fillMaxWidth = !isInline,
            )
        }
    }
    addEntry(
        context = context,
        id = "now_playing_backdrop_scrim",
        text =
            SettingTextRes(
                title = Res.string.settings_backdrop_scrim_title,
                description = Res.string.settings_backdrop_scrim_desc,
                keywords = Res.string.settings_kw_backdrop_scrim,
            ),
    ) { title, desc ->
        SettingInlineChoiceRow(
            title = title,
            subtitle = desc,
            enabled = isNowPlayingBlurEnabled,
            disabledNote = stringResource(Res.string.settings_backdrop_scrim_disabled),
        ) { isInline ->
            val scrimLabels = NowPlayingBackdropScrim.entries.associateWith { it.uiLabel() }
            SegmentedControl(
                options = NowPlayingBackdropScrim.entries,
                selected = settings.nowPlayingBackdropScrim,
                onSelect = { scrim ->
                    if (isNowPlayingBlurEnabled) {
                        actions.onNowPlayingBackdropScrimSelected(scrim)
                    }
                },
                label = { scrimLabels.getValue(it) },
                fillMaxWidth = !isInline,
            )
        }
    }
}

@Composable
private fun MutableList<SettingEntry>.addNowPlayingArtworkAndPanelEntries(
    settings: Settings,
    actions: SettingsActions,
    context: SettingSectionContext,
) {
    addEntry(
        context = context,
        id = "now_playing_artwork_corners",
        text =
            SettingTextRes(
                title = Res.string.settings_artwork_corners_title,
                description = Res.string.settings_artwork_corners_desc,
                keywords = Res.string.settings_kw_artwork_corners,
            ),
    ) { title, desc ->
        val labels = ArtworkCornerStyle.entries.associateWith { it.uiLabel() }
        SettingPresetWithCustomRow(
            title = title,
            subtitle = desc,
            options = ArtworkCornerStyle.entries,
            selected = settings.artworkCornerStyle,
            isCustomSelected = settings.artworkCornerStyle == ArtworkCornerStyle.CUSTOM,
            onSelect = actions.onArtworkCornerStyleSelected,
            optionLabel = { labels.getValue(it) },
            customValue = settings.artworkCustomCornerRadiusDp.toFloat(),
            valueRange = 0f..36f,
            step = 2f,
            valueLabel = { "${it.roundToInt()} dp" },
            onCustomValueChange = { actions.onArtworkCustomCornerRadiusChanged(it.roundToInt()) },
            onResetCustom = { actions.onArtworkCustomCornerRadiusChanged(ArtworkCornerStyle.ROUNDED.radiusDp) },
        )
    }
    addEntry(
        context = context,
        id = "now_playing_initial_panel",
        text =
            SettingTextRes(
                title = Res.string.settings_initial_panel_title,
                description = Res.string.settings_initial_panel_desc,
                keywords = Res.string.settings_kw_initial_panel,
            ),
    ) { title, desc ->
        SettingInlineChoiceRow(title = title, subtitle = desc) { isInline ->
            val labels = NowPlayingInitialPanel.entries.associateWith { it.uiLabel() }
            SegmentedControl(
                options = NowPlayingInitialPanel.entries,
                selected = settings.nowPlayingInitialPanel,
                onSelect = actions.onNowPlayingInitialPanelSelected,
                label = { labels.getValue(it) },
                fillMaxWidth = !isInline,
            )
        }
    }
}

@Composable
private fun MutableList<SettingEntry>.addNowPlayingDisplayEntries(
    settings: Settings,
    actions: SettingsActions,
    platformType: PlatformType,
    context: SettingSectionContext,
) {
    addToggleEntry(
        context = context,
        id = "now_playing_show_remaining_time",
        text =
            SettingTextRes(
                title = Res.string.settings_show_remaining_time_title,
                description = Res.string.settings_show_remaining_time_desc,
                keywords = Res.string.settings_kw_show_remaining_time,
            ),
        checked = settings.playerShowRemainingTime,
        onCheckedChange = actions.onPlayerShowRemainingTimeToggle,
    )
    addEntry(
        context = context,
        id = "now_playing_fullscreen_idle_hide",
        text =
            SettingTextRes(
                title = Res.string.settings_idle_hide_title,
                description = Res.string.settings_idle_hide_desc,
                keywords = Res.string.settings_kw_idle_hide,
            ),
    ) { title, desc ->
        val labels = FullscreenIdleHideDelay.entries.associateWith { it.uiLabel() }
        SettingPresetWithCustomRow(
            title = title,
            subtitle = desc,
            options = FullscreenIdleHideDelay.entries,
            selected = settings.fullscreenIdleHideDelay,
            isCustomSelected = settings.fullscreenIdleHideDelay == FullscreenIdleHideDelay.CUSTOM,
            onSelect = actions.onFullscreenIdleHideDelaySelected,
            optionLabel = { labels.getValue(it) },
            customValue = settings.fullscreenCustomIdleHideSeconds.toFloat(),
            valueRange = 1f..30f,
            step = 1f,
            valueLabel = { "${it.roundToInt()}s" },
            onCustomValueChange = { actions.onFullscreenCustomIdleHideSecondsChanged(it.roundToInt()) },
            onResetCustom = { actions.onFullscreenCustomIdleHideSecondsChanged(4) },
        )
    }
    if (platformType == PlatformType.ANDROID) {
        addToggleEntry(
            context = context,
            id = "now_playing_keep_screen_on",
            text =
                SettingTextRes(
                    title = Res.string.settings_keep_screen_on_title,
                    description = Res.string.settings_keep_screen_on_desc,
                    keywords = Res.string.settings_kw_keep_screen_on,
                ),
            checked = settings.nowPlayingKeepScreenOn,
            onCheckedChange = actions.onNowPlayingKeepScreenOnToggle,
        )
    }
}

@Composable
private fun MutableList<SettingEntry>.addNowPlayingResetEntry(
    actions: SettingsActions,
    categoryTitle: String,
) {
    val resetContext =
        SettingSectionContext(
            category = SettingsCategory.NOW_PLAYING,
            categoryTitle = categoryTitle,
            section = stringResource(Res.string.settings_section_now_playing_reset),
        )
    addEntry(
        context = resetContext,
        id = "now_playing_reset_defaults",
        text =
            SettingTextRes(
                title = Res.string.settings_reset_now_playing_title,
                description = Res.string.settings_reset_now_playing_desc,
                keywords = Res.string.settings_kw_reset_now_playing,
            ),
    ) { title, desc ->
        var confirmReset by rememberSaveable { mutableStateOf(false) }
        SettingActionRow(title = title, subtitle = desc) {
            SettingActionButton(
                text = stringResource(Res.string.settings_reset_now_playing_action),
                onClick = { confirmReset = true },
                emphasis = SettingActionEmphasis.DESTRUCTIVE,
                icon = Icons.Default.RestartAlt,
                modifier = Modifier.actionWidth(),
            )
        }
        if (confirmReset) {
            SettingsConfirmDialog(
                title = stringResource(Res.string.settings_reset_now_playing_confirm_title),
                message = stringResource(Res.string.settings_reset_now_playing_confirm_message),
                confirmText = stringResource(Res.string.settings_reset_now_playing_action),
                icon = Icons.Default.RestartAlt,
                onConfirm = {
                    confirmReset = false
                    actions.onResetNowPlayingDefaults()
                },
                onDismiss = { confirmReset = false },
            )
        }
    }
}
