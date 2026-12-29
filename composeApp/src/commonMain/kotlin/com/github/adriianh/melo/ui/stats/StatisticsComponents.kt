@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.stats

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.CurrentStatsDate
import com.github.adriianh.core.domain.model.StatsDateRange
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.TimeBucketStat
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.stats_a11y_next_period
import com.github.adriianh.melo.resources.stats_a11y_prev_period
import com.github.adriianh.melo.resources.stats_a11y_select_date_range
import com.github.adriianh.melo.resources.stats_a11y_show_chart
import com.github.adriianh.melo.resources.stats_a11y_show_table
import com.github.adriianh.melo.resources.stats_a11y_time_unit
import com.github.adriianh.melo.resources.stats_date_all_time
import com.github.adriianh.melo.resources.stats_empty_period_body
import com.github.adriianh.melo.resources.stats_empty_period_reset
import com.github.adriianh.melo.resources.stats_empty_period_title
import com.github.adriianh.melo.resources.stats_low_data_body
import com.github.adriianh.melo.resources.stats_low_data_progress
import com.github.adriianh.melo.resources.stats_low_data_title
import com.github.adriianh.melo.resources.stats_months_short
import com.github.adriianh.melo.resources.stats_period_4w
import com.github.adriianh.melo.resources.stats_period_4w_long
import com.github.adriianh.melo.resources.stats_period_4w_short
import com.github.adriianh.melo.resources.stats_period_6m
import com.github.adriianh.melo.resources.stats_period_6m_long
import com.github.adriianh.melo.resources.stats_period_all
import com.github.adriianh.melo.resources.stats_period_all_long
import com.github.adriianh.melo.resources.stats_period_menu_section_period
import com.github.adriianh.melo.resources.stats_period_menu_section_range
import com.github.adriianh.melo.resources.stats_period_year
import com.github.adriianh.melo.resources.stats_period_year_long
import com.github.adriianh.melo.resources.stats_unit_auto
import com.github.adriianh.melo.resources.stats_unit_days_short
import com.github.adriianh.melo.resources.stats_unit_hours_short
import com.github.adriianh.melo.resources.stats_unit_minutes_short
import com.github.adriianh.melo.resources.stats_wrapped_badge
import com.github.adriianh.melo.resources.stats_wrapped_compact_action
import com.github.adriianh.melo.resources.stats_wrapped_title
import com.github.adriianh.melo.ui.player.rememberPrefersReducedMotion
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloMotion
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val KPI_COUNT_UP_MS = 520

@Composable
internal fun PeriodSelectorBar(
    periods: List<StatsPeriod>,
    selected: StatsPeriod,
    compact: Boolean,
    onSelect: (StatsPeriod) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    val backgroundColor = accentColor.copy(alpha = 0.2f)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = MeloColors.pillSurface,
        border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.pillBorder),
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            periods.forEach { period ->
                val isSelected = period == selected
                val label = periodLabel(period, compact = compact)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .then(if (compact) Modifier.weight(1f) else Modifier)
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (isSelected) backgroundColor else Color.Transparent)
                            .clickable(role = Role.Tab) { onSelect(period) }
                            .padding(horizontal = if (compact) 8.dp else 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = label,
                        style = MeloType.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) accentColor else MeloColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun periodLabel(
    period: StatsPeriod,
    compact: Boolean,
): String =
    when (period) {
        StatsPeriod.Last4Weeks ->
            stringResource(if (compact) Res.string.stats_period_4w_short else Res.string.stats_period_4w)
        StatsPeriod.Last6Months -> stringResource(Res.string.stats_period_6m)
        is StatsPeriod.Year -> stringResource(Res.string.stats_period_year)
        is StatsPeriod.Custom -> period.labelShort
        StatsPeriod.AllTime -> stringResource(Res.string.stats_period_all)
    }

@Composable
private fun periodLongLabel(period: StatsPeriod): String =
    when (period) {
        StatsPeriod.Last4Weeks -> stringResource(Res.string.stats_period_4w_long)
        StatsPeriod.Last6Months -> stringResource(Res.string.stats_period_6m_long)
        is StatsPeriod.Year -> stringResource(Res.string.stats_period_year_long)
        is StatsPeriod.Custom -> period.labelShort
        StatsPeriod.AllTime -> stringResource(Res.string.stats_period_all_long)
    }

