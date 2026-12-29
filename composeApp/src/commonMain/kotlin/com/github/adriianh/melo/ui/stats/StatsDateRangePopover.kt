@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.stats

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.adriianh.core.domain.model.STATS_HISTORY_YEARS_BACK
import com.github.adriianh.core.domain.model.StatsDateRange
import com.github.adriianh.core.domain.model.buildCalendarMonthGrid
import com.github.adriianh.core.domain.model.formatIsoDate
import com.github.adriianh.core.domain.model.shiftYearMonth
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.stats_date_picker_apply
import com.github.adriianh.melo.resources.stats_date_picker_cancel
import com.github.adriianh.melo.resources.stats_date_picker_next_month
import com.github.adriianh.melo.resources.stats_date_picker_prev_month
import com.github.adriianh.melo.resources.stats_date_picker_range_hint
import com.github.adriianh.melo.resources.stats_date_picker_reset
import com.github.adriianh.melo.resources.stats_date_picker_select_month_year
import com.github.adriianh.melo.resources.stats_months_short
import com.github.adriianh.melo.resources.stats_weekdays_short
import com.github.adriianh.melo.resources.wrapped_months_full
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

private const val CALENDAR_COLUMNS = 7
private const val MONTHS_PER_ROW = 4
private const val TOTAL_MONTHS = 12
private const val YEARS_PER_ROW = 3

@Composable
internal fun StatsDateRangePopover(
    expanded: Boolean,
    initialRange: StatsDateRange?,
    todayIso: String,
    onDismiss: () -> Unit,
    onReset: () -> Unit,
    onConfirm: (startDateIso: String, endDateIso: String) -> Unit,
) {
    val todayParts = remember(todayIso) { parseIsoDateParts(todayIso) }
    val todayYear = todayParts?.first ?: 2026
    val todayMonth = todayParts?.second ?: 12

    val anchorParts =
        remember(initialRange, todayIso) {
            parseIsoDateParts(initialRange?.endDateIso ?: todayIso)
        }

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = MeloColors.popupSurface,
        tonalElevation = 0.dp,
        shadowElevation = 16.dp,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(MeloColors.surfaceBorderWidth, MeloColors.popupBorder),
    ) {
        StatsDateRangePopoverContent(
            initialRange = initialRange,
            initialYear = anchorParts?.first ?: todayYear,
            initialMonth = anchorParts?.second ?: todayMonth,
            todayIso = todayIso,
            todayYear = todayYear,
            todayMonth = todayMonth,
            onDismiss = onDismiss,
            onReset = onReset,
            onConfirm = onConfirm,
        )
    }
}

