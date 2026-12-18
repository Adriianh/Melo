package com.github.adriianh.core.domain.model

import kotlinx.serialization.Serializable

const val MAX_PLAYLIST_NAME_LENGTH = 80
const val MAX_PLAYLIST_DESCRIPTION_LENGTH = 300
const val MAX_PLAYLIST_TAGS = 5
const val MAX_PINNED_PLAYLISTS = 5
const val MAX_COVER_FILE_BYTES = 15L * 1024L * 1024L
const val COVER_OUTPUT_SIZE_PX = 1024

@Serializable
enum class PlaylistCoverMode {
    AUTO,
    CUSTOM,
}

@Serializable
sealed interface PlaylistAccent {
    @Serializable
    data object Auto : PlaylistAccent

    @Serializable
    data class Preset(
        val id: String,
    ) : PlaylistAccent

    @Serializable
    data class Custom(
        val argb: Long,
    ) : PlaylistAccent
}

@Serializable
sealed interface PlaylistIcon {
    @Serializable
    data class Vector(
        val id: String,
    ) : PlaylistIcon

    @Serializable
    data class Emoji(
        val value: String,
    ) : PlaylistIcon
}

enum class PlaylistTagGroup {
    MOOD,
    GENRE,
}

enum class PlaylistTag(
    val id: String,
    val group: PlaylistTagGroup,
) {
    ENERGY("mood_energy", PlaylistTagGroup.MOOD),
    RELAX("mood_relax", PlaylistTagGroup.MOOD),
    FOCUS("mood_focus", PlaylistTagGroup.MOOD),
    PARTY("mood_party", PlaylistTagGroup.MOOD),
    TRAVEL("mood_travel", PlaylistTagGroup.MOOD),
    SAD("mood_sad", PlaylistTagGroup.MOOD),
    ROMANTIC("mood_romantic", PlaylistTagGroup.MOOD),
    WORKOUT("mood_workout", PlaylistTagGroup.MOOD),
    POP("genre_pop", PlaylistTagGroup.GENRE),
    ROCK("genre_rock", PlaylistTagGroup.GENRE),
    HIP_HOP("genre_hiphop", PlaylistTagGroup.GENRE),
    ELECTRONIC("genre_electronic", PlaylistTagGroup.GENRE),
    JAZZ("genre_jazz", PlaylistTagGroup.GENRE),
    INDIE("genre_indie", PlaylistTagGroup.GENRE),
    ;

    companion object {
        fun fromId(id: String): PlaylistTag? = entries.firstOrNull { it.id == id }
    }
}

enum class PlaylistDestination {
    LOCAL,
    YOUTUBE_MUSIC,
}

@Serializable
data class PlaylistIdentity(
    val description: String = "",
    val tags: List<String> = emptyList(),
    val coverMode: PlaylistCoverMode = PlaylistCoverMode.AUTO,
    val coverUri: String? = null,
    val accent: PlaylistAccent = PlaylistAccent.Auto,
    val icon: PlaylistIcon? = null,
    val pinned: Boolean = false,
    val pinOrder: Int = 0,
)

data class Playlist(
    val id: Long,
    val name: String,
    val trackCount: Int,
    val createdAt: Long,
    val artworks: List<String> = emptyList(),
    val description: String = "",
    val tags: List<String> = emptyList(),
    val coverMode: PlaylistCoverMode = PlaylistCoverMode.AUTO,
    val coverUri: String? = null,
    val accent: PlaylistAccent = PlaylistAccent.Auto,
    val icon: PlaylistIcon? = null,
    val pinned: Boolean = false,
    val pinOrder: Int = 0,
    val remoteId: String? = null,
) {
    val identity: PlaylistIdentity
        get() =
            PlaylistIdentity(
                description = description,
                tags = tags,
                coverMode = coverMode,
                coverUri = coverUri,
                accent = accent,
                icon = icon,
                pinned = pinned,
                pinOrder = pinOrder,
            )
}
