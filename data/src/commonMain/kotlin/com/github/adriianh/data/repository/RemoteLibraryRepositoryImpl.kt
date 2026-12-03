package com.github.adriianh.data.repository

import com.github.adriianh.core.domain.model.AccountProfile
import com.github.adriianh.core.domain.model.HistoryEntry
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.search.SearchResult
import com.github.adriianh.core.domain.repository.LibraryUpdateEvent
import com.github.adriianh.core.domain.repository.RemoteLibraryRepository
import com.github.adriianh.data.provider.music.innertube.extractArtistNames
import com.github.adriianh.innertube.YouTube
import com.github.adriianh.innertube.models.AlbumItem
import com.github.adriianh.innertube.models.ArtistItem
import com.github.adriianh.innertube.models.PlaylistItem
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

@Suppress("TooManyFunctions")
class RemoteLibraryRepositoryImpl : RemoteLibraryRepository {
    private val _libraryUpdates = MutableSharedFlow<LibraryUpdateEvent>(extraBufferCapacity = 64)
    override val libraryUpdates: SharedFlow<LibraryUpdateEvent> = _libraryUpdates.asSharedFlow()

    override suspend fun getAccountProfile(): Result<AccountProfile> =
        runCatching {
            val info = YouTube.accountInfo().getOrThrow()
            AccountProfile(
                name = info.name,
                email = info.email,
                channelHandle = info.channelHandle,
                avatarUrl = info.thumbnailUrl,
            )
        }

    override suspend fun getUserPlaylists(): Result<List<SearchResult.Playlist>> =
        runCatching {
            val libraryPage = YouTube.userPlaylists().getOrThrow()
            libraryPage.items
                .filterIsInstance<PlaylistItem>()
                .filterNot { it.id == "SE" }
                .map { item ->
                    SearchResult.Playlist(
                        id = item.id,
                        title = item.title,
                        author = item.author?.name ?: "You",
                        trackCount = item.songCountText?.filter { it.isDigit() }?.toIntOrNull(),
                        artworkUrl = item.thumbnail,
                        isEditable = item.isEditable,
                    )
                }
        }

    override suspend fun getLikedSongs(): Result<List<Track>> =
        runCatching {
            val playlistPage = YouTube.likedSongs().getOrThrow()
            playlistPage.songs.map { item ->
                val artistNames = extractArtistNames(item.artists)
                Track(
                    id = "piped:${item.id}",
                    title = item.title,
                    artist = artistNames.joinToString(", ").ifEmpty { "Unknown" },
                    durationMs = item.duration?.times(1000L) ?: 0L,
                    album = item.album?.name ?: "",
                    genres = emptyList(),
                    artworkUrl = item.thumbnail,
                    sourceId = item.id,
                    artists = artistNames,
                )
            }
        }

    override suspend fun getUserArtists(): Result<List<SearchResult.Artist>> =
        runCatching {
            val libraryPage = YouTube.userArtists().getOrThrow()
            libraryPage.items.filterIsInstance<ArtistItem>().map { item ->
                SearchResult.Artist(
                    id = item.id,
                    name = item.title,
                    artworkUrl = item.thumbnail,
                )
            }
        }

    override suspend fun getUserAlbums(): Result<List<SearchResult.Album>> =
        runCatching {
            val libraryPage = YouTube.userAlbums().getOrThrow()
            libraryPage.items.filterIsInstance<AlbumItem>().map { item ->
                SearchResult.Album(
                    id = item.browseId,
                    title = item.title,
                    author = item.artists?.joinToString(", ") { it.name } ?: "Unknown",
                    year = item.year?.toString(),
                    artworkUrl = item.thumbnail,
                )
            }
        }

