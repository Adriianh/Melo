@file:Suppress(
    "CyclomaticComplexMethod",
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.wrapped

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.WrappedSummary
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.wrapped_a11y_close
import com.github.adriianh.melo.resources.wrapped_brand_full
import com.github.adriianh.melo.resources.wrapped_brand_short
import com.github.adriianh.melo.resources.wrapped_export_copied
import com.github.adriianh.melo.resources.wrapped_export_failed
import com.github.adriianh.melo.resources.wrapped_export_saved
import com.github.adriianh.melo.resources.wrapped_insufficient_data
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.ui.wrapped.cards.WrappedGenresCard
import com.github.adriianh.melo.ui.wrapped.cards.WrappedIntroCard
import com.github.adriianh.melo.ui.wrapped.cards.WrappedMinutesCard
import com.github.adriianh.melo.ui.wrapped.cards.WrappedPeakHourCard
import com.github.adriianh.melo.ui.wrapped.cards.WrappedSummaryCard
import com.github.adriianh.melo.ui.wrapped.cards.WrappedSummaryCustomizerSheet
import com.github.adriianh.melo.ui.wrapped.cards.WrappedTopSongsCard
import com.github.adriianh.melo.util.ImageExportOutcome
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.rememberIsScreenReaderEnabled
import com.github.adriianh.melo.util.rememberPlatformImageExporter
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

private const val WRAPPED_CARD_COUNT = 6
private const val AUTO_ADVANCE_DURATION_MS = 6_000
private const val DISMISS_DRAG_THRESHOLD_PX = 220f
private const val LEFT_TAP_ZONE_RATIO = 0.35f

@Composable
fun WrappedScreen(
    year: Int,
    reduceMotion: Boolean,
    onClose: () -> Unit,
    onShowFeedback: (String) -> Unit = {},
    viewModel: WrappedViewModel = koinViewModel(key = "wrapped-$year", parameters = { parametersOf(year) }),
) {
    val state by viewModel.uiState.collectAsState()
    val systemReduceMotion = rememberPrefersReducedMotion()
    val isScreenReaderEnabled = rememberIsScreenReaderEnabled()
    val exporter = rememberPlatformImageExporter()
    val copiedMsg = stringResource(Res.string.wrapped_export_copied)
    val savedMsg = stringResource(Res.string.wrapped_export_saved)
    val failedMsg = stringResource(Res.string.wrapped_export_failed)
    var exportRequest by remember { mutableStateOf<WrappedExportRequest?>(null) }

    val effectiveReduceMotion = reduceMotion || systemReduceMotion
    val autoAdvanceDisabled =
        shouldDisableWrappedAutoAdvance(
            reduceMotionSetting = reduceMotion,
            systemPrefersReducedMotion = systemReduceMotion,
            isScreenReaderEnabled = isScreenReaderEnabled,
        )

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f)),
        contentAlignment = Alignment.Center,
    ) {
        WrappedSummaryCaptureHost(
            request = exportRequest,
            exporter = exporter,
            onCompleted = { outcome ->
                exportRequest = null
                when (outcome) {
                    ImageExportOutcome.COPIED_TO_CLIPBOARD -> onShowFeedback(copiedMsg)
                    ImageExportOutcome.SAVED -> onShowFeedback(savedMsg)
                    ImageExportOutcome.FAILED -> onShowFeedback(failedMsg)
                    ImageExportOutcome.SHARED, ImageExportOutcome.CANCELLED -> Unit
                }
            },
        )

        when {
            state.isLoading -> {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }

            state.summary == null -> {
                WrappedEmptyOverlay(onClose = onClose)
            }

            else -> {
                val summary = state.summary!!
                WrappedStoryPager(
                    summary = summary,
                    palette = state.palette,
                    effectiveReduceMotion = effectiveReduceMotion,
                    autoAdvanceDisabled = autoAdvanceDisabled,
                    isExporting = exportRequest != null,
                    onClose = onClose,
                    onShareImage = { theme, config ->
                        exportRequest = WrappedExportRequest(summary, theme, config, WrappedExportMode.SHARE)
                    },
                    onSaveImage = { theme, config ->
                        exportRequest = WrappedExportRequest(summary, theme, config, WrappedExportMode.SAVE)
                    },
                )
            }
        }
    }
}

