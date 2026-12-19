@file:Suppress("TooManyFunctions")

package com.github.adriianh.innertube

import com.github.adriianh.innertube.models.AccountChannel
import com.github.adriianh.innertube.models.AccountInfo
import com.github.adriianh.innertube.models.AlbumItem
import com.github.adriianh.innertube.models.BrowseEndpoint
import com.github.adriianh.innertube.models.SearchSuggestions
import com.github.adriianh.innertube.models.SongItem
import com.github.adriianh.innertube.models.WatchEndpoint
import com.github.adriianh.innertube.models.YouTubeClient
import com.github.adriianh.innertube.models.YouTubeLocale
import com.github.adriianh.innertube.models.response.PlayerResponse
import com.github.adriianh.innertube.pages.AlbumPage
import com.github.adriianh.innertube.pages.ArtistItemsContinuationPage
import com.github.adriianh.innertube.pages.ArtistItemsPage
import com.github.adriianh.innertube.pages.ArtistPage
import com.github.adriianh.innertube.pages.BrowseResult
import com.github.adriianh.innertube.pages.ExplorePage
import com.github.adriianh.innertube.pages.HomePage
import com.github.adriianh.innertube.pages.LibraryPage
import com.github.adriianh.innertube.pages.MoodAndGenres
import com.github.adriianh.innertube.pages.NextResult
import com.github.adriianh.innertube.pages.PlaylistContinuationPage
import com.github.adriianh.innertube.pages.PlaylistPage
import com.github.adriianh.innertube.pages.RelatedPage
import com.github.adriianh.innertube.pages.SearchResult
import com.github.adriianh.innertube.pages.SearchSummaryPage
import com.github.adriianh.innertube.utils.completed
import kotlin.jvm.JvmInline

/**
 * Parse useful data with [InnerTube] sending requests.
 * Modified from [ViMusic](https://github.com/vfsfitvnm/ViMusic)
 */
object YouTube {
    private val innerTube = InnerTube()
    private val searchApi = YouTubeSearchApi(innerTube)
    private val catalogApi = YouTubeCatalogApi(innerTube)
    private val artistApi = YouTubeArtistApi(innerTube)
    private val playlistApi = YouTubePlaylistApi(innerTube)
    private val exploreApi = YouTubeExploreApi(innerTube)
    private val libraryAccountApi = YouTubeLibraryAccountApi(innerTube, artistApi)
    private val playbackApi = YouTubePlaybackApi(innerTube)

    var locale: YouTubeLocale
        get() = innerTube.locale
        set(value) {
            innerTube.locale = value
        }
    var visitorData: String?
        get() = innerTube.visitorData
        set(value) {
            innerTube.visitorData = value
        }
    var cookie: String?
        get() = innerTube.cookie
        set(value) {
            innerTube.cookie = value
        }
    var pageId: String?
        get() = innerTube.pageId
        set(value) {
            innerTube.pageId = value
        }
    var proxyConfig: ProxyConfig?
        get() = innerTube.proxyConfig
        set(value) {
            innerTube.proxyConfig = value
        }
    var proxyAuth: String?
        get() = innerTube.proxyAuth
        set(value) {
            innerTube.proxyAuth = value
        }
    var useLoginForBrowse: Boolean
        get() = innerTube.useLoginForBrowse
        set(value) {
            innerTube.useLoginForBrowse = value
        }

    suspend fun searchSuggestions(query: String): Result<SearchSuggestions> = searchApi.searchSuggestions(query)

    suspend fun searchSummary(
        query: String,
        authenticate: Boolean = true,
    ): Result<SearchSummaryPage> = searchApi.searchSummary(query, authenticate)

    /**
     * @param authenticate when false the request is sent without the account
     *   session, so it is not recorded in the user's search history. Use it for
     *   internal lookups (e.g. resolving a stream source), never for queries
     *   the user typed.
     */
    suspend fun search(
        query: String,
        filter: SearchFilter,
        authenticate: Boolean = true,
    ): Result<SearchResult> = searchApi.search(query, filter, authenticate)

    suspend fun searchContinuation(continuation: String): Result<SearchResult> = searchApi.continuation(continuation)

    suspend fun album(
        browseId: String,
        withSongs: Boolean = true,
    ): Result<AlbumPage> = catalogApi.album(browseId, withSongs)

    suspend fun albumSongs(playlistId: String): Result<List<SongItem>> = catalogApi.albumSongs(playlistId)

    suspend fun artist(browseId: String): Result<ArtistPage> = artistApi.artist(browseId)

    suspend fun artistItems(endpoint: BrowseEndpoint): Result<ArtistItemsPage> = artistApi.artistItems(endpoint)

    suspend fun artistItemsContinuation(continuation: String): Result<ArtistItemsContinuationPage> =
        artistApi.artistItemsContinuation(continuation)

    suspend fun playlist(playlistId: String): Result<PlaylistPage> = playlistApi.playlist(playlistId)

    suspend fun playlistContinuation(continuation: String): Result<PlaylistContinuationPage> =
        playlistApi.playlistContinuation(continuation)

    suspend fun addPlaylistToPlaylist(
        playlistId: String,
        addPlaylistId: String,
    ) = libraryAccountApi.addPlaylistToPlaylist(playlistId, addPlaylistId)

    suspend fun home(
        continuation: String? = null,
        params: String? = null,
    ): Result<HomePage> = exploreApi.home(continuation, params)

    suspend fun explore(): Result<ExplorePage> = exploreApi.explore()

    suspend fun charts(): Result<List<HomePage.Section>> = exploreApi.charts()

    suspend fun newReleaseAlbums(): Result<List<AlbumItem>> = exploreApi.newReleaseAlbums()

