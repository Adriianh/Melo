package com.github.adriianh.melo.share

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import com.github.adriianh.core.domain.model.AlbumStatsDetail
import com.github.adriianh.core.domain.model.ArtistStatsDetail
import com.github.adriianh.core.domain.model.PlaylistStatsDetail
import com.github.adriianh.core.domain.model.RankDelta
import com.github.adriianh.core.domain.model.RankingEntry
import com.github.adriianh.core.domain.model.RankingPageData
import com.github.adriianh.core.domain.model.RankingSort
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.RecordDayStat
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.model.ShareCardFormat
import com.github.adriianh.core.domain.model.ShareCardLinkOverlay
import com.github.adriianh.core.domain.model.ShareCardStyle
import com.github.adriianh.core.domain.model.ShareEntityField
import com.github.adriianh.core.domain.model.SongStatsDetail
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.StreakStat
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.TrackStat
import com.github.adriianh.core.domain.repository.SettingsRepository
import com.github.adriianh.core.domain.repository.StatsRepository
import com.github.adriianh.core.domain.usecase.settings.GetSettingsUseCase
import com.github.adriianh.core.domain.usecase.settings.UpdateSettingsUseCase
import com.github.adriianh.core.domain.usecase.stats.GetAlbumStatsDetailUseCase
import com.github.adriianh.core.domain.usecase.stats.GetArtistStatsDetailUseCase
import com.github.adriianh.core.domain.usecase.stats.GetPlaylistStatsDetailUseCase
import com.github.adriianh.core.domain.usecase.stats.GetRankingUseCase
import com.github.adriianh.core.domain.usecase.stats.GetSongStatsDetailUseCase
import com.github.adriianh.melo.ui.share.ShareCardMode
import com.github.adriianh.melo.ui.share.ShareCardPalette
import com.github.adriianh.melo.ui.share.ShareDialogRequest
import com.github.adriianh.melo.ui.share.ShareTab
import com.github.adriianh.melo.ui.share.ShareViewModel
import com.github.adriianh.melo.ui.share.formatShareExactDate
import com.github.adriianh.melo.ui.share.formatShareHexColor
import com.github.adriianh.melo.ui.share.formatShareRecordDayDate
import com.github.adriianh.melo.ui.share.formatShareSinceMonth
import com.github.adriianh.melo.ui.share.parseShareHexColor
import com.github.adriianh.melo.util.AccentColorExtractor
import com.github.adriianh.melo.util.ColorUtils
import com.github.adriianh.melo.util.encodeToPng
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ShareViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private val fixedClock =
        object : Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(1_767_225_600_000L) // 2026-01-01T00:00:00Z
        }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun personalFieldsStartDisabledByDefaultForAllEntityTypes() =
        runTest(testDispatcher) {
            val vm = createViewModel()
            val personalFields = ShareEntityField.entries.filter { it.isPersonal }.toSet()

            for (tab in RankingTab.entries) {
                vm.open(
                    ShareDialogRequest.Entity(
                        tab = tab,
                        entityId = "id-$tab",
                        title = "Title $tab",
                        period = StatsPeriod.Year(2026),
                    ),
                )
                advanceUntilIdle()
                val selected = vm.uiState.value.selectedEntityFields
                assertTrue(
                    selected.intersect(personalFields).isEmpty(),
                    "Expected personal fields OFF by default for $tab, got $selected",
                )
                assertTrue(selected.isNotEmpty(), "Expected normal fields ON by default for $tab")
            }
        }

    @Test
    fun persistsFieldSelectionsPerEntityTypeIndependently() =
        runTest(testDispatcher) {
            val settingsRepo = FakeSettingsRepository()
            val vm = createViewModel(settingsRepo = settingsRepo)

            vm.open(
                ShareDialogRequest.Entity(
                    tab = RankingTab.ARTISTS,
                    entityId = "costa norte",
                    title = "Costa Norte",
                    period = StatsPeriod.Year(2026),
                ),
            )
            advanceUntilIdle()

            // Toggle off HOURS and toggle on EXACT_DATE for Artist
            vm.toggleEntityField(ShareEntityField.HOURS)
            vm.toggleEntityField(ShareEntityField.EXACT_DATE)
            advanceUntilIdle()

            assertFalse(ShareEntityField.HOURS in vm.uiState.value.selectedEntityFields)
            assertTrue(ShareEntityField.EXACT_DATE in vm.uiState.value.selectedEntityFields)

            // Switch to Album — must retain default Album fields
            vm.open(
                ShareDialogRequest.Entity(
                    tab = RankingTab.ALBUMS,
                    entityId = "MPREb_123",
                    title = "Dos veranos",
                    period = StatsPeriod.Year(2026),
                ),
            )
            advanceUntilIdle()
            assertTrue(ShareEntityField.HOURS in vm.uiState.value.selectedEntityFields)
            assertFalse(ShareEntityField.EXACT_DATE in vm.uiState.value.selectedEntityFields)

            // Re-open Artist — must restore Artist selections from persisted settings
            vm.open(
                ShareDialogRequest.Entity(
                    tab = RankingTab.ARTISTS,
                    entityId = "costa norte",
                    title = "Costa Norte",
                    period = StatsPeriod.Year(2026),
                ),
            )
            advanceUntilIdle()
            assertFalse(ShareEntityField.HOURS in vm.uiState.value.selectedEntityFields)
            assertTrue(ShareEntityField.EXACT_DATE in vm.uiState.value.selectedEntityFields)
        }

    @Test
    fun disablesExportActionsWhenZeroFieldsSelected() =
        runTest(testDispatcher) {
            val vm = createViewModel()
            vm.open(
                ShareDialogRequest.Entity(
                    tab = RankingTab.SONGS,
                    entityId = "yt:abc",
                    title = "Camino de vuelta",
                    period = StatsPeriod.Year(2026),
                ),
            )
            advanceUntilIdle()
            assertTrue(vm.uiState.value.canExport)

            val currentlySelected = vm.uiState.value.effectiveSelectedFields
            for (field in currentlySelected.toList()) {
                vm.toggleEntityField(field)
            }
            advanceUntilIdle()

            assertTrue(vm.uiState.value.isZeroFieldsSelected)
            assertFalse(vm.uiState.value.canExport)
        }

    @Test
    fun preselectsLinkTabForPublicOverflowAndCardTabForPrivateOverflow() =
        runTest(testDispatcher) {
            val vm = createViewModel()

            vm.open(
                ShareDialogRequest.Entity(
                    tab = RankingTab.SONGS,
                    entityId = "yt:abc",
                    title = "Remote song",
                    period = StatsPeriod.Year(2026),
                    publicUrl = "https://music.youtube.com/watch?v=abc",
                    preferLinkTab = true,
                ),
            )
            advanceUntilIdle()
            assertEquals(ShareTab.LINK, vm.uiState.value.activeTab)

            vm.open(
                ShareDialogRequest.Entity(
                    tab = RankingTab.SONGS,
                    entityId = "local:99",
                    title = "Local song",
                    period = StatsPeriod.Year(2026),
                    publicUrl = null,
                    preferLinkTab = true,
                ),
            )
            advanceUntilIdle()
            assertEquals(ShareTab.CARD, vm.uiState.value.activeTab)
            assertEquals(ShareCardMode.ENTITY, vm.uiState.value.cardMode)
        }

    @Test
    fun formatsDatesDeterministicallyWithFixedClockAndTimeZone() {
        val shortMonthsEs = listOf("ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic")
        val march12Utc = 1_710_201_600_000L // 2024-03-12T00:00:00Z

        assertEquals("mar 2024", formatShareSinceMonth(march12Utc, useUtc = true, shortMonths = shortMonthsEs))
        assertEquals("12 mar 2024", formatShareExactDate(march12Utc, useUtc = true, shortMonths = shortMonthsEs))
        assertEquals(
            "14 oct",
            formatShareRecordDayDate(RecordDayStat("2026-10-14", playCount = 41, totalMs = 1_000L), shortMonthsEs),
        )
    }

    @Test
    fun prefersResolvedArtistAvatarOverAlbumCoverInEntityAndRanking() =
        runTest(testDispatcher) {
            val statsRepo = createMockStatsRepository()
            coEvery { statsRepo.resolveArtistAvatarUrl("Costa Norte") } returns "https://example.com/artist-avatar.jpg"
            val vm = createViewModel(statsRepo = statsRepo)

            // Artist ficha: must replace album cover from detail/request with resolved artist avatar
            vm.open(
                ShareDialogRequest.Entity(
                    tab = RankingTab.ARTISTS,
                    entityId = "costa norte",
                    title = "Costa Norte",
                    artworkUrl = "https://example.com/album-cover.jpg",
                    period = StatsPeriod.Year(2026),
                ),
            )
            advanceUntilIdle()
            val state = vm.uiState.value
            assertEquals("https://example.com/artist-avatar.jpg", state.entityDetail?.artworkUrl)
            assertEquals("https://example.com/artist-avatar.jpg", state.heroArtworkUrl)
            val firstRankingArtwork =
                vm.uiState.value.rankingPage
                    ?.entries
                    ?.firstOrNull()
                    ?.artworkUrl
            assertEquals("https://example.com/artist-avatar.jpg", firstRankingArtwork)

            // Artist ranking: must also enrich ranking entries with artist avatar
            vm.open(
                ShareDialogRequest.Ranking(
                    tab = RankingTab.ARTISTS,
                    period = StatsPeriod.Year(2026),
                ),
            )
            advanceUntilIdle()
            val rankingOnlyArtwork =
                vm.uiState.value.rankingPage
                    ?.entries
                    ?.firstOrNull()
                    ?.artworkUrl
            assertEquals("https://example.com/artist-avatar.jpg", rankingOnlyArtwork)
        }

    @Test
    fun enablesAndDisablesInsightFieldsBasedOnEntityData() =
        runTest(testDispatcher) {
            val statsRepo = createMockStatsRepository()
            val vm = createViewModel(statsRepo = statsRepo)

            // Artist with 18-day streak: ARTIST_STREAK is personal (OFF by default) and enabled
            vm.open(
                ShareDialogRequest.Entity(
                    tab = RankingTab.ARTISTS,
                    entityId = "costa norte",
                    title = "Costa Norte",
                    period = StatsPeriod.Year(2026),
                ),
            )
            advanceUntilIdle()
            assertFalse(ShareEntityField.ARTIST_STREAK in vm.uiState.value.selectedEntityFields)
            assertFalse(ShareEntityField.ARTIST_STREAK in vm.uiState.value.disabledEntityFields)

            // Song with 90% completion: SONG_COMPLETION is ON by default and enabled
            vm.open(
                ShareDialogRequest.Entity(
                    tab = RankingTab.SONGS,
                    entityId = "yt:abc",
                    title = "Camino de vuelta",
                    period = StatsPeriod.Year(2026),
                ),
            )
            advanceUntilIdle()
            assertTrue(ShareEntityField.SONG_COMPLETION in vm.uiState.value.effectiveSelectedFields)
            assertFalse(ShareEntityField.SONG_COMPLETION in vm.uiState.value.disabledEntityFields)

            // Playlist with peakWeekdays = [4, 5]: PLAYLIST_PEAK_DAYS is ON by default and enabled
            vm.open(
                ShareDialogRequest.Entity(
                    tab = RankingTab.PLAYLISTS,
                    entityId = "pl-1",
                    title = "Road trip",
                    period = StatsPeriod.Year(2026),
                ),
            )
            advanceUntilIdle()
            assertTrue(ShareEntityField.PLAYLIST_PEAK_DAYS in vm.uiState.value.effectiveSelectedFields)
            assertFalse(ShareEntityField.PLAYLIST_PEAK_DAYS in vm.uiState.value.disabledEntityFields)
        }

    @Test
    fun hidesUnsupportedFieldsForFormatWithoutLosingStoredPreferences() =
        runTest(testDispatcher) {
            val vm = createViewModel()
            vm.open(
                ShareDialogRequest.Entity(
                    tab = RankingTab.ARTISTS,
                    entityId = "costa norte",
                    title = "Costa Norte",
                    period = StatsPeriod.Year(2026),
                ),
            )
            advanceUntilIdle()

            // In 9:16, monthly chart and record day are available
            assertTrue(ShareEntityField.MONTHLY_CHART in vm.uiState.value.availableEntityFields)
            assertTrue(ShareEntityField.RECORD_DAY in vm.uiState.value.availableEntityFields)
            vm.toggleEntityField(ShareEntityField.RECORD_DAY)
            advanceUntilIdle()
            assertTrue(ShareEntityField.RECORD_DAY in vm.uiState.value.selectedEntityFields)

            // Switch to 1:1 -> unsupported fields disappear from options & effective selection
            vm.selectFormat(ShareCardFormat.SQUARE_1_1)
            advanceUntilIdle()
            assertFalse(ShareEntityField.MONTHLY_CHART in vm.uiState.value.availableEntityFields)
            assertFalse(ShareEntityField.RECORD_DAY in vm.uiState.value.availableEntityFields)
            assertFalse(ShareEntityField.MONTHLY_CHART in vm.uiState.value.effectiveSelectedFields)
            assertFalse(ShareEntityField.RECORD_DAY in vm.uiState.value.effectiveSelectedFields)

            // Unchecking every visible field in 1:1 disables export
            val visibleSelected = vm.uiState.value.effectiveSelectedFields
            for (field in visibleSelected.toList()) {
                vm.toggleEntityField(field)
            }
            advanceUntilIdle()
            assertTrue(vm.uiState.value.isZeroFieldsSelected)
            assertFalse(vm.uiState.value.canExport)

            // Switching back to 9:16 restores previously stored 9:16 fields (monthly chart + record day)
            vm.selectFormat(ShareCardFormat.STORY_9_16)
            advanceUntilIdle()
            assertTrue(ShareEntityField.MONTHLY_CHART in vm.uiState.value.availableEntityFields)
            assertTrue(ShareEntityField.RECORD_DAY in vm.uiState.value.selectedEntityFields)
            assertTrue(ShareEntityField.RECORD_DAY in vm.uiState.value.effectiveSelectedFields)
            assertTrue(vm.uiState.value.canExport)
        }

    @Test
    fun persistsCustomColorAndLinkOverlayWithPublicUrlGuard() =
        runTest(testDispatcher) {
            val settingsRepo = FakeSettingsRepository()
            val vm = createViewModel(settingsRepo = settingsRepo)

            vm.open(
                ShareDialogRequest.Entity(
                    tab = RankingTab.SONGS,
                    entityId = "yt:abc",
                    title = "Camino de vuelta",
                    period = StatsPeriod.Year(2026),
                    publicUrl = "https://music.youtube.com/watch?v=abc",
                ),
            )
            advanceUntilIdle()

            vm.selectCustomColor(0xFFE11D48L)
            vm.selectLinkOverlay(ShareCardLinkOverlay.QR)
            advanceUntilIdle()

            assertEquals(ShareCardStyle.CUSTOM, vm.uiState.value.style)
            assertEquals(0xFFE11D48L, vm.uiState.value.customColorArgb)
            assertEquals(ShareCardLinkOverlay.QR, vm.uiState.value.effectiveLinkOverlay)

            // Re-open with a private entity (no publicUrl): stored preference persists, effective overlay is NONE
            vm.open(
                ShareDialogRequest.Entity(
                    tab = RankingTab.SONGS,
                    entityId = "local:1",
                    title = "Local demo",
                    period = StatsPeriod.Year(2026),
                    publicUrl = null,
                ),
            )
            advanceUntilIdle()
            assertEquals(ShareCardStyle.CUSTOM, vm.uiState.value.style)
            assertEquals(0xFFE11D48L, vm.uiState.value.customColorArgb)
            assertEquals(ShareCardLinkOverlay.QR, vm.uiState.value.linkOverlay)
            assertEquals(ShareCardLinkOverlay.NONE, vm.uiState.value.effectiveLinkOverlay)
        }

    @Test
    fun parsesHexColorsAndMaintainsAccessibleContrastForExtremeCustomColors() {
        assertEquals(0xFFE11D48L, parseShareHexColor("#e11d48"))
        assertEquals(0xFF00FFAA, parseShareHexColor("00ffaa"))
        assertEquals(null, parseShareHexColor("#12345"))
        assertEquals("#E11D48", formatShareHexColor(0xFFE11D48L))

        val extremes = listOf(Color.White, Color.Black, Color(0xFFFFFF00), Color(0xFF6C4DFF))
        for (seed in extremes) {
            val theme =
                ShareCardPalette.resolve(
                    style = ShareCardStyle.CUSTOM,
                    coverPalette = AccentColorExtractor.fallback,
                    customColor = seed,
                )
            val topContrast = ColorUtils.contrastRatio(theme.onSurface, theme.gradientTop)
            val bottomContrast = ColorUtils.contrastRatio(theme.onSurface, theme.gradientBottom)
            assertTrue(topContrast >= 4.5f, "Low top contrast ($topContrast) for $seed")
            assertTrue(bottomContrast >= 4.5f, "Low bottom contrast ($bottomContrast) for $seed")
        }
    }

    @Test
    fun encodedPngContainsNoExifOrTextMetadataChunks() {
        val bitmap = ImageBitmap(width = 32, height = 32)
        val pngBytes = bitmap.encodeToPng()
        assertTrue(pngBytes.size > 8, "PNG bytes should not be empty")
        val expectedSig = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        assertTrue(pngBytes.copyOfRange(0, 8).contentEquals(expectedSig))

        val forbiddenChunks = setOf("eXIf", "tEXt", "zTXt", "iTXt")
        val foundChunks = parsePngChunkTypes(pngBytes)
        assertTrue(foundChunks.contains("IHDR"))
        assertTrue(foundChunks.contains("IEND"))
        assertTrue(
            foundChunks.intersect(forbiddenChunks).isEmpty(),
            "PNG must not contain metadata chunks, found: $foundChunks",
        )
    }

    private fun parsePngChunkTypes(bytes: ByteArray): Set<String> {
        val types = mutableSetOf<String>()
        var offset = 8
        while (offset + 8 <= bytes.size) {
            val length =
                ((bytes[offset].toInt() and 0xFF) shl 24) or
                    ((bytes[offset + 1].toInt() and 0xFF) shl 16) or
                    ((bytes[offset + 2].toInt() and 0xFF) shl 8) or
                    (bytes[offset + 3].toInt() and 0xFF)
            val chunkType = bytes.decodeToString(offset + 4, offset + 8)
            types += chunkType
            offset += 12 + length
            if (chunkType == "IEND") break
        }
        return types
    }

    private fun createViewModel(
        settingsRepo: FakeSettingsRepository = FakeSettingsRepository(),
        statsRepo: StatsRepository = createMockStatsRepository(),
    ): ShareViewModel =
        ShareViewModel(
            getRankingUseCase = GetRankingUseCase(statsRepo),
            getSongStatsDetailUseCase = GetSongStatsDetailUseCase(statsRepo),
            getAlbumStatsDetailUseCase = GetAlbumStatsDetailUseCase(statsRepo),
            getArtistStatsDetailUseCase = GetArtistStatsDetailUseCase(statsRepo),
            getPlaylistStatsDetailUseCase = GetPlaylistStatsDetailUseCase(statsRepo),
            getSettingsUseCase = GetSettingsUseCase(settingsRepo),
            updateSettingsUseCase = UpdateSettingsUseCase(settingsRepo),
            clock = fixedClock,
            useUtcDates = true,
            artworkLoader = { null },
            paletteExtractor = { AccentColorExtractor.fallback },
        )

    private fun createMockStatsRepository(): StatsRepository {
        val sampleTrack =
            Track(
                id = "yt:abc",
                title = "Camino de vuelta",
                artist = "Costa Norte",
                album = "Dos veranos",
                durationMs = 200_000L,
                genres = emptyList(),
                artworkUrl = null,
                sourceId = "abc",
            )
        val repo = mockk<StatsRepository>(relaxed = true)
        coEvery { repo.getRanking(any(), any(), any()) } answers {
            val tab = firstArg<RankingTab>()
            val period = secondArg<StatsPeriod>()
            val sort = thirdArg<RankingSort>()
            RankingPageData(
                tab = tab,
                period = period,
                sort = sort,
                periodTotalMs = 10_000_000L,
                periodTotalPlays = 100,
                entries =
                    listOf(
                        RankingEntry(
                            rank = 1,
                            entityId = "costa norte",
                            title = "Costa Norte",
                            subtitle = "",
                            artworkUrl = "https://example.com/album-cover.jpg",
                            playCount = 3120,
                            totalMs = 142L * 3_600_000L,
                            shareFraction = 0.4f,
                            delta = RankDelta.Same,
                        ),
                    ),
            )
        }
        coEvery { repo.getSongStatsDetail(any(), any()) } answers {
            SongStatsDetail(
                trackId = firstArg(),
                title = "Camino de vuelta",
                artistId = "costa norte",
                artistName = "Costa Norte",
                albumId = "MPREb_123",
                albumTitle = "Dos veranos",
                artworkUrl = null,
                period = secondArg(),
                playCount = 214,
                totalMs = 12L * 3_600_000L,
                firstPlayedUtc = 1_710_201_600_000L,
                lastPlayedUtc = 1_760_000_000_000L,
                recordDay = RecordDayStat("2026-10-14", playCount = 16, totalMs = 3_100_000L),
                completionRate = 0.9f,
                timeByMonth = emptyList(),
                hourlyDistribution = emptyList(),
                peakHour = 23,
                sources = emptyList(),
            )
        }
        coEvery { repo.getAlbumStatsDetail(any(), any(), any()) } answers {
            AlbumStatsDetail(
                albumId = firstArg(),
                title = "Dos veranos",
                artistName = "Costa Norte",
                artworkUrl = null,
                period = secondArg(),
                playCount = 1240,
                totalMs = 21L * 3_600_000L,
                firstPlayedUtc = 1_710_201_600_000L,
                lastPlayedUtc = 1_760_000_000_000L,
                recordDay = RecordDayStat("2026-08-19", playCount = 28, totalMs = 5_400_000L),
                completionRate = 0.85f,
                listenedTrackCount = 8,
                totalAlbumTracks = thirdArg<Int?>() ?: 10,
                timeByMonth = emptyList(),
                hourlyDistribution = emptyList(),
                peakHour = 21,
                sources = emptyList(),
                topTracks = listOf(TrackStat(sampleTrack, 98, 19_000_000L)),
            )
        }
        coEvery { repo.getArtistStatsDetail(any(), any(), any()) } answers {
            ArtistStatsDetail(
                artistId = firstArg(),
                artistName = "Costa Norte",
                artworkUrl = "https://example.com/album-cover.jpg",
                period = secondArg(),
                playCount = 3120,
                totalMs = 142L * 3_600_000L,
                distinctTracksPlayed = 34,
                libraryTrackCount = 40,
                longestStreak = StreakStat(18, "2026-10-01", "2026-10-18"),
                discoveryDateUtc = 1_710_201_600_000L,
                firstTrackTitle = "Camino de vuelta",
                shareOfTotalTime = 0.28f,
                recordDay = RecordDayStat("2026-10-14", playCount = 41, totalMs = 8_200_000L),
                timeByMonth = emptyList(),
                hourlyDistribution = emptyList(),
                peakHour = 23,
                topTracks = listOf(TrackStat(sampleTrack, 214, 45_000_000L)),
                topAlbums = emptyList(),
            )
        }
        coEvery { repo.getPlaylistStatsDetail(any(), any(), any(), any()) } answers {
            PlaylistStatsDetail(
                playlistId = firstArg(),
                playlistName = "Road trip",
                artworkUrl = null,
                isDeleted = false,
                isLocalEditable = arg(3),
                period = secondArg(),
                playCount = 980,
                totalMs = 64L * 3_600_000L,
                shareOfTotalTime = 0.12f,
                lastPlayedUtc = 1_760_000_000_000L,
                distinctTracksPlayed = 72,
                totalPlaylistTracks = 118,
                coverageFraction = 0.61f,
                peakWeekdays = listOf(4, 5),
                topTracks = listOf(TrackStat(sampleTrack, 214, 45_000_000L)),
                neverListenedTracks = emptyList(),
            )
        }
        return repo
    }
}

private class FakeSettingsRepository(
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
