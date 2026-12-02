package com.github.adriianh.data.provider.discovery

import com.github.adriianh.core.domain.model.SimilarTrack
import com.github.adriianh.core.domain.provider.DiscoveryProvider
import com.github.adriianh.data.remote.itunes.ItunesApiClient
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val MAX_CACHE_ENTRIES = 256

/**
 * Keyless genre discovery backed by the public iTunes Search API.
 * Results are cached in memory per normalized artist/track to keep network usage minimal.
 */
class ItunesDiscoveryProvider(
    private val apiClient: ItunesApiClient,
) : DiscoveryProvider {
    private val cacheMutex = Mutex()
    private val artistGenreCache = LinkedHashMap<String, List<String>>()
    private val trackGenreCache = LinkedHashMap<String, String>()

    override suspend fun getSimilarTracks(
        artist: String,
        title: String,
        limit: Int,
    ): List<SimilarTrack> = emptyList()

    override suspend fun getGenres(artist: String): List<String> {
        val primaryArtist = extractPrimaryArtist(artist)
        if (primaryArtist.isBlank()) return emptyList()
        val key = primaryArtist.lowercase()

        val cached = cacheMutex.withLock { artistGenreCache[key] }
        return cached ?: run {
            val resolved =
                runCatching {
                    apiClient
                        .search(query = primaryArtist, limit = 5)
                        .mapNotNull { dto -> dto.primaryGenreName?.trim()?.takeIf { it.isNotEmpty() } }
                        .distinct()
                }.getOrElse { emptyList() }

            if (resolved.isNotEmpty()) {
                cacheMutex.withLock {
                    if (artistGenreCache.size >= MAX_CACHE_ENTRIES) {
                        artistGenreCache.keys.firstOrNull()?.let { artistGenreCache.remove(it) }
                    }
                    artistGenreCache[key] = resolved
                }
            }
            resolved
        }
    }

    suspend fun resolveTrackGenre(
        title: String,
        artist: String,
    ): String? {
        val primaryArtist = extractPrimaryArtist(artist)
        val cleanTitle = title.trim()
        if (primaryArtist.isBlank() && cleanTitle.isBlank()) return null
        val trackKey = "${primaryArtist.lowercase()}|${cleanTitle.lowercase()}"

        val cached = cacheMutex.withLock { trackGenreCache[trackKey] }
        return cached ?: run {
            val query = listOf(cleanTitle, primaryArtist).filter { it.isNotBlank() }.joinToString(" ")
            val matched =
                runCatching {
                    apiClient
                        .search(query = query, limit = 3)
                        .firstOrNull { dto -> !dto.primaryGenreName.isNullOrBlank() }
                        ?.primaryGenreName
                        ?.trim()
                }.getOrNull()
                    ?: getGenres(primaryArtist).firstOrNull()

            if (!matched.isNullOrBlank()) {
                cacheMutex.withLock {
                    if (trackGenreCache.size >= MAX_CACHE_ENTRIES) {
                        trackGenreCache.keys.firstOrNull()?.let { trackGenreCache.remove(it) }
                    }
                    trackGenreCache[trackKey] = matched
                }
            }
            matched
        }
    }

    companion object {
        internal fun extractPrimaryArtist(rawArtist: String): String =
            rawArtist
                .split(Regex("""\s*(?:,|&|\bfeat\.?|\bft\.?|\bwith\b)\s*""", RegexOption.IGNORE_CASE))
                .firstOrNull()
                ?.trim()
                .orEmpty()
    }
}
