package com.github.adriianh.data.repository

import com.github.adriianh.core.domain.model.PlayCountPolicy
import com.github.adriianh.core.domain.model.PlayEvent
import com.github.adriianh.core.domain.model.PlaySource
import com.github.adriianh.core.domain.model.RankDelta
import com.github.adriianh.core.domain.model.RankingSort
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.data.local.MeloDatabase
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class StatsRankingsRepositoryTest {
    private data class Fixture(
        val db: MeloDatabase,
        val eventRepo: PlayEventRepositoryImpl,
        val statsRepo: StatsRepositoryImpl,
        val clock: FakeClock,
    )

    private fun createFixture(
        now: Instant = Instant.parse("2026-10-20T18:00:00Z"),
        timeZone: TimeZone = TimeZone.UTC,
    ): Fixture {
        val db = createInMemoryDatabase()
        val clock = FakeClock(now)
        return Fixture(
            db = db,
            eventRepo = PlayEventRepositoryImpl(db),
            statsRepo = StatsRepositoryImpl(database = db, clock = clock, timeZoneProvider = { timeZone }),
            clock = clock,
        )
    }

    @Suppress("LongParameterList")
    private suspend fun Fixture.record(
        id: String,
        startedAtIso: String,
        tzOffsetMinutes: Int = 0,
        trackId: String = "t-1",
        trackTitle: String = "Humo azul",
        artistName: String = "Costa Norte",
        albumTitle: String = "Marea",
        msPlayed: Long = 180_000L,
        trackDurationMs: Long = 180_000L,
        completed: Boolean = msPlayed >= trackDurationMs,
        skippedAtMs: Long? = null,
        source: PlaySource = PlaySource.PLAYLIST,
        sourceId: String? = null,
        playlistName: String? = null,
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
                sourceId = sourceId,
                offline = false,
                deviceId = "dev-1",
                trackTitle = trackTitle,
                artworkUrl = null,
                artistId = normalizedArtist,
                artistName = artistName,
                albumId = "$normalizedArtist::$normalizedAlbum",
                albumTitle = albumTitle,
                genre = "Indie",
                counted = PlayCountPolicy.countsAsPlay(msPlayed, trackDurationMs),
                playlistName = playlistName,
            ),
        )
    }

    @Test
    fun rankingOrderedByMinutesBreaksTiesByPlaysThenName() =
        runTest {
            val f = createFixture()
            // Alpha & Beta tie on total_ms (200s) and plays (2) -> Alpha first by name.
            // Gamma has 200s in 1 play -> behind 2-play ties.
            f.record(id = "1", startedAtIso = "2026-10-10T10:00:00Z", trackId = "b", trackTitle = "Beta", msPlayed = 100_000L)
            f.record(id = "2", startedAtIso = "2026-10-10T11:00:00Z", trackId = "b", trackTitle = "Beta", msPlayed = 100_000L)
            f.record(id = "3", startedAtIso = "2026-10-10T12:00:00Z", trackId = "a", trackTitle = "Alpha", msPlayed = 100_000L)
            f.record(id = "4", startedAtIso = "2026-10-10T13:00:00Z", trackId = "a", trackTitle = "Alpha", msPlayed = 100_000L)
            f.record(id = "5", startedAtIso = "2026-10-10T14:00:00Z", trackId = "g", trackTitle = "Gamma", msPlayed = 200_000L)

            val page = f.statsRepo.getRanking(RankingTab.SONGS, StatsPeriod.Last4Weeks, RankingSort.MINUTES)
            assertEquals(listOf("a", "b", "g"), page.entries.map { it.entityId })
            assertEquals(listOf(1, 2, 3), page.entries.map { it.rank })
        }

    @Test
    fun rankingOrderedByPlaysBreaksTiesByMinutesThenName() =
        runTest {
            val f = createFixture()
            f.record(id = "1", startedAtIso = "2026-10-10T10:00:00Z", trackId = "a", trackTitle = "Alpha", msPlayed = 60_000L)
            f.record(id = "2", startedAtIso = "2026-10-10T11:00:00Z", trackId = "b", trackTitle = "Beta", msPlayed = 120_000L)
            f.record(id = "3", startedAtIso = "2026-10-10T12:00:00Z", trackId = "c", trackTitle = "Aardvark", msPlayed = 60_000L)

            val page = f.statsRepo.getRanking(RankingTab.SONGS, StatsPeriod.Last4Weeks, RankingSort.PLAYS)
            // All have 1 play: Beta (120s) first, then Aardvark (60s) before Alpha (60s) by name.
            assertEquals(listOf("b", "c", "a"), page.entries.map { it.entityId })
        }

    @Test
    fun previousPeriodDeltaComputesUpDownSameAndNew() =
        runTest {
            val f = createFixture(now = Instant.parse("2026-10-29T12:00:00Z"))
            // Previous 4 weeks: [2026-09-03T12:00Z, 2026-10-01T12:00Z)
            // Prev ranks: #1 t1 (300s), #2 t2 (200s), #3 t3 (100s)
            f.record(id = "p1", startedAtIso = "2026-09-15T12:00:00Z", trackId = "t1", trackTitle = "One", msPlayed = 300_000L)
            f.record(id = "p2", startedAtIso = "2026-09-15T13:00:00Z", trackId = "t2", trackTitle = "Two", msPlayed = 200_000L)
            f.record(id = "p3", startedAtIso = "2026-09-15T14:00:00Z", trackId = "t3", trackTitle = "Three", msPlayed = 100_000L)

            // Current 4 weeks: [2026-10-01T12:00Z, 2026-10-29T12:00Z]
            // Curr ranks: #1 t3 (400s -> Up(2)), #2 t2 (300s -> Same), #3 t1 (200s -> Down(2)), #4 t4 (100s -> New)
            f.record(id = "c1", startedAtIso = "2026-10-15T12:00:00Z", trackId = "t3", trackTitle = "Three", msPlayed = 400_000L)
            f.record(id = "c2", startedAtIso = "2026-10-15T13:00:00Z", trackId = "t2", trackTitle = "Two", msPlayed = 300_000L)
            f.record(id = "c3", startedAtIso = "2026-10-15T14:00:00Z", trackId = "t1", trackTitle = "One", msPlayed = 200_000L)
            f.record(id = "c4", startedAtIso = "2026-10-15T15:00:00Z", trackId = "t4", trackTitle = "Four", msPlayed = 100_000L)

            val page = f.statsRepo.getRanking(RankingTab.SONGS, StatsPeriod.Last4Weeks, RankingSort.MINUTES)
            val byId = page.entries.associateBy { it.entityId }
            assertEquals(RankDelta.Up(2), byId["t3"]?.delta)
            assertEquals(RankDelta.Same, byId["t2"]?.delta)
            assertEquals(RankDelta.Down(2), byId["t1"]?.delta)
            assertEquals(RankDelta.New, byId["t4"]?.delta)
        }

    @Test
    fun previousPeriodDeltaReturnsNoneForAllTime() =
        runTest {
            val f = createFixture()
            f.record(id = "1", startedAtIso = "2026-10-10T10:00:00Z", trackId = "t1")
            val page = f.statsRepo.getRanking(RankingTab.SONGS, StatsPeriod.AllTime, RankingSort.MINUTES)
            assertEquals(RankDelta.None, page.entries.single().delta)
        }

    @Test
    fun previousPeriodBoundariesRespectDstSpringForwardAndFallBack() {
        val ny = TimeZone.of("America/New_York")
        // US DST spring forward: 2026-03-08 (23h day). Custom 2-day window: Mar 8..Mar 9.
        // Previous 2-day window: Mar 6 00:00 EST -> Mar 8 00:00 EST (48h).
        val springBounds =
            resolvePreviousPeriodBounds(
                period = StatsPeriod.Custom("2026-03-08", "2026-03-09"),
                clock = FakeClock(Instant.parse("2026-03-10T12:00:00Z")),
                timeZone = ny,
            )
        assertNotNull(springBounds)
        assertEquals(Instant.parse("2026-03-06T05:00:00Z").toEpochMilliseconds(), springBounds.startUtcMs)
        assertEquals(Instant.parse("2026-03-08T05:00:00Z").toEpochMilliseconds(), springBounds.endUtcMs)

        // US DST fall back: 2026-11-01 (25h day). Custom 1-day window: Nov 2.
        // Previous 1-day window: Nov 1 00:00 EDT -> Nov 2 00:00 EST (25h).
        val fallBounds =
            resolvePreviousPeriodBounds(
                period = StatsPeriod.Custom("2026-11-02", "2026-11-02"),
                clock = FakeClock(Instant.parse("2026-11-03T12:00:00Z")),
                timeZone = ny,
            )
        assertNotNull(fallBounds)
        assertEquals(Instant.parse("2026-11-01T04:00:00Z").toEpochMilliseconds(), fallBounds.startUtcMs)
        assertEquals(Instant.parse("2026-11-02T05:00:00Z").toEpochMilliseconds(), fallBounds.endUtcMs)
    }

    @Test
    fun recordDayUsesEventLocalDateNearMidnightWithTzOffset() =
        runTest {
            val f = createFixture(now = Instant.parse("2026-10-20T12:00:00Z"))
            // 2026-10-15T02:00:00Z at UTC-6 is 2026-10-14 20:00 local time!
            f.record(id = "1", startedAtIso = "2026-10-15T02:00:00Z", tzOffsetMinutes = -360, trackId = "t1")
            f.record(id = "2", startedAtIso = "2026-10-15T03:00:00Z", tzOffsetMinutes = -360, trackId = "t1")
            // 2026-10-16T12:00:00Z at UTC-6 is 2026-10-16 06:00 local (1 play).
            f.record(id = "3", startedAtIso = "2026-10-16T12:00:00Z", tzOffsetMinutes = -360, trackId = "t1")

            val detail = f.statsRepo.getSongStatsDetail("t1", StatsPeriod.Last4Weeks)
            assertNotNull(detail)
            assertEquals("2026-10-14", detail.recordDay?.localDateIso)
            assertEquals(2, detail.recordDay?.playCount)
        }

    @Test
    fun completionRateUsesPlayCountPolicyThresholdConstant() =
        runTest {
            val f = createFixture()
            val durationMs = 40_000L
            val threshold = PlayCountPolicy.thresholdMs(durationMs) // 20_000L (50% of 40s)
            // 1 attempt at threshold -> counted (completes policy)
            f.record(
                id = "1",
                startedAtIso = "2026-10-10T10:00:00Z",
                trackId = "t1",
                msPlayed = threshold,
                trackDurationMs = durationMs,
                completed = false,
            )
            // 1 attempt just below threshold -> skipped / not counted
            f.record(
                id = "2",
                startedAtIso = "2026-10-10T11:00:00Z",
                trackId = "t1",
                msPlayed = threshold - 1L,
                trackDurationMs = durationMs,
                completed = false,
                skippedAtMs = threshold - 1L,
            )

            val detail = f.statsRepo.getSongStatsDetail("t1", StatsPeriod.Last4Weeks)
            assertNotNull(detail)
            assertEquals(1, detail.playCount)
            assertEquals(0.5f, detail.completionRate, absoluteTolerance = 0.001f)
        }

    private fun testTrack(
        id: String,
        title: String,
    ): Track =
        Track(
            id = id,
            title = title,
            artist = "A",
            album = "Al",
            durationMs = 180_000L,
            genres = emptyList(),
            artworkUrl = null,
            sourceId = null,
        )

    @Test
    fun playlistCoverageCountsOnlyPlaysStartedFromThatPlaylist() =
        runTest {
            val f = createFixture()
            val tracks = listOf(testTrack("t1", "One"), testTrack("t2", "Two"))
            // t1 played from playlist local:5
            f.record(
                id = "1",
                startedAtIso = "2026-10-10T10:00:00Z",
                trackId = "t1",
                source = PlaySource.PLAYLIST,
                sourceId = "local:5",
                playlistName = "Road trip",
            )
            // t2 played from SEARCH (must NOT count toward playlist coverage)
            f.record(
                id = "2",
                startedAtIso = "2026-10-10T11:00:00Z",
                trackId = "t2",
                source = PlaySource.SEARCH,
                sourceId = null,
            )

            val detail =
                f.statsRepo.getPlaylistStatsDetail(
                    playlistId = "local:5",
                    period = StatsPeriod.Last4Weeks,
                    currentPlaylistTracks = tracks,
                    isLocalEditable = true,
                )
            assertNotNull(detail)
            assertEquals(1, detail.playCount)
            assertEquals(1, detail.distinctTracksPlayed)
            assertEquals(0.5f, detail.coverageFraction, absoluteTolerance = 0.001f)
            // Both t1 and t2 were played all-time -> 0 never listened!
            assertTrue(detail.neverListenedTracks.isEmpty())
        }

    @Test
    fun neverListenedTracksUsesAllTimeHistoryIgnoringSelectedPeriod() =
        runTest {
            val f = createFixture(now = Instant.parse("2026-10-20T18:00:00Z"))
            val tracks = listOf(testTrack("t1", "Old Favorite"), testTrack("t2", "Never Heard"))
            // t1 was played 1 year ago (outside Last4Weeks)
            f.record(
                id = "1",
                startedAtIso = "2025-05-01T10:00:00Z",
                trackId = "t1",
                source = PlaySource.PLAYLIST,
                sourceId = "local:9",
                playlistName = "Mix",
            )
            // t2 was skipped twice (never counted)
            f.record(
                id = "2",
                startedAtIso = "2026-10-12T10:00:00Z",
                trackId = "t2",
                msPlayed = 5_000L,
                skippedAtMs = 5_000L,
                source = PlaySource.PLAYLIST,
                sourceId = "local:9",
                playlistName = "Mix",
            )
            f.record(
                id = "3",
                startedAtIso = "2026-10-13T10:00:00Z",
                trackId = "t2",
                msPlayed = 4_000L,
                skippedAtMs = 4_000L,
                source = PlaySource.PLAYLIST,
                sourceId = "local:9",
                playlistName = "Mix",
            )

            val detail =
                f.statsRepo.getPlaylistStatsDetail(
                    playlistId = "local:9",
                    period = StatsPeriod.Last4Weeks,
                    currentPlaylistTracks = tracks,
                    isLocalEditable = true,
                )
            assertNotNull(detail)
            assertEquals(listOf("t2"), detail.neverListenedTracks.map { it.track.id })
            assertEquals(2, detail.neverListenedTracks.single().skipCount)
            assertEquals(2, detail.neverListenedTracks.single().totalAttempts)
        }

    @Test
    fun deletedPlaylistRetainsDenormalizedPlaylistNameAndMarksDeleted() =
        runTest {
            val f = createFixture()
            // Local playlist local:42 does not exist in `playlists` table (deleted).
            f.record(
                id = "1",
                startedAtIso = "2026-10-10T10:00:00Z",
                trackId = "t1",
                source = PlaySource.PLAYLIST,
                sourceId = "local:42",
                playlistName = "Deleted Vibes",
            )

            val ranking = f.statsRepo.getRanking(RankingTab.PLAYLISTS, StatsPeriod.Last4Weeks, RankingSort.MINUTES)
            val entry = ranking.entries.single()
            assertEquals("Deleted Vibes", entry.title)
            assertTrue(entry.isDeleted)

            val detail =
                f.statsRepo.getPlaylistStatsDetail(
                    playlistId = "local:42",
                    period = StatsPeriod.Last4Weeks,
                    currentPlaylistTracks = null,
                    isLocalEditable = false,
                )
            assertNotNull(detail)
            assertEquals("Deleted Vibes", detail.playlistName)
            assertTrue(detail.isDeleted)
            assertFalse(detail.isLocalEditable)
        }

    @Test
    fun renamedPlaylistDisplaysUpdatedLocalName() =
        runTest {
            val f = createFixture()
            f.db.playlistsQueries.insertPlaylist(
                name = "New Name",
                created_at = 1_700_000_000_000L,
                description = "",
                tags_json = "[]",
                cover_mode = "AUTO",
                cover_uri = null,
                accent_mode = "AUTO",
                accent_value = null,
                icon_type = null,
                icon_value = null,
                pinned = 0L,
                pin_order = 0L,
                remote_id = null,
            )
            val insertedId =
                f.db.playlistsQueries
                    .lastInsertId()
                    .executeAsOne()
            f.record(
                id = "1",
                startedAtIso = "2026-10-10T10:00:00Z",
                trackId = "t1",
                source = PlaySource.PLAYLIST,
                sourceId = "local:$insertedId",
                playlistName = "Old Name",
            )

            val ranking = f.statsRepo.getRanking(RankingTab.PLAYLISTS, StatsPeriod.Last4Weeks, RankingSort.MINUTES)
            val entry = ranking.entries.single()
            assertEquals("New Name", entry.title)
            assertFalse(entry.isDeleted)
        }
}
