@file:Suppress(
    "FunctionNaming",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.settings.entries

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.AudioQuality
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.player.AudioOutputDevice
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.player_audio_output_default
import com.github.adriianh.melo.resources.player_audio_output_default_hint
import com.github.adriianh.melo.resources.settings_audio_output_desc
import com.github.adriianh.melo.resources.settings_audio_output_refresh
import com.github.adriianh.melo.resources.settings_audio_output_title
import com.github.adriianh.melo.resources.settings_audio_quality_desc
import com.github.adriianh.melo.resources.settings_audio_quality_disabled
import com.github.adriianh.melo.resources.settings_audio_quality_title
import com.github.adriianh.melo.resources.settings_autoplay_desc
import com.github.adriianh.melo.resources.settings_autoplay_title
import com.github.adriianh.melo.resources.settings_data_saver_desc
import com.github.adriianh.melo.resources.settings_data_saver_title
import com.github.adriianh.melo.resources.settings_kw_audio_output
import com.github.adriianh.melo.resources.settings_kw_audio_quality
import com.github.adriianh.melo.resources.settings_kw_autoplay
import com.github.adriianh.melo.resources.settings_kw_data_saver
import com.github.adriianh.melo.resources.settings_kw_resume_session
import com.github.adriianh.melo.resources.settings_kw_stop_on_close
import com.github.adriianh.melo.resources.settings_resume_session_desc
import com.github.adriianh.melo.resources.settings_resume_session_title
import com.github.adriianh.melo.resources.settings_section_playback
import com.github.adriianh.melo.resources.settings_stop_on_close_desc
import com.github.adriianh.melo.resources.settings_stop_on_close_title
import com.github.adriianh.melo.ui.i18n.uiHint
import com.github.adriianh.melo.ui.i18n.uiTitle
import com.github.adriianh.melo.ui.player.components.labelRes
import com.github.adriianh.melo.ui.settings.SettingActionButton
import com.github.adriianh.melo.ui.settings.SettingActionEmphasis
import com.github.adriianh.melo.ui.settings.SettingChoiceRow
import com.github.adriianh.melo.ui.settings.SettingEntry
import com.github.adriianh.melo.ui.settings.SettingOptionGrid
import com.github.adriianh.melo.ui.settings.SettingSectionContext
import com.github.adriianh.melo.ui.settings.SettingTextRes
import com.github.adriianh.melo.ui.settings.SettingsActions
import com.github.adriianh.melo.ui.settings.SettingsCategory
import com.github.adriianh.melo.ui.settings.addEntry
import com.github.adriianh.melo.ui.settings.addToggleEntry
import com.github.adriianh.melo.util.PlatformType
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun MutableList<SettingEntry>.addPlaybackEntries(
    settings: Settings,
    actions: SettingsActions,
    platformType: PlatformType,
    audioOutputs: List<AudioOutputDevice> = emptyList(),
    selectedAudioOutputId: String? = settings.preferredAudioOutputId,
    onRefreshAudioOutputs: () -> Unit = {},
    onSelectAudioOutput: (String?) -> Unit = {},
) {
    val context =
        SettingSectionContext(
            category = SettingsCategory.PLAYBACK,
            categoryTitle = stringResource(SettingsCategory.PLAYBACK.titleRes),
            section = stringResource(Res.string.settings_section_playback),
        )
    if (platformType == PlatformType.DESKTOP) {
        addAudioOutputEntry(
            context = context,
            audioOutputs = audioOutputs,
            selectedAudioOutputId = selectedAudioOutputId,
            onRefreshAudioOutputs = onRefreshAudioOutputs,
            onSelectAudioOutput = onSelectAudioOutput,
        )
    }
    addPlaybackQualityEntries(settings = settings, actions = actions, context = context)
    addPlaybackSessionEntries(
        settings = settings,
        actions = actions,
        platformType = platformType,
        context = context,
    )
}

@Composable
private fun MutableList<SettingEntry>.addAudioOutputEntry(
    context: SettingSectionContext,
    audioOutputs: List<AudioOutputDevice>,
    selectedAudioOutputId: String?,
    onRefreshAudioOutputs: () -> Unit,
    onSelectAudioOutput: (String?) -> Unit,
) {
    val systemDefaultLabel = stringResource(Res.string.player_audio_output_default)
    addEntry(
        context = context,
        id = "playback_audio_output",
        text =
            SettingTextRes(
                title = Res.string.settings_audio_output_title,
                description = Res.string.settings_audio_output_desc,
                keywords = Res.string.settings_kw_audio_output,
            ),
    ) { title, desc ->
        val defaultHint = stringResource(Res.string.player_audio_output_default_hint)
        val deviceHints = audioOutputs.associate { it.id to stringResource(it.kind.labelRes()) }
        val options: List<Pair<String?, String>> =
            listOf(null to systemDefaultLabel) + audioOutputs.map { it.id to it.name }
        SettingChoiceRow(title = title, subtitle = desc) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SettingOptionGrid(
                    options = options,
                    isSelected = { (id, _) -> id == selectedAudioOutputId },
                    onSelect = { (id, _) -> onSelectAudioOutput(id) },
                    title = { (_, label) -> label },
                    hint = { (id, _) -> if (id == null) defaultHint else deviceHints[id] },
                )
                SettingActionButton(
                    text = stringResource(Res.string.settings_audio_output_refresh),
                    onClick = onRefreshAudioOutputs,
                    emphasis = SettingActionEmphasis.SECONDARY,
                    icon = Icons.Default.Refresh,
                )
            }
        }
    }
}