@Composable
internal fun CompactPeriodMenuChip(
    periods: List<StatsPeriod>,
    selected: StatsPeriod,
    displayedRange: StatsDateRange?,
    todayIso: String,
    canStepBackward: Boolean,
    canStepForward: Boolean,
    onSelectPeriod: (StatsPeriod) -> Unit,
    onStepPeriod: (Int) -> Unit,
    onSelectCustomRange: (String, String) -> Unit,
    onResetPeriod: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    var expanded by remember { mutableStateOf(false) }
    val chipLabel = periodLabel(selected, compact = true)
    val isCustom = selected is StatsPeriod.Custom

    Box(modifier = modifier) {
        Surface(
            shape = CircleShape,
            color = accentColor.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.30f)),
            modifier =
                Modifier
                    .defaultMinSize(minHeight = 44.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) { expanded = true },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = chipLabel,
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor,
                    maxLines = 1,
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(18.dp),
            containerColor = MeloColors.popupSurface,
            border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.popupBorder),
            modifier = Modifier.width(264.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(Res.string.stats_period_menu_section_period),
                    style = MeloType.labelSmall,
                    color = MeloColors.textMuted,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
                periods.forEach { period ->
                    val isSelected =
                        (period is StatsPeriod.Year && selected is StatsPeriod.Year) || period == selected
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) accentColor.copy(alpha = 0.16f) else Color.Transparent)
                                .semantics { this.selected = isSelected }
                                .clickable {
                                    onSelectPeriod(period)
                                    expanded = false
                                }.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(16.dp),
                            )
                        } else {
                            Spacer(modifier = Modifier.width(16.dp))
                        }
                        Text(
                            text = periodLongLabel(period),
                            style = MeloType.body,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) accentColor else MeloColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                HorizontalDivider(
                    color = MeloColors.surface2,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
                Text(
                    text = stringResource(Res.string.stats_period_menu_section_range),
                    style = MeloType.labelSmall,
                    color = MeloColors.textMuted,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                )
                DateRangeStepper(
                    range = displayedRange,
                    todayIso = todayIso,
                    isCustom = isCustom,
                    canStepBackward = canStepBackward,
                    canStepForward = canStepForward,
                    onStepBackward = { onStepPeriod(-1) },
                    onStepForward = { onStepPeriod(1) },
                    onSelectCustomRange = { start, end ->
                        onSelectCustomRange(start, end)
                        expanded = false
                    },
                    onResetPeriod = {
                        onResetPeriod()
                        expanded = false
                    },
                    accentColor = accentColor,
                    spreadFullWidth = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                )
            }
        }
    }
}

