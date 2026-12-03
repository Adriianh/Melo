package com.github.adriianh.core.domain.model

import kotlin.math.min

/**
 * Single source of truth for whether a playback session counts as a play.
 *
 * A play counts when the user actually listened for at least `min(30 s, 50% of track duration)`.
 * Never change this rule silently — historical aggregations depend on it.
 */
object PlayCountPolicy {
    const val MIN_PLAY_MS: Long = 30_000L
    const val MIN_DURATION_RATIO: Double = 0.5

    fun thresholdMs(trackDurationMs: Long): Long =
        if (trackDurationMs <= 0L) {
            MIN_PLAY_MS
        } else {
            min(MIN_PLAY_MS, (trackDurationMs * MIN_DURATION_RATIO).toLong())
        }

    fun countsAsPlay(
        msPlayed: Long,
        trackDurationMs: Long,
    ): Boolean = msPlayed > 0L && msPlayed >= thresholdMs(trackDurationMs)
}

enum class PlaySource {
    PLAYLIST,
    ALBUM,
    SEARCH,
    QUEUE,
    RADIO,
    SUGGESTION,
    OTHER,
    ;

    companion object {
        fun fromStored(value: String?): PlaySource =
            entries.firstOrNull {
                it.name.equals(value, ignoreCase = true)
            } ?: OTHER
    }
}

data class PlayEvent(
    val id: String,
    val trackId: String,
    val startedAtUtc: Long,
    val tzOffsetMinutes: Int,
    val msPlayed: Long,
    val trackDurationMs: Long,
    val completed: Boolean,
    val skippedAtMs: Long?,
    val source: PlaySource,
    val sourceId: String?,
    val offline: Boolean,
    val deviceId: String,
    val trackTitle: String,
    val artworkUrl: String?,
    val artistId: String,
    val artistName: String,
    val albumId: String,
    val albumTitle: String,
    val genre: String?,
    val counted: Boolean = PlayCountPolicy.countsAsPlay(msPlayed, trackDurationMs),
    val playlistName: String? = null,
)

data class OpenPlayEvent(
    val id: String,
    val trackId: String,
    val startedAtUtc: Long,
    val tzOffsetMinutes: Int,
    val msPlayed: Long,
    val trackDurationMs: Long,
    val source: PlaySource,
    val sourceId: String?,
    val offline: Boolean,
    val deviceId: String,
    val trackTitle: String,
    val artworkUrl: String?,
    val artistId: String,
    val artistName: String,
    val albumId: String,
    val albumTitle: String,
    val genre: String?,
    val lastFlushedUtc: Long,
    val playlistName: String? = null,
)
