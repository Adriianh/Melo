package com.github.adriianh.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToOne
import com.github.adriianh.core.domain.model.AlbumStatsDetail
import com.github.adriianh.core.domain.model.ArtistStat
import com.github.adriianh.core.domain.model.ArtistStatsDetail
import com.github.adriianh.core.domain.model.ListeningStats
import com.github.adriianh.core.domain.model.NewVsRepeatArtistsStat
import com.github.adriianh.core.domain.model.PlaylistStatsDetail
import com.github.adriianh.core.domain.model.RankingPageData
import com.github.adriianh.core.domain.model.RankingSort
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.SongStatsDetail
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.StatsSnapshot
import com.github.adriianh.core.domain.model.TimeBucketStat
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.TrackStat
import com.github.adriianh.core.domain.model.WeekdayGenreHighlight
import com.github.adriianh.core.domain.model.WrappedSummary
import com.github.adriianh.core.domain.repository.StatsRepository
import com.github.adriianh.core.util.MeloDispatchers
import com.github.adriianh.data.local.MeloDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlin.time.Clock

@Suppress("TooManyFunctions")
class StatsRepositoryImpl(
    database: MeloDatabase,
    private val clock: Clock = Clock.System,
    private val timeZoneProvider: () -> TimeZone = { TimeZone.currentSystemDefault() },
    private val artistAvatarResolver: (suspend (String) -> String?)? = null,
) : StatsRepository {
    private val queries = database.playEventStatsQueries
    private val rankingQueries = database.playEventRankingsQueries
    private val wrappedCacheMutex = Mutex()
    private val wrappedCache = mutableMapOf<Int, WrappedSummary?>()

    override suspend fun getTopTracks(
        period: StatsPeriod,
        limit: Int,
    ): List<TrackStat> =
        withContext(MeloDispatchers.IO) {
            val bounds = resolvePeriodBounds(period, clock, timeZoneProvider())
            queries
                .selectTopTracksByPlays(bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear, limit.toLong())
                .executeAsList()
                .map { it.toTrackStat() }
        }

    override suspend fun getTopArtists(
        period: StatsPeriod,
        limit: Int,
    ): List<ArtistStat> =
        withContext(MeloDispatchers.IO) {
            val bounds = resolvePeriodBounds(period, clock, timeZoneProvider())
            queries
                .selectTopArtistsByPlays(bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear, limit.toLong())
                .executeAsList()
                .map { it.toArtistStat() }
        }

    override suspend fun getListeningStats(period: StatsPeriod): ListeningStats =
        withContext(MeloDispatchers.IO) {
            val bounds = resolvePeriodBounds(period, clock, timeZoneProvider())
            val row =
                queries
                    .selectSummaryMetrics(bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear)
                    .executeAsOne()
            ListeningStats(
                totalMs = row.total_ms ?: 0L,
                totalPlays = (row.play_count ?: 0L).toInt(),
                uniqueTracks = row.distinct_tracks.toInt(),
                uniqueArtists = row.distinct_artists.toInt(),
            )
        }

    override suspend fun getStatsSnapshot(
        period: StatsPeriod,
        topLimit: Int,
    ): StatsSnapshot =
        withContext(MeloDispatchers.IO) {
            val bounds = resolvePeriodBounds(period, clock, timeZoneProvider())
            val (start, end, year) = bounds
            val summary = queries.selectSummaryMetrics(start, end, year).executeAsOne()
            val distinctDays = queries.selectDistinctLocalDays(start, end, year).executeAsList()
            val newVsRepeat = queries.selectNewVsRepeatArtists(start, end, year).executeAsOne()
            val matrixRows = queries.selectHourWeekdayMatrix(start, end, year).executeAsList()
            val matrixResult = buildHeatmapAndHourly(matrixRows)
            val topEntities = queries.loadTopEntities(bounds, topLimit.toLong())
            val skippedEvents = summary.skipped_events ?: 0L
            val skipRate = if (summary.total_events > 0L) skippedEvents.toFloat() / summary.total_events else 0f
            val genreRows = queries.selectGenreShare(start, end, year).executeAsList()
            val sourceRows = queries.selectSourceShare(start, end, year).executeAsList()

            StatsSnapshot(
                period = period,
                totalMs = summary.total_ms ?: 0L,
                offlineMs = summary.offline_ms ?: 0L,
                playCount = (summary.play_count ?: 0L).toInt(),
                distinctTracks = summary.distinct_tracks.toInt(),
                distinctArtists = summary.distinct_artists.toInt(),
                longestStreak = computeLongestStreak(distinctDays),
                newVsRepeatArtists =
                    NewVsRepeatArtistsStat(
                        newArtists = (newVsRepeat.new_artists ?: 0L).toInt(),
                        repeatArtists = (newVsRepeat.repeat_artists ?: 0L).toInt(),
                    ),
                skipRate = skipRate,
                timeByMonth = loadTimeBuckets(bounds, BucketKind.MONTH),
                timeByWeek = loadTimeBuckets(bounds, BucketKind.WEEK),
                timeByDay = loadTimeBuckets(bounds, BucketKind.DAY),
                topTracksByMinutes = topEntities.topTracksByMinutes,
                topTracksByPlays = topEntities.topTracksByPlays,
                topArtistsByMinutes = topEntities.topArtistsByMinutes,
                topArtistsByPlays = topEntities.topArtistsByPlays,
                topAlbumsByMinutes = topEntities.topAlbumsByMinutes,
                topAlbumsByPlays = topEntities.topAlbumsByPlays,
                heatmap = matrixResult.heatmap,
                hourlyDistribution = matrixResult.hourly,
                peakHour = matrixResult.peakHour,
                peakHourShareFraction = matrixResult.peakShareFraction,
                genres = collapseGenres(genreRows),
                sources = mapSources(sourceRows),
            )
        }

    override suspend fun getWrappedSummary(year: Int): WrappedSummary? =
        wrappedCacheMutex.withLock {
            if (wrappedCache.containsKey(year)) {
                wrappedCache[year]
            } else {
                val computed = computeWrappedSummary(year)
                wrappedCache[year] = computed
                computed
            }
        }

    override suspend fun getRanking(
        tab: RankingTab,
        period: StatsPeriod,
        sort: RankingSort,
        clock: Clock?,
        timeZone: TimeZone?,
    ): RankingPageData =
        withContext(MeloDispatchers.IO) {
            val effectiveClock = clock ?: this@StatsRepositoryImpl.clock
            val effectiveTz = timeZone ?: timeZoneProvider()
            val bounds = resolvePeriodBounds(period, effectiveClock, effectiveTz)
            val prevBounds = resolvePreviousPeriodBounds(period, effectiveClock, effectiveTz)
            loadRankingPage(
                rankingQueries = rankingQueries,
                statsQueries = queries,
                tab = tab,
                period = period,
                sort = sort,
                bounds = bounds,
                previousBounds = prevBounds,
            )
        }

    override suspend fun getSongStatsDetail(
        trackId: String,
        period: StatsPeriod,
        clock: Clock?,
        timeZone: TimeZone?,
    ): SongStatsDetail? =
        withContext(MeloDispatchers.IO) {
            loadSongDetail(rankingQueries, trackId, period, effectiveBounds(period, clock, timeZone))
        }

    override suspend fun getAlbumStatsDetail(
        albumId: String,
        period: StatsPeriod,
        totalAlbumTracks: Int?,
        clock: Clock?,
        timeZone: TimeZone?,
    ): AlbumStatsDetail? =
        withContext(MeloDispatchers.IO) {
            loadAlbumDetail(
                queries = rankingQueries,
                albumId = albumId,
                period = period,
                totalAlbumTracks = totalAlbumTracks,
                bounds = effectiveBounds(period, clock, timeZone),
            )
        }

    override suspend fun getArtistStatsDetail(
        artistId: String,
        period: StatsPeriod,
        libraryTrackCount: Int,
        clock: Clock?,
        timeZone: TimeZone?,
    ): ArtistStatsDetail? =
        withContext(MeloDispatchers.IO) {
            loadArtistDetail(
                queries = rankingQueries,
                statsQueries = queries,
                artistId = artistId,
                period = period,
                libraryTrackCount = libraryTrackCount,
                bounds = effectiveBounds(period, clock, timeZone),
            )
        }

    override suspend fun getPlaylistStatsDetail(
        playlistId: String,
        period: StatsPeriod,
        currentPlaylistTracks: List<Track>?,
        isLocalEditable: Boolean,
        clock: Clock?,
        timeZone: TimeZone?,
    ): PlaylistStatsDetail? =
        withContext(MeloDispatchers.IO) {
            loadPlaylistDetail(
                queries = rankingQueries,
                statsQueries = queries,
                playlistId = playlistId,
                period = period,
                currentPlaylistTracks = currentPlaylistTracks,
                isLocalEditable = isLocalEditable,
                bounds = effectiveBounds(period, clock, timeZone),
            )
        }

    private fun effectiveBounds(
        period: StatsPeriod,
        clock: Clock?,
        timeZone: TimeZone?,
    ): PeriodBounds = resolvePeriodBounds(period, clock ?: this.clock, timeZone ?: timeZoneProvider())

    override fun observePlayEventsVersion(): Flow<Long> =
        queries
            .selectPlayEventCount()
            .asFlow()
            .mapToOne(MeloDispatchers.IO)
            .distinctUntilChanged()
            .onEach { invalidateCache() }

    override suspend fun resolveArtistAvatarUrl(artistName: String): String? = artistAvatarResolver?.invoke(artistName)

    override fun invalidateCache() {
        wrappedCache.clear()
    }

    private fun loadTimeBuckets(
        bounds: PeriodBounds,
        kind: BucketKind,
    ): List<TimeBucketStat> =
        when (kind) {
            BucketKind.MONTH ->
                queries
                    .selectTimeByMonth(bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear)
                    .executeAsList()
                    .map { TimeBucketStat(it.bucket, it.total_ms, it.play_count.toInt()) }

            BucketKind.WEEK ->
                queries
                    .selectTimeByWeek(bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear)
                    .executeAsList()
                    .map { TimeBucketStat(it.bucket, it.total_ms, it.play_count.toInt()) }

            BucketKind.DAY ->
                queries
                    .selectTimeByDay(bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear)
                    .executeAsList()
                    .map { TimeBucketStat(it.bucket, it.total_ms, it.play_count.toInt()) }
        }

    private suspend fun computeWrappedSummary(year: Int): WrappedSummary? {
        val snapshot = getStatsSnapshot(period = StatsPeriod.Year(year), topLimit = WRAPPED_TOP_LIMIT)
        if (snapshot.playCount < MIN_WRAPPED_PLAYS) return null

        val bounds = resolvePeriodBounds(StatsPeriod.Year(year), clock, timeZoneProvider())
        val topGenre = snapshot.genres.firstOrNull { !it.isOther }?.genre
        val secondaryWeekdayGenre =
            withContext(MeloDispatchers.IO) {
                queries
                    .selectGenreByWeekday(bounds.startUtcMs, bounds.endUtcMs, bounds.filterYear)
                    .executeAsList()
                    .firstOrNull { row ->
                        val genreName = row.genre
                        genreName.isNotBlank() && !genreName.equals(topGenre, ignoreCase = true)
                    }?.let { row ->
                        WeekdayGenreHighlight(
                            weekday = row.weekday.toInt(),
                            genre = row.genre,
                        )
                    }
            }
        val peakMonth = snapshot.timeByMonth.maxByOrNull { it.totalMs }
        val heroArtworkUrl =
            snapshot.topTracksByPlays
                .firstOrNull()
                ?.track
                ?.artworkUrl
                ?: snapshot.topArtistsByMinutes
                    .firstOrNull()
                    ?.artworkUrl

        return WrappedSummary(
            year = year,
            totalMs = snapshot.totalMs,
            playCount = snapshot.playCount,
            distinctTracks = snapshot.distinctTracks,
            distinctArtists = snapshot.distinctArtists,
            peakMonthKey = peakMonth?.bucketKey,
            peakMonthMs = peakMonth?.totalMs ?: 0L,
            monthlyTotalsMs = buildMonthlyTotals(year, snapshot.timeByMonth),
            topTracks = snapshot.topTracksByPlays.take(WRAPPED_TOP_LIMIT),
            topArtists = snapshot.topArtistsByMinutes.take(WRAPPED_TOP_LIMIT),
            hourlyDistribution = snapshot.hourlyDistribution,
            peakHour = snapshot.peakHour ?: 0,
            peakHourShareFraction = snapshot.peakHourShareFraction,
            genres = snapshot.genres,
            secondaryWeekdayGenre = secondaryWeekdayGenre,
            heroArtworkUrl = heroArtworkUrl,
        )
    }

    private enum class BucketKind { MONTH, WEEK, DAY }

    companion object {
        const val MIN_WRAPPED_PLAYS: Int = 20
        const val OTHER_GENRE_KEY: String = "OTHER"
        private const val WRAPPED_TOP_LIMIT = 5
    }
}