@Composable
internal fun TimeUnitSelectorDropdown(
    selected: StatsTimeUnit,
    onSelect: (StatsTimeUnit) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val accent = MaterialTheme.colorScheme.primary

    Box(modifier = modifier) {
        Surface(
            onClick = { expanded = true },
            shape = RoundedCornerShape(999.dp),
            color = MeloColors.pillSurface,
            border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.pillBorder),
        ) {
            Row(
                modifier =
                    Modifier
                        .heightIn(min = 32.dp)
                        .padding(start = 12.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = timeUnitLabel(selected),
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MeloColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = stringResource(Res.string.stats_a11y_time_unit),
                    tint = MeloColors.textSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = MeloColors.popupSurface,
            border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.popupBorder),
            tonalElevation = 0.dp,
            shadowElevation = 16.dp,
            modifier = Modifier.widthIn(min = 148.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                StatsTimeUnit.entries.forEach { unit ->
                    val isSelected = unit == selected
                    Row(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) accent.copy(alpha = 0.16f) else Color.Transparent)
                                .clickable(role = Role.Button) {
                                    expanded = false
                                    onSelect(unit)
                                }.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = timeUnitLabel(unit),
                            style = MeloType.labelMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) accent else MeloColors.textPrimary,
                        )
                        if (isSelected) {
                            Spacer(modifier = Modifier.width(12.dp))
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun timeUnitLabel(unit: StatsTimeUnit): String =
    when (unit) {
        StatsTimeUnit.AUTO -> stringResource(Res.string.stats_unit_auto)
        StatsTimeUnit.MINUTES -> stringResource(Res.string.stats_unit_minutes_short)
        StatsTimeUnit.HOURS -> stringResource(Res.string.stats_unit_hours_short)
        StatsTimeUnit.DAYS -> stringResource(Res.string.stats_unit_days_short)
    }

@Composable
internal fun DateRangeStepper(
    range: StatsDateRange?,
    todayIso: String,
    isCustom: Boolean,
    canStepBackward: Boolean,
    canStepForward: Boolean,
    onStepBackward: () -> Unit,
    onStepForward: () -> Unit,
    onSelectCustomRange: (startDateIso: String, endDateIso: String) -> Unit,
    onResetPeriod: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    spreadFullWidth: Boolean = false,
) {
    var pickerExpanded by remember { mutableStateOf(false) }
    val shortMonths = stringResource(Res.string.stats_months_short).split(",")
    val label =
        if (range != null) {
            formatDateRangeLabel(range, shortMonths)
        } else {
            stringResource(Res.string.stats_date_all_time)
        }
    val textColor = if (isCustom) accentColor else MeloColors.textSecondary
    val disabledTint = MeloColors.textMuted.copy(alpha = 0.35f)
    val pickerA11y = stringResource(Res.string.stats_a11y_select_date_range)

    Box(modifier = modifier) {
        Row(
            modifier = if (spreadFullWidth) Modifier.fillMaxWidth() else Modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (spreadFullWidth) Arrangement.SpaceBetween else Arrangement.spacedBy(2.dp),
        ) {
            IconButton(
                onClick = onStepBackward,
                enabled = canStepBackward,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronLeft,
                    contentDescription = stringResource(Res.string.stats_a11y_prev_period),
                    tint = if (canStepBackward) MeloColors.textPrimary else disabledTint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Row(
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button) { pickerExpanded = true }
                        .semantics { contentDescription = "$pickerA11y: $label" }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = null,
                    tint = if (isCustom) accentColor else MeloColors.textMuted,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = label,
                    style = MeloType.labelMedium,
                    fontWeight = if (isCustom) FontWeight.SemiBold else FontWeight.Medium,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onStepForward,
                enabled = canStepForward,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = stringResource(Res.string.stats_a11y_next_period),
                    tint = if (canStepForward) MeloColors.textPrimary else disabledTint,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        StatsDateRangePopover(
            expanded = pickerExpanded,
            initialRange = range,
            todayIso = todayIso,
            onDismiss = { pickerExpanded = false },
            onReset = {
                pickerExpanded = false
                onResetPeriod()
            },
            onConfirm = { startDateIso, endDateIso ->
                pickerExpanded = false
                onSelectCustomRange(startDateIso, endDateIso)
            },
        )
    }
}

internal fun formatDateRangeLabel(
    range: StatsDateRange,
    shortMonths: List<String>,
): String {
    val startParts = parseIsoDateParts(range.startDateIso)
    val endParts = parseIsoDateParts(range.endDateIso)
    return when {
        startParts == null || endParts == null -> "${range.startDateIso} – ${range.endDateIso}"
        startParts == endParts -> formatDateParts(startParts, shortMonths, includeYear = true)
        startParts.first == endParts.first ->
            "${formatDateParts(startParts, shortMonths, includeYear = false)} – " +
                formatDateParts(endParts, shortMonths, includeYear = true)
        else ->
            "${formatDateParts(startParts, shortMonths, includeYear = true)} – " +
                formatDateParts(endParts, shortMonths, includeYear = true)
    }
}

internal fun parseIsoDateParts(isoDate: String): Triple<Int, Int, Int>? {
    val parts = isoDate.split("-")
    if (parts.size != 3) return null
    val year = parts[0].toIntOrNull()
    val month = parts[1].toIntOrNull()
    val day = parts[2].toIntOrNull()
    return if (year != null && month != null && day != null) Triple(year, month, day) else null
}

private fun formatDateParts(
    parts: Triple<Int, Int, Int>,
    shortMonths: List<String>,
    includeYear: Boolean,
): String {
    val (year, month, day) = parts
    val monthLabel =
        shortMonths
            .getOrNull(month - 1)
            ?.takeIf { it.isNotBlank() }
            ?: month.toString().padStart(2, '0')
    return if (includeYear) "$day $monthLabel $year" else "$day $monthLabel"
}

@Composable
internal fun WrappedEntryBanner(
    year: Int,
    prominent: Boolean,
    onOpenWrapped: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val badgeText = stringResource(Res.string.stats_wrapped_badge, year)
    val titleText = stringResource(Res.string.stats_wrapped_title)
    val gradient =
        Brush.linearGradient(
            colors = listOf(Color(0xFFE5C853), Color(0xFFF59E0B), Color(0xFFF43F7A)),
        )

    if (prominent) {
        Box(
            modifier =
                modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(gradient)
                    .clickable(role = Role.Button, onClick = onOpenWrapped)
                    .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = badgeText,
                        style = MeloType.labelSmall.copy(letterSpacing = 1.2.sp),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1A160A),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = titleText,
                        style = MeloType.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF141108),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier =
                        Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1A160A)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = titleText,
                        tint = Color(0xFFE5C853),
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = statsCardContainerColor(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            onClick = onOpenWrapped,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = badgeText,
                        style = MeloType.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = titleText,
                        style = MeloType.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MeloColors.textPrimary,
                    )
                }
                Text(
                    text = stringResource(Res.string.stats_wrapped_compact_action),
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

private const val STATS_CARD_ALPHA = 0.52f

@Composable
internal fun statsCardContainerColor(alpha: Float = STATS_CARD_ALPHA): Color =
    if (alpha == STATS_CARD_ALPHA) {
        MeloColors.cardSurface
    } else if (MeloColors.reduceTransparency) {
        MeloColors.surface1
    } else {
        MeloColors.surface1.copy(alpha = alpha)
    }

@Composable
internal fun StatsKpiTile(
    label: String,
    targetValue: Int,
    valueFormatter: (Int) -> String,
    subtitle: String?,
    highlightValue: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val effectiveReduceMotion = reduceMotion || rememberPrefersReducedMotion()
    val animated =
        remember(effectiveReduceMotion) {
            Animatable(if (effectiveReduceMotion) targetValue.toFloat() else 0f)
        }

    LaunchedEffect(targetValue, effectiveReduceMotion) {
        if (effectiveReduceMotion) {
            animated.snapTo(targetValue.toFloat())
        } else {
            animated.animateTo(
                targetValue = targetValue.toFloat(),
                animationSpec = tween(KPI_COUNT_UP_MS, easing = MeloMotion.EmphasizedDecelerateEasing),
            )
        }
    }

    val formattedValue = valueFormatter(animated.value.roundToInt())
    Surface(
        modifier =
            modifier.semantics(mergeDescendants = true) {
                contentDescription = "$label: ${valueFormatter(targetValue)}${subtitle?.let { ", $it" }.orEmpty()}"
            },
        shape = RoundedCornerShape(18.dp),
        color = statsCardContainerColor(),
        border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.cardBorder),
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Text(
                text = label,
                style = MeloType.labelMedium,
                color = MeloColors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = formattedValue,
                style = MeloType.titleLarge.copy(fontSize = 26.sp, lineHeight = 32.sp),
                fontWeight = FontWeight.ExtraBold,
                color = if (highlightValue) MaterialTheme.colorScheme.primary else MeloColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MeloType.labelSmall,
                    color = MeloColors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
internal fun StatsChartCard(
    modifier: Modifier = Modifier,
    title: String,
    trailingText: String? = null,
    trailingHighlight: Boolean = false,
    headerAction: (@Composable () -> Unit)? = null,
    showDataTable: Boolean,
    onToggleDataTable: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = statsCardContainerColor(),
        border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.cardBorder),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MeloType.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MeloColors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!trailingText.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = trailingText,
                            style = MeloType.labelMedium,
                            color = if (trailingHighlight) MaterialTheme.colorScheme.primary else MeloColors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    headerAction?.invoke()
                    IconButton(
                        onClick = onToggleDataTable,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = if (showDataTable) Icons.Default.BarChart else Icons.Default.TableRows,
                            contentDescription =
                                stringResource(
                                    if (showDataTable) {
                                        Res.string.stats_a11y_show_chart
                                    } else {
                                        Res.string.stats_a11y_show_table
                                    },
                                ),
                            tint = if (showDataTable) MaterialTheme.colorScheme.primary else MeloColors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
internal fun StatsLowDataCard(
    playCount: Int,
    requiredPlays: Int,
    modifier: Modifier = Modifier,
) {
    val progress = (playCount.toFloat() / requiredPlays.coerceAtLeast(1)).coerceIn(0f, 1f)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = statsCardContainerColor(),
        border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.cardBorder),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Default.BarChart,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp),
            )
            Text(
                text = stringResource(Res.string.stats_low_data_title),
                style = MeloType.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MeloColors.textPrimary,
            )
            Text(
                text = stringResource(Res.string.stats_low_data_body),
                style = MeloType.body,
                color = MeloColors.textSecondary,
            )
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(0.75f).height(8.dp).clip(RoundedCornerShape(999.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MeloColors.surface2,
            )
            Text(
                text = stringResource(Res.string.stats_low_data_progress, playCount, requiredPlays),
                style = MeloType.labelMedium,
                color = MeloColors.textMuted,
            )
        }
    }
}

@Composable
internal fun StatsEmptyPeriodCard(
    range: StatsDateRange?,
    onResetPeriod: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    val shortMonths = stringResource(Res.string.stats_months_short).split(",")
    val rangeLabel =
        if (range != null) {
            formatDateRangeLabel(range, shortMonths)
        } else {
            stringResource(Res.string.stats_date_all_time)
        }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = statsCardContainerColor(),
        border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.cardBorder),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier =
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp),
                )
            }
            Text(
                text = stringResource(Res.string.stats_empty_period_title),
                style = MeloType.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MeloColors.textPrimary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(Res.string.stats_empty_period_body, rangeLabel),
                style = MeloType.body,
                color = MeloColors.textSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                onClick = onResetPeriod,
                shape = RoundedCornerShape(999.dp),
                color = accent.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.40f)),
            ) {
                Text(
                    text = stringResource(Res.string.stats_empty_period_reset),
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                )
            }
        }
    }
}

