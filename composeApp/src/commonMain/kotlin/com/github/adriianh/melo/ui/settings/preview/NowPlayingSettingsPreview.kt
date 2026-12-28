@file:Suppress(
    "CyclomaticComplexMethod",
    "FunctionNaming",
    "LongMethod",
    "MatchingDeclarationName",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.settings.preview

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.DockedCollapsedArtworkMode
import com.github.adriianh.core.domain.model.DockedInitialTab
import com.github.adriianh.core.domain.model.LyricsActiveLineColor
import com.github.adriianh.core.domain.model.LyricsActiveLineWeight
import com.github.adriianh.core.domain.model.LyricsAlignment
import com.github.adriianh.core.domain.model.LyricsAnchorPosition
import com.github.adriianh.core.domain.model.NowPlayingBackdropScrim
import com.github.adriianh.core.domain.model.NowPlayingBlurIntensity
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.model.SyncedLine
import com.github.adriianh.core.domain.model.TrackLyrics
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.player_tab_artist
import com.github.adriianh.melo.resources.player_tab_lyrics
import com.github.adriianh.melo.resources.player_tab_queue
import com.github.adriianh.melo.resources.settings_preview_dock_hidden_startup
import com.github.adriianh.melo.resources.settings_preview_now_playing_a11y
import com.github.adriianh.melo.resources.settings_preview_now_playing_backdrop
import com.github.adriianh.melo.resources.settings_preview_now_playing_lyrics
import com.github.adriianh.melo.resources.settings_preview_now_playing_panel
import com.github.adriianh.melo.theme.LocalAppearanceState
import com.github.adriianh.melo.ui.components.controls.SegmentedControl
import com.github.adriianh.melo.ui.i18n.uiLabel
import com.github.adriianh.melo.ui.player.NowPlayingBackground
import com.github.adriianh.melo.ui.player.components.LiveLyricsPreviewCard
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.PlatformType
import com.github.adriianh.melo.util.rememberMeloWindowSizeClass
import org.jetbrains.compose.resources.stringResource

enum class NowPlayingPreviewMode {
    BACKDROP,
    LYRICS,
    DOCKED_PANEL,
}

private val SAMPLE_LYRICS_LINES =
    listOf(
        SyncedLine(timeMs = 10_000L, text = "Se apagan las luces sobre la ciudad"),
        SyncedLine(
            timeMs = 15_000L,
            text = "Y el humo azul vuelve a sonar igual",
            translation = "And the blue smoke sounds the same again",
        ),
        SyncedLine(timeMs = 21_000L, text = "Guardamos el ritmo para regresar"),
    )

private val NOW_PLAYING_WIDE_PREVIEW_HEIGHT = 228.dp
private val NOW_PLAYING_COMPACT_PREVIEW_HEIGHT = 188.dp

@Composable
internal fun NowPlayingSettingsLivePreview(
    settings: Settings,
    platformType: PlatformType,
    activeMode: NowPlayingPreviewMode,
    onSelectMode: (NowPlayingPreviewMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val availableModes =
        remember(platformType) {
            if (platformType == PlatformType.DESKTOP) {
                NowPlayingPreviewMode.entries
            } else {
                listOf(NowPlayingPreviewMode.BACKDROP, NowPlayingPreviewMode.LYRICS)
            }
        }
    val resolvedMode = if (activeMode in availableModes) activeMode else NowPlayingPreviewMode.BACKDROP
    val isCompact = rememberMeloWindowSizeClass().isCompact
    val previewHeight = if (isCompact) NOW_PLAYING_COMPACT_PREVIEW_HEIGHT else NOW_PLAYING_WIDE_PREVIEW_HEIGHT
    val reduceMotion = LocalAppearanceState.current.isReducedMotion || rememberPrefersReducedMotion()
    val labels =
        mapOf(
            NowPlayingPreviewMode.BACKDROP to stringResource(Res.string.settings_preview_now_playing_backdrop),
            NowPlayingPreviewMode.LYRICS to stringResource(Res.string.settings_preview_now_playing_lyrics),
            NowPlayingPreviewMode.DOCKED_PANEL to stringResource(Res.string.settings_preview_now_playing_panel),
        )
    val a11yDesc = stringResource(Res.string.settings_preview_now_playing_a11y)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SegmentedControl(
            options = availableModes,
            selected = resolvedMode,
            onSelect = onSelectMode,
            label = { labels.getValue(it) },
            fillMaxWidth = true,
        )

        val previewContainerModifier =
            if (reduceMotion) {
                Modifier
                    .fillMaxWidth()
                    .nonInteractivePreview(a11yDesc)
            } else {
                Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = tween(220, easing = FastOutSlowInEasing))
                    .nonInteractivePreview(a11yDesc)
            }

        Box(modifier = previewContainerModifier) {
            Crossfade(
                targetState = resolvedMode,
                animationSpec = if (reduceMotion) snap() else tween(220, easing = FastOutSlowInEasing),
                modifier = Modifier.fillMaxWidth(),
                label = "NowPlayingPreviewMode",
            ) { mode ->
                when (mode) {
                    NowPlayingPreviewMode.BACKDROP ->
                        MiniNowPlayingPreview(
                            settings = settings,
                            previewHeight = previewHeight,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    NowPlayingPreviewMode.LYRICS ->
                        MiniLyricsPreview(
                            settings = settings,
                            previewHeight = previewHeight,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    NowPlayingPreviewMode.DOCKED_PANEL ->
                        MiniDockedPanelPreview(
                            settings = settings,
                            modifier = Modifier.fillMaxWidth().height(previewHeight),
                        )
                }
            }
        }
    }
}

@Composable
internal fun MiniNowPlayingPreview(
    settings: Settings,
    modifier: Modifier = Modifier,
    previewHeight: Dp = NOW_PLAYING_WIDE_PREVIEW_HEIGHT,
) {
    val primary = MaterialTheme.colorScheme.primary
    val cornerDp = (settings.resolvedArtworkCornerRadiusDp() * 0.65f).dp
    val effectiveBlur =
        if (!settings.nowPlayingBlur) NowPlayingBlurIntensity.OFF else settings.nowPlayingBlurIntensity
    val scrim = settings.nowPlayingBackdropScrim
    val panelLabel = settings.nowPlayingInitialPanel.uiLabel()

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(previewHeight)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, MeloColors.borderStrong, RoundedCornerShape(14.dp)),
    ) {
        NowPlayingBackground(
            artworkUrl = null,
            blurEnabled = effectiveBlur != NowPlayingBlurIntensity.OFF,
            blurIntensity = effectiveBlur,
            backdropScrim = scrim,
            accentColor = primary,
            modifier = Modifier.matchParentSize(),
        )
        // Simulated blurred artwork backdrop wash so blur intensity + scrim differences are clearly visible
        MiniBackdropWashOverlay(blur = effectiveBlur, scrim = scrim, accent = primary)

        val isCompactPreview = previewHeight < NOW_PLAYING_WIDE_PREVIEW_HEIGHT
        val innerPadding = if (isCompactPreview) 10.dp else 14.dp
        val artworkSize = if (isCompactPreview) 62.dp else 84.dp
        Column(
            modifier = Modifier.matchParentSize().padding(innerPadding),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.45f),
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.2f)),
                ) {
                    Text(
                        text = panelLabel,
                        fontSize = 10.sp,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Text(
                    text = effectiveBlur.uiLabel(),
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.8f),
                )
            }

            Box(
                modifier =
                    Modifier
                        .size(artworkSize)
                        .clip(RoundedCornerShape(cornerDp))
                        .background(
                            Brush.linearGradient(
                                listOf(primary.copy(alpha = 0.9f), Color(0xFF1F1633), Color(0xFF123B4A)),
                            ),
                        ).border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(cornerDp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(30.dp),
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Humo azul",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Costa Norte · Dos veranos",
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f)),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth(0.65f)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(primary),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(text = "2:24", fontSize = 9.5.sp, color = Color.White.copy(alpha = 0.72f))
                    Text(
                        text = if (settings.playerShowRemainingTime) "-1:18" else "3:42",
                        fontSize = 9.5.sp,
                        color = Color.White.copy(alpha = 0.72f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniBackdropWashOverlay(
    blur: NowPlayingBlurIntensity,
    scrim: NowPlayingBackdropScrim,
    accent: Color,
) {
    val washAlpha =
        when (blur) {
            NowPlayingBlurIntensity.OFF -> 0.10f
            NowPlayingBlurIntensity.SOFT -> 0.24f
            NowPlayingBlurIntensity.MEDIUM -> 0.34f
            NowPlayingBlurIntensity.INTENSE -> 0.48f
        }
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        listOf(
                            accent.copy(alpha = washAlpha),
                            Color(0xFF1F2B44).copy(alpha = washAlpha),
                            Color.Transparent,
                        ),
                    ),
                ).background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = scrim.topAlpha),
                            Color.Black.copy(alpha = scrim.upperMidAlpha),
                            Color.Black.copy(alpha = scrim.lowerMidAlpha),
                            Color.Black.copy(alpha = scrim.bottomAlpha),
                        ),
                    ),
                ),
    )
}

