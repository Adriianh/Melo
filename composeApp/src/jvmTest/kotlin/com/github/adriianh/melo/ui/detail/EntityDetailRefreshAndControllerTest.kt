package com.github.adriianh.melo.ui.detail

import com.github.adriianh.core.domain.cache.EntityCache
import com.github.adriianh.core.domain.manager.DownloadManager
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.core.domain.repository.OfflineRepository
import com.github.adriianh.core.domain.usecase.library.GetPlaylistTracksUseCase
import com.github.adriianh.core.domain.usecase.library.ToggleLikeAlbumUseCase
import com.github.adriianh.core.domain.usecase.library.ToggleLikePlaylistUseCase
import com.github.adriianh.core.domain.usecase.search.GetEntityDetailsUseCase
import com.github.adriianh.core.domain.usecase.settings.GetSettingsUseCase
import com.github.adriianh.melo.shortcuts.RefreshController
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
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
class EntityDetailRefreshAndControllerTest {
    private val testDispatcher = StandardTestDispatcher()

    private val getEntityDetailsUseCase = mockk<GetEntityDetailsUseCase>(relaxed = true)
    private val toggleLikeAlbumUseCase = mockk<ToggleLikeAlbumUseCase>(relaxed = true)
    private val toggleLikePlaylistUseCase = mockk<ToggleLikePlaylistUseCase>(relaxed = true)
    private val downloadManager = mockk<DownloadManager>(relaxed = true)
    private val offlineRepository = mockk<OfflineRepository>(relaxed = true)
    private val getSettingsUseCase = mockk<GetSettingsUseCase>(relaxed = true)
    private val entityCache = mockk<EntityCache>(relaxed = true)
    private val getPlaylistTracksUseCase = mockk<GetPlaylistTracksUseCase>(relaxed = true)

    private val settingsFlow = MutableStateFlow(Settings())

    private val sampleTrack =
        Track(
            id = "t1",
            title = "Track 1",
            artist = "Artist 1",
            album = "Album 1",
            durationMs = 180_000L,
            genres = emptyList(),
            artworkUrl = null,
            sourceId = "t1",
        )

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { getSettingsUseCase() } returns settingsFlow
        every { downloadManager.activeDownloads } returns MutableStateFlow(emptyMap())
        every { offlineRepository.getOfflineTracksFlow() } returns MutableStateFlow(emptyList())
        coEvery { offlineRepository.getOfflineTracks() } returns emptyList()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `refresh forces remote fetch bypassing cache and updates state`() =
        runTest {
            val cachedAlbum =
                SearchResult.Album(
                    id = "MPREb_123",
                    title = "Old Title",
                    author = "Artist 1",
                    year = "2024",
                    artworkUrl = null,
                    songs = listOf(sampleTrack),
                )
            val refreshedAlbum =
                cachedAlbum.copy(
                    title = "Fresh Title",
                    songs = listOf(sampleTrack, sampleTrack.copy(id = "t2", title = "Track 2")),
                )

            every { entityCache.getSync("MPREb_123") } returns cachedAlbum
            coEvery { getEntityDetailsUseCase(any()) } returnsMany listOf(cachedAlbum, refreshedAlbum)

            val viewModel =
                EntityDetailViewModel(
                    getEntityDetailsUseCase = getEntityDetailsUseCase,
                    toggleLikeAlbumUseCase = toggleLikeAlbumUseCase,
                    toggleLikePlaylistUseCase = toggleLikePlaylistUseCase,
                    downloadManager = downloadManager,
                    offlineRepository = offlineRepository,
                    getSettingsUseCase = getSettingsUseCase,
                    entityCache = entityCache,
                    ioDispatcher = testDispatcher,
                )

            viewModel.loadAlbum("MPREb_123")
            advanceUntilIdle()
            assertEquals("Old Title", (viewModel.uiState.value.entity as? SearchResult.Album)?.title)

            viewModel.refresh()
            advanceUntilIdle()

            val updated = viewModel.uiState.value.entity as? SearchResult.Album
            assertEquals("Fresh Title", updated?.title)
            assertEquals(2, updated?.songs?.size)
            assertFalse(viewModel.uiState.value.isRefreshing)
            coVerify(exactly = 2) { getEntityDetailsUseCase(any()) }
            coVerify { entityCache.save(refreshedAlbum) }
        }

    @Test
    fun `refresh is ignored for local playlists`() =
        runTest {
            every { getPlaylistTracksUseCase(42L) } returns flowOf(listOf(sampleTrack))

            val viewModel =
                EntityDetailViewModel(
                    getEntityDetailsUseCase = getEntityDetailsUseCase,
                    toggleLikeAlbumUseCase = toggleLikeAlbumUseCase,
                    toggleLikePlaylistUseCase = toggleLikePlaylistUseCase,
                    downloadManager = downloadManager,
                    offlineRepository = offlineRepository,
                    getSettingsUseCase = getSettingsUseCase,
                    getPlaylistTracksUseCase = getPlaylistTracksUseCase,
                    ioDispatcher = testDispatcher,
                )

            viewModel.loadPlaylist("local:42", initialTitle = "My Local Playlist")
            advanceUntilIdle()

            viewModel.refresh()
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isRefreshing)
            coVerify(exactly = 0) { getEntityDetailsUseCase(any()) }
        }

    @Test
    fun `RefreshController invokes top-most registered target in LIFO order`() {
        val controller = RefreshController()
        assertFalse(controller.hasActiveTarget)
        assertFalse(controller.triggerRefresh())

        var firstCount = 0
        var secondCount = 0
        val token1 = controller.register { firstCount++ }
        val token2 = controller.register { secondCount++ }

        assertTrue(controller.hasActiveTarget)
        assertTrue(controller.triggerRefresh())
        assertEquals(0, firstCount)
        assertEquals(1, secondCount)

        controller.unregister(token2)
        assertTrue(controller.triggerRefresh())
        assertEquals(1, firstCount)

        controller.unregister(token1)
        assertFalse(controller.hasActiveTarget)
        assertFalse(controller.triggerRefresh())
    }
}
