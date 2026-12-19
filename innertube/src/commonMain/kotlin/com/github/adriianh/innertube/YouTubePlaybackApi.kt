@file:Suppress("LongMethod", "MaxLineLength")

package com.github.adriianh.innertube

import com.github.adriianh.innertube.models.AlbumItem
import com.github.adriianh.innertube.models.ArtistItem
import com.github.adriianh.innertube.models.BrowseEndpoint
import com.github.adriianh.innertube.models.PlaylistItem
import com.github.adriianh.innertube.models.SongItem
import com.github.adriianh.innertube.models.WatchEndpoint
import com.github.adriianh.innertube.models.YouTubeClient
import com.github.adriianh.innertube.models.YouTubeClient.Companion.WEB
import com.github.adriianh.innertube.models.YouTubeClient.Companion.WEB_REMIX
import com.github.adriianh.innertube.models.getContinuation
import com.github.adriianh.innertube.models.response.BrowseResponse
import com.github.adriianh.innertube.models.response.BrowseResponse.Companion.extractItems
import com.github.adriianh.innertube.models.response.GetQueueResponse
import com.github.adriianh.innertube.models.response.GetTranscriptResponse
import com.github.adriianh.innertube.models.response.NextResponse
import com.github.adriianh.innertube.models.response.PlayerResponse
import com.github.adriianh.innertube.pages.NextPage
import com.github.adriianh.innertube.pages.NextResult
import com.github.adriianh.innertube.pages.RelatedPage
import io.ktor.client.call.body
import io.ktor.client.statement.bodyAsText
import kotlin.random.Random

