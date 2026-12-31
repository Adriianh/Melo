package com.github.adriianh.melo.ui.library

import com.github.adriianh.core.domain.model.Track

enum class LikeOrigin {
    LOCAL_ONLY,
    REMOTE_ONLY,
    SYNCED,
}

data class MergedLikedTracks(
    val tracks: List<Track> = emptyList(),
    val origins: Map<String, LikeOrigin> = emptyMap(),
)

internal fun isLocalLikeId(id: String): Boolean = id.startsWith("local:") || id.startsWith("file:")

fun canonicalLikeKey(track: Track): String {
    val remoteSource =
        track.sourceId
            ?.trim()
            ?.takeIf { it.isNotEmpty() && !isLocalLikeId(it) }
    if (remoteSource != null) {
        return remoteSource.removePrefix("piped:")
    }
    return canonicalLikeKeyFromId(track.id)
}

fun canonicalLikeKeyFromId(trackId: String): String {
    val trimmed = trackId.trim()
    return if (isLocalLikeId(trimmed)) trimmed else trimmed.removePrefix("piped:")
}

internal fun extractRemoteVideoId(track: Track): String? {
    val candidate =
        track.sourceId
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: track.id.trim().removePrefix("piped:")
    val isNonYouTube =
        candidate.isEmpty() ||
            candidate.startsWith("local:") ||
            candidate.startsWith("file:") ||
            candidate.startsWith("itunes:") ||
            candidate.startsWith("spotify:")
    return if (isNonYouTube) null else candidate.removePrefix("piped:")
}

fun mergeLikedTracks(
    localTracks: List<Track>,
    remoteTracks: List<Track>,
): MergedLikedTracks {
    val remoteByKey = indexTracksByCanonicalKey(remoteTracks)
    val merged = ArrayList<Track>(localTracks.size + remoteTracks.size)
    val origins = LinkedHashMap<String, LikeOrigin>(localTracks.size + remoteTracks.size)

    for (local in localTracks) {
        val key = canonicalLikeKey(local)
        if (key.isEmpty() || key in origins) continue
        val remote = remoteByKey[key]
        merged.add(if (remote != null) selectPreferredLikedTrack(local, remote) else local)
        origins[key] = if (remote != null) LikeOrigin.SYNCED else LikeOrigin.LOCAL_ONLY
    }

    for (remote in remoteTracks) {
        val key = canonicalLikeKey(remote)
        if (key.isEmpty() || key in origins) continue
        merged.add(remote)
        origins[key] = LikeOrigin.REMOTE_ONLY
    }

    return MergedLikedTracks(tracks = merged, origins = origins)
}

private fun indexTracksByCanonicalKey(tracks: List<Track>): Map<String, Track> =
    LinkedHashMap<String, Track>(tracks.size).apply {
        for (track in tracks) {
            val key = canonicalLikeKey(track)
            if (key.isNotEmpty() && key !in this) {
                this[key] = track
            }
        }
    }

private fun selectPreferredLikedTrack(
    local: Track,
    remote: Track,
): Track {
    val shouldUseRemoteArtwork =
        !isLocalLikeId(local.id) &&
            local.artworkUrl.isNullOrBlank() &&
            !remote.artworkUrl.isNullOrBlank()
    return if (shouldUseRemoteArtwork) remote else local
}

fun findUnsyncedRemoteCapableLikes(merged: MergedLikedTracks): List<Track> =
    merged.tracks.filter { track ->
        merged.origins[canonicalLikeKey(track)] == LikeOrigin.LOCAL_ONLY &&
            extractRemoteVideoId(track) != null
    }