internal fun formatGroupedInt(value: Int): String {
    val digits = value.coerceAtLeast(0).toString()
    if (digits.length <= 3) return digits
    val sb = StringBuilder()
    val rem = digits.length % 3
    for (i in digits.indices) {
        if (i > 0 && (i - rem) % 3 == 0) sb.append(' ')
        sb.append(digits[i])
    }
    return sb.toString()
}

internal fun formatHour12(hour: Int): String {
    val normalized = ((hour % 24) + 24) % 24
    return when {
        normalized == 0 -> "12 am"
        normalized < 12 -> "$normalized am"
        normalized == 12 -> "12 pm"
        else -> "${normalized - 12} pm"
    }
}

private const val FORMAT_MS_PER_MINUTE = 60_000L
private const val FORMAT_MS_PER_HOUR = 3_600_000L
private const val FORMAT_MS_PER_DAY = 86_400_000L
private const val AUTO_DAYS_THRESHOLD_MS = 48L * FORMAT_MS_PER_HOUR

internal fun formatDurationForUnit(
    totalMs: Long,
    unit: StatsTimeUnit,
): String {
    val safeMs = totalMs.coerceAtLeast(0L)
    val effectiveUnit =
        if (unit == StatsTimeUnit.AUTO) {
            when {
                safeMs < FORMAT_MS_PER_HOUR -> StatsTimeUnit.MINUTES
                safeMs < AUTO_DAYS_THRESHOLD_MS -> StatsTimeUnit.HOURS
                else -> StatsTimeUnit.DAYS
            }
        } else {
            unit
        }
    return when (effectiveUnit) {
        StatsTimeUnit.MINUTES -> {
            val mins =
                if (safeMs == 0L) {
                    0
                } else {
                    (safeMs / FORMAT_MS_PER_MINUTE).toInt().coerceAtLeast(1)
                }
            "${formatGroupedInt(mins)} min"
        }

        StatsTimeUnit.HOURS, StatsTimeUnit.AUTO -> {
            if (safeMs == 0L) {
                "0 h"
            } else {
                val hours = safeMs.toDouble() / FORMAT_MS_PER_HOUR.toDouble()
                if (hours < 10.0) {
                    "${formatOneDecimal(hours)} h"
                } else {
                    "${formatGroupedInt(hours.roundToInt())} h"
                }
            }
        }

        StatsTimeUnit.DAYS -> {
            if (safeMs == 0L) {
                "0 d"
            } else {
                val days = safeMs.toDouble() / FORMAT_MS_PER_DAY.toDouble()
                if (days < 10.0) {
                    "${formatOneDecimal(days)} d"
                } else {
                    "${formatGroupedInt(days.roundToInt())} d"
                }
            }
        }
    }
}

