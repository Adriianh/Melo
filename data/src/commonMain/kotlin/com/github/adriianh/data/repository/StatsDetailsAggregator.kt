package com.github.adriianh.data.repository

import com.github.adriianh.core.domain.model.AlbumStatsDetail
import com.github.adriianh.core.domain.model.ArtistAlbumStat
import com.github.adriianh.core.domain.model.ArtistStatsDetail
import com.github.adriianh.core.domain.model.HourStat
import com.github.adriianh.core.domain.model.NeverListenedTrackStat
import com.github.adriianh.core.domain.model.PlaySource
import com.github.adriianh.core.domain.model.PlaylistStatsDetail
import com.github.adriianh.core.domain.model.RecordDayStat
import com.github.adriianh.core.domain.model.SongStatsDetail
import com.github.adriianh.core.domain.model.SourceStat
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.TimeBucketStat
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.TrackStat
import com.github.adriianh.data.local.PlayEventRankingsQueries
import com.github.adriianh.data.local.PlayEventStatsQueries

private const val HOURS_IN_DAY = 24
private const val ARTIST_DETAIL_TOP_LIMIT = 10L
private const val MAX_PEAK_WEEKDAYS = 2
private const val SECONDARY_WEEKDAY_RATIO = 0.75f

internal fun loadSongDetail(
    queries: PlayEventRankingsQueries,
    trackId: String,
    period: StatsPeriod,
    bounds: PeriodBounds,
): SongStatsDetail? {
    val (start, end, year) = bounds
    val summary = queries.selectSongSummary(trackId, start, end, year).executeAsOne()
    if (summary.total_attempts == 0L) return null

    val recordDay =
        queries.selectSongRecordDay(trackId, start, end, year).executeAsOneOrNull()?.let {
            RecordDayStat(it.local_day, it.play_count.toInt(), it.total_ms)
        }
    val timeByMonth =
        queries.selectSongByMonth(trackId, start, end, year).executeAsList().map {
            TimeBucketStat(it.bucket, it.total_ms, it.play_count.toInt())
        }
    val hourly =
        buildHourlyList(
            queries.selectSongByHour(trackId, start, end, year).executeAsList().map {
                HourStat(it.hour_of_day.toInt(), it.total_ms, it.play_count.toInt())
            },
        )
    val sources =
        mapRawSources(
            queries.selectSongSourceSplit(trackId, start, end, year).executeAsList().map {
                Triple(it.source, it.total_ms, it.play_count.toInt())
            },
        )

    return SongStatsDetail(
        trackId = trackId,
        title = summary.track_title.orEmpty(),
        artistId = summary.artist_id.orEmpty(),
        artistName = summary.artist_name.orEmpty(),
        albumId = summary.album_id.orEmpty(),
        albumTitle = summary.album_title.orEmpty(),
        artworkUrl = summary.artwork_url,
        period = period,
        playCount = (summary.play_count ?: 0L).toInt(),
        totalMs = summary.total_ms ?: 0L,
        firstPlayedUtc = summary.first_played_utc,
        lastPlayedUtc = summary.last_played_utc,
        recordDay = recordDay,
        completionRate = computeRatio(summary.completed_or_counted ?: 0L, summary.total_attempts),
        timeByMonth = timeByMonth,
        hourlyDistribution = hourly,
        peakHour = hourly.filter { it.totalMs > 0L }.maxByOrNull { it.totalMs }?.hour,
        sources = sources,
    )
}

