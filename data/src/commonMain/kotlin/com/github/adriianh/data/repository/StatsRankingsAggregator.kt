package com.github.adriianh.data.repository

import com.github.adriianh.core.domain.model.RankDelta
import com.github.adriianh.core.domain.model.RankingEntry
import com.github.adriianh.core.domain.model.RankingPageData
import com.github.adriianh.core.domain.model.RankingSort
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.data.local.PlayEventRankingsQueries
import com.github.adriianh.data.local.PlayEventStatsQueries
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

private data class RawRankingRow(
    val entityId: String,
    val title: String,
    val subtitle: String,
    val artworkUrl: String?,
    val playCount: Int,
    val totalMs: Long,
    val isDeleted: Boolean = false,
)

internal fun resolvePreviousPeriodBounds(
    period: StatsPeriod,
    clock: Clock,
    timeZone: TimeZone,
): PeriodBounds? {
    val now = clock.now()
    return when (period) {
        StatsPeriod.Last4Weeks ->
            PeriodBounds(
                startUtcMs = (now - 56.days).toEpochMilliseconds(),
                endUtcMs = (now - 28.days).toEpochMilliseconds(),
                filterYear = 0L,
            )

        StatsPeriod.Last6Months -> {
            val today = now.toLocalDateTime(timeZone).date
            val currentStart = today.minus(DatePeriod(months = 6))
            val prevStart = currentStart.minus(DatePeriod(months = 6))
            PeriodBounds(
                startUtcMs = prevStart.atStartOfDayIn(timeZone).toEpochMilliseconds(),
                endUtcMs = currentStart.atStartOfDayIn(timeZone).toEpochMilliseconds(),
                filterYear = 0L,
            )
        }

        is StatsPeriod.Year -> resolvePeriodBounds(StatsPeriod.Year(period.year - 1), clock, timeZone)

        is StatsPeriod.Custom -> {
            val start = LocalDate.parse(period.startDateIso)
            val end = LocalDate.parse(period.endDateIso)
            val (from, to) = if (start <= end) start to end else end to start
            val spanDays = from.daysUntil(to) + 1
            val prevFrom = from.minus(DatePeriod(days = spanDays))
            PeriodBounds(
                startUtcMs = prevFrom.atStartOfDayIn(timeZone).toEpochMilliseconds(),
                endUtcMs = from.atStartOfDayIn(timeZone).toEpochMilliseconds(),
                filterYear = 0L,
            )
        }

        StatsPeriod.AllTime -> null
    }
}

internal fun computeRankDeltas(
    currentEntityIds: List<String>,
    previousEntityIds: List<String>?,
): Map<String, RankDelta> {
    if (previousEntityIds == null) {
        return currentEntityIds.associateWith { RankDelta.None }
    }
    val prevRanks = previousEntityIds.withIndex().associate { (index, id) -> id to (index + 1) }
    return currentEntityIds.withIndex().associate { (index, id) ->
        val currRank = index + 1
        val prevRank = prevRanks[id]
        val delta =
            when {
                prevRank == null -> RankDelta.New
                prevRank > currRank -> RankDelta.Up(prevRank - currRank)
                prevRank < currRank -> RankDelta.Down(currRank - prevRank)
                else -> RankDelta.Same
            }
        id to delta
    }
}

