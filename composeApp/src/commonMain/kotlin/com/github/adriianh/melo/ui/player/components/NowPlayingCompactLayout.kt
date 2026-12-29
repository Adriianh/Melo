@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.player.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.LyricsActiveLineColor
import com.github.adriianh.core.domain.model.LyricsAlignment
import com.github.adriianh.core.domain.model.TrackLyrics
import com.github.adriianh.core.domain.player.AudioOutputDevice
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.player_lyrics_header
import com.github.adriianh.melo.resources.player_now_playing_from_album
import com.github.adriianh.melo.resources.player_now_playing_header_label
import com.github.adriianh.melo.shortcuts.LocalShortcutActionExecutor
import com.github.adriianh.melo.shortcuts.meloArtworkGestures
import com.github.adriianh.melo.util.LocalWindowActivity
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.PlayerProgressState
import com.github.adriianh.melo.util.PlayerUiState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun CompactNowPlayingLayout(
    state: PlayerUiState,
    positionMs: Long,
    progressFlow: StateFlow<PlayerProgressState>?,
    activeAccent: Color,
    reducedMotion: Boolean,
    showLyrics: Boolean,
    showQueue: Boolean,
    isIdleHidden: Boolean,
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
    val showLiveLyricStrip =
        lyricsConfig.showCompactPreviewLine && state.trackLyrics?.hasSync == true
    var controlsBlockHeightPx by remember { mutableIntStateOf(0) }
    val heroTranslationY by animateFloatAsState(
        targetValue = if (isIdleHidden && !effectiveShowLyrics) controlsBlockHeightPx * 0.35f else 0f,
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
        label = "CompactHeroIdleCenterY",
    )

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedContent(
            targetState = effectiveShowLyrics,
            transitionSpec = { verticalLyricsTransitionSpec(targetState, reducedMotion) },
            label = "CompactLyricsTransition",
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
                        showActions = !isIdleHidden,
                        reducedMotion = reducedMotion,
                    )

                    Spacer(modifier = Modifier.height(8.dp))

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
                        style = FullscreenLyricsStyle.Compact,
                        lyricsConfig = lyricsConfig,
                        showControlsOnHoverOnly = false,
                        isIdleHidden = isIdleHidden,
                        reducedMotion = reducedMotion,
                        showFloatingControls = false,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                } else {
                    CompactArtworkView(
                        state = state,
                        positionMs = positionMs,
                        progressFlow = progressFlow,
                        activeAccent = activeAccent,
                        hasLyrics = hasLyrics,
                        showLiveLyricStrip = showLiveLyricStrip,
                        artworkCornerRadiusDp = artworkCornerRadiusDp,
                        lyricsConfig = lyricsConfig,
                        reducedMotion = reducedMotion,
                        chromeAlpha = chromeAlpha,
                        heroTranslationY = heroTranslationY,
                        actions = actions,
                    )
                }
            }
        }

        val bottomEnterMs = if (reducedMotion) 0 else 240
        val bottomExitMs = if (reducedMotion) 0 else 420
        AnimatedVisibility(
            visible = !isIdleHidden || !effectiveShowLyrics,
            enter =
                expandVertically(
                    expandFrom = Alignment.Bottom,
                    animationSpec = tween(bottomEnterMs, easing = FastOutSlowInEasing),
                ) + fadeIn(tween(bottomEnterMs, easing = FastOutSlowInEasing)),
            exit =
                shrinkVertically(
                    shrinkTowards = Alignment.Bottom,
                    animationSpec = tween(bottomExitMs, easing = FastOutSlowInEasing),
                ) + fadeOut(tween(bottomExitMs, easing = FastOutSlowInEasing)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(10.dp))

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
                    modifier =
                        Modifier
                            .onSizeChanged { controlsBlockHeightPx = it.height }
                            .alpha(chromeAlpha),
                )
            }
        }
    }
}

