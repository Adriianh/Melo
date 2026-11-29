package com.github.adriianh.core.domain.repository

import com.github.adriianh.core.domain.model.AccountProfile
import com.github.adriianh.core.domain.model.HistoryEntry
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.search.SearchResult
import kotlinx.coroutines.flow.SharedFlow

sealed interface LibraryUpdateEvent {
    data class TrackLiked(
        val videoId: String,
        val isLiked: Boolean,
    ) : LibraryUpdateEvent

    data class AlbumSaved(
        val browseId: String,
        val isSaved: Boolean,
    ) : LibraryUpdateEvent

    data class PlaylistSaved(
        val playlistId: String,
        val isSaved: Boolean,
    ) : LibraryUpdateEvent

    data class PlaylistCreated(
        val playlistId: String,
        val title: String,
    ) : LibraryUpdateEvent

    data class PlaylistRenamed(
        val playlistId: String,
        val newTitle: String,
    ) : LibraryUpdateEvent

    data class PlaylistDeleted(
        val playlistId: String,
    ) : LibraryUpdateEvent

    data class ArtistSubscribed(
        val channelId: String,
        val isSubscribed: Boolean,
    ) : LibraryUpdateEvent
}

@Suppress("TooManyFunctions")
interface RemoteLibraryRepository {
    val libraryUpdates: SharedFlow<LibraryUpdateEvent>

    suspend fun getAccountProfile(): Result<AccountProfile>

    suspend fun getUserPlaylists(): Result<List<SearchResult.Playlist>>

    suspend fun getLikedSongs(): Result<List<Track>>

    suspend fun getUserArtists(): Result<List<SearchResult.Artist>>

    suspend fun getUserAlbums(): Result<List<SearchResult.Album>>

    suspend fun getRemoteHistory(): Result<List<HistoryEntry>>

    suspend fun toggleLike(
        videoId: String,
        isLiked: Boolean,
    ): Result<Unit>

    suspend fun toggleLikeAlbum(
        browseId: String,
        isLiked: Boolean,
    ): Result<Unit>

    suspend fun toggleLikePlaylist(
        playlistId: String,
        isLiked: Boolean,
    ): Result<Unit>

    suspend fun subscribeChannel(
        channelId: String,
        isSubscribed: Boolean,
    ): Result<Unit>

    suspend fun createRemotePlaylist(title: String): Result<String>

    suspend fun renameRemotePlaylist(
        playlistId: String,
        newTitle: String,
    ): Result<Unit>

    suspend fun deleteRemotePlaylist(playlistId: String): Result<Unit>

    suspend fun addTrackToRemotePlaylist(
        playlistId: String,
        videoId: String,
    ): Result<String?>

    suspend fun removeTrackFromRemotePlaylist(
        playlistId: String,
        videoId: String,
        setVideoId: String,
    ): Result<Unit>
}
