package com.github.adriianh.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.github.adriianh.core.domain.model.PlaylistAccent
import com.github.adriianh.core.domain.model.PlaylistCoverMode
import com.github.adriianh.core.domain.model.PlaylistIcon
import com.github.adriianh.core.domain.model.PlaylistIdentity
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.data.local.MeloDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlaylistRepositoryTest {
    private val db = createInMemoryDatabase()
    private val repo = PlaylistRepositoryImpl(db)

    private fun fakeTrack(
        id: String = "t1",
        artworkUrl: String? = null,
    ) = Track(
        id = id,
        title = "Song $id",
        artist = "Artist",
        album = "Album",
        durationMs = 180_000,
        genres = emptyList(),
        artworkUrl = artworkUrl,
        sourceId = null,
    )

    @Test
    fun `createPlaylist returns valid id`() =
        runTest {
            val id = repo.createPlaylist("My Playlist")

            assertTrue(id > 0, "Returned id should be positive")
        }

    @Test
    fun `getPlaylists returns created playlists`() =
        runTest {
            repo.createPlaylist("Playlist A")
            repo.createPlaylist("Playlist B")

            val playlists = repo.getPlaylists().first()
            assertEquals(2, playlists.size)
        }

    @Test
    fun `getPlaylists ordered by created_at descending`() =
        runTest {
            repo.createPlaylist("First")
            Thread.sleep(1100) // currentTimeSeconds has 1s resolution
            repo.createPlaylist("Second")

            val playlists = repo.getPlaylists().first()
            assertEquals("Second", playlists[0].name, "Most recent should be first")
            assertEquals("First", playlists[1].name)
        }

    @Test
    fun `renamePlaylist updates name`() =
        runTest {
            val id = repo.createPlaylist("Old Name")

            repo.renamePlaylist(id, "New Name")

            val playlists = repo.getPlaylists().first()
            assertEquals("New Name", playlists[0].name)
        }

    @Test
    fun `deletePlaylist removes playlist`() =
        runTest {
            val id = repo.createPlaylist("To Delete")

            repo.deletePlaylist(id)

            val playlists = repo.getPlaylists().first()
            assertTrue(playlists.isEmpty())
        }

    @Test
    fun `updatePlaylistRemoteId persists and exposes remoteId`() =
        runTest {
            val id = repo.createPlaylist("Synced Playlist")

            repo.updatePlaylistRemoteId(id, "PL_REMOTE_123")

            assertEquals("PL_REMOTE_123", repo.getPlaylistRemoteId(id))
            val playlists = repo.getPlaylists().first()
            assertEquals("PL_REMOTE_123", playlists.first { it.id == id }.remoteId)
        }

    @Test
    fun `addTrackToPlaylist adds track`() =
        runTest {
            val playlistId = repo.createPlaylist("My Playlist")

            repo.addTrackToPlaylist(playlistId, fakeTrack("t1"))

            val tracks = repo.getPlaylistTracks(playlistId).first()
            assertEquals(1, tracks.size)
            assertEquals("t1", tracks[0].id)
        }

    @Test
    fun `removeTrackFromPlaylist removes track`() =
        runTest {
            val playlistId = repo.createPlaylist("My Playlist")
            repo.addTrackToPlaylist(playlistId, fakeTrack("t1"))
            repo.addTrackToPlaylist(playlistId, fakeTrack("t2"))

            repo.removeTrackFromPlaylist(playlistId, "t1")

            val tracks = repo.getPlaylistTracks(playlistId).first()
            assertEquals(1, tracks.size)
            assertEquals("t2", tracks[0].id)
        }

    @Test
    fun `trackCount reflects actual tracks in playlist`() =
        runTest {
            val playlistId = repo.createPlaylist("My Playlist")
            repo.addTrackToPlaylist(playlistId, fakeTrack("t1"))
            repo.addTrackToPlaylist(playlistId, fakeTrack("t2"))
            repo.addTrackToPlaylist(playlistId, fakeTrack("t3"))

            val playlists = repo.getPlaylists().first()
            assertEquals(3, playlists[0].trackCount)
        }

    @Test
    fun `deletePlaylist also removes associated tracks`() =
        runTest {
            val playlistId = repo.createPlaylist("My Playlist")
            repo.addTrackToPlaylist(playlistId, fakeTrack("t1"))
            repo.addTrackToPlaylist(playlistId, fakeTrack("t2"))

            repo.deletePlaylist(playlistId)

            val tracks = repo.getPlaylistTracks(playlistId).first()
            assertTrue(tracks.isEmpty())
        }

    @Test
    fun `playlist tracks are ordered by position`() =
        runTest {
            val playlistId = repo.createPlaylist("My Playlist")
            repo.addTrackToPlaylist(playlistId, fakeTrack("t3"))
            repo.addTrackToPlaylist(playlistId, fakeTrack("t1"))
            repo.addTrackToPlaylist(playlistId, fakeTrack("t2"))

            val tracks = repo.getPlaylistTracks(playlistId).first()
            assertEquals("t3", tracks[0].id, "First added should be first (position 0)")
            assertEquals("t1", tracks[1].id)
            assertEquals("t2", tracks[2].id)
        }

    @Test
    fun `getPlaylistIdsForTrack returns correct set of playlist ids`() =
        runTest {
            val p1 = repo.createPlaylist("Playlist 1")
            val p2 = repo.createPlaylist("Playlist 2")
            val p3 = repo.createPlaylist("Playlist 3")

            repo.addTrackToPlaylist(p1, fakeTrack("t1"))
            repo.addTrackToPlaylist(p3, fakeTrack("t1"))

            val playlistIds = repo.getPlaylistIdsForTrack("t1").first()
            assertEquals(setOf(p1, p3), playlistIds)
        }

    @Test
    fun `reorderPlaylistTracks updates track positions in playlist`() =
        runTest {
            val playlistId = repo.createPlaylist("Reorder Test")
            repo.addTrackToPlaylist(playlistId, fakeTrack("t1"))
            repo.addTrackToPlaylist(playlistId, fakeTrack("t2"))
            repo.addTrackToPlaylist(playlistId, fakeTrack("t3"))

            repo.reorderPlaylistTracks(playlistId, listOf("t3", "t1", "t2"))

            val reorderedTracks = repo.getPlaylistTracks(playlistId).first()
            assertEquals("t3", reorderedTracks[0].id)
            assertEquals("t1", reorderedTracks[1].id)
            assertEquals("t2", reorderedTracks[2].id)
        }

    @Test
    fun `getPlaylists parses up to 4 distinct artworks`() =
        runTest {
            val playlistId = repo.createPlaylist("Artworks Test")
            repo.addTrackToPlaylist(playlistId, fakeTrack("t1", "art1"))
            repo.addTrackToPlaylist(playlistId, fakeTrack("t2", "art2"))
            repo.addTrackToPlaylist(playlistId, fakeTrack("t3", "art3"))
            repo.addTrackToPlaylist(playlistId, fakeTrack("t4", "art4"))
            repo.addTrackToPlaylist(playlistId, fakeTrack("t5", "art5"))

            val playlists = repo.getPlaylists().first()
            val pl = playlists.first { it.id == playlistId }
            assertEquals(4, pl.artworks.size)
            assertEquals(listOf("art1", "art2", "art3", "art4"), pl.artworks)
        }

    @Test
    fun `getPlaylists orders artworks by playlist position`() =
        runTest {
            val playlistId = repo.createPlaylist("Reordered Artworks")
            repo.addTrackToPlaylist(playlistId, fakeTrack("t1", "art1"))
            repo.addTrackToPlaylist(playlistId, fakeTrack("t2", "art2"))
            repo.addTrackToPlaylist(playlistId, fakeTrack("t3", "art3"))
            repo.addTrackToPlaylist(playlistId, fakeTrack("t4", "art4"))

            repo.reorderPlaylistTracks(playlistId, listOf("t4", "t1", "t2", "t3"))

            val playlists = repo.getPlaylists().first()
            val pl = playlists.first { it.id == playlistId }
            assertEquals(listOf("art4", "art1", "art2", "art3"), pl.artworks)
        }

    @Test
    fun `addTracksToPlaylist inserts batch and skips duplicates when enabled`() =
        runTest {
            val playlistId = repo.createPlaylist("Batch Test")
            repo.addTrackToPlaylist(playlistId, fakeTrack("t1"))

            val count =
                repo.addTracksToPlaylist(
                    playlistId = playlistId,
                    tracks = listOf(fakeTrack("t1"), fakeTrack("t2"), fakeTrack("t3")),
                    skipDuplicates = true,
                )

            assertEquals(2, count, "Only 2 new tracks should be added")
            val tracks = repo.getPlaylistTracks(playlistId).first()
            assertEquals(3, tracks.size)
            assertEquals(listOf("t1", "t2", "t3"), tracks.map { it.id })
        }

    @Test
    fun `createPlaylist and updatePlaylistIdentity persist full identity fields`() =
        runTest {
            val initialIdentity =
                PlaylistIdentity(
                    description = "Road trip vibes",
                    tags = listOf("mood_relax", "mood_travel", "genre_indie"),
                    coverMode = PlaylistCoverMode.CUSTOM,
                    coverUri = "file:///tmp/cover.jpg",
                    accent = PlaylistAccent.Preset("blue"),
                    icon = PlaylistIcon.Vector("headphones"),
                    pinned = true,
                    pinOrder = 2,
                )
            val id = repo.createPlaylist("Road trip", initialIdentity)

            val created = repo.getPlaylists().first().first { it.id == id }
            assertEquals("Road trip", created.name)
            assertEquals("Road trip vibes", created.description)
            assertEquals(listOf("mood_relax", "mood_travel", "genre_indie"), created.tags)
            assertEquals(PlaylistCoverMode.CUSTOM, created.coverMode)
            assertEquals("file:///tmp/cover.jpg", created.coverUri)
            assertEquals(PlaylistAccent.Preset("blue"), created.accent)
            assertEquals(PlaylistIcon.Vector("headphones"), created.icon)
            assertTrue(created.pinned)
            assertEquals(2, created.pinOrder)

            val updatedIdentity =
                PlaylistIdentity(
                    description = "Updated description",
                    tags = listOf("mood_energy"),
                    coverMode = PlaylistCoverMode.AUTO,
                    coverUri = null,
                    accent = PlaylistAccent.Custom(0xFF123456L),
                    icon = PlaylistIcon.Emoji("🎧"),
                    pinned = false,
                    pinOrder = 0,
                )
            repo.updatePlaylistIdentity(id, "Road trip 2", updatedIdentity)

            val updated = repo.getPlaylists().first().first { it.id == id }
            assertEquals("Road trip 2", updated.name)
            assertEquals("Updated description", updated.description)
            assertEquals(listOf("mood_energy"), updated.tags)
            assertEquals(PlaylistCoverMode.AUTO, updated.coverMode)
            assertNull(updated.coverUri)
            assertEquals(PlaylistAccent.Custom(0xFF123456L), updated.accent)
            assertEquals(PlaylistIcon.Emoji("🎧"), updated.icon)
            assertFalse(updated.pinned)
            assertEquals(0, updated.pinOrder)
        }

    @Test
    fun `remote playlist identities are persisted and deleted by playlist id`() =
        runTest {
            val identity =
                PlaylistIdentity(
                    description = "Remote override",
                    tags = listOf("genre_rock"),
                    accent = PlaylistAccent.Preset("amber"),
                    icon = PlaylistIcon.Vector("bolt"),
                    pinned = true,
                    pinOrder = 1,
                )
            repo.upsertRemotePlaylistIdentity("VLPL123", identity)

            val stored = repo.getRemotePlaylistIdentities().first()
            assertEquals(identity, stored["VLPL123"])

            repo.deleteRemotePlaylistIdentity("VLPL123")
            assertNull(repo.getRemotePlaylistIdentities().first()["VLPL123"])
        }

    @Test
    fun `migration 7 to 8 adds identity defaults to existing playlists`() =
        runTest {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            driver.execute(
                null,
                """
                CREATE TABLE playlists (
                    id         INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                    name       TEXT    NOT NULL,
                    created_at INTEGER NOT NULL
                )
                """.trimIndent(),
                0,
            )
            driver.execute(
                null,
                """
                CREATE TABLE playlist_tracks (
                    id          INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
                    playlist_id INTEGER NOT NULL,
                    track_id    TEXT    NOT NULL,
                    title       TEXT    NOT NULL,
                    artist      TEXT    NOT NULL,
                    album       TEXT    NOT NULL,
                    duration_ms INTEGER NOT NULL,
                    artwork_url TEXT,
                    source_id   TEXT,
                    position    INTEGER NOT NULL,
                    added_at    INTEGER NOT NULL
                )
                """.trimIndent(),
                0,
            )
            driver.execute(null, "INSERT INTO playlists (name, created_at) VALUES ('Legacy', 1000)", 0)

            MeloDatabase.Schema.migrate(driver, 7, 8)
            MeloDatabase.Schema.migrate(driver, 11, 12)

            val migratedRepo = PlaylistRepositoryImpl(MeloDatabase(driver))
            val playlists = migratedRepo.getPlaylists().first()
            assertEquals(1, playlists.size)
            val legacy = playlists[0]
            assertEquals("Legacy", legacy.name)
            assertEquals("", legacy.description)
            assertTrue(legacy.tags.isEmpty())
            assertEquals(PlaylistCoverMode.AUTO, legacy.coverMode)
            assertNull(legacy.coverUri)
            assertEquals(PlaylistAccent.Auto, legacy.accent)
            assertNull(legacy.icon)
            assertFalse(legacy.pinned)
            assertEquals(0, legacy.pinOrder)
            assertNull(legacy.remoteId)
            driver.close()
        }
}
