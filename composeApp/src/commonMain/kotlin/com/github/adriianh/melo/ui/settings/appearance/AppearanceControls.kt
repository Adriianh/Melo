@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.settings.appearance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.github.adriianh.core.domain.model.AccentSource
import com.github.adriianh.core.domain.model.AppearanceContrastMath
import com.github.adriianh.core.domain.model.AppearanceState
import com.github.adriianh.core.domain.model.BackgroundMode
import com.github.adriianh.core.domain.model.CornerShape
import com.github.adriianh.core.domain.model.HomeSectionPreference
import com.github.adriianh.core.domain.model.HomeSectionType
import com.github.adriianh.core.domain.model.MAX_BACKGROUND_BLUR_PX
import com.github.adriianh.core.domain.model.MAX_BACKGROUND_SCRIM
import com.github.adriianh.core.domain.model.MIN_BACKGROUND_SCRIM
import com.github.adriianh.core.domain.model.MotionPreference
import com.github.adriianh.core.domain.model.SurfaceStyle
import com.github.adriianh.core.domain.model.UiDensity
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.appearance_a11y_option_selected
import com.github.adriianh.melo.resources.appearance_accent_auto
import com.github.adriianh.melo.resources.appearance_accent_custom
import com.github.adriianh.melo.resources.appearance_accent_custom_title
import com.github.adriianh.melo.resources.appearance_bg_blurred_cover
import com.github.adriianh.melo.resources.appearance_bg_dynamic
import com.github.adriianh.melo.resources.appearance_bg_fixed_gradient
import com.github.adriianh.melo.resources.appearance_bg_own_image
import com.github.adriianh.melo.resources.appearance_bg_solid_amoled
import com.github.adriianh.melo.resources.appearance_blur_label
import com.github.adriianh.melo.resources.appearance_density_comfortable
import com.github.adriianh.melo.resources.appearance_density_compact
import com.github.adriianh.melo.resources.appearance_density_normal
import com.github.adriianh.melo.resources.appearance_gradient_end
import com.github.adriianh.melo.resources.appearance_gradient_start
import com.github.adriianh.melo.resources.appearance_home_albums
import com.github.adriianh.melo.resources.appearance_home_artists
import com.github.adriianh.melo.resources.appearance_home_mixed
import com.github.adriianh.melo.resources.appearance_home_playlists
import com.github.adriianh.melo.resources.appearance_home_songs
import com.github.adriianh.melo.resources.appearance_home_videos
import com.github.adriianh.melo.resources.appearance_image_change
import com.github.adriianh.melo.resources.appearance_image_choose
import com.github.adriianh.melo.resources.appearance_image_compact_choose
import com.github.adriianh.melo.resources.appearance_image_compact_desc
import com.github.adriianh.melo.resources.appearance_image_compact_toggle
import com.github.adriianh.melo.resources.appearance_image_remove
import com.github.adriianh.melo.resources.appearance_image_stored_copy_note
import com.github.adriianh.melo.resources.appearance_legibility_badge
import com.github.adriianh.melo.resources.appearance_motion_full
import com.github.adriianh.melo.resources.appearance_motion_reduced
import com.github.adriianh.melo.resources.appearance_move_down
import com.github.adriianh.melo.resources.appearance_move_up
import com.github.adriianh.melo.resources.appearance_orbs_over_bg
import com.github.adriianh.melo.resources.appearance_orbs_over_bg_desc
import com.github.adriianh.melo.resources.appearance_scrim_auto_adjusted
import com.github.adriianh.melo.resources.appearance_scrim_label
import com.github.adriianh.melo.resources.appearance_scrim_min_note
import com.github.adriianh.melo.resources.appearance_section_accent_hint
import com.github.adriianh.melo.resources.appearance_section_home
import com.github.adriianh.melo.resources.appearance_section_home_hint
import com.github.adriianh.melo.resources.appearance_section_motion
import com.github.adriianh.melo.resources.appearance_shape_round
import com.github.adriianh.melo.resources.appearance_shape_soft
import com.github.adriianh.melo.resources.appearance_shape_straight
import com.github.adriianh.melo.resources.appearance_surface_glass
import com.github.adriianh.melo.resources.appearance_surface_outline
import com.github.adriianh.melo.resources.appearance_surface_solid
import com.github.adriianh.melo.resources.appearance_theme_export
import com.github.adriianh.melo.resources.appearance_theme_import
import com.github.adriianh.melo.resources.appearance_zoom_label
import com.github.adriianh.melo.resources.common_action_cancel
import com.github.adriianh.melo.resources.stats_date_picker_apply
import com.github.adriianh.melo.theme.LocalMeloDensity
import com.github.adriianh.melo.ui.components.controls.SegmentedControl
import com.github.adriianh.melo.ui.settings.SettingsRowDivider
import com.github.adriianh.melo.ui.settings.SettingsSection
import com.github.adriianh.melo.util.ColorUtils
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

