package com.github.adriianh.data.repository

import com.github.adriianh.core.domain.model.PlayEvent
import com.github.adriianh.core.domain.model.PlaySource
import com.github.adriianh.core.domain.model.StatsPeriod
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class StatsRepositoryTest {
    private data class Fixture(
        val eventRepo: PlayEventRepositoryImpl,
        val statsRepo: StatsRepositoryImpl,
        val clock: FakeClock,
    )

    private fun createFixture(
        now: Instant = Instant.parse("2026-10-20T18:00:00Z"),
        timeZone: TimeZone = TimeZone.of("UTC-6"),
    ): Fixture {
        val db = createInMemoryDatabase()
        val clock = FakeClock(now)
        return Fixture(
            eventRepo = PlayEventRepositoryImpl(db),
            statsRepo = StatsRepositoryImpl(database = db, clock = clock, timeZoneProvider = { timeZone }),
            clock = clock,
        )
    }

    private suspend fun Fixture.record(
        id: String,
        startedAtIso: String,
        tzOffsetMinutes: Int = 0,
        trackId: String = "t-1",
        trackTitle: String = "Humo azul",
        artistName: String = "Costa Norte",
        albumTitle: String = "Marea",
        genre: String? = "Indie",
        msPlayed: Long = 180_000L,
        trackDurationMs: Long = 180_000L,
        completed: Boolean = true,
        skippedAtMs: Long? = null,
        source: PlaySource = PlaySource.PLAYLIST,
        offline: Boolean = false,
        counted: Boolean = true,
        artworkUrl: String? = "https://example.com/$trackId.jpg",
    ) {
        val normalizedArtist = artistName.trim().lowercase()
        val normalizedAlbum = albumTitle.trim().lowercase()
        eventRepo.finalizeEvent(
            PlayEvent(
                id = id,
                trackId = trackId,
                startedAtUtc = Instant.parse(startedAtIso).toEpochMilliseconds(),
                tzOffsetMinutes = tzOffsetMinutes,
                msPlayed = msPlayed,
                trackDurationMs = trackDurationMs,
                completed = completed,
                skippedAtMs = skippedAtMs,
                source = source,
                sourceId = null,
                offline = offline,
                deviceId = "dev-1",
                trackTitle = trackTitle,
                artworkUrl = artworkUrl,
                artistId = normalizedArtist,
                artistName = artistName,
                albumId = "$normalizedArtist::$normalizedAlbum",
                albumTitle = albumTitle,
                genre = genre,
                counted = counted,
            ),
        )
    }

    @Test
    fun periodBoundariesLast4WeeksInclusiveStartExclusiveEnd() =
        runTest {
            val fixture = createFixture(now = Instant.parse("2026-10-29T12:00:00Z"), timeZone = TimeZone.UTC)
            // Exactly 28 days before now -> included.
            fixture.record(id = "e1", startedAtIso = "2026-10-01T12:00:00Z")
            // 1 second before start -> excluded.
            fixture.record(id = "e2", startedAtIso = "2026-10-01T11:59:59Z")
            // At now -> included.
            fixture.record(id = "e3", startedAtIso = "2026-10-29T12:00:00Z")
            // In future (1 second after now) -> excluded.
            fixture.record(id = "e4", startedAtIso = "2026-10-29T12:00:01Z")

            val snap = fixture.statsRepo.getStatsSnapshot(StatsPeriod.Last4Weeks)
            assertEquals(2, snap.playCount)
        }

    @Test
    fun periodBoundariesLast6MonthsAndAllTime() =
        runTest {
            val fixture = createFixture(now = Instant.parse("2026-10-20T12:00:00Z"), timeZone = TimeZone.UTC)
            fixture.record(id = "e1", startedAtIso = "2026-04-20T00:00:00Z") // exact 6m start -> included
            fixture.record(id = "e2", startedAtIso = "2026-04-19T23:59:59Z") // 1s before -> excluded
            fixture.record(id = "e3", startedAtIso = "2024-01-10T10:00:00Z") // older -> only AllTime

            assertEquals(1, fixture.statsRepo.getStatsSnapshot(StatsPeriod.Last6Months).playCount)
            assertEquals(3, fixture.statsRepo.getStatsSnapshot(StatsPeriod.AllTime).playCount)
        }

    @Test
    fun periodBoundariesCustomUsesInclusiveLocalDateRange() =
        runTest {
            val fixture = createFixture(now = Instant.parse("2026-10-20T12:00:00Z"), timeZone = TimeZone.UTC)
            fixture.record(id = "before", startedAtIso = "2026-03-31T23:59:59Z")
            fixture.record(id = "start", startedAtIso = "2026-04-01T00:00:00Z")
            fixture.record(id = "end", startedAtIso = "2026-04-30T23:59:59Z")
            fixture.record(id = "after", startedAtIso = "2026-05-01T00:00:00Z")

            val custom = StatsPeriod.Custom(startDateIso = "2026-04-01", endDateIso = "2026-04-30")
            assertEquals(2, fixture.statsRepo.getStatsSnapshot(custom).playCount)
        }

    @Test
    fun periodBoundariesYearUsesEventLocalTimeNotUtc() =
        runTest {
            val fixture = createFixture(now = Instant.parse("2027-01-05T12:00:00Z"), timeZone = TimeZone.UTC)
            // 2026-12-31 23:30 UTC-6 = 2027-01-01 05:30 UTC -> belongs to local year 2026!
            fixture.record(id = "e-local-2026", startedAtIso = "2027-01-01T05:30:00Z", tzOffsetMinutes = -360)
            // 2027-01-01 00:30 UTC-6 = 2027-01-01 06:30 UTC -> belongs to local year 2027.
            fixture.record(id = "e-local-2027", startedAtIso = "2027-01-01T06:30:00Z", tzOffsetMinutes = -360)

            assertEquals(1, fixture.statsRepo.getStatsSnapshot(StatsPeriod.Year(2026)).playCount)
            assertEquals(1, fixture.statsRepo.getStatsSnapshot(StatsPeriod.Year(2027)).playCount)
        }

    @Test
    fun dstSpringForwardAndFallBackPreserveEventLocalHourAndStreak() =
        runTest {
            val ny = TimeZone.of("America/New_York")
            val fixture = createFixture(now = Instant.parse("2026-11-10T12:00:00Z"), timeZone = ny)
            // Spring forward (2026-03-08 in NY): 2026-03-07 23:00 EST (-300) and 2026-03-08 23:00 EDT (-240).
            fixture.record(id = "sf-1", startedAtIso = "2026-03-08T04:00:00Z", tzOffsetMinutes = -300)
            fixture.record(id = "sf-2", startedAtIso = "2026-03-09T03:00:00Z", tzOffsetMinutes = -240)
            // Fall back (2026-11-01 in NY): 2026-10-31 23:00 EDT (-240) and 2026-11-01 23:00 EST (-300).
            fixture.record(id = "fb-1", startedAtIso = "2026-11-01T03:00:00Z", tzOffsetMinutes = -240)
            fixture.record(id = "fb-2", startedAtIso = "2026-11-02T04:00:00Z", tzOffsetMinutes = -300)

            val snap = fixture.statsRepo.getStatsSnapshot(StatsPeriod.Year(2026))
            assertEquals(23, snap.peakHour)
            assertEquals(4, snap.hourlyDistribution[23].playCount)
            assertEquals(2, snap.longestStreak.days)
        }

    @Test
    fun longestStreakAcrossMonthYearAndLeapDayBoundaries() {
        val leapStreak = computeLongestStreak(listOf("2024-02-28", "2024-02-29", "2024-03-01", "2024-03-02"))
        assertEquals(4, leapStreak.days)
        assertEquals("2024-02-28", leapStreak.startDateIso)
        assertEquals("2024-03-02", leapStreak.endDateIso)

        val yearStreak = computeLongestStreak(listOf("2025-12-30", "2025-12-31", "2026-01-01"))
        assertEquals(3, yearStreak.days)

        val gapStreak = computeLongestStreak(listOf("2026-10-01", "2026-10-02", "2026-10-04", "2026-10-05", "2026-10-06"))
        assertEquals(3, gapStreak.days)
        assertEquals("2026-10-04", gapStreak.startDateIso)
        assertEquals("2026-10-06", gapStreak.endDateIso)
    }

    @Test
    fun topTracksArtistsAlbumsOrderedByMinutesAndByPlays() =
        runTest {
            val fixture = createFixture(timeZone = TimeZone.UTC)
            // Track A: 1 long play (10 min). Track B: 3 short plays (1 min each = 3 min).
            fixture.record(
                id = "a1",
                startedAtIso = "2026-10-10T10:00:00Z",
                trackId = "tA",
                trackTitle = "Long Suite",
                artistName = "Artist A",
                albumTitle = "Album A",
                msPlayed = 600_000L,
            )
            repeat(3) { i ->
                fixture.record(
                    id = "b$i",
                    startedAtIso = "2026-10-11T1$i:00:00Z",
                    trackId = "tB",
                    trackTitle = "Short Hit",
                    artistName = "Artist B",
                    albumTitle = "Album B",
                    msPlayed = 60_000L,
                )
            }

            val snap = fixture.statsRepo.getStatsSnapshot(StatsPeriod.AllTime)
            val topByMin = snap.topTracksByMinutes.first()
            val topByPlays = snap.topTracksByPlays.first()
            assertEquals("tA", topByMin.track.id)
            assertEquals("tB", topByPlays.track.id)
            assertEquals("Artist A", snap.topArtistsByMinutes.first().artist)
            assertEquals("Artist B", snap.topArtistsByPlays.first().artist)
            assertEquals("Album A", snap.topAlbumsByMinutes.first().title)
            assertEquals("Album B", snap.topAlbumsByPlays.first().title)
        }

    @Test
    fun genreShareGroupsTop5PlusOther() =
        runTest {
            val fixture = createFixture(timeZone = TimeZone.UTC)
            val genres = listOf("Indie", "Pop", "Rock", "Jazz", "Soul", "Ambient", "Folk")
            genres.forEachIndexed { idx, genre ->
                fixture.record(
                    id = "g$idx",
                    startedAtIso = "2026-10-1${idx}T10:00:00Z",
                    genre = genre,
                    msPlayed = (7 - idx) * 60_000L,
                )
            }

            val snap = fixture.statsRepo.getStatsSnapshot(StatsPeriod.AllTime)
            assertEquals(6, snap.genres.size)
            assertEquals("Indie", snap.genres.first().genre)
            assertTrue(snap.genres.last().isOther)
            assertEquals(StatsRepositoryImpl.OTHER_GENRE_KEY, snap.genres.last().genre)
            assertEquals(180_000L, snap.genres.last().totalMs) // Ambient (120k) + Folk (60k)
        }

    @Test
    fun newVsRepeatArtistsExcludesPriorPeriodArtists() =
        runTest {
            val fixture = createFixture(now = Instant.parse("2026-10-20T12:00:00Z"), timeZone = TimeZone.UTC)
            fixture.record(id = "old", startedAtIso = "2025-05-01T10:00:00Z", artistName = "Old Fav")
            fixture.record(id = "rep", startedAtIso = "2026-06-01T10:00:00Z", artistName = "Old Fav")
            fixture.record(id = "new1", startedAtIso = "2026-07-01T10:00:00Z", artistName = "Brand New")

            val snap = fixture.statsRepo.getStatsSnapshot(StatsPeriod.Year(2026))
            assertEquals(1, snap.newVsRepeatArtists.newArtists)
            assertEquals(1, snap.newVsRepeatArtists.repeatArtists)
        }

    @Test
    fun skipRateSourceShareAndOfflineMinutes() =
        runTest {
            val fixture = createFixture(timeZone = TimeZone.UTC)
            fixture.record(
                id = "c1",
                startedAtIso = "2026-10-10T10:00:00Z",
                source = PlaySource.ALBUM,
                offline = true,
                msPlayed = 120_000L,
            )
            fixture.record(
                id = "c2",
                startedAtIso = "2026-10-10T11:00:00Z",
                source = PlaySource.SEARCH,
                offline = false,
                msPlayed = 60_000L,
            )
            // Early uncounted skip: counted = false, skippedAtMs != null.
            fixture.record(
                id = "s1",
                startedAtIso = "2026-10-10T12:00:00Z",
                msPlayed = 5_000L,
                completed = false,
                skippedAtMs = 5_000L,
                counted = false,
            )

            val snap = fixture.statsRepo.getStatsSnapshot(StatsPeriod.AllTime)
            assertEquals(2, snap.playCount)
            assertEquals(180_000L, snap.totalMs)
            assertEquals(120_000L, snap.offlineMs)
            assertEquals(1f / 3f, snap.skipRate, absoluteTolerance = 0.001f)
            assertEquals(PlaySource.ALBUM, snap.sources.first().source)
        }

    @Test
    fun wrappedSummaryReturnsNullUnder20PlaysAndCachesOnceComputed() =
        runTest {
            val fixture = createFixture(now = Instant.parse("2026-12-15T12:00:00Z"), timeZone = TimeZone.UTC)
            repeat(19) { idx ->
                fixture.record(
                    id = "w$idx",
                    startedAtIso = "2026-10-${(idx % 20 + 1).toString().padStart(2, '0')}T23:00:00Z",
                    genre = if (idx % 3 == 0) "Rock" else "Indie",
                )
            }
            assertNull(fixture.statsRepo.getWrappedSummary(2026))

            // Add 20th play, invalidate cache, and fetch Wrapped.
            fixture.record(id = "w20", startedAtIso = "2026-11-10T23:00:00Z", genre = "Indie")
            fixture.statsRepo.invalidateCache()

            val wrapped = fixture.statsRepo.getWrappedSummary(2026)
            assertNotNull(wrapped)
            assertEquals(20, wrapped.playCount)
            assertEquals(12, wrapped.monthlyTotalsMs.size)
            assertEquals(24, wrapped.hourlyDistribution.size)
            assertEquals(23, wrapped.peakHour)

            // Inserting another play without invalidating cache returns the cached summary.
            fixture.record(id = "w21", startedAtIso = "2026-11-11T23:00:00Z", genre = "Indie")
            assertEquals(20, fixture.statsRepo.getWrappedSummary(2026)?.playCount)

            // Invalidating cache refreshes to 21 plays.
            fixture.statsRepo.invalidateCache()
            assertEquals(21, fixture.statsRepo.getWrappedSummary(2026)?.playCount)
        }
}
