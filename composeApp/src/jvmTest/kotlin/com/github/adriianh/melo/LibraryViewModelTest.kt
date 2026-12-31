package com.github.adriianh.melo

import com.github.adriianh.core.domain.cache.EntityCache
import com.github.adriianh.core.domain.cache.LibraryCache
import com.github.adriianh.core.domain.manager.DownloadManager
import com.github.adriianh.core.domain.model.AccountProfile
import com.github.adriianh.core.domain.model.DownloadStatus
import com.github.adriianh.core.domain.model.HistoryEntry
import com.github.adriianh.core.domain.model.LibraryCacheData
import com.github.adriianh.core.domain.model.OfflineTrack
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.core.domain.network.NetworkMonitor
import com.github.adriianh.core.domain.player.PlaybackManager
import com.github.adriianh.core.domain.usecase.library.AddFavoriteUseCase
import com.github.adriianh.core.domain.usecase.library.AddTrackToPlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.AddTracksToPlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.CreatePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.DeletePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.GetAccountProfileUseCase
import com.github.adriianh.core.domain.usecase.library.GetFavoritesUseCase
import com.github.adriianh.core.domain.usecase.library.GetLikedSongsUseCase
import com.github.adriianh.core.domain.usecase.library.GetPlaylistIdsForTrackUseCase
import com.github.adriianh.core.domain.usecase.library.GetPlaylistTracksUseCase
import com.github.adriianh.core.domain.usecase.library.GetPlaylistsUseCase
import com.github.adriianh.core.domain.usecase.library.GetRemoteHistoryUseCase
import com.github.adriianh.core.domain.usecase.library.GetUserAlbumsUseCase
import com.github.adriianh.core.domain.usecase.library.GetUserArtistsUseCase
import com.github.adriianh.core.domain.usecase.library.GetUserPlaylistsUseCase
import com.github.adriianh.core.domain.usecase.library.RemoveFavoriteUseCase
import com.github.adriianh.core.domain.usecase.library.RenamePlaylistUseCase
import com.github.adriianh.core.domain.usecase.library.ToggleLikeTrackUseCase
import com.github.adriianh.core.domain.usecase.offline.DeleteDownloadedTrackUseCase
import com.github.adriianh.core.domain.usecase.offline.EnrichLocalTracksUseCase
import com.github.adriianh.core.domain.usecase.offline.GetOfflineTracksUseCase
import com.github.adriianh.core.domain.usecase.offline.ScanLocalTracksUseCase
import com.github.adriianh.core.domain.usecase.offline.SyncOfflineTracksUseCase
import com.github.adriianh.core.domain.usecase.playback.GetRecentTracksUseCase
import com.github.adriianh.core.domain.usecase.settings.GetSettingsUseCase
import com.github.adriianh.core.domain.usecase.settings.UpdateSettingsUseCase
import com.github.adriianh.melo.ui.library.LibraryViewModel
import com.github.adriianh.melo.ui.library.LikeOrigin
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    private val getSettingsUseCase = mockk<GetSettingsUseCase>(relaxed = true)
    private val updateSettingsUseCase = mockk<UpdateSettingsUseCase>(relaxed = true)
    private val getAccountProfileUseCase = mockk<GetAccountProfileUseCase>(relaxed = true)
    private val getUserPlaylistsUseCase = mockk<GetUserPlaylistsUseCase>(relaxed = true)
    private val getPlaylistsUseCase = mockk<GetPlaylistsUseCase>(relaxed = true)
    private val createPlaylistUseCase = mockk<CreatePlaylistUseCase>(relaxed = true)
    private val renamePlaylistUseCase = mockk<RenamePlaylistUseCase>(relaxed = true)
    private val deletePlaylistUseCase = mockk<DeletePlaylistUseCase>(relaxed = true)
    private val addTrackToPlaylistUseCase = mockk<AddTrackToPlaylistUseCase>(relaxed = true)
    private val addTracksToPlaylistUseCase = mockk<AddTracksToPlaylistUseCase>(relaxed = true)
    private val getPlaylistIdsForTrackUseCase = mockk<GetPlaylistIdsForTrackUseCase>(relaxed = true)
    private val getLikedSongsUseCase = mockk<GetLikedSongsUseCase>(relaxed = true)
    private val getUserArtistsUseCase = mockk<GetUserArtistsUseCase>(relaxed = true)
    private val getUserAlbumsUseCase = mockk<GetUserAlbumsUseCase>(relaxed = true)
    private val getRemoteHistoryUseCase = mockk<GetRemoteHistoryUseCase>(relaxed = true)
    private val getRecentTracksUseCase = mockk<GetRecentTracksUseCase>(relaxed = true)
    private val toggleLikeTrackUseCase = mockk<ToggleLikeTrackUseCase>(relaxed = true)
    private val getOfflineTracksUseCase = mockk<GetOfflineTracksUseCase>(relaxed = true)
    private val scanLocalTracksUseCase = mockk<ScanLocalTracksUseCase>(relaxed = true)
    private val enrichLocalTracksUseCase = mockk<EnrichLocalTracksUseCase>(relaxed = true)
    private val deleteDownloadedTrackUseCase = mockk<DeleteDownloadedTrackUseCase>(relaxed = true)
    private val syncOfflineTracksUseCase = mockk<SyncOfflineTracksUseCase>(relaxed = true)
    private val downloadManager = mockk<DownloadManager>(relaxed = true)
    private val playbackManager = mockk<PlaybackManager>(relaxed = true)
    private val libraryCache = mockk<LibraryCache>(relaxed = true)
    private val entityCache = mockk<EntityCache>(relaxed = true)
    private val networkMonitor = mockk<NetworkMonitor>(relaxed = true)
    private val getPlaylistTracksUseCase = mockk<GetPlaylistTracksUseCase>(relaxed = true)
    private val getFavoritesUseCase = mockk<GetFavoritesUseCase>(relaxed = true)
    private val addFavoriteUseCase = mockk<AddFavoriteUseCase>(relaxed = true)
    private val removeFavoriteUseCase = mockk<RemoveFavoriteUseCase>(relaxed = true)

    private val settingsFlow = MutableStateFlow(Settings(sessionCookies = "auth_cookie"))
    private val isOnlineFlow = MutableStateFlow(true)
    private val localFavoritesFlow = MutableStateFlow<List<Track>>(emptyList())

    private val sampleTrack =
        Track(
            id = "track_1",
            title = "Test Song",
            artist = "Test Artist",
            album = "Test Album",
            durationMs = 200_000L,
            genres = listOf("Pop"),
            artworkUrl = null,
            sourceId = "s1",
        )

    private val samplePlaylist =
        SearchResult.Playlist(
            id = "pl_1",
            title = "Test Playlist",
            author = "Test Author",
            trackCount = 10,
            artworkUrl = null,
        )

    private val sampleAlbum =
        SearchResult.Album(
            id = "alb_1",
            title = "Test Album",
            author = "Test Artist",
            year = "2026",
            artworkUrl = null,
        )

    private val sampleArtist =
        SearchResult.Artist(
            id = "art_1",
            name = "Test Artist",
            artworkUrl = null,
        )

    private val sampleProfile =
        AccountProfile(
            name = "Test User",
            email = "user@test.com",
            avatarUrl = null,
        )

    private val sampleCacheData =
        LibraryCacheData(
            playlists = listOf(samplePlaylist),
            likedSongs = listOf(sampleTrack),
            albums = listOf(sampleAlbum),
            artists = listOf(sampleArtist),
            profile = sampleProfile,
            remoteHistory = listOf(HistoryEntry(track = sampleTrack, playedAt = 1000L)),
            lastSyncedAt = 100_000L,
        )

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        settingsFlow.value = Settings(sessionCookies = "auth_cookie")
        isOnlineFlow.value = true
        localFavoritesFlow.value = emptyList()
        every { networkMonitor.isOnline } returns isOnlineFlow
        every { getFavoritesUseCase() } returns localFavoritesFlow
        every { getPlaylistTracksUseCase(any()) } returns MutableStateFlow(emptyList())
        every { getPlaylistsUseCase() } returns MutableStateFlow(emptyList())
        every { getRecentTracksUseCase(any()) } returns MutableStateFlow(emptyList())
        every { getOfflineTracksUseCase() } returns MutableStateFlow(emptyList())
        every { downloadManager.activeDownloads } returns MutableStateFlow(emptyMap())
        every { getSettingsUseCase() } returns settingsFlow
        coEvery { getSettingsUseCase.getSnapshot() } answers { settingsFlow.value }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(withLocalFavorites: Boolean = false): LibraryViewModel =
        LibraryViewModel(
            getSettingsUseCase = getSettingsUseCase,
            updateSettingsUseCase = updateSettingsUseCase,
            getAccountProfileUseCase = getAccountProfileUseCase,
            getUserPlaylistsUseCase = getUserPlaylistsUseCase,
            getPlaylistsUseCase = getPlaylistsUseCase,
            createPlaylistUseCase = createPlaylistUseCase,
            renamePlaylistUseCase = renamePlaylistUseCase,
            deletePlaylistUseCase = deletePlaylistUseCase,
            addTrackToPlaylistUseCase = addTrackToPlaylistUseCase,
            addTracksToPlaylistUseCase = addTracksToPlaylistUseCase,
            getPlaylistIdsForTrackUseCase = getPlaylistIdsForTrackUseCase,
            getLikedSongsUseCase = getLikedSongsUseCase,
            getUserArtistsUseCase = getUserArtistsUseCase,
            getUserAlbumsUseCase = getUserAlbumsUseCase,
            getRemoteHistoryUseCase = getRemoteHistoryUseCase,
            getRecentTracksUseCase = getRecentTracksUseCase,
            toggleLikeTrackUseCase = toggleLikeTrackUseCase,
            getOfflineTracksUseCase = getOfflineTracksUseCase,
            scanLocalTracksUseCase = scanLocalTracksUseCase,
            enrichLocalTracksUseCase = enrichLocalTracksUseCase,
            deleteDownloadedTrackUseCase = deleteDownloadedTrackUseCase,
            syncOfflineTracksUseCase = syncOfflineTracksUseCase,
            downloadManager = downloadManager,
            playbackManager = playbackManager,
            libraryCache = libraryCache,
            observeLibraryUpdatesUseCase = null,
            networkMonitor = networkMonitor,
            entityCache = entityCache,
            getPlaylistTracksUseCase = getPlaylistTracksUseCase,
            getFavoritesUseCase = if (withLocalFavorites) getFavoritesUseCase else null,
            addFavoriteUseCase = if (withLocalFavorites) addFavoriteUseCase else null,
            removeFavoriteUseCase = if (withLocalFavorites) removeFavoriteUseCase else null,
            ioDispatcher = testDispatcher,
        )

    @Test
    fun `when cache exists, ViewModel restores library state on init`() =
        runTest {
            coEvery { libraryCache.get() } returns sampleCacheData

            val viewModel = createViewModel()
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(1, state.playlists.size)
            assertEquals("Test Playlist", state.playlists.first().title)
            assertEquals(1, state.likedSongs.size)
            assertEquals("Test Song", state.likedSongs.first().title)
            assertEquals(1, state.albums.size)
            assertEquals(1, state.artists.size)
            assertEquals("Test User", state.profile?.name)
            assertEquals(1, state.history.size)
        }

    @Test
    fun `when onScreenVisible is called with fresh cache, network revalidation is skipped`() =
        runTest {
            val freshTimestamp = Clock.System.now().toEpochMilliseconds() - 60_000L
            val freshCache = sampleCacheData.copy(lastSyncedAt = freshTimestamp)
            every { libraryCache.getSync() } returns freshCache
            coEvery { libraryCache.get() } returns freshCache

            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.onScreenVisible()
            advanceUntilIdle()

            coVerify(exactly = 0) { getUserPlaylistsUseCase() }
            coVerify(exactly = 0) { getLikedSongsUseCase() }
        }

    @Test
    fun `when onScreenVisible is called with stale cache, background revalidation is triggered`() =
        runTest {
            val staleTimestamp = Clock.System.now().toEpochMilliseconds() - 15 * 60_000L
            val staleCache = sampleCacheData.copy(lastSyncedAt = staleTimestamp)
            every { libraryCache.getSync() } returns staleCache
            coEvery { libraryCache.get() } returns staleCache
            coEvery { getUserPlaylistsUseCase() } returns Result.success(emptyList())
            coEvery { getLikedSongsUseCase() } returns Result.success(emptyList())
            coEvery { getUserArtistsUseCase() } returns Result.success(emptyList())
            coEvery { getUserAlbumsUseCase() } returns Result.success(emptyList())
            coEvery { getRemoteHistoryUseCase() } returns Result.success(emptyList())
            coEvery { getAccountProfileUseCase() } returns Result.success(sampleProfile)

            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.onScreenVisible()
            advanceUntilIdle()

            coVerify(atLeast = 1) { getUserPlaylistsUseCase() }
            coVerify(atLeast = 1) { getLikedSongsUseCase() }
        }

    @Test
    fun `when sessionCookies are cleared, ViewModel clears cache and resets state`() =
        runTest {
            coEvery { libraryCache.get() } returns sampleCacheData

            val viewModel = createViewModel()
            advanceUntilIdle()

            assertEquals(1, viewModel.uiState.value.playlists.size)

            settingsFlow.value = Settings(sessionCookies = null)
            advanceUntilIdle()

            coVerify { libraryCache.clear() }
            val state = viewModel.uiState.value
            assertTrue(state.playlists.isEmpty())
            assertTrue(state.likedSongs.isEmpty())
            assertTrue(state.albums.isEmpty())
            assertTrue(state.artists.isEmpty())
            assertNull(state.profile)
        }

    @Test
    fun `when refreshAll completes, updated snapshot is saved to cache`() =
        runTest {
            coEvery { getUserPlaylistsUseCase() } returns Result.success(listOf(samplePlaylist))
            coEvery { getLikedSongsUseCase() } returns Result.success(listOf(sampleTrack))
            coEvery { getUserArtistsUseCase() } returns Result.success(emptyList())
            coEvery { getUserAlbumsUseCase() } returns Result.success(emptyList())
            coEvery { getRemoteHistoryUseCase() } returns Result.success(emptyList())
            coEvery { getAccountProfileUseCase() } returns Result.success(sampleProfile)

            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.refreshAll()
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isRefreshing)
            coVerify { libraryCache.save(any()) }
        }

    @Test
    fun `when offlineMode is enabled, refreshAll skips remote network calls`() =
        runTest {
            settingsFlow.value = Settings(sessionCookies = "auth_cookie", offlineMode = true)
            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.refreshAll()
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isRefreshing)
            coVerify(exactly = 0) { getUserPlaylistsUseCase() }
            coVerify(exactly = 0) { getLikedSongsUseCase() }
        }

    @Test
    fun `when offlineMode is enabled, playing non-downloaded track does not start playback`() =
        runTest {
            settingsFlow.value = Settings(sessionCookies = "auth_cookie", offlineMode = true)
            val viewModel = createViewModel()
            advanceUntilIdle()

            val remoteTrack = sampleTrack.copy(id = "not_downloaded")
            viewModel.playTrack(remoteTrack)
            advanceUntilIdle()

            coVerify(exactly = 0) { playbackManager.playTrack(any()) }
            coVerify(exactly = 0) { playbackManager.setQueue(any(), any()) }
        }

    @Test
    fun `when offlineMode is enabled, playing downloaded track starts playback`() =
        runTest {
            settingsFlow.value = Settings(sessionCookies = "auth_cookie", offlineMode = true)
            val offlineTrack =
                OfflineTrack(
                    track = sampleTrack,
                    downloadStatus = DownloadStatus.COMPLETED,
                )
            every { getOfflineTracksUseCase() } returns MutableStateFlow(listOf(offlineTrack))

            val viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.playTrack(sampleTrack)
            advanceUntilIdle()

            coVerify { playbackManager.playTrack(sampleTrack) }
        }

    @Test
    fun `when offlineMode is enabled, offline album and artist ids are computed from downloaded tracks`() =
        runTest {
            coEvery { libraryCache.get() } returns sampleCacheData
            val offlineTrack =
                OfflineTrack(
                    track = sampleTrack,
                    downloadStatus = DownloadStatus.COMPLETED,
                )
            every { getOfflineTracksUseCase() } returns MutableStateFlow(listOf(offlineTrack))

            val viewModel = createViewModel()
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertTrue(sampleAlbum.id in state.offlineAlbumIds)
            assertTrue(sampleArtist.id in state.offlineArtistIds)
        }

    @Test
    fun `local and remote likes are merged with deduplication and accurate LikeOrigin`() =
        runTest {
            val localFileTrack =
                Track(
                    id = "local:/music/local.mp3",
                    title = "Local Track",
                    artist = "Local Artist",
                    album = "Local Album",
                    durationMs = 150_000L,
                    genres = emptyList(),
                    artworkUrl = null,
                    sourceId = null,
                )
            val syncedLocalVariant =
                Track(
                    id = "yt_shared",
                    title = "Shared Track",
                    artist = "Artist",
                    album = "Album",
                    durationMs = 180_000L,
                    genres = emptyList(),
                    artworkUrl = null,
                    sourceId = "yt_shared",
                )
            val syncedRemoteVariant =
                syncedLocalVariant.copy(
                    id = "piped:yt_shared",
                    artworkUrl = "https://img/shared.jpg",
                )
            val remoteOnlyTrack =
                Track(
                    id = "piped:yt_remote",
                    title = "Remote Only",
                    artist = "Remote Artist",
                    album = "Remote Album",
                    durationMs = 210_000L,
                    genres = emptyList(),
                    artworkUrl = null,
                    sourceId = "yt_remote",
                )

            localFavoritesFlow.value = listOf(localFileTrack, syncedLocalVariant)
            coEvery { libraryCache.get() } returns
                sampleCacheData.copy(likedSongs = listOf(syncedRemoteVariant, remoteOnlyTrack))

            val viewModel = createViewModel(withLocalFavorites = true)
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(3, state.likedSongs.size)
            assertTrue(state.isTrackLiked(localFileTrack))
            assertTrue(state.isTrackLiked(syncedLocalVariant))
            assertTrue(state.isTrackLiked(syncedRemoteVariant))
            assertTrue(state.isTrackLiked(remoteOnlyTrack))
            assertEquals(LikeOrigin.LOCAL_ONLY, state.likeOriginOf(localFileTrack))
            assertEquals(LikeOrigin.SYNCED, state.likeOriginOf(syncedLocalVariant))
            assertEquals(LikeOrigin.SYNCED, state.likeOriginOf(syncedRemoteVariant))
            assertEquals(LikeOrigin.REMOTE_ONLY, state.likeOriginOf(remoteOnlyTrack))
        }

    @Test
    fun `toggleLike on local track persists locally and skips remote YouTube call`() =
        runTest {
            val localFileTrack =
                Track(
                    id = "local:/music/song.flac",
                    title = "FLAC Song",
                    artist = "Artist",
                    album = "Album",
                    durationMs = 190_000L,
                    genres = emptyList(),
                    artworkUrl = null,
                    sourceId = null,
                )

            val viewModel = createViewModel(withLocalFavorites = true)
            advanceUntilIdle()

            viewModel.toggleLike(localFileTrack, true)
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.isTrackLiked(localFileTrack))
            assertEquals(LikeOrigin.LOCAL_ONLY, viewModel.uiState.value.likeOriginOf(localFileTrack))
            coVerify { addFavoriteUseCase(localFileTrack) }
            coVerify(exactly = 0) { toggleLikeTrackUseCase(any(), any()) }

            viewModel.toggleLike(localFileTrack, false)
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isTrackLiked(localFileTrack))
            coVerify { removeFavoriteUseCase(localFileTrack.id) }
        }

    @Test
    fun `when logged out, local favorites remain visible while remote likes are cleared`() =
        runTest {
            val localTrack =
                Track(
                    id = "local:/music/fav.mp3",
                    title = "Offline Fav",
                    artist = "Artist",
                    album = "Album",
                    durationMs = 120_000L,
                    genres = emptyList(),
                    artworkUrl = null,
                    sourceId = null,
                )
            localFavoritesFlow.value = listOf(localTrack)
            coEvery { libraryCache.get() } returns sampleCacheData

            val viewModel = createViewModel(withLocalFavorites = true)
            advanceUntilIdle()
            assertEquals(2, viewModel.uiState.value.likedSongs.size)

            settingsFlow.value = Settings(sessionCookies = null)
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(1, state.likedSongs.size)
            assertTrue(state.isTrackLiked(localTrack))
            assertFalse(state.isTrackLiked(sampleTrack))
            assertEquals(LikeOrigin.LOCAL_ONLY, state.likeOriginOf(localTrack))
        }

    @Test
    fun `syncLocalLikesToYouTube uploads only remote-capable local likes and skips local files`() =
        runTest {
            val localFileTrack =
                Track(
                    id = "local:/music/device_only.mp3",
                    title = "Device Only",
                    artist = "Artist",
                    album = "Album",
                    durationMs = 150_000L,
                    genres = emptyList(),
                    artworkUrl = null,
                    sourceId = null,
                )
            val pendingYtTrack =
                Track(
                    id = "piped:yt_pending_1",
                    title = "Pending YT Song",
                    artist = "YT Artist",
                    album = "YT Album",
                    durationMs = 200_000L,
                    genres = emptyList(),
                    artworkUrl = null,
                    sourceId = "yt_pending_1",
                )
            localFavoritesFlow.value = listOf(localFileTrack, pendingYtTrack)
            coEvery { toggleLikeTrackUseCase("yt_pending_1", true) } returns Result.success(Unit)
            coEvery { getLikedSongsUseCase() } returns Result.success(listOf(pendingYtTrack))

            val viewModel = createViewModel(withLocalFavorites = true)
            advanceUntilIdle()

            assertEquals(1, viewModel.uiState.value.unsyncedLocalLikesCount)
            assertTrue(viewModel.uiState.value.canSyncLocalLikes)

            viewModel.syncLocalLikesToYouTube()
            advanceUntilIdle()

            coVerify(exactly = 1) { toggleLikeTrackUseCase("yt_pending_1", true) }
            assertEquals(0, viewModel.uiState.value.unsyncedLocalLikesCount)
            assertEquals(LikeOrigin.SYNCED, viewModel.uiState.value.likeOriginOf(pendingYtTrack))
            assertEquals(LikeOrigin.LOCAL_ONLY, viewModel.uiState.value.likeOriginOf(localFileTrack))
        }

    @Test
    fun `autoSyncLocalLikesToYouTube triggers automatic sync when enabled`() =
        runTest {
            val pendingYtTrack =
                Track(
                    id = "piped:yt_auto_1",
                    title = "Auto Sync Song",
                    artist = "Artist",
                    album = "Album",
                    durationMs = 180_000L,
                    genres = emptyList(),
                    artworkUrl = null,
                    sourceId = "yt_auto_1",
                )
            localFavoritesFlow.value = listOf(pendingYtTrack)
            coEvery { toggleLikeTrackUseCase("yt_auto_1", true) } returns Result.success(Unit)
            coEvery { getLikedSongsUseCase() } returns Result.success(listOf(pendingYtTrack))

            val viewModel = createViewModel(withLocalFavorites = true)
            advanceUntilIdle()

            coVerify(exactly = 0) { toggleLikeTrackUseCase("yt_auto_1", true) }
            assertEquals(1, viewModel.uiState.value.unsyncedLocalLikesCount)

            settingsFlow.value =
                settingsFlow.value.copy(
                    autoSyncLocalLikesToYouTube = true,
                    syncLikesToYouTube = true,
                )
            advanceUntilIdle()

            coVerify(exactly = 1) { toggleLikeTrackUseCase("yt_auto_1", true) }
            assertEquals(0, viewModel.uiState.value.unsyncedLocalLikesCount)
            assertEquals(LikeOrigin.SYNCED, viewModel.uiState.value.likeOriginOf(pendingYtTrack))
        }
}
