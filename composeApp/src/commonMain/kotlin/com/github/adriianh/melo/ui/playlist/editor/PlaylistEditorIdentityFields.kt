@file:Suppress(
    "CyclomaticComplexMethod",
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.playlist.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.MAX_PLAYLIST_DESCRIPTION_LENGTH
import com.github.adriianh.core.domain.model.MAX_PLAYLIST_NAME_LENGTH
import com.github.adriianh.core.domain.model.MAX_PLAYLIST_TAGS
import com.github.adriianh.core.domain.model.PlaylistAccent
import com.github.adriianh.core.domain.model.PlaylistDestination
import com.github.adriianh.core.domain.model.PlaylistIcon
import com.github.adriianh.core.domain.model.PlaylistTag
import com.github.adriianh.core.domain.model.PlaylistTagGroup
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.common_action_cancel
import com.github.adriianh.melo.resources.common_action_save
import com.github.adriianh.melo.resources.playlist_editor_accent_auto
import com.github.adriianh.melo.resources.playlist_editor_accent_custom
import com.github.adriianh.melo.resources.playlist_editor_accent_label
import com.github.adriianh.melo.resources.playlist_editor_description_label
import com.github.adriianh.melo.resources.playlist_editor_description_placeholder
import com.github.adriianh.melo.resources.playlist_editor_destination_label
import com.github.adriianh.melo.resources.playlist_editor_destination_local
import com.github.adriianh.melo.resources.playlist_editor_destination_youtube
import com.github.adriianh.melo.resources.playlist_editor_icon_label
import com.github.adriianh.melo.resources.playlist_editor_icon_more
import com.github.adriianh.melo.resources.playlist_editor_icon_none
import com.github.adriianh.melo.resources.playlist_editor_icon_tab_emojis
import com.github.adriianh.melo.resources.playlist_editor_icon_tab_icons
import com.github.adriianh.melo.resources.playlist_editor_name_duplicate_warning
import com.github.adriianh.melo.resources.playlist_editor_name_label
import com.github.adriianh.melo.resources.playlist_editor_name_placeholder
import com.github.adriianh.melo.resources.playlist_editor_tags_label
import com.github.adriianh.melo.util.LocalMeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

private val DuplicateWarningColor = Color(0xFFE6A23C)
private val RainbowBrush =
    Brush.sweepGradient(
        listOf(
            Color(0xFFFF6B6B),
            Color(0xFFF3D250),
            Color(0xFF34D399),
            Color(0xFF38BDF8),
            Color(0xFFA29BFE),
            Color(0xFFED4C9F),
            Color(0xFFFF6B6B),
        ),
    )

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlaylistDestinationSelector(
    available: List<PlaylistDestination>,
    selected: Set<PlaylistDestination>,
    resolvedAccent: Color,
    onToggle: (PlaylistDestination) -> Unit,
) {
    if (available.size <= 1) return
    val meloColors = LocalMeloColors.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(Res.string.playlist_editor_destination_label),
            style = MeloType.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = meloColors.textPrimary,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            available.forEach { dest ->
                val isSelected = dest in selected
                val label =
                    when (dest) {
                        PlaylistDestination.LOCAL -> stringResource(Res.string.playlist_editor_destination_local)
                        PlaylistDestination.YOUTUBE_MUSIC ->
                            stringResource(Res.string.playlist_editor_destination_youtube)
                    }
                PlaylistToggleChip(
                    label = label,
                    selected = isSelected,
                    enabled = true,
                    accent = resolvedAccent,
                    onClick = { onToggle(dest) },
                )
            }
        }
    }
}

