@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.settings.appearance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.SurfaceStyle
import com.github.adriianh.melo.theme.LocalAppearanceState
import com.github.adriianh.melo.theme.LocalMeloDensity
import com.github.adriianh.melo.theme.LocalMeloShapes
import com.github.adriianh.melo.ui.components.layout.BackgroundLayerHost
import com.github.adriianh.melo.ui.components.layout.LocalCurrentArtworkUrl
import com.github.adriianh.melo.ui.settings.preview.nonInteractivePreview
import com.github.adriianh.melo.util.MeloColors
import kotlin.math.min
import kotlin.math.roundToInt

private val WIDE_DESIGN_WIDTH = 360.dp
private val WIDE_DESIGN_HEIGHT = 220.dp
private val COMPACT_DESIGN_WIDTH = 200.dp
private val COMPACT_DESIGN_HEIGHT = 344.dp

data class MiniSidebarConfig(
    val collapsed: Boolean = false,
    val showPlaylistsWhenCollapsed: Boolean = true,
    val atmosphericGlow: Boolean = true,
)

data class MiniAppSampleTrack(
    val title: String,
    val artist: String,
    val swatchA: Color,
    val swatchB: Color,
)

internal val DEFAULT_MINI_APP_TRACKS =
    listOf(
        MiniAppSampleTrack("Humo azul", "Costa Norte", Color(0xFF2EC4B6), Color(0xFF0F4C5C)),
        MiniAppSampleTrack("Dos veranos", "Luna & Mar", Color(0xFFFF9F1C), Color(0xFF7F2982)),
        MiniAppSampleTrack("Domingo tranquilo", "Estación Sur", Color(0xFF7209B7), Color(0xFF3A0CA3)),
    )

/**
 * Non-interactive scaled miniature of Melo rendered strictly from theme CompositionLocals
 * (`LocalAppearanceState`, `LocalMeloColors`, `LocalMeloShapes`, `LocalMeloDensity`).
 */
@Composable
fun MiniApp(
    isCompactLayout: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier,
    backgroundBitmap: ImageBitmap? = null,
    artworkUrl: String? = LocalCurrentArtworkUrl.current,
    animateOrbs: Boolean = false,
    consumePointerEvents: Boolean = true,
    sidebarConfig: MiniSidebarConfig = MiniSidebarConfig(),
    sampleTracks: List<MiniAppSampleTrack> = DEFAULT_MINI_APP_TRACKS,
) {
    val designWidth = if (isCompactLayout) COMPACT_DESIGN_WIDTH else WIDE_DESIGN_WIDTH
    val designHeight = if (isCompactLayout) COMPACT_DESIGN_HEIGHT else WIDE_DESIGN_HEIGHT

    Layout(
        modifier =
            modifier
                .clipToBounds()
                .nonInteractivePreview(
                    contentDescription = contentDescription,
                    consumePointerEvents = consumePointerEvents,
                ),
        content = {
            Box(modifier = Modifier.size(designWidth, designHeight)) {
                MiniAppDesignCanvas(
                    isCompactLayout = isCompactLayout,
                    backgroundBitmap = backgroundBitmap,
                    artworkUrl = artworkUrl,
                    animateOrbs = animateOrbs,
                    sidebarConfig = sidebarConfig,
                    sampleTracks = sampleTracks,
                )
            }
        },
    ) { measurables, constraints ->
        val designW = designWidth.roundToPx().coerceAtLeast(1)
        val designH = designHeight.roundToPx().coerceAtLeast(1)
        val availW = if (constraints.hasBoundedWidth) constraints.maxWidth else designW
        val availH = if (constraints.hasBoundedHeight) constraints.maxHeight else designH
        val scale = min(availW.toFloat() / designW.toFloat(), availH.toFloat() / designH.toFloat()).coerceAtLeast(0.05f)

        val placeable = measurables.first().measure(Constraints.fixed(designW, designH))
        val scaledW = (designW * scale).roundToInt()
        val scaledH = (designH * scale).roundToInt()
        val outW = scaledW.coerceIn(constraints.minWidth, constraints.maxWidth)
        val outH = scaledH.coerceIn(constraints.minHeight, constraints.maxHeight)
        val offsetX = ((outW - scaledW) / 2f).roundToInt()
        val offsetY = ((outH - scaledH) / 2f).roundToInt()

        layout(outW, outH) {
            placeable.placeRelativeWithLayer(offsetX, offsetY) {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0f)
            }
        }
    }
}