    override suspend fun getRemoteHistory(): Result<List<HistoryEntry>> =
        runCatching {
            val historyPage = YouTube.musicHistory().getOrThrow()
            historyPage.sections.orEmpty().flatMap { section ->
                section.songs.map { item ->
                    val artistNames = extractArtistNames(item.artists)
                    HistoryEntry(
                        track =
                            Track(
                                id = "piped:${item.id}",
                                title = item.title,
                                artist = artistNames.joinToString(", ").ifEmpty { "Unknown" },
                                durationMs = item.duration?.times(1000L) ?: 0L,
                                album = item.album?.name ?: "",
                                genres = emptyList(),
                                artworkUrl = item.thumbnail,
                                sourceId = item.id,
                                artists = artistNames,
                            ),
                        playedAt =
                            com.github.adriianh.core.platform
                                .currentTimeSeconds() * 1000L,
                    )
                }
            }
        }

    override suspend fun toggleLike(
        videoId: String,
        isLiked: Boolean,
    ): Result<Unit> =
        runCatching {
            val rawId = videoId.removePrefix("piped:")
            YouTube.likeVideo(rawId, isLiked).getOrThrow()
            _libraryUpdates.tryEmit(LibraryUpdateEvent.TrackLiked(videoId, isLiked))
        }

    override suspend fun toggleLikeAlbum(
        browseId: String,
        isLiked: Boolean,
    ): Result<Unit> =
        runCatching {
            YouTube.likeAlbum(browseId, isLiked).getOrThrow()
            _libraryUpdates.tryEmit(LibraryUpdateEvent.AlbumSaved(browseId, isLiked))
        }

    override suspend fun toggleLikePlaylist(
        playlistId: String,
        isLiked: Boolean,
    ): Result<Unit> =
        runCatching {
            YouTube.likePlaylist(playlistId, isLiked).getOrThrow()
            _libraryUpdates.tryEmit(LibraryUpdateEvent.PlaylistSaved(playlistId, isLiked))
        }

    override suspend fun subscribeChannel(
        channelId: String,
        isSubscribed: Boolean,
    ): Result<Unit> =
        runCatching {
            YouTube.subscribeChannel(channelId, isSubscribed).getOrThrow()
            _libraryUpdates.tryEmit(LibraryUpdateEvent.ArtistSubscribed(channelId, isSubscribed))
        }

    override suspend fun createRemotePlaylist(title: String): Result<String> =
        runCatching {
            val playlistId = YouTube.createPlaylist(title)
            _libraryUpdates.tryEmit(LibraryUpdateEvent.PlaylistCreated(playlistId, title))
            playlistId
        }

    override suspend fun renameRemotePlaylist(
        playlistId: String,
        newTitle: String,
    ): Result<Unit> =
        runCatching {
            YouTube.renamePlaylist(playlistId, newTitle).getOrThrow()
            _libraryUpdates.tryEmit(LibraryUpdateEvent.PlaylistRenamed(playlistId, newTitle))
        }

    override suspend fun deleteRemotePlaylist(playlistId: String): Result<Unit> =
        runCatching {
            YouTube.deletePlaylist(playlistId).getOrThrow()
            _libraryUpdates.tryEmit(LibraryUpdateEvent.PlaylistDeleted(playlistId))
        }

    override suspend fun addTrackToRemotePlaylist(
        playlistId: String,
        videoId: String,
    ): Result<String?> =
        runCatching {
            val rawVideoId = videoId.removePrefix("piped:")
            val response = YouTube.addToPlaylist(playlistId, rawVideoId).getOrThrow()
            response.playlistEditResults
                .firstOrNull()
                ?.playlistEditVideoAddedResultData
                ?.setVideoId
        }

    override suspend fun removeTrackFromRemotePlaylist(
        playlistId: String,
        videoId: String,
        setVideoId: String,
    ): Result<Unit> =
        runCatching {
            val rawVideoId = videoId.removePrefix("piped:")
            YouTube.removeFromPlaylist(playlistId, rawVideoId, setVideoId).getOrThrow()
            Unit
        }
}
