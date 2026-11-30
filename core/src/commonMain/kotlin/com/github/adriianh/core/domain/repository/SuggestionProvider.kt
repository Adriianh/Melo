package com.github.adriianh.core.domain.repository

import com.github.adriianh.core.domain.model.Suggestion
import com.github.adriianh.core.domain.model.SuggestionSeed

interface SuggestionProvider {
    suspend fun suggest(
        playlistId: String,
        seed: SuggestionSeed,
        limit: Int = 10,
        refresh: Boolean = false,
        playlistTags: List<String> = emptyList(),
        seedTracks: List<com.github.adriianh.core.domain.model.Track> = emptyList(),
    ): List<Suggestion>

    suspend fun dismiss(
        playlistId: String,
        trackId: String,
    )

    fun invalidate(playlistId: String)
}