internal fun loadAlbumDetail(
    queries: PlayEventRankingsQueries,
    albumId: String,
    period: StatsPeriod,
    totalAlbumTracks: Int?,
    bounds: PeriodBounds,
): AlbumStatsDetail? {
    val (start, end, year) = bounds
    val summary = queries.selectAlbumSummary(albumId, start, end, year).executeAsOne()
    if (summary.total_attempts == 0L) return null

    val recordDay =
        queries.selectAlbumRecordDay(albumId, start, end, year).executeAsOneOrNull()?.let {
            RecordDayStat(it.local_day, it.play_count.toInt(), it.total_ms)
        }
    val timeByMonth =
        queries.selectAlbumByMonth(albumId, start, end, year).executeAsList().map {
            TimeBucketStat(it.bucket, it.total_ms, it.play_count.toInt())
        }
    val hourly =
        buildHourlyList(
            queries.selectAlbumByHour(albumId, start, end, year).executeAsList().map {
                HourStat(it.hour_of_day.toInt(), it.total_ms, it.play_count.toInt())
            },
        )
    val sources =
        mapRawSources(
            queries.selectAlbumSourceSplit(albumId, start, end, year).executeAsList().map {
                Triple(it.source, it.total_ms, it.play_count.toInt())
            },
        )
    val topTracks =
        queries.selectAlbumTopTracks(albumId, start, end, year).executeAsList().map { row ->
            toTrackStat(
                row.track_id,
                row.track_title.orEmpty(),
                row.artist_name.orEmpty(),
                row.album_title.orEmpty(),
                row.track_duration_ms,
                row.artwork_url,
                row.play_count.toInt(),
                row.total_ms,
            )
        }

    return AlbumStatsDetail(
        albumId = albumId,
        title = summary.album_title.orEmpty(),
        artistName = summary.artist_name.orEmpty(),
        artworkUrl = summary.artwork_url,
        period = period,
        playCount = (summary.play_count ?: 0L).toInt(),
        totalMs = summary.total_ms ?: 0L,
        firstPlayedUtc = summary.first_played_utc,
        lastPlayedUtc = summary.last_played_utc,
        recordDay = recordDay,
        completionRate = computeRatio(summary.completed_or_counted ?: 0L, summary.total_attempts),
        listenedTrackCount = summary.distinct_tracks_played.toInt(),
        totalAlbumTracks = totalAlbumTracks,
        timeByMonth = timeByMonth,
        hourlyDistribution = hourly,
        peakHour = hourly.filter { it.totalMs > 0L }.maxByOrNull { it.totalMs }?.hour,
        sources = sources,
        topTracks = topTracks,
    )
}

internal fun loadArtistDetail(
    queries: PlayEventRankingsQueries,
    statsQueries: PlayEventStatsQueries,
    artistId: String,
    period: StatsPeriod,
    libraryTrackCount: Int,
    bounds: PeriodBounds,
): ArtistStatsDetail? {
    val (start, end, year) = bounds
    val summary = queries.selectArtistSummary(artistId, start, end, year).executeAsOne()
    val playCount = (summary.play_count ?: 0L).toInt()
    if (playCount == 0) return null

    val totalMs = summary.total_ms ?: 0L
    val periodTotalMs = statsQueries.selectSummaryMetrics(start, end, year).executeAsOne().total_ms ?: 0L
    val discovery = queries.selectArtistDiscovery(artistId).executeAsOneOrNull()
    val distinctDays = queries.selectArtistDistinctLocalDays(artistId, start, end, year).executeAsList()
    val recordDay =
        queries.selectArtistRecordDay(artistId, start, end, year).executeAsOneOrNull()?.let {
            RecordDayStat(it.local_day, it.play_count.toInt(), it.total_ms)
        }
    val timeByMonth =
        queries.selectArtistByMonth(artistId, start, end, year).executeAsList().map {
            TimeBucketStat(it.bucket, it.total_ms, it.play_count.toInt())
        }
    val hourly =
        buildHourlyList(
            queries.selectArtistByHour(artistId, start, end, year).executeAsList().map {
                HourStat(it.hour_of_day.toInt(), it.total_ms, it.play_count.toInt())
            },
        )
    val topTracks = queries.loadArtistTopTracks(artistId, bounds)
    val topAlbums = queries.loadArtistTopAlbums(artistId, bounds)

    return ArtistStatsDetail(
        artistId = artistId,
        artistName = summary.artist_name.orEmpty(),
        artworkUrl = summary.artwork_url,
        period = period,
        playCount = playCount,
        totalMs = totalMs,
        distinctTracksPlayed = summary.distinct_tracks_played.toInt(),
        libraryTrackCount = libraryTrackCount,
        longestStreak = computeLongestStreak(distinctDays),
        discoveryDateUtc = discovery?.started_at_utc,
        firstTrackTitle = discovery?.track_title,
        shareOfTotalTime = computeRatio(totalMs, periodTotalMs),
        recordDay = recordDay,
        timeByMonth = timeByMonth,
        hourlyDistribution = hourly,
        peakHour = hourly.filter { it.totalMs > 0L }.maxByOrNull { it.totalMs }?.hour,
        topTracks = topTracks,
        topAlbums = topAlbums,
    )
}

