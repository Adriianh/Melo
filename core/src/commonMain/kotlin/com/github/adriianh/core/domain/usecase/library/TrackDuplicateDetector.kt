package com.github.adriianh.core.domain.usecase.library

import com.github.adriianh.core.domain.model.Track

/**
 * Pure, testable duplicate detection for tracks across local, piped, and remote sources.
 * Matches by canonical source/track ID first and falls back to normalized (title, artist).
 */
object TrackDuplicateDetector {
    fun canonicalTrackId(track: Track): String {
        val raw = track.sourceId?.takeIf { it.isNotBlank() } ?: track.id
        return cleanTrackId(raw)
    }

    fun cleanTrackId(rawId: String): String =
        rawId
            .trim()
            .removePrefix("piped:")
            .removePrefix("ytm:")
            .removePrefix("local:")

    fun normalizedSignature(track: Track): String {
        val normTitle = normalizeText(track.title)
        val normArtist = normalizeText(track.artist)
        return "$normTitle||$normArtist"
    }

    /**
     * Computes a stable duplicate-grouping key for each track in [tracks], merging
     * tracks that share either a canonical track ID or a non-blank normalized (title, artist).
     */
    fun duplicateKeys(tracks: List<Track>): List<String> {
        val idToGroup = HashMap<String, String>()
        val sigToGroup = HashMap<String, String>()
        val result = ArrayList<String>(tracks.size)

        for (track in tracks) {
            val cid = canonicalTrackId(track)
            val sig = normalizedSignature(track)
            val hasValidSig = normalizeText(track.title).isNotBlank() && normalizeText(track.artist).isNotBlank()
            val groupKey =
                idToGroup[cid]
                    ?: (if (hasValidSig) sigToGroup[sig] else null)
                    ?: cid

            if (cid.isNotBlank()) idToGroup[cid] = groupKey
            if (hasValidSig) sigToGroup[sig] = groupKey
            result.add(groupKey)
        }
        return result
    }

    fun matchesAny(
        candidate: Track,
        existingCanonicalIds: Set<String>,
        existingSignatures: Set<String>,
    ): Boolean {
        val cid = canonicalTrackId(candidate)
        if (cid.isNotBlank() && cid in existingCanonicalIds) return true
        val sig = normalizedSignature(candidate)
        val hasValidSig = normalizeText(candidate.title).isNotBlank() && normalizeText(candidate.artist).isNotBlank()
        return hasValidSig && sig in existingSignatures
    }

    private fun normalizeText(value: String): String =
        value
            .lowercase()
            .replace(NON_ALNUM_REGEX, " ")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()

    private val NON_ALNUM_REGEX = Regex("[^\\p{L}\\p{N}\\s]")
    private val MULTI_SPACE_REGEX = Regex("\\s+")
}
