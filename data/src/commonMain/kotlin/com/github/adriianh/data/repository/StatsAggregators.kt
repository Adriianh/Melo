package com.github.adriianh.data.repository

import com.github.adriianh.core.domain.model.AlbumStat
import com.github.adriianh.core.domain.model.ArtistStat
import com.github.adriianh.core.domain.model.GenreStat
import com.github.adriianh.core.domain.model.HeatmapCell
import com.github.adriianh.core.domain.model.HourStat
import com.github.adriianh.core.domain.model.PlaySource
import com.github.adriianh.core.domain.model.SourceStat
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.StreakStat
import com.github.adriianh.core.domain.model.TimeBucketStat
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.TrackStat
import com.github.adriianh.data.local.PlayEventStatsQueries
import com.github.adriianh.data.local.SelectGenreShare
import com.github.adriianh.data.local.SelectHourWeekdayMatrix
import com.github.adriianh.data.local.SelectSourceShare
import com.github.adriianh.data.local.SelectTopArtistsByPlays
import com.github.adriianh.data.local.SelectTopTracksByPlays
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

internal data class PeriodBounds(
    val startUtcMs: Long,
    val endUtcMs: Long,
    val filterYear: Long,
)

internal data class HeatmapAndHourlyResult(
    val heatmap: List<HeatmapCell>,
    val hourly: List<HourStat>,
    val peakHour: Int?,
    val peakShareFraction: Float,
)

internal data class TopEntitiesBundle(
    val topTracksByMinutes: List<TrackStat>,
    val topTracksByPlays: List<TrackStat>,
    val topArtistsByMinutes: List<ArtistStat>,
    val topArtistsByPlays: List<ArtistStat>,
    val topAlbumsByMinutes: List<AlbumStat>,
    val topAlbumsByPlays: List<AlbumStat>,
)

private const val MAX_TZ_OFFSET_PADDING_MS = 14L * 3_600_000L
private const val TOP_GENRE_LIMIT = 5
private const val HOURS_IN_DAY = 24
private const val DAYS_IN_WEEK = 7
private const val TWO_HOUR_BUCKETS = 12
private const val MONTHS_IN_YEAR = 12

internal fun resolvePeriodBounds(
    period: StatsPeriod,
    clock: Clock,
    timeZone: TimeZone,
): PeriodBounds {
    val now = clock.now()
    val exclusiveEndMs = now.toEpochMilliseconds() + 1L
    return when (period) {
        StatsPeriod.Last4Weeks ->
            PeriodBounds(
                startUtcMs = (now - 28.days).toEpochMilliseconds(),
                endUtcMs = exclusiveEndMs,
                filterYear = 0L,
            )

        StatsPeriod.Last6Months -> {
            val today = now.toLocalDateTime(timeZone).date
            val startDate = today.minus(DatePeriod(months = 6))
            PeriodBounds(
                startUtcMs = startDate.atStartOfDayIn(timeZone).toEpochMilliseconds(),
                endUtcMs = exclusiveEndMs,
                filterYear = 0L,
            )
        }

        is StatsPeriod.Year -> {
            val startJan1 = LocalDate(period.year, 1, 1).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
            val endJan1 = LocalDate(period.year + 1, 1, 1).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
            PeriodBounds(
                startUtcMs = startJan1 - MAX_TZ_OFFSET_PADDING_MS,
                endUtcMs = endJan1 + MAX_TZ_OFFSET_PADDING_MS,
                filterYear = period.year.toLong(),
            )
        }

        is StatsPeriod.Custom -> {
            val start = LocalDate.parse(period.startDateIso)
            val end = LocalDate.parse(period.endDateIso)
            val (from, to) = if (start <= end) start to end else end to start
            val exclusiveEndDate = to.plus(DatePeriod(days = 1))
            PeriodBounds(
                startUtcMs = from.atStartOfDayIn(timeZone).toEpochMilliseconds(),
                endUtcMs = exclusiveEndDate.atStartOfDayIn(timeZone).toEpochMilliseconds(),
                filterYear = 0L,
            )
        }

        StatsPeriod.AllTime ->
            PeriodBounds(
                startUtcMs = Long.MIN_VALUE,
                endUtcMs = Long.MAX_VALUE,
                filterYear = 0L,
            )
    }
}

