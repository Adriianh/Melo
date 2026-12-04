@file:Suppress(
    "CyclomaticComplexMethod",
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.wrapped.desktop

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.WrappedSummary
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.wrapped_a11y_close
import com.github.adriianh.melo.resources.wrapped_a11y_next
import com.github.adriianh.melo.resources.wrapped_a11y_prev
import com.github.adriianh.melo.resources.wrapped_artist_top_song_footer
import com.github.adriianh.melo.resources.wrapped_bookends_longest_track
import com.github.adriianh.melo.resources.wrapped_desktop_step_albums
import com.github.adriianh.melo.resources.wrapped_desktop_step_artist
import com.github.adriianh.melo.resources.wrapped_desktop_step_bookends
import com.github.adriianh.melo.resources.wrapped_desktop_step_cover
import com.github.adriianh.melo.resources.wrapped_desktop_step_habits
import com.github.adriianh.melo.resources.wrapped_desktop_step_hour_genres
import com.github.adriianh.melo.resources.wrapped_desktop_step_songs
import com.github.adriianh.melo.resources.wrapped_desktop_step_summary
import com.github.adriianh.melo.resources.wrapped_desktop_summary_footer
import com.github.adriianh.melo.resources.wrapped_local_stats_note
import com.github.adriianh.melo.resources.wrapped_save_image_cta
import com.github.adriianh.melo.resources.wrapped_share_card_cta
import com.github.adriianh.melo.resources.wrapped_start_cta
import com.github.adriianh.melo.ui.wrapped.WrappedCardTheme
import com.github.adriianh.melo.ui.wrapped.WrappedColors
import com.github.adriianh.melo.ui.wrapped.WrappedPalette
import com.github.adriianh.melo.ui.wrapped.WrappedSummaryConfig
import com.github.adriianh.melo.ui.wrapped.WrappedSummaryPreset
import com.github.adriianh.melo.ui.wrapped.cards.WrappedSummaryCustomizerSheet
import com.github.adriianh.melo.ui.wrapped.formatMinutesSeconds
import com.github.adriianh.melo.ui.wrapped.formatPercentSpaced
import com.github.adriianh.melo.ui.wrapped.formatSpaceGroupedInt
import com.github.adriianh.melo.ui.wrapped.playSourceLabelResource
import com.github.adriianh.melo.ui.wrapped.tabular
import com.github.adriianh.melo.ui.wrapped.wrappedDesktopStageBrush
import com.github.adriianh.melo.util.MeloMotion
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

internal const val WRAPPED_DESKTOP_STEP_COUNT = 8
private const val STEP_ANIM_DURATION_MS = 280

@Composable
internal fun WrappedDesktopShell(
    summary: WrappedSummary,
    palette: WrappedPalette,
    reduceMotion: Boolean,
    isExporting: Boolean,
    onClose: () -> Unit,
    onShareImage: (WrappedCardTheme, WrappedSummaryConfig) -> Unit,
    onSaveImage: (WrappedCardTheme, WrappedSummaryConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeStep by remember { mutableIntStateOf(0) }
    var selectedPreset by remember { mutableStateOf(WrappedSummaryPreset.OBSIDIAN) }
    var customHue by remember { mutableFloatStateOf(260f) }
    var customDark by remember { mutableStateOf(true) }
    var summaryConfig by remember { mutableStateOf(WrappedSummaryConfig()) }
    var showCustomizer by remember { mutableStateOf(false) }

    val activeSummaryTheme =
        remember(palette, selectedPreset, customHue, customDark) {
            palette.summaryThemeFor(selectedPreset, customHue, customDark)
        }
    val stepAccent by animateColorAsState(
        targetValue = desktopStepAccent(activeStep),
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else STEP_ANIM_DURATION_MS),
        label = "desktop-step-accent",
    )
    val stepBottomAccent = if (activeStep == 0 || activeStep == 7) WrappedColors.AccentPink else null
    val stepTitle = desktopStepTitle(activeStep)

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(WrappedColors.Background)
                .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        val stageShape = RoundedCornerShape(20.dp)
        Column(
            modifier =
                Modifier
                    .widthIn(max = 1040.dp)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .clip(stageShape)
                    .background(wrappedDesktopStageBrush(topAccent = stepAccent, bottomAccent = stepBottomAccent))
                    .border(width = 1.dp, color = WrappedColors.BorderSubtle, shape = stageShape)
                    .padding(28.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            DesktopStageHeader(
                year = summary.year,
                activeStep = activeStep,
                stepTitle = stepTitle,
                accent = stepAccent,
                reduceMotion = reduceMotion,
                onPrev = { if (activeStep > 0) activeStep-- },
                onNext = { if (activeStep < WRAPPED_DESKTOP_STEP_COUNT - 1) activeStep++ },
                onClose = onClose,
            )

            Box(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = activeStep,
                    transitionSpec = {
                        if (reduceMotion) {
                            fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                        } else {
                            val forward = targetState >= initialState
                            val slideIn =
                                slideInHorizontally(
                                    animationSpec =
                                        tween(
                                            durationMillis = STEP_ANIM_DURATION_MS,
                                            easing = MeloMotion.EmphasizedDecelerateEasing,
                                        ),
                                ) { width -> if (forward) width / 8 else -width / 8 }
                            val slideOut =
                                slideOutHorizontally(
                                    animationSpec =
                                        tween(
                                            durationMillis = STEP_ANIM_DURATION_MS / 2,
                                            easing = MeloMotion.EmphasizedDecelerateEasing,
                                        ),
                                ) { width -> if (forward) -width / 10 else width / 10 }
                            (slideIn + fadeIn(tween(STEP_ANIM_DURATION_MS)))
                                .togetherWith(slideOut + fadeOut(tween(STEP_ANIM_DURATION_MS / 2)))
                        }
                    },
                    label = "desktop-wrapped-step",
                ) { step ->
                    when (step) {
                        0 -> WrappedDesktopCoverView(summary = summary, reduceMotion = reduceMotion)
                        1 -> WrappedDesktopSongsView(summary = summary, reduceMotion = reduceMotion)
                        2 -> WrappedDesktopPeakHourAndGenresView(summary = summary, reduceMotion = reduceMotion)
                        3 -> WrappedDesktopTopArtistView(summary = summary, reduceMotion = reduceMotion)
                        4 -> WrappedDesktopHabitsView(summary = summary, reduceMotion = reduceMotion)
                        5 -> WrappedDesktopAlbumsView(summary = summary, reduceMotion = reduceMotion)
                        6 -> WrappedDesktopBookendsView(summary = summary, reduceMotion = reduceMotion)
                        else ->
                            WrappedDesktopPlaylistsSummaryView(
                                summary = summary,
                                summaryTheme = activeSummaryTheme,
                                summaryConfig = summaryConfig,
                                palette = palette,
                                selectedPreset = selectedPreset,
                                customHue = customHue,
                                customDark = customDark,
                                reduceMotion = reduceMotion,
                                onSelectPreset = { selectedPreset = it },
                                onOpenCustomizer = { showCustomizer = true },
                            )
                    }
                }
            }

            DesktopStageFooter(
                summary = summary,
                activeStep = activeStep,
                isExporting = isExporting,
                onStart = { activeStep = 1 },
                onShareImage = { onShareImage(activeSummaryTheme, summaryConfig) },
                onSaveImage = { onSaveImage(activeSummaryTheme, summaryConfig) },
            )
        }

        if (showCustomizer && activeStep == WRAPPED_DESKTOP_STEP_COUNT - 1) {
            WrappedSummaryCustomizerSheet(
                palette = palette,
                selectedPreset = selectedPreset,
                customHue = customHue,
                customDark = customDark,
                config = summaryConfig,
                onSelectPreset = { selectedPreset = it },
                onCustomHueChange = { customHue = it },
                onCustomDarkChange = { customDark = it },
                onConfigChange = { summaryConfig = it },
                onDismiss = { showCustomizer = false },
                floating = true,
            )
        }
    }
}

