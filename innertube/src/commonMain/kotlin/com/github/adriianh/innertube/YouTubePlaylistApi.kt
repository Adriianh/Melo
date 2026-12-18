@file:Suppress("LongMethod", "CyclomaticComplexMethod", "MaxLineLength", "ReturnCount")

package com.github.adriianh.innertube

import com.github.adriianh.innertube.models.Artist
import com.github.adriianh.innertube.models.MusicShelfRenderer
import com.github.adriianh.innertube.models.PlaylistItem
import com.github.adriianh.innertube.models.Run
import com.github.adriianh.innertube.models.SectionListRenderer
import com.github.adriianh.innertube.models.YouTubeClient.Companion.WEB_REMIX
import com.github.adriianh.innertube.models.getContinuation
import com.github.adriianh.innertube.models.getItems
import com.github.adriianh.innertube.models.response.BrowseResponse
import com.github.adriianh.innertube.pages.PlaylistContinuationPage
import com.github.adriianh.innertube.pages.PlaylistPage
import io.ktor.client.call.body

internal class YouTubePlaylistApi(
    private val innerTube: InnerTube,
) {
    suspend fun playlist(playlistId: String): Result<PlaylistPage> =
        runCatching {
            val targetBrowseId = if (playlistId.startsWith("VL")) playlistId else "VL$playlistId"
            val response =
                innerTube
                    .browse(
                        client = WEB_REMIX,
                        browseId = targetBrowseId,
                        setLogin = true,
                    ).body<BrowseResponse>()

            val sectionContents =
                response.contents
                    ?.twoColumnBrowseResultsRenderer
                    ?.tabs
                    ?.firstOrNull()
                    ?.tabRenderer
                    ?.content
                    ?.sectionListRenderer
                    ?.contents
                    ?: response.contents?.sectionListRenderer?.contents
                    ?: response.contents
                        ?.singleColumnBrowseResultsRenderer
                        ?.tabs
                        ?.firstOrNull()
                        ?.tabRenderer
                        ?.content
                        ?.sectionListRenderer
                        ?.contents
                    ?: emptyList()

            val editableHeader =
                sectionContents.firstNotNullOfOrNull { it.musicEditablePlaylistDetailHeaderRenderer }
                    ?: response.header?.musicEditablePlaylistDetailHeaderRenderer

            val responsiveHeader =
                sectionContents.firstNotNullOfOrNull { it.musicResponsiveHeaderRenderer }
                    ?: editableHeader?.header?.musicResponsiveHeaderRenderer
                    ?: response.header?.musicHeaderRenderer

            val detailHeader =
                editableHeader?.header?.musicDetailHeaderRenderer
                    ?: response.header?.musicDetailHeaderRenderer

            val editable = editableHeader != null

            val playlistTitle =
                responsiveHeader
                    ?.title
                    ?.runs
                    ?.firstOrNull()
                    ?.text
                    ?: detailHeader
                        ?.title
                        ?.runs
                        ?.firstOrNull()
                        ?.text
                    ?: response.header
                        ?.musicHeaderRenderer
                        ?.title
                        ?.runs
                        ?.firstOrNull()
                        ?.text
                    ?: ""

            val playlistThumbnail =
                responsiveHeader?.thumbnail?.musicThumbnailRenderer?.getThumbnailUrl()
                    ?: detailHeader?.thumbnail?.musicThumbnailRenderer?.getThumbnailUrl()
                    ?: detailHeader?.thumbnail?.croppedSquareThumbnailRenderer?.getThumbnailUrl()
                    ?: response.header
                        ?.musicDetailHeaderRenderer
                        ?.thumbnail
                        ?.musicThumbnailRenderer
                        ?.getThumbnailUrl()
                    ?: response.header
                        ?.musicDetailHeaderRenderer
                        ?.thumbnail
                        ?.croppedSquareThumbnailRenderer
                        ?.getThumbnailUrl()
                    ?: ""

            val extractedAuthor = extractPlaylistAuthor(responsiveHeader, detailHeader)

            val playlistDescription =
                sectionContents
                    .mapNotNull { it.musicDescriptionShelfRenderer }
                    .firstOrNull()
                    ?.description
                    ?.runs
                    ?.joinToString("") { it.text }
                    ?: detailHeader?.description?.runs?.joinToString("") { it.text }
                    ?: response.header
                        ?.musicDetailHeaderRenderer
                        ?.description
                        ?.runs
                        ?.joinToString("") { it.text }

            val playlistShelf =
                response.contents
                    ?.twoColumnBrowseResultsRenderer
                    ?.secondaryContents
                    ?.sectionListRenderer
                    ?.contents
                    ?.firstOrNull()
                    ?.musicPlaylistShelfRenderer

            PlaylistPage(
                playlist =
                    PlaylistItem(
                        id = playlistId,
                        title = playlistTitle,
                        author = extractedAuthor,
                        songCountText =
                            responsiveHeader
                                ?.secondSubtitle
                                ?.runs
                                ?.firstOrNull()
                                ?.text
                                ?: detailHeader
                                    ?.secondSubtitle
                                    ?.runs
                                    ?.firstOrNull()
                                    ?.text,
                        thumbnail = playlistThumbnail,
                        playEndpoint = null,
                        shuffleEndpoint =
                            responsiveHeader
                                ?.buttons
                                ?.lastOrNull()
                                ?.menuRenderer
                                ?.items
                                ?.firstOrNull()
                                ?.menuNavigationItemRenderer
                                ?.navigationEndpoint
                                ?.watchPlaylistEndpoint,
                        radioEndpoint =
                            responsiveHeader
                                ?.buttons
                                ?.getOrNull(2)
                                ?.menuRenderer
                                ?.items
                                ?.find {
                                    it.menuNavigationItemRenderer?.icon?.iconType == "MIX"
                                }?.menuNavigationItemRenderer
                                ?.navigationEndpoint
                                ?.watchPlaylistEndpoint,
                        isEditable = editable,
                        description = playlistDescription,
                    ),
                songs =
                    playlistShelf
                        ?.contents
                        ?.getItems()
                        ?.mapNotNull {
                            PlaylistPage.fromMusicResponsiveListItemRenderer(it)
                        } ?: emptyList(),
                songsContinuation =
                    playlistShelf?.contents?.getContinuation()
                        ?: playlistShelf?.continuations?.getContinuation(),
                continuation =
                    response.contents
                        ?.twoColumnBrowseResultsRenderer
                        ?.secondaryContents
                        ?.sectionListRenderer
                        ?.continuations
                        ?.getContinuation(),
            )
        }

    suspend fun playlistContinuation(continuation: String): Result<PlaylistContinuationPage> =
        runCatching {
            val response =
                innerTube
                    .browse(
                        client = WEB_REMIX,
                        continuation = continuation,
                        browseId = "",
                        setLogin = true,
                    ).body<BrowseResponse>()

            val mainContents: List<MusicShelfRenderer.Content> =
                response.continuationContents
                    ?.sectionListContinuation
                    ?.contents
                    ?.mapNotNull { content: SectionListRenderer.Content -> content.musicPlaylistShelfRenderer?.contents }
                    ?.flatten()
                    ?: emptyList()

            val playlistShelfContinuationContents: List<MusicShelfRenderer.Content> =
                response.continuationContents
                    ?.musicPlaylistShelfContinuation
                    ?.contents
                    .orEmpty()

            val musicShelfContinuationContents: List<MusicShelfRenderer.Content> =
                response.continuationContents
                    ?.musicShelfContinuation
                    ?.contents
                    .orEmpty()

            val appendedContents: List<MusicShelfRenderer.Content> =
                response.onResponseReceivedActions
                    ?.firstOrNull()
                    ?.appendContinuationItemsAction
                    ?.continuationItems
                    .orEmpty()

            val allContents =
                mainContents +
                    playlistShelfContinuationContents +
                    musicShelfContinuationContents +
                    appendedContents

            val songs =
                allContents
                    .mapNotNull { content: MusicShelfRenderer.Content -> content.musicResponsiveListItemRenderer }
                    .mapNotNull { renderer -> PlaylistPage.fromMusicResponsiveListItemRenderer(renderer) }

            val nextContinuation =
                if (songs.isEmpty()) {
                    null
                } else {
                    response.continuationContents
                        ?.sectionListContinuation
                        ?.continuations
                        ?.getContinuation()
                        ?: response.continuationContents
                            ?.musicPlaylistShelfContinuation
                            ?.continuations
                            ?.getContinuation()
                        ?: response.continuationContents
                            ?.musicShelfContinuation
                            ?.continuations
                            ?.getContinuation()
                        ?: response.onResponseReceivedActions
                            ?.firstOrNull()
                            ?.appendContinuationItemsAction
                            ?.continuationItems
                            ?.getContinuation()
                        ?: allContents.getContinuation()
                }

            PlaylistContinuationPage(
                songs = songs,
                continuation = nextContinuation,
            )
        }

    private fun extractPlaylistAuthor(
        responsiveHeader: BrowseResponse.Header.MusicHeaderRenderer?,
        detailHeader: BrowseResponse.Header.MusicDetailHeaderRenderer?,
    ): Artist? {
        fun Run.toArtist(): Artist =
            Artist(
                name = text.trim(),
                id = navigationEndpoint?.browseEndpoint?.browseId,
            )

        return responsiveHeader
            ?.straplineTextOne
            ?.runs
            ?.firstOrNull { isLikelyAuthorName(it.text) }
            ?.toArtist()
            ?: detailHeader
                ?.straplineTextOne
                ?.runs
                ?.firstOrNull { isLikelyAuthorName(it.text) }
                ?.toArtist()
            ?: responsiveHeader
                ?.strapline
                ?.runs
                ?.firstOrNull { isLikelyAuthorName(it.text) }
                ?.toArtist()
            ?: detailHeader
                ?.strapline
                ?.runs
                ?.firstOrNull { isLikelyAuthorName(it.text) }
                ?.toArtist()
            ?: responsiveHeader
                ?.subtitle
                ?.runs
                ?.find {
                    it.navigationEndpoint?.browseEndpoint != null && isLikelyAuthorName(it.text)
                }?.toArtist()
            ?: detailHeader
                ?.subtitle
                ?.runs
                ?.find {
                    it.navigationEndpoint?.browseEndpoint != null && isLikelyAuthorName(it.text)
                }?.toArtist()
            ?: detailHeader
                ?.subtitle
                ?.runs
                ?.firstOrNull { isLikelyAuthorName(it.text) }
                ?.toArtist()
            ?: responsiveHeader
                ?.subtitle
                ?.runs
                ?.firstOrNull { isLikelyAuthorName(it.text) }
                ?.toArtist()
            ?: detailHeader
                ?.secondSubtitle
                ?.runs
                ?.find {
                    it.navigationEndpoint?.browseEndpoint != null && isLikelyAuthorName(it.text)
                }?.toArtist()
            ?: responsiveHeader
                ?.secondSubtitle
                ?.runs
                ?.find {
                    it.navigationEndpoint?.browseEndpoint != null && isLikelyAuthorName(it.text)
                }?.toArtist()
    }

    private fun isLikelyAuthorName(text: String?): Boolean {
        if (text.isNullOrBlank()) return false
        val clean = text.trim().lowercase()
        if (clean in AUTHOR_SEPARATORS) return false
        val ignored =
            setOf(
                "playlist",
                "lista de reproducción",
                "lista de reproduccion",
                "álbum",
                "album",
                "ep",
                "single",
                "sencillo",
                "public playlist",
                "private playlist",
                "lista pública",
                "lista publica",
                "lista privada",
                "unknown",
                "desconocido",
            )
        if (clean in ignored) return false
        if (clean.matches(AUTHOR_COUNT_REGEX)) return false
        return true
    }

    companion object {
        private val AUTHOR_SEPARATORS = setOf("•", "·", "|", "-")
        private val AUTHOR_COUNT_REGEX =
            Regex("^[0-9]+(\\s*(canciones|canción|songs|song|tracks|track|videos|video|vistas|views|min|horas|hrs|hr|s))?$")
    }
}
