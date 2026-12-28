@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.player.RepeatMode
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_expand_fullscreen
import com.github.adriianh.melo.resources.a11y_mute
import com.github.adriianh.melo.resources.a11y_next
import com.github.adriianh.melo.resources.a11y_open_player
import com.github.adriianh.melo.resources.a11y_panel_lyrics
import com.github.adriianh.melo.resources.a11y_panel_queue
import com.github.adriianh.melo.resources.a11y_pause
import com.github.adriianh.melo.resources.a11y_play
import com.github.adriianh.melo.resources.a11y_playback_paused
import com.github.adriianh.melo.resources.a11y_playback_playing
import com.github.adriianh.melo.resources.a11y_playback_progress_of
import com.github.adriianh.melo.resources.a11y_previous
import com.github.adriianh.melo.resources.a11y_repeat
import com.github.adriianh.melo.resources.a11y_shuffle
import com.github.adriianh.melo.resources.a11y_unmute
import com.github.adriianh.melo.theme.LocalAppearanceState
import com.github.adriianh.melo.ui.components.controls.AnimatedEqualizerBars
import com.github.adriianh.melo.ui.components.controls.MeloSlider
import com.github.adriianh.melo.ui.player.PlayerViewModel
import com.github.adriianh.melo.ui.player.components.AudioOutputSelectorButton
import com.github.adriianh.melo.util.LocalWindowActivity
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.PlayerUiState
import com.github.adriianh.melo.util.formatTime
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.abs
import kotlin.time.Duration.Companion.milliseconds

private val DesktopPlayerBarMediumFullTransportMinWidth = 600.dp
private val DesktopPlayerBarMediumAudioOutputMinWidth = 640.dp