internal fun computeLongestStreak(distinctLocalDays: List<String>): StreakStat {
    val dates =
        distinctLocalDays
            .mapNotNull { raw -> runCatching { LocalDate.parse(raw) }.getOrNull() }
            .distinct()
            .sorted()
    if (dates.isEmpty()) return StreakStat(days = 0, startDateIso = null, endDateIso = null)

    var bestLength = 1
    var bestStart = dates.first()
    var bestEnd = dates.first()
    var runLength = 1
    var runStart = dates.first()

    for (i in 1 until dates.size) {
        val prev = dates[i - 1]
        val curr = dates[i]
        if (prev.daysUntil(curr) == 1) {
            runLength++
        } else {
            runLength = 1
            runStart = curr
        }
        if (runLength > bestLength) {
            bestLength = runLength
            bestStart = runStart
            bestEnd = curr
        }
    }
    return StreakStat(
        days = bestLength,
        startDateIso = bestStart.toString(),
        endDateIso = bestEnd.toString(),
    )
}

internal fun buildHeatmapAndHourly(rows: List<SelectHourWeekdayMatrix>): HeatmapAndHourlyResult {
    val cellMs = Array(DAYS_IN_WEEK) { LongArray(TWO_HOUR_BUCKETS) }
    val cellPlays = Array(DAYS_IN_WEEK) { IntArray(TWO_HOUR_BUCKETS) }
    val hourMs = LongArray(HOURS_IN_DAY)
    val hourPlays = IntArray(HOURS_IN_DAY)

    var totalPlays = 0
    rows.forEach { row ->
        val day = row.weekday.toInt().coerceIn(0, DAYS_IN_WEEK - 1)
        val hour = row.hour_of_day.toInt().coerceIn(0, HOURS_IN_DAY - 1)
        val bucket = hour / 2
        val plays = row.play_count.toInt()
        cellMs[day][bucket] += row.total_ms
        cellPlays[day][bucket] += plays
        hourMs[hour] += row.total_ms
        hourPlays[hour] += plays
        totalPlays += plays
    }

    val heatmap =
        buildList(DAYS_IN_WEEK * TWO_HOUR_BUCKETS) {
            for (day in 0 until DAYS_IN_WEEK) {
                for (bucket in 0 until TWO_HOUR_BUCKETS) {
                    add(HeatmapCell(day, bucket, cellMs[day][bucket], cellPlays[day][bucket]))
                }
            }
        }
    val hourly = (0 until HOURS_IN_DAY).map { h -> HourStat(h, hourMs[h], hourPlays[h]) }
    val peak = hourly.filter { it.totalMs > 0L }.maxByOrNull { it.totalMs }
    val peakShare =
        if (peak != null && totalPlays > 0) {
            peak.playCount.toFloat() / totalPlays.toFloat()
        } else {
            0f
        }
    return HeatmapAndHourlyResult(
        heatmap = heatmap,
        hourly = hourly,
        peakHour = peak?.hour,
        peakShareFraction = peakShare,
    )
}

internal fun collapseGenres(rows: List<SelectGenreShare>): List<GenreStat> {
    val totalMs = rows.sumOf { it.total_ms }
    if (totalMs <= 0L) return emptyList()

    val top = rows.take(TOP_GENRE_LIMIT)
    val rest = rows.drop(TOP_GENRE_LIMIT)
    return buildList {
        top.forEach { row ->
            add(
                GenreStat(
                    genre = row.genre,
                    totalMs = row.total_ms,
                    playCount = row.play_count.toInt(),
                    shareFraction = row.total_ms.toFloat() / totalMs.toFloat(),
                    isOther = false,
                ),
            )
        }
        if (rest.isNotEmpty()) {
            val otherMs = rest.sumOf { it.total_ms }
            val otherPlays = rest.sumOf { it.play_count.toInt() }
            add(
                GenreStat(
                    genre = StatsRepositoryImpl.OTHER_GENRE_KEY,
                    totalMs = otherMs,
                    playCount = otherPlays,
                    shareFraction = otherMs.toFloat() / totalMs.toFloat(),
                    isOther = true,
                ),
            )
        }
    }
}

