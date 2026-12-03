package com.github.adriianh.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.github.adriianh.data.local.MeloDatabase
import kotlin.test.Test
import kotlin.test.assertEquals

class MeloDatabaseMigrationTest {
    @Test
    fun migration9CreatesPlayEventTablesAndIndexes() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        MeloDatabase.Schema.migrate(driver, oldVersion = 1, newVersion = 11)

        val db = MeloDatabase(driver)
        db.playEventQueries.insertPlayEvent(
            id = "evt-1",
            track_id = "t-1",
            started_at_utc = 1_700_000_000_000L,
            tz_offset_minutes = -360L,
            ms_played = 45_000L,
            track_duration_ms = 180_000L,
            completed = 0L,
            skipped_at_ms = null,
            source = "PLAYLIST",
            source_id = "pl-1",
            offline = 0L,
            device_id = "dev-1",
            track_title = "Humo azul",
            artwork_url = null,
            artist_id = "costa norte",
            artist_name = "Costa Norte",
            album_id = "costa norte::marea",
            album_title = "Marea",
            genre = "Indie",
            counted = 1L,
            playlist_name = "Road trip",
        )
        db.playEventQueries.insertIgnoreDailySummary(
            localDay = "2026-10-15",
            year = 2026L,
            month = 10L,
        )
        db.playEventQueries.incrementDailySummary(
            msPlayed = 45_000L,
            offlineMs = 0L,
            localDay = "2026-10-15",
        )

        val events =
            db.playEventQueries
                .selectAllPlayEvents()
                .executeAsList()
        val summaries =
            db.playEventQueries
                .selectAllDailySummaries()
                .executeAsList()
        assertEquals(1, events.size)
        assertEquals(1, summaries.size)
        assertEquals(45_000L, summaries.single().total_ms)
    }

    @Test
    fun migration10AddsPlaylistNameColumnAndSourceIdIndexAndBackfillsLocalPlaylists() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        MeloDatabase.Schema.migrate(driver, oldVersion = 1, newVersion = 10)

        // Insert a local playlist and a pre-migration play_event referencing it.
        driver.execute(
            identifier = null,
            sql = "INSERT INTO playlists (id, name, created_at) VALUES (7, 'Road trip', 1700000000000)",
            parameters = 0,
        )
        driver.execute(
            identifier = null,
            sql =
                """
                INSERT INTO play_event (
                    id, track_id, started_at_utc, tz_offset_minutes, ms_played, track_duration_ms,
                    completed, skipped_at_ms, source, source_id, offline, device_id,
                    track_title, artwork_url, artist_id, artist_name, album_id, album_title, genre, counted
                ) VALUES (
                    'evt-pre', 't-1', 1700000000000, -360, 180000, 180000,
                    1, NULL, 'PLAYLIST', 'local:7', 0, 'dev-1',
                    'Humo azul', NULL, 'costa norte', 'Costa Norte', 'costa norte::marea', 'Marea', 'Indie', 1
                )
                """.trimIndent(),
            parameters = 0,
        )

        MeloDatabase.Schema.migrate(driver, oldVersion = 10, newVersion = 11)

        val db = MeloDatabase(driver)
        val migrated =
            db.playEventQueries
                .selectAllPlayEvents()
                .executeAsList()
                .single()
        assertEquals("Road trip", migrated.playlist_name)
    }
}
