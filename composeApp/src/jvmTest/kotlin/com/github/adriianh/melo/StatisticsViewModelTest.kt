package com.github.adriianh.melo

import com.github.adriianh.core.domain.model.ArtistStat
import com.github.adriianh.core.domain.model.CurrentStatsDate
import com.github.adriianh.core.domain.model.NewVsRepeatArtistsStat
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.StatsSnapshot
import com.github.adriianh.core.domain.model.StreakStat
import com.github.adriianh.core.domain.model.WrappedSummary
import com.github.adriianh.core.domain.repository.StatsRepository
import com.github.adriianh.core.domain.usecase.stats.GetStatsSnapshotUseCase
import com.github.adriianh.core.domain.usecase.stats.GetWrappedSummaryUseCase
import com.github.adriianh.melo.ui.stats.StatisticsViewModel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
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
class StatisticsViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun emptySnapshot(
        period: StatsPeriod,
        playCount: Int,
    ) = StatsSnapshot(
        period = period,
        totalMs = playCount * 180_000L,
        offlineMs = 0L,
        playCount = playCount,
        distinctTracks = playCount,
        distinctArtists = playCount / 2,
        longestStreak = StreakStat(3, "2026-10-01", "2026-10-03"),
        newVsRepeatArtists = NewVsRepeatArtistsStat(2, 1),
        skipRate = 0.1f,
        timeByMonth = emptyList(),
        timeByWeek = emptyList(),
        timeByDay = emptyList(),
        topTracksByMinutes = emptyList(),
        topTracksByPlays = emptyList(),
        topArtistsByMinutes = emptyList(),
        topArtistsByPlays = emptyList(),
        topAlbumsByMinutes = emptyList(),
        topAlbumsByPlays = emptyList(),
        heatmap = emptyList(),
        hourlyDistribution = emptyList(),
        peakHour = 23,
        peakHourShareFraction = 0.2f,
        genres = emptyList(),
        sources = emptyList(),
    )

    @Test
    fun emitsLowDataStateWhenPlayCountUnder20() =
        runTest {
            val repo = mockk<StatsRepository>()
            every { repo.observePlayEventsVersion() } returns emptyFlow()
            coEvery { repo.getStatsSnapshot(any(), any()) } returns emptySnapshot(StatsPeriod.Year(2026), playCount = 12)
            coEvery { repo.getWrappedSummary(any()) } returns null

            val vm =
                StatisticsViewModel(
                    getStatsSnapshotUseCase = GetStatsSnapshotUseCase(repo),
                    getWrappedSummaryUseCase = GetWrappedSummaryUseCase(repo),
                    dateProvider = { CurrentStatsDate(year = 2026, monthNumber = 10) },
                )
            advanceUntilIdle()

            assertTrue(vm.uiState.value.isLowData)
            assertFalse(vm.uiState.value.isWrappedAvailable)
            assertFalse(vm.uiState.value.isWrappedProminent)
        }

    @Test
    fun switchesPeriodAndReloadsSnapshot() =
        runTest {
            val repo = mockk<StatsRepository>()
            every { repo.observePlayEventsVersion() } returns emptyFlow()
            coEvery { repo.getStatsSnapshot(StatsPeriod.Year(2026), any()) } returns
                emptySnapshot(StatsPeriod.Year(2026), playCount = 50)
            coEvery { repo.getStatsSnapshot(StatsPeriod.Last4Weeks, any()) } returns
                emptySnapshot(StatsPeriod.Last4Weeks, playCount = 25)
            coEvery { repo.getWrappedSummary(any()) } returns null

            val vm =
                StatisticsViewModel(
                    getStatsSnapshotUseCase = GetStatsSnapshotUseCase(repo),
                    getWrappedSummaryUseCase = GetWrappedSummaryUseCase(repo),
                    dateProvider = { CurrentStatsDate(year = 2026, monthNumber = 10) },
                )
            advanceUntilIdle()
            val initialSnapshot = vm.uiState.value.snapshot
            assertEquals(50, initialSnapshot?.playCount)

            vm.selectPeriod(StatsPeriod.Last4Weeks)
            advanceUntilIdle()
            val updatedSnapshot = vm.uiState.value.snapshot
            assertEquals(StatsPeriod.Last4Weeks, vm.uiState.value.selectedPeriod)
            assertEquals(25, updatedSnapshot?.playCount)
            assertFalse(vm.uiState.value.isLowData)
        }

    @Test
    fun wrappedBannerIsProminentOnlyInDecember() =
        runTest {
            val repo = mockk<StatsRepository>()
            every { repo.observePlayEventsVersion() } returns emptyFlow()
            val summary = mockk<WrappedSummary>(relaxed = true)
            coEvery { repo.getStatsSnapshot(any(), any()) } returns emptySnapshot(StatsPeriod.Year(2026), playCount = 40)
            coEvery { repo.getWrappedSummary(2026) } returns summary

            val decVm =
                StatisticsViewModel(
                    getStatsSnapshotUseCase = GetStatsSnapshotUseCase(repo),
                    getWrappedSummaryUseCase = GetWrappedSummaryUseCase(repo),
                    dateProvider = { CurrentStatsDate(year = 2026, monthNumber = 12) },
                )
            advanceUntilIdle()
            assertTrue(decVm.uiState.value.isWrappedProminent)
            assertTrue(decVm.uiState.value.isWrappedAvailable)
        }

    @Test
    fun reactivelyAdvancesLowDataProgressAndUnlocksDashboardAt20Plays() =
        runTest {
            val versionFlow = MutableStateFlow(18L)
            var currentPlays = 18
            val summary = mockk<WrappedSummary>(relaxed = true)
            val repo = mockk<StatsRepository>()
            every { repo.observePlayEventsVersion() } returns versionFlow
            coEvery { repo.getStatsSnapshot(any(), any()) } answers {
                emptySnapshot(StatsPeriod.Year(2026), playCount = currentPlays)
            }
            coEvery { repo.getWrappedSummary(2026) } answers {
                if (currentPlays >= 20) summary else null
            }

            val vm =
                StatisticsViewModel(
                    getStatsSnapshotUseCase = GetStatsSnapshotUseCase(repo),
                    getWrappedSummaryUseCase = GetWrappedSummaryUseCase(repo),
                    dateProvider = { CurrentStatsDate(year = 2026, monthNumber = 10) },
                )
            advanceUntilIdle()
            assertTrue(vm.uiState.value.isLowData)
            val snap18 = vm.uiState.value.snapshot
            assertEquals(18, snap18?.playCount)
            assertFalse(vm.uiState.value.isWrappedAvailable)

            currentPlays = 19
            versionFlow.value = 19L
            advanceUntilIdle()
            assertTrue(vm.uiState.value.isLowData)
            val snap19 = vm.uiState.value.snapshot
            assertEquals(19, snap19?.playCount)

            currentPlays = 20
            versionFlow.value = 20L
            advanceUntilIdle()
            assertFalse(vm.uiState.value.isLowData)
            val snap20 = vm.uiState.value.snapshot
            assertEquals(20, snap20?.playCount)
            assertTrue(vm.uiState.value.isWrappedAvailable)
        }

    @Test
    fun resolvesArtistProfilePhotosAsynchronouslyForTopArtists() =
        runTest {
            val repo = mockk<StatsRepository>()
            every { repo.observePlayEventsVersion() } returns emptyFlow()
            coEvery { repo.getWrappedSummary(any()) } returns null
            coEvery { repo.resolveArtistAvatarUrl("Tyler, The Creator") } returns "https://cdn.example/tyler-pfp.jpg"
            coEvery { repo.getStatsSnapshot(any(), any()) } returns
                emptySnapshot(StatsPeriod.Year(2026), playCount = 30).copy(
                    topArtistsByMinutes =
                        listOf(
                            ArtistStat(
                                artist = "Tyler, The Creator",
                                playCount = 15,
                                totalMs = 2_700_000L,
                                artworkUrl = "https://cdn.example/album-cover.jpg",
                            ),
                        ),
                )

            val vm =
                StatisticsViewModel(
                    getStatsSnapshotUseCase = GetStatsSnapshotUseCase(repo),
                    getWrappedSummaryUseCase = GetWrappedSummaryUseCase(repo),
                    dateProvider = { CurrentStatsDate(year = 2026, monthNumber = 10) },
                )
            advanceUntilIdle()

            assertEquals("https://cdn.example/tyler-pfp.jpg", vm.uiState.value.artistAvatars["Tyler, The Creator"])
        }

    @Test
    fun stepsPeriodBackwardForwardAndSelectsNormalizedCustomRange() =
        runTest {
            val repo = mockk<StatsRepository>()
            every { repo.observePlayEventsVersion() } returns emptyFlow()
            coEvery { repo.getWrappedSummary(any()) } returns null
            coEvery { repo.getStatsSnapshot(any(), any()) } answers {
                emptySnapshot(firstArg(), playCount = 30)
            }

            val vm =
                StatisticsViewModel(
                    getStatsSnapshotUseCase = GetStatsSnapshotUseCase(repo),
                    getWrappedSummaryUseCase = GetWrappedSummaryUseCase(repo),
                    dateProvider = { CurrentStatsDate(year = 2026, monthNumber = 12, dayOfMonth = 2) },
                )
            advanceUntilIdle()
            assertEquals(StatsPeriod.Year(2026), vm.uiState.value.selectedPeriod)
            assertFalse(vm.uiState.value.canStepForward)
            val initialRange = vm.uiState.value.displayedDateRange
            assertEquals("2026-01-01", initialRange?.startDateIso)
            assertEquals("2026-12-02", initialRange?.endDateIso)

            vm.stepPeriod(-1)
            advanceUntilIdle()
            assertEquals(StatsPeriod.Year(2025), vm.uiState.value.selectedPeriod)
            assertTrue(vm.uiState.value.canStepForward)
            val prevRange = vm.uiState.value.displayedDateRange
            assertEquals("2025-12-31", prevRange?.endDateIso)

            vm.selectCustomDateRange("2026-03-15", "2026-03-01")
            advanceUntilIdle()
            assertEquals(
                StatsPeriod.Custom("2026-03-01", "2026-03-15"),
                vm.uiState.value.selectedPeriod,
            )
            assertTrue(vm.uiState.value.canStepForward)

            vm.resetPeriod()
            advanceUntilIdle()
            assertEquals(StatsPeriod.Year(2026), vm.uiState.value.selectedPeriod)
        }

    @Test
    fun customRangeWithZeroPlaysMarksEmptyPeriodAndPartialDataShowsDashboard() =
        runTest {
            val emptyCustom = StatsPeriod.Custom("2025-01-01", "2025-01-10")
            val partialCustom = StatsPeriod.Custom("2026-06-01", "2026-06-03")
            val repo = mockk<StatsRepository>()
            every { repo.observePlayEventsVersion() } returns emptyFlow()
            coEvery { repo.getWrappedSummary(any()) } returns null
            coEvery { repo.getStatsSnapshot(StatsPeriod.Year(2026), any()) } returns
                emptySnapshot(StatsPeriod.Year(2026), playCount = 30)
            coEvery { repo.getStatsSnapshot(emptyCustom, any()) } returns
                emptySnapshot(emptyCustom, playCount = 0)
            coEvery { repo.getStatsSnapshot(partialCustom, any()) } returns
                emptySnapshot(partialCustom, playCount = 5)

            val vm =
                StatisticsViewModel(
                    getStatsSnapshotUseCase = GetStatsSnapshotUseCase(repo),
                    getWrappedSummaryUseCase = GetWrappedSummaryUseCase(repo),
                    dateProvider = { CurrentStatsDate(year = 2026, monthNumber = 12, dayOfMonth = 2) },
                )
            advanceUntilIdle()

            vm.selectCustomDateRange("2025-01-01", "2025-01-10")
            advanceUntilIdle()
            assertTrue(vm.uiState.value.isEmptyPeriod)
            assertFalse(vm.uiState.value.isLowData)

            vm.selectCustomDateRange("2026-06-01", "2026-06-03")
            advanceUntilIdle()
            assertFalse(vm.uiState.value.isEmptyPeriod)
            assertFalse(vm.uiState.value.isLowData)
        }
}
