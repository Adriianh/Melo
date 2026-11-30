package com.github.adriianh.melo.ui.playlist.merge

import com.github.adriianh.core.domain.model.MergeDurationFilter
import com.github.adriianh.core.domain.model.MergeSourcePlaylist
import com.github.adriianh.core.domain.model.PlaylistTrackEntry
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.repository.OfflineRepository
import com.github.adriianh.core.domain.repository.PlaylistRepository
import com.github.adriianh.core.domain.usecase.library.MergePlaylistsUseCase
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MergeReviewViewModelTest {
    private val playlistRepo = mockk<PlaylistRepository>(relaxed = true)
    private val offlineRepo = mockk<OfflineRepository>(relaxed = true)
    private val mergeUseCase = MergePlaylistsUseCase(playlistRepo)

    private fun track(
        id: String,
        title: String,
        artist: String,
        durationMs: Long,
        genres: List<String> = emptyList(),
    ) = Track(
        id = id,
        title = title,
        artist = artist,
        album = "Album",
        durationMs = durationMs,
        genres = genres,
        artworkUrl = null,
        sourceId = id,
    )

    @Test
    fun `filters and bulk actions apply strictly to visible set and track modified exclusions`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            coEvery { offlineRepo.getOfflineTracks() } returns emptyList()

            val vm =
                MergeReviewViewModel(
                    mergeUseCase = mergeUseCase,
                    playlistRepository = playlistRepo,
                    offlineRepository = offlineRepo,
                    ioDispatcher = dispatcher,
                )

            val s1 =
                MergeSourcePlaylist(
                    id = "local:1",
                    name = "Road trip",
                    isLocal = true,
                    localPlaylistId = 1L,
                    tags = listOf("mood_relax"),
                    entries =
                        listOf(
                            PlaylistTrackEntry(track("t1", "Short Song", "Alpha", 120_000L, listOf("Indie")), 10L),
                            PlaylistTrackEntry(track("t2", "Shared Song", "Beta", 240_000L, listOf("Rock")), 20L),
                        ),
                )
            val s2 =
                MergeSourcePlaylist(
                    id = "local:2",
                    name = "weird core",
                    isLocal = true,
                    localPlaylistId = 2L,
                    entries =
                        listOf(
                            PlaylistTrackEntry(track("t2", "Shared Song", "Beta", 240_000L, listOf("Rock")), 30L),
                            PlaylistTrackEntry(track("t3", "Long Epic", "Alpha", 400_000L, listOf("Indie")), 40L),
                        ),
                )

            vm.openWithSources(listOf(s1, s2), canCreateRemote = true)
            advanceUntilIdle()

            // Default removeDuplicates = ON -> 3 included, 1 excluded (the second occurrence of t2)
            assertEquals(4, vm.uiState.value.totalCount)
            assertEquals(3, vm.uiState.value.includedCount)
            assertEquals(1, vm.uiState.value.excludedCount)
            assertFalse(vm.uiState.value.hasModifiedExclusions)

            // Filter by artist = Alpha -> only t1 and t3 visible
            vm.updateFilters { it.copy(artist = "Alpha") }
            assertEquals(
                listOf("t1", "t3"),
                vm.uiState.value.visibleEntries
                    .map { it.track.id },
            )

            // Invert visible -> t1 and t3 become excluded, t2 occurrences remain untouched
            vm.invertVisibleSelection()
            assertTrue(vm.uiState.value.hasModifiedExclusions)
            assertEquals(1, vm.uiState.value.includedCount)
            assertEquals(3, vm.uiState.value.excludedCount)

            // Select all visible -> t1 and t3 included again
            vm.selectAllVisible()
            assertEquals(3, vm.uiState.value.includedCount)

            // Filter by duration > 5 min -> only t3 visible
            vm.updateFilters { it.copy(artist = null, duration = MergeDurationFilter.OVER_5_MIN) }
            assertEquals(
                listOf("t3"),
                vm.uiState.value.visibleEntries
                    .map { it.track.id },
            )

            // Disable removeDuplicates and exclude visible duplicates
            vm.updateFilters { it.copy(duration = MergeDurationFilter.ANY, onlyDuplicates = true) }
            vm.setRemoveDuplicates(false)
            assertEquals(4, vm.uiState.value.includedCount)
            assertEquals(1, vm.uiState.value.visibleDuplicateCount)

            vm.excludeVisibleDuplicates()
            assertEquals(3, vm.uiState.value.includedCount)
            assertEquals(1, vm.uiState.value.lastExcludedCountAnnouncement)
        }
}
