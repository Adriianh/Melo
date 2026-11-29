@file:Suppress("LongMethod", "CyclomaticComplexMethod", "MaxLineLength", "ReturnCount")

package com.github.adriianh.innertube

import com.github.adriianh.innertube.models.AlbumItem
import com.github.adriianh.innertube.models.Artist
import com.github.adriianh.innertube.models.SongItem
import com.github.adriianh.innertube.models.YouTubeClient.Companion.WEB_REMIX
import com.github.adriianh.innertube.models.getContinuation
import com.github.adriianh.innertube.models.getItems
import com.github.adriianh.innertube.models.oddElements
import com.github.adriianh.innertube.models.response.BrowseResponse
import com.github.adriianh.innertube.pages.AlbumPage
import com.github.adriianh.innertube.pages.NewReleaseAlbumPage
import io.ktor.client.call.body

internal class YouTubeCatalogApi(
    private val innerTube: InnerTube,
) {
    suspend fun album(
        browseId: String,
        withSongs: Boolean = true,
    ): Result<AlbumPage> =
        runCatching {
            var actualPlaylistId = browseId
            val response: BrowseResponse
            var initialResponse: BrowseResponse? = null

            if (browseId.startsWith("MPREb")) {
                initialResponse = innerTube.browse(WEB_REMIX, browseId).body<BrowseResponse>()
                val extracted =
                    initialResponse.microformat
                        ?.microformatDataRenderer
                        ?.urlCanonical
                        ?.substringAfter("list=", "")
                        ?.substringBefore('&')
                        ?.takeIf { it.isNotBlank() }
                        ?: initialResponse.microformat
                            ?.microformatDataRenderer
                            ?.urlCanonical
                            ?.substringAfterLast('=')
                actualPlaylistId = extracted ?: browseId
                val target = if (actualPlaylistId.startsWith("VL")) actualPlaylistId else "VL$actualPlaylistId"
                response = innerTube.browse(WEB_REMIX, target, setLogin = true).body<BrowseResponse>()
            } else {
                val needsPlaylistPrefix =
                    !browseId.startsWith("VL") &&
                        (browseId.startsWith("OLAK") || browseId.startsWith("PL") || browseId.startsWith("RD"))
                val target = if (needsPlaylistPrefix) "VL$browseId" else browseId
                response = innerTube.browse(WEB_REMIX, target, setLogin = true).body<BrowseResponse>()
            }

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
                    initialResponse
                        ?.contents
                        ?.twoColumnBrowseResultsRenderer
                        ?.tabs
                        ?.firstOrNull()
                        ?.tabRenderer
                        ?.content
                        ?.sectionListRenderer
                        ?.contents,
                    initialResponse
                        ?.contents
                        ?.singleColumnBrowseResultsRenderer
                        ?.tabs
                        ?.firstOrNull()
                        ?.tabRenderer
                        ?.content
                        ?.sectionListRenderer
                        ?.contents,
                    initialResponse?.contents?.sectionListRenderer?.contents,
                ).flatten()

            val albumHeader =
                allContents.mapNotNull { it.musicResponsiveHeaderRenderer }.firstOrNull()
                    ?: allContents
                        .mapNotNull { it.musicEditablePlaylistDetailHeaderRenderer?.header?.musicResponsiveHeaderRenderer }
                        .firstOrNull()
                    ?: response.header?.musicHeaderRenderer
                    ?: initialResponse?.header?.musicHeaderRenderer
                    ?: response.header?.musicDetailHeaderRenderer?.let {
                        BrowseResponse.Header.MusicHeaderRenderer(
                            buttons = null,
                            title = it.title,
                            thumbnail = null,
                            subtitle = it.subtitle,
                            secondSubtitle = it.secondSubtitle,
                            straplineTextOne = null,
                            straplineThumbnail = null,
                        )
                    } ?: initialResponse?.header?.musicDetailHeaderRenderer?.let {
                    BrowseResponse.Header.MusicHeaderRenderer(
                        buttons = null,
                        title = it.title,
                        thumbnail = null,
                        subtitle = it.subtitle,
                        secondSubtitle = it.secondSubtitle,
                        straplineTextOne = null,
                        straplineThumbnail = null,
                    )
                }

            var albumTitle =
                albumHeader
                    ?.title
                    ?.runs
                    ?.firstOrNull()
                    ?.text
                    ?: response.header
                        ?.musicDetailHeaderRenderer
                        ?.title
                        ?.runs
                        ?.firstOrNull()
                        ?.text
                    ?: initialResponse
                        ?.header
                        ?.musicDetailHeaderRenderer
                        ?.title
                        ?.runs
                        ?.firstOrNull()
                        ?.text
                    ?: response.header
                        ?.musicVisualHeaderRenderer
                        ?.title
                        ?.runs
                        ?.firstOrNull()
                        ?.text
                    ?: initialResponse
                        ?.header
                        ?.musicVisualHeaderRenderer
                        ?.title
                        ?.runs
                        ?.firstOrNull()
                        ?.text
                    ?: ""

            var albumArtists =
                albumHeader
                    ?.straplineTextOne
                    ?.runs
                    ?.oddElements()
                    ?.map {
                        Artist(
                            name = it.text,
                            id = it.navigationEndpoint?.browseEndpoint?.browseId,
                        )
                    }?.ifEmpty { null }
                    ?: albumHeader?.subtitle?.runs?.oddElements()?.map {
                        Artist(
                            name = it.text,
                            id = it.navigationEndpoint?.browseEndpoint?.browseId,
                        )
                    } ?: emptyList()

            val albumYear =
                albumHeader
                    ?.subtitle
                    ?.runs
                    ?.lastOrNull()
                    ?.text
                    ?.toIntOrNull()
                    ?: albumHeader
                        ?.secondSubtitle
                        ?.runs
                        ?.lastOrNull()
                        ?.text
                        ?.toIntOrNull()

            var albumThumbnail =
                albumHeader?.thumbnail?.musicThumbnailRenderer?.getThumbnailUrl()
                    ?: response.header
                        ?.musicDetailHeaderRenderer
                        ?.thumbnail
                        ?.musicThumbnailRenderer
                        ?.getThumbnailUrl()
                    ?: initialResponse
                        ?.header
                        ?.musicDetailHeaderRenderer
                        ?.thumbnail
                        ?.musicThumbnailRenderer
                        ?.getThumbnailUrl()
                    ?: ""

            val songsList =
                if (withSongs) {
                    val songs =
                        (
                            response.contents
                                ?.twoColumnBrowseResultsRenderer
                                ?.secondaryContents
                                ?.sectionListRenderer
                                ?.contents
                                ?.firstOrNull()
                                ?.musicPlaylistShelfRenderer
                                ?.contents
                                ?.getItems()
                                ?: allContents
                                    .mapNotNull { it.musicPlaylistShelfRenderer?.contents?.getItems() }
                                    .firstOrNull()
                        )?.mapNotNull {
                            AlbumPage.getSong(it, null)
                        }?.toMutableList() ?: mutableListOf()
                    var continuation =
                        response.contents
                            ?.twoColumnBrowseResultsRenderer
                            ?.secondaryContents
                            ?.sectionListRenderer
                            ?.contents
                            ?.firstOrNull()
                            ?.musicPlaylistShelfRenderer
                            ?.contents
                            ?.getContinuation()
                            ?: allContents
                                .mapNotNull { it.musicPlaylistShelfRenderer?.contents?.getContinuation() }
                                .firstOrNull()
                    while (continuation != null) {
                        val continuationResponse =
                            innerTube
                                .browse(
                                    client = WEB_REMIX,
                                    continuation = continuation,
                                ).body<BrowseResponse>()
                        val continuationItems =
                            continuationResponse.onResponseReceivedActions
                                ?.firstOrNull()
                                ?.appendContinuationItemsAction
                                ?.continuationItems
                        if (continuationItems != null) {
                            songs += continuationItems.getItems().mapNotNull { AlbumPage.getSong(it, null) }
                        }
                        continuation =
                            continuationResponse.continuationContents
                                ?.musicPlaylistShelfContinuation
                                ?.continuations
                                ?.getContinuation()
                    }
                    songs
                } else {
                    emptyList()
                }

            if (albumTitle.isBlank()) {
                albumTitle =
                    songsList
                        .firstOrNull()
                        ?.album
                        ?.name
                        .orEmpty()
            }
            if (albumArtists.isEmpty()) {
                albumArtists = songsList.firstOrNull()?.artists.orEmpty()
            }
            if (albumThumbnail.isBlank()) {
                albumThumbnail = songsList.firstOrNull()?.thumbnail.orEmpty()
            }

            val albumDescription =
                allContents
                    .mapNotNull { it.musicDescriptionShelfRenderer }
                    .firstOrNull()
                    ?.description
                    ?.runs
                    ?.joinToString("") { it.text }
                    ?: response.header
                        ?.musicDetailHeaderRenderer
                        ?.description
                        ?.runs
                        ?.joinToString("") { it.text }
                    ?: initialResponse
                        ?.header
                        ?.musicDetailHeaderRenderer
                        ?.description
                        ?.runs
                        ?.joinToString("") { it.text }

            val albumItem =
                AlbumItem(
                    browseId = browseId,
                    playlistId = actualPlaylistId,
                    title = albumTitle,
                    artists = albumArtists,
                    year = albumYear,
                    thumbnail = albumThumbnail,
                    description = albumDescription,
                )

            AlbumPage(
                album = albumItem,
                songs = songsList,
                otherVersions =
                    response.contents
                        ?.twoColumnBrowseResultsRenderer
                        ?.secondaryContents
                        ?.sectionListRenderer
                        ?.contents
                        ?.getOrNull(
                            1,
                        )?.musicCarouselShelfRenderer
                        ?.contents
                        ?.mapNotNull { it.musicTwoRowItemRenderer }
                        ?.mapNotNull(NewReleaseAlbumPage::fromMusicTwoRowItemRenderer)
                        .orEmpty(),
            )
        }

    suspend fun albumSongs(playlistId: String): Result<List<SongItem>> =
        runCatching {
            var response = innerTube.browse(WEB_REMIX, "VL$playlistId").body<BrowseResponse>()
            val songs =
                response.contents
                    ?.twoColumnBrowseResultsRenderer
                    ?.secondaryContents
                    ?.sectionListRenderer
                    ?.contents
                    ?.firstOrNull()
                    ?.musicPlaylistShelfRenderer
                    ?.contents
                    ?.getItems()
                    ?.mapNotNull {
                        AlbumPage.getSong(it)
                    }?.toMutableList() ?: mutableListOf()
            var continuation =
                response.contents
                    ?.twoColumnBrowseResultsRenderer
                    ?.secondaryContents
                    ?.sectionListRenderer
                    ?.contents
                    ?.firstOrNull()
                    ?.musicPlaylistShelfRenderer
                    ?.contents
                    ?.getContinuation()
            while (continuation != null) {
                response =
                    innerTube
                        .browse(
                            client = WEB_REMIX,
                            continuation = continuation,
                        ).body<BrowseResponse>()
                val continuationItems =
                    response.onResponseReceivedActions
                        ?.firstOrNull()
                        ?.appendContinuationItemsAction
                        ?.continuationItems
                if (continuationItems != null) {
                    songs += continuationItems.getItems().mapNotNull { AlbumPage.getSong(it) }
                }
                continuation =
                    response.continuationContents
                        ?.musicPlaylistShelfContinuation
                        ?.continuations
                        ?.getContinuation()
            }
            songs
        }
}
