package com.github.adriianh.core.domain.usecase.library

import com.github.adriianh.core.domain.model.MergeExecutionResult
import com.github.adriianh.core.domain.model.MergeFilters
import com.github.adriianh.core.domain.model.MergeOrder
import com.github.adriianh.core.domain.model.MergeSourcePlaylist
import com.github.adriianh.core.domain.model.MergeTrackEntry
import com.github.adriianh.core.domain.model.MergeUndoAction
import com.github.adriianh.core.domain.model.PlaylistDestination
import com.github.adriianh.core.domain.model.PlaylistIdentity
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.repository.PlaylistRepository
import com.github.adriianh.core.domain.repository.RemoteLibraryRepository
import kotlin.random.Random

/**
 * Pure merge-planning helpers (entry construction, duplicate flagging, filtering, ordering)
 * plus execution/undo against local and remote playlist repositories.
 */
@Suppress("TooManyFunctions")
class MergePlaylistsUseCase(
    private val playlistRepository: PlaylistRepository,
    private val remoteLibraryRepository: RemoteLibraryRepository? = null,
) {
    fun buildEntries(
        sources: List<MergeSourcePlaylist>,
        downloadedTrackIds: Set<String>,
    ): List<MergeTrackEntry> {
        val rawRows =
            sources.flatMap { source ->
                source.entries.mapIndexed { idx, entry ->
                    Triple(source, idx, entry)
                }
            }
        val keys = TrackDuplicateDetector.duplicateKeys(rawRows.map { it.third.track })
        val keyCounts = keys.groupingBy { it }.eachCount()
        val seenKeys = HashSet<String>()

        return rawRows.mapIndexed { flatIdx, (source, originalIdx, entry) ->
            val key = keys[flatIdx]
            val isDuplicate = (keyCounts[key] ?: 0) > 1
            val isFirst = seenKeys.add(key)
            val isDownloaded = isTrackDownloaded(entry.track, downloadedTrackIds)
            MergeTrackEntry(
                rowKey = "${source.id}::$originalIdx::${entry.track.id}",
                track = entry.track,
                sourcePlaylistId = source.id,
                sourcePlaylistName = source.name,
                sourceColorIndex = source.colorIndex,
                sourceTags = source.tags,
                addedAt = entry.addedAt,
                originalIndex = originalIdx,
                duplicateKey = key,
                isDuplicate = isDuplicate,
                isFirstOccurrence = isFirst,
                isDownloaded = isDownloaded,
            )
        }
    }

    fun applyOrder(
        entries: List<MergeTrackEntry>,
        order: MergeOrder,
        random: Random = Random.Default,
    ): List<MergeTrackEntry> =
        when (order) {
            MergeOrder.SEQUENTIAL -> entries
            MergeOrder.INTERLEAVE -> interleaveBySource(entries)
            MergeOrder.BY_DATE_ADDED -> entries.sortedByDescending { it.addedAt }
            MergeOrder.SHUFFLE -> entries.shuffled(random)
        }

    fun filterEntries(
        entries: List<MergeTrackEntry>,
        filters: MergeFilters,
    ): List<MergeTrackEntry> {
        val q = filters.query.trim().lowercase()
        val artistFilter = filters.artist?.trim()?.lowercase()
        val genreFilter = filters.genreOrTag?.trim()?.lowercase()

        return entries.filter { entry ->
            matchesQuery(entry, q) &&
                (!filters.onlyDuplicates || entry.isDuplicate) &&
                (!filters.onlyDownloaded || entry.isDownloaded) &&
                (artistFilter.isNullOrEmpty() || entry.track.artist.lowercase() == artistFilter) &&
                (genreFilter.isNullOrEmpty() || matchesGenreOrTag(entry, genreFilter)) &&
                filters.duration.matches(entry.track.durationMs) &&
                (filters.sourceIds.isEmpty() || entry.sourcePlaylistId in filters.sourceIds)
        }
    }

    fun suggestMergedName(sources: List<MergeSourcePlaylist>): String =
        sources
            .map { it.name.trim() }
            .filter { it.isNotEmpty() }
            .joinToString(" + ")

    suspend fun createMergedPlaylist(
        name: String,
        tracks: List<Track>,
        destination: PlaylistDestination,
        identity: PlaylistIdentity = PlaylistIdentity(),
    ): Result<MergeExecutionResult> =
        when (destination) {
            PlaylistDestination.LOCAL -> createLocalMergedPlaylist(name, tracks, identity)
            PlaylistDestination.YOUTUBE_MUSIC -> createRemoteMergedPlaylist(name, tracks)
        }

    suspend fun appendToSourcePlaylist(
        target: MergeSourcePlaylist,
        tracks: List<Track>,
    ): Result<MergeExecutionResult> =
        if (target.isLocal && target.localPlaylistId != null) {
            appendToLocalPlaylist(target.localPlaylistId, target.entries.map { it.track }, tracks)
        } else {
            appendToRemotePlaylist(target.id, target.entries.map { it.track }, tracks)
        }

    suspend fun undo(action: MergeUndoAction): Result<Unit> =
        runCatching {
            when (action) {
                is MergeUndoAction.DeleteCreatedLocalPlaylist ->
                    playlistRepository.deletePlaylist(action.playlistId)

                is MergeUndoAction.DeleteCreatedRemotePlaylist ->
                    remoteLibraryRepository?.deleteRemotePlaylist(action.playlistId)?.getOrThrow()

                is MergeUndoAction.RemoveAddedLocalTracks ->
                    action.trackIds.forEach { trackId ->
                        playlistRepository.removeTrackFromPlaylist(action.playlistId, trackId)
                    }

                is MergeUndoAction.RemoveAddedRemoteTracks -> {
                    val remote = remoteLibraryRepository ?: return@runCatching
                    action.addedItems.forEach { (videoId, setVideoId) ->
                        remote.removeTrackFromRemotePlaylist(action.playlistId, videoId, setVideoId)
                    }
                }
            }
        }

    private suspend fun createLocalMergedPlaylist(
        name: String,
        tracks: List<Track>,
        identity: PlaylistIdentity,
    ): Result<MergeExecutionResult> =
        runCatching {
            val playlistId = playlistRepository.createPlaylistWithTracks(name.trim(), tracks, identity)
            MergeExecutionResult(
                addedCount = tracks.size,
                createdPlaylistId = "local:$playlistId",
                undoAction = MergeUndoAction.DeleteCreatedLocalPlaylist(playlistId),
            )
        }

    private suspend fun createRemoteMergedPlaylist(
        name: String,
        tracks: List<Track>,
    ): Result<MergeExecutionResult> {
        val remote = remoteLibraryRepository ?: return Result.failure(IllegalStateException("Remote unavailable"))
        return runCatching {
            val remoteId = remote.createRemotePlaylist(name.trim()).getOrThrow()
            val (addedCount, skippedCount, _) = addTracksRemotely(remote, remoteId, tracks)
            MergeExecutionResult(
                addedCount = addedCount,
                skippedLocalOnlyCount = skippedCount,
                createdPlaylistId = remoteId,
                undoAction = MergeUndoAction.DeleteCreatedRemotePlaylist(remoteId),
            )
        }
    }

    private suspend fun appendToLocalPlaylist(
        playlistId: Long,
        existingTracks: List<Track>,
        tracks: List<Track>,
    ): Result<MergeExecutionResult> =
        runCatching {
            val existingIds = existingTracks.map { it.id }.toSet()
            val toInsert = tracks.filterNot { it.id in existingIds }
            val added = playlistRepository.addTracksToPlaylist(playlistId, toInsert, skipDuplicates = true)
            MergeExecutionResult(
                addedCount = added,
                undoAction =
                    if (added > 0) {
                        MergeUndoAction.RemoveAddedLocalTracks(playlistId, toInsert.map { it.id })
                    } else {
                        null
                    },
            )
        }

    private suspend fun appendToRemotePlaylist(
        playlistId: String,
        existingTracks: List<Track>,
        tracks: List<Track>,
    ): Result<MergeExecutionResult> {
        val remote = remoteLibraryRepository ?: return Result.failure(IllegalStateException("Remote unavailable"))
        return runCatching {
            val existingIds = existingTracks.map(TrackDuplicateDetector::canonicalTrackId).toSet()
            val toAdd = tracks.filterNot { TrackDuplicateDetector.canonicalTrackId(it) in existingIds }
            val (addedCount, skippedCount, addedPairs) = addTracksRemotely(remote, playlistId, toAdd)
            MergeExecutionResult(
                addedCount = addedCount,
                skippedLocalOnlyCount = skippedCount,
                undoAction =
                    if (addedPairs.isNotEmpty()) {
                        MergeUndoAction.RemoveAddedRemoteTracks(playlistId, addedPairs)
                    } else {
                        null
                    },
            )
        }
    }

    private suspend fun addTracksRemotely(
        remote: RemoteLibraryRepository,
        playlistId: String,
        tracks: List<Track>,
    ): Triple<Int, Int, List<Pair<String, String>>> {
        var added = 0
        var skippedLocal = 0
        val undoPairs = mutableListOf<Pair<String, String>>()
        for (track in tracks) {
            val videoId = resolveRemoteVideoId(track)
            if (videoId == null) {
                skippedLocal++
                continue
            }
            val result = remote.addTrackToRemotePlaylist(playlistId, videoId)
            if (result.isSuccess) {
                added++
                val setVideoId = result.getOrNull()
                if (!setVideoId.isNullOrBlank()) {
                    undoPairs.add(videoId to setVideoId)
                }
            }
        }
        return Triple(added, skippedLocal, undoPairs)
    }

    private fun resolveRemoteVideoId(track: Track): String? {
        if (track.id.startsWith("local:") || track.id.startsWith("file:")) {
            return track.sourceId?.takeIf { it.isNotBlank() && !it.startsWith("local:") }
        }
        val candidate = track.sourceId?.takeIf { it.isNotBlank() } ?: track.id
        return TrackDuplicateDetector.cleanTrackId(candidate).takeIf { it.isNotBlank() }
    }

    private fun interleaveBySource(entries: List<MergeTrackEntry>): List<MergeTrackEntry> {
        val buckets = LinkedHashMap<String, ArrayDeque<MergeTrackEntry>>()
        for (entry in entries) {
            buckets.getOrPut(entry.sourcePlaylistId) { ArrayDeque() }.addLast(entry)
        }
        val result = ArrayList<MergeTrackEntry>(entries.size)
        var remaining = true
        while (remaining) {
            remaining = false
            for (queue in buckets.values) {
                if (queue.isNotEmpty()) {
                    result.add(queue.removeFirst())
                    if (queue.isNotEmpty()) remaining = true
                }
            }
        }
        return result
    }

    private fun matchesQuery(
        entry: MergeTrackEntry,
        query: String,
    ): Boolean {
        if (query.isEmpty()) return true
        return entry.track.title
            .lowercase()
            .contains(query) ||
            entry.track.artist
                .lowercase()
                .contains(query) ||
            entry.track.album
                .lowercase()
                .contains(query) ||
            entry.sourcePlaylistName.lowercase().contains(query)
    }

    private fun matchesGenreOrTag(
        entry: MergeTrackEntry,
        filter: String,
    ): Boolean =
        entry.track.genres.any { it.lowercase() == filter } ||
            entry.sourceTags.any { it.lowercase() == filter }

    private fun isTrackDownloaded(
        track: Track,
        downloadedTrackIds: Set<String>,
    ): Boolean =
        track.id in downloadedTrackIds ||
            TrackDuplicateDetector.cleanTrackId(track.id) in downloadedTrackIds ||
            (track.sourceId != null && TrackDuplicateDetector.cleanTrackId(track.sourceId) in downloadedTrackIds)
}
