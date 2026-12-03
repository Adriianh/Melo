package com.github.adriianh.data.player

import com.github.adriianh.core.domain.model.PlaySource
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.player.PlaybackState
import com.github.adriianh.core.domain.repository.SettingsRepository
import com.github.adriianh.core.domain.usecase.settings.GetSettingsUseCase
import com.github.adriianh.core.domain.usecase.settings.UpdateSettingsUseCase
import com.github.adriianh.data.local.MeloDatabase
import com.github.adriianh.data.repository.FakeClock
import com.github.adriianh.data.repository.PlayEventRepositoryImpl
import com.github.adriianh.data.repository.createInMemoryDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class PlayEventRecorderTest {
    private fun sampleTrack(
        id: String = "track-1",
        durationMs: Long = 180_000L,
        genres: List<String> = listOf("Indie", "Rock"),
    ) = Track(
        id = id,
        title = "Humo azul",
        artist = "Costa Norte",
        album = "Marea",
        durationMs = durationMs,
        genres = genres,
        artworkUrl = "https://example.com/art.jpg",
        sourceId = "yt-1",
    )

    private class InMemorySettingsRepository(
        initial: Settings = Settings(),
    ) : SettingsRepository {
        private val flow = MutableStateFlow(initial)

        override fun getSettingsFlow(): StateFlow<Settings> = flow

        override fun getSettingsSync(): Settings = flow.value

        override suspend fun getSettings(): Settings = flow.value

        override suspend fun updateSettings(settings: Settings) {
            flow.value = settings
        }
    }

    private fun createFixture(
        initialSettings: Settings = Settings(),
        initialInstant: Instant = Instant.parse("2026-10-15T18:00:00Z"),
        timeZone: TimeZone = TimeZone.of("UTC-6"),
        genreResolver: (suspend (Track) -> String?)? = null,
        enrichmentScope: CoroutineScope? = null,
    ): Fixture {
        val db = createInMemoryDatabase()
        val repo = PlayEventRepositoryImpl(db)
        val settingsRepo = InMemorySettingsRepository(initialSettings)
        val clock = FakeClock(initialInstant)
        var counter = 0
        val recorder =
            if (enrichmentScope != null) {
                PlayEventRecorder(
                    playEventRepository = repo,
                    getSettingsUseCase = GetSettingsUseCase(settingsRepo),
                    updateSettingsUseCase = UpdateSettingsUseCase(settingsRepo),
                    clock = clock,
                    timeZoneProvider = { timeZone },
                    idGenerator = { "id-${++counter}" },
                    genreResolver = genreResolver,
                    enrichmentScope = enrichmentScope,
                )
            } else {
                PlayEventRecorder(
                    playEventRepository = repo,
                    getSettingsUseCase = GetSettingsUseCase(settingsRepo),
                    updateSettingsUseCase = UpdateSettingsUseCase(settingsRepo),
                    clock = clock,
                    timeZoneProvider = { timeZone },
                    idGenerator = { "id-${++counter}" },
                    genreResolver = genreResolver,
                )
            }
        return Fixture(db, repo, settingsRepo, clock, recorder)
    }

    private data class Fixture(
        val db: MeloDatabase,
        val repo: PlayEventRepositoryImpl,
        val settingsRepo: InMemorySettingsRepository,
        val clock: FakeClock,
        val recorder: PlayEventRecorder,
    ) {
        fun allEvents() =
            db.playEventQueries
                .selectAllPlayEvents()
                .executeAsList()

        fun allSummaries() =
            db.playEventQueries
                .selectAllDailySummaries()
                .executeAsList()

        fun recentHistory() =
            db.playHistoryQueries
                .selectRecentPlays(10)
                .executeAsList()
    }

    @Test
    fun accumulatesActualListeningTimeIgnoringSeekForwardAndBack() =
        runTest {
            val fixture = createFixture()
            val track = sampleTrack()
            fixture.recorder.setPlaybackSource(PlaySource.PLAYLIST, "pl-1")
            fixture.recorder.onTrackStarted(track, offline = false)

            // Play for 2 seconds, seek to 120s, play 3 seconds, seek back to 5s, play 3 seconds.
            fixture.recorder.onPlaybackState(PlaybackState(currentTrack = track, isPlaying = true, progressMs = 0L))
            fixture.clock.advanceBy(2.seconds)
            fixture.recorder.onPlaybackState(PlaybackState(currentTrack = track, isPlaying = true, progressMs = 120_000L))
            fixture.clock.advanceBy(3.seconds)
            fixture.recorder.onPlaybackState(PlaybackState(currentTrack = track, isPlaying = true, progressMs = 5_000L))
            fixture.clock.advanceBy(3.seconds)
            fixture.recorder.onTrackCompleted()

            val events = fixture.allEvents()
            assertEquals(1, events.size)
            assertEquals(8_000L, events.single().ms_played)
            assertEquals(0L, events.single().counted)
            assertEquals(1L, events.single().completed)
            assertEquals("PLAYLIST", events.single().source)
            assertEquals("pl-1", events.single().source_id)
        }

    @Test
    fun doesNotAccumulateTimeWhilePausedOrBuffering() =
        runTest {
            val fixture = createFixture()
            val track = sampleTrack(durationMs = 40_000L) // threshold = 20s
            fixture.recorder.onTrackStarted(track, offline = true)

            repeat(5) {
                fixture.recorder.onPlaybackState(PlaybackState(currentTrack = track, isPlaying = true))
                fixture.clock.advanceBy(4.seconds)
            }
            // Pause for 60s — must not count.
            fixture.recorder.onPlaybackState(PlaybackState(currentTrack = track, isPlaying = false))
            fixture.clock.advanceBy(60.seconds)
            // Buffering for 30s — must not count.
            fixture.recorder.onPlaybackState(PlaybackState(currentTrack = track, isPlaying = true, isBuffering = true))
            fixture.clock.advanceBy(30.seconds)
            fixture.recorder.onTrackCompleted()

            val event = fixture.allEvents().single()
            assertEquals(20_000L, event.ms_played)
            assertEquals(1L, event.counted)
            assertEquals(1L, event.offline)

            val summaries = fixture.allSummaries()
            assertEquals(1, summaries.size)
            assertEquals("2026-10-15", summaries.single().local_day)
            assertEquals(20_000L, summaries.single().total_ms)
            assertEquals(20_000L, summaries.single().offline_ms)
            assertEquals(1L, summaries.single().play_count)
        }

    @Test
    fun flushesOpenEventOnPauseAndRecoversAfterProcessDeath() =
        runTest {
            val fixture = createFixture()
            val track = sampleTrack(durationMs = 180_000L)
            fixture.recorder.onTrackStarted(track, offline = false)

            repeat(8) {
                fixture.recorder.onPlaybackState(PlaybackState(currentTrack = track, isPlaying = true))
                fixture.clock.advanceBy(4.seconds)
            }
            // Pause flushes open event (32s listened -> counts as play).
            fixture.recorder.onPlaybackState(PlaybackState(currentTrack = track, isPlaying = false))
            assertNotNull(fixture.repo.getOpenEvent())

            // Simulate process death: brand-new recorder pointing at same DB.
            val newRecorder =
                PlayEventRecorder(
                    playEventRepository = fixture.repo,
                    clock = fixture.clock,
                )
            newRecorder.recoverOpenEvent()

            assertNull(fixture.repo.getOpenEvent())
            val event = fixture.allEvents().single()
            assertEquals(32_000L, event.ms_played)
            assertEquals(1L, event.counted)
            assertEquals(0L, event.completed)
        }

    @Test
    fun recoveredOpenEventBelowThresholdMarkedNotCounted() =
        runTest {
            val fixture = createFixture()
            val track = sampleTrack(durationMs = 180_000L)
            fixture.recorder.onTrackStarted(track, offline = false)
            fixture.recorder.onPlaybackState(PlaybackState(currentTrack = track, isPlaying = true))
            fixture.clock.advanceBy(4.seconds)
            fixture.recorder.flushOpenEvent()

            val newRecorder = PlayEventRecorder(playEventRepository = fixture.repo, clock = fixture.clock)
            newRecorder.recoverOpenEvent()

            val event = fixture.allEvents().single()
            assertEquals(4_000L, event.ms_played)
            assertEquals(0L, event.counted)
            assertTrue(fixture.allSummaries().isEmpty())
        }

    @Test
    fun repeatTrackCreatesDistinctPlayEvents() =
        runTest {
            val fixture = createFixture()
            val track = sampleTrack(durationMs = 40_000L)

            repeat(2) {
                fixture.recorder.onTrackStarted(track, offline = false)
                repeat(5) {
                    fixture.recorder.onPlaybackState(PlaybackState(currentTrack = track, isPlaying = true))
                    fixture.clock.advanceBy(4.seconds)
                }
                fixture.recorder.onTrackCompleted()
            }

            val events = fixture.allEvents()
            assertEquals(2, events.size)
            assertTrue(events[0].id != events[1].id)
            assertTrue(events.all { it.counted == 1L })
        }

    @Test
    fun pausedHistorySettingSuppressesRecording() =
        runTest {
            val fixture = createFixture(initialSettings = Settings(listeningHistoryPaused = true))
            val track = sampleTrack()
            fixture.recorder.onTrackStarted(track, offline = false)
            fixture.recorder.onPlaybackState(PlaybackState(currentTrack = track, isPlaying = true))
            fixture.clock.advanceBy(4.seconds)
            fixture.recorder.onTrackCompleted()

            assertNull(fixture.repo.getOpenEvent())
            assertTrue(fixture.allEvents().isEmpty())
        }

    @Test
    fun skipRecordsSkippedAtMsAndCompletedFalse() =
        runTest {
            val fixture = createFixture()
            val track = sampleTrack()
            fixture.recorder.onTrackStarted(track, offline = false)
            fixture.recorder.onPlaybackState(PlaybackState(currentTrack = track, isPlaying = true))
            fixture.clock.advanceBy(4.seconds)
            fixture.recorder.onTrackSkipped(positionMs = 12_345L)

            val event = fixture.allEvents().single()
            assertEquals(0L, event.completed)
            assertEquals(12_345L, event.skipped_at_ms)
            assertEquals(0L, event.counted)
        }

    @Test
    fun denormalizesArtistAlbumGenreAtWriteTime() =
        runTest {
            val fixture = createFixture()
            val track = sampleTrack(genres = listOf("  Indie  ", "Rock"))
            fixture.recorder.onTrackStarted(track, offline = false)
            fixture.recorder.onTrackCompleted()

            val event = fixture.allEvents().single()
            assertEquals("costa norte", event.artist_id)
            assertEquals("Costa Norte", event.artist_name)
            assertEquals("costa norte::marea", event.album_id)
            assertEquals("Marea", event.album_title)
            assertEquals("Indie", event.genre)
            assertEquals(-360L, event.tz_offset_minutes)
            assertFalse(event.device_id.isBlank())
        }

    @Test
    fun clearAllHistoryWipesEventsOpenEventDailySummaryAndPlayHistory() =
        runTest {
            val fixture = createFixture()
            val track = sampleTrack(durationMs = 40_000L)
            fixture.db.playHistoryQueries.insertPlay(
                track_id = track.id,
                title = track.title,
                artist = track.artist,
                album = track.album,
                duration_ms = track.durationMs,
                artwork_url = track.artworkUrl,
                source_id = track.sourceId,
                played_at = 1_000L,
            )
            fixture.recorder.onTrackStarted(track, offline = false)
            repeat(5) {
                fixture.recorder.onPlaybackState(PlaybackState(currentTrack = track, isPlaying = true))
                fixture.clock.advanceBy(4.seconds)
            }
            fixture.recorder.onTrackCompleted()
            fixture.recorder.onTrackStarted(track, offline = false)

            fixture.repo.clearAllHistory()

            assertNull(fixture.repo.getOpenEvent())
            assertTrue(fixture.allEvents().isEmpty())
            assertTrue(fixture.allSummaries().isEmpty())
            assertTrue(fixture.recentHistory().isEmpty())
        }

    @Test
    fun backgroundGenreResolverPopulatesEmptyTrackGenreBeforeFinalization() =
        runTest {
            val fixture =
                createFixture(
                    genreResolver = { "Hip-Hop/Rap" },
                    enrichmentScope = backgroundScope,
                )
            val track = sampleTrack(genres = emptyList())
            fixture.recorder.onTrackStarted(track, offline = false)
            fixture.recorder.awaitGenreEnrichment()
            fixture.recorder.onTrackCompleted()

            val event = fixture.allEvents().single()
            assertEquals("Hip-Hop/Rap", event.genre)
        }

    @Test
    fun attributesMultiArtistCollaborationsToPrimaryArtist() =
        runTest {
            val fixture = createFixture()
            val collab = sampleTrack(id = "t1").copy(artist = "Kendrick Lamar, SZA")
            val staleTrailing = sampleTrack(id = "t2").copy(artist = "Kanye West y")

            fixture.recorder.onTrackStarted(collab, offline = false)
            fixture.recorder.onTrackCompleted()
            fixture.recorder.onTrackStarted(staleTrailing, offline = false)
            fixture.recorder.onTrackCompleted()

            val events = fixture.allEvents()
            assertEquals("kendrick lamar", events[0].artist_id)
            assertEquals("Kendrick Lamar", events[0].artist_name)
            assertEquals("kanye west", events[1].artist_id)
            assertEquals("Kanye West", events[1].artist_name)
        }

    @Test
    fun structuredArtistsPreserveCommaNamesLikeTylerTheCreator() =
        runTest {
            val fixture = createFixture()
            val tylerSolo =
                sampleTrack(id = "t-tyler-1").copy(
                    artist = "Tyler, The Creator",
                    artists = listOf("Tyler, The Creator"),
                )
            val tylerCollab =
                sampleTrack(id = "t-tyler-2").copy(
                    artist = "Tyler, The Creator, Kali Uchis",
                    artists = listOf("Tyler, The Creator", "Kali Uchis"),
                )

            fixture.recorder.onTrackStarted(tylerSolo, offline = false)
            fixture.recorder.onTrackCompleted()
            fixture.recorder.onTrackStarted(tylerCollab, offline = false)
            fixture.recorder.onTrackCompleted()

            val events = fixture.allEvents()
            assertEquals("tyler, the creator", events[0].artist_id)
            assertEquals("Tyler, The Creator", events[0].artist_name)
            assertEquals("tyler, the creator", events[1].artist_id)
            assertEquals("Tyler, The Creator", events[1].artist_name)
        }
}
