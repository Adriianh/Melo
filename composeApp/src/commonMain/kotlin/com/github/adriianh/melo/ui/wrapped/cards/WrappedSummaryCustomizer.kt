@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.wrapped.cards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.wrapped_summary_customize_action
import com.github.adriianh.melo.resources.wrapped_summary_customize_color_section
import com.github.adriianh.melo.resources.wrapped_summary_customize_content_section
import com.github.adriianh.melo.resources.wrapped_summary_customize_done
import com.github.adriianh.melo.resources.wrapped_summary_customize_title
import com.github.adriianh.melo.resources.wrapped_summary_style_dark
import com.github.adriianh.melo.resources.wrapped_summary_style_vibrant
import com.github.adriianh.melo.resources.wrapped_summary_toggle_artists
import com.github.adriianh.melo.resources.wrapped_summary_toggle_chart
import com.github.adriianh.melo.resources.wrapped_summary_toggle_cover
import com.github.adriianh.melo.resources.wrapped_summary_toggle_genre
import com.github.adriianh.melo.resources.wrapped_summary_toggle_hour
import com.github.adriianh.melo.resources.wrapped_summary_toggle_minutes
import com.github.adriianh.melo.resources.wrapped_summary_toggle_songs
import com.github.adriianh.melo.ui.wrapped.WrappedColors
import com.github.adriianh.melo.ui.wrapped.WrappedPalette
import com.github.adriianh.melo.ui.wrapped.WrappedSummaryConfig
import com.github.adriianh.melo.ui.wrapped.WrappedSummaryPreset
import com.github.adriianh.melo.util.ColorUtils
import com.github.adriianh.melo.util.MeloMotion
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

private val RainbowStops =
    listOf(
        Color(0xFFFF4D4D),
        Color(0xFFFFD84D),
        Color(0xFF4DFF88),
        Color(0xFF4DD2FF),
        Color(0xFF8C4DFF),
        Color(0xFFFF4DB8),
        Color(0xFFFF4D4D),
    )

