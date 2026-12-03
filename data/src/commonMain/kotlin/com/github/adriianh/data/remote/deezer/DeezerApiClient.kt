package com.github.adriianh.data.remote.deezer

import com.github.adriianh.core.domain.model.SimilarTrack
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.utils.io.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val BASE_URL = "https://api.deezer.com"
private const val MAX_AVATAR_CACHE_ENTRIES = 256

/**
 * Client for the Deezer public API.
 * No authentication required — all endpoints used here are freely accessible.
 */
class DeezerApiClient(
    private val httpClient: HttpClient,
) {
    private val avatarCacheMutex = Mutex()
    private val avatarCache = LinkedHashMap<String, String>()

    /**
     * Resolves the artist profile photo URL for [artistName] via Deezer's public artist search,
     * cached in memory per normalized artist name.
     */
    suspend fun findArtistAvatarUrl(artistName: String): String? {
        val cleanName = artistName.trim()
        if (cleanName.isBlank()) return null
        val key = cleanName.lowercase()

        val cached = avatarCacheMutex.withLock { avatarCache[key] }
        return cached ?: run {
            val resolved =
                try {
                    val response =
                        httpClient
                            .get("$BASE_URL/search/artist") {
                                parameter("q", cleanName)
                                parameter("limit", 3)
                            }.body<DeezerSearchResponse<DeezerArtistDto>>()
                    val best =
                        response.data.firstOrNull { it.name.equals(cleanName, ignoreCase = true) }
                            ?: response.data.firstOrNull()
                    best?.pictureMedium?.takeIf { it.isNotBlank() }
                        ?: best?.pictureBig?.takeIf { it.isNotBlank() }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
            if (resolved != null) {
                avatarCacheMutex.withLock {
                    if (avatarCache.size >= MAX_AVATAR_CACHE_ENTRIES) {
                        avatarCache.keys.firstOrNull()?.let { avatarCache.remove(it) }
                    }
                    avatarCache[key] = resolved
                }
            }
            resolved
        }
    }

    /**
     * Resolves the Deezer artist ID for the given [artistName].
     * Returns null if the artist cannot be found.
     */
    suspend fun findArtistId(artistName: String): Long? =
        try {
            val response =
                httpClient
                    .get("$BASE_URL/search/artist") {
                        parameter("q", artistName)
                        parameter("limit", 1)
                    }.body<DeezerSearchResponse<DeezerArtistDto>>()
            response.data.firstOrNull()?.id
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

    /**
     * Returns a radio-style mix for the given artist — tracks from that artist and
     * similar artists curated by Deezer. This is the primary source for similar track discovery.
     */
    suspend fun getArtistRadio(
        artistId: Long,
        limit: Int = 25,
    ): List<SimilarTrack> =
        try {
            val response =
                httpClient
                    .get("$BASE_URL/artist/$artistId/radio") {
                        parameter("limit", limit)
                    }.body<DeezerSearchResponse<DeezerTrackDto>>()

            response.data
                .filter { it.duration in 30..600 }
                .map { track ->
                    SimilarTrack(
                        title = track.title,
                        artist = track.artist.name,
                        // Deezer doesn't provide a similarity score; rank is used as a proxy,
                        // normalised into [0.0, 1.0] relative to a practical maximum of 1_000_000.
                        match = (track.rank.coerceAtMost(1_000_000L) / 1_000_000.0),
                    )
                }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }

    /**
     * Returns the top tracks for the given artist.
     * Used as a secondary fallback when [getArtistRadio] returns no results.
     */
    suspend fun getArtistTopTracks(
        artistId: Long,
        limit: Int = 20,
    ): List<SimilarTrack> =
        try {
            val response =
                httpClient
                    .get("$BASE_URL/artist/$artistId/top") {
                        parameter("limit", limit)
                    }.body<DeezerSearchResponse<DeezerTrackDto>>()

            response.data
                .filter { it.duration in 30..600 }
                .mapIndexed { index, track ->
                    SimilarTrack(
                        title = track.title,
                        artist = track.artist.name,
                        // Top tracks are ordered by popularity; invert index for a descending score.
                        match = 1.0 - (index.toDouble() / response.data.size.coerceAtLeast(1)),
                    )
                }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }

    /**
     * High-level helper: given an artist name, finds its Deezer ID and returns a radio mix.
     * Returns an empty list if the artist cannot be resolved or any request fails.
     */
    suspend fun getSimilarTracks(
        artist: String,
        limit: Int = 25,
    ): List<SimilarTrack> {
        val artistId = findArtistId(artist) ?: return emptyList()
        val radio = getArtistRadio(artistId, limit)
        if (radio.isNotEmpty()) return radio
        return getArtistTopTracks(artistId, limit)
    }
}
