@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.player.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.ArtworkCornerStyle
import com.github.adriianh.core.domain.player.AudioOutputDevice
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.player_lyrics_unavailable
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.MeloWindowSizeClass
import com.github.adriianh.melo.util.PlayerProgressState
import com.github.adriianh.melo.util.PlayerUiState
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun NowPlayingFullscreenContent(
    state: PlayerUiState,
    positionMs: Long,
    progressFlow: StateFlow<PlayerProgressState>?,
    volume: Float,
    activeAccent: Color,
    sizeClass: MeloWindowSizeClass,
    isDesktop: Boolean,
    reducedMotion: Boolean,
    showLyrics: Boolean,
    showQueue: Boolean,
    controlsVisible: Boolean,
    actions: FullscreenPlayerActions,
    queueSidePanelContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    artworkCornerRadiusDp: Int = ArtworkCornerStyle.ROUNDED.radiusDp,
    showRemainingTime: Boolean = false,
    audioOutputs: List<AudioOutputDevice> = emptyList(),
    selectedAudioOutputId: String? = null,
    lyricsConfig: NowPlayingLyricsConfig = NowPlayingLyricsConfig(),
) {
    val isIdleHidden = !controlsVisible
    val chromeAlpha by animateFloatAsState(
        targetValue = if (!isIdleHidden) 1f else 0f,
        animationSpec =
            tween(
                durationMillis =
                    when {
                        reducedMotion -> 0
                        !isIdleHidden -> 220
                        else -> 650
                    },
                easing = FastOutSlowInEasing,
            ),
        label = "FullscreenChromeAlpha",
    )

    when {
        sizeClass.isExpandedOrMediumLandscape -> {
            ExpandedNowPlayingLayout(
                state = state,
                positionMs = positionMs,
                progressFlow = progressFlow,
                volume = volume,
                activeAccent = activeAccent,
                isDesktop = isDesktop,
                reducedMotion = reducedMotion,
                showLyrics = showLyrics,
                showQueue = showQueue,
                isIdleHidden = isIdleHidden,
                chromeAlpha = chromeAlpha,
                actions = actions,
                queueSidePanelContent = queueSidePanelContent,
                artworkCornerRadiusDp = artworkCornerRadiusDp,
                showRemainingTime = showRemainingTime,
                audioOutputs = audioOutputs,
                selectedAudioOutputId = selectedAudioOutputId,
                lyricsConfig = lyricsConfig,
                modifier = modifier,
            )
        }

        sizeClass.isMediumPortrait -> {
            MediumPortraitNowPlayingLayout(
                state = state,
                positionMs = positionMs,
                progressFlow = progressFlow,
                activeAccent = activeAccent,
                reducedMotion = reducedMotion,
                showLyrics = showLyrics,
                showQueue = showQueue,
                chromeAlpha = chromeAlpha,
                actions = actions,
                artworkCornerRadiusDp = artworkCornerRadiusDp,
                showRemainingTime = showRemainingTime,
                audioOutputs = audioOutputs,
                selectedAudioOutputId = selectedAudioOutputId,
                lyricsConfig = lyricsConfig,
                modifier = modifier,
            )
        }

        else -> {
            CompactNowPlayingLayout(
                state = state,
                positionMs = positionMs,
                progressFlow = progressFlow,
                activeAccent = activeAccent,
                reducedMotion = reducedMotion,
                showLyrics = showLyrics,
                showQueue = showQueue,
                isIdleHidden = isIdleHidden,
                chromeAlpha = chromeAlpha,
                actions = actions,
                artworkCornerRadiusDp = artworkCornerRadiusDp,
                showRemainingTime = showRemainingTime,
                audioOutputs = audioOutputs,
                selectedAudioOutputId = selectedAudioOutputId,
                lyricsConfig = lyricsConfig,
                modifier = modifier,
            )
        }
    }
}

@Composable
internal fun StackedBottomControls(
    state: PlayerUiState,
    progressFlow: StateFlow<PlayerProgressState>?,
    activeAccent: Color,
    hasLyrics: Boolean,
    isLyricsActive: Boolean,
    isQueueActive: Boolean,
    showRemainingTime: Boolean,
    audioOutputs: List<AudioOutputDevice>,
    selectedAudioOutputId: String?,
    actions: FullscreenPlayerActions,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        PlayerSlider(
            state = state,
            activeAccent = activeAccent,
            onSeekTo = actions.onSeekTo,
            progressState = progressFlow,
            timeLabelColor = MeloColors.textSecondary,
            inactiveTrackColor = MeloColors.textPrimary.copy(alpha = 0.22f),
            showRemainingTime = showRemainingTime,
            onToggleShowRemainingTime = actions.onToggleShowRemainingTime,
        )

        Spacer(modifier = Modifier.height(6.dp))

        PlayerTransportControls(
            isPlaying = state.isPlaying,
            isBuffering = state.isBuffering,
            shuffleEnabled = state.shuffleEnabled,
            repeatMode = state.repeatMode,
            hasPrevious = state.hasPrevious,
            hasNext = state.hasNext,
            activeAccent = activeAccent,
            onToggleShuffle = actions.onToggleShuffle,
            onPlayPrevious = actions.onPlayPrevious,
            onTogglePlayPause = actions.onTogglePlayPause,
            onPlayNext = actions.onPlayNext,
            onToggleRepeat = actions.onToggleRepeat,
            playButtonSize = 64.dp,
            primaryIconTint = MeloColors.textPrimary,
            mutedIconTint = MeloColors.textSecondary,
        )

        Spacer(modifier = Modifier.height(6.dp))

        CompactUtilityRow(
            hasLyrics = hasLyrics,
            isLyricsActive = isLyricsActive,
            isQueueActive = isQueueActive,
            showTranslation = state.showTranslation,
            isTranslating = state.isTranslating,
            targetLanguage = state.targetLanguage,
            activeAccent = activeAccent,
            onToggleLyrics = actions.onToggleLyrics,
            onToggleTranslation = actions.onToggleTranslation,
            onSelectLanguage = actions.onSelectLanguage,
            onToggleQueue = actions.onToggleQueue,
            audioOutputs = audioOutputs,
            selectedAudioOutputId = selectedAudioOutputId,
            onRefreshAudioOutputs = actions.onRefreshAudioOutputs,
            onSelectAudioOutput = actions.onSelectAudioOutput,
        )

        if (!hasLyrics && !state.isLyricsLoading) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(Res.string.player_lyrics_unavailable),
                style = MeloType.labelSmall,
                color = MeloColors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}
