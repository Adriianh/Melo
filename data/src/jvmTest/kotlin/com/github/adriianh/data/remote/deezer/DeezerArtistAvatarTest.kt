package com.github.adriianh.data.remote.deezer

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

class DeezerArtistAvatarTest {
    @Test
    fun resolvesExactArtistAvatarAndCachesInMemory() =
        runTest {
            var requestCount = 0
            val engine =
                MockEngine {
                    requestCount++
                    respond(
                        content =
                            """
                            {
                              "data": [
                                {
                                  "id": 1,
                                  "name": "Tyler, The Creator Tribute",
                                  "picture_medium": "https://cdn.example/tribute.jpg"
                                },
                                {
                                  "id": 2,
                                  "name": "Tyler, The Creator",
                                  "picture_medium": "https://cdn.example/tyler-pfp.jpg"
                                }
                              ],
                              "total": 2
                            }
                            """.trimIndent(),
                        status = HttpStatusCode.OK,
                        headers = headersOf(HttpHeaders.ContentType, "application/json"),
                    )
                }
            val httpClient =
                HttpClient(engine) {
                    install(ContentNegotiation) {
                        json(Json { ignoreUnknownKeys = true })
                    }
                }
            val client = DeezerApiClient(httpClient)

            val first = client.findArtistAvatarUrl("Tyler, The Creator")
            val second = client.findArtistAvatarUrl("Tyler, The Creator")

            assertEquals("https://cdn.example/tyler-pfp.jpg", first)
            assertEquals("https://cdn.example/tyler-pfp.jpg", second)
            assertEquals(1, requestCount)
        }
}
