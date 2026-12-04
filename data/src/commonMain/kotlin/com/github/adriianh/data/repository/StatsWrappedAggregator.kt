package com.github.adriianh.data.repository

import com.github.adriianh.core.domain.model.HeatmapCell
import com.github.adriianh.core.domain.model.ListeningArchetype
import com.github.adriianh.core.domain.model.RankDelta
import com.github.adriianh.core.domain.model.RecordDayStat
import com.github.adriianh.core.domain.model.StatsSnapshot
import com.github.adriianh.core.domain.model.WeekdayGenreHighlight
import com.github.adriianh.core.domain.model.WrappedAlbumStat
import com.github.adriianh.core.domain.model.WrappedLongestTrack
import com.github.adriianh.core.domain.model.WrappedLoopRecord
import com.github.adriianh.core.domain.model.WrappedPlaylistStat
import com.github.adriianh.core.domain.model.WrappedSummary
import com.github.adriianh.core.domain.model.WrappedTopArtistHighlight
import com.github.adriianh.core.domain.model.WrappedYearTrackMoment
import com.github.adriianh.data.local.PlayEventRankingsQueries
import com.github.adriianh.data.local.PlayEventStatsQueries

private const val WRAPPED_TOP_LIMIT = 5
private const val WRAPPED_PLAYLIST_LIMIT = 3
private const val WRAPPED_ALBUM_LIMIT = 3
private const val LOCAL_PLAYLIST_PREFIX = "local:"
private const val EVENING_BUCKET_START = 10
private const val LATE_NIGHT_BUCKET_END = 1
private const val MORNING_BUCKET_START = 3
private const val MORNING_BUCKET_END = 5
private const val WEEKEND_START_DAY = 4

@Suppress("LongMethod")
internal fun assembleWrappedSummary(
    year: Int,
    snapshot: StatsSnapshot,
    bounds: PeriodBounds,
    previousYearBounds: PeriodBounds,
    statsQueries: PlayEventStatsQueries,
    rankingQueries: PlayEventRankingsQueries,
): WrappedSummary {
    val topTracks = snapshot.topTracksByPlays.take(WRAPPED_TOP_LIMIT)
    val topArtists = snapshot.topArtistsByMinutes.take(WRAPPED_TOP_LIMIT)
    val peakMonth = snapshot.timeByMonth.maxByOrNull { it.totalMs }
    val heroArtworkUrl =
        topTracks.firstOrNull()?.track?.artworkUrl
            ?: topArtists.firstOrNull()?.artworkUrl

    val secondaryWeekdayGenre = loadSecondaryWeekdayGenre(snapshot, bounds, statsQueries)
    val topTrackCompletionRate = loadTopTrackCompletionRate(topTracks.firstOrNull()?.track?.id, bounds, rankingQueries)
    val topPlaylists = loadWrappedTopPlaylists(snapshot.totalMs, bounds, statsQueries, rankingQueries)
    val topArtistHighlight =
        loadWrappedTopArtistHighlight(
            snapshot = snapshot,
            bounds = bounds,
            previousYearBounds = previousYearBounds,
            rankingQueries = rankingQueries,
        )
    val topAlbums = loadWrappedTopAlbums(bounds, rankingQueries)
    val bookends = loadWrappedBookends(bounds, statsQueries)
    val archetype =
        classifyListeningArchetype(
            heatmap = snapshot.heatmap,
            peakHour = snapshot.peakHour ?: 0,
            skipRate = snapshot.skipRate,
        )

    return WrappedSummary(
        year = year,
        totalMs = snapshot.totalMs,
        playCount = snapshot.playCount,
        distinctTracks = snapshot.distinctTracks,
        distinctArtists = snapshot.distinctArtists,
        peakMonthKey = peakMonth?.bucketKey,
        peakMonthMs = peakMonth?.totalMs ?: 0L,
        monthlyTotalsMs = buildMonthlyTotals(year, snapshot.timeByMonth),
        topTracks = topTracks,
        topArtists = topArtists,
        hourlyDistribution = snapshot.hourlyDistribution,
        peakHour = snapshot.peakHour ?: 0,
        peakHourShareFraction = snapshot.peakHourShareFraction,
        genres = snapshot.genres,
        secondaryWeekdayGenre = secondaryWeekdayGenre,
        heroArtworkUrl = heroArtworkUrl,
        topTrackCompletionRate = topTrackCompletionRate,
        topPlaylists = topPlaylists,
        topArtistHighlight = topArtistHighlight,
        heatmap = snapshot.heatmap,
        sources = snapshot.sources,
        offlineMs = snapshot.offlineMs,
        skipRate = snapshot.skipRate,
        archetype = archetype,
        topAlbums = topAlbums,
        newVsRepeatArtists = snapshot.newVsRepeatArtists,
        firstTrackOfYear = bookends.firstTrack,
        lastTrackOfYear = bookends.lastTrack,
        mostMusicalDay = bookends.mostMusicalDay,
        mostMusicalDayTopTrack = bookends.mostMusicalDayTopTrack,
        maxSingleDayLoop = bookends.maxSingleDayLoop,
        avgTrackDurationMs = bookends.avgTrackDurationMs,
        typicalSkipAtMs = bookends.typicalSkipAtMs,
        longestCompletedTrack = bookends.longestCompletedTrack,
    )
}