@Composable
internal fun DesktopPlayerBar(
    onOpenNowPlaying: () -> Unit = {},
    onToggleLyrics: () -> Unit = {},
    onToggleQueue: () -> Unit = {},
    onToggleDockedPane: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: PlayerViewModel = koinViewModel(),
) {
    val state by viewModel.stableUiState.collectAsState()
    val activeAccent by rememberAnimatedPlayerAccent(state)

    if (!state.hasTrack) return

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(bottom = 0.dp),
    ) {
        val barWidth = maxWidth
        val layoutTier = resolveDesktopPlayerBarLayoutTier(barWidth)
        val horizontalPadding =
            when (layoutTier) {
                DesktopPlayerBarLayoutTier.COMPACT -> 10.dp
                DesktopPlayerBarLayoutTier.MEDIUM -> 12.dp
                DesktopPlayerBarLayoutTier.EXPANDED -> 16.dp
            }

        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .shadow(8.dp, RoundedCornerShape(14.dp))
                    .clip(RoundedCornerShape(14.dp))
                    .background(MeloColors.playerBarFill)
                    .border(0.5.dp, MeloColors.playerBarBorder, RoundedCornerShape(14.dp)),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding, vertical = 6.dp),
                horizontalArrangement =
                    if (layoutTier == DesktopPlayerBarLayoutTier.EXPANDED) {
                        Arrangement.Start
                    } else {
                        Arrangement.spacedBy(8.dp)
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when (layoutTier) {
                    DesktopPlayerBarLayoutTier.EXPANDED -> {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            PlaybackTrackInfo(
                                state = state,
                                activeAccent = activeAccent,
                                artworkSize = 52.dp,
                                modifier =
                                    Modifier
                                        .widthIn(max = 240.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(onClick = onToggleDockedPane)
                                        .padding(4.dp),
                            )
                        }

                        DesktopPlayerTransportControls(
                            state = state,
                            activeAccent = activeAccent,
                            showSecondaryControls = true,
                            itemSpacing = 8.dp,
                            viewModel = viewModel,
                            modifier = Modifier.wrapContentWidth().padding(horizontal = 6.dp),
                        )

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            DesktopPlayerUtilityActions(
                                activeAccent = activeAccent,
                                viewModel = viewModel,
                                allowExpandableVolumeSlider = true,
                                showAudioOutput = true,
                                showPanelShortcuts = true,
                                itemSpacing = 8.dp,
                                buttonSize = 34.dp,
                                onToggleLyrics = onToggleLyrics,
                                onToggleQueue = onToggleQueue,
                                onOpenNowPlaying = onOpenNowPlaying,
                            )
                        }
                    }

                    DesktopPlayerBarLayoutTier.MEDIUM -> {
                        PlaybackTrackInfo(
                            state = state,
                            activeAccent = activeAccent,
                            artworkSize = 44.dp,
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onToggleDockedPane)
                                    .padding(4.dp),
                        )

                        DesktopPlayerTransportControls(
                            state = state,
                            activeAccent = activeAccent,
                            showSecondaryControls = barWidth >= DesktopPlayerBarMediumFullTransportMinWidth,
                            itemSpacing = 4.dp,
                            viewModel = viewModel,
                            modifier = Modifier.wrapContentWidth(),
                        )

                        DesktopPlayerUtilityActions(
                            activeAccent = activeAccent,
                            viewModel = viewModel,
                            allowExpandableVolumeSlider = false,
                            showAudioOutput = barWidth >= DesktopPlayerBarMediumAudioOutputMinWidth,
                            showPanelShortcuts = true,
                            itemSpacing = 2.dp,
                            buttonSize = 32.dp,
                            onToggleLyrics = onToggleLyrics,
                            onToggleQueue = onToggleQueue,
                            onOpenNowPlaying = onOpenNowPlaying,
                            modifier = Modifier.wrapContentWidth(),
                        )
                    }

                    DesktopPlayerBarLayoutTier.COMPACT -> {
                        PlaybackTrackInfo(
                            state = state,
                            activeAccent = activeAccent,
                            artworkSize = 40.dp,
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onToggleDockedPane)
                                    .padding(4.dp),
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.wrapContentWidth(),
                        ) {
                            DesktopPlayerTransportControls(
                                state = state,
                                activeAccent = activeAccent,
                                showSecondaryControls = false,
                                itemSpacing = 2.dp,
                                viewModel = viewModel,
                            )
                            IconButton(
                                onClick = onOpenNowPlaying,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    Icons.Default.OpenInFull,
                                    contentDescription = stringResource(Res.string.a11y_expand_fullscreen),
                                    tint = MeloColors.textMuted,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        IsolatedPlayerProgressBar(
            viewModel = viewModel,
            accentColor = activeAccent,
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth(),
            lineCenterY = 10.5.dp,
            containerHeight = 21.dp,
        )
    }
}

