@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.share

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.ShareCardFormat
import com.github.adriianh.core.domain.model.ShareCardLinkOverlay
import com.github.adriianh.core.domain.model.ShareCardStyle
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.share_format_16_9
import com.github.adriianh.melo.resources.share_format_1_1
import com.github.adriianh.melo.resources.share_format_9_16
import com.github.adriianh.melo.resources.share_link_overlay_none
import com.github.adriianh.melo.resources.share_link_overlay_qr
import com.github.adriianh.melo.resources.share_link_overlay_url
import com.github.adriianh.melo.resources.share_personal_count
import com.github.adriianh.melo.resources.share_section_personal_title
import com.github.adriianh.melo.resources.share_style_cover
import com.github.adriianh.melo.resources.share_style_custom
import com.github.adriianh.melo.resources.share_style_dark
import com.github.adriianh.melo.resources.share_style_minimal
import com.github.adriianh.melo.resources.stats_period_4w_long
import com.github.adriianh.melo.resources.stats_period_6m_long
import com.github.adriianh.melo.resources.stats_period_all_long
import com.github.adriianh.melo.util.ColorUtils
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

val LocalOnOpenShare = compositionLocalOf<((ShareDialogRequest) -> Unit)?> { null }

internal object ShareDialogColors {
    val Surface: Color
        @Composable get() = MeloColors.modalSurface
    val SurfaceTrack: Color
        @Composable get() = MeloColors.pillSurface
    val SurfacePreviewWell: Color
        @Composable get() = MeloColors.cardSurface
    val SurfaceCard: Color
        @Composable get() = MeloColors.cardSurface
    val Border: Color
        @Composable get() = MeloColors.modalBorder
    val Accent: Color
        @Composable get() = MaterialTheme.colorScheme.primary
    val OnAccent: Color
        @Composable get() {
            val accent = MaterialTheme.colorScheme.primary
            val dark = Color(0xFF141311)
            val light = Color(0xFFFAF8F4)
            return if (ColorUtils.contrastRatio(dark, accent) >= ColorUtils.contrastRatio(light, accent)) {
                dark
            } else {
                light
            }
        }
    val ChipSelectedBg: Color
        @Composable get() = MaterialTheme.colorScheme.primary.copy(alpha = if (MeloColors.isDark) 0.18f else 0.14f)
    val ChipSelectedBorder: Color
        @Composable get() = MaterialTheme.colorScheme.primary.copy(alpha = if (MeloColors.isDark) 0.55f else 0.45f)
    val ChipSelectedText: Color
        @Composable get() =
            ColorUtils.ensureContrast(
                color = MaterialTheme.colorScheme.primary,
                background = MeloColors.surface2,
                minContrast = 4.5f,
            )
    val TextPrimary: Color
        @Composable get() = MeloColors.textPrimary
    val TextSecondary: Color
        @Composable get() = MeloColors.textSecondary
    val TextMuted: Color
        @Composable get() = MeloColors.textMuted
    val ErrorText: Color
        @Composable get() = MaterialTheme.colorScheme.error
}

internal data class ShareSegmentOption<T>(
    val value: T,
    val label: String,
)

