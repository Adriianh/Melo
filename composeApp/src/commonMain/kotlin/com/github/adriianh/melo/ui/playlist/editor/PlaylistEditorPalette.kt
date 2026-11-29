package com.github.adriianh.melo.ui.playlist.editor

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Nightlife
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.github.adriianh.core.domain.model.PlaylistAccent
import com.github.adriianh.core.domain.model.PlaylistTag
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.library_playlist_preset_bolt
import com.github.adriianh.melo.resources.library_playlist_preset_coffee
import com.github.adriianh.melo.resources.library_playlist_preset_favorite
import com.github.adriianh.melo.resources.library_playlist_preset_fire
import com.github.adriianh.melo.resources.library_playlist_preset_headphones
import com.github.adriianh.melo.resources.library_playlist_preset_music
import com.github.adriianh.melo.resources.library_playlist_preset_night
import com.github.adriianh.melo.resources.library_playlist_preset_radio
import com.github.adriianh.melo.resources.library_playlist_preset_star
import com.github.adriianh.melo.resources.library_playlist_preset_trip
import com.github.adriianh.melo.resources.playlist_editor_accent_amber
import com.github.adriianh.melo.resources.playlist_editor_accent_auto
import com.github.adriianh.melo.resources.playlist_editor_accent_blue
import com.github.adriianh.melo.resources.playlist_editor_accent_coral
import com.github.adriianh.melo.resources.playlist_editor_accent_custom
import com.github.adriianh.melo.resources.playlist_editor_accent_lavender
import com.github.adriianh.melo.resources.playlist_editor_accent_lime
import com.github.adriianh.melo.resources.playlist_editor_accent_mint
import com.github.adriianh.melo.resources.playlist_editor_accent_orange
import com.github.adriianh.melo.resources.playlist_editor_accent_pink
import com.github.adriianh.melo.resources.playlist_tag_genre_electronic
import com.github.adriianh.melo.resources.playlist_tag_genre_hiphop
import com.github.adriianh.melo.resources.playlist_tag_genre_indie
import com.github.adriianh.melo.resources.playlist_tag_genre_jazz
import com.github.adriianh.melo.resources.playlist_tag_genre_pop
import com.github.adriianh.melo.resources.playlist_tag_genre_rock
import com.github.adriianh.melo.resources.playlist_tag_mood_energy
import com.github.adriianh.melo.resources.playlist_tag_mood_focus
import com.github.adriianh.melo.resources.playlist_tag_mood_party
import com.github.adriianh.melo.resources.playlist_tag_mood_relax
import com.github.adriianh.melo.resources.playlist_tag_mood_romantic
import com.github.adriianh.melo.resources.playlist_tag_mood_sad
import com.github.adriianh.melo.resources.playlist_tag_mood_travel
import com.github.adriianh.melo.resources.playlist_tag_mood_workout
import org.jetbrains.compose.resources.StringResource

data class PlaylistAccentPreset(
    val id: String,
    val labelRes: StringResource,
    val color: Color,
)

data class PlaylistVectorIconOption(
    val id: String,
    val labelRes: StringResource,
    val icon: ImageVector,
)

val PLAYLIST_ACCENT_PRESETS: List<PlaylistAccentPreset> =
    listOf(
        PlaylistAccentPreset("amber", Res.string.playlist_editor_accent_amber, Color(0xFFF3D250)),
        PlaylistAccentPreset("orange", Res.string.playlist_editor_accent_orange, Color(0xFFF79F1F)),
        PlaylistAccentPreset("coral", Res.string.playlist_editor_accent_coral, Color(0xFFFF6B6B)),
        PlaylistAccentPreset("pink", Res.string.playlist_editor_accent_pink, Color(0xFFED4C9F)),
        PlaylistAccentPreset("lavender", Res.string.playlist_editor_accent_lavender, Color(0xFFA29BFE)),
        PlaylistAccentPreset("blue", Res.string.playlist_editor_accent_blue, Color(0xFF38BDF8)),
        PlaylistAccentPreset("mint", Res.string.playlist_editor_accent_mint, Color(0xFF34D399)),
        PlaylistAccentPreset("lime", Res.string.playlist_editor_accent_lime, Color(0xFFA3E635)),
    )

val PLAYLIST_QUICK_ICONS: List<PlaylistVectorIconOption> =
    listOf(
        PlaylistVectorIconOption("favorite", Res.string.library_playlist_preset_favorite, Icons.Default.Favorite),
        PlaylistVectorIconOption("headphones", Res.string.library_playlist_preset_headphones, Icons.Default.Headphones),
        PlaylistVectorIconOption("bolt", Res.string.library_playlist_preset_bolt, Icons.Default.Bolt),
        PlaylistVectorIconOption("night", Res.string.library_playlist_preset_night, Icons.Default.Bedtime),
        PlaylistVectorIconOption("trip", Res.string.library_playlist_preset_trip, Icons.Default.DirectionsCar),
        PlaylistVectorIconOption("fire", Res.string.library_playlist_preset_fire, Icons.Default.LocalFireDepartment),
    )