internal val PRESET_ACCENT_SWATCHES: List<Long> =
    listOf(
        0xFF39D98A,
        0xFFE8C858,
        0xFFFF7AA2,
        0xFF66C7F4,
        0xFFFF964F,
        0xFFB388FF,
    )

private val GRADIENT_PRESET_PAIRS: List<Pair<Long, Long>> =
    listOf(
        0xFF1F1633L to 0xFF0D0D0EL,
        0xFF1E3A5FL to 0xFF0D2828L,
        0xFF421A34L to 0xFF13131CL,
        0xFF143528L to 0xFF0B1418L,
        0xFF3B2416L to 0xFF141016L,
    )

@Composable
internal fun BackgroundMode.uiLabel(): String =
    when (this) {
        BackgroundMode.DYNAMIC -> stringResource(Res.string.appearance_bg_dynamic)
        BackgroundMode.BLURRED_COVER -> stringResource(Res.string.appearance_bg_blurred_cover)
        BackgroundMode.OWN_IMAGE -> stringResource(Res.string.appearance_bg_own_image)
        BackgroundMode.FIXED_GRADIENT -> stringResource(Res.string.appearance_bg_fixed_gradient)
        BackgroundMode.SOLID_AMOLED -> stringResource(Res.string.appearance_bg_solid_amoled)
    }

@Composable
internal fun SurfaceStyle.uiLabel(): String =
    when (this) {
        SurfaceStyle.GLASS -> stringResource(Res.string.appearance_surface_glass)
        SurfaceStyle.SOLID -> stringResource(Res.string.appearance_surface_solid)
        SurfaceStyle.OUTLINE -> stringResource(Res.string.appearance_surface_outline)
    }

@Composable
internal fun CornerShape.uiLabel(): String =
    when (this) {
        CornerShape.STRAIGHT -> stringResource(Res.string.appearance_shape_straight)
        CornerShape.SOFT -> stringResource(Res.string.appearance_shape_soft)
        CornerShape.ROUND -> stringResource(Res.string.appearance_shape_round)
    }

@Composable
internal fun UiDensity.uiLabel(): String =
    when (this) {
        UiDensity.COMPACT -> stringResource(Res.string.appearance_density_compact)
        UiDensity.NORMAL -> stringResource(Res.string.appearance_density_normal)
        UiDensity.COMFORTABLE -> stringResource(Res.string.appearance_density_comfortable)
    }

@Composable
internal fun MotionPreference.uiLabel(): String =
    when (this) {
        MotionPreference.FULL -> stringResource(Res.string.appearance_motion_full)
        MotionPreference.REDUCED -> stringResource(Res.string.appearance_motion_reduced)
    }

@Composable
internal fun HomeSectionType.uiLabel(): String =
    when (this) {
        HomeSectionType.SONGS -> stringResource(Res.string.appearance_home_songs)
        HomeSectionType.ALBUMS -> stringResource(Res.string.appearance_home_albums)
        HomeSectionType.PLAYLISTS -> stringResource(Res.string.appearance_home_playlists)
        HomeSectionType.ARTISTS -> stringResource(Res.string.appearance_home_artists)
        HomeSectionType.VIDEOS -> stringResource(Res.string.appearance_home_videos)
        HomeSectionType.MIXED -> stringResource(Res.string.appearance_home_mixed)
    }

