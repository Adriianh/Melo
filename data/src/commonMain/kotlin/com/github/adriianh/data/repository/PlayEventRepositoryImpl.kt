package com.github.adriianh.data.repository

import com.github.adriianh.core.domain.model.OpenPlayEvent
import com.github.adriianh.core.domain.model.PlayEvent
import com.github.adriianh.core.domain.model.PlaySource
import com.github.adriianh.core.domain.repository.PlayEventRepository
import com.github.adriianh.core.util.MeloDispatchers
import com.github.adriianh.data.local.MeloDatabase
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

class PlayEventRepositoryImpl(
    private val database: MeloDatabase,
) : PlayEventRepository {
    private val queries = database.playEventQueries

    override suspend fun upsertOpenEvent(event: OpenPlayEvent) {
        withContext(MeloDispatchers.IO) {
            queries.upsertOpenPlayEvent(
                id = event.id,
                track_id = event.trackId,
                started_at_utc = event.startedAtUtc,
                tz_offset_minutes = event.tzOffsetMinutes.toLong(),
                ms_played = event.msPlayed,
                track_duration_ms = event.trackDurationMs,
                source = event.source.name,
                source_id = event.sourceId,
                offline = if (event.offline) 1L else 0L,
                device_id = event.deviceId,
                track_title = event.trackTitle,
                artwork_url = event.artworkUrl,
                artist_id = event.artistId,
                artist_name = event.artistName,
                album_id = event.albumId,
                album_title = event.albumTitle,
                genre = event.genre,
                last_flushed_utc = event.lastFlushedUtc,
                playlist_name = event.playlistName,
            )
        }
    }

    override suspend fun getOpenEvent(): OpenPlayEvent? =
        withContext(MeloDispatchers.IO) {
            queries.selectOpenPlayEvent().executeAsOneOrNull()?.let { row ->
                OpenPlayEvent(
                    id = row.id,
                    trackId = row.track_id,
                    startedAtUtc = row.started_at_utc,
                    tzOffsetMinutes = row.tz_offset_minutes.toInt(),
                    msPlayed = row.ms_played,
                    trackDurationMs = row.track_duration_ms,
                    source = PlaySource.fromStored(row.source),
                    sourceId = row.source_id,
                    offline = row.offline != 0L,
                    deviceId = row.device_id,
                    trackTitle = row.track_title,
                    artworkUrl = row.artwork_url,
                    artistId = row.artist_id,
                    artistName = row.artist_name,
                    albumId = row.album_id,
                    albumTitle = row.album_title,
                    genre = row.genre,
                    lastFlushedUtc = row.last_flushed_utc,
                    playlistName = row.playlist_name,
                )
            }
        }

    override suspend fun deleteOpenEvent() {
        withContext(MeloDispatchers.IO) {
            queries.deleteOpenPlayEvent()
        }
    }

    override suspend fun finalizeEvent(event: PlayEvent) =
        withContext(MeloDispatchers.IO) {
            database.transaction {
                queries.insertPlayEvent(
                    id = event.id,
                    track_id = event.trackId,
                    started_at_utc = event.startedAtUtc,
                    tz_offset_minutes = event.tzOffsetMinutes.toLong(),
                    ms_played = event.msPlayed,
                    track_duration_ms = event.trackDurationMs,
                    completed = if (event.completed) 1L else 0L,
                    skipped_at_ms = event.skippedAtMs,
                    source = event.source.name,
                    source_id = event.sourceId,
                    offline = if (event.offline) 1L else 0L,
                    device_id = event.deviceId,
                    track_title = event.trackTitle,
                    artwork_url = event.artworkUrl,
                    artist_id = event.artistId,
                    artist_name = event.artistName,
                    album_id = event.albumId,
                    album_title = event.albumTitle,
                    genre = event.genre,
                    counted = if (event.counted) 1L else 0L,
                    playlist_name = event.playlistName,
                )
                queries.deleteOpenPlayEvent()
                if (event.counted) {
                    val localDate =
                        Instant
                            .fromEpochMilliseconds(event.startedAtUtc + event.tzOffsetMinutes * MILLIS_PER_MINUTE)
                            .toLocalDateTime(TimeZone.UTC)
                            .date
                    queries.insertIgnoreDailySummary(
                        localDay = localDate.toString(),
                        year = localDate.year.toLong(),
                        month = localDate.month.number.toLong(),
                    )
                    queries.incrementDailySummary(
                        msPlayed = event.msPlayed,
                        offlineMs = if (event.offline) event.msPlayed else 0L,
                        localDay = localDate.toString(),
                    )
                }
            }
        }

    override suspend fun clearAllHistory() =
        withContext(MeloDispatchers.IO) {
            database.transaction {
                queries.deleteOpenPlayEvent()
                queries.deleteAllPlayEvents()
                queries.deleteAllDailySummaries()
                queries.deleteAllPlayHistory()
            }
        }

    private companion object {
        private const val MILLIS_PER_MINUTE = 60_000L
    }
}
