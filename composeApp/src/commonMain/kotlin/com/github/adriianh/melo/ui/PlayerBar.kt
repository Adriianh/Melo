@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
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
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.AccentSource
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureResolver
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureSlot
import com.github.adriianh.core.domain.player.RepeatMode
import com.github.adriianh.core.domain.shortcuts.ActionIds
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_expand_fullscreen
import com.github.adriianh.melo.resources.a11y_favorite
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
import com.github.adriianh.melo.shortcuts.LocalMobileGestureOverrides
import com.github.adriianh.melo.shortcuts.LocalShortcutActionExecutor
import com.github.adriianh.melo.theme.LocalAppearanceState
import com.github.adriianh.melo.ui.components.MeloShortcutTooltip
import com.github.adriianh.melo.ui.components.meloFocusRing
import com.github.adriianh.melo.ui.player.PanelSection
import com.github.adriianh.melo.ui.player.PlayerViewModel
import com.github.adriianh.melo.ui.player.components.DesktopAudioPopoverButton
import com.github.adriianh.melo.ui.player.components.PlayerBarTooltipIconButton
import com.github.adriianh.melo.ui.player.components.playerBarHorizontalEnter
import com.github.adriianh.melo.ui.player.components.playerBarHorizontalExit
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.ui.sidebar.sidebarAtmosphericSurface
import com.github.adriianh.melo.util.ColorUtils
import com.github.adriianh.melo.util.LocalWindowActivity
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.PlayerUiState
import com.github.adriianh.melo.util.formatTime
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.math.abs

private const val DESKTOP_BAR_ANIM_MS = 200