private fun verticalLyricsTransitionSpec(
    targetShowingLyrics: Boolean,
    reducedMotion: Boolean,
): ContentTransform {
    val enterMs = if (reducedMotion) 0 else 300
    val exitMs = if (reducedMotion) 0 else 220
    val enterOffsetSign = if (targetShowingLyrics) 1 else -1
    return (
        fadeIn(tween(enterMs, easing = FastOutSlowInEasing)) +
            slideInVertically(tween(enterMs, easing = FastOutSlowInEasing)) { enterOffsetSign * (it / 10) }
    ) togetherWith (
        fadeOut(tween(exitMs, easing = FastOutSlowInEasing)) +
            slideOutVertically(tween(exitMs, easing = FastOutSlowInEasing)) { -enterOffsetSign * (it / 10) }
    )
}

@Composable
private fun CompactArtworkView(
    state: PlayerUiState,
    positionMs: Long,
    progressFlow: StateFlow<PlayerProgressState>?,
    activeAccent: Color,
    hasLyrics: Boolean,
    showLiveLyricStrip: Boolean,
    artworkCornerRadiusDp: Int,
    lyricsConfig: NowPlayingLyricsConfig,
    reducedMotion: Boolean,
    chromeAlpha: Float,
    heroTranslationY: Float,
    actions: FullscreenPlayerActions,
) {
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
        modifier =
            Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .graphicsLayer { translationY = heroTranslationY },
        contentAlignment = Alignment.Center,
    ) {
        val reservedTextHeight = if (showLiveLyricStrip) 196.dp else 100.dp
        val artworkSide = minOf(maxWidth - 16.dp, maxHeight - reservedTextHeight).coerceAtLeast(160.dp)
        val shortcutExecutor = LocalShortcutActionExecutor.current
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            FullscreenArtworkCard(
                albumArt = state.albumArt,
                title = state.title,
                isBuffering = state.isBuffering,
                activeAccent = activeAccent,
                cornerRadius = artworkCornerRadiusDp.dp,
                onClick = if (hasLyrics) actions.onToggleLyrics else null,
                modifier =
                    Modifier
                        .size(artworkSide)
                        .meloArtworkGestures(
                            enabled = true,
                            onAction = { actionId -> shortcutExecutor(actionId) },
                        ),
            )

            Spacer(modifier = Modifier.height(20.dp))

            FullscreenTrackTitleRow(
                title = state.title,
                artist = state.artist,
                isFavorite = state.isFavorite,
                activeAccent = activeAccent,
                onArtistClick = actions.onArtistClick,
                onToggleFavorite = actions.onToggleFavorite,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            if (showLiveLyricStrip) {
                Spacer(modifier = Modifier.height(14.dp))
                CompactLiveLyricStrip(
                    trackLyrics = state.trackLyrics,
                    positionMs = positionMs,
                    progressFlow = progressFlow,
                    activeAccent = activeAccent,
                    lyricsConfig = lyricsConfig,
                    reducedMotion = reducedMotion,
                    onClick = actions.onToggleLyrics,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun CompactLiveLyricStrip(
    trackLyrics: TrackLyrics?,
    positionMs: Long,
    progressFlow: StateFlow<PlayerProgressState>?,
    activeAccent: Color,
    lyricsConfig: NowPlayingLyricsConfig,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (trackLyrics == null || !trackLyrics.hasSync) return
    val entries =
        remember(trackLyrics.syncedLyrics, lyricsConfig.showInstrumentalBreaks) {
            buildFullscreenLyricEntries(
                lines = trackLyrics.syncedLyrics,
                includeInstrumentalBreaks = lyricsConfig.showInstrumentalBreaks,
            )
        }
    val syncOffsetMs = lyricsConfig.syncOffsetMs
    val isWindowVisible = LocalWindowActivity.current.isVisible
    val activeIndex =
        if (progressFlow != null && isWindowVisible) {
            remember(progressFlow, entries, syncOffsetMs) {
                progressFlow
                    .map { resolveActiveFullscreenEntryIndex(entries, it.progressMs, syncOffsetMs = syncOffsetMs) }
                    .distinctUntilChanged()
            }.collectAsState(
                initial =
                    resolveActiveFullscreenEntryIndex(
                        entries = entries,
                        positionMs = progressFlow.value.progressMs,
                        syncOffsetMs = syncOffsetMs,
                    ),
            ).value
        } else {
            remember(entries, positionMs, syncOffsetMs) {
                derivedStateOf { resolveActiveFullscreenEntryIndex(entries, positionMs, syncOffsetMs = syncOffsetMs) }
            }.value
        }

    val lyricLines = remember(entries) { entries.withIndex().filter { it.value is FullscreenLyricEntry.LyricLine } }
    val activePos =
        lyricLines
            .indexOfLast { it.index <= activeIndex }
            .takeIf { it >= 0 }
            ?: 0
    val activeLine = (lyricLines.getOrNull(activePos)?.value as? FullscreenLyricEntry.LyricLine)?.line?.text.orEmpty()
    val nextLine = (lyricLines.getOrNull(activePos + 1)?.value as? FullscreenLyricEntry.LyricLine)?.line?.text
    if (activeLine.isBlank()) return

    val textAlign = if (lyricsConfig.alignment == LyricsAlignment.CENTER) TextAlign.Center else TextAlign.Start
    val activeColor =
        if (lyricsConfig.activeLineColor == LyricsActiveLineColor.ACCENT) activeAccent else MeloColors.textPrimary
    val activeWeight = lyricsConfig.activeLineWeight.toComposeFontWeight()
    val nextAlpha = lyricAlphaForDistance(1, lyricsConfig.inactiveOpacity)
    val nextBlur = if (!reducedMotion && lyricsConfig.blurEnabled) lyricBlurForDistance(1) else 0.dp

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onClick)
                .padding(top = 2.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HorizontalDivider(
            thickness = 1.dp,
            color = MeloColors.textPrimary.copy(alpha = 0.12f),
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = stringResource(Res.string.player_lyrics_header).uppercase(),
                fontSize = 9.5.sp,
                lineHeight = 12.sp,
                letterSpacing = 0.10.em,
                fontWeight = FontWeight.SemiBold,
                color = MeloColors.textMuted,
                textAlign = textAlign,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth(),
            )

            AnimatedContent(
                targetState = activeLine to nextLine,
                transitionSpec = {
                    val animMs = if (reducedMotion) 0 else 260
                    (
                        fadeIn(tween(animMs, easing = FastOutSlowInEasing)) +
                            slideInVertically(tween(animMs, easing = FastOutSlowInEasing)) { it / 3 }
                    ) togetherWith (
                        fadeOut(tween(animMs, easing = FastOutSlowInEasing)) +
                            slideOutVertically(tween(animMs, easing = FastOutSlowInEasing)) { -it / 3 }
                    )
                },
                label = "CompactLiveLyricLine",
                modifier = Modifier.fillMaxWidth(),
            ) { (current, upcoming) ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = current,
                        style =
                            MeloType.body.copy(
                                fontSize = 17.sp,
                                lineHeight = 22.sp,
                                fontWeight = activeWeight,
                            ),
                        color = activeColor,
                        textAlign = textAlign,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (!upcoming.isNullOrBlank()) {
                        val blurModifier = if (nextBlur > 0.dp) Modifier.blur(nextBlur) else Modifier
                        Text(
                            text = upcoming,
                            style =
                                MeloType.body.copy(
                                    fontSize = 14.sp,
                                    lineHeight = 19.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                            color = MeloColors.textPrimary.copy(alpha = nextAlpha),
                            textAlign = textAlign,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth().then(blurModifier),
                        )
                    }
                }
            }
        }
    }
}
