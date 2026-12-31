package com.github.adriianh.melo

import com.github.adriianh.core.domain.cache.HomeFeedCache
import com.github.adriianh.core.domain.model.DownloadStatus
import com.github.adriianh.core.domain.model.DownloadType
import com.github.adriianh.core.domain.model.HistoryEntry
import com.github.adriianh.core.domain.model.HomeFeed
import com.github.adriianh.core.domain.model.HomeFeedChip
import com.github.adriianh.core.domain.model.HomeSection
import com.github.adriianh.core.domain.model.HomeSectionType
import com.github.adriianh.core.domain.model.OfflineTrack
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.search.SearchPage
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.core.domain.network.NetworkMonitor
import com.github.adriianh.core.domain.usecase.offline.GetOfflineTracksUseCase
import com.github.adriianh.core.domain.usecase.offline.ScanLocalTracksUseCase
import com.github.adriianh.core.domain.usecase.playback.GetRecentTracksUseCase
import com.github.adriianh.core.domain.usecase.search.GetChartsUseCase
import com.github.adriianh.core.domain.usecase.search.GetExploreUseCase
import com.github.adriianh.core.domain.usecase.search.GetHomeUseCase
import com.github.adriianh.core.domain.usecase.search.GetTrendingUseCase
import com.github.adriianh.core.domain.usecase.search.SearchTracksUseCase
import com.github.adriianh.core.domain.usecase.settings.GetSettingsUseCase
import com.github.adriianh.melo.ui.home.HomeViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    private val getHomeUseCase = mockk<GetHomeUseCase>(relaxed = true)
    private val getExploreUseCase = mockk<GetExploreUseCase>(relaxed = true)
    private val getChartsUseCase = mockk<GetChartsUseCase>(relaxed = true)
    private val getTrendingUseCase = mockk<GetTrendingUseCase>(relaxed = true)
    private val searchTracksUseCase = mockk<SearchTracksUseCase>(relaxed = true)
    private val getSettingsUseCase = mockk<GetSettingsUseCase>(relaxed = true)
    private val getOfflineTracksUseCase = mockk<GetOfflineTracksUseCase>(relaxed = true)
    private val scanLocalTracksUseCase = mockk<ScanLocalTracksUseCase>(relaxed = true)
    private val getRecentTracksUseCase = mockk<GetRecentTracksUseCase>(relaxed = true)
    private val homeFeedCache = mockk<HomeFeedCache>(relaxed = true)

    private val settingsFlow = MutableStateFlow(Settings())

    private val sampleTrack =
        Track(
            id = "track_1",
            title = "Sample Song",
            artist = "Sample Artist",
            album = "Sample Album",
            durationMs = 210000L,
            genres = listOf("Pop"),
            artworkUrl = "https://example.com/art.jpg",
            sourceId = "s1",
        )

    private fun testTrack(
        id: String,
        title: String,
    ) = Track(
        id = id,
        title = title,
        artist = "Sample Artist",
        album = "Sample Album",
        durationMs = 210000L,
        genres = listOf("Pop"),
        artworkUrl = "https://example.com/art.jpg",
        sourceId = "s1",
    )

    private val sampleSection =
        HomeSection(
            title = "Quick Picks",
            type = HomeSectionType.SONGS,
            items = listOf(SearchResult.Song(sampleTrack)),
        )

    private val sampleCachedFeed =
        HomeFeed(
            chips = emptyList(),
            sections = listOf(sampleSection),
            continuation = null,
        )

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        every { getSettingsUseCase() } returns settingsFlow
        coEvery { getSettingsUseCase.getSnapshot() } returns Settings()
        coEvery { getExploreUseCase() } returns emptyList()
        coEvery { getChartsUseCase() } returns emptyList()
        coEvery { getTrendingUseCase() } returns emptyList()
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `when cache exists, ViewModel shows cached feed after coroutines advance`() =
        runTest {
            coEvery { homeFeedCache.get() } returns sampleCachedFeed
            coEvery { getHomeUseCase(any(), any()) } returns sampleCachedFeed

            val viewModel =
                HomeViewModel(
                    getHomeUseCase = getHomeUseCase,
                    getExploreUseCase = getExploreUseCase,
                    getChartsUseCase = getChartsUseCase,
                    getTrendingUseCase = getTrendingUseCase,
                    searchTracksUseCase = searchTracksUseCase,
                    getSettingsUseCase = getSettingsUseCase,
                    getOfflineTracksUseCase = getOfflineTracksUseCase,
                    scanLocalTracksUseCase = scanLocalTracksUseCase,
                    getRecentTracksUseCase = getRecentTracksUseCase,
                    homeFeedCache = homeFeedCache,
                    ioDispatcher = testDispatcher,
                )

            // Cache is now loaded asynchronously — initial state is still loading
            assertTrue(viewModel.uiState.value.isLoading)

            advanceUntilIdle()

            // After coroutines advance, cache is applied
            assertFalse(viewModel.uiState.value.isLoading)
            assertEquals(1, viewModel.uiState.value.sections.size)
            assertEquals(
                "Quick Picks",
                viewModel.uiState.value.sections
                    .first()
                    .title,
            )
        }

    @Test
    fun `when cache is empty, ViewModel shows loading and then displays fetched feed and saves to cache`() =
        runTest {
            coEvery { homeFeedCache.get() } returns null
            coEvery { getHomeUseCase(any(), any()) } returns sampleCachedFeed

            val viewModel =
                HomeViewModel(
                    getHomeUseCase = getHomeUseCase,
                    getExploreUseCase = getExploreUseCase,
                    getChartsUseCase = getChartsUseCase,
                    getTrendingUseCase = getTrendingUseCase,
                    searchTracksUseCase = searchTracksUseCase,
                    getSettingsUseCase = getSettingsUseCase,
                    getOfflineTracksUseCase = getOfflineTracksUseCase,
                    scanLocalTracksUseCase = scanLocalTracksUseCase,
                    getRecentTracksUseCase = getRecentTracksUseCase,
                    homeFeedCache = homeFeedCache,
                    ioDispatcher = testDispatcher,
                )

            // Initially loading because no cache
            assertTrue(viewModel.uiState.value.isLoading)

            advanceUntilIdle()

            // After fetch completes
            assertFalse(viewModel.uiState.value.isLoading)
            assertEquals(1, viewModel.uiState.value.sections.size)
            coVerify { homeFeedCache.save(any()) }
        }

    @Test
    fun `when fetch fails but cache was present, cached sections are preserved`() =
        runTest {
            coEvery { homeFeedCache.get() } returns sampleCachedFeed
            coEvery { getHomeUseCase(any(), any()) } throws RuntimeException("Network error")

            val viewModel =
                HomeViewModel(
                    getHomeUseCase = getHomeUseCase,
                    getExploreUseCase = getExploreUseCase,
                    getChartsUseCase = getChartsUseCase,
                    getTrendingUseCase = getTrendingUseCase,
                    searchTracksUseCase = searchTracksUseCase,
                    getSettingsUseCase = getSettingsUseCase,
                    getOfflineTracksUseCase = getOfflineTracksUseCase,
                    scanLocalTracksUseCase = scanLocalTracksUseCase,
                    getRecentTracksUseCase = getRecentTracksUseCase,
                    homeFeedCache = homeFeedCache,
                    ioDispatcher = testDispatcher,
                )

            advanceUntilIdle()

            // Does not wipe cached data
            assertFalse(viewModel.uiState.value.isLoading)
            assertEquals(1, viewModel.uiState.value.sections.size)
            assertEquals(
                "Quick Picks",
                viewModel.uiState.value.sections
                    .first()
                    .title,
            )
        }

    @Test
    fun `offline feed separates manual downloads and cached tracks into distinct sections`() =
        runTest {
            val manualTrack = testTrack("m1", "Manual Song")
            val cachedTrack = testTrack("c1", "Cached Song")
            val offlineList =
                listOf(
                    OfflineTrack(
                        track = manualTrack,
                        downloadStatus = DownloadStatus.COMPLETED,
                        downloadType = DownloadType.MANUAL,
                    ),
                    OfflineTrack(
                        track = cachedTrack,
                        downloadStatus = DownloadStatus.COMPLETED,
                        downloadType = DownloadType.CACHE,
                    ),
                )
            coEvery { getOfflineTracksUseCase() } returns MutableStateFlow(offlineList)
            coEvery { scanLocalTracksUseCase() } returns emptyList()
            coEvery { getRecentTracksUseCase(any()) } returns MutableStateFlow(emptyList())

            settingsFlow.value = Settings(offlineMode = true)

            val viewModel =
                HomeViewModel(
                    getHomeUseCase = getHomeUseCase,
                    getExploreUseCase = getExploreUseCase,
                    getChartsUseCase = getChartsUseCase,
                    getTrendingUseCase = getTrendingUseCase,
                    searchTracksUseCase = searchTracksUseCase,
                    getSettingsUseCase = getSettingsUseCase,
                    getOfflineTracksUseCase = getOfflineTracksUseCase,
                    scanLocalTracksUseCase = scanLocalTracksUseCase,
                    getRecentTracksUseCase = getRecentTracksUseCase,
                    homeFeedCache = homeFeedCache,
                    ioDispatcher = testDispatcher,
                )

            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.isOfflineFeed)
            val sections = viewModel.uiState.value.sections
            assertEquals(2, sections.size)
            assertEquals("Tus descargas", sections[0].title)
            assertEquals("Manual Song", (sections[0].items.first() as SearchResult.Song).track.title)
            assertEquals("Música en caché", sections[1].title)
            assertEquals("Cached Song", (sections[1].items.first() as SearchResult.Song).track.title)
        }

    @Test
    fun `offline feed filters recent tracks to only those available offline`() =
        runTest {
            val offlineTrack = testTrack("offline1", "Offline Song")
            val onlineOnlyTrack = testTrack("online1", "Online Only Song")

            val offlineList =
                listOf(
                    OfflineTrack(
                        track = offlineTrack,
                        downloadStatus = DownloadStatus.COMPLETED,
                        downloadType = DownloadType.MANUAL,
                    ),
                )
            val recentList =
                listOf(
                    HistoryEntry(track = onlineOnlyTrack, playedAt = 1000L),
                    HistoryEntry(track = offlineTrack, playedAt = 2000L),
                )

            coEvery { getOfflineTracksUseCase() } returns MutableStateFlow(offlineList)
            coEvery { scanLocalTracksUseCase() } returns emptyList()
            coEvery { getRecentTracksUseCase(any()) } returns MutableStateFlow(recentList)

            settingsFlow.value = Settings(offlineMode = true)

            val viewModel =
                HomeViewModel(
                    getHomeUseCase = getHomeUseCase,
                    getExploreUseCase = getExploreUseCase,
                    getChartsUseCase = getChartsUseCase,
                    getTrendingUseCase = getTrendingUseCase,
                    searchTracksUseCase = searchTracksUseCase,
                    getSettingsUseCase = getSettingsUseCase,
                    getOfflineTracksUseCase = getOfflineTracksUseCase,
                    scanLocalTracksUseCase = scanLocalTracksUseCase,
                    getRecentTracksUseCase = getRecentTracksUseCase,
                    homeFeedCache = homeFeedCache,
                    ioDispatcher = testDispatcher,
                )

            advanceUntilIdle()

            val recentSection =
                viewModel.uiState.value.sections
                    .firstOrNull { it.title == "Escuchado recientemente" }
            assertTrue(recentSection != null)
            assertEquals(1, recentSection.items.size)
            assertEquals("offline1", (recentSection.items.first() as SearchResult.Song).track.id)
        }

    @Test
    fun `when networkMonitor reports offline, ViewModel automatically switches to offline feed`() =
        runTest {
            val onlineState = MutableStateFlow(true)
            val networkMonitor =
                mockk<NetworkMonitor> {
                    every { isOnline } returns onlineState
                }
            coEvery { homeFeedCache.get() } returns sampleCachedFeed
            coEvery { getHomeUseCase(any(), any()) } returns sampleCachedFeed
            coEvery { getOfflineTracksUseCase() } returns MutableStateFlow(emptyList())

            val viewModel =
                HomeViewModel(
                    getHomeUseCase = getHomeUseCase,
                    getExploreUseCase = getExploreUseCase,
                    getChartsUseCase = getChartsUseCase,
                    getTrendingUseCase = getTrendingUseCase,
                    searchTracksUseCase = searchTracksUseCase,
                    getSettingsUseCase = getSettingsUseCase,
                    getOfflineTracksUseCase = getOfflineTracksUseCase,
                    scanLocalTracksUseCase = scanLocalTracksUseCase,
                    getRecentTracksUseCase = getRecentTracksUseCase,
                    homeFeedCache = homeFeedCache,
                    networkMonitor = networkMonitor,
                    ioDispatcher = testDispatcher,
                )

            advanceUntilIdle()
            assertFalse(viewModel.uiState.value.isOfflineFeed)

            onlineState.value = false
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.isOfflineFeed)
        }

    @Test
    fun `when sessionCookies change, ViewModel clears cache and reloads feed`() =
        runTest {
            coEvery { homeFeedCache.get() } returns sampleCachedFeed
            coEvery { getHomeUseCase(any(), any()) } returns sampleCachedFeed

            val viewModel =
                HomeViewModel(
                    getHomeUseCase = getHomeUseCase,
                    getExploreUseCase = getExploreUseCase,
                    getChartsUseCase = getChartsUseCase,
                    getTrendingUseCase = getTrendingUseCase,
                    searchTracksUseCase = searchTracksUseCase,
                    getSettingsUseCase = getSettingsUseCase,
                    getOfflineTracksUseCase = getOfflineTracksUseCase,
                    scanLocalTracksUseCase = scanLocalTracksUseCase,
                    getRecentTracksUseCase = getRecentTracksUseCase,
                    homeFeedCache = homeFeedCache,
                    ioDispatcher = testDispatcher,
                )

            advanceUntilIdle()

            settingsFlow.value = Settings(sessionCookies = "SAPISID=auth_token")
            advanceUntilIdle()

            coVerify { homeFeedCache.clear() }
            coVerify(atLeast = 2) { getHomeUseCase(any(), any()) }
        }

    @Test
    fun `when accountPageId changes, ViewModel clears cache and reloads feed`() =
        runTest {
            val initial = Settings(sessionCookies = "SAPISID=auth_token", accountPageId = null)
            settingsFlow.value = initial
            coEvery { getSettingsUseCase.getSnapshot() } returns initial
            coEvery { homeFeedCache.get() } returns sampleCachedFeed
            coEvery { getHomeUseCase(any(), any()) } returns sampleCachedFeed

            val viewModel =
                HomeViewModel(
                    getHomeUseCase = getHomeUseCase,
                    getExploreUseCase = getExploreUseCase,
                    getChartsUseCase = getChartsUseCase,
                    getTrendingUseCase = getTrendingUseCase,
                    searchTracksUseCase = searchTracksUseCase,
                    getSettingsUseCase = getSettingsUseCase,
                    getOfflineTracksUseCase = getOfflineTracksUseCase,
                    scanLocalTracksUseCase = scanLocalTracksUseCase,
                    getRecentTracksUseCase = getRecentTracksUseCase,
                    homeFeedCache = homeFeedCache,
                    ioDispatcher = testDispatcher,
                )

            advanceUntilIdle()

            settingsFlow.value = initial.copy(accountPageId = "105106169749000055584")
            advanceUntilIdle()

            coVerify { homeFeedCache.clear() }
            coVerify(atLeast = 2) { getHomeUseCase(any(), any()) }
            assertFalse(viewModel.uiState.value.isLoading)
        }

    @Test
    fun `when refresh is invoked, ViewModel reloads feed and resets isRefreshing`() =
        runTest {
            coEvery { homeFeedCache.get() } returns sampleCachedFeed
            coEvery { getHomeUseCase(any(), any()) } returns sampleCachedFeed

            val viewModel =
                HomeViewModel(
                    getHomeUseCase = getHomeUseCase,
                    getExploreUseCase = getExploreUseCase,
                    getChartsUseCase = getChartsUseCase,
                    getTrendingUseCase = getTrendingUseCase,
                    searchTracksUseCase = searchTracksUseCase,
                    getSettingsUseCase = getSettingsUseCase,
                    getOfflineTracksUseCase = getOfflineTracksUseCase,
                    scanLocalTracksUseCase = scanLocalTracksUseCase,
                    getRecentTracksUseCase = getRecentTracksUseCase,
                    homeFeedCache = homeFeedCache,
                    ioDispatcher = testDispatcher,
                )

            advanceUntilIdle()

            viewModel.refresh()
            advanceUntilIdle()

            coVerify(atLeast = 2) { getHomeUseCase(any(), any()) }
            assertFalse(viewModel.uiState.value.isRefreshing)
        }

    @Test
    fun `search pagination appends deduplicated tracks until continuation is null`() =
        runTest {
            val track1 = testTrack("t1", "Song 1")
            val track2 = testTrack("t2", "Song 2")
            val track3 = testTrack("t3", "Song 3")
            coEvery { homeFeedCache.get() } returns sampleCachedFeed
            coEvery { getHomeUseCase(any(), any()) } returns sampleCachedFeed
            coEvery { searchTracksUseCase.searchPage("rock", null) } returns
                SearchPage(items = listOf(track1, track2), continuation = "token_2")
            coEvery { searchTracksUseCase.searchPage("rock", "token_2") } returns
                SearchPage(items = listOf(track2, track3), continuation = null)

            val viewModel =
                HomeViewModel(
                    getHomeUseCase = getHomeUseCase,
                    getExploreUseCase = getExploreUseCase,
                    getChartsUseCase = getChartsUseCase,
                    getTrendingUseCase = getTrendingUseCase,
                    searchTracksUseCase = searchTracksUseCase,
                    getSettingsUseCase = getSettingsUseCase,
                    getOfflineTracksUseCase = getOfflineTracksUseCase,
                    scanLocalTracksUseCase = scanLocalTracksUseCase,
                    getRecentTracksUseCase = getRecentTracksUseCase,
                    homeFeedCache = homeFeedCache,
                    ioDispatcher = testDispatcher,
                )

            advanceUntilIdle()
            viewModel.onSearchQueryChange("rock")
            advanceUntilIdle()

            assertEquals(
                listOf("t1", "t2"),
                viewModel.uiState.value.searchResults
                    .map { it.id },
            )
            assertEquals("token_2", viewModel.uiState.value.searchContinuation)

            viewModel.loadMoreSearchResults()
            advanceUntilIdle()

            assertEquals(
                listOf("t1", "t2", "t3"),
                viewModel.uiState.value.searchResults
                    .map { it.id },
            )
            assertEquals(null, viewModel.uiState.value.searchContinuation)
            assertFalse(viewModel.uiState.value.isLoadingMoreSearch)

            viewModel.loadMoreSearchResults()
            advanceUntilIdle()
            coVerify(exactly = 1) { searchTracksUseCase.searchPage("rock", "token_2") }
        }

    @Test
    fun `when refresh is invoked with a selected chip, refreshes active chip feed without clearing it`() =
        runTest {
            val chip = HomeFeedChip(title = "Chill", params = "chip_chill")
            val chipFeed =
                HomeFeed(
                    chips = listOf(chip),
                    sections = listOf(sampleSection.copy(title = "Chill Mix")),
                    continuation = null,
                )
            coEvery { homeFeedCache.get() } returns sampleCachedFeed.copy(chips = listOf(chip))
            coEvery { getHomeUseCase(params = null, continuation = null) } returns sampleCachedFeed.copy(chips = listOf(chip))
            coEvery { getHomeUseCase(params = "chip_chill", continuation = null) } returns chipFeed

            val viewModel =
                HomeViewModel(
                    getHomeUseCase = getHomeUseCase,
                    getExploreUseCase = getExploreUseCase,
                    getChartsUseCase = getChartsUseCase,
                    getTrendingUseCase = getTrendingUseCase,
                    searchTracksUseCase = searchTracksUseCase,
                    getSettingsUseCase = getSettingsUseCase,
                    getOfflineTracksUseCase = getOfflineTracksUseCase,
                    scanLocalTracksUseCase = scanLocalTracksUseCase,
                    getRecentTracksUseCase = getRecentTracksUseCase,
                    homeFeedCache = homeFeedCache,
                    ioDispatcher = testDispatcher,
                )

            advanceUntilIdle()
            viewModel.toggleChip(chip)
            advanceUntilIdle()

            viewModel.refresh()
            advanceUntilIdle()

            assertEquals(chip, viewModel.uiState.value.selectedChip)
            assertFalse(viewModel.uiState.value.isRefreshing)
            coVerify(exactly = 2) { getHomeUseCase(params = "chip_chill", continuation = null) }
        }

    @Test
    fun `when refresh is invoked during active search, re-runs search with searching state and resets flags`() =
        runTest {
            val track1 = testTrack("t1", "Song 1")
            val refreshGate = CompletableDeferred<SearchPage<Track>>()
            var callCount = 0
            coEvery { homeFeedCache.get() } returns sampleCachedFeed
            coEvery { getHomeUseCase(any(), any()) } returns sampleCachedFeed
            coEvery { searchTracksUseCase.searchPage("jazz", null) } coAnswers {
                callCount++
                if (callCount == 1) {
                    SearchPage(items = listOf(track1), continuation = null)
                } else {
                    refreshGate.await()
                }
            }

            val viewModel =
                HomeViewModel(
                    getHomeUseCase = getHomeUseCase,
                    getExploreUseCase = getExploreUseCase,
                    getChartsUseCase = getChartsUseCase,
                    getTrendingUseCase = getTrendingUseCase,
                    searchTracksUseCase = searchTracksUseCase,
                    getSettingsUseCase = getSettingsUseCase,
                    getOfflineTracksUseCase = getOfflineTracksUseCase,
                    scanLocalTracksUseCase = scanLocalTracksUseCase,
                    getRecentTracksUseCase = getRecentTracksUseCase,
                    homeFeedCache = homeFeedCache,
                    ioDispatcher = testDispatcher,
                )

            advanceUntilIdle()
            viewModel.onSearchQueryChange("jazz")
            advanceUntilIdle()

            viewModel.refresh()
            runCurrent()

            assertTrue(viewModel.uiState.value.isRefreshing)
            assertTrue(viewModel.uiState.value.isSearching)

            refreshGate.complete(SearchPage(items = listOf(track1), continuation = null))
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isRefreshing)
            assertFalse(viewModel.uiState.value.isSearching)
            coVerify(exactly = 2) { searchTracksUseCase.searchPage("jazz", null) }
        }
}