val PLAYLIST_ALL_ICONS: List<PlaylistVectorIconOption> =
    PLAYLIST_QUICK_ICONS +
        listOf(
            PlaylistVectorIconOption("music", Res.string.library_playlist_preset_music, Icons.Default.MusicNote),
            PlaylistVectorIconOption("coffee", Res.string.library_playlist_preset_coffee, Icons.Default.Coffee),
            PlaylistVectorIconOption("radio", Res.string.library_playlist_preset_radio, Icons.Default.Radio),
            PlaylistVectorIconOption("star", Res.string.library_playlist_preset_star, Icons.Default.Star),
            PlaylistVectorIconOption("workout", Res.string.playlist_tag_mood_workout, Icons.Default.FitnessCenter),
            PlaylistVectorIconOption("party", Res.string.playlist_tag_mood_party, Icons.Default.Nightlife),
            PlaylistVectorIconOption("piano", Res.string.playlist_tag_genre_jazz, Icons.Default.Piano),
            PlaylistVectorIconOption("album", Res.string.playlist_tag_genre_rock, Icons.Default.Album),
            PlaylistVectorIconOption("sun", Res.string.playlist_tag_mood_energy, Icons.Default.WbSunny),
            PlaylistVectorIconOption("sparkle", Res.string.playlist_tag_mood_focus, Icons.Default.AutoAwesome),
        )

val PLAYLIST_EMOJI_OPTIONS: List<String> =
    listOf(
        "🎵",
        "🎧",
        "🔥",
        "⚡",
        "🌙",
        "🚗",
        "💜",
        "🌊",
        "☕",
        "🎉",
        "💪",
        "✨",
        "🎸",
        "🎹",
        "🎷",
        "🌅",
        "🌧️",
        "❤️",
        "🚀",
        "🌴",
        "🎤",
        "🪩",
        "🌌",
    )

private val TAG_LABEL_MAP: Map<PlaylistTag, StringResource> =
    mapOf(
        PlaylistTag.ENERGY to Res.string.playlist_tag_mood_energy,
        PlaylistTag.RELAX to Res.string.playlist_tag_mood_relax,
        PlaylistTag.FOCUS to Res.string.playlist_tag_mood_focus,
        PlaylistTag.PARTY to Res.string.playlist_tag_mood_party,
        PlaylistTag.TRAVEL to Res.string.playlist_tag_mood_travel,
        PlaylistTag.SAD to Res.string.playlist_tag_mood_sad,
        PlaylistTag.ROMANTIC to Res.string.playlist_tag_mood_romantic,
        PlaylistTag.WORKOUT to Res.string.playlist_tag_mood_workout,
        PlaylistTag.POP to Res.string.playlist_tag_genre_pop,
        PlaylistTag.ROCK to Res.string.playlist_tag_genre_rock,
        PlaylistTag.HIP_HOP to Res.string.playlist_tag_genre_hiphop,
        PlaylistTag.ELECTRONIC to Res.string.playlist_tag_genre_electronic,
        PlaylistTag.JAZZ to Res.string.playlist_tag_genre_jazz,
        PlaylistTag.INDIE to Res.string.playlist_tag_genre_indie,
    )

fun resolvePlaylistAccentColor(
    accent: PlaylistAccent,
    defaultAccent: Color,
): Color =
    when (accent) {
        PlaylistAccent.Auto -> defaultAccent
        is PlaylistAccent.Preset ->
            PLAYLIST_ACCENT_PRESETS.firstOrNull { it.id == accent.id }?.color ?: defaultAccent
        is PlaylistAccent.Custom -> Color(accent.argb.toULong() and 0xFFFFFFFFUL or 0xFF000000UL)
    }

fun resolvePlaylistAccentLabelRes(accent: PlaylistAccent): StringResource =
    when (accent) {
        PlaylistAccent.Auto -> Res.string.playlist_editor_accent_auto
        is PlaylistAccent.Preset ->
            PLAYLIST_ACCENT_PRESETS.firstOrNull { it.id == accent.id }?.labelRes
                ?: Res.string.playlist_editor_accent_auto
        is PlaylistAccent.Custom -> Res.string.playlist_editor_accent_custom
    }

fun resolvePlaylistVectorIcon(id: String): ImageVector? = PLAYLIST_ALL_ICONS.firstOrNull { it.id == id }?.icon

fun PlaylistTag.labelRes(): StringResource = TAG_LABEL_MAP.getValue(this)