internal fun formatCompactBarValue(
    totalMs: Long,
    unit: StatsTimeUnit,
): String {
    val safeMs = totalMs.coerceAtLeast(0L)
    if (safeMs == 0L) return "0"
    val effectiveUnit =
        if (unit == StatsTimeUnit.AUTO) {
            when {
                safeMs < FORMAT_MS_PER_HOUR -> StatsTimeUnit.MINUTES
                safeMs < AUTO_DAYS_THRESHOLD_MS -> StatsTimeUnit.HOURS
                else -> StatsTimeUnit.DAYS
            }
        } else {
            unit
        }
    return when (effectiveUnit) {
        StatsTimeUnit.MINUTES -> (safeMs / FORMAT_MS_PER_MINUTE).toInt().coerceAtLeast(1).toString()
        StatsTimeUnit.HOURS, StatsTimeUnit.AUTO -> {
            val hours = safeMs.toDouble() / FORMAT_MS_PER_HOUR.toDouble()
            if (hours < 10.0) formatOneDecimal(hours) else hours.roundToInt().toString()
        }
        StatsTimeUnit.DAYS -> {
            val days = safeMs.toDouble() / FORMAT_MS_PER_DAY.toDouble()
            if (days < 10.0) formatOneDecimal(days) else days.roundToInt().toString()
        }
    }
}

