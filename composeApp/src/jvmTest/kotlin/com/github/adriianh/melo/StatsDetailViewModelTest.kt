package com.github.adriianh.melo

import com.github.adriianh.core.domain.model.AlbumStatsDetail
import com.github.adriianh.core.domain.model.ArtistStatsDetail
import com.github.adriianh.core.domain.model.CurrentStatsDate
import com.github.adriianh.core.domain.model.PlaylistStatsDetail
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.SongStatsDetail
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.StreakStat
import com.github.adriianh.core.domain.usecase.stats.GetAlbumStatsDetailUseCase
import com.github.adriianh.core.domain.usecase.stats.GetArtistStatsDetailUseCase
import com.github.adriianh.core.domain.usecase.stats.GetPlaylistStatsDetailUseCase
import com.github.adriianh.core.domain.usecase.stats.GetSongStatsDetailUseCase
import com.github.adriianh.melo.ui.stats.detail.StatsDetailContent
import com.github.adriianh.melo.ui.stats.detail.StatsDetailViewModel
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class StatsDetailViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val fixedDate = CurrentStatsDate(year = 2026, monthNumber = 10, dayOfMonth = 20)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadsSongAlbumArtistAndPlaylistDetails() =
        runTest {
            val songUseCase = mockk<GetSongStatsDetailUseCase>()
            val albumUseCase = mockk<GetAlbumStatsDetailUseCase>()
            val artistUseCase = mockk<GetArtistStatsDetailUseCase>(relaxed = true)
            val playlistUseCase = mockk<GetPlaylistStatsDetailUseCase>()

            coEvery { songUseCase.invoke("t1", any()) } returns
                SongStatsDetail(
                    trackId = "t1",
                    title = "Humo azul",
                    artistId = "costa norte",
                    artistName = "Costa Norte",
                    albumId = "costa norte::humo azul",
                    albumTitle = "Humo azul",
                    artworkUrl = null,
                    period = StatsPeriod.Year(2026),
                    playCount = 218,
                    totalMs = 53_520_000L,
                    firstPlayedUtc = 1_700_000_000_000L,
                    lastPlayedUtc = 1_710_000_000_000L,
                    recordDay = null,
                    completionRate = 0.91f,
                    timeByMonth = emptyList(),
                    hourlyDistribution = emptyList(),
                    peakHour = 23,
                    sources = emptyList(),
                )
            coEvery { albumUseCase.invoke("al1", any(), any()) } returns
                AlbumStatsDetail(
                    albumId = "al1",
                    title = "Marea",
                    artistName = "Costa Norte",
                    artworkUrl = null,
                    period = StatsPeriod.Year(2026),
                    playCount = 90,
                    totalMs = 18_000_000L,
                    firstPlayedUtc = null,
                    lastPlayedUtc = null,
                    recordDay = null,
                    completionRate = 0.85f,
                    listenedTrackCount = 9,
                    totalAlbumTracks = 11,
                    timeByMonth = emptyList(),
                    hourlyDistribution = emptyList(),
                    peakHour = 21,
                    sources = emptyList(),
                    topTracks = emptyList(),
                )
            coEvery { artistUseCase.invoke("ar1", any(), any()) } returns
                ArtistStatsDetail(
                    artistId = "ar1",
                    artistName = "Costa Norte",
                    artworkUrl = null,
                    period = StatsPeriod.Year(2026),
                    playCount = 1126,
                    totalMs = 339_120_000L,
                    distinctTracksPlayed = 41,
                    libraryTrackCount = 58,
                    longestStreak = StreakStat(19, "2026-10-02", "2026-10-20"),
                    discoveryDateUtc = null,
                    firstTrackTitle = "Valle alto",
                    shareOfTotalTime = 0.12f,
                    recordDay = null,
                    timeByMonth = emptyList(),
                    hourlyDistribution = emptyList(),
                    peakHour = 22,
                    topTracks = emptyList(),
                    topAlbums = emptyList(),
                )
            coEvery { playlistUseCase.invoke("pl1", any(), any(), any()) } returns
                PlaylistStatsDetail(
                    playlistId = "pl1",
                    playlistName = "Road trip",
                    artworkUrl = null,
                    isDeleted = false,
                    isLocalEditable = false,
                    period = StatsPeriod.Year(2026),
                    playCount = 842,
                    totalMs = 204_000_000L,
                    shareOfTotalTime = 0.06f,
                    lastPlayedUtc = null,
                    distinctTracksPlayed = 87,
                    totalPlaylistTracks = 118,
                    coverageFraction = 0.74f,
                    peakWeekdays = listOf(5, 6),
                    topTracks = emptyList(),
                    neverListenedTracks = emptyList(),
                )

            val vm =
                StatsDetailViewModel(
                    getSongStatsDetailUseCase = songUseCase,
                    getAlbumStatsDetailUseCase = albumUseCase,
                    getArtistStatsDetailUseCase = artistUseCase,
                    getPlaylistStatsDetailUseCase = playlistUseCase,
                    dateProvider = { fixedDate },
                )

            vm.load(RankingTab.SONGS, "t1", "Humo azul")
            advanceUntilIdle()
            val songContent = assertIs<StatsDetailContent.Song>(vm.uiState.value.content)
            assertEquals(218, songContent.detail.playCount)

            vm.load(RankingTab.ALBUMS, "al1", "Marea")
            advanceUntilIdle()
            val albumContent = assertIs<StatsDetailContent.Album>(vm.uiState.value.content)
            assertEquals(9, albumContent.detail.listenedTrackCount)

            vm.load(RankingTab.ARTISTS, "ar1", "Costa Norte")
            advanceUntilIdle()
            val artistContent = assertIs<StatsDetailContent.Artist>(vm.uiState.value.content)
            assertEquals(19, artistContent.detail.longestStreak.days)

            vm.load(RankingTab.PLAYLISTS, "pl1", "Road trip")
            advanceUntilIdle()
            val playlistContent = assertIs<StatsDetailContent.Playlist>(vm.uiState.value.content)
            assertFalse(playlistContent.detail.isLocalEditable)
        }
}
