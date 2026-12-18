package com.github.adriianh.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.github.adriianh.core.domain.model.Playlist
import com.github.adriianh.core.domain.model.PlaylistIdentity
import com.github.adriianh.core.domain.model.PlaylistTrackEntry
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.repository.PlaylistRepository
import com.github.adriianh.core.platform.currentTimeSeconds
import com.github.adriianh.core.util.MeloDispatchers
import com.github.adriianh.data.local.MeloDatabase
import com.github.adriianh.data.local.Playlist_tracks
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Suppress("TooManyFunctions")
class PlaylistRepositoryImpl(
    database: MeloDatabase,
) : PlaylistRepository {
    private val playlistsQueries = database.playlistsQueries
    private val tracksQueries = database.playlistTracksQueries
    private val dismissedQueries = database.playlistDismissedSuggestionsQueries

    override fun getPlaylists(): Flow<List<Playlist>> =
        playlistsQueries
            .selectAllPlaylists()
            .asFlow()
            .mapToList(MeloDispatchers.IO)
            .map { rows ->
                rows.map { row ->
                    val artworks =
                        row.concatenated_artworks
                            ?.split(",")
                            ?.filter { it.isNotBlank() }
                            ?.distinct()
                            ?.take(4)
                            ?: emptyList()
                    val identity =
                        PlaylistIdentityMapper.decode(
                            description = row.description,
                            tagsJson = row.tags_json,
                            coverMode = row.cover_mode,
                            coverUri = row.cover_uri,
                            accentMode = row.accent_mode,
                            accentValue = row.accent_value,
                            iconType = row.icon_type,
                            iconValue = row.icon_value,
                            pinned = row.pinned,
                            pinOrder = row.pin_order,
                        )
                    Playlist(
                        id = row.id,
                        name = row.name,
                        trackCount = row.track_count.toInt(),
                        createdAt = row.created_at,
                        artworks = artworks,
                        description = identity.description,
                        tags = identity.tags,
                        coverMode = identity.coverMode,
                        coverUri = identity.coverUri,
                        accent = identity.accent,
                        icon = identity.icon,
                        pinned = identity.pinned,
                        pinOrder = identity.pinOrder,
                        remoteId = row.remote_id,
                    )
                }
            }

    override fun getPlaylistTracks(playlistId: Long): Flow<List<Track>> =
        tracksQueries
            .selectTracksForPlaylist(playlistId)
            .asFlow()
            .mapToList(MeloDispatchers.IO)
            .map { rows -> rows.map { it.toTrack() } }

    override fun getPlaylistTrackEntries(playlistId: Long): Flow<List<PlaylistTrackEntry>> =
        tracksQueries
            .selectTracksForPlaylist(playlistId)
            .asFlow()
            .mapToList(MeloDispatchers.IO)
            .map { rows -> rows.map { PlaylistTrackEntry(track = it.toTrack(), addedAt = it.added_at) } }

    override suspend fun createPlaylist(
        name: String,
        identity: PlaylistIdentity,
    ): Long =
        withContext(MeloDispatchers.IO) {
            val encoded = PlaylistIdentityMapper.encode(identity)
            playlistsQueries.transactionWithResult {
                playlistsQueries.insertPlaylist(
                    name = name,
                    created_at = currentTimeSeconds() * 1000L,
                    description = encoded.description,
                    tags_json = encoded.tagsJson,
                    cover_mode = encoded.coverMode,
                    cover_uri = encoded.coverUri,
                    accent_mode = encoded.accentMode,
                    accent_value = encoded.accentValue,
                    icon_type = encoded.iconType,
                    icon_value = encoded.iconValue,
                    pinned = encoded.pinned,
                    pin_order = encoded.pinOrder,
                    remote_id = null,
                )
                playlistsQueries.lastInsertId().executeAsOne()
            }
        }

    override suspend fun createPlaylistWithTracks(
        name: String,
        tracks: List<Track>,
        identity: PlaylistIdentity,
    ): Long =
        withContext(MeloDispatchers.IO) {
            val encoded = PlaylistIdentityMapper.encode(identity)
            val baseTime = currentTimeSeconds() * 1000L
            playlistsQueries.transactionWithResult {
                playlistsQueries.insertPlaylist(
                    name = name,
                    created_at = baseTime,
                    description = encoded.description,
                    tags_json = encoded.tagsJson,
                    cover_mode = encoded.coverMode,
                    cover_uri = encoded.coverUri,
                    accent_mode = encoded.accentMode,
                    accent_value = encoded.accentValue,
                    icon_type = encoded.iconType,
                    icon_value = encoded.iconValue,
                    pinned = encoded.pinned,
                    pin_order = encoded.pinOrder,
                    remote_id = null,
                )
                val newId = playlistsQueries.lastInsertId().executeAsOne()
                tracks.forEachIndexed { index, track ->
                    tracksQueries.insertTrackToPlaylist(
                        playlist_id = newId,
                        track_id = track.id,
                        title = track.title,
                        artist = track.artist,
                        album = track.album,
                        duration_ms = track.durationMs,
                        artwork_url = track.artworkUrl,
                        source_id = track.sourceId,
                        playlist_id_ = newId,
                        added_at = baseTime + index,
                    )
                }
                newId
            }
        }

    override suspend fun renamePlaylist(
        id: Long,
        name: String,
    ) {
        withContext(MeloDispatchers.IO) {
            playlistsQueries.renamePlaylist(name = name, id = id)
        }
    }

    override suspend fun updatePlaylistIdentity(
        id: Long,
        name: String,
        identity: PlaylistIdentity,
    ) {
        withContext(MeloDispatchers.IO) {
            val encoded = PlaylistIdentityMapper.encode(identity)
            playlistsQueries.updatePlaylistIdentity(
                name = name,
                description = encoded.description,
                tags_json = encoded.tagsJson,
                cover_mode = encoded.coverMode,
                cover_uri = encoded.coverUri,
                accent_mode = encoded.accentMode,
                accent_value = encoded.accentValue,
                icon_type = encoded.iconType,
                icon_value = encoded.iconValue,
                pinned = encoded.pinned,
                pin_order = encoded.pinOrder,
                id = id,
            )
        }
    }

    override suspend fun deletePlaylist(id: Long) {
        withContext(MeloDispatchers.IO) {
            tracksQueries.deleteAllTracksForPlaylist(id)
            dismissedQueries.deleteDismissedForPlaylist("local:$id")
            dismissedQueries.deleteDismissedForPlaylist(id.toString())
            playlistsQueries.deletePlaylist(id)
        }
    }

    override suspend fun getPlaylistRemoteId(id: Long): String? =
        withContext(MeloDispatchers.IO) {
            playlistsQueries.selectPlaylistRemoteId(id).executeAsOneOrNull()?.remote_id
        }

    override suspend fun updatePlaylistRemoteId(
        id: Long,
        remoteId: String?,
    ) {
        withContext(MeloDispatchers.IO) {
            playlistsQueries.updatePlaylistRemoteId(remote_id = remoteId, id = id)
        }
    }

    override suspend fun addTrackToPlaylist(
        playlistId: Long,
        track: Track,
    ) {
        withContext(MeloDispatchers.IO) {
            tracksQueries.insertTrackToPlaylist(
                playlist_id = playlistId,
                track_id = track.id,
                title = track.title,
                artist = track.artist,
                album = track.album,
                duration_ms = track.durationMs,
                artwork_url = track.artworkUrl,
                source_id = track.sourceId,
                playlist_id_ = playlistId,
                added_at = currentTimeSeconds() * 1000L,
            )
        }
    }

    override suspend fun addTracksToPlaylist(
        playlistId: Long,
        tracks: List<Track>,
        skipDuplicates: Boolean,
    ): Int =
        withContext(MeloDispatchers.IO) {
            if (tracks.isEmpty()) return@withContext 0
            var addedCount = 0
            tracksQueries.transactionWithResult {
                val existingIds =
                    if (skipDuplicates) {
                        tracksQueries
                            .selectTracksForPlaylist(playlistId)
                            .executeAsList()
                            .map { it.track_id }
                            .toSet()
                    } else {
                        emptySet()
                    }
                val filteredTracks =
                    if (skipDuplicates) {
                        tracks.filter { it.id !in existingIds }
                    } else {
                        tracks
                    }
                val baseTime = currentTimeSeconds() * 1000L
                filteredTracks.forEachIndexed { index, track ->
                    tracksQueries.insertTrackToPlaylist(
                        playlist_id = playlistId,
                        track_id = track.id,
                        title = track.title,
                        artist = track.artist,
                        album = track.album,
                        duration_ms = track.durationMs,
                        artwork_url = track.artworkUrl,
                        source_id = track.sourceId,
                        playlist_id_ = playlistId,
                        added_at = baseTime + index,
                    )
                    addedCount++
                }
                addedCount
            }
        }

    override suspend fun removeTrackFromPlaylist(
        playlistId: Long,
        trackId: String,
    ) {
        withContext(MeloDispatchers.IO) {
            tracksQueries.removeTrackFromPlaylist(playlist_id = playlistId, track_id = trackId)
        }
    }

    override suspend fun reorderPlaylistTracks(
        playlistId: Long,
        trackIds: List<String>,
    ) {
        withContext(MeloDispatchers.IO) {
            tracksQueries.transaction {
                trackIds.forEachIndexed { index, trackId ->
                    tracksQueries.updateTrackPosition(
                        position = index.toLong(),
                        playlist_id = playlistId,
                        track_id = trackId,
                    )
                }
            }
        }
    }

    override fun getPlaylistIdsForTrack(trackId: String): Flow<Set<Long>> =
        tracksQueries
            .selectPlaylistIdsForTrack(trackId)
            .asFlow()
            .mapToList(MeloDispatchers.IO)
            .map { it.toSet() }

    override fun getRemotePlaylistIdentities(): Flow<Map<String, PlaylistIdentity>> =
        playlistsQueries
            .selectAllRemoteIdentities()
            .asFlow()
            .mapToList(MeloDispatchers.IO)
            .map { rows ->
                rows.associate { row ->
                    row.playlist_id to
                        PlaylistIdentityMapper.decode(
                            description = row.description,
                            tagsJson = row.tags_json,
                            coverMode = row.cover_mode,
                            coverUri = row.cover_uri,
                            accentMode = row.accent_mode,
                            accentValue = row.accent_value,
                            iconType = row.icon_type,
                            iconValue = row.icon_value,
                            pinned = row.pinned,
                            pinOrder = row.pin_order,
                        )
                }
            }

    override suspend fun upsertRemotePlaylistIdentity(
        playlistId: String,
        identity: PlaylistIdentity,
    ) {
        withContext(MeloDispatchers.IO) {
            val encoded = PlaylistIdentityMapper.encode(identity)
            playlistsQueries.upsertRemoteIdentity(
                playlist_id = playlistId,
                description = encoded.description,
                tags_json = encoded.tagsJson,
                cover_mode = encoded.coverMode,
                cover_uri = encoded.coverUri,
                accent_mode = encoded.accentMode,
                accent_value = encoded.accentValue,
                icon_type = encoded.iconType,
                icon_value = encoded.iconValue,
                pinned = encoded.pinned,
                pin_order = encoded.pinOrder,
            )
        }
    }

    override suspend fun deleteRemotePlaylistIdentity(playlistId: String) {
        withContext(MeloDispatchers.IO) {
            playlistsQueries.deleteRemoteIdentity(playlistId)
        }
    }

    override suspend fun getDismissedSuggestionIds(playlistId: String): Set<String> =
        withContext(MeloDispatchers.IO) {
            dismissedQueries.selectDismissedForPlaylist(playlistId).executeAsList().toSet()
        }

    override suspend fun dismissSuggestion(
        playlistId: String,
        trackId: String,
    ) {
        withContext(MeloDispatchers.IO) {
            dismissedQueries.insertDismissedSuggestion(
                playlist_id = playlistId,
                track_id = trackId,
                dismissed_at = currentTimeSeconds() * 1000L,
            )
        }
    }

    override suspend fun clearDismissedSuggestions(playlistId: String) {
        withContext(MeloDispatchers.IO) {
            dismissedQueries.deleteDismissedForPlaylist(playlistId)
        }
    }

    private fun Playlist_tracks.toTrack() =
        Track(
            id = track_id,
            title = title,
            artist = artist,
            album = album,
            durationMs = duration_ms,
            genres = emptyList(),
            artworkUrl = artwork_url,
            sourceId = source_id,
        )
}
