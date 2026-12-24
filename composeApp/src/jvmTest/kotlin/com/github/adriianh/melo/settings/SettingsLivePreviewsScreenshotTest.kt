@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.AppearanceState
import com.github.adriianh.core.domain.model.ArtworkCornerStyle
import com.github.adriianh.core.domain.model.DockedCollapsedArtworkMode
import com.github.adriianh.core.domain.model.DockedInitialTab
import com.github.adriianh.core.domain.model.LyricsActiveLineColor
import com.github.adriianh.core.domain.model.LyricsAlignment
import com.github.adriianh.core.domain.model.LyricsFontScale
import com.github.adriianh.core.domain.model.NowPlayingBackdropScrim
import com.github.adriianh.core.domain.model.NowPlayingBlurIntensity
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.melo.theme.MeloTheme
import com.github.adriianh.melo.ui.settings.appearance.MiniApp
import com.github.adriianh.melo.ui.settings.appearance.MiniSidebarConfig
import com.github.adriianh.melo.ui.settings.preview.DiscordPresencePreviewCard
import com.github.adriianh.melo.ui.settings.preview.MiniDockedPanelPreview
import com.github.adriianh.melo.ui.settings.preview.MiniLyricsPreview
import com.github.adriianh.melo.ui.settings.preview.MiniNowPlayingPreview
import org.jetbrains.skia.EncodedImageFormat
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsLivePreviewsScreenshotTest {
    @Test
    fun nowPlayingBackdropPreviewReactsToBlurScrimCornersAndTime() {
        val offLightSquare =
            renderPreview(width = 340, height = 260) {
                MiniNowPlayingPreview(
                    settings =
                        Settings(
                            nowPlayingBlur = false,
                            nowPlayingBlurIntensity = NowPlayingBlurIntensity.OFF,
                            nowPlayingBackdropScrim = NowPlayingBackdropScrim.LIGHT,
                            artworkCornerStyle = ArtworkCornerStyle.SQUARE,
                            playerShowRemainingTime = false,
                        ),
                )
            }
        val intenseDarkPill =
            renderPreview(width = 340, height = 260) {
                MiniNowPlayingPreview(
                    settings =
                        Settings(
                            nowPlayingBlur = true,
                            nowPlayingBlurIntensity = NowPlayingBlurIntensity.INTENSE,
                            nowPlayingBackdropScrim = NowPlayingBackdropScrim.DARK,
                            artworkCornerStyle = ArtworkCornerStyle.PILL,
                            playerShowRemainingTime = true,
                        ),
                )
            }
        assertTrue(offLightSquare.size > 1_000)
        assertTrue(intenseDarkPill.size > 1_000)
        assertFalse(offLightSquare.contentEquals(intenseDarkPill))
    }

    @Test
    fun lyricsPreviewReactsToAlignmentAccentFontScaleAndCompactCard() {
        val defaultLyrics =
            renderPreview(width = 340, height = 380) {
                MiniLyricsPreview(
                    settings =
                        Settings(
                            lyricsAlignment = LyricsAlignment.START,
                            lyricsActiveLineColor = LyricsActiveLineColor.WHITE,
                            lyricsShowCompactPreviewLine = false,
                            lyricsShowSourceBadge = false,
                        ),
                )
            }
        val customizedLyrics =
            renderPreview(width = 340, height = 380, density = Density(2f, 1.3f)) {
                MiniLyricsPreview(
                    settings =
                        Settings(
                            lyricsAlignment = LyricsAlignment.CENTER,
                            lyricsActiveLineColor = LyricsActiveLineColor.ACCENT,
                            lyricsFontScale = LyricsFontScale.LARGE,
                            lyricsShowInstrumentalBreaks = true,
                            lyricsShowSourceBadge = true,
                            lyricsAutoTranslate = true,
                            lyricsShowCompactPreviewLine = true,
                        ),
                )
            }
        assertTrue(defaultLyrics.size > 1_000)
        assertTrue(customizedLyrics.size > 1_000)
        assertFalse(defaultLyrics.contentEquals(customizedLyrics))
    }

    @Test
    fun dockedPanelPreviewReactsToExpandedQueueAndCollapsedArtwork() {
        val expandedCompact =
            renderPreview(width = 340, height = 300) {
                MiniDockedPanelPreview(
                    settings =
                        Settings(
                            dockShowOnStartup = true,
                            dockInitialTab = DockedInitialTab.QUEUE,
                            dockExpandQueueByDefault = true,
                            dockCollapsedArtworkMode = DockedCollapsedArtworkMode.COMPACT,
                        ),
                )
            }
        val expandedHidden =
            renderPreview(width = 340, height = 300) {
                MiniDockedPanelPreview(
                    settings =
                        Settings(
                            dockShowOnStartup = true,
                            dockInitialTab = DockedInitialTab.LYRICS,
                            dockExpandQueueByDefault = true,
                            dockCollapsedArtworkMode = DockedCollapsedArtworkMode.HIDDEN,
                            dockShowSuggestions = false,
                        ),
                )
            }
        assertTrue(expandedCompact.size > 1_000)
        assertTrue(expandedHidden.size > 1_000)
        assertFalse(expandedCompact.contentEquals(expandedHidden))
    }

    @Test
    fun discordPresencePreviewDiffersBetweenEnabledAndDisabled() {
        val enabledPng =
            renderPreview(width = 340, height = 200) {
                DiscordPresencePreviewCard(enabled = true)
            }
        val disabledPng =
            renderPreview(width = 340, height = 200) {
                DiscordPresencePreviewCard(enabled = false)
            }
        assertTrue(enabledPng.size > 1_000)
        assertTrue(disabledPng.size > 1_000)
        assertFalse(enabledPng.contentEquals(disabledPng))
    }

    @Test
    fun miniAppDesktopSidebarReactsToExpandedAndCollapsedConfig() {
        val expandedPng =
            renderPreview(width = 360, height = 220) {
                MiniApp(
                    isCompactLayout = false,
                    sidebarConfig =
                        MiniSidebarConfig(
                            collapsed = false,
                            showPlaylistsWhenCollapsed = true,
                            atmosphericGlow = true,
                        ),
                    contentDescription = "sidebar-expanded",
                    modifier = Modifier.fillMaxSize(),
                )
            }
        val collapsedPng =
            renderPreview(width = 360, height = 220) {
                MiniApp(
                    isCompactLayout = false,
                    sidebarConfig =
                        MiniSidebarConfig(
                            collapsed = true,
                            showPlaylistsWhenCollapsed = true,
                            atmosphericGlow = true,
                        ),
                    contentDescription = "sidebar-collapsed",
                    modifier = Modifier.fillMaxSize(),
                )
            }
        assertTrue(expandedPng.size > 1_000)
        assertTrue(collapsedPng.size > 1_000)
        assertFalse(expandedPng.contentEquals(collapsedPng))
    }

    private fun renderPreview(
        width: Int,
        height: Int,
        density: Density = Density(2f, 1f),
        content: @Composable () -> Unit,
    ): ByteArray {
        val scene =
            ImageComposeScene(
                width = width,
                height = height,
                density = density,
            ) {
                MeloTheme(state = AppearanceState(), isDarkTheme = true) {
                    Box(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                        content()
                    }
                }
            }
        return try {
            val image = scene.render(nanoTime = 0L)
            try {
                requireNotNull(image.encodeToData(EncodedImageFormat.PNG)?.bytes)
            } finally {
                image.close()
            }
        } finally {
            scene.close()
        }
    }
}
