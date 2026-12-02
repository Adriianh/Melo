package com.github.adriianh.melo

import androidx.compose.ui.graphics.Color
import com.github.adriianh.core.domain.model.WrappedSummary
import com.github.adriianh.core.domain.repository.StatsRepository
import com.github.adriianh.core.domain.usecase.stats.GetWrappedSummaryUseCase
import com.github.adriianh.melo.ui.wrapped.WrappedViewModel
import com.github.adriianh.melo.ui.wrapped.shouldDisableWrappedAutoAdvance
import com.github.adriianh.melo.util.AccentPalette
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class WrappedViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadsCachedWrappedSummaryAndDerivesPalette() =
        runTest {
            val repo = mockk<StatsRepository>()
            val summary =
                WrappedSummary(
                    year = 2026,
                    totalMs = 52_340L * 60_000L,
                    playCount = 120,
                    distinctTracks = 45,
                    distinctArtists = 18,
                    peakMonthKey = "2026-10",
                    peakMonthMs = 92L * 3_600_000L,
                    monthlyTotalsMs = List(12) { 10L * 3_600_000L },
                    topTracks = emptyList(),
                    topArtists = emptyList(),
                    hourlyDistribution = emptyList(),
                    peakHour = 23,
                    peakHourShareFraction = 0.14f,
                    genres = emptyList(),
                    secondaryWeekdayGenre = null,
                    heroArtworkUrl = "https://example.com/art.jpg",
                )
            coEvery { repo.getWrappedSummary(2026) } returns summary

            var extractedUrl: String? = null
            val vm =
                WrappedViewModel(
                    year = 2026,
                    getWrappedSummaryUseCase = GetWrappedSummaryUseCase(repo),
                    paletteExtractor = { url ->
                        extractedUrl = url
                        AccentPalette(Color(0xFF38BDF8), Color.Black, Color(0xFF38BDF8))
                    },
                )
            advanceUntilIdle()

            assertFalse(vm.uiState.value.isLoading)
            assertNotNull(vm.uiState.value.summary)
            assertEquals("https://example.com/art.jpg", extractedUrl)
        }

    @Test
    fun exposesInsufficientDataWhenSummaryIsNull() =
        runTest {
            val repo = mockk<StatsRepository>()
            coEvery { repo.getWrappedSummary(2026) } returns null

            val vm =
                WrappedViewModel(
                    year = 2026,
                    getWrappedSummaryUseCase = GetWrappedSummaryUseCase(repo),
                    paletteExtractor = { AccentPalette(Color.Red, Color.White, Color.Red) },
                )
            advanceUntilIdle()

            assertFalse(vm.uiState.value.isLoading)
            assertNull(vm.uiState.value.summary)
        }

    @Test
    fun autoAdvanceDisabledWhenReduceMotionOrScreenReaderOn() {
        assertFalse(shouldDisableWrappedAutoAdvance(false, false, false))
        assertTrue(shouldDisableWrappedAutoAdvance(true, false, false))
        assertTrue(shouldDisableWrappedAutoAdvance(false, true, false))
        assertTrue(shouldDisableWrappedAutoAdvance(false, false, true))
    }
}
