package com.github.adriianh.data.recommendation

import com.github.adriianh.core.domain.model.PlaylistTag
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.Suggestion
import com.github.adriianh.core.domain.model.SuggestionReason
import com.github.adriianh.core.domain.model.SuggestionSeed
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.repository.FavoritesRepository
import com.github.adriianh.core.domain.repository.HistoryRepository
import com.github.adriianh.core.domain.repository.MusicRepository
import com.github.adriianh.core.domain.repository.OfflineRepository
import com.github.adriianh.core.domain.repository.PlaylistRepository
import com.github.adriianh.core.domain.repository.StatsRepository
import com.github.adriianh.core.domain.repository.SuggestionProvider
import com.github.adriianh.core.domain.usecase.library.TrackDuplicateDetector
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private data class CacheKey(
    val playlistId: String,
    val seed: SuggestionSeed,
)

private data class CachedBatch(
    val pool: List<Suggestion>,
    val offset: Int = 0,
)

/**
 * Default [SuggestionProvider] that prioritizes the user's local library (favorites, listening
 * stats, recent history, offline/local tracks, other playlists) before falling back to online
 * discovery via [MusicRepository].
 */
@Suppress("TooManyFunctions")
class DefaultSuggestionProvider(
    private val playlistRepository: PlaylistRepository,
    private val favoritesRepository: FavoritesRepository,
    private val statsRepository: StatsRepository,
    private val historyRepository: HistoryRepository,
    private val offlineRepository: OfflineRepository,
    private val musicRepository: MusicRepository? = null,
) : SuggestionProvider {
    private val cacheMutex = Mutex()
    private val cache = HashMap<CacheKey, CachedBatch>()

    override suspend fun suggest(
        playlistId: String,
        seed: SuggestionSeed,
        limit: Int,
        refresh: Boolean,
        playlistTags: List<String>,
        seedTracks: List<Track>,
    ): List<Suggestion> {
        val effectiveLimit = limit.coerceAtLeast(1)
        val dismissed = playlistRepository.getDismissedSuggestionIds(playlistId)
        val existingTracks = resolveExistingTracks(playlistId, seedTracks)
        val existingIds = existingTracks.map(TrackDuplicateDetector::canonicalTrackId).toSet() + dismissed
        val existingSigs = existingTracks.map(TrackDuplicateDetector::normalizedSignature).toSet()

        val key = CacheKey(playlistId, seed)
        val cached = cacheMutex.withLock { cache[key] }

        if (cached != null) {
            val cleanPool = filterExcluded(cached.pool, existingIds, existingSigs)
            if (cleanPool.isNotEmpty()) {
                val nextOffset =
                    if (refresh) {
                        val candidate = cached.offset + effectiveLimit
                        if (candidate >= cleanPool.size) 0 else candidate
                    } else {
                        cached.offset.coerceAtMost((cleanPool.size - 1).coerceAtLeast(0))
                    }
                cacheMutex.withLock { cache[key] = CachedBatch(cleanPool, nextOffset) }
                return sliceBatch(cleanPool, nextOffset, effectiveLimit)
            }
        }

        val freshPool =
            buildCandidatePool(
                seed = seed,
                existingTracks = existingTracks,
                playlistTags = playlistTags,
                existingIds = existingIds,
                existingSigs = existingSigs,
                minDesired = effectiveLimit * 2,
            )
        cacheMutex.withLock { cache[key] = CachedBatch(freshPool, 0) }
        return sliceBatch(freshPool, 0, effectiveLimit)
    }

    override suspend fun dismiss(
        playlistId: String,
        trackId: String,
    ) {
        val canonical = TrackDuplicateDetector.cleanTrackId(trackId)
        playlistRepository.dismissSuggestion(playlistId, canonical)
        cacheMutex.withLock {
            val keys = cache.keys.filter { it.playlistId == playlistId }
            for (k in keys) {
                val entry = cache[k] ?: continue
                val filtered = entry.pool.filterNot { TrackDuplicateDetector.canonicalTrackId(it.track) == canonical }
                cache[k] = entry.copy(pool = filtered)
            }
        }
    }

    override fun invalidate(playlistId: String) {
        val keysToRemove = cache.keys.filter { it.playlistId == playlistId }
        keysToRemove.forEach { cache.remove(it) }
    }

    private suspend fun resolveExistingTracks(
        playlistId: String,
        seedTracks: List<Track>,
    ): List<Track> =
        if (seedTracks.isNotEmpty()) {
            seedTracks
        } else {
            val localId = playlistId.removePrefix("local:").removePrefix("custom:").toLongOrNull()
            localId?.let { playlistRepository.getPlaylistTracks(it).firstOrNull() }.orEmpty()
        }

    private suspend fun buildCandidatePool(
        seed: SuggestionSeed,
        existingTracks: List<Track>,
        playlistTags: List<String>,
        existingIds: Set<String>,
        existingSigs: Set<String>,
        minDesired: Int,
    ): List<Suggestion> {
        val localCandidates =
            when (seed) {
                SuggestionSeed.LOCAL -> collectLocalContextual(existingTracks, playlistTags)
                SuggestionSeed.TAGS -> collectTagMatchedLocal(playlistTags)
                SuggestionSeed.LIKES -> collectLikes()
                SuggestionSeed.MOST_PLAYED -> collectMostPlayed()
                SuggestionSeed.ONLINE -> emptyList()
            }

        val combined = ArrayList<Suggestion>()
        val seenIds = HashSet(existingIds)
        val seenSigs = HashSet(existingSigs)
        appendUnique(combined, localCandidates, seenIds, seenSigs)

        if (seed == SuggestionSeed.ONLINE || combined.size < minDesired) {
            val onlineCandidates = collectOnlineCandidates(seed, existingTracks, playlistTags)
            appendUnique(combined, onlineCandidates, seenIds, seenSigs)
        }
        return combined
    }

    private suspend fun collectLocalContextual(
        existingTracks: List<Track>,
        playlistTags: List<String>,
    ): List<Suggestion> {
        val results = mutableListOf<Suggestion>()
        val seedArtists = existingTracks.map { it.artist.lowercase() }.filter { it.isNotBlank() }.toSet()
        val seedGenres = existingTracks.flatMap { it.genres }.map { it.lowercase() }.toSet()
        val refTitle = existingTracks.firstOrNull()?.title

        val libraryPool = loadLocalLibraryTracks()
        for (track in libraryPool) {
            val reason =
                when {
                    track.artist.lowercase() in seedArtists -> SuggestionReason.MoreFromArtist(track.artist)
                    track.genres.any { it.lowercase() in seedGenres } -> {
                        val matched = track.genres.first { it.lowercase() in seedGenres }
                        SuggestionReason.SameGenre(matched)
                    }
                    playlistTags.isNotEmpty() && matchesAnyTag(track, playlistTags) -> {
                        val tag = firstMatchingTag(track, playlistTags) ?: playlistTags.first()
                        SuggestionReason.TagMatch(tag)
                    }
                    refTitle != null -> SuggestionReason.SimilarTo(refTitle)
                    else -> null
                }
            if (reason != null) {
                results.add(Suggestion(track = track, reason = reason, isOnline = false))
            }
        }
        if (results.size < 10) {
            results.addAll(collectLikes())
            results.addAll(collectMostPlayed())
        }
        return results
    }

    private suspend fun collectTagMatchedLocal(playlistTags: List<String>): List<Suggestion> {
        val results = mutableListOf<Suggestion>()
        val libraryPool = loadLocalLibraryTracks()
        if (playlistTags.isNotEmpty()) {
            for (track in libraryPool) {
                val matched = firstMatchingTag(track, playlistTags)
                if (matched != null) {
                    results.add(
                        Suggestion(
                            track = track,
                            reason = SuggestionReason.TagMatch(matched),
                            isOnline = false,
                        ),
                    )
                }
            }
        }
        results.addAll(collectMostPlayed())
        results.addAll(collectLikes())
        return results
    }

    private suspend fun collectLikes(): List<Suggestion> =
        favoritesRepository
            .getFavorites()
            .firstOrNull()
            .orEmpty()
            .map { Suggestion(track = it, reason = SuggestionReason.FromLikes, isOnline = false) }

    private suspend fun collectMostPlayed(): List<Suggestion> {
        val topTracks = runCatching { statsRepository.getTopTracks(StatsPeriod.ALL_TIME, 20) }.getOrDefault(emptyList())
        val topArtists =
            runCatching { statsRepository.getTopArtists(StatsPeriod.ALL_TIME, 10) }
                .getOrDefault(emptyList())
                .map { it.artist.lowercase() }
                .toSet()
        val fromStats =
            topTracks.map { stat ->
                val reason =
                    if (stat.track.artist.lowercase() in topArtists) {
                        SuggestionReason.OftenPlayedArtist(stat.track.artist)
                    } else {
                        SuggestionReason.OftenPlayed
                    }
                Suggestion(track = stat.track, reason = reason, isOnline = false)
            }
        val fromHistory =
            historyRepository
                .getRecentTracks(25)
                .firstOrNull()
                .orEmpty()
                .map { entry ->
                    Suggestion(track = entry.track, reason = SuggestionReason.OftenPlayed, isOnline = false)
                }
        return fromStats + fromHistory
    }

    private suspend fun loadLocalLibraryTracks(): List<Track> {
        val likes = favoritesRepository.getFavorites().firstOrNull().orEmpty()
        val recent =
            historyRepository
                .getRecentTracks(40)
                .firstOrNull()
                .orEmpty()
                .map { it.track }
        val offline = runCatching { offlineRepository.getOfflineTracks() }.getOrDefault(emptyList()).map { it.track }
        return likes + recent + offline
    }

    private suspend fun collectOnlineCandidates(
        seed: SuggestionSeed,
        existingTracks: List<Track>,
        playlistTags: List<String>,
    ): List<Suggestion> {
        val repo = musicRepository ?: return emptyList()
        val results = mutableListOf<Suggestion>()

        val anchorTrack = existingTracks.firstOrNull()
        if (anchorTrack != null) {
            val radioTracks = runCatching { repo.getRadio(anchorTrack) }.getOrDefault(emptyList())
            radioTracks.forEach { track ->
                val reason =
                    if (track.artist.equals(anchorTrack.artist, ignoreCase = true)) {
                        SuggestionReason.MoreFromArtist(track.artist)
                    } else {
                        SuggestionReason.SimilarTo(anchorTrack.title)
                    }
                results.add(Suggestion(track = track, reason = reason, isOnline = true))
            }
        }

        if (results.isEmpty() || seed == SuggestionSeed.TAGS || seed == SuggestionSeed.ONLINE) {
            val queries = buildOnlineQueries(playlistTags, existingTracks)
            for (pair in queries.take(2)) {
                val found = runCatching { repo.search(pair.first) }.getOrDefault(emptyList())
                found.forEach { track ->
                    results.add(Suggestion(track = track, reason = pair.second, isOnline = true))
                }
            }
        }
        return results
    }

    private fun buildOnlineQueries(
        playlistTags: List<String>,
        existingTracks: List<Track>,
    ): List<Pair<String, SuggestionReason>> {
        val queries = mutableListOf<Pair<String, SuggestionReason>>()
        for (tagId in playlistTags.take(2)) {
            val keyword = tagSearchKeyword(tagId)
            queries.add("$keyword music" to SuggestionReason.TagMatch(tagId))
        }
        if (queries.isEmpty()) {
            val firstArtist = existingTracks.firstOrNull()?.artist?.takeIf { it.isNotBlank() }
            if (firstArtist != null) {
                queries.add(firstArtist to SuggestionReason.MoreFromArtist(firstArtist))
            } else {
                queries.add("indie chill mix" to SuggestionReason.OftenPlayed)
            }
        }
        return queries
    }

    private fun matchesAnyTag(
        track: Track,
        playlistTags: List<String>,
    ): Boolean = firstMatchingTag(track, playlistTags) != null

    private fun firstMatchingTag(
        track: Track,
        playlistTags: List<String>,
    ): String? {
        val genresLower = track.genres.map { it.lowercase() }
        return playlistTags.firstOrNull { tagId ->
            val keyword = tagSearchKeyword(tagId).lowercase()
            genresLower.any { it.contains(keyword) }
        }
    }

    private fun tagSearchKeyword(tagId: String): String =
        PlaylistTag.fromId(tagId)?.let { TAG_SEARCH_KEYWORDS[it] }
            ?: tagId.removePrefix("mood_").removePrefix("genre_")

    private companion object {
        val TAG_SEARCH_KEYWORDS: Map<PlaylistTag, String> =
            mapOf(
                PlaylistTag.ENERGY to "energy",
                PlaylistTag.RELAX to "relax",
                PlaylistTag.FOCUS to "focus",
                PlaylistTag.PARTY to "party",
                PlaylistTag.TRAVEL to "road trip",
                PlaylistTag.SAD to "sad",
                PlaylistTag.ROMANTIC to "romantic",
                PlaylistTag.WORKOUT to "workout",
                PlaylistTag.POP to "pop",
                PlaylistTag.ROCK to "rock",
                PlaylistTag.HIP_HOP to "hip hop",
                PlaylistTag.ELECTRONIC to "electronic",
                PlaylistTag.JAZZ to "jazz",
                PlaylistTag.INDIE to "indie",
            )
    }

    private fun filterExcluded(
        pool: List<Suggestion>,
        excludedIds: Set<String>,
        excludedSigs: Set<String>,
    ): List<Suggestion> =
        pool.filterNot { suggestion ->
            TrackDuplicateDetector.matchesAny(suggestion.track, excludedIds, excludedSigs)
        }

    private fun appendUnique(
        target: MutableList<Suggestion>,
        candidates: List<Suggestion>,
        seenIds: MutableSet<String>,
        seenSigs: MutableSet<String>,
    ) {
        for (item in candidates) {
            if (TrackDuplicateDetector.matchesAny(item.track, seenIds, seenSigs)) continue
            val cid = TrackDuplicateDetector.canonicalTrackId(item.track)
            val sig = TrackDuplicateDetector.normalizedSignature(item.track)
            if (cid.isNotBlank()) seenIds.add(cid)
            if (sig != "||") seenSigs.add(sig)
            target.add(item)
        }
    }

    private fun sliceBatch(
        pool: List<Suggestion>,
        offset: Int,
        limit: Int,
    ): List<Suggestion> {
        if (pool.isEmpty()) return emptyList()
        val end = (offset + limit).coerceAtMost(pool.size)
        return pool.subList(offset, end)
    }
}
