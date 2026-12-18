package com.github.adriianh.data.playlist

import com.github.adriianh.core.domain.repository.PlaylistRepository
import com.github.adriianh.core.domain.repository.RemoteLibraryRepository
import com.github.adriianh.core.domain.usecase.library.DeleteLocalPlaylistResult
import com.github.adriianh.core.domain.usecase.library.DeleteSyncedPlaylistUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class DeleteSyncedPlaylistUseCaseTest {
    private val playlistRepo = mockk<PlaylistRepository>(relaxed = true)
    private val remoteRepo = mockk<RemoteLibraryRepository>(relaxed = true)

    @Test
    fun `deletes local-only playlist without calling remote`() =
        runTest {
            coEvery { playlistRepo.getPlaylistRemoteId(1L) } returns null
            val useCase = DeleteSyncedPlaylistUseCase(playlistRepo, remoteRepo)

            val result = useCase(1L)

            assertEquals(DeleteLocalPlaylistResult.Deleted, result)
            coVerify(exactly = 0) { remoteRepo.deleteRemotePlaylist(any()) }
            coVerify(exactly = 1) { playlistRepo.deletePlaylist(1L) }
        }

    @Test
    fun `deletes remote and local when synced playlist remote delete succeeds`() =
        runTest {
            coEvery { playlistRepo.getPlaylistRemoteId(2L) } returns "PL_SYNCED"
            coEvery { remoteRepo.deleteRemotePlaylist("PL_SYNCED") } returns Result.success(Unit)
            val useCase = DeleteSyncedPlaylistUseCase(playlistRepo, remoteRepo)

            val result = useCase(2L)

            assertEquals(DeleteLocalPlaylistResult.Deleted, result)
            coVerify(exactly = 1) { remoteRepo.deleteRemotePlaylist("PL_SYNCED") }
            coVerify(exactly = 1) { playlistRepo.deleteRemotePlaylistIdentity("PL_SYNCED") }
            coVerify(exactly = 1) { playlistRepo.deletePlaylist(2L) }
        }

    @Test
    fun `keeps local playlist and returns RemoteDeleteFailed when remote delete fails`() =
        runTest {
            val error = IllegalStateException("offline")
            coEvery { playlistRepo.getPlaylistRemoteId(3L) } returns "PL_OFFLINE"
            coEvery { remoteRepo.deleteRemotePlaylist("PL_OFFLINE") } returns Result.failure(error)
            val useCase = DeleteSyncedPlaylistUseCase(playlistRepo, remoteRepo)

            val result = useCase(3L)

            val failed = assertIs<DeleteLocalPlaylistResult.RemoteDeleteFailed>(result)
            assertEquals(3L, failed.localPlaylistId)
            assertEquals("PL_OFFLINE", failed.remotePlaylistId)
            coVerify(exactly = 0) { playlistRepo.deletePlaylist(any()) }
            coVerify(exactly = 0) { playlistRepo.deleteRemotePlaylistIdentity(any()) }
        }

    @Test
    fun `forceLocalOnly deletes locally without calling remote`() =
        runTest {
            coEvery { playlistRepo.getPlaylistRemoteId(4L) } returns "PL_KEEP_REMOTE"
            val useCase = DeleteSyncedPlaylistUseCase(playlistRepo, remoteRepo)

            val result = useCase(4L, forceLocalOnly = true)

            assertEquals(DeleteLocalPlaylistResult.Deleted, result)
            coVerify(exactly = 0) { remoteRepo.deleteRemotePlaylist(any()) }
            coVerify(exactly = 1) { playlistRepo.deletePlaylist(4L) }
        }
}