private data class WrappedBookendsBundle(
    val firstTrack: WrappedYearTrackMoment?,
    val lastTrack: WrappedYearTrackMoment?,
    val mostMusicalDay: RecordDayStat?,
    val mostMusicalDayTopTrack: String?,
    val maxSingleDayLoop: WrappedLoopRecord?,
    val avgTrackDurationMs: Long,
    val typicalSkipAtMs: Long?,
    val longestCompletedTrack: WrappedLongestTrack?,
)

private fun loadSecondaryWeekdayGenre(
    snapshot: StatsSnapshot,
    bounds: PeriodBounds,
    statsQueries: PlayEventStatsQueries,
): WeekdayGenreHighlight? {
    val topGenre = snapshot.genres.firstOrNull { !it.isOther }?.genre
    val row =
        statsQueries
            .selectGenreByWeekday(bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear)
            .executeAsList()
            .firstOrNull { candidate ->
                candidate.genre.isNotBlank() && !candidate.genre.equals(topGenre, ignoreCase = true)
            } ?: return null

    val weekdayTotals =
        statsQueries
            .selectWeekdayTotals(bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear)
            .executeAsList()
            .associate { it.weekday.toInt() to it.total_ms }
    val dayTotal = weekdayTotals[row.weekday.toInt()] ?: 0L
    val share = if (dayTotal > 0L) (row.total_ms.toFloat() / dayTotal.toFloat()).coerceIn(0f, 1f) else 0f

    return WeekdayGenreHighlight(
        weekday = row.weekday.toInt(),
        genre = row.genre,
        shareFraction = share,
    )
}

private fun loadTopTrackCompletionRate(
    trackId: String?,
    bounds: PeriodBounds,
    rankingQueries: PlayEventRankingsQueries,
): Float? {
    val row =
        trackId
            ?.takeIf { it.isNotBlank() }
            ?.let { id ->
                rankingQueries
                    .selectSongSummary(id, bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear)
                    .executeAsOneOrNull()
            }
    return if (row != null && row.total_attempts > 0L) {
        val completed = row.completed_or_counted ?: 0L
        (completed.toFloat() / row.total_attempts.toFloat()).coerceIn(0f, 1f)
    } else {
        null
    }
}

private fun loadWrappedTopPlaylists(
    totalYearMs: Long,
    bounds: PeriodBounds,
    statsQueries: PlayEventStatsQueries,
    rankingQueries: PlayEventRankingsQueries,
): List<WrappedPlaylistStat> {
    val rows =
        rankingQueries
            .selectPlaylistRankingByMinutes(bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear)
            .executeAsList()
            .take(WRAPPED_PLAYLIST_LIMIT)

    return rows.mapNotNull { row ->
        val playlistId = row.entity_id
        val displayName =
            row.live_local_name?.takeIf { it.isNotBlank() }
                ?: row.stored_name?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
        val localId = playlistId.removePrefix(LOCAL_PLAYLIST_PREFIX).toLongOrNull()
        val totalPlaylistTracks =
            if (playlistId.startsWith(LOCAL_PLAYLIST_PREFIX) && localId != null) {
                statsQueries
                    .selectLocalPlaylistTrackCount(localId)
                    .executeAsOne()
                    .toInt()
                    .takeIf { it > 0 }
            } else {
                null
            }
        val peakWeekdays =
            rankingQueries
                .selectPlaylistByWeekday(playlistId, bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear)
                .executeAsList()
                .take(2)
                .map { ((it.weekday.toInt() + 6) % 7) } // Convert SQLite %w (0=Sun) -> 0=Mon..6=Sun

        val share = if (totalYearMs > 0L) (row.total_ms.toFloat() / totalYearMs.toFloat()).coerceIn(0f, 1f) else 0f
        WrappedPlaylistStat(
            playlistId = playlistId,
            name = displayName,
            artworkUrl = row.artwork_url,
            playCount = row.play_count.toInt(),
            totalMs = row.total_ms,
            shareFraction = share,
            distinctTracksPlayed = row.distinct_tracks.toInt(),
            totalPlaylistTracks = totalPlaylistTracks,
            peakWeekdays = peakWeekdays,
        )
    }
}