internal fun mapSources(rows: List<SelectSourceShare>): List<SourceStat> {
    val totalMs = rows.sumOf { it.total_ms }
    if (totalMs <= 0L) return emptyList()
    return rows.map { row ->
        SourceStat(
            source = PlaySource.fromStored(row.source),
            totalMs = row.total_ms,
            playCount = row.play_count.toInt(),
            shareFraction = row.total_ms.toFloat() / totalMs.toFloat(),
        )
    }
}

internal fun buildMonthlyTotals(
    year: Int,
    timeByMonth: List<TimeBucketStat>,
): List<Long> {
    val byMonth = timeByMonth.associateBy { it.bucketKey }
    return (1..MONTHS_IN_YEAR).map { month ->
        val key = "$year-${month.toString().padStart(2, '0')}"
        byMonth[key]?.totalMs ?: 0L
    }
}

internal fun PlayEventStatsQueries.loadTopEntities(
    bounds: PeriodBounds,
    limit: Long,
): TopEntitiesBundle {
    val (start, end, year) = bounds
    val (albumsByMin, albumsByPlays) = loadTopAlbums(bounds, limit)
    return TopEntitiesBundle(
        topTracksByMinutes =
            selectTopTracksByMinutes(start, end, year, limit).executeAsList().map { row ->
                TrackStat(
                    track =
                        Track(
                            id = row.track_id,
                            title = row.track_title,
                            artist = row.artist_name,
                            album = row.album_title,
                            durationMs = row.track_duration_ms,
                            genres = emptyList(),
                            artworkUrl = row.artwork_url,
                            sourceId = null,
                        ),
                    playCount = row.play_count.toInt(),
                    totalMs = row.total_ms,
                )
            },
        topTracksByPlays = selectTopTracksByPlays(start, end, year, limit).executeAsList().map { it.toTrackStat() },
        topArtistsByMinutes =
            selectTopArtistsByMinutes(start, end, year, limit).executeAsList().map { row ->
                ArtistStat(
                    artist = row.artist_name,
                    playCount = row.play_count.toInt(),
                    totalMs = row.total_ms,
                    artistId = row.artist_id,
                    artworkUrl = row.artwork_url,
                )
            },
        topArtistsByPlays = selectTopArtistsByPlays(start, end, year, limit).executeAsList().map { it.toArtistStat() },
        topAlbumsByMinutes = albumsByMin,
        topAlbumsByPlays = albumsByPlays,
    )
}

private fun PlayEventStatsQueries.loadTopAlbums(
    bounds: PeriodBounds,
    limit: Long,
): Pair<List<AlbumStat>, List<AlbumStat>> {
    val (start, end, year) = bounds
    val byMinutes =
        selectTopAlbumsByMinutes(start, end, year, limit).executeAsList().map { row ->
            AlbumStat(
                albumId = row.album_id,
                title = row.album_title,
                artist = row.artist_name,
                artworkUrl = row.artwork_url,
                playCount = row.play_count.toInt(),
                totalMs = row.total_ms,
            )
        }
    val byPlays =
        selectTopAlbumsByPlays(start, end, year, limit).executeAsList().map { row ->
            AlbumStat(
                albumId = row.album_id,
                title = row.album_title,
                artist = row.artist_name,
                artworkUrl = row.artwork_url,
                playCount = row.play_count.toInt(),
                totalMs = row.total_ms,
            )
        }
    return byMinutes to byPlays
}

internal fun SelectTopTracksByPlays.toTrackStat(): TrackStat =
    TrackStat(
        track =
            Track(
                id = track_id,
                title = track_title,
                artist = artist_name,
                album = album_title,
                durationMs = track_duration_ms,
                genres = emptyList(),
                artworkUrl = artwork_url,
                sourceId = null,
            ),
        playCount = play_count.toInt(),
        totalMs = total_ms,
    )

internal fun SelectTopArtistsByPlays.toArtistStat(): ArtistStat =
    ArtistStat(
        artist = artist_name,
        playCount = play_count.toInt(),
        totalMs = total_ms,
        artistId = artist_id,
        artworkUrl = artwork_url,
    )