@Composable
private fun MutableList<SettingEntry>.addPlaybackQualityEntries(
    settings: Settings,
    actions: SettingsActions,
    context: SettingSectionContext,
) {
    addToggleEntry(
        context = context,
        id = "playback_data_saver",
        text =
            SettingTextRes(
                title = Res.string.settings_data_saver_title,
                description = Res.string.settings_data_saver_desc,
                keywords = Res.string.settings_kw_data_saver,
            ),
        checked = settings.dataSaver,
        onCheckedChange = actions.onDataSaverToggle,
    )
    addEntry(
        context = context,
        id = "playback_audio_quality",
        text =
            SettingTextRes(
                title = Res.string.settings_audio_quality_title,
                description = Res.string.settings_audio_quality_desc,
                keywords = Res.string.settings_kw_audio_quality,
            ),
    ) { title, desc ->
        val streamingQualityEnabled = !settings.dataSaver
        SettingChoiceRow(
            title = title,
            subtitle = desc,
            enabled = streamingQualityEnabled,
            disabledNote = stringResource(Res.string.settings_audio_quality_disabled),
        ) {
            val audioQualityTitles = AudioQuality.entries.associateWith { it.uiTitle() }
            val audioQualityHints = AudioQuality.entries.associateWith { it.uiHint() }
            SettingOptionGrid(
                options = AudioQuality.entries,
                isSelected = { it == settings.audioQuality },
                onSelect = actions.onAudioQualitySelected,
                title = { audioQualityTitles.getValue(it) },
                hint = { audioQualityHints.getValue(it) },
                enabled = streamingQualityEnabled,
            )
        }
    }
}

@Composable
private fun MutableList<SettingEntry>.addPlaybackSessionEntries(
    settings: Settings,
    actions: SettingsActions,
    platformType: PlatformType,
    context: SettingSectionContext,
) {
    addToggleEntry(
        context = context,
        id = "playback_autoplay",
        text =
            SettingTextRes(
                title = Res.string.settings_autoplay_title,
                description = Res.string.settings_autoplay_desc,
                keywords = Res.string.settings_kw_autoplay,
            ),
        checked = settings.autoplay,
        onCheckedChange = actions.onAutoplayToggle,
    )
    addToggleEntry(
        context = context,
        id = "playback_resume_last_session",
        text =
            SettingTextRes(
                title = Res.string.settings_resume_session_title,
                description = Res.string.settings_resume_session_desc,
                keywords = Res.string.settings_kw_resume_session,
            ),
        checked = settings.resumeLastActiveSession,
        onCheckedChange = actions.onResumeLastActiveSessionToggle,
    )
    addToggleEntry(
        context = context,
        id = "playback_stop_on_task_removal",
        text =
            SettingTextRes(
                title = Res.string.settings_stop_on_close_title,
                description = Res.string.settings_stop_on_close_desc,
                keywords = Res.string.settings_kw_stop_on_close,
            ),
        checked = settings.stopPlaybackOnTaskRemoval,
        onCheckedChange = actions.onStopPlaybackOnTaskRemovalToggle,
        visible = platformType == PlatformType.ANDROID,
    )
}