private fun loadWrappedTopArtistHighlight(
    snapshot: StatsSnapshot,
    bounds: PeriodBounds,
    previousYearBounds: PeriodBounds,
    rankingQueries: PlayEventRankingsQueries,
): WrappedTopArtistHighlight? {
    val topArtist = snapshot.topArtistsByMinutes.firstOrNull() ?: return null
    val currentOrder =
        rankingQueries
            .selectArtistRankingByMinutes(bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear)
            .executeAsList()
            .map { it.entity_id }
    val previousOrder =
        rankingQueries
            .selectArtistRankingByMinutes(
                previousYearBounds.startUtcMs,
                previousYearBounds.endUtcMs,
                previousYearBounds.filterYear,
            ).executeAsList()
            .map { it.entity_id }
            .takeIf { it.isNotEmpty() }
    val rankDelta = computeRankDeltas(currentOrder, previousOrder)[topArtist.artistId] ?: RankDelta.None

    val artistDays =
        rankingQueries
            .selectArtistDistinctLocalDays(topArtist.artistId, bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear)
            .executeAsList()
    val streak = computeLongestStreak(artistDays)
    val discovery = rankingQueries.selectArtistDiscovery(topArtist.artistId).executeAsOneOrNull()
    val recordDay =
        rankingQueries
            .selectArtistRecordDay(topArtist.artistId, bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear)
            .executeAsOneOrNull()
            ?.let {
                RecordDayStat(
                    localDateIso = it.local_day,
                    playCount = it.play_count.toInt(),
                    totalMs = it.total_ms,
                )
            }
    val artistTopTrack =
        rankingQueries
            .selectArtistTopTracks(topArtist.artistId, bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear, 1L)
            .executeAsOneOrNull()

    val share =
        if (snapshot.totalMs > 0L) (topArtist.totalMs.toFloat() / snapshot.totalMs.toFloat()).coerceIn(0f, 1f) else 0f

    return WrappedTopArtistHighlight(
        artistId = topArtist.artistId,
        artistName = topArtist.artist,
        artworkUrl = topArtist.artworkUrl,
        totalMs = topArtist.totalMs,
        playCount = topArtist.playCount,
        shareFraction = share,
        rankDelta = rankDelta,
        longestStreak = streak,
        firstPlayedUtc = discovery?.started_at_utc,
        firstTrackTitle = discovery?.track_title,
        recordDay = recordDay,
        topTrackTitle = artistTopTrack?.track_title,
        topTrackPlayCount = artistTopTrack?.play_count?.toInt() ?: 0,
    )
}

private fun loadWrappedTopAlbums(
    bounds: PeriodBounds,
    rankingQueries: PlayEventRankingsQueries,
): List<WrappedAlbumStat> {
    val rows =
        rankingQueries
            .selectAlbumRankingByMinutes(bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear)
            .executeAsList()
            .take(WRAPPED_ALBUM_LIMIT)

    return rows.map { row ->
        val summary =
            rankingQueries
                .selectAlbumSummary(row.entity_id, bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear)
                .executeAsOneOrNull()
        val attempts = summary?.total_attempts ?: 0L
        val completed = summary?.completed_or_counted ?: 0L
        val completionRate =
            if (attempts > 0L) (completed.toFloat() / attempts.toFloat()).coerceIn(0f, 1f) else 1f
        val distinctTracks = summary?.distinct_tracks_played?.toInt() ?: 0
        WrappedAlbumStat(
            albumId = row.entity_id,
            title = row.title ?: "",
            artist = row.subtitle ?: "",
            artworkUrl = row.artwork_url,
            playCount = row.play_count.toInt(),
            totalMs = row.total_ms,
            distinctTracksPlayed = distinctTracks,
            totalAlbumTracks = null,
            completionRate = completionRate,
        )
    }
}

