@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.share

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.ShareCardStyle
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.share_custom_color_hex_placeholder
import com.github.adriianh.melo.resources.share_custom_color_section
import com.github.adriianh.melo.resources.share_custom_color_tone_dark
import com.github.adriianh.melo.resources.share_custom_color_tone_vibrant
import com.github.adriianh.melo.util.AccentColorExtractor
import com.github.adriianh.melo.util.ColorUtils
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

private val ShareRainbowStops =
    listOf(
        Color(0xFFFF4D4D),
        Color(0xFFFFD84D),
        Color(0xFF4DFF88),
        Color(0xFF4DD2FF),
        Color(0xFF8C4DFF),
        Color(0xFFFF4DB8),
        Color(0xFFFF4D4D),
    )

private val SharePresetColorArgbs =
    listOf(
        0xFF6C4DFFL, // Violet
        0xFF10B981L, // Emerald
        0xFFE11D48L, // Crimson
        0xFFF59E0BL, // Amber (vibrant)
        0xFF0EA5E9L, // Ocean
        0xFFEC4899L, // Magenta
        0xFF1E222BL, // Obsidian
        0xFFF2E8D5L, // Warm Paper
    )

@Composable
internal fun ShareCustomColorPicker(
    selectedArgb: Long,
    onSelectColor: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedColor = remember(selectedArgb) { Color(selectedArgb) }
    val hsl = remember(selectedArgb) { ColorUtils.rgbToHsl(selectedColor) }
    val blackContrast = remember(selectedArgb) { ColorUtils.contrastRatio(Color.Black, selectedColor) }
    val whiteContrast = remember(selectedArgb) { ColorUtils.contrastRatio(Color.White, selectedColor) }
    val isLightTone = blackContrast >= 4.5f && blackContrast >= whiteContrast
    var hexText by remember { mutableStateOf(formatShareHexColor(selectedArgb)) }

    LaunchedEffect(selectedArgb) {
        val canonical = formatShareHexColor(selectedArgb)
        if (parseShareHexColor(hexText) != selectedArgb) {
            hexText = canonical
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = ShareDialogColors.SurfaceCard,
        border = BorderStroke(1.dp, ShareDialogColors.Border),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ShareSectionLabel(text = stringResource(Res.string.share_custom_color_section))

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SharePresetColorArgbs.forEach { presetArgb ->
                    ShareColorPresetSwatch(
                        argb = presetArgb,
                        isSelected = presetArgb == selectedArgb,
                        onClick = { onSelectColor(presetArgb) },
                    )
                }
            }

            ShareHueRainbowSlider(
                hue = hsl[0],
                onHueChange = { newHue ->
                    val targetSat = hsl[1].takeIf { it >= 0.25f } ?: 0.78f
                    val targetLightness = if (isLightTone) 0.68f else 0.30f
                    val nextColor =
                        ColorUtils.hslToRgb(
                            hue = newHue,
                            saturation = targetSat,
                            lightness = targetLightness,
                        )
                    onSelectColor(nextColor.toOpaqueArgbLong())
                },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ShareHexColorField(
                    value = hexText,
                    previewColor = selectedColor,
                    onValueChange = { raw ->
                        val sanitized = sanitizeHexInput(raw)
                        hexText = sanitized
                        parseShareHexColor(sanitized)?.let(onSelectColor)
                    },
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ShareTonePill(
                        label = stringResource(Res.string.share_custom_color_tone_dark),
                        selected = !isLightTone,
                        onClick = {
                            val sat = hsl[1].takeIf { it >= 0.14f } ?: 0.62f
                            val next = ColorUtils.hslToRgb(hue = hsl[0], saturation = sat, lightness = 0.28f)
                            onSelectColor(next.toOpaqueArgbLong())
                        },
                    )
                    ShareTonePill(
                        label = stringResource(Res.string.share_custom_color_tone_vibrant),
                        selected = isLightTone,
                        onClick = {
                            val sat = hsl[1].takeIf { it >= 0.14f } ?: 0.78f
                            val next = ColorUtils.hslToRgb(hue = hsl[0], saturation = sat, lightness = 0.68f)
                            onSelectColor(next.toOpaqueArgbLong())
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ShareColorPresetSwatch(
    argb: Long,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val preview =
        remember(argb) {
            ShareCardPalette.resolve(
                style = ShareCardStyle.CUSTOM,
                coverPalette = AccentColorExtractor.fallback,
                customColor = Color(argb),
            )
        }
    val ringColor = if (isSelected) ShareDialogColors.Accent else ShareDialogColors.Border
    Box(
        modifier =
            Modifier
                .size(32.dp)
                .clip(CircleShape)
                .border(width = if (isSelected) 2.dp else 1.dp, color = ringColor, shape = CircleShape)
                .padding(3.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(preview.gradientTop, preview.gradientBottom)))
                .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = preview.onSurface,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}

@Composable
private fun ShareHueRainbowSlider(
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
            val barH = 11.dp.toPx()
            val barTop = (size.height - barH) / 2f
            drawRoundRect(
                brush = Brush.horizontalGradient(ShareRainbowStops),
                topLeft = Offset(0f, barTop),
                size = Size(size.width, barH),
                cornerRadius = CornerRadius(barH / 2f, barH / 2f),
            )
            val thumbR = 10.dp.toPx()
            val cx = (normalized * size.width).coerceIn(thumbR, size.width - thumbR)
            drawCircle(color = Color.White, radius = thumbR, center = Offset(cx, size.height / 2f))
            drawCircle(color = thumbColor, radius = thumbR - 2.5.dp.toPx(), center = Offset(cx, size.height / 2f))
        }
    }
}

@Composable
private fun ShareHexColorField(
    value: String,
    previewColor: Color,
    onValueChange: (String) -> Unit,
) {
    val isValid = parseShareHexColor(value) != null
    val borderColor = if (isValid) ShareDialogColors.Border else ShareDialogColors.ErrorText.copy(alpha = 0.7f)

    Row(
        modifier =
            Modifier
                .width(124.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(ShareDialogColors.SurfaceTrack)
                .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(previewColor)
                    .border(1.dp, ShareDialogColors.Border, CircleShape),
        )
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(
                    text = stringResource(Res.string.share_custom_color_hex_placeholder),
                    style = MeloType.labelMedium.copy(fontSize = 12.sp),
                    color = ShareDialogColors.TextMuted,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle =
                    MeloType.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ShareDialogColors.TextPrimary,
                    ),
                cursorBrush = SolidColor(ShareDialogColors.Accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ShareTonePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier =
            Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = if (selected) ShareDialogColors.ChipSelectedBg else ShareDialogColors.SurfaceTrack,
        border =
            BorderStroke(
                1.dp,
                if (selected) ShareDialogColors.ChipSelectedBorder else ShareDialogColors.Border,
            ),
    ) {
        Text(
            text = label,
            style = MeloType.labelSmall.copy(fontSize = 11.5.sp),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) ShareDialogColors.ChipSelectedText else ShareDialogColors.TextSecondary,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
        )
    }
}

private fun sanitizeHexInput(raw: String): String {
    val body = raw.uppercase().filter { it in '0'..'9' || it in 'A'..'F' }.take(6)
    return if (raw.isEmpty()) "" else "#$body"
}

private fun Color.toOpaqueArgbLong(): Long = 0xFF000000L or (toArgb().toLong() and 0xFFFFFFL)