@Composable
internal fun PlaylistNameAndDescriptionFields(
    state: PlaylistEditorState,
    resolvedAccent: Color,
    nameFocusRequester: FocusRequester,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
) {
    val meloColors = LocalMeloColors.current
    val fieldColors =
        OutlinedTextFieldDefaults.colors(
            focusedBorderColor = resolvedAccent,
            unfocusedBorderColor = meloColors.border,
            focusedContainerColor = meloColors.surface2,
            unfocusedContainerColor = meloColors.surface2,
            focusedTextColor = meloColors.textPrimary,
            unfocusedTextColor = meloColors.textPrimary,
            cursorColor = resolvedAccent,
        )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(Res.string.playlist_editor_name_label),
                style = MeloType.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = meloColors.textPrimary,
            )
            OutlinedTextField(
                value = state.name,
                onValueChange = onNameChange,
                enabled = state.canEditName,
                singleLine = true,
                placeholder = {
                    Text(
                        text = stringResource(Res.string.playlist_editor_name_placeholder),
                        style = MeloType.body,
                        color = meloColors.textMuted,
                    )
                },
                trailingIcon = {
                    Text(
                        text = "${state.name.length}/$MAX_PLAYLIST_NAME_LENGTH",
                        style = MeloType.labelSmall,
                        color = meloColors.textMuted,
                        modifier = Modifier.padding(end = 12.dp),
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().focusRequester(nameFocusRequester),
            )
            if (state.isDuplicateName) {
                Text(
                    text = stringResource(Res.string.playlist_editor_name_duplicate_warning),
                    style = MeloType.labelSmall,
                    color = DuplicateWarningColor,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(Res.string.playlist_editor_description_label),
                style = MeloType.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = meloColors.textPrimary,
            )
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = state.description,
                    onValueChange = onDescriptionChange,
                    minLines = 2,
                    maxLines = 4,
                    placeholder = {
                        Text(
                            text = stringResource(Res.string.playlist_editor_description_placeholder),
                            style = MeloType.body,
                            color = meloColors.textMuted,
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "${state.description.length}/$MAX_PLAYLIST_DESCRIPTION_LENGTH",
                    style = MeloType.labelSmall,
                    color = meloColors.textMuted,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 8.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlaylistTagsPicker(
    selectedTags: List<String>,
    resolvedAccent: Color,
    onToggleTag: (String) -> Unit,
    showHeader: Boolean = true,
) {
    val meloColors = LocalMeloColors.current
    val atLimit = selectedTags.size >= MAX_PLAYLIST_TAGS
    val moodTags = remember { PlaylistTag.entries.filter { it.group == PlaylistTagGroup.MOOD } }
    val genreTags = remember { PlaylistTag.entries.filter { it.group == PlaylistTagGroup.GENRE } }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showHeader) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(Res.string.playlist_editor_tags_label),
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = meloColors.textPrimary,
                )
                Text(
                    text = "${selectedTags.size}/$MAX_PLAYLIST_TAGS",
                    style = MeloType.labelSmall,
                    color = meloColors.textMuted,
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            moodTags.forEach { tag ->
                val isSelected = tag.id in selectedTags
                PlaylistToggleChip(
                    label = stringResource(tag.labelRes()),
                    selected = isSelected,
                    enabled = isSelected || !atLimit,
                    accent = resolvedAccent,
                    onClick = { onToggleTag(tag.id) },
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            genreTags.forEach { tag ->
                val isSelected = tag.id in selectedTags
                PlaylistToggleChip(
                    label = stringResource(tag.labelRes()),
                    selected = isSelected,
                    enabled = isSelected || !atLimit,
                    accent = resolvedAccent,
                    onClick = { onToggleTag(tag.id) },
                )
            }
        }
    }
}

@Composable
private fun PlaylistToggleChip(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val meloColors = LocalMeloColors.current
    val shape = RoundedCornerShape(18.dp)
    val bgColor = if (selected) accent.copy(alpha = 0.16f) else Color.Transparent
    val borderColor = if (selected) accent else meloColors.borderStrong
    val textColor = if (selected) accent else meloColors.textPrimary

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier =
            Modifier
                .heightIn(min = 34.dp)
                .alpha(if (enabled) 1f else 0.42f)
                .clip(shape)
                .background(bgColor)
                .border(1.dp, borderColor, shape)
                .semantics { this.selected = selected }
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp),
            )
        }
        Text(
            text = label,
            style = MeloType.labelSmall.copy(fontSize = 12.5.sp),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = textColor,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlaylistAccentAndIconPickers(
    accent: PlaylistAccent,
    icon: PlaylistIcon?,
    resolvedAccent: Color,
    onSelectAccent: (PlaylistAccent) -> Unit,
    onSelectIcon: (PlaylistIcon?) -> Unit,
) {
    val meloColors = LocalMeloColors.current
    var showCustomColorDialog by remember { mutableStateOf(false) }
    var showMoreIconsDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(Res.string.playlist_editor_accent_label),
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = meloColors.textPrimary,
                )
                Text(
                    text = "· ${stringResource(resolvePlaylistAccentLabelRes(accent))}",
                    style = MeloType.labelSmall,
                    color = meloColors.textMuted,
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val autoLabel = stringResource(Res.string.playlist_editor_accent_auto)
                AccentSwatchButton(
                    label = autoLabel,
                    isSelected = accent is PlaylistAccent.Auto,
                    brush = RainbowBrush,
                    solidColor = null,
                    onClick = { onSelectAccent(PlaylistAccent.Auto) },
                )
                PLAYLIST_ACCENT_PRESETS.forEach { preset ->
                    AccentSwatchButton(
                        label = stringResource(preset.labelRes),
                        isSelected = accent is PlaylistAccent.Preset && accent.id == preset.id,
                        brush = null,
                        solidColor = preset.color,
                        onClick = { onSelectAccent(PlaylistAccent.Preset(preset.id)) },
                    )
                }
                val customLabel = stringResource(Res.string.playlist_editor_accent_custom)
                val isCustom = accent is PlaylistAccent.Custom
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (isCustom) resolvedAccent else Color.Transparent)
                            .drawBehind {
                                drawCircle(
                                    color = if (isCustom) Color.White else meloColors.textMuted.copy(alpha = 0.6f),
                                    style =
                                        Stroke(
                                            width = if (isCustom) 2.dp.toPx() else 1.2.dp.toPx(),
                                            pathEffect =
                                                if (isCustom) null else PathEffect.dashPathEffect(floatArrayOf(6f, 5f)),
                                        ),
                                )
                            }.semantics {
                                contentDescription = customLabel
                                selected = isCustom
                            }.clickable(role = Role.RadioButton) { showCustomColorDialog = true },
                ) {
                    Icon(
                        imageVector = if (isCustom) Icons.Default.Check else Icons.Default.Add,
                        contentDescription = null,
                        tint = if (isCustom) Color.Black else meloColors.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(Res.string.playlist_editor_icon_label),
                style = MeloType.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = meloColors.textPrimary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val noneLabel = stringResource(Res.string.playlist_editor_icon_none)
                IconOptionTile(
                    label = noneLabel,
                    isSelected = icon == null,
                    accent = resolvedAccent,
                    onClick = { onSelectIcon(null) },
                ) {
                    Text(
                        text = "Aa",
                        style = MeloType.labelMedium,
                        color = if (icon == null) resolvedAccent else meloColors.textSecondary,
                    )
                }
                PLAYLIST_QUICK_ICONS.forEach { option ->
                    val isSelected = icon is PlaylistIcon.Vector && icon.id == option.id
                    IconOptionTile(
                        label = stringResource(option.labelRes),
                        isSelected = isSelected,
                        accent = resolvedAccent,
                        onClick = { onSelectIcon(PlaylistIcon.Vector(option.id)) },
                    ) {
                        Icon(
                            imageVector = option.icon,
                            contentDescription = null,
                            tint = if (isSelected) resolvedAccent else meloColors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                val moreLabel = stringResource(Res.string.playlist_editor_icon_more)
                val isExtraSelected =
                    icon is PlaylistIcon.Emoji ||
                        (icon is PlaylistIcon.Vector && PLAYLIST_QUICK_ICONS.none { it.id == icon.id })
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isExtraSelected) resolvedAccent.copy(alpha = 0.16f) else Color.Transparent)
                            .border(
                                width = 1.dp,
                                color = if (isExtraSelected) resolvedAccent else meloColors.borderStrong,
                                shape = RoundedCornerShape(10.dp),
                            ).clickable { showMoreIconsDialog = true }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = if (icon is PlaylistIcon.Emoji) "${icon.value} $moreLabel" else moreLabel,
                        style = MeloType.labelSmall.copy(fontSize = 12.5.sp),
                        color = if (isExtraSelected) resolvedAccent else meloColors.textSecondary,
                    )
                }
            }
        }
    }

    if (showCustomColorDialog) {
        CustomAccentColorDialog(
            initialColor = resolvedAccent,
            onConfirm = { color ->
                onSelectAccent(PlaylistAccent.Custom(color.toArgb().toLong() and 0xFFFFFFFFL))
                showCustomColorDialog = false
            },
            onDismiss = { showCustomColorDialog = false },
        )
    }

    if (showMoreIconsDialog) {
        MoreIconsAndEmojiDialog(
            selectedIcon = icon,
            accent = resolvedAccent,
            onSelect = { chosen ->
                onSelectIcon(chosen)
                showMoreIconsDialog = false
            },
            onDismiss = { showMoreIconsDialog = false },
        )
    }
}

