package com.github.adriianh.innertube

import com.github.adriianh.innertube.models.YouTubeClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class YouTubePlaylistApiTest {
    @Test
    fun `deletePlaylist strips VL prefix from playlistId`() =
        runTest {
            var capturedBody = ""
            val engine =
                MockEngine { request ->
                    capturedBody = (request.body as TextContent).text
                    respond(
                        content = "{}",
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }
            val innerTube = InnerTube(engineOverride = engine)

            innerTube.deletePlaylist(YouTubeClient.WEB_REMIX, "VLPL12345")

            assertTrue(
                capturedBody.contains("\"playlistId\":\"PL12345\""),
                "Expected VL prefix to be stripped, got: $capturedBody",
            )
        }

    @Test
    fun `playlist extracts continuation from musicPlaylistShelfRenderer continuations and parses shelf continuation`() =
        runTest {
            val firstPageJson =
                """
                {
                  "responseContext": { "visitorData": "v" },
                  "contents": {
                    "twoColumnBrowseResultsRenderer": {
                      "tabs": [],
                      "secondaryContents": {
                        "sectionListRenderer": {
                          "contents": [
                            {
                              "musicPlaylistShelfRenderer": {
                                "playlistId": "PL_BIG",
                                "collapsedItemCount": 0,
                                "contents": [
                                  ${songItemJson("vid_1", "Song 1")}
                                ],
                                "continuations": [
                                  {
                                    "nextContinuationData": {
                                      "continuation": "TOKEN_PAGE_2"
                                    }
                                  }
                                ]
                              }
                            }
                          ]
                        }
                      }
                    }
                  }
                }
                """.trimIndent()

            val secondPageJson =
                """
                {
                  "responseContext": { "visitorData": "v" },
                  "continuationContents": {
                    "musicPlaylistShelfContinuation": {
                      "contents": [
                        ${songItemJson("vid_2", "Song 2")}
                      ],
                      "continuations": []
                    }
                  }
                }
                """.trimIndent()

            var callIndex = 0
            val engine =
                MockEngine { _ ->
                    val payload = if (callIndex++ == 0) firstPageJson else secondPageJson
                    respond(
                        content = payload,
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                    )
                }

            val api = YouTubePlaylistApi(InnerTube(engineOverride = engine))

            val page1 = api.playlist("PL_BIG").getOrThrow()
            assertEquals(listOf("vid_1"), page1.songs.map { it.id })
            assertEquals("TOKEN_PAGE_2", page1.songsContinuation)

            val page2 = api.playlistContinuation("TOKEN_PAGE_2").getOrThrow()
            assertEquals(listOf("vid_2"), page2.songs.map { it.id })
            assertNull(page2.continuation)
        }

    private fun songItemJson(
        videoId: String,
        title: String,
    ): String =
        """
        {
          "musicResponsiveListItemRenderer": {
            "playlistItemData": { "videoId": "$videoId" },
            "thumbnail": {
              "musicThumbnailRenderer": {
                "thumbnail": {
                  "thumbnails": [{ "url": "https://img.example/$videoId.jpg", "width": 120, "height": 120 }]
                },
                "thumbnailCrop": "MUSIC_THUMBNAIL_CROP_UNSPECIFIED",
                "thumbnailScale": "MUSIC_THUMBNAIL_SCALE_ASPECT_FILL"
              }
            },
            "flexColumns": [
              {
                "musicResponsiveListItemFlexColumnRenderer": {
                  "text": { "runs": [{ "text": "$title" }] }
                }
              },
              {
                "musicResponsiveListItemFlexColumnRenderer": {
                  "text": { "runs": [{ "text": "Artist" }] }
                }
              }
            ]
          }
        }
        """.trimIndent()
}
