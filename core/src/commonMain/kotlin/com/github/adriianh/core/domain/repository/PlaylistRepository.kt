package com.github.adriianh.core.domain.repository

import com.github.adriianh.core.domain.model.Playlist
import com.github.adriianh.core.domain.model.PlaylistIdentity
import com.github.adriianh.core.domain.model.PlaylistTrackEntry
import com.github.adriianh.core.domain.model.Track
import kotlinx.coroutines.flow.Flow

@Suppress("TooManyFunctions")
interface PlaylistRepository {
    fun getPlaylists(): Flow<List<Playlist>>

    fun getPlaylistTracks(playlistId: Long): Flow<List<Track>>

    fun getPlaylistTrackEntries(playlistId: Long): Flow<List<PlaylistTrackEntry>>

    suspend fun createPlaylist(
        name: String,
        identity: PlaylistIdentity = PlaylistIdentity(),
    ): Long

    suspend fun createPlaylistWithTracks(
        name: String,
        tracks: List<Track>,
        identity: PlaylistIdentity = PlaylistIdentity(),
    ): Long

    suspend fun renamePlaylist(
        id: Long,
        name: String,
    )

    suspend fun updatePlaylistIdentity(
        id: Long,
        name: String,
        identity: PlaylistIdentity,
    )

    suspend fun deletePlaylist(id: Long)

    suspend fun getPlaylistRemoteId(id: Long): String? = null

    suspend fun updatePlaylistRemoteId(
        id: Long,
        remoteId: String?,
    ) = Unit

    suspend fun addTrackToPlaylist(
        playlistId: Long,
        track: Track,
    )

    suspend fun addTracksToPlaylist(
        playlistId: Long,
        tracks: List<Track>,
        skipDuplicates: Boolean = true,
    ): Int

    suspend fun removeTrackFromPlaylist(
        playlistId: Long,
        trackId: String,
    )

    suspend fun reorderPlaylistTracks(
        playlistId: Long,
        trackIds: List<String>,
    )

    fun getPlaylistIdsForTrack(trackId: String): Flow<Set<Long>>

    fun getRemotePlaylistIdentities(): Flow<Map<String, PlaylistIdentity>>

    suspend fun upsertRemotePlaylistIdentity(
        playlistId: String,
        identity: PlaylistIdentity,
    )

    suspend fun deleteRemotePlaylistIdentity(playlistId: String)

    suspend fun getDismissedSuggestionIds(playlistId: String): Set<String>

    suspend fun dismissSuggestion(
        playlistId: String,
        trackId: String,
    )

    suspend fun clearDismissedSuggestions(playlistId: String)
}
