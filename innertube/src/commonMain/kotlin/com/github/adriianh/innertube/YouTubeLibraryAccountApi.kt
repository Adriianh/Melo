@file:Suppress("TooManyFunctions", "MaxLineLength")

package com.github.adriianh.innertube

import com.github.adriianh.innertube.models.AccountChannel
import com.github.adriianh.innertube.models.AccountInfo
import com.github.adriianh.innertube.models.ArtistItem
import com.github.adriianh.innertube.models.GridRenderer
import com.github.adriianh.innertube.models.MusicShelfRenderer
import com.github.adriianh.innertube.models.YouTubeClient.Companion.WEB_REMIX
import com.github.adriianh.innertube.models.getContinuation
import com.github.adriianh.innertube.models.response.AccountMenuResponse
import com.github.adriianh.innertube.models.response.AccountSwitcherResponse
import com.github.adriianh.innertube.models.response.AddItemYouTubePlaylistResponse
import com.github.adriianh.innertube.models.response.BrowseResponse
import com.github.adriianh.innertube.models.response.CreatePlaylistResponse
import com.github.adriianh.innertube.models.response.FeedbackResponse
import com.github.adriianh.innertube.pages.HistoryPage
import com.github.adriianh.innertube.pages.LibraryContinuationPage
import com.github.adriianh.innertube.pages.LibraryPage
import io.ktor.client.call.body
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