@Composable
internal fun WrappedSummaryColorBar(
    palette: WrappedPalette,
    selectedPreset: WrappedSummaryPreset,
    customHue: Float,
    customDark: Boolean,
    onSelectPreset: (WrappedSummaryPreset) -> Unit,
    onOpenCustomizer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WrappedSummaryPreset.entries.forEach { preset ->
                val isSelected = preset == selectedPreset
                val previewTheme = palette.summaryThemeFor(preset, customHue, customDark)
                PresetSwatchCircle(
                    preset = preset,
                    topColor = previewTheme.gradientTop,
                    bottomColor = previewTheme.gradientBottom,
                    isSelected = isSelected,
                    onClick = {
                        onSelectPreset(preset)
                        if (preset == WrappedSummaryPreset.CUSTOM) {
                            onOpenCustomizer()
                        }
                    },
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        val customizeInteraction = remember { MutableInteractionSource() }
        val customizeHovered by customizeInteraction.collectIsHoveredAsState()
        Row(
            modifier =
                Modifier
                    .hoverable(customizeInteraction)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = if (customizeHovered) 0.18f else 0.10f))
                    .border(
                        1.dp,
                        Color.White.copy(alpha = if (customizeHovered) 0.36f else 0.20f),
                        RoundedCornerShape(999.dp),
                    ).clickable(onClick = onOpenCustomizer)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = stringResource(Res.string.wrapped_summary_customize_action),
                style = MeloType.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WrappedSummaryCustomizerSheet(
    palette: WrappedPalette,
    selectedPreset: WrappedSummaryPreset,
    customHue: Float,
    customDark: Boolean,
    config: WrappedSummaryConfig,
    onSelectPreset: (WrappedSummaryPreset) -> Unit,
    onCustomHueChange: (Float) -> Unit,
    onCustomDarkChange: (Boolean) -> Unit,
    onConfigChange: (WrappedSummaryConfig) -> Unit,
    onDismiss: () -> Unit,
    floating: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enter.animateTo(1f, tween(durationMillis = 220, easing = MeloMotion.EmphasizedDecelerateEasing))
    }
    val sheetShape = if (floating) RoundedCornerShape(24.dp) else RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val sheetModifier =
        if (floating) {
            Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
        } else {
            Modifier.fillMaxWidth()
        }
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f * enter.value))
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { onDismiss() })
                }.then(if (floating) Modifier.padding(24.dp) else Modifier),
        contentAlignment = if (floating) Alignment.Center else Alignment.BottomCenter,
    ) {
        Surface(
            color = WrappedColors.SurfaceDialog,
            shape = sheetShape,
            border = if (floating) BorderStroke(1.dp, WrappedColors.BorderDialog) else null,
            tonalElevation = 6.dp,
            modifier =
                sheetModifier
                    .graphicsLayer {
                        val t = enter.value
                        alpha = t
                        if (floating) {
                            val s = 0.95f + 0.05f * t
                            scaleX = s
                            scaleY = s
                        } else {
                            translationY = (1f - t) * 48f
                        }
                    }.pointerInput(Unit) {
                        detectTapGestures(onTap = {})
                    },
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.wrapped_summary_customize_title),
                        style = MeloType.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = stringResource(Res.string.wrapped_summary_customize_done),
                            style = MeloType.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(Res.string.wrapped_summary_customize_color_section),
                        style = MeloType.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.72f),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        WrappedSummaryPreset.entries.forEach { preset ->
                            val previewTheme = palette.summaryThemeFor(preset, customHue, customDark)
                            PresetSwatchCircle(
                                preset = preset,
                                topColor = previewTheme.gradientTop,
                                bottomColor = previewTheme.gradientBottom,
                                isSelected = preset == selectedPreset,
                                onClick = { onSelectPreset(preset) },
                            )
                        }
                    }

                    HueRainbowSlider(
                        hue = customHue,
                        onHueChange = { newHue ->
                            onCustomHueChange(newHue)
                            if (selectedPreset != WrappedSummaryPreset.CUSTOM) {
                                onSelectPreset(WrappedSummaryPreset.CUSTOM)
                            }
                        },
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StyleModeChip(
                            label = stringResource(Res.string.wrapped_summary_style_vibrant),
                            selected = selectedPreset == WrappedSummaryPreset.CUSTOM && !customDark,
                            onClick = {
                                onCustomDarkChange(false)
                                onSelectPreset(WrappedSummaryPreset.CUSTOM)
                            },
                        )
                        StyleModeChip(
                            label = stringResource(Res.string.wrapped_summary_style_dark),
                            selected = selectedPreset == WrappedSummaryPreset.CUSTOM && customDark,
                            onClick = {
                                onCustomDarkChange(true)
                                onSelectPreset(WrappedSummaryPreset.CUSTOM)
                            },
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(Res.string.wrapped_summary_customize_content_section),
                        style = MeloType.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.72f),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ContentToggleChip(
                            label = stringResource(Res.string.wrapped_summary_toggle_cover),
                            checked = config.showCoverArt,
                            enabled = true,
                            onToggle = { onConfigChange(config.copy(showCoverArt = !config.showCoverArt)) },
                        )
                        ContentToggleChip(
                            label = stringResource(Res.string.wrapped_summary_toggle_artists),
                            checked = config.showTopArtists,
                            enabled = config.canDisable(config.showTopArtists),
                            onToggle = { onConfigChange(config.copy(showTopArtists = !config.showTopArtists)) },
                        )
                        ContentToggleChip(
                            label = stringResource(Res.string.wrapped_summary_toggle_songs),
                            checked = config.showTopSongs,
                            enabled = config.canDisable(config.showTopSongs),
                            onToggle = { onConfigChange(config.copy(showTopSongs = !config.showTopSongs)) },
                        )
                        ContentToggleChip(
                            label = stringResource(Res.string.wrapped_summary_toggle_minutes),
                            checked = config.showMinutes,
                            enabled = config.canDisable(config.showMinutes),
                            onToggle = { onConfigChange(config.copy(showMinutes = !config.showMinutes)) },
                        )
                        ContentToggleChip(
                            label = stringResource(Res.string.wrapped_summary_toggle_genre),
                            checked = config.showTopGenre,
                            enabled = config.canDisable(config.showTopGenre),
                            onToggle = { onConfigChange(config.copy(showTopGenre = !config.showTopGenre)) },
                        )
                        ContentToggleChip(
                            label = stringResource(Res.string.wrapped_summary_toggle_hour),
                            checked = config.showPeakHour,
                            enabled = config.canDisable(config.showPeakHour),
                            onToggle = { onConfigChange(config.copy(showPeakHour = !config.showPeakHour)) },
                        )
                        ContentToggleChip(
                            label = stringResource(Res.string.wrapped_summary_toggle_chart),
                            checked = config.showMonthlyChart,
                            enabled = config.canDisable(config.showMonthlyChart),
                            onToggle = { onConfigChange(config.copy(showMonthlyChart = !config.showMonthlyChart)) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetSwatchCircle(
    preset: WrappedSummaryPreset,
    topColor: Color,
    bottomColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val fillBrush =
        if (preset == WrappedSummaryPreset.CUSTOM) {
            Brush.sweepGradient(RainbowStops)
        } else {
            Brush.linearGradient(listOf(topColor, bottomColor))
        }
    val ringColor = if (isSelected) Color.White else Color.White.copy(alpha = 0.24f)
    Box(
        modifier =
            Modifier
                .size(32.dp)
                .clip(CircleShape)
                .border(width = if (isSelected) 2.dp else 1.dp, color = ringColor, shape = CircleShape)
                .padding(3.dp)
                .clip(CircleShape)
                .background(fillBrush)
                .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected && preset != WrappedSummaryPreset.CUSTOM) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = if (ColorUtils.contrastRatio(Color.White, topColor) >= 3f) Color.White else Color.Black,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun HueRainbowSlider(
    hue: Float,
    onHueChange: (Float) -> Unit,
) {
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    val normalized = ((hue % 360f) + 360f) % 360f / 360f
    val thumbColor = ColorUtils.hslToRgb(hue = hue, saturation = 0.85f, lightness = 0.56f)

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(28.dp)
                .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                        onHueChange(frac * 360f)
                    }
                }.pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val frac = (change.position.x / trackWidthPx).coerceIn(0f, 1f)
                        onHueChange(frac * 360f)
                    }
                },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val barH = 12.dp.toPx()
            val barTop = (size.height - barH) / 2f
            drawRoundRect(
                brush = Brush.horizontalGradient(RainbowStops),
                topLeft = Offset(0f, barTop),
                size = Size(size.width, barH),
                cornerRadius = CornerRadius(barH / 2f, barH / 2f),
            )
            val thumbR = 11.dp.toPx()
            val cx = (normalized * size.width).coerceIn(thumbR, size.width - thumbR)
            drawCircle(color = Color.White, radius = thumbR, center = Offset(cx, size.height / 2f))
            drawCircle(color = thumbColor, radius = thumbR - 2.5.dp.toPx(), center = Offset(cx, size.height / 2f))
        }
    }
}

@Composable
private fun StyleModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text = label, style = MeloType.labelMedium) },
        colors =
            FilterChipDefaults.filterChipColors(
                containerColor = Color.White.copy(alpha = 0.08f),
                labelColor = Color.White.copy(alpha = 0.82f),
                selectedContainerColor = Color.White,
                selectedLabelColor = Color(0xFF141416),
            ),
    )
}

@Composable
private fun ContentToggleChip(
    label: String,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    FilterChip(
        selected = checked,
        enabled = enabled,
        onClick = onToggle,
        label = { Text(text = label, style = MeloType.labelMedium) },
        leadingIcon =
            if (checked) {
                {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                }
            } else {
                null
            },
        colors =
            FilterChipDefaults.filterChipColors(
                containerColor = Color.White.copy(alpha = 0.08f),
                labelColor = Color.White.copy(alpha = 0.78f),
                selectedContainerColor = Color.White.copy(alpha = 0.22f),
                selectedLabelColor = Color.White,
                selectedLeadingIconColor = Color.White,
            ),
    )
}