@Composable
private fun AccentSwatchButton(
    label: String,
    isSelected: Boolean,
    brush: Brush?,
    solidColor: Color?,
    onClick: () -> Unit,
) {
    val meloColors = LocalMeloColors.current
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .then(
                    if (isSelected) {
                        Modifier.border(2.dp, meloColors.textPrimary, CircleShape).padding(3.dp)
                    } else {
                        Modifier
                    },
                ).clip(CircleShape)
                .then(
                    when {
                        brush != null -> Modifier.background(brush)
                        solidColor != null -> Modifier.background(solidColor)
                        else -> Modifier
                    },
                ).semantics {
                    contentDescription = label
                    selected = isSelected
                }.clickable(role = Role.RadioButton, onClick = onClick),
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = Color.Black,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun IconOptionTile(
    label: String,
    isSelected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val meloColors = LocalMeloColors.current
    val shape = RoundedCornerShape(10.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .size(38.dp)
                .clip(shape)
                .background(if (isSelected) accent.copy(alpha = 0.16f) else Color.Transparent)
                .border(1.dp, if (isSelected) accent else meloColors.borderStrong, shape)
                .semantics {
                    contentDescription = label
                    selected = isSelected
                }.clickable(role = Role.RadioButton, onClick = onClick),
    ) {
        content()
    }
}

@Composable
private fun CustomAccentColorDialog(
    initialColor: Color,
    onConfirm: (Color) -> Unit,
    onDismiss: () -> Unit,
) {
    val meloColors = LocalMeloColors.current
    var red by remember { mutableFloatStateOf(initialColor.red) }
    var green by remember { mutableFloatStateOf(initialColor.green) }
    var blue by remember { mutableFloatStateOf(initialColor.blue) }
    val previewColor = Color(red, green, blue, 1f)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = meloColors.surface1,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = stringResource(Res.string.playlist_editor_accent_custom),
                style = MeloType.titleMedium,
                color = meloColors.textPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(previewColor)
                            .border(1.dp, meloColors.border, RoundedCornerShape(12.dp)),
                )
                ColorChannelSlider("R", red, Color(0xFFEF4444)) { red = it }
                ColorChannelSlider("G", green, Color(0xFF22C55E)) { green = it }
                ColorChannelSlider("B", blue, Color(0xFF3B82F6)) { blue = it }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(previewColor) }) {
                Text(stringResource(Res.string.common_action_save), color = previewColor)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.common_action_cancel), color = meloColors.textSecondary)
            }
        },
    )
}

