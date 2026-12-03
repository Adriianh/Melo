package com.github.adriianh.melo

import com.github.adriianh.core.domain.model.CurrentStatsDate
import com.github.adriianh.core.domain.model.RankDelta
import com.github.adriianh.core.domain.model.RankingEntry
import com.github.adriianh.core.domain.model.RankingPageData
import com.github.adriianh.core.domain.model.RankingSort
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.usecase.stats.GetRankingUseCase
import com.github.adriianh.melo.ui.stats.rankings.RankingsViewModel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class RankingsViewModelTest {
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

    private fun sampleEntry(
        rank: Int,
        id: String,
        title: String,
        subtitle: String = "Artist",
    ) = RankingEntry(
        rank = rank,
        entityId = id,
        title = title,
        subtitle = subtitle,
        artworkUrl = null,
        playCount = 100 - rank,
        totalMs = (100 - rank) * 60_000L,
        shareFraction = 0.25f,
        delta = RankDelta.Up(1),
    )

    private fun createViewModel(useCase: GetRankingUseCase): RankingsViewModel =
        RankingsViewModel(
            getRankingUseCase = useCase,
            dateProvider = { fixedDate },
        )

    @Test
    fun switchesTabsAndSortOrder() =
        runTest {
            val useCase = mockk<GetRankingUseCase>(relaxed = true)
            every { useCase.observeUpdates() } returns emptyFlow()
            coEvery { useCase.invoke(RankingTab.SONGS, any(), RankingSort.MINUTES) } returns
                RankingPageData(
                    tab = RankingTab.SONGS,
                    period = StatsPeriod.Year(2026),
                    sort = RankingSort.MINUTES,
                    periodTotalMs = 10_000_000L,
                    periodTotalPlays = 50,
                    entries = listOf(sampleEntry(1, "s1", "Humo azul")),
                )
            coEvery { useCase.invoke(RankingTab.ARTISTS, any(), RankingSort.MINUTES) } returns
                RankingPageData(
                    tab = RankingTab.ARTISTS,
                    period = StatsPeriod.Year(2026),
                    sort = RankingSort.MINUTES,
                    periodTotalMs = 10_000_000L,
                    periodTotalPlays = 50,
                    entries = listOf(sampleEntry(1, "a1", "Costa Norte", "")),
                )
            coEvery { useCase.invoke(RankingTab.ARTISTS, any(), RankingSort.PLAYS) } returns
                RankingPageData(
                    tab = RankingTab.ARTISTS,
                    period = StatsPeriod.Year(2026),
                    sort = RankingSort.PLAYS,
                    periodTotalMs = 10_000_000L,
                    periodTotalPlays = 50,
                    entries = listOf(sampleEntry(1, "a2", "Halcyon Bay", "")),
                )

            val vm = createViewModel(useCase)
            vm.initialize(RankingTab.SONGS, StatsPeriod.Year(2026))
            advanceUntilIdle()
            val songs = vm.uiState.value.allEntries
            assertEquals("s1", songs.first().entityId)

            vm.selectTab(RankingTab.ARTISTS)
            advanceUntilIdle()
            assertEquals(RankingTab.ARTISTS, vm.uiState.value.selectedTab)
            val artists = vm.uiState.value.allEntries
            assertEquals("a1", artists.first().entityId)

            vm.selectSort(RankingSort.PLAYS)
            advanceUntilIdle()
            assertEquals(RankingSort.PLAYS, vm.uiState.value.selectedSort)
            val artistsByPlays = vm.uiState.value.allEntries
            assertEquals("a2", artistsByPlays.first().entityId)
        }

    @Test
    fun inRankingSearchFiltersWithoutChangingRanks() =
        runTest {
            val useCase = mockk<GetRankingUseCase>(relaxed = true)
            every { useCase.observeUpdates() } returns emptyFlow()
            coEvery { useCase.invoke(any(), any(), any()) } returns
                RankingPageData(
                    tab = RankingTab.SONGS,
                    period = StatsPeriod.Year(2026),
                    sort = RankingSort.MINUTES,
                    periodTotalMs = 10_000_000L,
                    periodTotalPlays = 50,
                    entries =
                        listOf(
                            sampleEntry(1, "s1", "Humo azul", "Costa Norte"),
                            sampleEntry(2, "s2", "Marea alta", "Halcyon Bay"),
                            sampleEntry(3, "s3", "Cuatro estaciones", "Mar de Fondo"),
                            sampleEntry(4, "s4", "Valle alto", "Costa Norte"),
                        ),
                )

            val vm = createViewModel(useCase)
            vm.initialize(RankingTab.SONGS, StatsPeriod.Year(2026))
            advanceUntilIdle()
            assertTrue(vm.uiState.value.showPodium)

            vm.updateSearchQuery("valle")
            val state = vm.uiState.value
            assertFalse(state.showPodium)
            assertEquals(1, state.filteredEntries.size)
            assertEquals(4, state.filteredEntries.single().rank)
            assertEquals("s4", state.filteredEntries.single().entityId)
        }

    @Test
    fun emitsLowDataWhenPeriodPlaysUnder20() =
        runTest {
            val useCase = mockk<GetRankingUseCase>(relaxed = true)
            every { useCase.observeUpdates() } returns emptyFlow()
            coEvery { useCase.invoke(any(), any(), any()) } returns
                RankingPageData(
                    tab = RankingTab.SONGS,
                    period = StatsPeriod.Year(2026),
                    sort = RankingSort.MINUTES,
                    periodTotalMs = 600_000L,
                    periodTotalPlays = 5,
                    entries = listOf(sampleEntry(1, "s1", "Humo azul")),
                )

            val vm = createViewModel(useCase)
            vm.initialize(RankingTab.SONGS, StatsPeriod.Year(2026))
            advanceUntilIdle()
            assertTrue(vm.uiState.value.isLowData)
        }

    @Test
    fun restoresStateFromNavigationSnapshot() =
        runTest {
            val useCase = mockk<GetRankingUseCase>(relaxed = true)
            every { useCase.observeUpdates() } returns emptyFlow()
            coEvery { useCase.invoke(RankingTab.ALBUMS, StatsPeriod.AllTime, RankingSort.PLAYS) } returns
                RankingPageData(
                    tab = RankingTab.ALBUMS,
                    period = StatsPeriod.AllTime,
                    sort = RankingSort.PLAYS,
                    periodTotalMs = 5_000_000L,
                    periodTotalPlays = 42,
                    entries =
                        listOf(
                            sampleEntry(1, "alb-1", "Humo azul"),
                            sampleEntry(2, "alb-2", "Dos veranos"),
                        ),
                )

            val vm = createViewModel(useCase)
            vm.initialize(
                tab = RankingTab.ALBUMS,
                period = StatsPeriod.AllTime,
                sort = RankingSort.PLAYS,
                searchQuery = "veranos",
                selectedEntityId = "alb-2",
            )
            advanceUntilIdle()

            val state = vm.uiState.value
            assertEquals(RankingTab.ALBUMS, state.selectedTab)
            assertEquals(StatsPeriod.AllTime, state.selectedPeriod)
            assertEquals(RankingSort.PLAYS, state.selectedSort)
            assertEquals("veranos", state.searchQuery)
            assertEquals("alb-2", state.selectedEntityId)
            assertEquals(1, state.filteredEntries.size)
            assertEquals("alb-2", state.filteredEntries.first().entityId)
        }
}