@Composable
private fun StatsDateRangePopoverContent(
    initialRange: StatsDateRange?,
    initialYear: Int,
    initialMonth: Int,
    todayIso: String,
    todayYear: Int,
    todayMonth: Int,
    onDismiss: () -> Unit,
    onReset: () -> Unit,
    onConfirm: (startDateIso: String, endDateIso: String) -> Unit,
) {
    var displayYear by remember(initialYear) { mutableIntStateOf(initialYear) }
    var displayMonth by remember(initialMonth) { mutableIntStateOf(initialMonth) }
    var selectingMonthYear by remember { mutableStateOf(false) }
    var draftStart by remember(initialRange) { mutableStateOf(initialRange?.startDateIso) }
    var draftEnd by remember(initialRange) { mutableStateOf(initialRange?.endDateIso) }

    val accent = MaterialTheme.colorScheme.primary
    val fullMonths = stringResource(Res.string.wrapped_months_full).split(",")
    val shortMonths = stringResource(Res.string.stats_months_short).split(",")
    val weekdays = stringResource(Res.string.stats_weekdays_short).split(",")
    val draftPreview = formatDraftPreview(draftStart, draftEnd, shortMonths)

    val minYear = todayYear - STATS_HISTORY_YEARS_BACK

    Column(
        modifier = Modifier.width(324.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = draftPreview,
            style = MeloType.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (draftStart != null) accent else MeloColors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        PopoverMonthHeader(
            monthName = fullMonths.getOrNull(displayMonth - 1).orEmpty(),
            year = displayYear,
            selectingMonthYear = selectingMonthYear,
            canGoPrevMonth = displayYear > minYear || (displayYear == minYear && displayMonth > 1),
            canGoNextMonth = displayYear < todayYear || (displayYear == todayYear && displayMonth < todayMonth),
            onToggleMonthYear = { selectingMonthYear = !selectingMonthYear },
            onStepMonth = { delta ->
                val (y, m) = shiftYearMonth(displayYear, displayMonth, delta)
                displayYear = y
                displayMonth = m
            },
        )

        if (selectingMonthYear) {
            MonthYearSelectorGrid(
                selectedYear = displayYear,
                selectedMonth = displayMonth,
                maxYear = todayYear,
                maxMonthInMaxYear = todayMonth,
                shortMonths = shortMonths,
                onSelectYear = { newYear ->
                    displayYear = newYear
                    if (newYear == todayYear && displayMonth > todayMonth) {
                        displayMonth = todayMonth
                    }
                },
                onSelectMonth = { newMonth ->
                    displayMonth = newMonth
                    selectingMonthYear = false
                },
            )
        } else {
            CalendarDaysGrid(
                year = displayYear,
                month = displayMonth,
                todayIso = todayIso,
                weekdays = weekdays,
                selectedStartIso = draftStart,
                selectedEndIso = draftEnd,
                onSelectDay = { clickedIso ->
                    val (nextStart, nextEnd) = nextDraftSelection(draftStart, draftEnd, clickedIso)
                    draftStart = nextStart
                    draftEnd = nextEnd
                },
            )
        }

        HorizontalDivider(color = MeloColors.border)

        PopoverFooterRow(
            canApply = draftStart != null,
            onReset = onReset,
            onDismiss = onDismiss,
            onApply = {
                val start = draftStart ?: return@PopoverFooterRow
                onConfirm(start, draftEnd ?: start)
            },
        )
    }
}

@Composable
private fun formatDraftPreview(
    draftStart: String?,
    draftEnd: String?,
    shortMonths: List<String>,
): String =
    when {
        draftStart != null && draftEnd != null ->
            formatDateRangeLabel(StatsDateRange(draftStart, draftEnd), shortMonths)
        draftStart != null ->
            formatDateRangeLabel(StatsDateRange(draftStart, draftStart), shortMonths)
        else -> stringResource(Res.string.stats_date_picker_range_hint)
    }

@Composable
private fun PopoverMonthHeader(
    monthName: String,
    year: Int,
    selectingMonthYear: Boolean,
    canGoPrevMonth: Boolean,
    canGoNextMonth: Boolean,
    onToggleMonthYear: () -> Unit,
    onStepMonth: (Int) -> Unit,
) {
    val disabledTint = MeloColors.textMuted.copy(alpha = 0.35f)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier =
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button, onClick = onToggleMonthYear)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "$monthName $year",
                style = MeloType.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MeloColors.textPrimary,
            )
            Icon(
                imageVector =
                    if (selectingMonthYear) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = stringResource(Res.string.stats_date_picker_select_month_year),
                tint = MeloColors.textSecondary,
                modifier = Modifier.size(18.dp),
            )
        }

        if (!selectingMonthYear) {
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(
                    onClick = { onStepMonth(-1) },
                    enabled = canGoPrevMonth,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = stringResource(Res.string.stats_date_picker_prev_month),
                        tint = if (canGoPrevMonth) MeloColors.textPrimary else disabledTint,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(
                    onClick = { onStepMonth(1) },
                    enabled = canGoNextMonth,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = stringResource(Res.string.stats_date_picker_next_month),
                        tint = if (canGoNextMonth) MeloColors.textPrimary else disabledTint,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PopoverFooterRow(
    canApply: Boolean,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    onApply: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(Res.string.stats_date_picker_reset),
            style = MeloType.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MeloColors.textSecondary,
            modifier =
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onReset)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(Res.string.stats_date_picker_cancel),
                style = MeloType.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MeloColors.textMuted,
                modifier =
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClick = onDismiss)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
            )
            Surface(
                onClick = onApply,
                enabled = canApply,
                shape = RoundedCornerShape(999.dp),
                color = if (canApply) accent else MeloColors.surface2,
            ) {
                Text(
                    text = stringResource(Res.string.stats_date_picker_apply),
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (canApply) MaterialTheme.colorScheme.onPrimary else MeloColors.textMuted,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
        }
    }
}