internal fun loadPlaylistDetail(
    queries: PlayEventRankingsQueries,
    statsQueries: PlayEventStatsQueries,
    playlistId: String,
    period: StatsPeriod,
    currentPlaylistTracks: List<Track>?,
    isLocalEditable: Boolean,
    bounds: PeriodBounds,
): PlaylistStatsDetail? {
    val (start, end, year) = bounds
    val summary = queries.selectPlaylistSummary(playlistId, start, end, year).executeAsOne()
    val playCount = (summary.play_count ?: 0L).toInt()
    val isDeleted = currentPlaylistTracks == null && (isLocalPlaylistId(playlistId) && summary.live_local_name == null)
    if (playCount == 0 && currentPlaylistTracks == null) return null

    val totalMs = summary.total_ms ?: 0L
    val periodTotalMs = statsQueries.selectSummaryMetrics(start, end, year).executeAsOne().total_ms ?: 0L
    val topTracks =
        queries.selectPlaylistTopTracks(playlistId, start, end, year).executeAsList().map { row ->
            toTrackStat(
                row.track_id,
                row.track_title.orEmpty(),
                row.artist_name.orEmpty(),
                row.album_title.orEmpty(),
                row.track_duration_ms,
                row.artwork_url,
                row.play_count.toInt(),
                row.total_ms,
            )
        }
    val weekdayRows = queries.selectPlaylistByWeekday(playlistId, start, end, year).executeAsList()
    val playlistTracks = currentPlaylistTracks.orEmpty()
    val neverListened = queries.loadNeverListenedTracks(playlistId, playlistTracks)
    val distinctPlayed = summary.distinct_tracks_played.toInt()

    return PlaylistStatsDetail(
        playlistId = playlistId,
        playlistName = summary.live_local_name ?: summary.stored_name,
        artworkUrl = summary.artwork_url ?: playlistTracks.firstOrNull()?.artworkUrl,
        isDeleted = isDeleted,
        isLocalEditable = isLocalEditable && !isDeleted,
        period = period,
        playCount = playCount,
        totalMs = totalMs,
        shareOfTotalTime = computeRatio(totalMs, periodTotalMs),
        lastPlayedUtc = summary.last_played_utc,
        distinctTracksPlayed = distinctPlayed,
        totalPlaylistTracks = playlistTracks.size,
        coverageFraction = computeRatio(distinctPlayed.toLong(), playlistTracks.size.toLong()),
        peakWeekdays = extractPeakWeekdays(weekdayRows.map { it.weekday.toInt() to it.play_count.toInt() }),
        topTracks = topTracks,
        neverListenedTracks = neverListened,
    )
}

private fun PlayEventRankingsQueries.loadArtistTopTracks(
    artistId: String,
    bounds: PeriodBounds,
): List<TrackStat> =
    selectArtistTopTracks(artistId, bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear, ARTIST_DETAIL_TOP_LIMIT)
        .executeAsList()
        .map { row ->
            toTrackStat(
                row.track_id,
                row.track_title.orEmpty(),
                row.artist_name.orEmpty(),
                row.album_title.orEmpty(),
                row.track_duration_ms,
                row.artwork_url,
                row.play_count.toInt(),
                row.total_ms,
            )
        }