private const val MAX_GET_QUEUE_SIZE = 1000
private val HLS_URI_REGEX = Regex("""URI="([^"]+)"""")

internal class YouTubePlaybackApi(
    private val innerTube: InnerTube,
) {
    suspend fun player(
        videoId: String,
        playlistId: String? = null,
        client: YouTubeClient,
        signatureTimestamp: Int? = null,
    ): Result<PlayerResponse> =
        runCatching {
            innerTube.player(client, videoId, playlistId, signatureTimestamp).body<PlayerResponse>()
        }

    suspend fun hlsAudioPlaylistUrl(
        manifestUrl: String,
        client: YouTubeClient,
    ): Result<String?> =
        runCatching {
            val manifest = innerTube.getHlsManifest(manifestUrl, client).bodyAsText()
            val audioLines =
                manifest
                    .lineSequence()
                    .filter { it.startsWith("#EXT-X-MEDIA:") && it.contains("TYPE=AUDIO") }
                    .toList()
            val preferred =
                audioLines.firstOrNull { it.contains("/itag/234/") || it.contains("GROUP-ID=\"234\"") }
                    ?: audioLines.lastOrNull()
            preferred?.let { line -> HLS_URI_REGEX.find(line)?.groupValues?.get(1) }
        }

    suspend fun registerPlayback(
        playbackTracking: String,
        watchtimeTracking: String? = null,
        playlistId: String? = null,
    ) = runCatching {
        val cpn =
            (1..16)
                .map {
                    "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_"[Random.nextInt(0, 64)]
                }.joinToString("")

        innerTube.registerPlayback(
            url = playbackTracking,
            playlistId = playlistId,
            cpn = cpn,
        )

        if (watchtimeTracking != null) {
            innerTube.registerWatchtime(
                url = watchtimeTracking,
                playlistId = playlistId,
                cpn = cpn,
            )
        }
    }

    suspend fun next(
        endpoint: WatchEndpoint,
        continuation: String? = null,
    ): Result<NextResult> =
        runCatching {
            val response =
                innerTube
                    .next(
                        WEB_REMIX,
                        endpoint.videoId,
                        endpoint.playlistId,
                        endpoint.playlistSetVideoId,
                        endpoint.index,
                        endpoint.params,
                        continuation,
                    ).body<NextResponse>()
            val tabs =
                response.contents.singleColumnMusicWatchNextResultsRenderer.tabbedRenderer.watchNextTabbedResultsRenderer.tabs
            val title =
                tabs[0]
                    .tabRenderer.content
                    ?.musicQueueRenderer
                    ?.header
                    ?.musicQueueHeaderRenderer
                    ?.subtitle
                    ?.runs
                    ?.firstOrNull()
                    ?.text
            val playlistPanelRenderer =
                response.continuationContents?.playlistPanelContinuation
                    ?: tabs[0]
                        .tabRenderer.content
                        ?.musicQueueRenderer
                        ?.content
                        ?.playlistPanelRenderer!!
            val items =
                playlistPanelRenderer.contents.mapNotNull { content ->
                    content.playlistPanelVideoRenderer
                        ?.let(NextPage::fromPlaylistPanelVideoRenderer)
                        ?.let { it to content.playlistPanelVideoRenderer.selected }
                }
            val songs = items.map { it.first }
            val currentIndex = items.indexOfFirst { it.second }.takeIf { it != -1 }
            playlistPanelRenderer.contents
                .lastOrNull()
                ?.automixPreviewVideoRenderer
                ?.content
                ?.automixPlaylistVideoRenderer
                ?.navigationEndpoint
                ?.watchPlaylistEndpoint
                ?.let { watchPlaylistEndpoint ->
                    return@runCatching next(watchPlaylistEndpoint).getOrThrow().let { result ->
                        result.copy(
                            title = title,
                            items = songs + result.items,
                            lyricsEndpoint =
                                tabs
                                    .getOrNull(1)
                                    ?.tabRenderer
                                    ?.endpoint
                                    ?.browseEndpoint,
                            relatedEndpoint =
                                tabs
                                    .getOrNull(2)
                                    ?.tabRenderer
                                    ?.endpoint
                                    ?.browseEndpoint,
                            currentIndex = currentIndex,
                            endpoint = watchPlaylistEndpoint,
                        )
                    }
                }
            NextResult(
                title = title,
                items = songs,
                currentIndex = currentIndex,
                lyricsEndpoint =
                    tabs
                        .getOrNull(1)
                        ?.tabRenderer
                        ?.endpoint
                        ?.browseEndpoint,
                relatedEndpoint =
                    tabs
                        .getOrNull(2)
                        ?.tabRenderer
                        ?.endpoint
                        ?.browseEndpoint,
                continuation = playlistPanelRenderer.continuations?.getContinuation(),
                endpoint = endpoint,
            )
        }

    suspend fun lyrics(endpoint: BrowseEndpoint): Result<String?> =
        runCatching {
            val response =
                innerTube.browse(WEB_REMIX, endpoint.browseId, endpoint.params).body<BrowseResponse>()
            response.contents
                ?.sectionListRenderer
                ?.contents
                ?.firstOrNull { it.musicDescriptionShelfRenderer != null }
                ?.musicDescriptionShelfRenderer
                ?.description
                ?.runs
                ?.joinToString(separator = "") { it.text }
        }

    suspend fun related(endpoint: BrowseEndpoint): Result<RelatedPage> =
        runCatching {
            val response = innerTube.browse(WEB_REMIX, endpoint.browseId).body<BrowseResponse>()

            RelatedPage(
                songs = response.extractItems<SongItem> { renderer -> renderer!!.isAudioTrack },
                albums = response.extractItems<AlbumItem>(),
                artists = response.extractItems<ArtistItem>(),
                playlists = response.extractItems<PlaylistItem>(),
            )
        }

    suspend fun queue(
        videoIds: List<String>? = null,
        playlistId: String? = null,
    ): Result<List<SongItem>> =
        runCatching {
            if (videoIds != null) {
                check(videoIds.size <= MAX_GET_QUEUE_SIZE)
            }
            innerTube
                .getQueue(WEB_REMIX, videoIds, playlistId)
                .body<GetQueueResponse>()
                .queueDatas
                .mapNotNull {
                    it.content.playlistPanelVideoRenderer?.let { renderer ->
                        NextPage.fromPlaylistPanelVideoRenderer(renderer)
                    }
                }
        }

    suspend fun transcript(videoId: String): Result<String> =
        runCatching {
            val response = innerTube.getTranscript(WEB, videoId).body<GetTranscriptResponse>()
            response.actions
                ?.firstOrNull()
                ?.updateEngagementPanelAction
                ?.content
                ?.transcriptRenderer
                ?.body
                ?.transcriptBodyRenderer
                ?.cueGroups
                ?.joinToString(
                    separator = "\n",
                ) { group ->
                    val time =
                        group.transcriptCueGroupRenderer.cues[0]
                            .transcriptCueRenderer.startOffsetMs
                    val text =
                        group.transcriptCueGroupRenderer.cues[0]
                            .transcriptCueRenderer.cue.simpleText
                            .trim('♪')
                            .trim(' ')
                    val min = (time / 60000).toString().padStart(2, '0')
                    val sec = ((time / 1000) % 60).toString().padStart(2, '0')
                    val ms = (time % 1000).toString().padStart(3, '0')
                    "[$min:$sec.$ms]$text"
                }!!
        }
}
