package com.github.adriianh.data.remote.itunes

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json

class ItunesApiClient(
    private val httpClient: HttpClient,
) {
    /**
     * Apple's iTunes Search API responds with `Content-Type: text/javascript; charset=utf-8`
     * instead of `application/json`, which causes Ktor's default JSON ContentNegotiation to throw
     * `NoTransformationFoundException`. Decoding the raw text bypasses that mismatch reliably.
     */
    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
            explicitNulls = false
        }

    suspend fun search(
        query: String,
        limit: Int = 20,
    ): List<ItunesTrackDto> =
        try {
            val payload =
                httpClient
                    .get("https://itunes.apple.com/search") {
                        parameter("term", query)
                        parameter("media", "music")
                        parameter("entity", "song")
                        parameter("limit", limit)
                    }.bodyAsText()
            json.decodeFromString<ItunesSearchResponse>(payload).results
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }

    suspend fun getTrack(id: String): ItunesTrackDto? =
        try {
            val payload =
                httpClient
                    .get("https://itunes.apple.com/lookup") {
                        parameter("id", id)
                        parameter("entity", "song")
                    }.bodyAsText()
            json
                .decodeFromString<ItunesSearchResponse>(payload)
                .results
                .firstOrNull()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

    /**
     * Searches iTunes for a track by title + artist and returns the best matching
     * artwork URL, or null if nothing is found. Used as a fallback to provide
     * artwork for tracks that come from providers without artwork (e.g. Piped).
     */
    suspend fun searchArtwork(
        title: String,
        artist: String,
    ): String? =
        try {
            val results = search(query = "$title $artist", limit = 5)
            val normalizedTitle = title.lowercase().trim()
            val normalizedArtist = artist.lowercase().trim()

            val best =
                results.firstOrNull { dto ->
                    dto.artistName.lowercase().contains(normalizedArtist) &&
                        dto.trackName.lowercase().contains(normalizedTitle) &&
                        dto.artworkUrl100 != null
                }

            best?.artworkUrl100?.replace("100x100bb", "300x300bb")
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
}
