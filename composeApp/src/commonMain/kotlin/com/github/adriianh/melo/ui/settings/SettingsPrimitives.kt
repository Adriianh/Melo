@file:Suppress(
    "FunctionNaming",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType

private const val DISABLED_ALPHA = 0.4f
private val ACTION_ROW_INLINE_BREAKPOINT = 480.dp
private val CHOICE_ROW_INLINE_BREAKPOINT = 520.dp
private const val CHOICE_ROW_INLINE_MAX_FRACTION = 0.40f
private val SECTION_ROW_MIN_HEIGHT = 64.dp
private val SECTION_ROW_HORIZONTAL_PADDING = 18.dp
private val SECTION_ROW_VERTICAL_PADDING = 14.dp

internal interface SettingActionRowScope : RowScope {
    val isStacked: Boolean

    fun Modifier.actionWidth(minInlineWidth: Dp = 160.dp): Modifier
}

private class SettingActionRowScopeImpl(
    private val rowScope: RowScope,
    override val isStacked: Boolean,
) : SettingActionRowScope,
    RowScope by rowScope {
    override fun Modifier.actionWidth(minInlineWidth: Dp): Modifier =
        if (isStacked) {
            with(rowScope) { this@actionWidth.weight(1f) }
        } else {
            this.widthIn(min = minInlineWidth)
        }
}

@Composable
internal fun SettingsSectionCaption(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text.uppercase(),
        fontSize = 11.5.sp,
        letterSpacing = 0.08.em,
        fontWeight = FontWeight.SemiBold,
        color = MeloColors.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(start = 6.dp, bottom = 8.dp),
    )
}

@Composable
internal fun SettingsRowDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(horizontal = SECTION_ROW_HORIZONTAL_PADDING),
        thickness = 1.dp,
        color = MeloColors.border,
    )
}

@Composable
internal fun SettingsSection(
    caption: String?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (!caption.isNullOrBlank()) {
            SettingsSectionCaption(text = caption)
        }
        Surface(
            color = MeloColors.cardSurface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.cardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                content = content,
            )
        }
    }
}

@Composable
internal fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    disabledNote: String? = null,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = SECTION_ROW_MIN_HEIGHT)
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Switch,
                    onValueChange = onCheckedChange,
                ).padding(
                    horizontal = SECTION_ROW_HORIZONTAL_PADDING,
                    vertical = SECTION_ROW_VERTICAL_PADDING,
                ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingRowText(
            title = title,
            subtitle = subtitle,
            disabledNote = if (!enabled) disabledNote else null,
            modifier = Modifier.weight(1f),
        )
        MeloSettingsSwitch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
        )
    }
}

@Composable
internal fun SettingChoiceRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    disabledNote: String? = null,
    content: @Composable () -> Unit,
) {
    SettingStackedChoiceRow(
        title = title,
        subtitle = subtitle,
        modifier = modifier,
        enabled = enabled,
        disabledNote = disabledNote,
        content = content,
    )
}

