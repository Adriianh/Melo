package com.github.adriianh.data.provider.discovery

import com.github.adriianh.data.remote.itunes.ItunesApiClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ItunesDiscoveryProviderTest {
    @Test
    fun decodesTextJavascriptResponseAndCachesGenre() =
        runTest {
            var requestCount = 0
            val engine =
                MockEngine {
                    requestCount++
                    respond(
                        content =
                            """
                            {
                              "resultCount": 1,
                              "results": [
                                {
                                  "trackId": 123,
                                  "trackName": "luther",
                                  "artistName": "Kendrick Lamar & SZA",
                                  "primaryGenreName": "Hip-Hop/Rap"
                                }
                              ]
                            }
                            """.trimIndent(),
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "text/javascript; charset=utf-8"),
                    )
                }
            val apiClient = ItunesApiClient(HttpClient(engine))
            val provider = ItunesDiscoveryProvider(apiClient)

            val first = provider.resolveTrackGenre(title = "luther", artist = "Kendrick Lamar, SZA")
            val second = provider.resolveTrackGenre(title = "luther", artist = "Kendrick Lamar, SZA")

            assertEquals("Hip-Hop/Rap", first)
            assertEquals("Hip-Hop/Rap", second)
            assertEquals(1, requestCount)
        }
}