private fun PlayEventRankingsQueries.loadArtistTopAlbums(
    artistId: String,
    bounds: PeriodBounds,
): List<ArtistAlbumStat> =
    selectArtistTopAlbums(artistId, bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear, ARTIST_DETAIL_TOP_LIMIT)
        .executeAsList()
        .map { row ->
            ArtistAlbumStat(
                albumId = row.album_id,
                title = row.album_title.orEmpty(),
                artist = row.artist_name.orEmpty(),
                artworkUrl = row.artwork_url,
                playCount = row.play_count.toInt(),
                totalMs = row.total_ms,
                distinctTracksPlayed = row.distinct_tracks_played.toInt(),
            )
        }

private fun PlayEventRankingsQueries.loadNeverListenedTracks(
    playlistId: String,
    playlistTracks: List<Track>,
): List<NeverListenedTrackStat> {
    if (playlistTracks.isEmpty()) return emptyList()
    val allTimePlayedIds = selectAllTimePlayedTrackIds().executeAsList().toHashSet()
    val skipCounts =
        selectAllTimeTrackSkipCounts().executeAsList().associate { row ->
            row.track_id to (row.skip_count.toInt() to row.total_attempts.toInt())
        }
    val addedAtByTrackId =
        playlistId
            .removePrefix("local:")
            .toLongOrNull()
            ?.let { localId ->
                selectLocalPlaylistTrackAddedAt(localId)
                    .executeAsList()
                    .associate { it.track_id to it.added_at }
            }.orEmpty()

    return playlistTracks
        .filterNot { it.id in allTimePlayedIds }
        .map { track ->
            val (skips, attempts) = skipCounts[track.id] ?: (0 to 0)
            NeverListenedTrackStat(
                track = track,
                addedAtUtc = addedAtByTrackId[track.id],
                skipCount = skips,
                totalAttempts = attempts,
            )
        }
}

private fun buildHourlyList(sparse: List<HourStat>): List<HourStat> {
    val byHour = sparse.associateBy { it.hour }
    return (0 until HOURS_IN_DAY).map { h -> byHour[h] ?: HourStat(h, 0L, 0) }
}

private fun mapRawSources(rows: List<Triple<String, Long, Int>>): List<SourceStat> {
    val totalMs = rows.sumOf { it.second }
    if (totalMs <= 0L) return emptyList()
    return rows.map { (rawSource, ms, plays) ->
        SourceStat(
            source = PlaySource.fromStored(rawSource),
            totalMs = ms,
            playCount = plays,
            shareFraction = ms.toFloat() / totalMs.toFloat(),
        )
    }
}

private fun extractPeakWeekdays(orderedWeekdayPlays: List<Pair<Int, Int>>): List<Int> {
    val first = orderedWeekdayPlays.firstOrNull()
    return if (first == null || first.second <= 0) {
        emptyList()
    } else {
        val threshold = (first.second * SECONDARY_WEEKDAY_RATIO).toInt().coerceAtLeast(1)
        orderedWeekdayPlays
            .filter { it.second >= threshold }
            .take(MAX_PEAK_WEEKDAYS)
            .map { it.first }
    }
}

@Suppress("LongParameterList")
private fun toTrackStat(
    trackId: String,
    title: String,
    artist: String,
    album: String,
    durationMs: Long,
    artworkUrl: String?,
    playCount: Int,
    totalMs: Long,
): TrackStat =
    TrackStat(
        track =
            Track(
                id = trackId,
                title = title,
                artist = artist,
                album = album,
                durationMs = durationMs,
                genres = emptyList(),
                artworkUrl = artworkUrl,
                sourceId = null,
            ),
        playCount = playCount,
        totalMs = totalMs,
    )