internal fun loadRankingPage(
    rankingQueries: PlayEventRankingsQueries,
    statsQueries: PlayEventStatsQueries,
    tab: RankingTab,
    period: StatsPeriod,
    sort: RankingSort,
    bounds: PeriodBounds,
    previousBounds: PeriodBounds?,
): RankingPageData {
    val summary =
        statsQueries
            .selectSummaryMetrics(bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear)
            .executeAsOne()
    val periodTotalMs = summary.total_ms ?: 0L
    val periodTotalPlays = (summary.play_count ?: 0L).toInt()

    val currentRows = rankingQueries.fetchRankingRows(tab, sort, bounds)
    val previousIds =
        previousBounds?.let { prev ->
            rankingQueries.fetchRankingRows(tab, sort, prev).map { it.entityId }
        }
    val deltas = computeRankDeltas(currentRows.map { it.entityId }, previousIds)

    val entries =
        currentRows.mapIndexed { index, row ->
            val share =
                if (periodTotalMs > 0L) {
                    (row.totalMs.toFloat() / periodTotalMs.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
            RankingEntry(
                rank = index + 1,
                entityId = row.entityId,
                title = row.title,
                subtitle = row.subtitle,
                artworkUrl = row.artworkUrl,
                playCount = row.playCount,
                totalMs = row.totalMs,
                shareFraction = share,
                delta = deltas[row.entityId] ?: RankDelta.None,
                isDeleted = row.isDeleted,
            )
        }

    return RankingPageData(
        tab = tab,
        period = period,
        sort = sort,
        periodTotalMs = periodTotalMs,
        periodTotalPlays = periodTotalPlays,
        entries = entries,
    )
}

private fun PlayEventRankingsQueries.fetchRankingRows(
    tab: RankingTab,
    sort: RankingSort,
    bounds: PeriodBounds,
): List<RawRankingRow> =
    when (tab) {
        RankingTab.SONGS -> fetchSongRanking(sort, bounds)
        RankingTab.ALBUMS -> fetchAlbumRanking(sort, bounds)
        RankingTab.ARTISTS -> fetchArtistRanking(sort, bounds)
        RankingTab.PLAYLISTS -> fetchPlaylistRanking(sort, bounds)
    }

private fun PlayEventRankingsQueries.fetchSongRanking(
    sort: RankingSort,
    bounds: PeriodBounds,
): List<RawRankingRow> {
    val (start, end, year) = bounds
    return when (sort) {
        RankingSort.MINUTES ->
            selectSongRankingByMinutes(start, end, year).executeAsList().map {
                RawRankingRow(
                    entityId = it.entity_id,
                    title = it.title,
                    subtitle = it.subtitle,
                    artworkUrl = it.artwork_url,
                    playCount = it.play_count.toInt(),
                    totalMs = it.total_ms,
                )
            }

        RankingSort.PLAYS ->
            selectSongRankingByPlays(start, end, year).executeAsList().map {
                RawRankingRow(
                    entityId = it.entity_id,
                    title = it.title,
                    subtitle = it.subtitle,
                    artworkUrl = it.artwork_url,
                    playCount = it.play_count.toInt(),
                    totalMs = it.total_ms,
                )
            }
    }
}

private fun PlayEventRankingsQueries.fetchAlbumRanking(
    sort: RankingSort,
    bounds: PeriodBounds,
): List<RawRankingRow> {
    val (start, end, year) = bounds
    return when (sort) {
        RankingSort.MINUTES ->
            selectAlbumRankingByMinutes(start, end, year).executeAsList().map {
                RawRankingRow(
                    entityId = it.entity_id,
                    title = it.title,
                    subtitle = it.subtitle,
                    artworkUrl = it.artwork_url,
                    playCount = it.play_count.toInt(),
                    totalMs = it.total_ms,
                )
            }

        RankingSort.PLAYS ->
            selectAlbumRankingByPlays(start, end, year).executeAsList().map {
                RawRankingRow(
                    entityId = it.entity_id,
                    title = it.title,
                    subtitle = it.subtitle,
                    artworkUrl = it.artwork_url,
                    playCount = it.play_count.toInt(),
                    totalMs = it.total_ms,
                )
            }
    }
}

private fun PlayEventRankingsQueries.fetchArtistRanking(
    sort: RankingSort,
    bounds: PeriodBounds,
): List<RawRankingRow> {
    val (start, end, year) = bounds
    return when (sort) {
        RankingSort.MINUTES ->
            selectArtistRankingByMinutes(start, end, year).executeAsList().map {
                RawRankingRow(
                    entityId = it.entity_id,
                    title = it.title,
                    subtitle = "",
                    artworkUrl = it.artwork_url,
                    playCount = it.play_count.toInt(),
                    totalMs = it.total_ms,
                )
            }

        RankingSort.PLAYS ->
            selectArtistRankingByPlays(start, end, year).executeAsList().map {
                RawRankingRow(
                    entityId = it.entity_id,
                    title = it.title,
                    subtitle = "",
                    artworkUrl = it.artwork_url,
                    playCount = it.play_count.toInt(),
                    totalMs = it.total_ms,
                )
            }
    }
}

private fun PlayEventRankingsQueries.fetchPlaylistRanking(
    sort: RankingSort,
    bounds: PeriodBounds,
): List<RawRankingRow> {
    val (start, end, year) = bounds
    return when (sort) {
        RankingSort.MINUTES ->
            selectPlaylistRankingByMinutes(start, end, year).executeAsList().map { row ->
                toPlaylistRow(
                    rawEntityId = row.entity_id,
                    liveLocalName = row.live_local_name,
                    storedName = row.stored_name,
                    artworkUrl = row.artwork_url,
                    playCount = row.play_count,
                    totalMs = row.total_ms,
                )
            }

        RankingSort.PLAYS ->
            selectPlaylistRankingByPlays(start, end, year).executeAsList().map { row ->
                toPlaylistRow(
                    rawEntityId = row.entity_id,
                    liveLocalName = row.live_local_name,
                    storedName = row.stored_name,
                    artworkUrl = row.artwork_url,
                    playCount = row.play_count,
                    totalMs = row.total_ms,
                )
            }
    }
}

private fun toPlaylistRow(
    rawEntityId: String?,
    liveLocalName: String?,
    storedName: String?,
    artworkUrl: String?,
    playCount: Long,
    totalMs: Long,
): RawRankingRow {
    val id = rawEntityId.orEmpty()
    val isDeleted = isLocalPlaylistId(id) && liveLocalName == null
    return RawRankingRow(
        entityId = id,
        title = liveLocalName ?: storedName.orEmpty(),
        subtitle = "",
        artworkUrl = artworkUrl,
        playCount = playCount.toInt(),
        totalMs = totalMs,
        isDeleted = isDeleted,
    )
}

internal fun isLocalPlaylistId(id: String): Boolean = id.startsWith("local:") || id.toLongOrNull() != null

internal fun computeRatio(
    numerator: Long,
    denominator: Long,
): Float = if (denominator > 0L) (numerator.toFloat() / denominator.toFloat()).coerceIn(0f, 1f) else 0f