@Suppress("LongMethod", "LongParameterList")
@Composable
internal fun DesktopPlayerBar(
    modifier: Modifier = Modifier,
    isDockedPaneVisible: Boolean = false,
    activeDockedSection: PanelSection = PanelSection.QUEUE,
    glowFactor: Float = 1.0f,
    onOpenNowPlaying: () -> Unit = {},
    onToggleLyrics: () -> Unit = {},
    onToggleQueue: () -> Unit = {},
    onArtistClick: (String) -> Unit = {},
    viewModel: PlayerViewModel = koinViewModel(),
) {
    val state by viewModel.stableUiState.collectAsState()
    val artistDetails by viewModel.artistDetails.collectAsState()
    val activeAccent by rememberAnimatedPlayerAccent(state)
    val reduceMotion = LocalAppearanceState.current.isReducedMotion || rememberPrefersReducedMotion()

    if (!state.hasTrack) return

    val artistTarget =
        artistDetails?.id?.takeIf { it.isNotBlank() }
            ?: state.currentTrack?.artist?.takeIf { it.isNotBlank() }
    val handleArtistClick: (() -> Unit)? = artistTarget?.let { target -> { onArtistClick(target) } }
    val isLyricsActive = isDockedPaneVisible && activeDockedSection == PanelSection.LYRICS
    val isQueueActive = isDockedPaneVisible && activeDockedSection == PanelSection.QUEUE
    val dpAnimSpec =
        if (reduceMotion) snap<Dp>() else tween(durationMillis = DESKTOP_BAR_ANIM_MS, easing = FastOutSlowInEasing)

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(bottom = 0.dp),
    ) {
        val metrics = resolveDesktopPlayerBarMetrics(maxWidth)
        val horizontalPadding by animateDpAsState(metrics.horizontalPadding, dpAnimSpec, label = "barPadH")
        val groupSpacing by animateDpAsState(metrics.groupSpacing, dpAnimSpec, label = "barGroupGap")
        val artworkSize by animateDpAsState(metrics.artworkSize, dpAnimSpec, label = "barArtSize")
        val transportSpacing by animateDpAsState(metrics.transportSpacing, dpAnimSpec, label = "barTransGap")
        val utilitySpacing by animateDpAsState(metrics.utilitySpacing, dpAnimSpec, label = "barUtilGap")
        val utilityButtonSize by animateDpAsState(metrics.utilityButtonSize, dpAnimSpec, label = "barUtilBtn")
        val isCompact = metrics.tier == DesktopPlayerBarLayoutTier.COMPACT
        val isExpanded = metrics.tier == DesktopPlayerBarLayoutTier.EXPANDED

        val meloColors = MeloColors
        val barShape = RoundedCornerShape(14.dp)
        val surfaceAccent by animateColorAsState(
            targetValue = MaterialTheme.colorScheme.primary,
            animationSpec = if (reduceMotion) snap() else tween(durationMillis = 450, easing = FastOutSlowInEasing),
            label = "desktopPlayerBarSurfaceAccent",
        )
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .sidebarAtmosphericSurface(
                        shape = barShape,
                        accent = surfaceAccent,
                        isDarkTheme = meloColors.isDark,
                        reduceTransparency = meloColors.reduceTransparency,
                        fallbackSurface = meloColors.surface0,
                        fallbackBorder = meloColors.border,
                        glowFactor = glowFactor,
                        surfaceStyle = meloColors.surfaceStyle,
                        outlineBorder = meloColors.glassBorder,
                        isBottomBar = true,
                    ),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(groupSpacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    val trackInfoModifier =
                        if (isExpanded) {
                            Modifier.widthIn(max = 280.dp).padding(4.dp)
                        } else {
                            Modifier.padding(4.dp)
                        }
                    PlaybackTrackInfo(
                        state = state,
                        artworkSize = artworkSize,
                        onArtistClick = handleArtistClick,
                        trailingAction = {
                            DesktopFavoriteIconButton(
                                visible = metrics.showFavorite,
                                isFavorite = state.isFavorite,
                                activeAccent = activeAccent,
                                buttonSize = metrics.favoriteButtonSize,
                                iconSize = metrics.favoriteIconSize,
                                reduceMotion = reduceMotion,
                                onClick = viewModel::toggleFavorite,
                            )
                        },
                        modifier = trackInfoModifier,
                    )
                }

                DesktopPlayerTransportControls(
                    state = state,
                    activeAccent = activeAccent,
                    showSecondaryControls = metrics.showSecondaryTransport,
                    itemSpacing = transportSpacing,
                    reduceMotion = reduceMotion,
                    viewModel = viewModel,
                    modifier =
                        Modifier
                            .wrapContentWidth()
                            .padding(horizontal = if (isExpanded) 6.dp else 0.dp),
                )

                Box(
                    modifier = if (isCompact) Modifier.wrapContentWidth() else Modifier.weight(1f),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    DesktopPlayerUtilityActions(
                        activeAccent = activeAccent,
                        viewModel = viewModel,
                        showExpandedUtilities = metrics.showExpandedUtilities,
                        isLyricsActive = isLyricsActive,
                        isQueueActive = isQueueActive,
                        itemSpacing = utilitySpacing,
                        buttonSize = utilityButtonSize,
                        reduceMotion = reduceMotion,
                        onToggleLyrics = onToggleLyrics,
                        onToggleQueue = onToggleQueue,
                        onOpenNowPlaying = onOpenNowPlaying,
                    )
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

@Suppress("LongParameterList")
@Composable
private fun DesktopFavoriteIconButton(
    visible: Boolean,
    isFavorite: Boolean,
    activeAccent: Color,
    buttonSize: Dp,
    iconSize: Dp,
    reduceMotion: Boolean,
    onClick: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = playerBarHorizontalEnter(reduceMotion, Alignment.Start),
        exit = playerBarHorizontalExit(reduceMotion, Alignment.Start),
    ) {
        PlayerBarTooltipIconButton(
            icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            contentDescription = stringResource(Res.string.a11y_favorite),
            tint = if (isFavorite) activeAccent else MeloColors.textSecondary,
            actionId = ActionIds.PLAYER_TOGGLE_FAVORITE,
            buttonSize = buttonSize,
            iconSize = iconSize,
            isActive = isFavorite,
            onClick = onClick,
        )
    }
}

@Suppress("LongMethod", "LongParameterList")
@Composable
private fun DesktopPlayerTransportControls(
    state: PlayerUiState,
    activeAccent: Color,
    showSecondaryControls: Boolean,
    itemSpacing: Dp,
    reduceMotion: Boolean,
    viewModel: PlayerViewModel,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(
            visible = showSecondaryControls,
            enter = playerBarHorizontalEnter(reduceMotion, Alignment.End),
            exit = playerBarHorizontalExit(reduceMotion, Alignment.End),
        ) {
            PlayerBarTooltipIconButton(
                icon = Icons.Default.Shuffle,
                contentDescription = stringResource(Res.string.a11y_shuffle),
                tint = if (state.shuffleEnabled) activeAccent else MeloColors.textSecondary,
                actionId = ActionIds.PLAYER_SHUFFLE,
                buttonSize = 32.dp,
                iconSize = 18.dp,
                isActive = state.shuffleEnabled,
                showActiveDot = true,
                activeAccent = activeAccent,
                onClick = viewModel::toggleShuffle,
                modifier = Modifier.padding(end = itemSpacing),
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(itemSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayerBarTooltipIconButton(
                icon = Icons.Default.SkipPrevious,
                contentDescription = stringResource(Res.string.a11y_previous),
                tint = if (state.hasPrevious) MeloColors.textPrimary else MeloColors.textMuted.copy(alpha = 0.4f),
                actionId = ActionIds.PLAYER_PREVIOUS,
                buttonSize = 34.dp,
                iconSize = 22.dp,
                enabled = state.hasPrevious,
                onClick = viewModel::playPrevious,
            )
            DesktopTransportPlayPauseButton(
                isPlaying = state.isPlaying,
                isBuffering = state.isBuffering,
                activeAccent = activeAccent,
                onClick = viewModel::togglePlayPause,
            )
            PlayerBarTooltipIconButton(
                icon = Icons.Default.SkipNext,
                contentDescription = stringResource(Res.string.a11y_next),
                tint = if (state.hasNext) MeloColors.textPrimary else MeloColors.textMuted.copy(alpha = 0.4f),
                actionId = ActionIds.PLAYER_NEXT,
                buttonSize = 34.dp,
                iconSize = 22.dp,
                enabled = state.hasNext,
                onClick = viewModel::playNext,
            )
        }
        AnimatedVisibility(
            visible = showSecondaryControls,
            enter = playerBarHorizontalEnter(reduceMotion, Alignment.Start),
            exit = playerBarHorizontalExit(reduceMotion, Alignment.Start),
        ) {
            val repeatActive = state.repeatMode != RepeatMode.NONE
            PlayerBarTooltipIconButton(
                icon = if (state.repeatMode == RepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                contentDescription = stringResource(Res.string.a11y_repeat),
                tint = if (repeatActive) activeAccent else MeloColors.textSecondary,
                actionId = ActionIds.PLAYER_REPEAT,
                buttonSize = 32.dp,
                iconSize = 18.dp,
                isActive = repeatActive,
                showActiveDot = true,
                activeAccent = activeAccent,
                onClick = viewModel::toggleRepeat,
                modifier = Modifier.padding(start = itemSpacing),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DesktopTransportPlayPauseButton(
    isPlaying: Boolean,
    isBuffering: Boolean,
    activeAccent: Color,
    onClick: () -> Unit,
) {
    val contentTint = if (ColorUtils.contrastRatio(Color.White, activeAccent) >= 3f) Color.White else Color.Black
    val playPauseLabel = stringResource(if (isPlaying) Res.string.a11y_pause else Res.string.a11y_play)
    MeloShortcutTooltip(
        label = playPauseLabel,
        actionId = ActionIds.PLAYER_PLAY_PAUSE,
    ) {
        FilledIconButton(
            onClick = onClick,
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = activeAccent),
            modifier = Modifier.size(38.dp).meloFocusRing(CircleShape, color = MeloColors.textPrimary),
        ) {
            if (isBuffering) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = contentTint,
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(
                    if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = playPauseLabel,
                    tint = contentTint,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Suppress("LongParameterList", "LongMethod")
@Composable
private fun DesktopPlayerUtilityActions(
    activeAccent: Color,
    viewModel: PlayerViewModel,
    showExpandedUtilities: Boolean,
    isLyricsActive: Boolean,
    isQueueActive: Boolean,
    itemSpacing: Dp,
    buttonSize: Dp,
    reduceMotion: Boolean,
    onToggleLyrics: () -> Unit,
    onToggleQueue: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val volume by viewModel.volume.collectAsState()
    val audioOutputs by viewModel.availableAudioOutputs.collectAsState()
    val selectedAudioOutputId by viewModel.selectedAudioOutputId.collectAsState()

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(
            visible = showExpandedUtilities,
            enter = playerBarHorizontalEnter(reduceMotion, Alignment.End),
            exit = playerBarHorizontalExit(reduceMotion, Alignment.End),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(itemSpacing, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(end = itemSpacing),
            ) {
                DesktopAudioPopoverButton(
                    volume = volume,
                    devices = audioOutputs,
                    selectedDeviceId = selectedAudioOutputId,
                    activeAccent = activeAccent,
                    buttonSize = buttonSize,
                    onVolumeChange = viewModel::setVolume,
                    onToggleMute = viewModel::toggleMute,
                    onRefreshOutputs = viewModel::refreshAudioOutputs,
                    onSelectOutput = viewModel::selectAudioOutput,
                )

                PlayerBarTooltipIconButton(
                    icon = Icons.Outlined.Mic,
                    contentDescription = stringResource(Res.string.a11y_panel_lyrics),
                    tint = if (isLyricsActive) activeAccent else MeloColors.textSecondary,
                    actionId = ActionIds.PLAYER_TOGGLE_LYRICS,
                    buttonSize = buttonSize,
                    iconSize = 19.dp,
                    isActive = isLyricsActive,
                    showActiveDot = true,
                    activeAccent = activeAccent,
                    onClick = onToggleLyrics,
                )
                PlayerBarTooltipIconButton(
                    icon = Icons.AutoMirrored.Filled.QueueMusic,
                    contentDescription = stringResource(Res.string.a11y_panel_queue),
                    tint = if (isQueueActive) activeAccent else MeloColors.textSecondary,
                    actionId = ActionIds.QUEUE_TOGGLE,
                    buttonSize = buttonSize,
                    iconSize = 19.dp,
                    isActive = isQueueActive,
                    showActiveDot = true,
                    activeAccent = activeAccent,
                    onClick = onToggleQueue,
                )
            }
        }
        PlayerBarTooltipIconButton(
            icon = Icons.Default.OpenInFull,
            contentDescription = stringResource(Res.string.a11y_expand_fullscreen),
            tint = MeloColors.textSecondary,
            actionId = ActionIds.PLAYER_OPEN_NOW_PLAYING,
            buttonSize = buttonSize,
            iconSize = 19.dp,
            onClick = onOpenNowPlaying,
        )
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

    val activeAccent by rememberAnimatedPlayerAccent(state)
    val meloColors = MeloColors
    val barShape = RoundedCornerShape(12.dp)

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .sidebarAtmosphericSurface(
                    shape = barShape,
                    accent = activeAccent,
                    isDarkTheme = meloColors.isDark,
                    reduceTransparency = meloColors.reduceTransparency,
                    fallbackSurface = meloColors.surface1,
                    fallbackBorder = meloColors.border,
                    glowFactor = 1f,
                    surfaceStyle = meloColors.surfaceStyle,
                    outlineBorder = meloColors.glassBorder,
                    isOverlay = true,
                ),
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

@OptIn(ExperimentalFoundationApi::class)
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
    val gestureOverrides = LocalMobileGestureOverrides.current
    val shortcutExecutor = LocalShortcutActionExecutor.current
    val haptic = LocalHapticFeedback.current
    val gesturesEnabled = gestureOverrides?.enabled != false
    val hapticEnabled = gestureOverrides?.hapticFeedback != false
    val swipeLeftAction =
        MobileGestureResolver.resolveActionId(MobileGestureSlot.MINI_PLAYER_SWIPE_LEFT, gestureOverrides)
    val swipeRightAction =
        MobileGestureResolver.resolveActionId(MobileGestureSlot.MINI_PLAYER_SWIPE_RIGHT, gestureOverrides)
    val swipeUpAction =
        MobileGestureResolver.resolveActionId(MobileGestureSlot.MINI_PLAYER_SWIPE_UP, gestureOverrides)
    val swipeDownAction =
        MobileGestureResolver.resolveActionId(MobileGestureSlot.MINI_PLAYER_SWIPE_DOWN, gestureOverrides)
    val longPressAction =
        MobileGestureResolver.resolveActionId(MobileGestureSlot.MINI_PLAYER_LONG_PRESS, gestureOverrides)

    fun dispatchMiniGesture(
        actionId: String?,
        isLongPress: Boolean = false,
    ) {
        if (actionId == null) return
        if (hapticEnabled) {
            val feedback = if (isLongPress) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
            haptic.performHapticFeedback(feedback)
        }
        shortcutExecutor(actionId)
    }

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
                }.pointerInput(
                    gesturesEnabled,
                    swipeLeftAction,
                    swipeRightAction,
                    swipeUpAction,
                    swipeDownAction,
                    hapticEnabled,
                    reduceMotion,
                ) {
                    if (!gesturesEnabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val inEdgeZone =
                            down.position.x < edgeExclusionPx ||
                                down.position.x > (size.width - edgeExclusionPx)
                        var totalX = 0f
                        var totalY = 0f
                        var lockedHorizontal = false
                        var triggeredVertical = false

                        drag(down.id) { change ->
                            val delta = change.positionChange()
                            totalX += delta.x
                            totalY += delta.y

                            val verticalDominant = abs(totalY) > abs(totalX)
                            val verticalReady = !triggeredVertical && !lockedHorizontal && verticalDominant
                            val triggerUp =
                                verticalReady && swipeUpAction != null && totalY < -swipeUpThresholdPx
                            val triggerDown =
                                verticalReady && swipeDownAction != null && totalY > swipeUpThresholdPx
                            val hasHorizontalAction = swipeLeftAction != null || swipeRightAction != null
                            val canSwipeHorizontal = !inEdgeZone && !triggeredVertical && hasHorizontalAction

                            if (triggerUp) {
                                triggeredVertical = true
                                change.consume()
                                dispatchMiniGesture(swipeUpAction)
                            } else if (triggerDown) {
                                triggeredVertical = true
                                change.consume()
                                dispatchMiniGesture(swipeDownAction)
                            } else if (canSwipeHorizontal && !verticalDominant && abs(totalX) > 12f) {
                                lockedHorizontal = true
                                change.consume()
                                rawDragOffsetX = totalX.coerceIn(-maxDragOffsetPx, maxDragOffsetPx)
                            }
                        }

                        if (lockedHorizontal && !triggeredVertical) {
                            when {
                                totalX <= -swipeHorizontalThresholdPx -> dispatchMiniGesture(swipeLeftAction)
                                totalX >= swipeHorizontalThresholdPx -> dispatchMiniGesture(swipeRightAction)
                            }
                        }
                        rawDragOffsetX = 0f
                    }
                }.combinedClickable(
                    onClickLabel = openPlayerLabel,
                    onClick = onOpenNowPlaying,
                    onLongClick =
                        if (gesturesEnabled && longPressAction != null) {
                            { dispatchMiniGesture(longPressAction, isLongPress = true) }
                        } else {
                            null
                        },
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
                artworkSize = 40.dp,
                artworkShape = RoundedCornerShape(6.dp),
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onTogglePlayPause,
                modifier =
                    Modifier
                        .meloFocusRing(CircleShape)
                        .semantics {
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
            IconButton(
                onClick = onNext,
                enabled = state.hasNext,
                modifier = Modifier.meloFocusRing(CircleShape),
            ) {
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
    val isDark = MeloColors.isDark
    val appearance = LocalAppearanceState.current
    val targetAccent =
        when {
            appearance.accentSource is AccentSource.FixedColor -> MaterialTheme.colorScheme.primary
            state.accentColor != MeloColors.textMuted -> ColorUtils.harmonize(state.accentColor, isDarkMode = isDark)
            else -> MaterialTheme.colorScheme.primary
        }
    val reduceMotion = appearance.isReducedMotion
    return animateColorAsState(
        targetValue = targetAccent,
        animationSpec = if (reduceMotion) snap() else tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "PlayerBarAccent",
    )
}

@Composable
private fun PlaybackTrackInfo(
    state: PlayerUiState,
    modifier: Modifier = Modifier,
    artworkSize: Dp = 52.dp,
    artworkShape: Shape = RoundedCornerShape(8.dp),
    onArtistClick: (() -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null,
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
        Column(modifier = Modifier.weight(1f, fill = trailingAction == null)) {
            Text(
                state.title,
                style = MeloType.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MeloColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (onArtistClick != null) {
                val artistInteraction = remember { MutableInteractionSource() }
                val isArtistHovered by artistInteraction.collectIsHoveredAsState()
                Text(
                    state.artist,
                    style =
                        MeloType.labelSmall.copy(
                            textDecoration = if (isArtistHovered) TextDecoration.Underline else TextDecoration.None,
                        ),
                    color = if (isArtistHovered) MeloColors.textPrimary else MeloColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .meloFocusRing(RoundedCornerShape(4.dp))
                            .hoverable(artistInteraction)
                            .clickable(
                                interactionSource = artistInteraction,
                                indication = null,
                                onClick = onArtistClick,
                            ),
                )
            } else {
                Text(
                    state.artist,
                    style = MeloType.labelSmall,
                    color = MeloColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailingAction?.invoke()
    }
}
