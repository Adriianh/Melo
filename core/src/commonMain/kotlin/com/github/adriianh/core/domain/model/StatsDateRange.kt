package com.github.adriianh.core.domain.model

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.daysUntil
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

private const val FOUR_WEEKS_SPAN_DAYS = 27
private const val SIX_MONTHS_COUNT = 6
const val STATS_HISTORY_YEARS_BACK: Int = 5
private const val LAST_MONTH = 12
private const val LAST_DAY_OF_DECEMBER = 31

/** Inclusive ISO-8601 date range (`YYYY-MM-DD`) displayed for the active [StatsPeriod]. */
data class StatsDateRange(
    val startDateIso: String,
    val endDateIso: String,
)

/** Calendar layout metadata for rendering a Monday-first month grid. */
data class CalendarMonthGrid(
    val year: Int,
    val monthNumber: Int,
    val leadingEmptyDays: Int,
    val daysInMonth: Int,
)

/**
 * Resolves the inclusive calendar range represented by this [StatsPeriod] as of [today],
 * or `null` for [StatsPeriod.AllTime].
 */
fun StatsPeriod.resolveDisplayRange(today: CurrentStatsDate): StatsDateRange? {
    val todayDate = today.toLocalDate()
    return when (this) {
        StatsPeriod.AllTime -> null
        StatsPeriod.Last4Weeks -> {
            val start = todayDate.minus(DatePeriod(days = FOUR_WEEKS_SPAN_DAYS))
            StatsDateRange(startDateIso = start.toString(), endDateIso = todayDate.toString())
        }
        StatsPeriod.Last6Months -> {
            val start = todayDate.minus(DatePeriod(months = SIX_MONTHS_COUNT))
            StatsDateRange(startDateIso = start.toString(), endDateIso = todayDate.toString())
        }
        is StatsPeriod.Year -> {
            val start = LocalDate(year, 1, 1)
            val end = if (year == todayDate.year) todayDate else LocalDate(year, LAST_MONTH, LAST_DAY_OF_DECEMBER)
            StatsDateRange(startDateIso = start.toString(), endDateIso = end.toString())
        }
        is StatsPeriod.Custom -> normalizedCustomRange(startDateIso, endDateIso)
    }
}

/** Whether stepping backward (`direction = -1`) from this [StatsPeriod] is allowed as of [today]. */
fun StatsPeriod.canShiftBackward(today: CurrentStatsDate): Boolean {
    val minYear = today.year - STATS_HISTORY_YEARS_BACK
    val minDate = LocalDate(minYear, 1, 1)
    return when (this) {
        StatsPeriod.AllTime -> false
        is StatsPeriod.Year -> year > minYear
        StatsPeriod.Last4Weeks, StatsPeriod.Last6Months -> true
        is StatsPeriod.Custom -> {
            val range = normalizedCustomRange(startDateIso, endDateIso)
            val start = runCatching { LocalDate.parse(range.startDateIso) }.getOrNull()
            start != null && start > minDate
        }
    }
}

/** Whether stepping forward (`direction = +1`) from this [StatsPeriod] is meaningful as of [today]. */
fun StatsPeriod.canShiftForward(today: CurrentStatsDate): Boolean {
    val todayDate = today.toLocalDate()
    return when (this) {
        StatsPeriod.AllTime, StatsPeriod.Last4Weeks, StatsPeriod.Last6Months -> false
        is StatsPeriod.Year -> year < todayDate.year
        is StatsPeriod.Custom -> {
            val range = normalizedCustomRange(startDateIso, endDateIso)
            val end = runCatching { LocalDate.parse(range.endDateIso) }.getOrNull()
            end != null && end < todayDate
        }
    }
}

/**
 * Steps this [StatsPeriod] backward (`direction < 0`) or forward (`direction > 0`),
 * clamped at [today]. Returns `null` when stepping is not allowed.
 */
fun StatsPeriod.shiftBy(
    direction: Int,
    today: CurrentStatsDate,
): StatsPeriod? {
    if (direction == 0) return null
    val todayDate = today.toLocalDate()
    return when (this) {
        StatsPeriod.AllTime -> null
        is StatsPeriod.Year -> shiftYear(year, direction, todayDate.year)
        StatsPeriod.Last4Weeks ->
            if (direction < 0) {
                val end = todayDate.minus(DatePeriod(days = FOUR_WEEKS_SPAN_DAYS + 1))
                val start = end.minus(DatePeriod(days = FOUR_WEEKS_SPAN_DAYS))
                StatsPeriod.Custom(start.toString(), end.toString())
            } else {
                null
            }
        StatsPeriod.Last6Months ->
            if (direction < 0) {
                val end = todayDate.minus(DatePeriod(months = SIX_MONTHS_COUNT)).minus(DatePeriod(days = 1))
                val start = end.minus(DatePeriod(months = SIX_MONTHS_COUNT))
                StatsPeriod.Custom(start.toString(), end.toString())
            } else {
                null
            }
        is StatsPeriod.Custom -> shiftCustomRange(this, direction, todayDate)
    }
}

