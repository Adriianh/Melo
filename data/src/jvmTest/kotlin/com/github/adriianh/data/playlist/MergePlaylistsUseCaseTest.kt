package com.github.adriianh.data.playlist

import com.github.adriianh.core.domain.model.MergeOrder
import com.github.adriianh.core.domain.model.MergeSourcePlaylist
import com.github.adriianh.core.domain.model.MergeUndoAction
import com.github.adriianh.core.domain.model.PlaylistDestination
import com.github.adriianh.core.domain.model.PlaylistTrackEntry
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.repository.PlaylistRepository
import com.github.adriianh.core.domain.repository.RemoteLibraryRepository
import com.github.adriianh.core.domain.usecase.library.MergePlaylistsUseCase
import com.github.adriianh.core.domain.usecase.library.TrackDuplicateDetector
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MergePlaylistsUseCaseTest {
    private val playlistRepo = mockk<PlaylistRepository>(relaxed = true)
    private val remoteRepo = mockk<RemoteLibraryRepository>(relaxed = true)
    private val useCase = MergePlaylistsUseCase(playlistRepo, remoteRepo)

    private fun track(
        id: String,
        title: String = "Title $id",
        artist: String = "Artist $id",
        durationMs: Long = 180_000L,
        sourceId: String? = id,
    ) = Track(
        id = id,
        title = title,
        artist = artist,
        album = "Album",
        durationMs = durationMs,
        genres = emptyList(),
        artworkUrl = null,
        sourceId = sourceId,
    )

    @Test
    fun `detects duplicates across prefixes and normalized title plus artist keeping first occurrence`() {
        val a =
            MergeSourcePlaylist(
                id = "local:1",
                name = "Road trip",
                isLocal = true,
                localPlaylistId = 1L,
                entries =
                    listOf(
                        PlaylistTrackEntry(track("piped:abc", "Humo Azul", "Costa Norte"), 100L),
                        PlaylistTrackEntry(track("t2", "Cuatro Estaciones", "Mar de Fondo"), 200L),
                    ),
            )
        val b =
            MergeSourcePlaylist(
                id = "local:2",
                name = "weird core",
                isLocal = true,
                localPlaylistId = 2L,
                entries =
                    listOf(
                        PlaylistTrackEntry(track("abc", "Humo Azul", "Costa Norte"), 300L),
                        PlaylistTrackEntry(
                            track("different_id", "Cuatro Estaciones!", "costa? no, Mar de Fondo".let { "Mar de Fondo" }),
                            400L,
                        ),
                        PlaylistTrackEntry(track("t5", "Marea Alta", "Halcyon Bay"), 500L),
                    ),
            )

        val entries = useCase.buildEntries(listOf(a, b), downloadedTrackIds = setOf("abc"))

        assertEquals(5, entries.size)
        assertTrue(entries[0].isDuplicate && entries[0].isFirstOccurrence)
        assertTrue(entries[1].isDuplicate && entries[1].isFirstOccurrence)
        assertTrue(entries[2].isDuplicate && !entries[2].isFirstOccurrence)
        assertTrue(entries[3].isDuplicate && !entries[3].isFirstOccurrence)
        assertFalse(entries[4].isDuplicate)
        assertTrue(entries[0].isDownloaded)
        assertTrue(entries[2].isDownloaded)
    }

    @Test
    fun `supports ordering across 3 playlists including sequential, interleave, date, and deterministic shuffle`() {
        val s1 =
            MergeSourcePlaylist(
                id = "s1",
                name = "One",
                isLocal = true,
                entries =
                    listOf(
                        PlaylistTrackEntry(track("a1"), 10L),
                        PlaylistTrackEntry(track("a2"), 40L),
                    ),
            )
        val s2 =
            MergeSourcePlaylist(
                id = "s2",
                name = "Two",
                isLocal = true,
                entries = listOf(PlaylistTrackEntry(track("b1"), 50L)),
            )
        val s3 =
            MergeSourcePlaylist(
                id = "s3",
                name = "Three",
                isLocal = true,
                entries = listOf(PlaylistTrackEntry(track("c1"), 20L)),
            )

        val base = useCase.buildEntries(listOf(s1, s2, s3), emptySet())

        assertEquals(listOf("a1", "a2", "b1", "c1"), useCase.applyOrder(base, MergeOrder.SEQUENTIAL).map { it.track.id })
        assertEquals(listOf("a1", "b1", "c1", "a2"), useCase.applyOrder(base, MergeOrder.INTERLEAVE).map { it.track.id })
        assertEquals(listOf("b1", "a2", "c1", "a1"), useCase.applyOrder(base, MergeOrder.BY_DATE_ADDED).map { it.track.id })

        val shuffledA = useCase.applyOrder(base, MergeOrder.SHUFFLE, Random(42)).map { it.track.id }
        val shuffledB = useCase.applyOrder(base, MergeOrder.SHUFFLE, Random(42)).map { it.track.id }
        assertEquals(shuffledA, shuffledB)
        assertEquals(setOf("a1", "a2", "b1", "c1"), shuffledA.toSet())
        assertEquals("One + Two + Three", useCase.suggestMergedName(listOf(s1, s2, s3)))
    }

    @Test
    fun `create local playlist writes atomically and undo deletes created playlist`() =
        runTest {
            val tracks = listOf(track("t1"), track("t2"))
            coEvery { playlistRepo.createPlaylistWithTracks("Mix", tracks, any()) } returns 99L

            val result = useCase.createMergedPlaylist("Mix", tracks, PlaylistDestination.LOCAL).getOrThrow()

            assertEquals(2, result.addedCount)
            assertEquals("local:99", result.createdPlaylistId)
            assertEquals(MergeUndoAction.DeleteCreatedLocalPlaylist(99L), result.undoAction)

            useCase.undo(result.undoAction!!).getOrThrow()
            coVerify { playlistRepo.deletePlaylist(99L) }
        }

    @Test
    fun `create remote playlist skips local-only tracks and reports count`() =
        runTest {
            val remoteTrack = track("yt123", sourceId = "yt123")
            val localOnly = track("local:file1", sourceId = null)
            coEvery { remoteRepo.createRemotePlaylist("Remote Mix") } returns Result.success("PL_NEW")
            coEvery { remoteRepo.addTrackToRemotePlaylist("PL_NEW", "yt123") } returns Result.success("SET_1")

            val result =
                useCase.createMergedPlaylist("Remote Mix", listOf(remoteTrack, localOnly), PlaylistDestination.YOUTUBE_MUSIC).getOrThrow()

            assertEquals(1, result.addedCount)
            assertEquals(1, result.skippedLocalOnlyCount)
            assertEquals("PL_NEW", result.createdPlaylistId)
            assertEquals(MergeUndoAction.DeleteCreatedRemotePlaylist("PL_NEW"), result.undoAction)
            assertEquals("yt123", TrackDuplicateDetector.canonicalTrackId(remoteTrack))
        }
}
