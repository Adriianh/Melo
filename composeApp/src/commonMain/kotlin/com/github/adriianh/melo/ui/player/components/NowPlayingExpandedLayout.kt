@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.player.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.ArtworkCornerStyle
import com.github.adriianh.core.domain.player.AudioOutputDevice
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.player_lyrics_unavailable
import com.github.adriianh.melo.shortcuts.LocalShortcutActionExecutor
import com.github.adriianh.melo.shortcuts.meloArtworkGestures
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.PlayerProgressState
import com.github.adriianh.melo.util.PlayerUiState
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.stringResource

private val EXPANDED_CONTENT_MAX_WIDTH = 1280.dp
private val EXPANDED_LEFT_COLUMN_MAX_WIDTH = 560.dp
private val EXPANDED_CONTROLS_MAX_WIDTH = 420.dp
private val EXPANDED_ARTWORK_SIZE = 340.dp
private val CENTERED_ARTWORK_SIZE = 400.dp
private val EXPANDED_ARTWORK_MIN_SIZE = 96.dp
private val EXPANDED_TWO_PANE_NARROW_THRESHOLD = 760.dp
private val EXPANDED_TWO_PANE_STANDARD_MIN = 700.dp
private val EXPANDED_TITLE_ROW_ESTIMATED_HEIGHT = 54.dp
private val EXPANDED_SLIDER_ESTIMATED_HEIGHT = 44.dp
private val EXPANDED_HINT_ESTIMATED_HEIGHT = 22.dp

internal data class ExpandedNowPlayingMetrics(
    val leftColumnWidth: Dp,
    val rightPaneWidth: Dp,
    val paneGap: Dp,
    val artworkSize: Dp,
    val artworkToTitleGap: Dp,
    val titleToSliderGap: Dp,
    val sliderToTransportGap: Dp,
    val transportToUtilityGap: Dp,
    val playButtonSize: Dp,
    val utilityButtonSize: Dp,
)

private data class ExpandedVerticalPreset(
    val artworkToTitleGap: Dp,
    val titleToSliderGap: Dp,
    val sliderToTransportGap: Dp,
    val transportToUtilityGap: Dp,
    val playButtonSize: Dp,
    val utilityButtonSize: Dp,
)

private val VeryCompactVerticalPreset =
    ExpandedVerticalPreset(
        artworkToTitleGap = 8.dp,
        titleToSliderGap = 4.dp,
        sliderToTransportGap = 4.dp,
        transportToUtilityGap = 2.dp,
        playButtonSize = 48.dp,
        utilityButtonSize = 36.dp,
    )

private val CompactVerticalPreset =
    ExpandedVerticalPreset(
        artworkToTitleGap = 12.dp,
        titleToSliderGap = 8.dp,
        sliderToTransportGap = 6.dp,
        transportToUtilityGap = 4.dp,
        playButtonSize = 54.dp,
        utilityButtonSize = 40.dp,
    )

private val StandardVerticalPreset =
    ExpandedVerticalPreset(
        artworkToTitleGap = 24.dp,
        titleToSliderGap = 16.dp,
        sliderToTransportGap = 12.dp,
        transportToUtilityGap = 10.dp,
        playButtonSize = 68.dp,
        utilityButtonSize = 48.dp,
    )