internal class YouTubeLibraryAccountApi(
    private val innerTube: InnerTube,
    private val artistApi: YouTubeArtistApi,
) {
    suspend fun library(
        browseId: String,
        tabIndex: Int = 0,
    ) = runCatching {
        val response =
            innerTube
                .browse(
                    client = WEB_REMIX,
                    browseId = browseId,
                    setLogin = true,
                ).body<BrowseResponse>()

        val tabs = response.contents?.singleColumnBrowseResultsRenderer?.tabs
        val contents =
            if (tabs != null && tabs.size >= tabIndex) {
                tabs[tabIndex]
                    .tabRenderer.content
                    ?.sectionListRenderer
                    ?.contents
                    ?.firstOrNull()
            } else {
                null
            }

        when {
            contents?.gridRenderer != null -> {
                LibraryPage(
                    items =
                        contents.gridRenderer.items
                            .mapNotNull(GridRenderer.Item::musicTwoRowItemRenderer)
                            .mapNotNull { LibraryPage.fromMusicTwoRowItemRenderer(it) },
                    continuation = contents.gridRenderer.continuations?.getContinuation(),
                )
            }

            else -> {
                LibraryPage(
                    items =
                        contents
                            ?.musicShelfRenderer
                            ?.contents
                            ?.mapNotNull(MusicShelfRenderer.Content::musicResponsiveListItemRenderer)
                            ?.mapNotNull { LibraryPage.fromMusicResponsiveListItemRenderer(it) }
                            ?: emptyList(),
                    continuation = contents?.musicShelfRenderer?.continuations?.getContinuation(),
                )
            }
        }
    }

    suspend fun libraryContinuation(continuation: String) =
        runCatching {
            val response =
                innerTube
                    .browse(
                        client = WEB_REMIX,
                        continuation = continuation,
                        setLogin = true,
                    ).body<BrowseResponse>()

            val contents = response.continuationContents

            when {
                contents?.gridContinuation != null -> {
                    LibraryContinuationPage(
                        items =
                            contents.gridContinuation.items
                                .mapNotNull(GridRenderer.Item::musicTwoRowItemRenderer)
                                .mapNotNull { LibraryPage.fromMusicTwoRowItemRenderer(it) },
                        continuation = contents.gridContinuation.continuations?.getContinuation(),
                    )
                }

                else -> {
                    LibraryContinuationPage(
                        items =
                            contents
                                ?.musicShelfContinuation
                                ?.contents
                                ?.mapNotNull(MusicShelfRenderer.Content::musicResponsiveListItemRenderer)
                                ?.mapNotNull { LibraryPage.fromMusicResponsiveListItemRenderer(it) }
                                ?: emptyList(),
                        continuation = contents?.musicShelfContinuation?.continuations?.getContinuation(),
                    )
                }
            }
        }

    suspend fun libraryRecentActivity(): Result<LibraryPage> =
        runCatching {
            val continuation =
                "4qmFsgIrEhdGRW11c2ljX2xpYnJhcnlfbGFuZGluZxoQZ2dNR0tnUUlCaEFCb0FZQg%3D%3D"
            val response =
                innerTube
                    .browse(
                        client = WEB_REMIX,
                        continuation = continuation,
                        setLogin = true,
                    ).body<BrowseResponse>()

            val items =
                response.continuationContents
                    ?.sectionListContinuation
                    ?.contents
                    ?.firstOrNull()
                    ?.gridRenderer
                    ?.items!!
                    .mapNotNull {
                        it.musicTwoRowItemRenderer?.let { renderer ->
                            LibraryPage.fromMusicTwoRowItemRenderer(renderer)
                        }
                    }.toMutableList()
            items.forEachIndexed { index, item ->
                if (item is ArtistItem) {
                    items[index] =
                        artistApi
                            .artist(item.id)
                            .getOrNull()
                            ?.artist!!
                            .copy(thumbnail = item.thumbnail)
                }
            }

            LibraryPage(
                items = items,
                continuation = null,
            )
        }

    suspend fun musicHistory() =
        runCatching {
            val response =
                innerTube
                    .browse(
                        client = WEB_REMIX,
                        browseId = "FEmusic_history",
                        setLogin = true,
                    ).body<BrowseResponse>()

            val allContents =
                listOfNotNull(
                    response.contents
                        ?.twoColumnBrowseResultsRenderer
                        ?.tabs
                        ?.firstOrNull()
                        ?.tabRenderer
                        ?.content
                        ?.sectionListRenderer
                        ?.contents,
                    response.contents
                        ?.singleColumnBrowseResultsRenderer
                        ?.tabs
                        ?.firstOrNull()
                        ?.tabRenderer
                        ?.content
                        ?.sectionListRenderer
                        ?.contents,
                    response.contents?.sectionListRenderer?.contents,
                ).flatten()

            val sections =
                allContents
                    .mapNotNull {
                        it.musicShelfRenderer?.let { musicShelfRenderer ->
                            HistoryPage.fromMusicShelfRenderer(musicShelfRenderer)
                        } ?: it.itemSectionRenderer?.let { itemSectionRenderer ->
                            HistoryPage.fromItemSectionRenderer(itemSectionRenderer)
                        }
                    }.filter { it.songs.isNotEmpty() }

            HistoryPage(sections = sections)
        }

    suspend fun subscribeChannel(
        channelId: String,
        subscribe: Boolean,
    ) = runCatching {
        if (subscribe) {
            innerTube.subscribeChannel(WEB_REMIX, channelId)
        } else {
            innerTube.unsubscribeChannel(WEB_REMIX, channelId)
        }
    }

    suspend fun getChannelId(browseId: String): String {
        artistApi.artist(browseId).onSuccess {
            return it.artist.channelId!!
        }
        return ""
    }

    fun createPlaylist(title: String) =
        runBlocking {
            innerTube.createPlaylist(WEB_REMIX, title).body<CreatePlaylistResponse>().playlistId
        }

    suspend fun likeVideo(
        videoId: String,
        like: Boolean,
    ) = runCatching {
        if (like) {
            innerTube.likeVideo(WEB_REMIX, videoId)
        } else {
            innerTube.unlikeVideo(WEB_REMIX, videoId)
        }
    }

    suspend fun likePlaylist(
        playlistId: String,
        like: Boolean,
    ) = runCatching {
        if (like) {
            innerTube.likePlaylist(WEB_REMIX, playlistId)
        } else {
            innerTube.unlikePlaylist(WEB_REMIX, playlistId)
        }
    }

    suspend fun likeAlbum(
        browseId: String,
        like: Boolean,
    ) = runCatching {
        val cleanId = browseId.removePrefix("VL")
        val targetPlaylistId =
            if (cleanId.startsWith("OLAK") || cleanId.startsWith("PL") || cleanId.startsWith("RD")) {
                cleanId
            } else if (cleanId.startsWith("MPREb")) {
                val browseRes =
                    innerTube.browse(WEB_REMIX, cleanId, setLogin = true).body<BrowseResponse>()
                val canonicalList =
                    browseRes.microformat
                        ?.microformatDataRenderer
                        ?.urlCanonical
                        ?.substringAfter("list=", "")
                        ?.substringBefore('&')
                        ?.takeIf { it.isNotBlank() }
                        ?: browseRes.microformat
                            ?.microformatDataRenderer
                            ?.urlCanonical
                            ?.substringAfterLast('=')
                            ?.takeIf { it.isNotBlank() }
                canonicalList ?: cleanId
            } else {
                cleanId
            }

        if (like) {
            innerTube.likePlaylist(WEB_REMIX, targetPlaylistId)
        } else {
            innerTube.unlikePlaylist(WEB_REMIX, targetPlaylistId)
        }
    }

    suspend fun addPlaylistToPlaylist(
        playlistId: String,
        addPlaylistId: String,
    ) = runCatching {
        innerTube.addPlaylistToPlaylist(WEB_REMIX, playlistId, addPlaylistId)
    }

    suspend fun moveSongPlaylist(
        playlistId: String,
        setVideoId: String,
        successorSetVideoId: String,
    ) = runCatching {
        innerTube.moveSongPlaylist(WEB_REMIX, playlistId, setVideoId, successorSetVideoId)
    }

    suspend fun renamePlaylist(
        playlistId: String,
        name: String,
    ) = runCatching {
        innerTube.renamePlaylist(WEB_REMIX, playlistId, name)
    }

    suspend fun deletePlaylist(playlistId: String) =
        runCatching {
            innerTube.deletePlaylist(WEB_REMIX, playlistId)
        }

    suspend fun addToPlaylist(
        playlistId: String,
        videoId: String,
    ) = runCatching {
        innerTube
            .addToPlaylist(WEB_REMIX, playlistId, videoId)
            .body<AddItemYouTubePlaylistResponse>()
    }

    suspend fun removeFromPlaylist(
        playlistId: String,
        videoId: String,
        setVideoId: String,
    ) = runCatching {
        innerTube.removeFromPlaylist(WEB_REMIX, playlistId, videoId, setVideoId)
    }

    suspend fun visitorData(): Result<String> =
        runCatching {
            Json
                .parseToJsonElement(innerTube.getSwJsData().bodyAsText().substring(5))
                .jsonArray[0]
                .jsonArray[2]
                .jsonArray
                .first {
                    (it as? JsonPrimitive)?.contentOrNull?.let { candidate ->
                        VISITOR_DATA_REGEX.containsMatchIn(candidate)
                    } ?: false
                }.jsonPrimitive.content
        }

    suspend fun accountInfo(): Result<AccountInfo> =
        runCatching {
            innerTube
                .accountMenu(WEB_REMIX)
                .body<AccountMenuResponse>()
                .actions[0]
                .openPopupAction.popup.multiPageMenuRenderer
                .header
                ?.activeAccountHeaderRenderer
                ?.toAccountInfo()!!
        }

    suspend fun accountChannels(): Result<List<AccountChannel>> =
        runCatching {
            AccountSwitcherResponse
                .parse(innerTube.accountSwitcher(WEB_REMIX).bodyAsText())
                .toAccountChannels()
        }

    suspend fun feedback(tokens: List<String>): Result<Boolean> =
        runCatching {
            innerTube
                .feedback(WEB_REMIX, tokens)
                .body<FeedbackResponse>()
                .feedbackResponses
                .all { it.isProcessed }
        }

    companion object {
        private val VISITOR_DATA_REGEX = Regex("^Cg[t|s]")
    }
}
