package com.github.adriianh.core.domain.model

enum class SuggestionSeed {
    LOCAL,
    TAGS,
    LIKES,
    MOST_PLAYED,
    ONLINE,
}

sealed interface SuggestionReason {
    data class SimilarTo(
        val referenceTitle: String,
    ) : SuggestionReason

    data class TagMatch(
        val tagId: String,
    ) : SuggestionReason

    data class SameGenre(
        val genre: String,
    ) : SuggestionReason

    data class MoreFromArtist(
        val artist: String,
    ) : SuggestionReason

    data object FromLikes : SuggestionReason

    data class OftenPlayedArtist(
        val artist: String,
    ) : SuggestionReason

    data object OftenPlayed : SuggestionReason
}

data class Suggestion(
    val track: Track,
    val reason: SuggestionReason,
    val isOnline: Boolean = false,
)