internal fun resolveExpandedNowPlayingMetrics(
    containerWidth: Dp,
    availableHeight: Dp,
    showRightPane: Boolean,
    showLyricsUnavailableHint: Boolean,
): ExpandedNowPlayingMetrics {
    val paneGap = if (containerWidth < EXPANDED_TWO_PANE_NARROW_THRESHOLD) 20.dp else 40.dp
    val availableForTwoPanes = (containerWidth - paneGap).coerceAtLeast(0.dp)
    val (leftColumnWidth, rightPaneWidth) =
        if (availableForTwoPanes >= EXPANDED_TWO_PANE_STANDARD_MIN) {
            val right = (containerWidth * 0.52f).coerceIn(360.dp, 640.dp)
            val left = (containerWidth - right - paneGap).coerceIn(340.dp, EXPANDED_LEFT_COLUMN_MAX_WIDTH)
            left to right
        } else {
            val right = (availableForTwoPanes * 0.50f).coerceIn(220.dp, 360.dp)
            val left = (availableForTwoPanes - right).coerceIn(220.dp, EXPANDED_LEFT_COLUMN_MAX_WIDTH)
            left to right
        }

    val preset =
        when {
            availableHeight < 440.dp -> VeryCompactVerticalPreset
            availableHeight < 600.dp -> CompactVerticalPreset
            else -> StandardVerticalPreset
        }

    val hintHeight = if (showLyricsUnavailableHint) EXPANDED_HINT_ESTIMATED_HEIGHT else 0.dp
    val reservedHeight =
        EXPANDED_TITLE_ROW_ESTIMATED_HEIGHT +
            EXPANDED_SLIDER_ESTIMATED_HEIGHT +
            preset.playButtonSize +
            preset.utilityButtonSize +
            preset.artworkToTitleGap +
            preset.titleToSliderGap +
            preset.sliderToTransportGap +
            preset.transportToUtilityGap +
            hintHeight
    val preferredMaxArtwork = if (showRightPane) EXPANDED_ARTWORK_SIZE else CENTERED_ARTWORK_SIZE
    val maxArtworkByHeight = (availableHeight - reservedHeight).coerceAtLeast(EXPANDED_ARTWORK_MIN_SIZE)
    val maxArtworkByWidth = (leftColumnWidth - 16.dp).coerceAtLeast(EXPANDED_ARTWORK_MIN_SIZE)
    val artworkSize = minOf(preferredMaxArtwork, maxArtworkByHeight, maxArtworkByWidth)

    return ExpandedNowPlayingMetrics(
        leftColumnWidth = leftColumnWidth,
        rightPaneWidth = rightPaneWidth,
        paneGap = paneGap,
        artworkSize = artworkSize,
        artworkToTitleGap = preset.artworkToTitleGap,
        titleToSliderGap = preset.titleToSliderGap,
        sliderToTransportGap = preset.sliderToTransportGap,
        transportToUtilityGap = preset.transportToUtilityGap,
        playButtonSize = preset.playButtonSize,
        utilityButtonSize = preset.utilityButtonSize,
    )
}

