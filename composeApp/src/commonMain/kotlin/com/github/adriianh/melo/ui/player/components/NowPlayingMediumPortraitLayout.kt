@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.player.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.player.AudioOutputDevice
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.player_now_playing_from_album
import com.github.adriianh.melo.resources.player_now_playing_header_label
import com.github.adriianh.melo.util.PlayerProgressState
import com.github.adriianh.melo.util.PlayerUiState
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.compose.resources.stringResource

private const val SWIPE_UP_LYRICS_THRESHOLD_PX = -72f

@Composable
internal fun MediumPortraitNowPlayingLayout(
    state: PlayerUiState,
    positionMs: Long,
    progressFlow: StateFlow<PlayerProgressState>?,
    activeAccent: Color,
    reducedMotion: Boolean,
    showLyrics: Boolean,
    showQueue: Boolean,
    chromeAlpha: Float,
    actions: FullscreenPlayerActions,
    artworkCornerRadiusDp: Int,
    showRemainingTime: Boolean,
    audioOutputs: List<AudioOutputDevice>,
    selectedAudioOutputId: String?,
    lyricsConfig: NowPlayingLyricsConfig,
    modifier: Modifier = Modifier,
) {
    val hasLyrics = state.trackLyrics.hasDisplayableLyrics()
    val effectiveShowLyrics = showLyrics && (hasLyrics || state.isLyricsLoading)
    var cumulativeDragY by remember { mutableFloatStateOf(0f) }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .pointerInput(hasLyrics, effectiveShowLyrics) {
                    if (!hasLyrics || effectiveShowLyrics) return@pointerInput
                    detectVerticalDragGestures(
                        onDragStart = { cumulativeDragY = 0f },
                        onVerticalDrag = { _, dragAmount -> cumulativeDragY += dragAmount },
                        onDragEnd = {
                            if (cumulativeDragY < SWIPE_UP_LYRICS_THRESHOLD_PX) {
                                actions.onToggleLyrics()
                            }
                            cumulativeDragY = 0f
                        },
                    )
                },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedContent(
            targetState = effectiveShowLyrics,
            transitionSpec = {
                val enterMs = if (reducedMotion) 0 else 300
                val exitMs = if (reducedMotion) 0 else 220
                if (targetState) {
                    (
                        fadeIn(tween(enterMs, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(enterMs, easing = FastOutSlowInEasing)) { it / 10 }
                    ) togetherWith (
                        fadeOut(tween(exitMs, easing = FastOutSlowInEasing)) +
                            slideOutVertically(tween(exitMs, easing = FastOutSlowInEasing)) { -it / 10 }
                    )
                } else {
                    (
                        fadeIn(tween(enterMs, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(enterMs, easing = FastOutSlowInEasing)) { -it / 10 }
                    ) togetherWith (
                        fadeOut(tween(exitMs, easing = FastOutSlowInEasing)) +
                            slideOutVertically(tween(exitMs, easing = FastOutSlowInEasing)) { it / 10 }
                    )
                }
            },
            label = "MediumPortraitLyricsTransition",
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { showingLyrics ->
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (showingLyrics) {
                    CompactTrackHeader(
                        albumArt = state.albumArt,
                        title = state.title,
                        artist = state.artist,
                        isFavorite = state.isFavorite,
                        activeAccent = activeAccent,
                        onCollapse = actions.onCollapse,
                        onArtistClick = actions.onArtistClick,
                        onToggleFavorite = actions.onToggleFavorite,
                        onMoreClick = actions.onMoreClick,
                        showActions = chromeAlpha > 0.01f,
                        reducedMotion = reducedMotion,
                    )

                    Spacer(modifier = Modifier.height(12.dp))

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
                        showControlsOnHoverOnly = false,
                        reducedMotion = reducedMotion,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                } else {
                    val album = state.currentTrack?.album.orEmpty()
                    NowPlayingTopBar(
                        onCollapse = actions.onCollapse,
                        onMoreClick = actions.onMoreClick,
                        headerSubtitle =
                            if (album.isNotBlank()) {
                                stringResource(Res.string.player_now_playing_from_album)
                            } else {
                                stringResource(Res.string.player_now_playing_header_label)
                            },
                        headerTitle = album.ifBlank { state.artist },
                        onHeaderClick = if (album.isNotBlank()) actions.onAlbumClick else actions.onArtistClick,
                        modifier = Modifier.alpha(chromeAlpha),
                    )

                    BoxWithConstraints(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        val artworkSide = minOf(maxWidth - 24.dp, maxHeight - 16.dp, 360.dp).coerceAtLeast(120.dp)
                        FullscreenArtworkCard(
                            albumArt = state.albumArt,
                            title = state.title,
                            isBuffering = state.isBuffering,
                            activeAccent = activeAccent,
                            cornerRadius = artworkCornerRadiusDp.dp,
                            onClick = if (hasLyrics) actions.onToggleLyrics else null,
                            modifier = Modifier.size(artworkSide),
                        )
                    }

                    FullscreenTrackTitleRow(
                        title = state.title,
                        artist = state.artist,
                        isFavorite = state.isFavorite,
                        activeAccent = activeAccent,
                        onArtistClick = actions.onArtistClick,
                        onToggleFavorite = actions.onToggleFavorite,
                        modifier = Modifier.widthIn(max = 460.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        StackedBottomControls(
            state = state,
            progressFlow = progressFlow,
            activeAccent = activeAccent,
            hasLyrics = hasLyrics,
            isLyricsActive = effectiveShowLyrics,
            isQueueActive = showQueue,
            showRemainingTime = showRemainingTime,
            audioOutputs = audioOutputs,
            selectedAudioOutputId = selectedAudioOutputId,
            actions = actions,
            modifier = Modifier.widthIn(max = 460.dp).alpha(chromeAlpha),
        )
    }
}
