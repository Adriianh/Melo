@file:Suppress("LongMethod", "MaxLineLength")

package com.github.adriianh.innertube

import com.github.adriianh.innertube.models.AlbumItem
import com.github.adriianh.innertube.models.GridRenderer
import com.github.adriianh.innertube.models.MusicResponsiveListItemRenderer
import com.github.adriianh.innertube.models.MusicTwoRowItemRenderer
import com.github.adriianh.innertube.models.YouTubeClient.Companion.WEB_REMIX
import com.github.adriianh.innertube.models.getContinuation
import com.github.adriianh.innertube.models.response.BrowseResponse
import com.github.adriianh.innertube.pages.BrowseResult
import com.github.adriianh.innertube.pages.ExplorePage
import com.github.adriianh.innertube.pages.HomePage
import com.github.adriianh.innertube.pages.MoodAndGenres
import com.github.adriianh.innertube.pages.NewReleaseAlbumPage
import com.github.adriianh.innertube.pages.RelatedPage
import com.github.adriianh.innertube.pages.SearchSummaryPage
import io.ktor.client.call.body

internal class YouTubeExploreApi(
    private val innerTube: InnerTube,
) {
    suspend fun home(
        continuation: String? = null,
        params: String? = null,
    ): Result<HomePage> =
        runCatching {
            if (continuation != null) {
                return@runCatching homeContinuation(continuation).getOrThrow()
            }
            val response =
                innerTube
                    .browse(
                        client = WEB_REMIX,
                        browseId = "FEmusic_home",
                        params = params,
                        setLogin = true,
                    ).body<BrowseResponse>()
            val nextContinuation =
                response.contents
                    ?.singleColumnBrowseResultsRenderer
                    ?.tabs
                    ?.firstOrNull()
                    ?.tabRenderer
                    ?.content
                    ?.sectionListRenderer
                    ?.continuations
                    ?.getContinuation()
            val sectionListRender =
                response.contents
                    ?.singleColumnBrowseResultsRenderer
                    ?.tabs
                    ?.firstOrNull()
                    ?.tabRenderer
                    ?.content
                    ?.sectionListRenderer
            val sections =
                sectionListRender
                    ?.contents!!
                    .mapNotNull { content ->
                        when {
                            content.musicCarouselShelfRenderer != null ->
                                HomePage.Section.fromMusicCarouselShelfRenderer(content.musicCarouselShelfRenderer)

                            content.musicShelfRenderer != null ->
                                HomePage.Section.fromMusicShelfRenderer(content.musicShelfRenderer)

                            content.gridRenderer != null ->
                                HomePage.Section.fromGridRenderer(content.gridRenderer)

                            content.musicTastebuilderShelfRenderer != null ->
                                HomePage.Section.fromMusicTasteBuilderShelfRenderer(content.musicTastebuilderShelfRenderer)

                            else -> null
                        }
                    }.toMutableList()
            val chips =
                sectionListRender.header?.chipCloudRenderer?.chips?.mapNotNull {
                    HomePage.Chip.fromChipCloudChipRenderer(it)
                }
            HomePage(chips, sections, nextContinuation)
        }

    private suspend fun homeContinuation(continuation: String): Result<HomePage> =
        runCatching {
            val response =
                innerTube
                    .browse(
                        client = WEB_REMIX,
                        continuation = continuation,
                        setLogin = true,
                    ).body<BrowseResponse>()
            val sections =
                response.continuationContents
                    ?.sectionListContinuation
                    ?.contents
                    ?.mapNotNull { content ->
                        when {
                            content.musicCarouselShelfRenderer != null ->
                                HomePage.Section.fromMusicCarouselShelfRenderer(content.musicCarouselShelfRenderer)

                            content.musicShelfRenderer != null ->
                                HomePage.Section.fromMusicShelfRenderer(content.musicShelfRenderer)

                            content.gridRenderer != null ->
                                HomePage.Section.fromGridRenderer(content.gridRenderer)

                            content.musicTastebuilderShelfRenderer != null ->
                                HomePage.Section.fromMusicTasteBuilderShelfRenderer(content.musicTastebuilderShelfRenderer)

                            else -> null
                        }
                    }.orEmpty()
            val nextContinuation =
                if (sections.isEmpty()) {
                    null
                } else {
                    response.continuationContents
                        ?.sectionListContinuation
                        ?.continuations
                        ?.getContinuation()
                }
            HomePage(
                chips = null,
                sections = sections,
                continuation = nextContinuation,
            )
        }

    suspend fun explore(): Result<ExplorePage> =
        runCatching {
            val response =
                innerTube.browse(WEB_REMIX, browseId = "FEmusic_explore").body<BrowseResponse>()
            val sectionListRender =
                response.contents
                    ?.singleColumnBrowseResultsRenderer
                    ?.tabs
                    ?.firstOrNull()
                    ?.tabRenderer
                    ?.content
                    ?.sectionListRenderer
            ExplorePage(
                newReleaseAlbums =
                    sectionListRender
                        ?.contents
                        ?.find {
                            it.musicCarouselShelfRenderer
                                ?.header
                                ?.musicCarouselShelfBasicHeaderRenderer
                                ?.moreContentButton
                                ?.buttonRenderer
                                ?.navigationEndpoint
                                ?.browseEndpoint
                                ?.browseId ==
                                "FEmusic_new_releases_albums"
                        }?.musicCarouselShelfRenderer
                        ?.contents
                        ?.mapNotNull { it.musicTwoRowItemRenderer }
                        ?.mapNotNull(NewReleaseAlbumPage::fromMusicTwoRowItemRenderer)
                        .orEmpty(),
                moodAndGenres =
                    sectionListRender
                        ?.contents
                        ?.find {
                            it.musicCarouselShelfRenderer
                                ?.header
                                ?.musicCarouselShelfBasicHeaderRenderer
                                ?.moreContentButton
                                ?.buttonRenderer
                                ?.navigationEndpoint
                                ?.browseEndpoint
                                ?.browseId ==
                                "FEmusic_moods_and_genres"
                        }?.musicCarouselShelfRenderer
                        ?.contents
                        ?.mapNotNull { it.musicNavigationButtonRenderer }
                        ?.mapNotNull(MoodAndGenres.Companion::fromMusicNavigationButtonRenderer)
                        .orEmpty(),
                sections =
                    sectionListRender
                        ?.contents
                        ?.mapNotNull { content ->
                            when {
                                content.musicCarouselShelfRenderer != null ->
                                    HomePage.Section.fromMusicCarouselShelfRenderer(content.musicCarouselShelfRenderer)

                                content.musicShelfRenderer != null ->
                                    HomePage.Section.fromMusicShelfRenderer(content.musicShelfRenderer)

                                content.gridRenderer != null ->
                                    HomePage.Section.fromGridRenderer(content.gridRenderer)

                                else -> null
                            }
                        }.orEmpty(),
            )
        }

    suspend fun charts(): Result<List<HomePage.Section>> =
        runCatching {
            val response =
                innerTube.browse(WEB_REMIX, browseId = "FEmusic_charts").body<BrowseResponse>()
            response.contents
                ?.singleColumnBrowseResultsRenderer
                ?.tabs
                ?.firstOrNull()
                ?.tabRenderer
                ?.content
                ?.sectionListRenderer
                ?.contents
                ?.mapNotNull { content ->
                    when {
                        content.musicCarouselShelfRenderer != null ->
                            HomePage.Section.fromMusicCarouselShelfRenderer(content.musicCarouselShelfRenderer)

                        content.musicShelfRenderer != null ->
                            HomePage.Section.fromMusicShelfRenderer(content.musicShelfRenderer)

                        content.gridRenderer != null ->
                            HomePage.Section.fromGridRenderer(content.gridRenderer)

                        else -> null
                    }
                }.orEmpty()
        }

    suspend fun newReleaseAlbums(): Result<List<AlbumItem>> =
        runCatching {
            val response =
                innerTube
                    .browse(WEB_REMIX, browseId = "FEmusic_new_releases_albums")
                    .body<BrowseResponse>()
            response.contents
                ?.singleColumnBrowseResultsRenderer
                ?.tabs
                ?.firstOrNull()
                ?.tabRenderer
                ?.content
                ?.sectionListRenderer
                ?.contents
                ?.firstOrNull()
                ?.gridRenderer
                ?.items
                ?.mapNotNull { it.musicTwoRowItemRenderer }
                ?.mapNotNull(NewReleaseAlbumPage::fromMusicTwoRowItemRenderer)
                .orEmpty()
        }

    suspend fun moodAndGenres(): Result<List<MoodAndGenres>> =
        runCatching {
            val response =
                innerTube
                    .browse(WEB_REMIX, browseId = "FEmusic_moods_and_genres")
                    .body<BrowseResponse>()
            response.contents
                ?.singleColumnBrowseResultsRenderer
                ?.tabs
                ?.firstOrNull()
                ?.tabRenderer
                ?.content
                ?.sectionListRenderer
                ?.contents!!
                .mapNotNull(MoodAndGenres.Companion::fromSectionListRendererContent)
        }

    suspend fun browse(
        browseId: String,
        params: String?,
    ): Result<BrowseResult> =
        runCatching {
            val response =
                innerTube
                    .browse(WEB_REMIX, browseId = browseId, params = params)
                    .body<BrowseResponse>()
            BrowseResult(
                title =
                    response.header
                        ?.musicHeaderRenderer
                        ?.title
                        ?.runs
                        ?.firstOrNull()
                        ?.text,
                items =
                    response.contents
                        ?.singleColumnBrowseResultsRenderer
                        ?.tabs
                        ?.firstOrNull()
                        ?.tabRenderer
                        ?.content
                        ?.sectionListRenderer
                        ?.contents
                        ?.mapNotNull { content ->
                            when {
                                content.gridRenderer != null -> {
                                    BrowseResult.Item(
                                        title =
                                            content.gridRenderer.header
                                                ?.gridHeaderRenderer
                                                ?.title
                                                ?.runs
                                                ?.firstOrNull()
                                                ?.text,
                                        items =
                                            content.gridRenderer.items
                                                .mapNotNull(GridRenderer.Item::musicTwoRowItemRenderer)
                                                .mapNotNull(RelatedPage.Companion::fromMusicTwoRowItemRenderer),
                                    )
                                }

                                content.musicCarouselShelfRenderer != null -> {
                                    BrowseResult.Item(
                                        title =
                                            content.musicCarouselShelfRenderer.header
                                                ?.musicCarouselShelfBasicHeaderRenderer
                                                ?.title
                                                ?.runs
                                                ?.firstOrNull()
                                                ?.text,
                                        items =
                                            content.musicCarouselShelfRenderer.contents
                                                .mapNotNull { content2 ->
                                                    val renderer =
                                                        content2.musicTwoRowItemRenderer
                                                            ?: content2.musicResponsiveListItemRenderer
                                                    renderer?.let {
                                                        when (renderer) {
                                                            is MusicTwoRowItemRenderer ->
                                                                RelatedPage.fromMusicTwoRowItemRenderer(renderer)

                                                            is MusicResponsiveListItemRenderer ->
                                                                SearchSummaryPage.fromMusicResponsiveListItemRenderer(
                                                                    renderer,
                                                                )

                                                            else -> null
                                                        }
                                                    }
                                                },
                                    )
                                }

                                else -> null
                            }
                        }.orEmpty(),
            )
        }
}
