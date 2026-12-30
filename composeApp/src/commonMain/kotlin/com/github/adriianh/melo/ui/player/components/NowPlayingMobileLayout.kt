@file:Suppress("FunctionNaming", "LongMethod", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.player.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.melo.shortcuts.LocalShortcutActionExecutor
import com.github.adriianh.melo.shortcuts.meloArtworkGestures
import com.github.adriianh.melo.ui.player.PlayerViewModel
import com.github.adriianh.melo.util.MeloAsyncImage
import com.github.adriianh.melo.util.PlayerUiState

@Composable
internal fun NowPlayingMobileLayout(
    state: PlayerUiState,
    activeAccent: Color,
    showLyrics: Boolean,
    onToggleLyrics: () -> Unit,
    onToggleFavorite: () -> Unit,
    onArtistClick: () -> Unit,
    onOpenQueue: () -> Unit,
    onStartRadio: (Track) -> Unit,
    onOpenArtist: () -> Unit,
    viewModel: PlayerViewModel,
    modifier: Modifier = Modifier,
) {
    if (showLyrics) {
        Column(
            modifier = modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            IsolatedNowPlayingLyricsCard(
                state = state,
                activeAccent = activeAccent,
                viewModel = viewModel,
                onToggleArtwork = onToggleLyrics,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
            )

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PlayerSlider(
                    state = state,
                    activeAccent = activeAccent,
                    onSeekTo = viewModel::seekTo,
                    progressState = viewModel.progressState,
                )

                Spacer(modifier = Modifier.height(4.dp))

                PlayerTransportControls(
                    state = state,
                    activeAccent = activeAccent,
                    viewModel = viewModel,
                )
            }
        }
    } else {
        Column(
            modifier = modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                val shortcutExecutor = LocalShortcutActionExecutor.current
                Box(
                    modifier =
                        Modifier
                            .fillMaxHeight()
                            .aspectRatio(1f, matchHeightConstraintsFirst = true)
                            .shadow(24.dp, RoundedCornerShape(20.dp))
                            .clip(RoundedCornerShape(20.dp))
                            .meloArtworkGestures(
                                enabled = true,
                                onAction = { actionId -> shortcutExecutor(actionId) },
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    MeloAsyncImage(
                        url = state.albumArt,
                        contentDescription = state.title,
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(20.dp),
                    )
                    if (state.isBuffering) {
                        Box(
                            modifier =
                                Modifier
                                    .matchParentSize()
                                    .background(Color.Black.copy(alpha = 0.3f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = activeAccent)
                        }
                    }
                }
            }

            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(modifier = Modifier.height(4.dp))

                TrackInfoBar(
                    state = state,
                    activeAccent = activeAccent,
                    showLyrics = false,
                    onToggleLyrics = onToggleLyrics,
                    onToggleFavorite = onToggleFavorite,
                    onArtistClick = onArtistClick,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                )

                Spacer(modifier = Modifier.height(4.dp))

                PlayerSlider(
                    state = state,
                    activeAccent = activeAccent,
                    onSeekTo = viewModel::seekTo,
                    progressState = viewModel.progressState,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                )

                Spacer(modifier = Modifier.height(4.dp))

                PlayerTransportControls(
                    state = state,
                    activeAccent = activeAccent,
                    viewModel = viewModel,
                )

                Spacer(modifier = Modifier.height(8.dp))

                IsolatedLiveLyricsPreviewCard(
                    state = state,
                    activeAccent = activeAccent,
                    onExpand = onToggleLyrics,
                    viewModel = viewModel,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                )

                Spacer(modifier = Modifier.height(8.dp))

                NowPlayingMobileActions(
                    activeAccent = activeAccent,
                    state = state,
                    onOpenQueue = onOpenQueue,
                    onStartRadio = onStartRadio,
                    onOpenArtist = onOpenArtist,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun IsolatedLiveLyricsPreviewCard(
    state: PlayerUiState,
    activeAccent: Color,
    onExpand: () -> Unit,
    viewModel: PlayerViewModel,
    modifier: Modifier = Modifier,
) {
    val activeLyricIndex = rememberLiveActiveLyricIndex(viewModel)
    LiveLyricsPreviewCard(
        trackLyrics = state.trackLyrics,
        activeLyricIndex = activeLyricIndex,
        showTranslation = state.showTranslation,
        activeAccent = activeAccent,
        onExpand = onExpand,
        modifier = modifier,
    )
}