@Composable
internal fun AppearanceSectionHeader(
    title: String,
    hint: String? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = MeloColors.textPrimary,
        )
        if (!hint.isNullOrBlank()) {
            Text(
                text = hint,
                style = MeloType.labelSmall,
                color = MeloColors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun OwnImageManagementCard(
    state: AppearanceState,
    onPickWideImage: () -> Unit,
    onRemoveWideImage: () -> Unit,
    onPickCompactImage: () -> Unit,
    onRemoveCompactImage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val image = state.backgroundImage
    val compactImage = state.compactBackgroundImage
    val primary = MaterialTheme.colorScheme.primary
    var compactEnabled by remember(compactImage?.hasImage) { mutableStateOf(compactImage?.hasImage == true) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MeloColors.surface2.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, MeloColors.border),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = image.displayName ?: stringResource(Res.string.appearance_bg_own_image),
                        style = MeloType.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MeloColors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val meta =
                        if (image.hasImage && image.widthPx > 0) {
                            "${image.widthPx}×${image.heightPx} · ${stringResource(Res.string.appearance_image_stored_copy_note)}"
                        } else {
                            stringResource(Res.string.appearance_image_stored_copy_note)
                        }
                    Text(
                        text = meta,
                        style = MeloType.labelSmall,
                        color = MeloColors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = onPickWideImage,
                    modifier = Modifier.heightIn(min = 44.dp),
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.5f)),
                ) {
                    Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    val pickLabelRes =
                        if (image.hasImage) {
                            Res.string.appearance_image_change
                        } else {
                            Res.string.appearance_image_choose
                        }
                    Text(text = stringResource(pickLabelRes))
                }

                if (image.hasImage) {
                    IconButton(
                        onClick = onRemoveWideImage,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = stringResource(Res.string.appearance_image_remove),
                            tint = MeloColors.menuDestructive,
                        )
                    }
                }
            }

            if (image.hasImage) {
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(Res.string.appearance_image_compact_toggle),
                            style = MeloType.labelMedium,
                            color = MeloColors.textPrimary,
                        )
                        Text(
                            text = stringResource(Res.string.appearance_image_compact_desc),
                            style = MeloType.labelSmall,
                            color = MeloColors.textSecondary,
                        )
                    }
                    Switch(
                        checked = compactEnabled,
                        onCheckedChange = { checked ->
                            compactEnabled = checked
                            if (checked) {
                                onPickCompactImage()
                            } else {
                                onRemoveCompactImage()
                            }
                        },
                    )
                }
                if (compactEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = onPickCompactImage,
                            modifier = Modifier.heightIn(min = 44.dp),
                        ) {
                            Text(
                                text =
                                    compactImage?.displayName
                                        ?: stringResource(Res.string.appearance_image_compact_choose),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (compactImage?.hasImage == true) {
                            TextButton(
                                onClick = {
                                    compactEnabled = false
                                    onRemoveCompactImage()
                                },
                                modifier = Modifier.heightIn(min = 44.dp),
                            ) {
                                Text(stringResource(Res.string.appearance_image_remove))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun BackgroundSlidersBlock(
    state: AppearanceState,
    isCompact: Boolean,
    onBlurChange: (Float) -> Unit,
    onScrimChange: (Float) -> Unit,
    onZoomChange: (Float) -> Unit,
    onOrbsToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val showImageSliders =
        state.backgroundMode == BackgroundMode.OWN_IMAGE ||
            state.backgroundMode == BackgroundMode.BLURRED_COVER
    val showScrimSlider =
        showImageSliders || state.backgroundMode == BackgroundMode.FIXED_GRADIENT
    val showOrbsToggle =
        state.backgroundMode == BackgroundMode.OWN_IMAGE ||
            state.backgroundMode == BackgroundMode.FIXED_GRADIENT
    val minGuard = state.minimumRequiredScrim(isCompact)
    val effectiveScrim = state.effectiveGuardedScrimAlpha(isCompact)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (showImageSliders) {
            val blurInt = state.effectiveBlurPx.roundToInt()
            val blurValueDesc = "$blurInt px"
            AppearanceSliderRow(
                label = stringResource(Res.string.appearance_blur_label),
                valueText = blurValueDesc,
                value = state.effectiveBlurPx,
                valueRange = 0f..MAX_BACKGROUND_BLUR_PX,
                onValueChange = onBlurChange,
            )
        }

        if (showScrimSlider) {
            val scrimPercent = (effectiveScrim * 100f).roundToInt()
            val scrimValueDesc = "$scrimPercent %"
            AppearanceSliderRow(
                label = stringResource(Res.string.appearance_scrim_label),
                valueText = scrimValueDesc,
                value = effectiveScrim,
                valueRange = MIN_BACKGROUND_SCRIM..MAX_BACKGROUND_SCRIM,
                onValueChange = { raw -> onScrimChange(raw.coerceAtLeast(minGuard)) },
            )
            ScrimGuardTickBar(
                minGuard = minGuard,
                accent = primary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text =
                        if (minGuard > MIN_BACKGROUND_SCRIM + 0.01f) {
                            "${stringResource(Res.string.appearance_scrim_auto_adjusted)} (${(minGuard * 100).roundToInt()} % mín.)"
                        } else {
                            stringResource(Res.string.appearance_scrim_min_note)
                        },
                    style = MeloType.labelSmall,
                    color = MeloColors.textSecondary,
                )
            }
        }

        if (state.backgroundMode == BackgroundMode.OWN_IMAGE && state.activeBackgroundImage(isCompact).hasImage) {
            val zoom = state.activeBackgroundImage(isCompact).clampedZoom
            val tenths = (zoom * 10f).roundToInt()
            val zoomText = "${tenths / 10},${tenths % 10}×"
            AppearanceSliderRow(
                label = stringResource(Res.string.appearance_zoom_label),
                valueText = zoomText,
                value = zoom,
                valueRange = 1.0f..2.5f,
                onValueChange = onZoomChange,
            )
        }

        if (showOrbsToggle) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.appearance_orbs_over_bg),
                        style = MeloType.labelMedium,
                        color = MeloColors.textPrimary,
                    )
                    Text(
                        text = stringResource(Res.string.appearance_orbs_over_bg_desc),
                        style = MeloType.labelSmall,
                        color = MeloColors.textSecondary,
                    )
                }
                Switch(
                    checked = state.orbsOverBackground,
                    onCheckedChange = onOrbsToggle,
                )
            }
        }
    }
}

