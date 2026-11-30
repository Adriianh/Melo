@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.dock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.adriianh.melo.theme.MeloTheme
import com.github.adriianh.melo.ui.MobilePlayerRowContent
import com.github.adriianh.melo.ui.navigation.MainTab
import com.github.adriianh.melo.util.LocalMeloColors
import com.github.adriianh.melo.util.PlayerUiState

private val PreviewAppAccent = Color(0xFFFF2D55)
private val PreviewArtworkAccent = Color(0xFF4CC9F0)

private val PreviewPlayingState =
    PlayerUiState(
        title = "Midnight City",
        artist = "M83",
        isPlaying = true,
        hasNext = true,
        hasPrevious = true,
        durationMs = 243_000L,
        accentColor = PreviewArtworkAccent,
    )

private val PreviewPausedState =
    PreviewPlayingState.copy(
        isPlaying = false,
    )

private val PreviewLongTitleState =
    PreviewPlayingState.copy(
        title = "A Very Long Song Title That Should Gracefully Truncate With Ellipsis In Compact Width",
        artist = "An Equally Long Artist Collaboration Featuring Multiple Guests",
    )

@Composable
private fun DockPreviewFrame(
    isDarkTheme: Boolean = true,
    hasTrack: Boolean = true,
    isNavVisible: Boolean = true,
    isUnified: Boolean = true,
    playerState: PlayerUiState = PreviewPlayingState,
    fontScale: Float = 1.0f,
) {
    val currentDensity = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(currentDensity.density, fontScale = fontScale),
        LocalAppAccent provides PreviewAppAccent,
    ) {
        MeloTheme(
            accentColor = PreviewArtworkAccent,
            isDarkTheme = isDarkTheme,
        ) {
            val meloColors = LocalMeloColors.current
            Box(
                modifier =
                    Modifier
                        .width(390.dp)
                        .background(meloColors.surface0)
                        .padding(top = 24.dp),
            ) {
                MeloDock(
                    selectedTab = MainTab.HOME,
                    onTabSelected = {},
                    hasTrack = hasTrack,
                    isNavVisible = isNavVisible,
                    isUnified = isUnified,
                    reduceMotion = true,
                    isDarkTheme = isDarkTheme,
                    accent = PreviewArtworkAccent,
                    modifier = Modifier.fillMaxWidth(),
                ) { miniModifier ->
                    MobilePlayerRowContent(
                        state = playerState,
                        progressFraction = 0.35f,
                        elapsedLabel = "1:25",
                        durationMs = playerState.durationMs,
                        activeAccent = PreviewArtworkAccent,
                        reduceMotion = true,
                        onOpenNowPlaying = {},
                        onTogglePlayPause = {},
                        onNext = {},
                        onPrevious = {},
                        onSeek = {},
                        modifier = miniModifier,
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun MeloDockPlayingUnifiedDarkPreview() {
    DockPreviewFrame(isDarkTheme = true, isUnified = true)
}

@Preview
@Composable
private fun MeloDockPlayingUnifiedLightPreview() {
    DockPreviewFrame(isDarkTheme = false, isUnified = true)
}

@Preview
@Composable
private fun MeloDockPlayingDetachedDarkPreview() {
    DockPreviewFrame(isDarkTheme = true, isUnified = false)
}

@Preview
@Composable
private fun MeloDockPausedPreview() {
    DockPreviewFrame(playerState = PreviewPausedState)
}

@Preview
@Composable
private fun MeloDockNoTrackPreview() {
    DockPreviewFrame(hasTrack = false)
}

@Preview
@Composable
private fun MeloDockNavHiddenPreview() {
    DockPreviewFrame(hasTrack = true, isNavVisible = false)
}

@Preview
@Composable
private fun MeloDockLargeFontScalePreview() {
    DockPreviewFrame(fontScale = 1.3f)
}

@Preview
@Composable
private fun MeloDockLongTitlesPreview() {
    DockPreviewFrame(playerState = PreviewLongTitleState)
}
