package com.github.adriianh.core.domain.usecase.library

import com.github.adriianh.core.domain.model.Playlist
import com.github.adriianh.core.domain.model.PlaylistIdentity
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.repository.PlaylistRepository
import com.github.adriianh.core.domain.repository.RemoteLibraryRepository
import kotlinx.coroutines.flow.Flow

class GetPlaylistsUseCase(
    private val repository: PlaylistRepository,
) {
    operator fun invoke(): Flow<List<Playlist>> = repository.getPlaylists()
}

class GetPlaylistTracksUseCase(
    private val repository: PlaylistRepository,
) {
    operator fun invoke(playlistId: Long): Flow<List<Track>> = repository.getPlaylistTracks(playlistId)
}

class CreatePlaylistUseCase(
    private val repository: PlaylistRepository,
) {
    suspend operator fun invoke(
        name: String,
        identity: PlaylistIdentity = PlaylistIdentity(),
        remoteId: String? = null,
    ): Long {
        val localId = repository.createPlaylist(name.trim(), identity)
        if (!remoteId.isNullOrBlank()) {
            repository.updatePlaylistRemoteId(localId, remoteId)
        }
        return localId
    }
}

class RenamePlaylistUseCase(
    private val repository: PlaylistRepository,
) {
    suspend operator fun invoke(
        id: Long,
        name: String,
    ) = repository.renamePlaylist(id, name.trim())
}

class UpdatePlaylistIdentityUseCase(
    private val repository: PlaylistRepository,
) {
    suspend operator fun invoke(
        id: Long,
        name: String,
        identity: PlaylistIdentity,
    ) = repository.updatePlaylistIdentity(id, name.trim(), identity)
}

class GetRemotePlaylistIdentitiesUseCase(
    private val repository: PlaylistRepository,
) {
    operator fun invoke(): Flow<Map<String, PlaylistIdentity>> = repository.getRemotePlaylistIdentities()
}

class UpsertRemotePlaylistIdentityUseCase(
    private val repository: PlaylistRepository,
) {
    suspend operator fun invoke(
        playlistId: String,
        identity: PlaylistIdentity,
    ) = repository.upsertRemotePlaylistIdentity(playlistId, identity)
}

class DeleteRemotePlaylistIdentityUseCase(
    private val repository: PlaylistRepository,
) {
    suspend operator fun invoke(playlistId: String) = repository.deleteRemotePlaylistIdentity(playlistId)
}

class DeletePlaylistUseCase(
    private val repository: PlaylistRepository,
) {
    suspend operator fun invoke(id: Long) = repository.deletePlaylist(id)
}

sealed interface DeleteLocalPlaylistResult {
    data object Deleted : DeleteLocalPlaylistResult

    data class RemoteDeleteFailed(
        val localPlaylistId: Long,
        val remotePlaylistId: String,
        val error: Throwable,
    ) : DeleteLocalPlaylistResult
}

class DeleteSyncedPlaylistUseCase(
    private val playlistRepository: PlaylistRepository,
    private val remoteLibraryRepository: RemoteLibraryRepository? = null,
) {
    suspend operator fun invoke(
        id: Long,
        forceLocalOnly: Boolean = false,
    ): DeleteLocalPlaylistResult {
        if (!forceLocalOnly) {
            val remoteId = playlistRepository.getPlaylistRemoteId(id)
            if (!remoteId.isNullOrBlank() && remoteLibraryRepository != null) {
                val remoteResult = remoteLibraryRepository.deleteRemotePlaylist(remoteId)
                if (remoteResult.isFailure) {
                    return DeleteLocalPlaylistResult.RemoteDeleteFailed(
                        localPlaylistId = id,
                        remotePlaylistId = remoteId,
                        error = remoteResult.exceptionOrNull() ?: IllegalStateException("Remote delete failed"),
                    )
                }
                playlistRepository.deleteRemotePlaylistIdentity(remoteId)
            }
        }
        playlistRepository.deletePlaylist(id)
        return DeleteLocalPlaylistResult.Deleted
    }
}

class AddTrackToPlaylistUseCase(
    private val repository: PlaylistRepository,
) {
    suspend operator fun invoke(
        playlistId: Long,
        track: Track,
    ) = repository.addTrackToPlaylist(playlistId, track)
}

class AddTracksToPlaylistUseCase(
    private val repository: PlaylistRepository,
) {
    suspend operator fun invoke(
        playlistId: Long,
        tracks: List<Track>,
        skipDuplicates: Boolean = true,
    ): Int = repository.addTracksToPlaylist(playlistId, tracks, skipDuplicates)
}

class RemoveTrackFromPlaylistUseCase(
    private val repository: PlaylistRepository,
) {
    suspend operator fun invoke(
        playlistId: Long,
        trackId: String,
    ) = repository.removeTrackFromPlaylist(playlistId, trackId)
}

class GetPlaylistIdsForTrackUseCase(
    private val repository: PlaylistRepository,
) {
    operator fun invoke(trackId: String): Flow<Set<Long>> = repository.getPlaylistIdsForTrack(trackId)
}

class ReorderPlaylistTracksUseCase(
    private val repository: PlaylistRepository,
) {
    suspend operator fun invoke(
        playlistId: Long,
        trackIds: List<String>,
    ) = repository.reorderPlaylistTracks(playlistId, trackIds)
}
