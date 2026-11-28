package com.github.adriianh.melo.ui.palette.providers

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.palette_action_open_album
import com.github.adriianh.melo.resources.palette_action_open_artist
import com.github.adriianh.melo.resources.palette_action_open_playlist
import com.github.adriianh.melo.resources.palette_action_play_now
import com.github.adriianh.melo.ui.components.track.EntityMenuContext
import com.github.adriianh.melo.ui.components.track.SongMenuContext
import com.github.adriianh.melo.ui.components.track.SongMenuEntry
import com.github.adriianh.melo.ui.components.track.SongMenuEntryStyle
import com.github.adriianh.melo.ui.components.track.buildAlbumOrPlaylistMenuEntries
import com.github.adriianh.melo.ui.components.track.buildArtistMenuEntries
import com.github.adriianh.melo.ui.components.track.buildSongMenuEntries
import com.github.adriianh.melo.ui.i18n.UiText
import com.github.adriianh.melo.ui.palette.ResultAction
import com.github.adriianh.melo.util.isMacOsPlatform

internal const val ACTION_ID_PLAY_NOW = "play_now"
internal const val ACTION_ID_OPEN = "open_entity"
internal const val ACTION_ID_PLAY_NEXT = "play_next"
internal const val ACTION_ID_ADD_TO_QUEUE = "add_to_queue"

internal fun buildSongPaletteActions(
    track: Track,
    context: SongMenuContext,
    onPlayNow: () -> Unit,
    isMacOs: Boolean = isMacOsPlatform(),
): List<ResultAction> {
    val menuEntries = buildSongMenuEntries(track = track, context = context)
    return buildList {
        add(
            ResultAction(
                id = ACTION_ID_PLAY_NOW,
                label = UiText.Resource(Res.string.palette_action_play_now),
                icon = Icons.Default.PlayArrow,
                shortcutHint = "↵",
                run = onPlayNow,
            ),
        )
        addMappedMenuEntries(menuEntries, isMacOs)
    }
}

internal fun buildAlbumPaletteActions(
    author: String,
    context: EntityMenuContext,
    onOpen: () -> Unit,
    isMacOs: Boolean = isMacOsPlatform(),
): List<ResultAction> {
    val menuEntries = buildAlbumOrPlaylistMenuEntries(isAlbum = true, author = author, context = context)
    return buildList {
        add(
            ResultAction(
                id = ACTION_ID_OPEN,
                label = UiText.Resource(Res.string.palette_action_open_album),
                icon = Icons.Default.Album,
                shortcutHint = "↵",
                run = onOpen,
            ),
        )
        addMappedMenuEntries(menuEntries, isMacOs)
    }
}

internal fun buildPlaylistPaletteActions(
    author: String,
    context: EntityMenuContext,
    onOpen: () -> Unit,
    isMacOs: Boolean = isMacOsPlatform(),
): List<ResultAction> {
    val menuEntries = buildAlbumOrPlaylistMenuEntries(isAlbum = false, author = author, context = context)
    return buildList {
        add(
            ResultAction(
                id = ACTION_ID_OPEN,
                label = UiText.Resource(Res.string.palette_action_open_playlist),
                icon = Icons.AutoMirrored.Filled.QueueMusic,
                shortcutHint = "↵",
                run = onOpen,
            ),
        )
        addMappedMenuEntries(menuEntries, isMacOs)
    }
}

internal fun buildArtistPaletteActions(
    context: EntityMenuContext,
    onOpen: () -> Unit,
    isMacOs: Boolean = isMacOsPlatform(),
): List<ResultAction> {
    val menuEntries = buildArtistMenuEntries(context = context)
    return buildList {
        add(
            ResultAction(
                id = ACTION_ID_OPEN,
                label = UiText.Resource(Res.string.palette_action_open_artist),
                icon = Icons.Default.Person,
                shortcutHint = "↵",
                run = onOpen,
            ),
        )
        addMappedMenuEntries(menuEntries, isMacOs)
    }
}

private fun MutableList<ResultAction>.addMappedMenuEntries(
    menuEntries: List<SongMenuEntry>,
    isMacOs: Boolean,
) {
    menuEntries.forEach { entry ->
        when (entry) {
            is SongMenuEntry.Action -> {
                add(
                    ResultAction(
                        id = entry.id,
                        label = entry.label,
                        icon = entry.icon,
                        shortcutHint = shortcutHintForAction(entry.id, isMacOs),
                        isDestructive = entry.style == SongMenuEntryStyle.Destructive,
                        enabled = entry.enabled,
                        run = entry.onClick,
                    ),
                )
            }

            is SongMenuEntry.Submenu -> {
                add(
                    ResultAction(
                        id = entry.id,
                        label = entry.label,
                        icon = entry.icon,
                        run = entry.content.onOpenSheetFallback,
                    ),
                )
            }

            SongMenuEntry.Divider -> Unit
        }
    }
}

private fun shortcutHintForAction(
    actionId: String,
    isMacOs: Boolean,
): String? =
    when (actionId) {
        ACTION_ID_PLAY_NEXT -> "Shift+↵"
        ACTION_ID_ADD_TO_QUEUE -> if (isMacOs) "⌘↵" else "Ctrl+↵"
        else -> null
    }