@Suppress("LongMethod")
private fun loadWrappedBookends(
    bounds: PeriodBounds,
    statsQueries: PlayEventStatsQueries,
): WrappedBookendsBundle {
    val first =
        statsQueries
            .selectFirstTrackOfYear(bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear)
            .executeAsOneOrNull()
            ?.let {
                WrappedYearTrackMoment(
                    trackId = it.track_id,
                    title = it.track_title,
                    artist = it.artist_name,
                    artworkUrl = it.artwork_url,
                    localDateIso = it.local_day,
                )
            }
    val last =
        statsQueries
            .selectLastTrackOfYear(bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear)
            .executeAsOneOrNull()
            ?.let {
                WrappedYearTrackMoment(
                    trackId = it.track_id,
                    title = it.track_title,
                    artist = it.artist_name,
                    artworkUrl = it.artwork_url,
                    localDateIso = it.local_day,
                )
            }
    val mostMusicalDay =
        statsQueries
            .selectMostMusicalDay(bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear)
            .executeAsOneOrNull()
            ?.let {
                RecordDayStat(
                    localDateIso = it.local_day,
                    playCount = it.play_count.toInt(),
                    totalMs = it.total_ms,
                )
            }
    val mostMusicalDayTopTrack =
        mostMusicalDay?.localDateIso?.let { dayIso ->
            statsQueries
                .selectTopTrackOnLocalDay(bounds.startUtcMs, bounds.endUtcMs, dayIso)
                .executeAsOneOrNull()
                ?.track_title
        }
    val maxLoop =
        statsQueries
            .selectMaxSingleDayLoop(bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear)
            .executeAsOneOrNull()
            ?.let {
                WrappedLoopRecord(
                    trackId = it.track_id,
                    title = it.track_title ?: "",
                    artist = it.artist_name ?: "",
                    localDateIso = it.local_day,
                    playCount = it.play_count.toInt(),
                )
            }
    val averages =
        statsQueries
            .selectTrackDurationAndSkipAverages(bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear)
            .executeAsOneOrNull()
    val longestTrack =
        statsQueries
            .selectLongestCompletedTrack(bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear)
            .executeAsOneOrNull()
            ?.let {
                WrappedLongestTrack(
                    title = it.track_title,
                    artist = it.artist_name,
                    durationMs = it.track_duration_ms,
                )
            }

    return WrappedBookendsBundle(
        firstTrack = first,
        lastTrack = last,
        mostMusicalDay = mostMusicalDay,
        mostMusicalDayTopTrack = mostMusicalDayTopTrack,
        maxSingleDayLoop = maxLoop,
        avgTrackDurationMs = averages?.avg_track_duration_ms?.toLong() ?: 0L,
        typicalSkipAtMs = averages?.avg_skipped_at_ms?.toLong()?.takeIf { it > 0L },
        longestCompletedTrack = longestTrack,
    )
}

@Suppress("CyclomaticComplexMethod")
internal fun classifyListeningArchetype(
    heatmap: List<HeatmapCell>,
    peakHour: Int,
    skipRate: Float,
): ListeningArchetype {
    val totalMs = heatmap.sumOf { it.totalMs }
    if (totalMs <= 0L) {
        return when {
            peakHour >= 21 || peakHour <= 3 -> ListeningArchetype.NIGHT_OWL
            peakHour in 5..10 -> ListeningArchetype.EARLY_BIRD
            else -> ListeningArchetype.DEEP_LISTENER
        }
    }

    val nightMs =
        heatmap
            .filter { it.twoHourBucket >= EVENING_BUCKET_START || it.twoHourBucket <= LATE_NIGHT_BUCKET_END }
            .sumOf { it.totalMs }
    val weekendMs = heatmap.filter { it.weekday >= WEEKEND_START_DAY }.sumOf { it.totalMs }
    val morningMs =
        heatmap
            .filter { it.twoHourBucket in MORNING_BUCKET_START..MORNING_BUCKET_END }
            .sumOf { it.totalMs }

    val nightShare = nightMs.toFloat() / totalMs.toFloat()
    val weekendShare = weekendMs.toFloat() / totalMs.toFloat()
    val morningShare = morningMs.toFloat() / totalMs.toFloat()

    return when {
        nightShare >= 0.32f && weekendShare >= 0.36f -> ListeningArchetype.WEEKEND_NIGHT_OWL
        nightShare >= 0.35f || peakHour >= 21 || peakHour <= 3 -> ListeningArchetype.NIGHT_OWL
        morningShare >= 0.36f || peakHour in 5..10 -> ListeningArchetype.EARLY_BIRD
        weekendShare < 0.25f -> ListeningArchetype.WEEKDAY_COMMUTER
        skipRate <= 0.12f -> ListeningArchetype.DEEP_LISTENER
        else -> ListeningArchetype.ALL_DAY_EXPLORER
    }
}