    suspend fun moodAndGenres(): Result<List<MoodAndGenres>> = exploreApi.moodAndGenres()

    suspend fun browse(
        browseId: String,
        params: String?,
    ): Result<BrowseResult> = exploreApi.browse(browseId, params)

    suspend fun library(
        browseId: String,
        tabIndex: Int = 0,
    ) = libraryAccountApi.library(browseId, tabIndex)

    suspend fun libraryContinuation(continuation: String) = libraryAccountApi.libraryContinuation(continuation)

    suspend fun subscribeChannel(
        channelId: String,
        subscribe: Boolean,
    ) = libraryAccountApi.subscribeChannel(channelId, subscribe)

    suspend fun getChannelId(browseId: String): String = libraryAccountApi.getChannelId(browseId)

    fun createPlaylist(title: String) = libraryAccountApi.createPlaylist(title)

    suspend fun likeVideo(
        videoId: String,
        like: Boolean,
    ) = libraryAccountApi.likeVideo(videoId, like)

    suspend fun likePlaylist(
        playlistId: String,
        like: Boolean,
    ) = libraryAccountApi.likePlaylist(playlistId, like)

    suspend fun likeAlbum(
        browseId: String,
        like: Boolean,
    ) = libraryAccountApi.likeAlbum(browseId, like)

    suspend fun musicHistory() = libraryAccountApi.musicHistory()

    suspend fun player(
        videoId: String,
        playlistId: String? = null,
        client: YouTubeClient,
        signatureTimestamp: Int? = null,
    ): Result<PlayerResponse> = playbackApi.player(videoId, playlistId, client, signatureTimestamp)

    suspend fun hlsAudioPlaylistUrl(
        manifestUrl: String,
        client: YouTubeClient,
    ): Result<String?> = playbackApi.hlsAudioPlaylistUrl(manifestUrl, client)

    suspend fun registerPlayback(
        playbackTracking: String,
        watchtimeTracking: String? = null,
        playlistId: String? = null,
    ) = playbackApi.registerPlayback(playbackTracking, watchtimeTracking, playlistId)

    suspend fun libraryRecentActivity(): Result<LibraryPage> = libraryAccountApi.libraryRecentActivity()

    suspend fun next(
        endpoint: WatchEndpoint,
        continuation: String? = null,
    ): Result<NextResult> = playbackApi.next(endpoint, continuation)

    suspend fun lyrics(endpoint: BrowseEndpoint): Result<String?> = playbackApi.lyrics(endpoint)

    suspend fun related(endpoint: BrowseEndpoint): Result<RelatedPage> = playbackApi.related(endpoint)

    suspend fun queue(
        videoIds: List<String>? = null,
        playlistId: String? = null,
    ): Result<List<SongItem>> = playbackApi.queue(videoIds, playlistId)

    suspend fun moveSongPlaylist(
        playlistId: String,
        setVideoId: String,
        successorSetVideoId: String,
    ) = libraryAccountApi.moveSongPlaylist(playlistId, setVideoId, successorSetVideoId)

    suspend fun renamePlaylist(
        playlistId: String,
        name: String,
    ) = libraryAccountApi.renamePlaylist(playlistId, name)

    suspend fun deletePlaylist(playlistId: String) = libraryAccountApi.deletePlaylist(playlistId)

    suspend fun transcript(videoId: String): Result<String> = playbackApi.transcript(videoId)

    suspend fun visitorData(): Result<String> = libraryAccountApi.visitorData()

    suspend fun accountInfo(): Result<AccountInfo> = libraryAccountApi.accountInfo()

    suspend fun accountChannels(): Result<List<AccountChannel>> = libraryAccountApi.accountChannels()

    suspend fun addToPlaylist(
        playlistId: String,
        videoId: String,
    ) = libraryAccountApi.addToPlaylist(playlistId, videoId)

    suspend fun removeFromPlaylist(
        playlistId: String,
        videoId: String,
        setVideoId: String,
    ) = libraryAccountApi.removeFromPlaylist(playlistId, videoId, setVideoId)

    suspend fun userPlaylists(): Result<LibraryPage> = library("FEmusic_liked_playlists").completed()

    suspend fun userAlbums(): Result<LibraryPage> = library("FEmusic_liked_albums").completed()

    suspend fun userArtists(): Result<LibraryPage> = library("FEmusic_library_corpus_artists").completed()

    suspend fun likedSongs(): Result<PlaylistPage> = playlist("LM").completed()

    suspend fun feedback(tokens: List<String>): Result<Boolean> = libraryAccountApi.feedback(tokens)

    @JvmInline
    value class SearchFilter(
        val value: String,
    ) {
        companion object {
            val FILTER_SONG = SearchFilter("EgWKAQIIAWoKEAkQBRAKEAMQBA%3D%3D")
            val FILTER_VIDEO = SearchFilter("EgWKAQIQAWoKEAkQChAFEAMQBA%3D%3D")
            val FILTER_ALBUM = SearchFilter("EgWKAQIYAWoKEAkQChAFEAMQBA%3D%3D")
            val FILTER_ARTIST = SearchFilter("EgWKAQIgAWoKEAkQChAFEAMQBA%3D%3D")
            val FILTER_FEATURED_PLAYLIST = SearchFilter("EgeKAQQoADgBagwQDhAKEAMQBRAJEAQ%3D")
            val FILTER_COMMUNITY_PLAYLIST = SearchFilter("EgeKAQQoAEABagoQAxAEEAoQCRAF")
        }
    }

    const val DEFAULT_VISITOR_DATA = "CgtsZG1ySnZiQWtSbyiMjuGSBg%3D%3D"
}
