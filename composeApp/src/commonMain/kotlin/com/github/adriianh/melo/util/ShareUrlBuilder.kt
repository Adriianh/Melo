package com.github.adriianh.melo.util

import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.model.search.SearchResult

/**
 * Builds a shareable YouTube Music URL for [track], or `null` for local tracks without a remote ID.
 */
fun buildTrackShareUrl(track: Track): String? = buildSongShareUrl(track.id)

/**
 * Builds a shareable YouTube Music URL for a song [trackId], or `null` for local/invalid IDs.
 */
fun buildSongShareUrl(trackId: String): String? {
    val trimmed = trackId.trim()
    val rejected =
        trimmed.isEmpty() ||
            trimmed.startsWith("local:") ||
            trimmed.startsWith("file:") ||
            trimmed.contains("::") ||
            trimmed.any { it.isWhitespace() }
    return if (rejected) {
        null
    } else {
        trimmed
            .stripRemoteProviderPrefix()
            .takeIf { it.isNotBlank() && it.none(Char::isWhitespace) }
            ?.let { "https://music.youtube.com/watch?v=$it" }
    }
}

/**
 * Builds a shareable YouTube Music URL for [entity], or `null` if no remote URL can be derived.
 */
fun buildEntityShareUrl(entity: SearchResult): String? =
    when (entity) {
        is SearchResult.Song -> buildTrackShareUrl(entity.track)
        is SearchResult.Album -> buildAlbumShareUrl(entity.id)
        is SearchResult.Playlist -> buildPlaylistShareUrl(entity.id)
        is SearchResult.Artist -> buildArtistShareUrl(entity.id)
    }

/**
 * Builds a shareable YouTube Music URL for an album [id], rejecting local/synthetic stats keys.
 */
fun buildAlbumShareUrl(id: String?): String? {
    val cleaned = sanitizeRemoteBrowseId(id) ?: return null
    return when {
        cleaned.startsWith("OLAK") || cleaned.startsWith("PL") ->
            "https://music.youtube.com/playlist?list=$cleaned"

        cleaned.startsWith("VL") && cleaned.length > 2 ->
            "https://music.youtube.com/playlist?list=${cleaned.removePrefix("VL")}"

        cleaned.startsWith("MPREb_") || cleaned.startsWith("FEmusic") ->
            "https://music.youtube.com/browse/$cleaned"

        else -> null
    }
}

/**
 * Builds a shareable YouTube Music URL for a playlist [id], falling back to [remoteId] for synced
 * local playlists and returning `null` for local-only playlists.
 */
fun buildPlaylistShareUrl(
    id: String?,
    remoteId: String? = null,
): String? {
    val rawCandidate =
        when {
            id.isNullOrBlank() -> remoteId
            id.trim().startsWith("local:") -> remoteId
            else -> id
        }?.trim() ?: return null

    val rejected =
        rawCandidate.isEmpty() ||
            rawCandidate.startsWith("local:") ||
            rawCandidate.startsWith("file:") ||
            rawCandidate.contains("::") ||
            rawCandidate.any(Char::isWhitespace)

    return if (rejected) {
        null
    } else {
        rawCandidate
            .stripRemoteProviderPrefix()
            .removePrefix("VL")
            .trim()
            .takeIf { it.isNotBlank() && it.none(Char::isWhitespace) }
            ?.let { "https://music.youtube.com/playlist?list=$it" }
    }
}

/**
 * Builds a shareable YouTube Music URL for an artist channel/browse [id], rejecting synthetic
 * lowercase artist-name keys.
 */
fun buildArtistShareUrl(id: String?): String? {
    val cleaned = sanitizeRemoteBrowseId(id) ?: return null
    return when {
        cleaned.startsWith("UC") && cleaned.length > 2 ->
            "https://music.youtube.com/channel/$cleaned"

        (cleaned.startsWith("MP") || cleaned.startsWith("FE")) && cleaned.length > 2 ->
            "https://music.youtube.com/browse/$cleaned"

        else -> null
    }
}

private val REJECTED_BROWSE_PREFIXES = listOf("local:", "file:", "piped:", "itunes:")

private fun sanitizeRemoteBrowseId(id: String?): String? {
    val raw = id?.trim() ?: return null
    val invalid =
        raw.isEmpty() ||
            REJECTED_BROWSE_PREFIXES.any { raw.startsWith(it) } ||
            raw.contains("::") ||
            raw.any(Char::isWhitespace)
    return if (invalid) null else raw.removePrefix("yt:").trim().takeIf { it.isNotBlank() }
}

/**
 * Resolves a shareable YouTube Music URL for a statistics/ranking entity, or `null` if local/private.
 */
fun buildStatsEntityShareUrl(
    tab: RankingTab,
    entityId: String,
    remotePlaylistId: String? = null,
): String? =
    when (tab) {
        RankingTab.SONGS -> buildSongShareUrl(entityId)
        RankingTab.ALBUMS -> buildAlbumShareUrl(entityId)
        RankingTab.ARTISTS -> buildArtistShareUrl(entityId)
        RankingTab.PLAYLISTS -> buildPlaylistShareUrl(entityId, remoteId = remotePlaylistId)
    }

private fun String.stripRemoteProviderPrefix(): String =
    removePrefix("yt:")
        .removePrefix("piped:")
        .trim()
