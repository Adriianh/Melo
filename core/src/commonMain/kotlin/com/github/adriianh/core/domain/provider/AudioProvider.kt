package com.github.adriianh.core.domain.provider

interface AudioProvider {
    suspend fun getSourceId(artist: String, title: String, durationMs: Long = 0L): String?
    suspend fun getStreamUrl(sourceId: String): String?

    /** Age-gate-specific resolution (e.g. with cookies + po_token). Defaults to [getStreamUrl]. */
    suspend fun getAgeRestrictedStreamUrl(sourceId: String): String? = getStreamUrl(sourceId)

    /** Evicts any in-memory cached stream URL for [sourceId] after a playback failure (e.g. HTTP 403). */
    suspend fun invalidateStreamUrl(sourceId: String) = Unit

    suspend fun downloadAudio(
        source: String,
        destination: String,
        format: String,
        quality: String,
        embedMetadata: Boolean = true,
    ): String?
}