@Composable
private fun MiniAppDesignCanvas(
    isCompactLayout: Boolean,
    backgroundBitmap: ImageBitmap?,
    artworkUrl: String?,
    animateOrbs: Boolean,
    sidebarConfig: MiniSidebarConfig,
    sampleTracks: List<MiniAppSampleTrack>,
) {
    val appearance = LocalAppearanceState.current
    val primary = MaterialTheme.colorScheme.primary

    BackgroundLayerHost(
        accentColor = primary,
        appearance = appearance,
        artworkUrl = artworkUrl,
        enabled = true,
        animateOrbs = animateOrbs,
        isCompactOverride = isCompactLayout,
        preloadedBitmap = backgroundBitmap,
        isThumbnail = !animateOrbs,
        modifier = Modifier.fillMaxSize(),
    ) {
        if (isCompactLayout) {
            MiniCompactChrome(sampleTracks = sampleTracks)
        } else {
            MiniWideChrome(
                sidebarConfig = sidebarConfig,
                sampleTracks = sampleTracks,
            )
        }
    }
}

@Composable
private fun MiniWideChrome(
    sidebarConfig: MiniSidebarConfig,
    sampleTracks: List<MiniAppSampleTrack>,
) {
    val colors = MeloColors
    val shapes = LocalMeloShapes.current
    val density = LocalMeloDensity.current
    val appearance = LocalAppearanceState.current
    val primary = MaterialTheme.colorScheme.primary
    val borderWidth = if (appearance.surfaceStyle == SurfaceStyle.OUTLINE) 1.5.dp else 0.75.dp
    val rowPad = (density.listRowVerticalPadding.value * 0.45f).dp.coerceIn(2.dp, 7.dp)
    val sectionGap = (density.sectionSpacing.value * 0.35f).dp.coerceIn(4.dp, 9.dp)

    Row(
        modifier = Modifier.fillMaxSize().padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MiniSidebarRail(
            sidebarConfig = sidebarConfig,
            borderWidth = borderWidth,
        )

        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(sectionGap),
        ) {
            // Main glass/solid/outline content card
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(shapes.cardShape)
                        .background(colors.glassSurface)
                        .border(borderWidth, colors.glassBorder, shapes.cardShape)
                        .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(sectionGap),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    sampleTracks.take(2).forEach { track ->
                        MiniAlbumTile(
                            track = track,
                            borderWidth = borderWidth,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(rowPad)) {
                    sampleTracks.take(2).forEach { track ->
                        MiniTrackRow(
                            track = track,
                            verticalPad = rowPad,
                            borderWidth = borderWidth,
                        )
                    }
                }
            }

            // Bottom mini player bar
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .clip(shapes.controlShape)
                        .background(colors.playerBarFill)
                        .border(borderWidth, colors.playerBarBorder, shapes.controlShape)
                        .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(14.dp)
                            .clip(shapes.controlShape)
                            .background(primary),
                )
                Text(
                    text = sampleTracks.first().title,
                    color = colors.textPrimary,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier =
                        Modifier
                            .width(64.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(colors.borderStrong),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .width(38.dp)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(primary),
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniSidebarRail(
    sidebarConfig: MiniSidebarConfig,
    borderWidth: androidx.compose.ui.unit.Dp,
) {
    val colors = MeloColors
    val shapes = LocalMeloShapes.current
    val primary = MaterialTheme.colorScheme.primary
    val railWidth = if (sidebarConfig.collapsed) 30.dp else 72.dp
    val showGlow = sidebarConfig.atmosphericGlow && !colors.reduceTransparency

    Column(
        modifier =
            Modifier
                .width(railWidth)
                .fillMaxHeight()
                .clip(shapes.cardShape)
                .background(colors.glassSurface)
                .then(
                    if (showGlow) {
                        Modifier.background(
                            Brush.verticalGradient(
                                listOf(primary.copy(alpha = 0.16f), Color.Transparent),
                            ),
                        )
                    } else {
                        Modifier
                    },
                ).border(borderWidth, colors.glassBorder, shapes.cardShape)
                .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        horizontalAlignment = if (sidebarConfig.collapsed) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        Box(
            modifier =
                Modifier
                    .then(if (sidebarConfig.collapsed) Modifier.size(14.dp) else Modifier.fillMaxWidth().height(9.dp))
                    .clip(shapes.controlShape)
                    .background(primary),
        )
        repeat(3) { idx ->
            val sizeMod =
                if (sidebarConfig.collapsed) {
                    Modifier.size(12.dp)
                } else {
                    Modifier.fillMaxWidth().height(7.dp)
                }
            Box(
                modifier =
                    Modifier
                        .then(sizeMod)
                        .clip(shapes.controlShape)
                        .background(
                            if (idx == 0) primary.copy(alpha = 0.35f) else colors.textMuted.copy(alpha = 0.35f),
                        ),
            )
        }
        Spacer(Modifier.height(4.dp))
        if (!sidebarConfig.collapsed || sidebarConfig.showPlaylistsWhenCollapsed) {
            val playlistSwatches = listOf(Color(0xFF7B61FF), Color(0xFF6BCB77), Color(0xFF4D96FF))
            playlistSwatches.forEach { swatch ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(11.dp)
                                .clip(shapes.controlShape)
                                .background(swatch),
                    )
                    if (!sidebarConfig.collapsed) {
                        Box(
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .background(colors.textSecondary.copy(alpha = 0.45f)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniCompactChrome(sampleTracks: List<MiniAppSampleTrack>) {
    val colors = MeloColors
    val shapes = LocalMeloShapes.current
    val density = LocalMeloDensity.current
    val appearance = LocalAppearanceState.current
    val primary = MaterialTheme.colorScheme.primary
    val borderWidth = if (appearance.surfaceStyle == SurfaceStyle.OUTLINE) 1.5.dp else 0.75.dp
    val rowPad = (density.listRowVerticalPadding.value * 0.5f).dp.coerceIn(3.dp, 8.dp)
    val sectionGap = (density.sectionSpacing.value * 0.4f).dp.coerceIn(5.dp, 11.dp)

    Column(
        modifier = Modifier.fillMaxSize().padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(sectionGap),
    ) {
        // Header bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Melo",
                color = colors.textPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
            Box(
                modifier =
                    Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(primary.copy(alpha = 0.3f))
                        .border(1.dp, primary, CircleShape),
            )
        }

        // 2 sample cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            sampleTracks.take(2).forEach { track ->
                MiniAlbumTile(
                    track = track,
                    borderWidth = borderWidth,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Track list
        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(shapes.cardShape)
                    .background(colors.glassSurface)
                    .border(borderWidth, colors.glassBorder, shapes.cardShape)
                    .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(rowPad),
        ) {
            sampleTracks.forEach { track ->
                MiniTrackRow(
                    track = track,
                    verticalPad = rowPad,
                    borderWidth = borderWidth,
                )
            }
        }

        // Unified bottom dock (mini player + nav)
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(shapes.cardShape)
                    .background(colors.playerBarFill)
                    .border(borderWidth, colors.playerBarBorder, shapes.cardShape)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(modifier = Modifier.size(14.dp).clip(shapes.controlShape).background(primary))
                Text(
                    text = sampleTracks.first().title,
                    color = colors.textPrimary,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .clip(CircleShape)
                        .background(colors.borderStrong),
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth(0.58f)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(primary),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                repeat(4) { idx ->
                    Box(
                        modifier =
                            Modifier
                                .size(width = 18.dp, height = 5.dp)
                                .clip(CircleShape)
                                .background(if (idx == 0) primary else colors.textMuted.copy(alpha = 0.4f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniAlbumTile(
    track: MiniAppSampleTrack,
    borderWidth: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    val colors = MeloColors
    val shapes = LocalMeloShapes.current
    Column(
        modifier =
            modifier
                .clip(shapes.cardShape)
                .background(colors.glassFill)
                .border(borderWidth, colors.glassBorder, shapes.cardShape)
                .padding(5.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .clip(shapes.controlShape)
                    .background(Brush.linearGradient(listOf(track.swatchA, track.swatchB))),
        )
        Text(
            text = track.title,
            color = colors.textPrimary,
            fontSize = 7.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = track.artist,
            color = colors.textSecondary,
            fontSize = 6.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MiniTrackRow(
    track: MiniAppSampleTrack,
    verticalPad: androidx.compose.ui.unit.Dp,
    borderWidth: androidx.compose.ui.unit.Dp,
) {
    val colors = MeloColors
    val shapes = LocalMeloShapes.current
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(shapes.controlShape)
                .background(colors.chromePillFill)
                .border(borderWidth, colors.glassBorder, shapes.controlShape)
                .padding(horizontal = 6.dp, vertical = verticalPad),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(14.dp)
                    .clip(shapes.controlShape)
                    .background(Brush.linearGradient(listOf(track.swatchA, track.swatchB))),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = colors.textPrimary,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track.artist,
                color = colors.textSecondary,
                fontSize = 6.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