private fun formatOneDecimal(value: Double): String {
    val tenths = (value * 10.0).roundToInt().coerceAtLeast(1)
    val whole = tenths / 10
    val frac = tenths % 10
    return if (frac == 0) whole.toString() else "$whole.$frac"
}

/**
 * Ensures the monthly bar chart always renders a complete calendar timeline for the active
 * period (e.g. 12 months for Year / AllTime, 6 months for Last6Months / Last4Weeks), filling
 * months without recorded plays as 0 ms so a single active month never stretches across the card.
 */
internal fun buildMonthlyTimeline(
    period: StatsPeriod,
    timeByMonth: List<TimeBucketStat>,
    currentDate: CurrentStatsDate,
): List<TimeBucketStat> {
    val byKey = timeByMonth.associateBy { it.bucketKey }
    val expectedKeys =
        when (period) {
            is StatsPeriod.Year ->
                (1..12).map { month -> formatYearMonthKey(period.year, month) }

            StatsPeriod.Last6Months, StatsPeriod.Last4Weeks ->
                trailingMonthKeys(currentDate.year, currentDate.monthNumber, count = 6)

            StatsPeriod.AllTime, is StatsPeriod.Custom ->
                if (timeByMonth.size >= 6) {
                    timeByMonth.takeLast(12).map { it.bucketKey }
                } else {
                    (1..12).map { month -> formatYearMonthKey(currentDate.year, month) }
                }
        }
    return expectedKeys.map { key ->
        byKey[key] ?: TimeBucketStat(bucketKey = key, totalMs = 0L, playCount = 0)
    }
}

private fun trailingMonthKeys(
    endYear: Int,
    endMonth: Int,
    count: Int,
): List<String> {
    val totalMonths = endYear * 12 + (endMonth - 1)
    return (count - 1 downTo 0).map { offset ->
        val idx = totalMonths - offset
        val year = idx / 12
        val month = (idx % 12) + 1
        formatYearMonthKey(year, month)
    }
}

private fun formatYearMonthKey(
    year: Int,
    month: Int,
): String = "$year-${month.toString().padStart(2, '0')}"
