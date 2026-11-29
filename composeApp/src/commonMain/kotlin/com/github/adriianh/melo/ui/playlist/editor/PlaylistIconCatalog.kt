package com.github.adriianh.melo.ui.playlist.editor

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsBike
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Nightlife
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector
import com.github.adriianh.melo.resources.Res
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.jetbrains.compose.resources.ExperimentalResourceApi

@Serializable
data class PlaylistEmojiCatalog(
    val categories: List<PlaylistEmojiCategory> = emptyList(),
)

@Serializable
data class PlaylistEmojiCategory(
    val id: String,
    val emojis: List<PlaylistEmojiItem> = emptyList(),
)

@Serializable
data class PlaylistEmojiItem(
    val char: String,
    val keywords: List<String> = emptyList(),
)

@Serializable
data class PlaylistIconCatalog(
    val icons: List<PlaylistIconMetadata> = emptyList(),
)

@Serializable
data class PlaylistIconMetadata(
    val id: String,
    val quick: Boolean = false,
    val keywords: List<String> = emptyList(),
)

internal object PlaylistIconRegistry {
    private val vectors: Map<String, ImageVector> =
        mapOf(
            "favorite" to Icons.Default.Favorite,
            "headphones" to Icons.Default.Headphones,
            "bolt" to Icons.Default.Bolt,
            "night" to Icons.Default.Bedtime,
            "trip" to Icons.Default.DirectionsCar,
            "fire" to Icons.Default.LocalFireDepartment,
            "music" to Icons.Default.MusicNote,
            "album" to Icons.Default.Album,
            "mic" to Icons.Default.Mic,
            "piano" to Icons.Default.Piano,
            "radio" to Icons.Default.Radio,
            "equalizer" to Icons.Default.Equalizer,
            "coffee" to Icons.Default.Coffee,
            "book" to Icons.AutoMirrored.Filled.MenuBook,
            "code" to Icons.Default.Code,
            "gaming" to Icons.Default.SportsEsports,
            "workout" to Icons.Default.FitnessCenter,
            "run" to Icons.AutoMirrored.Filled.DirectionsRun,
            "bike" to Icons.AutoMirrored.Filled.DirectionsBike,
            "party" to Icons.Default.Nightlife,
            "flight" to Icons.Default.Flight,
            "beach" to Icons.Default.BeachAccess,
            "mountain" to Icons.Default.Landscape,
            "rain" to Icons.Default.WaterDrop,
            "sun" to Icons.Default.WbSunny,
            "star" to Icons.Default.Star,
            "sparkle" to Icons.Default.AutoAwesome,
            "rocket" to Icons.Default.RocketLaunch,
            "diamond" to Icons.Default.Diamond,
            "spa" to Icons.Default.Spa,
        )

    fun resolve(id: String): ImageVector? = vectors[id]

    fun fallbackMetadata(): List<PlaylistIconMetadata> =
        vectors.keys.mapIndexed { idx, id ->
            PlaylistIconMetadata(id = id, quick = idx < 6)
        }
}

internal object PlaylistCatalogLoader {
    private val json = Json { ignoreUnknownKeys = true }

    private var cachedEmojis: PlaylistEmojiCatalog? = null
    private var cachedIcons: PlaylistIconCatalog? = null

    fun parseEmojiCatalog(rawJson: String): PlaylistEmojiCatalog =
        runCatching { json.decodeFromString<PlaylistEmojiCatalog>(rawJson) }
            .getOrDefault(PlaylistEmojiCatalog())

    fun parseIconCatalog(rawJson: String): PlaylistIconCatalog =
        runCatching { json.decodeFromString<PlaylistIconCatalog>(rawJson) }
            .getOrDefault(PlaylistIconCatalog())

    @OptIn(ExperimentalResourceApi::class)
    suspend fun loadEmojiCatalog(): PlaylistEmojiCatalog {
        cachedEmojis?.let { return it }
        val loaded =
            runCatching {
                val bytes = Res.readBytes("files/playlist_emojis.json")
                parseEmojiCatalog(bytes.decodeToString())
            }.getOrDefault(PlaylistEmojiCatalog())
        if (loaded.categories.isNotEmpty()) cachedEmojis = loaded
        return loaded
    }

    @OptIn(ExperimentalResourceApi::class)
    suspend fun loadIconCatalog(): PlaylistIconCatalog {
        cachedIcons?.let { return it }
        val loaded =
            runCatching {
                val bytes = Res.readBytes("files/playlist_icons.json")
                parseIconCatalog(bytes.decodeToString())
            }.getOrElse { PlaylistIconCatalog(PlaylistIconRegistry.fallbackMetadata()) }
        val resolved =
            if (loaded.icons.isEmpty()) PlaylistIconCatalog(PlaylistIconRegistry.fallbackMetadata()) else loaded
        cachedIcons = resolved
        return resolved
    }
}

/**
 * Extracts a single user-entered emoji (including ZWJ / variation selector / regional indicator sequences)
 * or up to 2 visible symbols when the user types/pastes custom input. Returns null if blank.
 */
internal fun extractCustomEmoji(raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    val sb = StringBuilder()
    var i = 0
    var done = false
    while (i < trimmed.length && !done) {
        val tokenLen = if (trimmed[i].isHighSurrogate() && i + 1 < trimmed.length) 2 else 1
        sb.append(trimmed, i, i + tokenLen)
        i += tokenLen
        while (i < trimmed.length && trimmed[i] in setOf('\uFE0F', '\uFE0E', '\u20E3')) {
            sb.append(trimmed[i])
            i++
        }
        if (i < trimmed.length && trimmed[i] == '\u200D') {
            sb.append(trimmed[i])
            i++
        } else {
            done = true
        }
    }
    return sb.toString().ifBlank { null }
}
