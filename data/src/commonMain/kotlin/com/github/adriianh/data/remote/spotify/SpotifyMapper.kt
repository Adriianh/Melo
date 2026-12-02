package com.github.adriianh.data.remote.spotify

import com.github.adriianh.core.domain.model.Track

fun SpotifyTrackDto.toDomain(): Track =
    Track(
        id = id,
        title = name,
        artist =
            artists
                .map { it.name.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .joinToString(", ")
                .ifEmpty { "Unknown" },
        album = album?.name ?: "Unknown",
        durationMs = durationMs.toLong(),
        genres = emptyList(),
        artworkUrl = album?.images?.firstOrNull()?.url,
        sourceId = null,
    )