@Composable
internal fun WrappedStoryPager(
    summary: WrappedSummary,
    palette: WrappedPalette,
    effectiveReduceMotion: Boolean,
    autoAdvanceDisabled: Boolean,
    isExporting: Boolean,
    onClose: () -> Unit,
    onShareImage: (WrappedCardTheme, WrappedSummaryConfig) -> Unit = { _, _ -> },
    onSaveImage: (WrappedCardTheme, WrappedSummaryConfig) -> Unit = { _, _ -> },
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { WRAPPED_CARD_COUNT })
    val coroutineScope = rememberCoroutineScope()
    var isPaused by remember { mutableStateOf(false) }
    var dragDistance by remember { mutableFloatStateOf(0f) }
    var selectedPreset by remember { mutableStateOf(WrappedSummaryPreset.AUTO) }
    var customHue by remember { mutableFloatStateOf(260f) }
    var customDark by remember { mutableStateOf(false) }
    var summaryConfig by remember { mutableStateOf(WrappedSummaryConfig()) }
    var showCustomizer by remember { mutableStateOf(false) }
    val segmentProgress = remember { Animatable(0f) }

    val activePage = pagerState.currentPage
    val isLastPage = activePage == WRAPPED_CARD_COUNT - 1
    val activeSummaryTheme =
        remember(palette, selectedPreset, customHue, customDark) {
            palette.summaryThemeFor(selectedPreset, customHue, customDark)
        }

    LaunchedEffect(activePage, isPaused, autoAdvanceDisabled) {
        if (autoAdvanceDisabled || isLastPage) {
            segmentProgress.snapTo(1f)
            return@LaunchedEffect
        }
        if (isPaused) {
            segmentProgress.stop()
            return@LaunchedEffect
        }
        val remainingFraction = (1f - segmentProgress.value).coerceIn(0f, 1f)
        val durationMs = (AUTO_ADVANCE_DURATION_MS * remainingFraction).toInt().coerceAtLeast(1)
        segmentProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = LinearEasing),
        )
        if (!isPaused && activePage < WRAPPED_CARD_COUNT - 1) {
            segmentProgress.snapTo(0f)
            pagerState.animateScrollToPage(activePage + 1)
        }
    }

    LaunchedEffect(activePage) {
        if (!autoAdvanceDisabled && !isLastPage) {
            segmentProgress.snapTo(0f)
        }
    }

    val headerTint =
        if (activePage == 0) {
            palette.intro.onSurface
        } else {
            Color.White
        }

    Box(
        modifier =
            Modifier
                .fillMaxHeight()
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (dragDistance > DISMISS_DRAG_THRESHOLD_PX) onClose()
                            dragDistance = 0f
                        },
                        onDragCancel = { dragDistance = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            if (dragAmount > 0f) dragDistance += dragAmount
                        },
                    )
                },
    ) {
        HorizontalPager(
            state = pagerState,
            modifier =
                Modifier
                    .fillMaxSize()
                    .pointerInput(activePage, isLastPage) {
                        detectTapGestures(
                            onPress = {
                                isPaused = true
                                tryAwaitRelease()
                                isPaused = false
                            },
                            onTap = { offset ->
                                val tappedLeft = offset.x < size.width * LEFT_TAP_ZONE_RATIO
                                coroutineScope.launch {
                                    if (tappedLeft && activePage > 0) {
                                        pagerState.animateScrollToPage(activePage - 1)
                                    } else if (!tappedLeft && !isLastPage) {
                                        pagerState.animateScrollToPage(activePage + 1)
                                    }
                                }
                            },
                        )
                    },
        ) { page ->
            val isPageActive = activePage == page
            when (page) {
                0 ->
                    WrappedIntroCard(
                        summary = summary,
                        theme = palette.intro,
                        isActive = isPageActive,
                        reduceMotion = effectiveReduceMotion,
                    )
                1 ->
                    WrappedMinutesCard(
                        summary = summary,
                        theme = palette.minutes,
                        isActive = isPageActive,
                        reduceMotion = effectiveReduceMotion,
                    )
                2 ->
                    WrappedTopSongsCard(
                        summary = summary,
                        theme = palette.topSongs,
                        isActive = isPageActive,
                        reduceMotion = effectiveReduceMotion,
                    )
                3 ->
                    WrappedPeakHourCard(
                        summary = summary,
                        theme = palette.peakHour,
                        isActive = isPageActive,
                        reduceMotion = effectiveReduceMotion,
                    )
                4 ->
                    WrappedGenresCard(
                        summary = summary,
                        theme = palette.genres,
                        isActive = isPageActive,
                        reduceMotion = effectiveReduceMotion,
                    )
                else ->
                    WrappedSummaryCard(
                        summary = summary,
                        theme = activeSummaryTheme,
                        isExporting = isExporting,
                        onShareImage = { onShareImage(activeSummaryTheme, summaryConfig) },
                        onSaveImage = { onSaveImage(activeSummaryTheme, summaryConfig) },
                        palette = palette,
                        selectedPreset = selectedPreset,
                        customHue = customHue,
                        customDark = customDark,
                        config = summaryConfig,
                        onSelectPreset = { selectedPreset = it },
                        onOpenCustomizer = { showCustomizer = true },
                        isActive = isPageActive,
                        reduceMotion = effectiveReduceMotion,
                    )
            }
        }

        WrappedTopChrome(
            activePage = activePage,
            activeProgress = segmentProgress.value,
            tint = headerTint,
            onClose = onClose,
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding(),
        )

        if (showCustomizer && isLastPage) {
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
            )
        }
    }
}

@Composable
private fun WrappedTopChrome(
    activePage: Int,
    activeProgress: Float,
    tint: Color,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            repeat(WRAPPED_CARD_COUNT) { index ->
                val fill =
                    when {
                        index < activePage -> 1f
                        index == activePage -> activeProgress.coerceIn(0f, 1f)
                        else -> 0f
                    }
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(tint.copy(alpha = 0.25f)),
                ) {
                    if (fill > 0f) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(fill)
                                    .background(tint),
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text =
                    stringResource(
                        if (activePage == 0) Res.string.wrapped_brand_short else Res.string.wrapped_brand_full,
                    ),
                style = MeloType.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tint,
                modifier = Modifier.padding(start = 6.dp),
            )
            IconButton(
                onClick = onClose,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(Res.string.wrapped_a11y_close),
                    tint = tint,
                )
            }
        }
    }
}

@Composable
private fun WrappedEmptyOverlay(onClose: () -> Unit) {
    Column(
        modifier = Modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(Res.string.wrapped_insufficient_data),
            style = MeloType.body,
            color = Color.White,
        )
        IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(Res.string.wrapped_a11y_close),
                tint = Color.White,
            )
        }
    }
}