@Composable
private fun DesktopPlayerTransportControls(
    state: PlayerUiState,
    activeAccent: Color,
    showSecondaryControls: Boolean,
    itemSpacing: Dp,
    viewModel: PlayerViewModel,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(itemSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showSecondaryControls) {
            IconButton(onClick = viewModel::toggleShuffle, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Default.Shuffle,
                    contentDescription = stringResource(Res.string.a11y_shuffle),
                    tint = if (state.shuffleEnabled) activeAccent else MeloColors.textMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        IconButton(
            onClick = viewModel::playPrevious,
            enabled = state.hasPrevious,
            modifier = Modifier.size(34.dp),
        ) {
            Icon(
                Icons.Default.SkipPrevious,
                contentDescription = stringResource(Res.string.a11y_previous),
                tint = if (state.hasPrevious) MeloColors.textPrimary else MeloColors.textMuted.copy(alpha = 0.4f),
                modifier = Modifier.size(22.dp),
            )
        }
        DesktopTransportPlayPauseButton(
            isPlaying = state.isPlaying,
            isBuffering = state.isBuffering,
            activeAccent = activeAccent,
            onClick = viewModel::togglePlayPause,
        )
        IconButton(
            onClick = viewModel::playNext,
            enabled = state.hasNext,
            modifier = Modifier.size(34.dp),
        ) {
            Icon(
                Icons.Default.SkipNext,
                contentDescription = stringResource(Res.string.a11y_next),
                tint = if (state.hasNext) MeloColors.textPrimary else MeloColors.textMuted.copy(alpha = 0.4f),
                modifier = Modifier.size(22.dp),
            )
        }
        if (showSecondaryControls) {
            IconButton(onClick = viewModel::toggleRepeat, modifier = Modifier.size(32.dp)) {
                val icon = if (state.repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat
                val tint = if (state.repeatMode == RepeatMode.NONE) MeloColors.textMuted else activeAccent
                Icon(
                    icon,
                    contentDescription = stringResource(Res.string.a11y_repeat),
                    tint = tint,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun DesktopTransportPlayPauseButton(
    isPlaying: Boolean,
    isBuffering: Boolean,
    activeAccent: Color,
    onClick: () -> Unit,
) {
    FilledIconButton(
        onClick = onClick,
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = activeAccent),
        modifier = Modifier.size(38.dp),
    ) {
        if (isBuffering) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = Color.White,
                strokeWidth = 2.dp,
            )
        } else {
            Icon(
                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription =
                    stringResource(if (isPlaying) Res.string.a11y_pause else Res.string.a11y_play),
                tint = Color.White,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun DesktopPlayerUtilityActions(
    activeAccent: Color,
    viewModel: PlayerViewModel,
    allowExpandableVolumeSlider: Boolean,
    showAudioOutput: Boolean,
    showPanelShortcuts: Boolean,
    itemSpacing: Dp,
    buttonSize: Dp,
    onToggleLyrics: () -> Unit,
    onToggleQueue: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(itemSpacing, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DesktopPlayerVolumeControl(
            activeAccent = activeAccent,
            viewModel = viewModel,
            allowExpandableSlider = allowExpandableVolumeSlider,
            buttonSize = buttonSize,
        )

        if (showAudioOutput) {
            val audioOutputs by viewModel.availableAudioOutputs.collectAsState()
            val selectedAudioOutputId by viewModel.selectedAudioOutputId.collectAsState()
            if (audioOutputs.isNotEmpty()) {
                AudioOutputSelectorButton(
                    devices = audioOutputs,
                    selectedDeviceId = selectedAudioOutputId,
                    activeAccent = activeAccent,
                    onRefresh = viewModel::refreshAudioOutputs,
                    onSelect = viewModel::selectAudioOutput,
                    tint = MeloColors.textMuted,
                    buttonSize = buttonSize,
                    iconSize = 19.dp,
                )
            }
        }

        if (showPanelShortcuts) {
            IconButton(onClick = onToggleLyrics, modifier = Modifier.size(buttonSize)) {
                Icon(
                    Icons.Outlined.Mic,
                    contentDescription = stringResource(Res.string.a11y_panel_lyrics),
                    tint = MeloColors.textMuted,
                    modifier = Modifier.size(19.dp),
                )
            }
            IconButton(onClick = onToggleQueue, modifier = Modifier.size(buttonSize)) {
                Icon(
                    Icons.AutoMirrored.Filled.QueueMusic,
                    contentDescription = stringResource(Res.string.a11y_panel_queue),
                    tint = MeloColors.textMuted,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
        IconButton(onClick = onOpenNowPlaying, modifier = Modifier.size(buttonSize)) {
            Icon(
                Icons.Default.OpenInFull,
                contentDescription = stringResource(Res.string.a11y_expand_fullscreen),
                tint = MeloColors.textMuted,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Suppress("LongMethod")
@Composable
private fun DesktopPlayerVolumeControl(
    activeAccent: Color,
    viewModel: PlayerViewModel,
    allowExpandableSlider: Boolean,
    buttonSize: Dp,
) {
    val volume by viewModel.volume.collectAsState()
    val volumeIcon =
        when {
            volume <= 0.01f -> Icons.AutoMirrored.Filled.VolumeOff
            volume < 0.5f -> Icons.AutoMirrored.Filled.VolumeDown
            else -> Icons.AutoMirrored.Filled.VolumeUp
        }
    var isVolumeHovered by remember { mutableStateOf(false) }
    var isVolumeSliderActive by remember { mutableStateOf(false) }
    var collapseJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val isVolumeExpanded = allowExpandableSlider && (isVolumeHovered || isVolumeSliderActive)

    Row(
        modifier =
            if (allowExpandableSlider) {
                Modifier.pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            when (event.type) {
                                PointerEventType.Enter, PointerEventType.Move -> {
                                    collapseJob?.cancel()
                                    isVolumeHovered = true
                                }

                                PointerEventType.Exit -> {
                                    collapseJob?.cancel()
                                    collapseJob =
                                        scope.launch {
                                            delay(200.milliseconds)
                                            isVolumeHovered = false
                                        }
                                }
                            }
                        }
                    }
                }
            } else {
                Modifier
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = viewModel::toggleMute, modifier = Modifier.size(buttonSize)) {
            Icon(
                imageVector = volumeIcon,
                contentDescription =
                    stringResource(if (volume <= 0.01f) Res.string.a11y_unmute else Res.string.a11y_mute),
                tint = if (volume <= 0.01f) MeloColors.textMuted else MeloColors.textPrimary,
                modifier = Modifier.size(19.dp),
            )
        }

        if (allowExpandableSlider) {
            AnimatedVisibility(
                visible = isVolumeExpanded,
                enter =
                    fadeIn(tween(150)) +
                        expandHorizontally(
                            animationSpec = tween(200, easing = FastOutSlowInEasing),
                            expandFrom = Alignment.Start,
                        ),
                exit =
                    fadeOut(tween(150)) +
                        shrinkHorizontally(
                            animationSpec = tween(200, easing = FastOutSlowInEasing),
                            shrinkTowards = Alignment.Start,
                        ),
            ) {
                MeloSlider(
                    value = volume,
                    onValueChange = {
                        isVolumeSliderActive = true
                        viewModel.setVolume(it)
                    },
                    onValueChangeFinished = { isVolumeSliderActive = false },
                    valueRange = 0f..1f,
                    activeColor = activeAccent,
                    inactiveColor = MeloColors.borderStrong,
                    modifier = Modifier.width(82.dp).padding(start = 2.dp, end = 2.dp),
                )
            }
        }
    }
}

private val MiniPlayerSwipeUpThreshold = 36.dp
private val MiniPlayerSwipeHorizontalThreshold = 56.dp
private val MiniPlayerEdgeExclusion = 24.dp
private val MiniPlayerMaxDragOffset = 44.dp
private const val MINI_PLAYER_SETTLE_MS = 180

@Composable
internal fun MobilePlayerBar(
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false,
    viewModel: PlayerViewModel = koinViewModel(),
) {
    val state by viewModel.stableUiState.collectAsState()
    if (!state.hasTrack) return

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .shadow(6.dp, RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp))
                .background(MeloColors.surface1)
                .border(1.dp, MeloColors.playerBarBorder, RoundedCornerShape(12.dp)),
    ) {
        MobilePlayerBarContent(
            onOpenNowPlaying = onOpenNowPlaying,
            reduceMotion = reduceMotion,
            viewModel = viewModel,
        )
    }
}

@Composable
internal fun MobilePlayerBarContent(
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false,
    viewModel: PlayerViewModel = koinViewModel(),
) {
    val state by viewModel.stableUiState.collectAsState()
    val activeAccent by rememberAnimatedPlayerAccent(state)
    val isWindowVisible = LocalWindowActivity.current.isVisible
    val progress =
        if (isWindowVisible) {
            viewModel.progressState.collectAsState().value
        } else {
            viewModel.progressState.value
        }

    if (!state.hasTrack) return

    val durationMs = progress.durationMs.takeIf { it > 0L } ?: state.durationMs
    MobilePlayerRowContent(
        state = state,
        progressFraction = progress.progressFraction,
        elapsedLabel = progress.elapsedLabel,
        durationMs = durationMs,
        activeAccent = activeAccent,
        reduceMotion = reduceMotion,
        onOpenNowPlaying = onOpenNowPlaying,
        onTogglePlayPause = viewModel::togglePlayPause,
        onNext = viewModel::playNext,
        onPrevious = viewModel::playPrevious,
        onSeek = { fraction ->
            val liveDurationMs =
                viewModel.progressState.value.durationMs
                    .takeIf { it > 0L }
                    ?: viewModel.stableUiState.value.durationMs
            if (liveDurationMs > 0L) {
                viewModel.seekTo((fraction * liveDurationMs).toLong())
            }
        },
        modifier = modifier,
    )
}

@Suppress("LongMethod", "LongParameterList", "CyclomaticComplexMethod")
@Composable
internal fun MobilePlayerRowContent(
    state: PlayerUiState,
    progressFraction: Float,
    elapsedLabel: String,
    durationMs: Long,
    activeAccent: Color,
    reduceMotion: Boolean,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val swipeUpThresholdPx = with(density) { MiniPlayerSwipeUpThreshold.toPx() }
    val swipeHorizontalThresholdPx = with(density) { MiniPlayerSwipeHorizontalThreshold.toPx() }
    val edgeExclusionPx = with(density) { MiniPlayerEdgeExclusion.toPx() }
    val maxDragOffsetPx = with(density) { MiniPlayerMaxDragOffset.toPx() }

    var rawDragOffsetX by remember { mutableFloatStateOf(0f) }
    val animatedOffsetX by animateFloatAsState(
        targetValue = if (reduceMotion) 0f else rawDragOffsetX,
        animationSpec =
            if (reduceMotion) {
                snap()
            } else {
                tween(durationMillis = MINI_PLAYER_SETTLE_MS, easing = FastOutSlowInEasing)
            },
        label = "miniPlayerSwipeOffsetX",
    )

    val openPlayerLabel = stringResource(Res.string.a11y_open_player)
    val nextLabel = stringResource(Res.string.a11y_next)
    val previousLabel = stringResource(Res.string.a11y_previous)
    val playbackStateAnnouncement =
        stringResource(
            if (state.isPlaying) Res.string.a11y_playback_playing else Res.string.a11y_playback_paused,
        )
    val progressDescription =
        stringResource(
            Res.string.a11y_playback_progress_of,
            elapsedLabel,
            formatTime(durationMs),
        )

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .semantics {
                    customActions =
                        buildList {
                            if (state.hasNext) {
                                add(
                                    CustomAccessibilityAction(nextLabel) {
                                        onNext()
                                        true
                                    },
                                )
                            }
                            if (state.hasPrevious) {
                                add(
                                    CustomAccessibilityAction(previousLabel) {
                                        onPrevious()
                                        true
                                    },
                                )
                            }
                        }
                }.pointerInput(state.hasNext, state.hasPrevious, reduceMotion) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val inEdgeZone =
                            down.position.x < edgeExclusionPx ||
                                down.position.x > (size.width - edgeExclusionPx)
                        var totalX = 0f
                        var totalY = 0f
                        var lockedHorizontal = false
                        var triggeredSwipeUp = false

                        drag(down.id) { change ->
                            val delta = change.positionChange()
                            totalX += delta.x
                            totalY += delta.y

                            val verticalDominant = abs(totalY) > abs(totalX)
                            val canSwipeUp = !triggeredSwipeUp && !lockedHorizontal
                            val canSwipeHorizontal = !inEdgeZone && !triggeredSwipeUp

                            if (canSwipeUp && verticalDominant && totalY < -swipeUpThresholdPx) {
                                triggeredSwipeUp = true
                                change.consume()
                                onOpenNowPlaying()
                            } else if (canSwipeHorizontal && !verticalDominant && abs(totalX) > 12f) {
                                lockedHorizontal = true
                                change.consume()
                                rawDragOffsetX = totalX.coerceIn(-maxDragOffsetPx, maxDragOffsetPx)
                            }
                        }

                        if (lockedHorizontal && !triggeredSwipeUp) {
                            when {
                                totalX <= -swipeHorizontalThresholdPx && state.hasNext -> onNext()
                                totalX >= swipeHorizontalThresholdPx && state.hasPrevious -> onPrevious()
                            }
                        }
                        rawDragOffsetX = 0f
                    }
                }.clickable(
                    onClickLabel = openPlayerLabel,
                    onClick = onOpenNowPlaying,
                ),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer { translationX = animatedOffsetX }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PlaybackTrackInfo(
                state = state,
                activeAccent = activeAccent,
                artworkSize = 40.dp,
                artworkShape = RoundedCornerShape(6.dp),
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onTogglePlayPause,
                modifier =
                    Modifier.semantics {
                        liveRegion = LiveRegionMode.Polite
                        stateDescription = playbackStateAnnouncement
                    },
            ) {
                if (state.isBuffering) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = activeAccent,
                        strokeWidth = 2.5.dp,
                    )
                } else {
                    Icon(
                        if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription =
                            stringResource(
                                if (state.isPlaying) Res.string.a11y_pause else Res.string.a11y_play,
                            ),
                        tint = activeAccent,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            IconButton(onClick = onNext, enabled = state.hasNext) {
                Icon(
                    Icons.Default.SkipNext,
                    contentDescription = nextLabel,
                    tint =
                        if (state.hasNext) {
                            MeloColors.textPrimary
                        } else {
                            MeloColors.textMuted.copy(
                                alpha = 0.4f,
                            )
                        },
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        HoverableProgressBar(
            progressFraction = progressFraction,
            accentColor = activeAccent,
            elapsedLabel = elapsedLabel,
            onSeek = onSeek,
            cornerRadius = 12.dp,
            lineCenterY = 1.5.dp,
            containerHeight = 16.dp,
            showHoverControls = false,
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .semantics {
                        progressBarRangeInfo = ProgressBarRangeInfo(progressFraction.coerceIn(0f, 1f), 0f..1f)
                        stateDescription = progressDescription
                    },
        )
    }
}

@Suppress("FunctionNaming", "ktlint:standard:function-naming")
@Composable
private fun IsolatedPlayerProgressBar(
    viewModel: PlayerViewModel,
    accentColor: Color,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    lineCenterY: Dp = 22.dp,
    containerHeight: Dp = 44.dp,
    showHoverControls: Boolean = true,
) {
    val isWindowVisible = LocalWindowActivity.current.isVisible
    val progress =
        if (isWindowVisible) {
            viewModel.progressState.collectAsState().value
        } else {
            viewModel.progressState.value
        }

    HoverableProgressBar(
        progressFraction = progress.progressFraction,
        accentColor = accentColor,
        elapsedLabel = progress.elapsedLabel,
        onSeek = { fraction ->
            val liveDurationMs =
                viewModel.progressState.value.durationMs
                    .takeIf { it > 0L }
                    ?: viewModel.stableUiState.value.durationMs
            if (liveDurationMs > 0L) {
                viewModel.seekTo((fraction * liveDurationMs).toLong())
            }
        },
        cornerRadius = cornerRadius,
        lineCenterY = lineCenterY,
        containerHeight = containerHeight,
        showHoverControls = showHoverControls,
        modifier = modifier,
    )
}

@Composable
private fun rememberAnimatedPlayerAccent(state: PlayerUiState): State<Color> {
    val targetAccent =
        if (state.accentColor != MeloColors.textMuted) state.accentColor else MaterialTheme.colorScheme.primary
    val reduceMotion = LocalAppearanceState.current.isReducedMotion
    return animateColorAsState(
        targetValue = targetAccent,
        animationSpec = if (reduceMotion) snap() else tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "PlayerBarAccent",
    )
}

@Composable
private fun PlaybackTrackInfo(
    state: PlayerUiState,
    activeAccent: Color,
    modifier: Modifier = Modifier,
    artworkSize: Dp = 52.dp,
    artworkShape: Shape = RoundedCornerShape(8.dp),
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MeloAsyncImage(
            url = state.albumArt,
            contentDescription = state.title,
            modifier = Modifier.requiredSize(artworkSize),
            size = artworkSize,
            shape = artworkShape,
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    state.title,
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MeloColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (state.isPlaying) {
                    AnimatedEqualizerBars(accentColor = activeAccent)
                }
            }
            Text(
                state.artist,
                style = MeloType.labelSmall,
                color = MeloColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