@Composable
private fun ColorChannelSlider(
    label: String,
    value: Float,
    color: Color,
    onChange: (Float) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = label, style = MeloType.labelSmall, color = color)
        Slider(
            value = value,
            onValueChange = onChange,
            colors = SliderDefaults.colors(thumbColor = color, activeTrackColor = color),
            modifier = Modifier.weight(1f),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoreIconsAndEmojiDialog(
    selectedIcon: PlaylistIcon?,
    accent: Color,
    onSelect: (PlaylistIcon) -> Unit,
    onDismiss: () -> Unit,
) {
    val meloColors = LocalMeloColors.current
    var tabIndex by remember { mutableIntStateOf(if (selectedIcon is PlaylistIcon.Emoji) 1 else 0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = meloColors.surface1,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = stringResource(Res.string.playlist_editor_icon_label),
                style = MeloType.titleMedium,
                color = meloColors.textPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PrimaryTabRow(
                    selectedTabIndex = tabIndex,
                    containerColor = Color.Transparent,
                    contentColor = accent,
                ) {
                    Tab(
                        selected = tabIndex == 0,
                        onClick = { tabIndex = 0 },
                        text = { Text(stringResource(Res.string.playlist_editor_icon_tab_icons)) },
                    )
                    Tab(
                        selected = tabIndex == 1,
                        onClick = { tabIndex = 1 },
                        text = { Text(stringResource(Res.string.playlist_editor_icon_tab_emojis)) },
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (tabIndex == 0) {
                        PLAYLIST_ALL_ICONS.forEach { option ->
                            val isSelected = selectedIcon is PlaylistIcon.Vector && selectedIcon.id == option.id
                            IconOptionTile(
                                label = stringResource(option.labelRes),
                                isSelected = isSelected,
                                accent = accent,
                                onClick = { onSelect(PlaylistIcon.Vector(option.id)) },
                            ) {
                                Icon(
                                    imageVector = option.icon,
                                    contentDescription = null,
                                    tint = if (isSelected) accent else meloColors.textSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    } else {
                        PLAYLIST_EMOJI_OPTIONS.forEach { emoji ->
                            val isSelected = selectedIcon is PlaylistIcon.Emoji && selectedIcon.value == emoji
                            IconOptionTile(
                                label = emoji,
                                isSelected = isSelected,
                                accent = accent,
                                onClick = { onSelect(PlaylistIcon.Emoji(emoji)) },
                            ) {
                                Text(text = emoji, fontSize = 18.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.common_action_cancel), color = meloColors.textSecondary)
            }
        },
    )
}
