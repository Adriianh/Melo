package com.github.adriianh.melo.ui.palette

import androidx.compose.ui.graphics.vector.ImageVector
import com.github.adriianh.melo.ui.i18n.UiText
import kotlinx.coroutines.flow.Flow

interface PaletteProvider {
    val id: String
    val isRemote: Boolean
        get() = false

    fun query(
        text: String,
        scope: PaletteScope,
    ): Flow<List<PaletteResult>>
}

enum class PaletteScope {
    ALL,
    COMMANDS_AND_SETTINGS,
    ARTISTS,
    PLAYLISTS,
    MUSIC,
    SETTINGS,
    COMMANDS,
    ;

    fun allows(kind: ResultKind): Boolean =
        when (this) {
            ALL -> true
            COMMANDS_AND_SETTINGS -> kind == ResultKind.Command || kind == ResultKind.Setting
            ARTISTS -> kind == ResultKind.Artist
            PLAYLISTS -> kind == ResultKind.Playlist
            MUSIC ->
                kind == ResultKind.Song ||
                    kind == ResultKind.Album ||
                    kind == ResultKind.Artist ||
                    kind == ResultKind.Playlist
            SETTINGS -> kind == ResultKind.Setting
            COMMANDS -> kind == ResultKind.Command
        }

    fun allowsRemote(): Boolean =
        when (this) {
            ALL, ARTISTS, PLAYLISTS, MUSIC -> true
            COMMANDS_AND_SETTINGS, SETTINGS, COMMANDS -> false
        }
}

enum class PalettePrefix(
    val trigger: Char,
    val scope: PaletteScope,
) {
    COMMANDS('>', PaletteScope.COMMANDS_AND_SETTINGS),
    ARTISTS('@', PaletteScope.ARTISTS),
    PLAYLISTS('#', PaletteScope.PLAYLISTS),
    ;

    companion object {
        fun fromChar(ch: Char): PalettePrefix? = entries.firstOrNull { it.trigger == ch }
    }
}

enum class ResultKind {
    Song,
    Album,
    Artist,
    Playlist,
    Navigation,
    Setting,
    Command,
}

sealed interface PaletteIcon {
    data class Cover(
        val url: String?,
        val fallback: ImageVector? = null,
    ) : PaletteIcon

    data class Vector(
        val icon: ImageVector,
    ) : PaletteIcon
}

data class ResultAction(
    val id: String,
    val label: UiText,
    val icon: ImageVector,
    val shortcutHint: String? = null,
    val isDestructive: Boolean = false,
    val enabled: Boolean = true,
    val run: () -> Unit,
)

data class PaletteResult(
    val id: String,
    val kind: ResultKind,
    val title: String,
    val subtitle: String? = null,
    val icon: PaletteIcon,
    val defaultAction: () -> Unit,
    val actions: List<ResultAction> = emptyList(),
    val score: Float = 0f,
    val isOnline: Boolean = false,
    val actionId: String? = null,
)

data class Command(
    val id: String,
    val title: String,
    val keywords: List<String> = emptyList(),
    val icon: ImageVector,
    val shortcut: String? = null,
    val actionId: String? = null,
    val visible: () -> Boolean = { true },
    val run: () -> Unit,
)