@Suppress("LongMethod")
@Composable
internal fun SettingInlineChoiceRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    disabledNote: String? = null,
    content: @Composable (isInline: Boolean) -> Unit,
) {
    val resolvedNote = if (!enabled) disabledNote else null
    val baseModifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = SECTION_ROW_MIN_HEIGHT)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)

    SubcomposeLayout(modifier = baseModifier) { constraints ->
        val rowWidth = constraints.maxWidth
        val hPadPx = SECTION_ROW_HORIZONTAL_PADDING.roundToPx()
        val vPadPx = SECTION_ROW_VERTICAL_PADDING.roundToPx()
        val minHeightPx = SECTION_ROW_MIN_HEIGHT.roundToPx()
        val innerWidth = (rowWidth - hPadPx * 2).coerceAtLeast(0)
        val gapPx = 16.dp.roundToPx()
        val breakpointPx = CHOICE_ROW_INLINE_BREAKPOINT.roundToPx()
        val maxInlineControlPx = (rowWidth * CHOICE_ROW_INLINE_MAX_FRACTION).toInt()

        if (rowWidth >= breakpointPx) {
            val inlineControlPlaceable =
                subcompose("inline_control") { content(true) }
                    .firstOrNull()
                    ?.measure(Constraints(minWidth = 0, maxWidth = innerWidth))

            if (inlineControlPlaceable != null && inlineControlPlaceable.width <= maxInlineControlPx) {
                val textMaxWidth = (innerWidth - inlineControlPlaceable.width - gapPx).coerceAtLeast(0)
                val textPlaceable =
                    subcompose("inline_text") {
                        SettingRowText(
                            title = title,
                            subtitle = subtitle,
                            disabledNote = resolvedNote,
                        )
                    }.first().measure(Constraints(minWidth = 0, maxWidth = textMaxWidth))

                val contentHeight = maxOf(textPlaceable.height, inlineControlPlaceable.height)
                val totalHeight = maxOf(minHeightPx, contentHeight + vPadPx * 2)
                return@SubcomposeLayout layout(rowWidth, totalHeight) {
                    textPlaceable.placeRelative(
                        x = hPadPx,
                        y = (totalHeight - textPlaceable.height) / 2,
                    )
                    inlineControlPlaceable.placeRelative(
                        x = rowWidth - hPadPx - inlineControlPlaceable.width,
                        y = (totalHeight - inlineControlPlaceable.height) / 2,
                    )
                }
            }
        }

        val stackedPlaceable =
            subcompose("stacked") {
                SettingStackedChoiceRow(
                    title = title,
                    subtitle = subtitle,
                    enabled = true,
                    disabledNote = resolvedNote,
                    content = { content(false) },
                )
            }.first().measure(Constraints(minWidth = rowWidth, maxWidth = rowWidth))

        val totalHeight = maxOf(minHeightPx, stackedPlaceable.height)
        layout(rowWidth, totalHeight) {
            stackedPlaceable.placeRelative(0, (totalHeight - stackedPlaceable.height) / 2)
        }
    }
}

@Composable
private fun SettingStackedChoiceRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    disabledNote: String? = null,
    content: @Composable () -> Unit,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = SECTION_ROW_MIN_HEIGHT)
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .padding(
                    horizontal = SECTION_ROW_HORIZONTAL_PADDING,
                    vertical = SECTION_ROW_VERTICAL_PADDING,
                ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SettingRowText(
            title = title,
            subtitle = subtitle,
            disabledNote = if (!enabled) disabledNote else null,
            modifier = Modifier.fillMaxWidth(),
        )
        content()
    }
}

@Composable
internal fun SettingActionRow(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    disabledNote: String? = null,
    actions: @Composable SettingActionRowScope.() -> Unit,
) {
    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = SECTION_ROW_MIN_HEIGHT)
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .padding(
                    horizontal = SECTION_ROW_HORIZONTAL_PADDING,
                    vertical = SECTION_ROW_VERTICAL_PADDING,
                ),
    ) {
        val isStacked = maxWidth < ACTION_ROW_INLINE_BREAKPOINT
        val resolvedNote = if (!enabled) disabledNote else null
        if (!isStacked) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SettingRowText(
                    title = title,
                    subtitle = subtitle,
                    disabledNote = resolvedNote,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SettingActionRowScopeImpl(this, isStacked = false).actions()
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    SettingRowText(
                        title = title,
                        subtitle = subtitle,
                        disabledNote = resolvedNote,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SettingActionRowScopeImpl(this, isStacked = true).actions()
                }
            }
        }
    }
}

@Composable
private fun SettingRowText(
    title: String,
    subtitle: String,
    disabledNote: String?,
    modifier: Modifier = Modifier,
) {
    val searchQuery = LocalSettingsSearchQuery.current
    val primary = MaterialTheme.colorScheme.primary
    val titleText =
        remember(title, searchQuery, primary) {
            buildHighlightedTitle(
                title = title,
                query = searchQuery,
                highlightColor = primary,
            )
        }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = titleText,
            style = MeloType.body,
            fontWeight = FontWeight.Medium,
            color = MeloColors.textPrimary,
        )
        Text(
            text = subtitle,
            style = MeloType.labelSmall,
            color = MeloColors.textSecondary,
        )
        if (!disabledNote.isNullOrBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 2.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MeloColors.textSecondary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = disabledNote,
                    style = MeloType.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MeloColors.textSecondary,
                )
            }
        }
    }
}

@Composable
internal fun MeloSettingsSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    enabled: Boolean = true,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        colors =
            SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.primary,
                checkedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
            ),
    )
}
