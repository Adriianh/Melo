package com.github.adriianh.data.recommendation

import com.github.adriianh.core.domain.model.HistoryEntry
import com.github.adriianh.core.domain.model.SuggestionSeed
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.repository.FavoritesRepository
import com.github.adriianh.core.domain.repository.HistoryRepository
import com.github.adriianh.core.domain.repository.MusicRepository
import com.github.adriianh.core.domain.repository.OfflineRepository
import com.github.adriianh.core.domain.repository.PlaylistRepository
import com.github.adriianh.core.domain.repository.StatsRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DefaultSuggestionProviderTest {
    private val playlistRepo = mockk<PlaylistRepository>(relaxed = true)
    private val favoritesRepo = mockk<FavoritesRepository>(relaxed = true)
    private val statsRepo = mockk<StatsRepository>(relaxed = true)
    private val historyRepo = mockk<HistoryRepository>(relaxed = true)
    private val offlineRepo = mockk<OfflineRepository>(relaxed = true)
    private val musicRepo = mockk<MusicRepository>(relaxed = true)

    private fun track(
        id: String,
        title: String = "Song $id",
        artist: String = "Artist $id",
        genres: List<String> = emptyList(),
    ) = Track(
        id = id,
        title = title,
        artist = artist,
        album = "Album",
        durationMs = 200_000L,
        genres = genres,
        artworkUrl = null,
        sourceId = id,
    )

    private fun createProvider() =
        DefaultSuggestionProvider(
            playlistRepository = playlistRepo,
            favoritesRepository = favoritesRepo,
            statsRepository = statsRepo,
            historyRepository = historyRepo,
            offlineRepository = offlineRepo,
            musicRepository = musicRepo,
        )

    @Test
    fun `excludes tracks already in playlist and dismissed tracks for that playlist`() =
        runTest {
            val inPlaylist = track("t1", title = "Existing", artist = "Band A")
            val dismissed = track("t2", title = "Dismissed", artist = "Band B")
            val valid = track("t3", title = "Fresh", artist = "Band C")

            every { favoritesRepo.getFavorites() } returns flowOf(listOf(inPlaylist, dismissed, valid))
            every { historyRepo.getRecentTracks(any()) } returns flowOf(emptyList())
            coEvery { offlineRepo.getOfflineTracks() } returns emptyList()
            coEvery { playlistRepo.getDismissedSuggestionIds("local:1") } returns setOf("t2")
            coEvery { playlistRepo.getDismissedSuggestionIds("local:2") } returns emptySet()

            val provider = createProvider()
            val pl1 =
                provider.suggest(
                    playlistId = "local:1",
                    seed = SuggestionSeed.LIKES,
                    limit = 5,
                    seedTracks = listOf(inPlaylist),
                )
            val pl2 =
                provider.suggest(
                    playlistId = "local:2",
                    seed = SuggestionSeed.LIKES,
                    limit = 5,
                    seedTracks = emptyList(),
                )

            assertEquals(listOf("t3"), pl1.map { it.track.id })
            assertEquals(listOf("t1", "t2", "t3"), pl2.map { it.track.id })
        }

    @Test
    fun `prioritizes local library before online and marks online results`() =
        runTest {
            val localTrack = track("loc1", title = "Local Hit", artist = "Indie Artist", genres = listOf("Indie"))
            val onlineTrack = track("on1", title = "Online Gem", artist = "Remote Artist")

            every { favoritesRepo.getFavorites() } returns flowOf(listOf(localTrack))
            every { historyRepo.getRecentTracks(any()) } returns flowOf(emptyList())
            coEvery { offlineRepo.getOfflineTracks() } returns emptyList()
            coEvery { playlistRepo.getDismissedSuggestionIds("local:1") } returns emptySet()
            coEvery { musicRepo.search(any()) } returns listOf(onlineTrack)

            val provider = createProvider()
            val results =
                provider.suggest(
                    playlistId = "local:1",
                    seed = SuggestionSeed.TAGS,
                    limit = 5,
                    playlistTags = listOf("genre_indie"),
                )

            assertEquals(2, results.size)
            assertEquals("loc1", results[0].track.id)
            assertFalse(results[0].isOnline)
            assertEquals("on1", results[1].track.id)
            assertTrue(results[1].isOnline)
        }

    @Test
    fun `refresh advances to next batch and invalidate clears cache`() =
        runTest {
            val likes = (1..8).map { track("t$it") }
            every { favoritesRepo.getFavorites() } returns flowOf(likes)
            every { historyRepo.getRecentTracks(any()) } returns
                flowOf(emptyList<HistoryEntry>())
            coEvery { offlineRepo.getOfflineTracks() } returns emptyList()
            coEvery { playlistRepo.getDismissedSuggestionIds("local:1") } returns emptySet()

            val provider = createProvider()
            val batch1 = provider.suggest(playlistId = "local:1", seed = SuggestionSeed.LIKES, limit = 3, refresh = false)
            val batch2 = provider.suggest(playlistId = "local:1", seed = SuggestionSeed.LIKES, limit = 3, refresh = true)

            assertEquals(listOf("t1", "t2", "t3"), batch1.map { it.track.id })
            assertEquals(listOf("t4", "t5", "t6"), batch2.map { it.track.id })

            provider.invalidate("local:1")
            val afterInvalidate =
                provider.suggest(
                    playlistId = "local:1",
                    seed = SuggestionSeed.LIKES,
                    limit = 3,
                    refresh = false,
                    seedTracks = listOf(track("t1")),
                )
            assertEquals(listOf("t2", "t3", "t4"), afterInvalidate.map { it.track.id })
        }
}