private fun shiftYear(
    year: Int,
    direction: Int,
    currentYear: Int,
): StatsPeriod? {
    val minYear = currentYear - STATS_HISTORY_YEARS_BACK
    return when {
        direction < 0 && year > minYear -> StatsPeriod.Year(year - 1)
        direction > 0 && year < currentYear -> StatsPeriod.Year(year + 1)
        else -> null
    }
}

private fun shiftCustomRange(
    period: StatsPeriod.Custom,
    direction: Int,
    todayDate: LocalDate,
): StatsPeriod? {
    val minDate = LocalDate(todayDate.year - STATS_HISTORY_YEARS_BACK, 1, 1)
    val range = normalizedCustomRange(period.startDateIso, period.endDateIso)
    val start = runCatching { LocalDate.parse(range.startDateIso) }.getOrNull()
    val end = runCatching { LocalDate.parse(range.endDateIso) }.getOrNull()
    val spanDays = if (start != null && end != null) start.daysUntil(end).coerceAtLeast(0) else -1
    return when {
        start == null || end == null -> null
        direction < 0 -> {
            if (start <= minDate) return null
            val newEnd = start.minus(DatePeriod(days = 1))
            val rawStart = newEnd.minus(DatePeriod(days = spanDays))
            val clampedStart = if (rawStart < minDate) minDate else rawStart
            StatsPeriod.Custom(clampedStart.toString(), newEnd.toString())
        }
        end >= todayDate -> null
        else -> {
            val rawStart = end.plus(DatePeriod(days = 1))
            val rawEnd = rawStart.plus(DatePeriod(days = spanDays))
            val clampedEnd = if (rawEnd > todayDate) todayDate else rawEnd
            val clampedStart =
                if (rawEnd > todayDate) {
                    todayDate.minus(DatePeriod(days = spanDays))
                } else {
                    rawStart
                }
            if (clampedEnd == todayDate && spanDays == FOUR_WEEKS_SPAN_DAYS) {
                StatsPeriod.Last4Weeks
            } else {
                StatsPeriod.Custom(clampedStart.toString(), clampedEnd.toString())
            }
        }
    }
}

private fun normalizedCustomRange(
    startDateIso: String,
    endDateIso: String,
): StatsDateRange {
    val start = runCatching { LocalDate.parse(startDateIso) }.getOrNull()
    val end = runCatching { LocalDate.parse(endDateIso) }.getOrNull()
    return if (start != null && end != null && start > end) {
        StatsDateRange(startDateIso = end.toString(), endDateIso = start.toString())
    } else {
        StatsDateRange(startDateIso = startDateIso, endDateIso = endDateIso)
    }
}

/** Builds a Monday-first [CalendarMonthGrid] for the given [year] and 1-based [monthNumber]. */
fun buildCalendarMonthGrid(
    year: Int,
    monthNumber: Int,
): CalendarMonthGrid {
    val safeMonth = monthNumber.coerceIn(1, LAST_MONTH)
    val firstDay = LocalDate(year, safeMonth, 1)
    val nextMonthFirstDay = firstDay.plus(DatePeriod(months = 1))
    val daysInMonth = firstDay.daysUntil(nextMonthFirstDay)
    val leadingEmptyDays = firstDay.dayOfWeek.isoDayNumber - 1
    return CalendarMonthGrid(
        year = year,
        monthNumber = safeMonth,
        leadingEmptyDays = leadingEmptyDays,
        daysInMonth = daysInMonth,
    )
}

/** Shifts a `(year, 1-based month)` pair by [deltaMonths]. */
fun shiftYearMonth(
    year: Int,
    monthNumber: Int,
    deltaMonths: Int,
): Pair<Int, Int> {
    val totalMonths = year * LAST_MONTH + (monthNumber - 1) + deltaMonths
    val shiftedYear = totalMonths.floorDiv(LAST_MONTH)
    val shiftedMonth = totalMonths.mod(LAST_MONTH) + 1
    return shiftedYear to shiftedMonth
}

/** Formats a `(year, monthNumber, dayOfMonth)` triple into ISO `YYYY-MM-DD`. */
fun formatIsoDate(
    year: Int,
    monthNumber: Int,
    dayOfMonth: Int,
): String = LocalDate(year, monthNumber, dayOfMonth).toString()