@Composable
private fun ScrimGuardTickBar(
    minGuard: Float,
    accent: Color,
) {
    val span = (MAX_BACKGROUND_SCRIM - MIN_BACKGROUND_SCRIM).coerceAtLeast(0.01f)
    val guardFraction = ((minGuard - MIN_BACKGROUND_SCRIM) / span).coerceIn(0f, 1f)
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "mín. 35 %",
            style = MeloType.labelSmall,
            color = MeloColors.textMuted,
        )
        if (guardFraction > 0.02f) {
            Text(
                text = "AA ${(minGuard * 100f).roundToInt()} %",
                style = MeloType.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = accent,
            )
        }
        Text(
            text = "95 %",
            style = MeloType.labelSmall,
            color = MeloColors.textMuted,
        )
    }
}

@Composable
private fun AppearanceSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = label, style = MeloType.labelMedium, color = MeloColors.textPrimary)
            Text(
                text = valueText,
                style = MeloType.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MeloColors.textSecondary,
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors =
                SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                ),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription = label
                        stateDescription = valueText
                    },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FixedGradientSelector(
    startArgb: Long,
    endArgb: Long,
    onSelectPair: (Long, Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val startLabel = stringResource(Res.string.appearance_gradient_start)
    val endLabel = stringResource(Res.string.appearance_gradient_end)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "$startLabel / $endLabel",
            style = MeloType.labelSmall,
            color = MeloColors.textSecondary,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.selectableGroup(),
        ) {
            GRADIENT_PRESET_PAIRS.forEachIndexed { index, (start, end) ->
                val isSelected = start == startArgb && end == endArgb
                Box(
                    modifier =
                        Modifier
                            .size(width = 64.dp, height = 44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Brush.linearGradient(listOf(Color(start), Color(end))))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) primary else MeloColors.border,
                                shape = RoundedCornerShape(10.dp),
                            ).selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = { onSelectPair(start, end) },
                            ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Degradado ${index + 1}",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AccentColorSection(
    accentSource: AccentSource,
    onSelectAccent: (AccentSource) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCustomDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(Res.string.appearance_section_accent_hint),
            style = MeloType.labelSmall,
            color = MeloColors.textMuted,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.selectableGroup(),
        ) {
            AutoAccentCircle(
                isSelected = accentSource is AccentSource.AutoFromCover,
                onSelect = { onSelectAccent(AccentSource.AutoFromCover) },
            )
            PRESET_ACCENT_SWATCHES.forEachIndexed { idx, argb ->
                PresetAccentCircle(
                    index = idx,
                    argb = argb,
                    isSelected = accentSource is AccentSource.FixedColor && accentSource.argb == argb,
                    onSelect = { onSelectAccent(AccentSource.FixedColor(argb)) },
                )
            }
            val customColor =
                (accentSource as? AccentSource.FixedColor)
                    ?.takeIf { it.argb !in PRESET_ACCENT_SWATCHES }
                    ?.let { Color(it.argb) }
            CustomAccentCircle(
                customColor = customColor,
                onClick = { showCustomDialog = true },
            )
        }
    }

    if (showCustomDialog) {
        val initialHue =
            if (accentSource is AccentSource.FixedColor) {
                ColorUtils.rgbToHsl(Color(accentSource.argb))[0]
            } else {
                160f
            }
        CustomAccentColorDialog(
            initialHue = initialHue,
            onConfirm = { argb ->
                showCustomDialog = false
                onSelectAccent(AccentSource.FixedColor(argb))
            },
            onDismiss = { showCustomDialog = false },
        )
    }
}

