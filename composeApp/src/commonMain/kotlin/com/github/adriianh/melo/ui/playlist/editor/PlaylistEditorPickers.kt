@file:Suppress(
    "CyclomaticComplexMethod",
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.playlist.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.github.adriianh.core.domain.model.PlaylistIcon
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_clear_search
import com.github.adriianh.melo.resources.common_action_cancel
import com.github.adriianh.melo.resources.playlist_editor_accent_custom
import com.github.adriianh.melo.resources.playlist_editor_crop_apply
import com.github.adriianh.melo.resources.playlist_editor_custom_emoji_apply
import com.github.adriianh.melo.resources.playlist_editor_custom_emoji_placeholder
import com.github.adriianh.melo.resources.playlist_editor_icon_search_placeholder
import com.github.adriianh.melo.resources.playlist_editor_icon_tab_emojis
import com.github.adriianh.melo.resources.playlist_editor_icon_tab_icons
import com.github.adriianh.melo.util.LocalMeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

private val PopoverShape = RoundedCornerShape(14.dp)
private val ColorPopoverWidth = 300.dp
private val IconPopoverWidth = 340.dp
private const val PICKER_GRID_COLUMNS = 6
private val HueGradientBrush =
    Brush.horizontalGradient(
        listOf(
            Color(0xFFFF0000),
            Color(0xFFFFFF00),
            Color(0xFF00FF00),
            Color(0xFF00FFFF),
            Color(0xFF0000FF),
            Color(0xFFFF00FF),
            Color(0xFFFF0000),
        ),
    )

@Composable
internal fun PlaylistColorPickerPopover(
    initialColor: Color,
    isCompact: Boolean,
    onPreviewColor: (Color) -> Unit,
    onConfirm: (Color) -> Unit,
    onDismiss: () -> Unit,
) {
    val initialHsv = remember(initialColor) { colorToHsv(initialColor) }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1].coerceAtLeast(0.25f)) }
    var brightness by remember { mutableFloatStateOf(initialHsv[2].coerceAtLeast(0.45f)) }
    val previewColor = Color.hsv(hue, saturation, brightness)
    val hexLabel =
        remember(previewColor) {
            val rgb = previewColor.toArgb() and 0xFFFFFF
            "#${rgb.toString(16).uppercase().padStart(6, '0')}"
        }

    PopoverOrDialogHost(
        isCompact = isCompact,
        width = ColorPopoverWidth,
        onDismiss = onDismiss,
    ) {
        val meloColors = LocalMeloColors.current
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(Res.string.playlist_editor_accent_custom),
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = meloColors.textPrimary,
                )
                Text(
                    text = hexLabel,
                    style = MeloType.labelSmall,
                    color = meloColors.textMuted,
                )
            }

            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(previewColor)
                        .border(1.dp, meloColors.border, RoundedCornerShape(10.dp)),
            )

            val saturationBrush =
                remember(hue, brightness) {
                    Brush.horizontalGradient(
                        listOf(
                            Color.hsv(hue, 0.1f, brightness),
                            Color.hsv(hue, 1f, brightness),
                        ),
                    )
                }
            val brightnessBrush =
                remember(hue, saturation) {
                    Brush.horizontalGradient(
                        listOf(
                            Color.hsv(hue, saturation, 0.35f),
                            Color.hsv(hue, saturation, 1f),
                        ),
                    )
                }

            GradientColorSlider(
                value = hue,
                valueRange = 0f..360f,
                trackBrush = HueGradientBrush,
                thumbColor = Color.hsv(hue, 1f, 1f),
                onValueChange = {
                    hue = it
                    onPreviewColor(Color.hsv(hue, saturation, brightness))
                },
            )
            GradientColorSlider(
                value = saturation,
                valueRange = 0.1f..1f,
                trackBrush = saturationBrush,
                thumbColor = previewColor,
                onValueChange = {
                    saturation = it
                    onPreviewColor(Color.hsv(hue, saturation, brightness))
                },
            )
            GradientColorSlider(
                value = brightness,
                valueRange = 0.35f..1f,
                trackBrush = brightnessBrush,
                thumbColor = previewColor,
                onValueChange = {
                    brightness = it
                    onPreviewColor(Color.hsv(hue, saturation, brightness))
                },
            )

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth(),
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.common_action_cancel), color = meloColors.textSecondary)
                }
                Button(
                    onClick = { onConfirm(previewColor) },
                    colors = ButtonDefaults.buttonColors(containerColor = previewColor, contentColor = Color.Black),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Text(stringResource(Res.string.playlist_editor_crop_apply), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun GradientColorSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    trackBrush: Brush,
    thumbColor: Color,
    onValueChange: (Float) -> Unit,
) {
    val meloColors = LocalMeloColors.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.fillMaxWidth().height(32.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(trackBrush)
                    .border(1.dp, meloColors.border, CircleShape),
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors =
                SliderDefaults.colors(
                    thumbColor = thumbColor,
                    activeTrackColor = Color.Transparent,
                    inactiveTrackColor = Color.Transparent,
                ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun PlaylistIconPickerPopover(
    selectedIcon: PlaylistIcon?,
    accent: Color,
    isCompact: Boolean,
    onSelect: (PlaylistIcon) -> Unit,
    onDismiss: () -> Unit,
) {
    var iconCatalog by remember { mutableStateOf(PlaylistIconCatalog(PlaylistIconRegistry.fallbackMetadata())) }
    var emojiCatalog by remember { mutableStateOf(PlaylistEmojiCatalog()) }
    var tab by remember { mutableIntStateOf(if (selectedIcon is PlaylistIcon.Emoji) 1 else 0) }
    var searchQuery by remember { mutableStateOf("") }
    var customEmojiInput by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        iconCatalog = PlaylistCatalogLoader.loadIconCatalog()
        emojiCatalog = PlaylistCatalogLoader.loadEmojiCatalog()
    }

    val normalizedQuery = searchQuery.trim().lowercase()
    val filteredIcons =
        remember(iconCatalog, normalizedQuery) {
            if (normalizedQuery.isEmpty()) {
                iconCatalog.icons
            } else {
                iconCatalog.icons.filter { meta ->
                    meta.id.contains(normalizedQuery, ignoreCase = true) ||
                        meta.keywords.any { it.contains(normalizedQuery, ignoreCase = true) }
                }
            }
        }
    val filteredEmojiCategories =
        remember(emojiCatalog, normalizedQuery) {
            if (normalizedQuery.isEmpty()) {
                emojiCatalog.categories
            } else {
                emojiCatalog.categories.mapNotNull { category ->
                    val matches =
                        category.emojis.filter { item ->
                            item.char.contains(normalizedQuery) ||
                                item.keywords.any { it.contains(normalizedQuery, ignoreCase = true) }
                        }
                    if (matches.isEmpty()) null else category.copy(emojis = matches)
                }
            }
        }

    PopoverOrDialogHost(
        isCompact = isCompact,
        width = IconPopoverWidth,
        onDismiss = onDismiss,
    ) {
        val meloColors = LocalMeloColors.current
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PickerSearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = stringResource(Res.string.playlist_editor_icon_search_placeholder),
            )

            PrimaryTabRow(
                selectedTabIndex = tab,
                containerColor = Color.Transparent,
                contentColor = accent,
            ) {
                Tab(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    text = { Text(stringResource(Res.string.playlist_editor_icon_tab_icons)) },
                )
                Tab(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    text = { Text(stringResource(Res.string.playlist_editor_icon_tab_emojis)) },
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 240.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (tab == 0) {
                    val resolvedIcons =
                        remember(filteredIcons) {
                            filteredIcons.mapNotNull { meta ->
                                PlaylistIconRegistry.resolve(meta.id)?.let { meta to it }
                            }
                        }
                    PickerUniformGrid(items = resolvedIcons, columns = PICKER_GRID_COLUMNS) { (meta, vector) ->
                        val isSelected = selectedIcon is PlaylistIcon.Vector && selectedIcon.id == meta.id
                        PickerTile(
                            label = meta.id,
                            isSelected = isSelected,
                            accent = accent,
                            onClick = { onSelect(PlaylistIcon.Vector(meta.id)) },
                            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                        ) {
                            Icon(
                                imageVector = vector,
                                contentDescription = null,
                                tint = if (isSelected) accent else meloColors.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                } else {
                    filteredEmojiCategories.forEach { category ->
                        PickerUniformGrid(items = category.emojis, columns = PICKER_GRID_COLUMNS) { item ->
                            val isSelected = selectedIcon is PlaylistIcon.Emoji && selectedIcon.value == item.char
                            PickerTile(
                                label = item.char,
                                isSelected = isSelected,
                                accent = accent,
                                onClick = { onSelect(PlaylistIcon.Emoji(item.char)) },
                                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                            ) {
                                Text(text = item.char, fontSize = 18.sp)
                            }
                        }
                    }
                }
            }

            if (tab == 1) {
                HorizontalDivider(color = meloColors.menuDivider)
                CustomEmojiInputRow(
                    value = customEmojiInput,
                    onValueChange = { customEmojiInput = it },
                    accent = accent,
                    onApply = { emoji ->
                        onSelect(PlaylistIcon.Emoji(emoji))
                    },
                )
            }
        }
    }
}

@Composable
private fun CustomEmojiInputRow(
    value: String,
    onValueChange: (String) -> Unit,
    accent: Color,
    onApply: (String) -> Unit,
) {
    val meloColors = LocalMeloColors.current
    val extracted = remember(value) { extractCustomEmoji(value) }
    val shape = RoundedCornerShape(10.dp)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier =
                Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(shape)
                    .background(meloColors.textPrimary.copy(alpha = 0.06f))
                    .border(1.dp, meloColors.border, shape)
                    .padding(horizontal = 10.dp),
        ) {
            if (value.isEmpty()) {
                Text(
                    text = stringResource(Res.string.playlist_editor_custom_emoji_placeholder),
                    style = MeloType.labelSmall.copy(fontSize = 12.sp),
                    color = meloColors.textMuted,
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MeloType.body.copy(fontSize = 14.sp, color = meloColors.textPrimary),
                cursorBrush = SolidColor(accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Button(
            onClick = { extracted?.let(onApply) },
            enabled = extracted != null,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
            modifier = Modifier.height(36.dp),
        ) {
            Text(
                text = extracted ?: stringResource(Res.string.playlist_editor_custom_emoji_apply),
                style = MeloType.labelSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun PickerSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
) {
    val meloColors = LocalMeloColors.current
    val shape = RoundedCornerShape(10.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .height(36.dp)
                .clip(shape)
                .background(meloColors.textPrimary.copy(alpha = 0.06f))
                .border(1.dp, meloColors.border, shape)
                .padding(horizontal = 10.dp),
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = meloColors.textMuted,
            modifier = Modifier.size(15.dp),
        )
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MeloType.labelSmall.copy(fontSize = 12.5.sp),
                    color = meloColors.textMuted,
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MeloType.labelSmall.copy(fontSize = 12.5.sp, color = meloColors.textPrimary),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                imageVector = Icons.Default.Clear,
                contentDescription = stringResource(Res.string.a11y_clear_search),
                tint = meloColors.textMuted,
                modifier = Modifier.size(15.dp).clickable { onQueryChange("") },
            )
        }
    }
}

@Composable
private fun <T> PickerUniformGrid(
    items: List<T>,
    columns: Int,
    itemContent: @Composable (T) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        items.chunked(columns).forEach { rowItems ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                rowItems.forEach { item ->
                    Box(modifier = Modifier.weight(1f)) {
                        itemContent(item)
                    }
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PickerTile(
    label: String,
    isSelected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val meloColors = LocalMeloColors.current
    val shape = RoundedCornerShape(10.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .clip(shape)
                .background(if (isSelected) accent.copy(alpha = 0.16f) else Color.Transparent)
                .border(1.dp, if (isSelected) accent else meloColors.border, shape)
                .semantics {
                    contentDescription = label
                    selected = isSelected
                }.clickable(role = Role.RadioButton, onClick = onClick),
    ) {
        content()
    }
}

@Composable
private fun PopoverOrDialogHost(
    isCompact: Boolean,
    width: Dp,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val meloColors = LocalMeloColors.current
    val popupSurface = if (meloColors.isDark) meloColors.menuPopupSurface else meloColors.surface1
    val popupBorder = if (meloColors.isDark) meloColors.menuPopupBorder else meloColors.borderStrong

    if (isCompact) {
        Dialog(onDismissRequest = onDismiss) {
            Surface(
                shape = PopoverShape,
                color = popupSurface,
                border = BorderStroke(1.dp, popupBorder),
                shadowElevation = 12.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                content()
            }
        }
    } else {
        val density = LocalDensity.current
        val marginPx = with(density) { 8.dp.roundToPx() }
        val positionProvider = remember(marginPx) { FloatingPickerPositionProvider(marginPx) }
        Popup(
            popupPositionProvider = positionProvider,
            onDismissRequest = onDismiss,
            properties = PopupProperties(focusable = true, dismissOnBackPress = true, dismissOnClickOutside = true),
        ) {
            Surface(
                modifier = Modifier.width(width),
                shape = PopoverShape,
                color = popupSurface,
                border = BorderStroke(1.dp, popupBorder),
                shadowElevation = 12.dp,
            ) {
                content()
            }
        }
    }
}

private class FloatingPickerPositionProvider(
    private val marginPx: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val maxX = (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx)
        val x = (anchorBounds.right - popupContentSize.width).coerceIn(marginPx, maxX)
        val aboveY = anchorBounds.top - popupContentSize.height - marginPx
        val belowY = anchorBounds.bottom + marginPx
        val maxY = (windowSize.height - popupContentSize.height - marginPx).coerceAtLeast(marginPx)
        val y =
            when {
                aboveY >= marginPx -> aboveY
                belowY + popupContentSize.height + marginPx <= windowSize.height -> belowY
                else -> aboveY.coerceIn(marginPx, maxY)
            }
        return IntOffset(x, y)
    }
}

private fun colorToHsv(color: Color): FloatArray {
    val r = color.red
    val g = color.green
    val b = color.blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val h =
        when {
            delta == 0f -> 0f
            max == r -> 60f * (((g - b) / delta) % 6f)
            max == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }
    val s = if (max == 0f) 0f else delta / max
    return floatArrayOf(h, s, max)
}