@Composable
private fun DesktopStageHeader(
    year: Int,
    activeStep: Int,
    stepTitle: String,
    accent: Color,
    reduceMotion: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(WRAPPED_DESKTOP_STEP_COUNT) { idx ->
                val targetColor =
                    when {
                        idx < activeStep -> WrappedColors.TextPrimary
                        idx == activeStep -> accent
                        else -> WrappedColors.TextPrimary.copy(alpha = 0.20f)
                    }
                val color by animateColorAsState(
                    targetValue = targetColor,
                    animationSpec = tween(durationMillis = if (reduceMotion) 0 else STEP_ANIM_DURATION_MS),
                    label = "desktop-progress-$idx",
                )
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(color),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Melo Wrapped $year",
                    style = MeloType.titleMedium.copy(fontSize = 18.sp),
                    fontWeight = FontWeight.Bold,
                    color = WrappedColors.TextPrimary,
                )
                if (activeStep > 0) {
                    Text(
                        text = stepTitle,
                        style = MeloType.labelMedium,
                        color = WrappedColors.TextTertiary,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (activeStep > 0) {
                    DesktopHeaderCircleButton(
                        icon = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                        contentDescription = stringResource(Res.string.wrapped_a11y_prev),
                        onClick = onPrev,
                    )
                }
                if (activeStep < WRAPPED_DESKTOP_STEP_COUNT - 1) {
                    DesktopHeaderCircleButton(
                        icon = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = stringResource(Res.string.wrapped_a11y_next),
                        onClick = onNext,
                    )
                }
                DesktopHeaderCircleButton(
                    icon = Icons.Outlined.Close,
                    contentDescription = stringResource(Res.string.wrapped_a11y_close),
                    onClick = onClose,
                )
            }
        }
    }
}