@Composable
private fun AutoAccentCircle(
    isSelected: Boolean,
    onSelect: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val minTouch = LocalMeloDensity.current.minTouchTarget
    val autoLabel = stringResource(Res.string.appearance_accent_auto)
    val autoA11y =
        if (isSelected) stringResource(Res.string.appearance_a11y_option_selected, autoLabel) else autoLabel
    Box(
        modifier =
            Modifier
                .size(minTouch)
                .clip(CircleShape)
                .background(
                    Brush.sweepGradient(
                        listOf(
                            Color(0xFF39D98A),
                            Color(0xFF66C7F4),
                            Color(0xFFB388FF),
                            Color(0xFFFF7AA2),
                            Color(0xFF39D98A),
                        ),
                    ),
                ).border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) Color.White else MeloColors.border,
                    shape = CircleShape,
                ).semantics { contentDescription = autoA11y }
                .selectable(
                    selected = isSelected,
                    role = Role.RadioButton,
                    onClick = onSelect,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.size(30.dp).clip(CircleShape).background(MeloColors.surface0),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Album,
                contentDescription = null,
                tint = if (isSelected) primary else MeloColors.textPrimary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun PresetAccentCircle(
    index: Int,
    argb: Long,
    isSelected: Boolean,
    onSelect: () -> Unit,
) {
    val minTouch = LocalMeloDensity.current.minTouchTarget
    val swatchLabel = "Color ${index + 1}"
    val a11y =
        if (isSelected) {
            stringResource(Res.string.appearance_a11y_option_selected, swatchLabel)
        } else {
            swatchLabel
        }
    Box(
        modifier =
            Modifier
                .size(minTouch)
                .clip(CircleShape)
                .background(Color(argb))
                .border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) Color.White else Color.Transparent,
                    shape = CircleShape,
                ).semantics { contentDescription = a11y }
                .selectable(
                    selected = isSelected,
                    role = Role.RadioButton,
                    onClick = onSelect,
                ),
        contentAlignment = Alignment.Center,
    ) {
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = Color.Black,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun CustomAccentCircle(
    customColor: Color?,
    onClick: () -> Unit,
) {
    val minTouch = LocalMeloDensity.current.minTouchTarget
    val isCustomSelected = customColor != null
    Box(
        modifier =
            Modifier
                .size(minTouch)
                .clip(CircleShape)
                .background(customColor ?: MeloColors.surface2)
                .border(
                    width = if (isCustomSelected) 2.5.dp else 1.dp,
                    color = if (isCustomSelected) Color.White else MeloColors.borderStrong,
                    shape = CircleShape,
                ).clickable(
                    role = Role.Button,
                    onClick = onClick,
                ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Colorize,
            contentDescription = stringResource(Res.string.appearance_accent_custom),
            tint = if (isCustomSelected) Color.Black else MeloColors.textPrimary,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun CustomAccentColorDialog(
    initialHue: Float,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var hue by remember { mutableFloatStateOf(initialHue) }
    val previewColor = remember(hue) { ColorUtils.hslToRgb(hue, 0.80f, 0.62f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.appearance_accent_custom_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(previewColor),
                )
                Slider(
                    value = hue,
                    onValueChange = { hue = it },
                    valueRange = 0f..360f,
                    modifier =
                        Modifier.fillMaxWidth().semantics {
                            stateDescription = "${hue.roundToInt()}°"
                        },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(previewColor.toArgb().toLong() and 0xFFFFFFFFL) }) {
                Text(stringResource(Res.string.stats_date_picker_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.common_action_cancel))
            }
        },
    )
}

@Composable
internal fun MotionPreferenceSection(
    motion: MotionPreference,
    onSelectMotion: (MotionPreference) -> Unit,
    modifier: Modifier = Modifier,
) {
    val labels = MotionPreference.entries.associateWith { it.uiLabel() }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppearanceSectionHeader(title = stringResource(Res.string.appearance_section_motion))
        SegmentedControl(
            options = MotionPreference.entries,
            selected = motion,
            onSelect = onSelectMotion,
            label = { labels.getValue(it) },
            fillMaxWidth = true,
        )
    }
}

@Composable
internal fun HomeSectionsOrderControl(
    sections: List<HomeSectionPreference>,
    onToggleSection: (HomeSectionType, Boolean) -> Unit,
    onMoveSection: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val latestSections by rememberUpdatedState(sections)
    var draggingType by remember { mutableStateOf<HomeSectionType?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var rowHeightPx by remember { mutableFloatStateOf(120f) }

    SettingsSection(
        caption = stringResource(Res.string.appearance_section_home),
        modifier = modifier,
    ) {
        Text(
            text = stringResource(Res.string.appearance_section_home_hint),
            style = MeloType.labelSmall,
            color = MeloColors.textMuted,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        )
        sections.forEachIndexed { index, pref ->
            if (index > 0) {
                SettingsRowDivider()
            }
            val isDragging = draggingType == pref.type
            HomeSectionReorderRow(
                pref = pref,
                index = index,
                lastIndex = sections.lastIndex,
                isDragging = isDragging,
                dragOffsetY = dragOffsetY,
                onMeasuredHeight = { height -> rowHeightPx = height },
                onDragStart = {
                    draggingType = pref.type
                    dragOffsetY = 0f
                },
                onDragEndOrCancel = {
                    draggingType = null
                    dragOffsetY = 0f
                },
                onVerticalDrag = { dragAmount ->
                    dragOffsetY += dragAmount
                    val currentList = latestSections
                    val currentIdx = currentList.indexOfFirst { it.type == pref.type }
                    val threshold = (rowHeightPx * 0.55f).coerceAtLeast(24f)
                    val canMoveDown = currentIdx >= 0 && currentIdx < currentList.lastIndex
                    if (canMoveDown && dragOffsetY > threshold) {
                        onMoveSection(currentIdx, currentIdx + 1)
                        dragOffsetY -= rowHeightPx
                    } else if (currentIdx > 0 && dragOffsetY < -threshold) {
                        onMoveSection(currentIdx, currentIdx - 1)
                        dragOffsetY += rowHeightPx
                    }
                },
                onMoveUp = { onMoveSection(index, index - 1) },
                onMoveDown = { onMoveSection(index, index + 1) },
                onToggleVisible = { onToggleSection(pref.type, it) },
            )
        }
    }
}

@Composable
private fun HomeSectionReorderRow(
    pref: HomeSectionPreference,
    index: Int,
    lastIndex: Int,
    isDragging: Boolean,
    dragOffsetY: Float,
    onMeasuredHeight: (Float) -> Unit,
    onDragStart: () -> Unit,
    onDragEndOrCancel: () -> Unit,
    onVerticalDrag: (Float) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleVisible: (Boolean) -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val label = pref.type.uiLabel()
    val canMoveUp = index > 0
    val canMoveDown = index < lastIndex
    val latestOnVerticalDrag by rememberUpdatedState(onVerticalDrag)

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .zIndex(if (isDragging) 1f else 0f)
                .onSizeChanged { if (it.height > 0) onMeasuredHeight(it.height.toFloat()) }
                .graphicsLayer {
                    translationY = if (isDragging) dragOffsetY else 0f
                    scaleX = if (isDragging) 1.015f else 1f
                    scaleY = if (isDragging) 1.015f else 1f
                }.background(if (isDragging) primary.copy(alpha = 0.14f) else Color.Transparent)
                .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .pointerInput(pref.type) {
                        detectVerticalDragGestures(
                            onDragStart = { onDragStart() },
                            onDragEnd = { onDragEndOrCancel() },
                            onDragCancel = { onDragEndOrCancel() },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                latestOnVerticalDrag(dragAmount)
                            },
                        )
                    },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.DragIndicator,
                contentDescription = null,
                tint = if (isDragging) primary else MeloColors.textMuted,
                modifier = Modifier.size(20.dp),
            )
        }

        Text(
            text = label,
            style = MeloType.labelMedium,
            fontWeight = FontWeight.Medium,
            color = if (pref.visible) MeloColors.textPrimary else MeloColors.textMuted,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onMoveUp,
                enabled = canMoveUp,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = stringResource(Res.string.appearance_move_up, label),
                    tint = if (canMoveUp) MeloColors.textSecondary else MeloColors.textMuted.copy(alpha = 0.25f),
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(
                onClick = onMoveDown,
                enabled = canMoveDown,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = stringResource(Res.string.appearance_move_down, label),
                    tint = if (canMoveDown) MeloColors.textSecondary else MeloColors.textMuted.copy(alpha = 0.25f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Switch(
            checked = pref.visible,
            onCheckedChange = onToggleVisible,
        )
    }
}

@Composable
internal fun ThemeImportExportSection(
    onExport: () -> Unit,
    onImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedButton(
            onClick = onExport,
            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MeloColors.textPrimary),
            border = BorderStroke(1.dp, MeloColors.borderStrong),
        ) {
            Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(Res.string.appearance_theme_export),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        OutlinedButton(
            onClick = onImport,
            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MeloColors.textPrimary),
            border = BorderStroke(1.dp, MeloColors.borderStrong),
        ) {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(Res.string.appearance_theme_import),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun LegibilityContrastBadge(
    contrastRatio: Float,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val ratioText = AppearanceContrastMath.formatContrastRatio(contrastRatio, useCommaDecimal = true)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = primary.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, primary.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = primary,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = stringResource(Res.string.appearance_legibility_badge, ratioText),
                style = MeloType.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = primary,
            )
        }
    }
}