@Composable
private fun MonthYearSelectorGrid(
    selectedYear: Int,
    selectedMonth: Int,
    maxYear: Int,
    maxMonthInMaxYear: Int,
    shortMonths: List<String>,
    onSelectYear: (Int) -> Unit,
    onSelectMonth: (Int) -> Unit,
) {
    val years = remember(maxYear) { (maxYear - STATS_HISTORY_YEARS_BACK..maxYear).toList() }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (rowYears in years.chunked(YEARS_PER_ROW)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (year in rowYears) {
                    YearSelectorChip(
                        year = year,
                        isSelected = year == selectedYear,
                        onClick = { onSelectYear(year) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        HorizontalDivider(color = MeloColors.border.copy(alpha = 0.6f))

        for (rowStart in 1..TOTAL_MONTHS step MONTHS_PER_ROW) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (month in rowStart until (rowStart + MONTHS_PER_ROW)) {
                    val rawLabel = shortMonths.getOrNull(month - 1) ?: month.toString()
                    MonthSelectorChip(
                        label = rawLabel.replaceFirstChar { it.uppercase() },
                        isSelected = month == selectedMonth,
                        isFuture = selectedYear == maxYear && month > maxMonthInMaxYear,
                        onClick = { onSelectMonth(month) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun YearSelectorChip(
    year: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier =
            modifier
                .height(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isSelected) accent.copy(alpha = 0.20f) else MeloColors.surface2)
                .border(
                    width = 1.dp,
                    color = if (isSelected) accent else Color.Transparent,
                    shape = RoundedCornerShape(10.dp),
                ).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = year.toString(),
            style = MeloType.labelMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) accent else MeloColors.textPrimary,
        )
    }
}

@Composable
private fun MonthSelectorChip(
    label: String,
    isSelected: Boolean,
    isFuture: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier =
            modifier
                .height(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isSelected) accent.copy(alpha = 0.20f) else Color.Transparent)
                .then(if (!isFuture) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MeloType.labelMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color =
                when {
                    isFuture -> MeloColors.textMuted.copy(alpha = 0.30f)
                    isSelected -> accent
                    else -> MeloColors.textPrimary
                },
        )
    }
}

@Composable
private fun CalendarDaysGrid(
    year: Int,
    month: Int,
    todayIso: String,
    weekdays: List<String>,
    selectedStartIso: String?,
    selectedEndIso: String?,
    onSelectDay: (String) -> Unit,
) {
    val grid = remember(year, month) { buildCalendarMonthGrid(year, month) }
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = MaterialTheme.colorScheme.onPrimary
    val rangeFill = accent.copy(alpha = 0.18f)
    val totalSlots = grid.leadingEmptyDays + grid.daysInMonth
    val rows = (totalSlots + CALENDAR_COLUMNS - 1) / CALENDAR_COLUMNS
    val hasRange = selectedStartIso != null && selectedEndIso != null && selectedStartIso != selectedEndIso

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            for (col in 0 until CALENDAR_COLUMNS) {
                val label = weekdays.getOrNull(col)?.take(2).orEmpty()
                Text(
                    text = label,
                    style = MeloType.labelSmall,
                    color = MeloColors.textMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).padding(bottom = 4.dp),
                )
            }
        }

        for (row in 0 until rows) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0 until CALENDAR_COLUMNS) {
                    val day = row * CALENDAR_COLUMNS + col - grid.leadingEmptyDays + 1
                    if (day !in 1..grid.daysInMonth) {
                        Spacer(modifier = Modifier.weight(1f).height(36.dp))
                    } else {
                        val dayIso = formatIsoDate(year, month, day)
                        val isStart = dayIso == selectedStartIso
                        val isEnd = dayIso == selectedEndIso
                        val isInRange =
                            hasRange && dayIso > selectedStartIso && dayIso < selectedEndIso

                        CalendarDayCell(
                            day = day,
                            isFuture = todayIso.isNotEmpty() && dayIso > todayIso,
                            isStart = isStart,
                            isEnd = isEnd,
                            isInRange = isInRange,
                            hasRange = hasRange,
                            isToday = dayIso == todayIso,
                            accent = accent,
                            onAccent = onAccent,
                            rangeFill = rangeFill,
                            onClick = { onSelectDay(dayIso) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCell(
    day: Int,
    isFuture: Boolean,
    isStart: Boolean,
    isEnd: Boolean,
    isInRange: Boolean,
    hasRange: Boolean,
    isToday: Boolean,
    accent: Color,
    onAccent: Color,
    rangeFill: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isEndpoint = isStart || isEnd
    val textColor =
        when {
            isFuture -> MeloColors.textMuted.copy(alpha = 0.28f)
            isEndpoint -> onAccent
            else -> MeloColors.textPrimary
        }

    Box(
        modifier = modifier.height(36.dp),
        contentAlignment = Alignment.Center,
    ) {
        RangeHighlightStrip(
            isInRange = isInRange,
            hasRange = hasRange,
            isStart = isStart,
            isEnd = isEnd,
            rangeFill = rangeFill,
        )

        Box(
            modifier =
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(if (isEndpoint) accent else Color.Transparent)
                    .then(
                        if (isToday && !isEndpoint) {
                            Modifier.border(1.dp, accent.copy(alpha = 0.55f), CircleShape)
                        } else {
                            Modifier
                        },
                    ).then(if (!isFuture) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = day.toString(),
                style = MeloType.labelMedium,
                fontWeight = if (isEndpoint || isToday) FontWeight.Bold else FontWeight.Normal,
                color = textColor,
            )
        }
    }
}

@Composable
private fun BoxScope.RangeHighlightStrip(
    isInRange: Boolean,
    hasRange: Boolean,
    isStart: Boolean,
    isEnd: Boolean,
    rangeFill: Color,
) {
    when {
        isInRange -> Box(modifier = Modifier.fillMaxSize().padding(vertical = 2.dp).background(rangeFill))
        hasRange && isStart ->
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(0.5f)
                        .fillMaxHeight()
                        .padding(vertical = 2.dp)
                        .align(Alignment.CenterEnd)
                        .background(rangeFill),
            )
        hasRange && isEnd ->
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(0.5f)
                        .fillMaxHeight()
                        .padding(vertical = 2.dp)
                        .align(Alignment.CenterStart)
                        .background(rangeFill),
            )
    }
}

internal fun nextDraftSelection(
    currentStart: String?,
    currentEnd: String?,
    clickedIso: String,
): Pair<String, String?> =
    when {
        currentStart == null || currentEnd != null -> clickedIso to null
        clickedIso < currentStart -> clickedIso to currentStart
        else -> currentStart to clickedIso
    }