@Composable
private fun DesktopHeaderCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = if (isHovered) 1.06f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "desktop-header-btn-scale",
    )
    val bgColor by animateColorAsState(
        targetValue = if (isHovered) WrappedColors.SurfaceDialog else WrappedColors.Background.copy(alpha = 0.65f),
        animationSpec = tween(durationMillis = 120),
        label = "desktop-header-btn-bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isHovered) WrappedColors.BorderDialog else WrappedColors.BorderSubtle,
        animationSpec = tween(durationMillis = 120),
        label = "desktop-header-btn-border",
    )
    Box(
        modifier =
            Modifier
                .size(44.dp)
                .hoverable(interactionSource)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.clip(CircleShape)
                .background(bgColor)
                .border(width = 1.dp, color = borderColor, shape = CircleShape)
                .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = WrappedColors.TextPrimary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun DesktopStageFooter(
    summary: WrappedSummary,
    activeStep: Int,
    isExporting: Boolean,
    onStart: () -> Unit,
    onShareImage: () -> Unit,
    onSaveImage: () -> Unit,
) {
    val caption = desktopFooterCaption(summary, activeStep)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HorizontalDivider(color = WrappedColors.BorderSubtle)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = caption,
                style = MeloType.labelMedium.tabular(),
                color = WrappedColors.TextTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 16.dp),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when (activeStep) {
                    0 -> {
                        Button(
                            onClick = onStart,
                            shape = RoundedCornerShape(999.dp),
                            colors =
                                ButtonDefaults.buttonColors(
                                    containerColor = WrappedColors.AccentYellow,
                                    contentColor = WrappedColors.OnAccent,
                                ),
                            modifier = Modifier.height(44.dp),
                        ) {
                            Text(
                                text = stringResource(Res.string.wrapped_start_cta),
                                style = MeloType.body,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    WRAPPED_DESKTOP_STEP_COUNT - 1 -> {
                        OutlinedButton(
                            onClick = onSaveImage,
                            enabled = !isExporting,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, WrappedColors.BorderDialog),
                            colors =
                                ButtonDefaults.outlinedButtonColors(
                                    containerColor = WrappedColors.SurfaceCard,
                                    contentColor = WrappedColors.TextPrimary,
                                ),
                            modifier = Modifier.height(44.dp),
                        ) {
                            Text(
                                text = stringResource(Res.string.wrapped_save_image_cta),
                                style = MeloType.body,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        DesktopShareButton(enabled = !isExporting, onClick = onShareImage)
                    }

                    else -> {
                        DesktopShareButton(enabled = !isExporting, onClick = onShareImage)
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopShareButton(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(999.dp),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = WrappedColors.AccentYellow,
                contentColor = WrappedColors.OnAccent,
            ),
        modifier = Modifier.height(44.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.Share,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(Res.string.wrapped_share_card_cta),
            style = MeloType.body,
            fontWeight = FontWeight.Bold,
        )
    }
}

private fun desktopStepAccent(step: Int): Color =
    when (step) {
        2, 5 -> WrappedColors.AccentPink
        4 -> WrappedColors.AccentSky
        else -> WrappedColors.AccentYellow
    }

@Composable
private fun desktopStepTitle(step: Int): String =
    stringResource(
        when (step) {
            0 -> Res.string.wrapped_desktop_step_cover
            1 -> Res.string.wrapped_desktop_step_songs
            2 -> Res.string.wrapped_desktop_step_hour_genres
            3 -> Res.string.wrapped_desktop_step_artist
            4 -> Res.string.wrapped_desktop_step_habits
            5 -> Res.string.wrapped_desktop_step_albums
            6 -> Res.string.wrapped_desktop_step_bookends
            else -> Res.string.wrapped_desktop_step_summary
        },
    )

@Composable
private fun desktopFooterCaption(
    summary: WrappedSummary,
    step: Int,
): String =
    when (step) {
        0 -> stringResource(Res.string.wrapped_local_stats_note)
        1 ->
            "${formatSpaceGroupedInt(summary.playCount)} reproducciones · " +
                "${formatSpaceGroupedInt(summary.distinctTracks)} canciones distintas"
        2 -> "${summary.genres.size.coerceAtMost(5)} géneros principales explorados durante el año"
        3 -> {
            val h = summary.topArtistHighlight
            if (h != null && !h.topTrackTitle.isNullOrBlank()) {
                stringResource(
                    Res.string.wrapped_artist_top_song_footer,
                    h.artistName,
                    h.topTrackTitle!!,
                    formatSpaceGroupedInt(h.topTrackPlayCount),
                )
            } else {
                stringResource(Res.string.wrapped_local_stats_note)
            }
        }

        4 -> {
            val parts =
                summary.sources.take(3).map { s ->
                    "${stringResource(playSourceLabelResource(s.source))} ${formatPercentSpaced(s.shareFraction)}"
                }
            if (parts.isNotEmpty()) {
                "Orígenes: ${parts.joinToString(" · ")}"
            } else {
                stringResource(Res.string.wrapped_local_stats_note)
            }
        }

        5 -> {
            val firstAlbum = summary.topAlbums.firstOrNull()
            if (firstAlbum != null) {
                "Escuchaste el ${formatPercentSpaced(firstAlbum.completionRate)} " +
                    "de «${firstAlbum.title}» de principio a fin"
            } else {
                stringResource(Res.string.wrapped_local_stats_note)
            }
        }

        6 -> {
            val longest = summary.longestCompletedTrack
            if (longest != null) {
                stringResource(
                    Res.string.wrapped_bookends_longest_track,
                    longest.title,
                    formatMinutesSeconds(longest.durationMs),
                )
            } else {
                stringResource(Res.string.wrapped_local_stats_note)
            }
        }

        else -> stringResource(Res.string.wrapped_desktop_summary_footer)
    }