@Composable
internal fun MiniLyricsPreview(
    settings: Settings,
    modifier: Modifier = Modifier,
    previewHeight: Dp = NOW_PLAYING_WIDE_PREVIEW_HEIGHT,
) {
    val primary = MaterialTheme.colorScheme.primary
    val fontScale = settings.resolvedLyricsFontScale()
    val lineSpacing = (settings.resolvedLyricsLineSpacingDp() * 0.45f).dp.coerceIn(4.dp, 16.dp)
    val activeWeight =
        when (settings.lyricsActiveLineWeight) {
            LyricsActiveLineWeight.NORMAL -> FontWeight.Normal
            LyricsActiveLineWeight.SEMIBOLD -> FontWeight.SemiBold
            LyricsActiveLineWeight.BOLD -> FontWeight.Bold
            LyricsActiveLineWeight.EXTRA_BOLD -> FontWeight.ExtraBold
        }
    val activeColor =
        if (settings.lyricsActiveLineColor == LyricsActiveLineColor.ACCENT) primary else Color.White
    val inactiveAlpha = settings.resolvedLyricsInactiveOpacity()
    val inactiveBlur = if (settings.lyricsBlurEnabled && !settings.reduceMotion) 1.5.dp else 0.dp
    val textAlign = if (settings.lyricsAlignment == LyricsAlignment.CENTER) TextAlign.Center else TextAlign.Start
    val horizontalAlign =
        if (settings.lyricsAlignment == LyricsAlignment.CENTER) Alignment.CenterHorizontally else Alignment.Start
    val activeZoomMultiplier = if (settings.lyricsActiveLineZoom) 1.12f else 1.0f
    val anchorAlignment =
        if (settings.lyricsAnchorPosition == LyricsAnchorPosition.CENTER) {
            Alignment.Center
        } else {
            Alignment.TopStart
        }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = previewHeight)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(primary.copy(alpha = 0.22f), Color(0xFF141418)),
                        ),
                    ).border(1.dp, MeloColors.borderStrong, RoundedCornerShape(14.dp))
                    .padding(12.dp),
        ) {
            if (settings.lyricsShowSourceBadge) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    modifier = Modifier.align(horizontalAlign),
                ) {
                    Text(
                        text = "LRCLIB · Sincronizada",
                        fontSize = 9.sp,
                        color = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
            }

            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = (previewHeight - 54.dp).coerceAtLeast(120.dp)),
                contentAlignment = anchorAlignment,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = horizontalAlign,
                    verticalArrangement = Arrangement.spacedBy(lineSpacing),
                ) {
                    val inactiveMod =
                        if (inactiveBlur > 0.dp) {
                            Modifier.fillMaxWidth().blur(inactiveBlur)
                        } else {
                            Modifier.fillMaxWidth()
                        }

                    Text(
                        text = SAMPLE_LYRICS_LINES[0].text,
                        fontSize = (11.5f * fontScale).sp,
                        color = Color.White.copy(alpha = inactiveAlpha),
                        textAlign = textAlign,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = inactiveMod,
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = horizontalAlign,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = SAMPLE_LYRICS_LINES[1].text,
                            fontSize = (13.5f * fontScale * activeZoomMultiplier).sp,
                            fontWeight = activeWeight,
                            color = activeColor,
                            textAlign = textAlign,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (settings.lyricsAutoTranslate) {
                            Text(
                                text = SAMPLE_LYRICS_LINES[1].translation.orEmpty(),
                                fontSize = (10.5f * fontScale).sp,
                                fontStyle = FontStyle.Italic,
                                color = primary.copy(alpha = 0.9f),
                                textAlign = textAlign,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    if (settings.lyricsShowInstrumentalBreaks) {
                        Text(
                            text = "• • •",
                            fontSize = (12f * fontScale).sp,
                            color = primary.copy(alpha = 0.75f),
                            textAlign = textAlign,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Text(
                        text = SAMPLE_LYRICS_LINES[2].text,
                        fontSize = (11.5f * fontScale).sp,
                        color = Color.White.copy(alpha = inactiveAlpha),
                        textAlign = textAlign,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = inactiveMod,
                    )
                }
            }
        }

        if (settings.lyricsShowCompactPreviewLine) {
            val sampleTrackLyrics =
                remember {
                    TrackLyrics(
                        syncedLyrics = SAMPLE_LYRICS_LINES,
                        hasSync = true,
                    )
                }
            LiveLyricsPreviewCard(
                trackLyrics = sampleTrackLyrics,
                activeLyricIndex = 1,
                showTranslation = settings.lyricsAutoTranslate,
                activeAccent = primary,
                onExpand = {},
            )
        }
    }
}

@Composable
internal fun MiniDockedPanelPreview(
    settings: Settings,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val activeTabLabel =
        when (settings.dockInitialTab) {
            DockedInitialTab.LYRICS -> stringResource(Res.string.player_tab_lyrics)
            DockedInitialTab.ARTIST -> stringResource(Res.string.player_tab_artist)
            DockedInitialTab.QUEUE, DockedInitialTab.REMEMBER_LAST -> stringResource(Res.string.player_tab_queue)
        }
    val contentAlpha = if (settings.dockShowOnStartup) 1f else 0.45f

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MeloColors.surface1,
        border = BorderStroke(1.dp, MeloColors.borderStrong),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().alpha(contentAlpha).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        stringResource(Res.string.player_tab_queue),
                        stringResource(Res.string.player_tab_lyrics),
                        stringResource(Res.string.player_tab_artist),
                    ).forEach { tab ->
                        val selected = tab == activeTabLabel
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) primary.copy(alpha = 0.2f) else MeloColors.surface2,
                        ) {
                            Text(
                                text = tab,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) primary else MeloColors.textSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                if (!settings.dockShowOnStartup) {
                    Text(
                        text = stringResource(Res.string.settings_preview_dock_hidden_startup),
                        fontSize = 9.sp,
                        color = MeloColors.textMuted,
                    )
                }
            }

            if (settings.dockExpandQueueByDefault) {
                if (settings.dockCollapsedArtworkMode == DockedCollapsedArtworkMode.COMPACT) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(primary.copy(alpha = 0.5f)),
                        )
                        Text("Humo azul · Costa Norte", style = MeloType.labelSmall, color = MeloColors.textPrimary)
                    }
                }
            } else {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.linearGradient(listOf(primary.copy(alpha = 0.55f), Color(0xFF1F1633)))),
                    contentAlignment = Alignment.BottomStart,
                ) {
                    Text(
                        text = "Humo azul",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }

            repeat(if (settings.dockExpandQueueByDefault) 3 else 2) { idx ->
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(MeloColors.surface2.copy(alpha = 0.7f))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(16.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(MeloColors.borderStrong),
                    )
                    Text(
                        text = "Siguiente pista ${idx + 1}",
                        fontSize = 10.sp,
                        color = MeloColors.textSecondary,
                    )
                }
            }

            if (settings.dockShowSuggestions) {
                Text(
                    text = "Sugerencias · 2 canciones",
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = primary,
                )
            }
        }
    }
}