@Composable
internal fun <T> ShareSegmentedControl(
    options: List<ShareSegmentOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = 44.dp,
    fillWidth: Boolean = true,
    showCheckmark: Boolean = true,
    useTabRole: Boolean = false,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = ShareDialogColors.SurfaceTrack,
        border = BorderStroke(1.dp, ShareDialogColors.Border),
    ) {
        Row(
            modifier = Modifier.padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEach { option ->
                val isSelected = option.value == selected
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .then(if (fillWidth) Modifier.weight(1f) else Modifier)
                            .heightIn(min = minHeight)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isSelected) ShareDialogColors.Accent else Color.Transparent)
                            .semantics {
                                this.selected = isSelected
                            }.clickable(role = if (useTabRole) Role.Tab else Role.RadioButton) {
                                onSelect(option.value)
                            }.padding(horizontal = if (fillWidth) 6.dp else 12.dp, vertical = 8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (isSelected && showCheckmark) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = ShareDialogColors.OnAccent,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        Text(
                            text = option.label,
                            style = MeloType.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) ShareDialogColors.OnAccent else ShareDialogColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ShareSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text.uppercase(),
        style = MeloType.labelSmall.copy(letterSpacing = 1.1.sp),
        fontWeight = FontWeight.SemiBold,
        color = ShareDialogColors.TextMuted,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

private data class ToggleChipVisualColors(
    val background: Color,
    val border: Color,
    val content: Color,
)

@Composable
private fun resolveToggleChipColors(
    enabled: Boolean,
    checked: Boolean,
): ToggleChipVisualColors =
    when {
        !enabled ->
            ToggleChipVisualColors(
                background = ShareDialogColors.SurfaceTrack.copy(alpha = 0.55f),
                border = ShareDialogColors.Border.copy(alpha = 0.55f),
                content = ShareDialogColors.TextMuted.copy(alpha = 0.55f),
            )

        checked ->
            ToggleChipVisualColors(
                background = ShareDialogColors.ChipSelectedBg,
                border = ShareDialogColors.ChipSelectedBorder,
                content = ShareDialogColors.ChipSelectedText,
            )

        else ->
            ToggleChipVisualColors(
                background = ShareDialogColors.SurfaceTrack,
                border = ShareDialogColors.Border,
                content = ShareDialogColors.TextSecondary,
            )
    }

@Composable
internal fun ShareToggleChip(
    label: String,
    checked: Boolean,
    enabled: Boolean = true,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = 44.dp,
    helperSuffix: String? = null,
) {
    val colors = resolveToggleChipColors(enabled = enabled, checked = checked)
    val showCheck = checked && enabled
    val displayText = if (!enabled && helperSuffix != null) "$label · $helperSuffix" else label

    Surface(
        modifier =
            modifier
                .defaultMinSize(minHeight = minHeight)
                .clip(RoundedCornerShape(999.dp))
                .semantics {
                    toggleableState = if (checked) ToggleableState.On else ToggleableState.Off
                    if (!enabled && helperSuffix != null) {
                        stateDescription = helperSuffix
                    }
                }.clickable(enabled = enabled, role = Role.Checkbox) { onToggle() },
        shape = RoundedCornerShape(999.dp),
        color = colors.background,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (showCheck) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = ShareDialogColors.Accent,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = displayText,
                style = MeloType.labelMedium,
                fontWeight = if (showCheck) FontWeight.SemiBold else FontWeight.Medium,
                color = colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CompactPersonalAccordion(
    selectedCount: Int,
    totalCount: Int,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = ShareDialogColors.SurfaceCard,
        border = BorderStroke(1.dp, ShareDialogColors.Border),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 50.dp)
                        .clickable(role = Role.Button) { onToggleExpanded() }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = ShareDialogColors.Accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(Res.string.share_section_personal_title),
                        style = MeloType.titleSmall,
                        fontWeight = FontWeight.Medium,
                        color = ShareDialogColors.TextPrimary,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.share_personal_count, selectedCount, totalCount),
                        style = MeloType.labelMedium,
                        color = ShareDialogColors.TextMuted,
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = ShareDialogColors.TextMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (expanded) {
                FlowRow(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
internal fun ShareFormatSelector(
    selected: ShareCardFormat,
    onSelect: (ShareCardFormat) -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = 44.dp,
) {
    val options =
        listOf(
            ShareSegmentOption(ShareCardFormat.STORY_9_16, stringResource(Res.string.share_format_9_16)),
            ShareSegmentOption(ShareCardFormat.SQUARE_1_1, stringResource(Res.string.share_format_1_1)),
            ShareSegmentOption(ShareCardFormat.LANDSCAPE_16_9, stringResource(Res.string.share_format_16_9)),
        )
    ShareSegmentedControl(
        options = options,
        selected = selected,
        onSelect = onSelect,
        modifier = modifier,
        minHeight = minHeight,
        fillWidth = true,
        showCheckmark = false,
    )
}

@Composable
internal fun ShareStyleSelector(
    selected: ShareCardStyle,
    onSelect: (ShareCardStyle) -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = 44.dp,
) {
    val options =
        listOf(
            ShareSegmentOption(ShareCardStyle.COVER, stringResource(Res.string.share_style_cover)),
            ShareSegmentOption(ShareCardStyle.DARK, stringResource(Res.string.share_style_dark)),
            ShareSegmentOption(ShareCardStyle.MINIMAL, stringResource(Res.string.share_style_minimal)),
            ShareSegmentOption(ShareCardStyle.CUSTOM, stringResource(Res.string.share_style_custom)),
        )
    ShareSegmentedControl(
        options = options,
        selected = selected,
        onSelect = onSelect,
        modifier = modifier,
        minHeight = minHeight,
        fillWidth = true,
        showCheckmark = false,
    )
}

@Composable
internal fun ShareLinkOverlaySelector(
    selected: ShareCardLinkOverlay,
    onSelect: (ShareCardLinkOverlay) -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = 44.dp,
) {
    val options =
        listOf(
            ShareSegmentOption(ShareCardLinkOverlay.NONE, stringResource(Res.string.share_link_overlay_none)),
            ShareSegmentOption(ShareCardLinkOverlay.URL, stringResource(Res.string.share_link_overlay_url)),
            ShareSegmentOption(ShareCardLinkOverlay.QR, stringResource(Res.string.share_link_overlay_qr)),
        )
    ShareSegmentedControl(
        options = options,
        selected = selected,
        onSelect = onSelect,
        modifier = modifier,
        minHeight = minHeight,
        fillWidth = true,
        showCheckmark = false,
    )
}

@Composable
internal fun sharePeriodDisplayLabel(period: StatsPeriod): String =
    when (period) {
        StatsPeriod.Last4Weeks -> stringResource(Res.string.stats_period_4w_long)
        StatsPeriod.Last6Months -> stringResource(Res.string.stats_period_6m_long)
        is StatsPeriod.Year -> "Año ${period.year}"
        is StatsPeriod.Custom -> period.labelShort
        StatsPeriod.AllTime -> stringResource(Res.string.stats_period_all_long)
    }
