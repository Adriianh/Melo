package com.github.adriianh.melo

import com.github.adriianh.core.domain.model.SyncedLine
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.TrackLyrics
import com.github.adriianh.core.domain.player.PlaybackManager
import com.github.adriianh.core.domain.player.PlaybackState
import com.github.adriianh.core.domain.player.QueueState
import com.github.adriianh.core.domain.player.RepeatMode
import com.github.adriianh.core.domain.provider.MusicProvider
import com.github.adriianh.core.domain.usecase.library.AddFavoriteUseCase
import com.github.adriianh.core.domain.usecase.library.GetFavoritesUseCase
import com.github.adriianh.core.domain.usecase.library.GetLikedSongsUseCase
import com.github.adriianh.core.domain.usecase.library.RemoveFavoriteUseCase
import com.github.adriianh.core.domain.usecase.library.ToggleLikeTrackUseCase
import com.github.adriianh.core.domain.usecase.lyrics.GetTrackLyricsUseCase
import com.github.adriianh.core.domain.usecase.lyrics.TranslateLyricsUseCase
import com.github.adriianh.core.domain.usecase.playback.RecordPlayUseCase
import com.github.adriianh.melo.ui.player.PlayerViewModel
import com.github.adriianh.melo.util.AccentColorExtractor
import io.ktor.client.HttpClient
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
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
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val playbackManager = mockk<PlaybackManager>(relaxed = true)
    private val playbackFlow = MutableStateFlow(PlaybackState())
    private val queueFlow = MutableStateFlow(QueueState())
    private val volumeFlow = MutableStateFlow(1f)
    private val httpClient = mockk<HttpClient>(relaxed = true)
    private val toggleLikeTrackUseCase = mockk<ToggleLikeTrackUseCase>(relaxed = true)
    private val recordPlayUseCase = mockk<RecordPlayUseCase>(relaxed = true)
    private val musicProvider = mockk<MusicProvider>(relaxed = true)
    private val getTrackLyricsUseCase = mockk<GetTrackLyricsUseCase>(relaxed = true)
    private val translateLyricsUseCase = mockk<TranslateLyricsUseCase>(relaxed = true)

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { playbackManager.playbackState } returns playbackFlow
        every { playbackManager.queueState } returns queueFlow
        every { playbackManager.volume } returns volumeFlow
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createVm() =
        PlayerViewModel(
            playbackManager,
            httpClient,
            toggleLikeTrackUseCase,
            recordPlayUseCase,
            musicProvider,
            getTrackLyricsUseCase,
            translateLyricsUseCase,
        )

    @Test
    fun `playbackState delegates to manager`() =
        runTest {
            val track = Track("t1", "Song", "Artist", "Album", 180_000, emptyList(), null, null)
            playbackFlow.value = PlaybackState(currentTrack = track, isPlaying = true)

            val vm = createVm()

            assertEquals(track, vm.playbackState.value.currentTrack)
            assertTrue(vm.playbackState.value.isPlaying)
        }

    @Test
    fun `stableUiState and progressState map playback correctly`() =
        runTest {
            val track =
                Track("t1", "Song Title", "Artist Name", "Album", 240_000, emptyList(), null, null)
            playbackFlow.value =
                PlaybackState(
                    currentTrack = track,
                    isPlaying = true,
                    progressMs = 60_000,
                    durationMs = 240_000,
                )

            val vm = createVm()
            backgroundScope.launch { vm.stableUiState.collect {} }
            backgroundScope.launch { vm.progressState.collect {} }
            advanceUntilIdle()

            val ui = vm.stableUiState.value
            val progress = vm.progressState.value
            assertEquals("Song Title", ui.title)
            assertEquals("Artist Name", ui.artist)
            assertTrue(ui.isPlaying)
            assertTrue(progress.elapsedLabel.contains(":"))
            assertTrue(progress.remainingLabel.contains(":"))
        }

    @Test
    fun `progressState computes progress fraction`() =
        runTest {
            playbackFlow.value =
                PlaybackState(
                    currentTrack = Track("t1", "S", "A", "B", 200_000, emptyList(), null, null),
                    progressMs = 100_000,
                    durationMs = 200_000,
                )

            val vm = createVm()
            backgroundScope.launch { vm.progressState.collect {} }
            advanceUntilIdle()

            assertEquals(0.5f, vm.progressState.value.progressFraction, 0.01f)
        }

    @Test
    fun `activeLyricIndex updates independently of stableUiState`() =
        runTest {
            val track = Track("t1", "Song", "Artist", "Album", 180_000, emptyList(), null, null)
            coEvery { getTrackLyricsUseCase("Artist", "Song") } returns
                TrackLyrics(
                    syncedLyrics =
                        listOf(
                            SyncedLine(timeMs = 0L, text = "Line 1"),
                            SyncedLine(timeMs = 10_000L, text = "Line 2"),
                        ),
                    hasSync = true,
                )
            playbackFlow.value = PlaybackState(currentTrack = track, isPlaying = true, progressMs = 1_000L)

            val vm = createVm()
            val stableEmissions = mutableListOf<com.github.adriianh.melo.util.PlayerUiState>()
            backgroundScope.launch { vm.stableUiState.collect { stableEmissions.add(it) } }
            backgroundScope.launch { vm.activeLyricIndex.collect {} }
            advanceUntilIdle()

            assertEquals(0, vm.activeLyricIndex.value)
            val stableCountBeforeProgress = stableEmissions.size

            playbackFlow.value = playbackFlow.value.copy(progressMs = 12_000L)
            advanceUntilIdle()

            assertEquals(1, vm.activeLyricIndex.value)
            assertEquals(stableCountBeforeProgress, stableEmissions.size)
        }

    @Test
    fun `stableUiState has empty when no track`() =
        runTest {
            val vm = createVm()
            backgroundScope.launch { vm.stableUiState.collect {} }
            advanceUntilIdle()

            assertFalse(vm.stableUiState.value.hasTrack)
            assertEquals("", vm.stableUiState.value.title)
        }

    @Test
    fun `stableUiState uses fallback accent when no artwork`() =
        runTest {
            playbackFlow.value =
                PlaybackState(
                    currentTrack = Track("t1", "S", "A", "B", 200_000, emptyList(), null, null),
                )

            val vm = createVm()
            backgroundScope.launch { vm.stableUiState.collect {} }
            advanceUntilIdle()

            assertEquals(AccentColorExtractor.fallback.dominant, vm.stableUiState.value.accentColor)
        }

    @Test
    fun `stableUiState reflects queue shuffle and repeat`() =
        runTest {
            queueFlow.value =
                QueueState(
                    tracks = listOf(mockk(relaxed = true)),
                    currentIndex = 0,
                    shuffleEnabled = true,
                    repeatMode = RepeatMode.ALL,
                )

            val vm = createVm()
            backgroundScope.launch { vm.stableUiState.collect {} }
            advanceUntilIdle()

            assertTrue(vm.stableUiState.value.shuffleEnabled)
            assertEquals(RepeatMode.ALL, vm.stableUiState.value.repeatMode)
        }

    @Test
    fun `togglePlayPause calls manager`() {
        createVm().togglePlayPause()
        verify { playbackManager.togglePlayPause() }
    }

    @Test
    fun `seekTo calls manager with position`() {
        createVm().seekTo(45_000L)
        verify { playbackManager.seekTo(45_000L) }
    }

    @Test
    fun `playNext calls manager`() {
        createVm().playNext()
        verify { playbackManager.playNext() }
    }

    @Test
    fun `playPrevious calls manager`() {
        createVm().playPrevious()
        verify { playbackManager.playPrevious() }
    }

    @Test
    fun `toggleShuffle calls manager`() {
        createVm().toggleShuffle()
        verify { playbackManager.toggleShuffle() }
    }

    @Test
    fun `toggleRepeat calls manager`() {
        createVm().toggleRepeat()
        verify { playbackManager.toggleRepeat() }
    }

    @Test
    fun `setVolume calls manager`() {
        createVm().setVolume(0.5f)
        verify { playbackManager.setVolume(0.5f) }
    }

    @Test
    fun `toggleMute calls manager`() {
        createVm().toggleMute()
        verify { playbackManager.toggleMute() }
    }

    @Test
    fun `isFavorite reflects liked songs from use case`() =
        runTest {
            val track = Track("piped:v1", "Song", "Artist", "Album", 180_000, emptyList(), null, "v1")
            playbackFlow.value = PlaybackState(currentTrack = track, isPlaying = true)

            val getLikedSongsUseCase = mockk<GetLikedSongsUseCase>()
            coEvery { getLikedSongsUseCase() } returns Result.success(listOf(track))

            val vm =
                PlayerViewModel(
                    playbackManager,
                    httpClient,
                    toggleLikeTrackUseCase,
                    recordPlayUseCase,
                    musicProvider,
                    getTrackLyricsUseCase,
                    translateLyricsUseCase,
                    getLikedSongsUseCase = getLikedSongsUseCase,
                )
            backgroundScope.launch { vm.stableUiState.collect {} }
            advanceUntilIdle()

            assertTrue(vm.stableUiState.value.isFavorite)
        }

    @Test
    fun `toggleFavorite toggles state and invokes use case`() =
        runTest {
            val track = Track("piped:v1", "Song", "Artist", "Album", 180_000, emptyList(), null, "v1")
            playbackFlow.value = PlaybackState(currentTrack = track, isPlaying = true)
            coEvery { toggleLikeTrackUseCase("v1", true) } returns Result.success(Unit)

            val vm = createVm()
            backgroundScope.launch { vm.stableUiState.collect {} }
            advanceUntilIdle()
            assertFalse(vm.stableUiState.value.isFavorite)

            vm.toggleFavorite()
            advanceUntilIdle()

            assertTrue(vm.stableUiState.value.isFavorite)
            coVerify { toggleLikeTrackUseCase("v1", true) }
        }

    @Test
    fun `playing a track loads artist details directly without calling searchArtists`() =
        runTest {
            val track =
                Track(
                    id = "piped:v1",
                    title = "Sign of the Times",
                    artist = "Harry Styles",
                    album = "Harry Styles",
                    durationMs = 340_000,
                    genres = emptyList(),
                    artworkUrl = null,
                    sourceId = "v1",
                )
            val expectedArtist =
                com.github.adriianh.core.domain.model.search.SearchResult.Artist(
                    id = "UC-artist-id",
                    name = "Harry Styles",
                    artworkUrl = null,
                    description = "English singer",
                )
            coEvery { musicProvider.getArtistDetails("Harry Styles") } returns expectedArtist
            playbackFlow.value = PlaybackState(currentTrack = track, isPlaying = true)

            val vm = createVm()
            advanceUntilIdle()

            assertEquals(expectedArtist, vm.artistDetails.value)
            coVerify(exactly = 1) { musicProvider.getArtistDetails("Harry Styles") }
            coVerify(exactly = 0) { musicProvider.searchArtists(any()) }
        }

    @Test
    fun `isFavorite reflects local favorites and toggleFavorite persists local track without remote call`() =
        runTest {
            val localTrack =
                Track(
                    id = "local:/music/local_track.mp3",
                    title = "Local Song",
                    artist = "Local Artist",
                    album = "Local Album",
                    durationMs = 180_000L,
                    genres = emptyList(),
                    artworkUrl = null,
                    sourceId = null,
                )
            val favoritesFlow = MutableStateFlow(listOf(localTrack))
            val getFavoritesUseCase = mockk<GetFavoritesUseCase>()
            val addFavoriteUseCase = mockk<AddFavoriteUseCase>(relaxed = true)
            val removeFavoriteUseCase = mockk<RemoveFavoriteUseCase>(relaxed = true)
            every { getFavoritesUseCase() } returns favoritesFlow
            playbackFlow.value = PlaybackState(currentTrack = localTrack, isPlaying = true)

            val vm =
                PlayerViewModel(
                    manager = playbackManager,
                    httpClient = httpClient,
                    toggleLikeTrackUseCase = toggleLikeTrackUseCase,
                    recordPlayUseCase = recordPlayUseCase,
                    musicProvider = musicProvider,
                    getTrackLyricsUseCase = getTrackLyricsUseCase,
                    translateLyricsUseCase = translateLyricsUseCase,
                    getFavoritesUseCase = getFavoritesUseCase,
                    addFavoriteUseCase = addFavoriteUseCase,
                    removeFavoriteUseCase = removeFavoriteUseCase,
                )
            backgroundScope.launch { vm.stableUiState.collect {} }
            advanceUntilIdle()

            assertTrue(vm.stableUiState.value.isFavorite)

            vm.toggleFavorite()
            advanceUntilIdle()

            assertFalse(vm.stableUiState.value.isFavorite)
            coVerify { removeFavoriteUseCase(localTrack.id) }
            coVerify(exactly = 0) { toggleLikeTrackUseCase(any(), any()) }

            vm.toggleFavorite()
            advanceUntilIdle()

            assertTrue(vm.stableUiState.value.isFavorite)
            coVerify { addFavoriteUseCase(localTrack) }
            coVerify(exactly = 0) { toggleLikeTrackUseCase(any(), any()) }
        }
}