@Composable
internal fun ExpandedNowPlayingLayout(
    state: PlayerUiState,
    positionMs: Long,
    progressFlow: StateFlow<PlayerProgressState>?,
    volume: Float,
    activeAccent: Color,
    isDesktop: Boolean,
    reducedMotion: Boolean,
    showLyrics: Boolean,
    showQueue: Boolean,
    isIdleHidden: Boolean,
    chromeAlpha: Float,
    actions: FullscreenPlayerActions,
    queueSidePanelContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    artworkCornerRadiusDp: Int = ArtworkCornerStyle.ROUNDED.radiusDp,
    showRemainingTime: Boolean = false,
    audioOutputs: List<AudioOutputDevice> = emptyList(),
    selectedAudioOutputId: String? = null,
    lyricsConfig: NowPlayingLyricsConfig = NowPlayingLyricsConfig(),
) {
    val hasLyrics = state.trackLyrics.hasDisplayableLyrics()
    val showRightPane = showQueue || (showLyrics && (hasLyrics || state.isLyricsLoading))
    var controlsBlockHeightPx by remember { mutableIntStateOf(0) }
    val heroTranslationY by animateFloatAsState(
        targetValue = if (isIdleHidden) controlsBlockHeightPx * 0.5f else 0f,
        animationSpec =
            tween(
                durationMillis =
                    when {
                        reducedMotion -> 0
                        isIdleHidden -> 650
                        else -> 280
                    },
                easing = FastOutSlowInEasing,
            ),
        label = "FullscreenHeroIdleCenterY",
    )

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 12.dp),
    ) {
        NowPlayingTopBar(
            onCollapse = actions.onCollapse,
            onMoreClick = actions.onMoreClick,
            modifier = Modifier.alpha(chromeAlpha),
        )

        BoxWithConstraints(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            val containerWidth = minOf(maxWidth, EXPANDED_CONTENT_MAX_WIDTH)
            val metrics =
                resolveExpandedNowPlayingMetrics(
                    containerWidth = containerWidth,
                    availableHeight = maxHeight,
                    showRightPane = showRightPane,
                    showLyricsUnavailableHint = !hasLyrics && !state.isLyricsLoading,
                )
            val artworkSize by animateDpAsState(
                targetValue = metrics.artworkSize,
                animationSpec = tween(durationMillis = if (reducedMotion) 0 else 360, easing = FastOutSlowInEasing),
                label = "FullscreenArtworkSize",
            )
            val paneEnterMs = if (reducedMotion) 0 else 360
            val paneExitMs = if (reducedMotion) 0 else 280

            Row(
                modifier =
                    Modifier
                        .width(containerWidth)
                        .fillMaxHeight(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier =
                        Modifier
                            .width(metrics.leftColumnWidth)
                            .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    val shortcutExecutor = LocalShortcutActionExecutor.current
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .graphicsLayer { translationY = heroTranslationY },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        FullscreenArtworkCard(
                            albumArt = state.albumArt,
                            title = state.title,
                            isBuffering = state.isBuffering,
                            activeAccent = activeAccent,
                            cornerRadius = artworkCornerRadiusDp.dp,
                            modifier =
                                Modifier
                                    .size(artworkSize)
                                    .meloArtworkGestures(
                                        enabled = !isDesktop,
                                        onAction = { actionId -> shortcutExecutor(actionId) },
                                    ),
                        )

                        Spacer(modifier = Modifier.height(metrics.artworkToTitleGap))

                        FullscreenTrackTitleRow(
                            title = state.title,
                            artist = state.artist,
                            isFavorite = state.isFavorite,
                            activeAccent = activeAccent,
                            onArtistClick = actions.onArtistClick,
                            onToggleFavorite = actions.onToggleFavorite,
                            modifier = Modifier.widthIn(max = EXPANDED_CONTROLS_MAX_WIDTH),
                        )
                    }

                    ExpandedControlsBlock(
                        state = state,
                        progressFlow = progressFlow,
                        volume = volume,
                        activeAccent = activeAccent,
                        hasLyrics = hasLyrics,
                        showLyrics = showLyrics,
                        showQueue = showQueue,
                        showRemainingTime = showRemainingTime,
                        audioOutputs = audioOutputs,
                        selectedAudioOutputId = selectedAudioOutputId,
                        chromeAlpha = chromeAlpha,
                        actions = actions,
                        metrics = metrics,
                        onHeightChanged = { controlsBlockHeightPx = it },
                    )
                }

                AnimatedVisibility(
                    visible = showRightPane,
                    enter =
                        expandHorizontally(
                            expandFrom = Alignment.Start,
                            animationSpec = tween(paneEnterMs, easing = FastOutSlowInEasing),
                        ) +
                            slideInHorizontally(tween(paneEnterMs, easing = FastOutSlowInEasing)) { it / 5 } +
                            fadeIn(tween(paneEnterMs, easing = FastOutSlowInEasing)),
                    exit =
                        shrinkHorizontally(
                            shrinkTowards = Alignment.Start,
                            animationSpec = tween(paneExitMs, easing = FastOutSlowInEasing),
                        ) +
                            slideOutHorizontally(tween(paneExitMs, easing = FastOutSlowInEasing)) { it / 5 } +
                            fadeOut(tween(paneExitMs, easing = FastOutSlowInEasing)),
                ) {
                    Row(modifier = Modifier.fillMaxHeight()) {
                        Spacer(modifier = Modifier.width(metrics.paneGap))
                        ExpandedRightPane(
                            state = state,
                            positionMs = positionMs,
                            progressFlow = progressFlow,
                            activeAccent = activeAccent,
                            isDesktop = isDesktop,
                            isIdleHidden = isIdleHidden,
                            reducedMotion = reducedMotion,
                            showQueue = showQueue,
                            actions = actions,
                            queueSidePanelContent = queueSidePanelContent,
                            lyricsConfig = lyricsConfig,
                            modifier =
                                Modifier
                                    .width(metrics.rightPaneWidth)
                                    .fillMaxHeight()
                                    .padding(vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandedRightPane(
    state: PlayerUiState,
    positionMs: Long,
    progressFlow: StateFlow<PlayerProgressState>?,
    activeAccent: Color,
    isDesktop: Boolean,
    isIdleHidden: Boolean,
    reducedMotion: Boolean,
    showQueue: Boolean,
    actions: FullscreenPlayerActions,
    queueSidePanelContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    lyricsConfig: NowPlayingLyricsConfig = NowPlayingLyricsConfig(),
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.CenterStart,
    ) {
        AnimatedContent(
            targetState = showQueue,
            transitionSpec = {
                val enterMs = if (reducedMotion) 0 else 320
                val exitMs = if (reducedMotion) 0 else 240
                val enterSpec = tween<Float>(enterMs, easing = FastOutSlowInEasing)
                val exitSpec = tween<Float>(exitMs, easing = FastOutSlowInEasing)
                val transition =
                    if (targetState) {
                        val enter =
                            fadeIn(enterSpec) +
                                slideInHorizontally(tween(enterMs, easing = FastOutSlowInEasing)) { it / 4 } +
                                scaleIn(enterSpec, initialScale = 0.96f)
                        val exit =
                            fadeOut(exitSpec) +
                                slideOutHorizontally(tween(exitMs, easing = FastOutSlowInEasing)) { -it / 6 }
                        enter togetherWith exit
                    } else {
                        val enter =
                            fadeIn(enterSpec) +
                                slideInHorizontally(tween(enterMs, easing = FastOutSlowInEasing)) { -it / 6 }
                        val exit =
                            fadeOut(exitSpec) +
                                slideOutHorizontally(tween(exitMs, easing = FastOutSlowInEasing)) { it / 4 } +
                                scaleOut(exitSpec, targetScale = 0.96f)
                        enter togetherWith exit
                    }
                transition using SizeTransform(clip = false)
            },
            label = "ExpandedRightPaneTransition",
        ) { queueOpen ->
            if (queueOpen) {
                FullscreenQueueSidePanel(
                    onClose = actions.onCloseQueue,
                    queueContent = queueSidePanelContent,
                )
            } else {
                FullscreenLyricsPane(
                    trackLyrics = state.trackLyrics,
                    positionMs = positionMs,
                    progressFlow = progressFlow,
                    isLoading = state.isLyricsLoading,
                    showTranslation = state.showTranslation,
                    isTranslating = state.isTranslating,
                    targetLanguage = state.targetLanguage,
                    activeAccent = activeAccent,
                    onSeekTo = actions.onSeekTo,
                    onToggleTranslation = actions.onToggleTranslation,
                    onSelectLanguage = actions.onSelectLanguage,
                    style = FullscreenLyricsStyle.Expanded,
                    lyricsConfig = lyricsConfig,
                    showControlsOnHoverOnly = isDesktop,
                    isIdleHidden = isIdleHidden,
                    reducedMotion = reducedMotion,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
private fun ExpandedControlsBlock(
    state: PlayerUiState,
    progressFlow: StateFlow<PlayerProgressState>?,
    volume: Float,
    activeAccent: Color,
    hasLyrics: Boolean,
    showLyrics: Boolean,
    showQueue: Boolean,
    showRemainingTime: Boolean,
    audioOutputs: List<AudioOutputDevice>,
    selectedAudioOutputId: String?,
    chromeAlpha: Float,
    actions: FullscreenPlayerActions,
    metrics: ExpandedNowPlayingMetrics,
    onHeightChanged: (Int) -> Unit,
) {
    Column(
        modifier =
            Modifier
                .widthIn(max = EXPANDED_CONTROLS_MAX_WIDTH)
                .fillMaxWidth()
                .onSizeChanged { onHeightChanged(it.height) }
                .alpha(chromeAlpha),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(metrics.titleToSliderGap))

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

        Spacer(modifier = Modifier.height(metrics.sliderToTransportGap))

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
            playButtonSize = metrics.playButtonSize,
            primaryIconTint = MeloColors.textPrimary,
            mutedIconTint = MeloColors.textSecondary,
        )

        Spacer(modifier = Modifier.height(metrics.transportToUtilityGap))

        ExpandedUtilityRow(
            volume = volume,
            onVolumeChange = actions.onVolumeChange,
            onToggleMute = actions.onToggleMute,
            hasLyrics = hasLyrics,
            isLyricsActive = showLyrics && !showQueue,
            isQueueActive = showQueue,
            activeAccent = activeAccent,
            onToggleLyrics = actions.onToggleLyrics,
            onToggleQueue = actions.onToggleQueue,
            audioOutputs = audioOutputs,
            selectedAudioOutputId = selectedAudioOutputId,
            onRefreshAudioOutputs = actions.onRefreshAudioOutputs,
            onSelectAudioOutput = actions.onSelectAudioOutput,
            onAudioOutputMenuOpenChanged = actions.onAudioOutputMenuOpenChanged,
            buttonSize = metrics.utilityButtonSize,
        )

        if (!hasLyrics && !state.isLyricsLoading) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(Res.string.player_lyrics_unavailable),
                style = MeloType.labelSmall,
                color = MeloColors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
