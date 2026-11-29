package com.github.adriianh.melo.ui.palette

import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.melo.ui.components.track.EntityMenuContext
import com.github.adriianh.melo.ui.components.track.SongMenuContext
import com.github.adriianh.melo.ui.palette.providers.ACTION_ID_ADD_TO_QUEUE
import com.github.adriianh.melo.ui.palette.providers.ACTION_ID_OPEN
import com.github.adriianh.melo.ui.palette.providers.ACTION_ID_PLAY_NEXT
import com.github.adriianh.melo.ui.palette.providers.ACTION_ID_PLAY_NOW
import com.github.adriianh.melo.ui.palette.providers.buildAlbumPaletteActions
import com.github.adriianh.melo.ui.palette.providers.buildArtistPaletteActions
import com.github.adriianh.melo.ui.palette.providers.buildPlaylistPaletteActions
import com.github.adriianh.melo.ui.palette.providers.buildSongPaletteActions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SongResultActionsMapperTest {
    private val track =
        Track(
            id = "track_42",
            title = "Instant Crush",
            artist = "Daft Punk",
            album = "Random Access Memories",
            durationMs = 337_000L,
            genres = emptyList(),
            artworkUrl = null,
            sourceId = "track_42",
        )

    @Test
    fun mapsSongMenuEntriesWithPlayNowAndShortcutHints() {
        var playedNow = false
        var playedNext = false
        var addedToQueue = false
        var openedPlaylistSheet = false

        val actions =
            buildSongPaletteActions(
                track = track,
                context =
                    SongMenuContext(
                        isLiked = false,
                        isDownloaded = false,
                        onPlayNext = { playedNext = true },
                        onAddToQueue = { addedToQueue = true },
                        onToggleLike = {},
                        onAddToPlaylist = { openedPlaylistSheet = true },
                        onDownload = {},
                        onGoToArtist = {},
                        onGoToAlbum = {},
                        onShare = {},
                    ),
                onPlayNow = { playedNow = true },
                isMacOs = false,
            )

        assertEquals(ACTION_ID_PLAY_NOW, actions.first().id)
        assertEquals("↵", actions.first().shortcutHint)
        assertEquals("Shift+↵", actions.first { it.id == ACTION_ID_PLAY_NEXT }.shortcutHint)
        assertEquals("Ctrl+↵", actions.first { it.id == ACTION_ID_ADD_TO_QUEUE }.shortcutHint)

        val expectedIds =
            listOf(
                ACTION_ID_PLAY_NOW,
                ACTION_ID_PLAY_NEXT,
                ACTION_ID_ADD_TO_QUEUE,
                "toggle_like",
                "add_to_playlist",
                "download",
                "go_to_artist",
                "go_to_album",
                "share",
            )
        assertEquals(expectedIds, actions.map { it.id })

        actions.first { it.id == ACTION_ID_PLAY_NOW }.run()
        actions.first { it.id == ACTION_ID_PLAY_NEXT }.run()
        actions.first { it.id == ACTION_ID_ADD_TO_QUEUE }.run()
        actions.first { it.id == "add_to_playlist" }.run()

        assertTrue(playedNow)
        assertTrue(playedNext)
        assertTrue(addedToQueue)
        assertTrue(openedPlaylistSheet)
    }

    @Test
    fun usesMacShortcutHintAndReflectsDestructiveDownloadRemoval() {
        val actions =
            buildSongPaletteActions(
                track = track,
                context =
                    SongMenuContext(
                        isDownloaded = true,
                        onDeleteDownload = {},
                    ),
                onPlayNow = {},
                isMacOs = true,
            )

        assertEquals("⌘↵", actions.first { it.id == ACTION_ID_ADD_TO_QUEUE }.shortcutHint)
        val removeDownload = actions.first { it.id == "remove_download" }
        assertTrue(removeDownload.isDestructive)
        assertFalse(actions.any { it.id == "download" })
    }

    @Test
    fun mapsAlbumPlaylistAndArtistActionsFromEntityMenuModel() {
        val albumActions =
            buildAlbumPaletteActions(
                author = "Daft Punk",
                onOpen = {},
                context =
                    EntityMenuContext(
                        onPlay = {},
                        onShuffle = {},
                        onPlayNext = {},
                        onAddToQueue = {},
                        onGoToArtist = {},
                        onShare = {},
                    ),
                isMacOs = false,
            )
        assertEquals(
            listOf(ACTION_ID_OPEN, "play", "shuffle", ACTION_ID_PLAY_NEXT, ACTION_ID_ADD_TO_QUEUE, "go_to_artist", "share"),
            albumActions.map { it.id },
        )
        assertEquals("Shift+↵", albumActions.first { it.id == ACTION_ID_PLAY_NEXT }.shortcutHint)
        assertEquals("Ctrl+↵", albumActions.first { it.id == ACTION_ID_ADD_TO_QUEUE }.shortcutHint)

        val playlistActions =
            buildPlaylistPaletteActions(
                author = "Melo",
                onOpen = {},
                context = EntityMenuContext(onPlay = {}, onShuffle = {}, onShare = {}),
                isMacOs = true,
            )
        assertEquals(listOf(ACTION_ID_OPEN, "play", "shuffle", "share"), playlistActions.map { it.id })

        val artistActions =
            buildArtistPaletteActions(
                onOpen = {},
                context = EntityMenuContext(onPlay = {}, onStartRadio = {}, onShare = {}),
            )
        assertEquals(listOf(ACTION_ID_OPEN, "play", "start_radio", "share"), artistActions.map { it.id })
    }

    @Test
    fun palettePrefixParsesLeadingTriggerCharacter() {
        assertEquals(PalettePrefix.COMMANDS, PalettePrefix.fromChar('>'))
        assertEquals(PalettePrefix.ARTISTS, PalettePrefix.fromChar('@'))
        assertEquals(PalettePrefix.PLAYLISTS, PalettePrefix.fromChar('#'))
        assertEquals(null, PalettePrefix.fromChar('a'))
    }
}
