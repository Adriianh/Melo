package com.github.adriianh.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.github.adriianh.data.local.MeloDatabase
import kotlin.test.Test
import kotlin.test.assertEquals

class MeloDatabaseMigrationTest {
    @Test
    fun migration9CreatesPlayEventTablesAndIndexes() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        MeloDatabase.Schema.migrate(driver, oldVersion = 9, newVersion = 10)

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
}
