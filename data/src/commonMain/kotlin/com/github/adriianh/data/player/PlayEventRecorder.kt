package com.github.adriianh.data.player

import com.github.adriianh.core.domain.model.OpenPlayEvent
import com.github.adriianh.core.domain.model.PlayCountPolicy
import com.github.adriianh.core.domain.model.PlayEvent
import com.github.adriianh.core.domain.model.PlaySource
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.player.PlaybackState
import com.github.adriianh.core.domain.repository.PlayEventRepository
import com.github.adriianh.core.domain.usecase.settings.GetSettingsUseCase
import com.github.adriianh.core.domain.usecase.settings.UpdateSettingsUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.offsetAt
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Tracks actual listened time for the active playback session and persists [PlayEvent]s.
 *
 * Listening time is accumulated from monotonic wall-clock deltas only while the player is actively
 * playing and not buffering, so seeking forward/backward or pausing never inflates `msPlayed`.
 */
@OptIn(ExperimentalUuidApi::class)
@Suppress("TooManyFunctions")
class PlayEventRecorder(
    private val playEventRepository: PlayEventRepository,
    private val getSettingsUseCase: GetSettingsUseCase? = null,
    private val updateSettingsUseCase: UpdateSettingsUseCase? = null,
    private val clock: Clock = Clock.System,
    private val timeZoneProvider: () -> TimeZone = { TimeZone.currentSystemDefault() },
    private val idGenerator: () -> String = { Uuid.random().toString() },
    private val genreResolver: (suspend (Track) -> String?)? = null,
    private val enrichmentScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    private val mutex = Mutex()
    private var activeSession: ActiveSession? = null
    private var genreEnrichmentJob: Job? = null
    private var currentSource: PlaySource = PlaySource.OTHER
    private var currentSourceId: String? = null
    private var currentSourceName: String? = null
    private var cachedDeviceId: String? = null

    fun setPlaybackSource(
        source: PlaySource,
        sourceId: String? = null,
        sourceName: String? = null,
    ) {
        currentSource = source
        currentSourceId = sourceId
        currentSourceName = sourceName?.takeIf { it.isNotBlank() }
    }

    suspend fun recoverOpenEvent() {
        mutex.withLock {
            val open = playEventRepository.getOpenEvent() ?: return
            val completed = open.trackDurationMs > 0L && open.msPlayed >= open.trackDurationMs
            playEventRepository.finalizeEvent(open.toFinalizedEvent(completed = completed, skippedAtMs = null))
        }
    }

    suspend fun onTrackStarted(
        track: Track,
        offline: Boolean,
    ) {
        mutex.withLock {
            finalizeActiveLocked(completed = false, skippedAtMs = null)
            if (isHistoryPaused()) return

            val now = clock.now()
            val nowMs = now.toEpochMilliseconds()
            val tzOffsetMinutes = timeZoneProvider().offsetAt(now).totalSeconds / SECONDS_PER_MINUTE
            val deviceId = resolveDeviceId()
            val primaryArtist =
                track.artists
                    .firstOrNull { it.isNotBlank() }
                    ?.trim()
                    ?: extractPrimaryArtist(track.artist).ifEmpty { track.artist.trim() }
            val normalizedArtist = primaryArtist.lowercase()
            val normalizedAlbum = track.album.trim().lowercase()
            val session =
                ActiveSession(
                    id = idGenerator(),
                    trackId = track.id,
                    startedAtUtc = nowMs,
                    tzOffsetMinutes = tzOffsetMinutes,
                    trackDurationMs = track.durationMs.coerceAtLeast(0L),
                    source = currentSource,
                    sourceId = currentSourceId,
                    playlistName = if (currentSource == PlaySource.PLAYLIST) currentSourceName else null,
                    offline = offline,
                    deviceId = deviceId,
                    trackTitle = track.title,
                    artworkUrl = track.artworkUrl,
                    artistId = normalizedArtist,
                    artistName = primaryArtist,
                    albumId = "$normalizedArtist::$normalizedAlbum",
                    albumTitle = track.album,
                    genre =
                        track.genres
                            .firstOrNull()
                            ?.trim()
                            ?.takeIf { it.isNotEmpty() },
                    msPlayed = 0L,
                    lastPlayingTickUtc = null,
                    lastFlushedUtc = nowMs,
                )
            activeSession = session
            playEventRepository.upsertOpenEvent(session.toOpenEvent(nowMs))
            genreEnrichmentJob?.cancel()
            genreEnrichmentJob =
                if (session.genre == null && !offline && genreResolver != null) {
                    launchGenreEnrichment(sessionId = session.id, track = track)
                } else {
                    null
                }
        }
    }

    internal suspend fun awaitGenreEnrichment() {
        genreEnrichmentJob?.join()
    }

    private fun launchGenreEnrichment(
        sessionId: String,
        track: Track,
    ): Job =
        enrichmentScope.launch {
            val resolved =
                runCatching { genreResolver?.invoke(track) }
                    .getOrNull()
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
                    ?: return@launch
            mutex.withLock {
                val current = activeSession
                if (current != null && current.id == sessionId && current.genre == null) {
                    current.genre = resolved
                    playEventRepository.upsertOpenEvent(
                        current.toOpenEvent(clock.now().toEpochMilliseconds()),
                    )
                }
            }
        }

    suspend fun onPlaybackState(state: PlaybackState) {
        mutex.withLock {
            val session = activeSession ?: return
            if (state.currentTrack?.id != session.trackId) return

            if (state.durationMs > 0L && session.trackDurationMs <= 0L) {
                session.trackDurationMs = state.durationMs
            }

            val nowMs = clock.now().toEpochMilliseconds()
            if (state.isPlaying && !state.isBuffering && !state.isFinished) {
                val lastTick = session.lastPlayingTickUtc
                if (lastTick != null) {
                    val delta = (nowMs - lastTick).coerceIn(0L, MAX_TICK_DELTA_MS)
                    session.msPlayed += delta
                }
                session.lastPlayingTickUtc = nowMs
                if (nowMs - session.lastFlushedUtc >= PERIODIC_FLUSH_INTERVAL_MS) {
                    session.lastFlushedUtc = nowMs
                    playEventRepository.upsertOpenEvent(session.toOpenEvent(nowMs))
                }
            } else {
                accumulateBeforePause(session, nowMs)
                if (session.lastFlushedUtc != nowMs) {
                    session.lastFlushedUtc = nowMs
                    playEventRepository.upsertOpenEvent(session.toOpenEvent(nowMs))
                }
            }
        }
    }

    suspend fun onTrackCompleted() {
        mutex.withLock {
            finalizeActiveLocked(completed = true, skippedAtMs = null)
        }
    }

    suspend fun onTrackSkipped(positionMs: Long) {
        mutex.withLock {
            finalizeActiveLocked(completed = false, skippedAtMs = positionMs.coerceAtLeast(0L))
        }
    }

    suspend fun flushOpenEvent() {
        mutex.withLock {
            val session = activeSession ?: return
            val nowMs = clock.now().toEpochMilliseconds()
            accumulateBeforePause(session, nowMs)
            session.lastFlushedUtc = nowMs
            playEventRepository.upsertOpenEvent(session.toOpenEvent(nowMs))
        }
    }

    private suspend fun finalizeActiveLocked(
        completed: Boolean,
        skippedAtMs: Long?,
    ) {
        val session = activeSession ?: return
        val nowMs = clock.now().toEpochMilliseconds()
        accumulateBeforePause(session, nowMs)
        activeSession = null
        playEventRepository.finalizeEvent(session.toFinalizedEvent(completed = completed, skippedAtMs = skippedAtMs))
    }

    private fun accumulateBeforePause(
        session: ActiveSession,
        nowMs: Long,
    ) {
        val lastTick = session.lastPlayingTickUtc ?: return
        val delta = (nowMs - lastTick).coerceIn(0L, MAX_TICK_DELTA_MS)
        session.msPlayed += delta
        session.lastPlayingTickUtc = null
    }

    private fun isHistoryPaused(): Boolean = getSettingsUseCase?.getInitial()?.listeningHistoryPaused == true

    private suspend fun resolveDeviceId(): String {
        val resolved =
            cachedDeviceId
                ?: getSettingsUseCase?.getInitial()?.statsDeviceId?.takeIf { it.isNotBlank() }
                ?: idGenerator().also { generated ->
                    updateSettingsUseCase?.invoke { current ->
                        if (current.statsDeviceId.isNullOrBlank()) {
                            current.copy(statsDeviceId = generated)
                        } else {
                            current
                        }
                    }
                }
        cachedDeviceId = resolved
        return resolved
    }

    private class ActiveSession(
        val id: String,
        val trackId: String,
        val startedAtUtc: Long,
        val tzOffsetMinutes: Int,
        var trackDurationMs: Long,
        val source: PlaySource,
        val sourceId: String?,
        val playlistName: String?,
        val offline: Boolean,
        val deviceId: String,
        val trackTitle: String,
        val artworkUrl: String?,
        val artistId: String,
        val artistName: String,
        val albumId: String,
        val albumTitle: String,
        var genre: String?,
        var msPlayed: Long,
        var lastPlayingTickUtc: Long?,
        var lastFlushedUtc: Long,
    ) {
        fun toOpenEvent(flushedUtc: Long): OpenPlayEvent =
            OpenPlayEvent(
                id = id,
                trackId = trackId,
                startedAtUtc = startedAtUtc,
                tzOffsetMinutes = tzOffsetMinutes,
                msPlayed = msPlayed,
                trackDurationMs = trackDurationMs,
                source = source,
                sourceId = sourceId,
                offline = offline,
                deviceId = deviceId,
                trackTitle = trackTitle,
                artworkUrl = artworkUrl,
                artistId = artistId,
                artistName = artistName,
                albumId = albumId,
                albumTitle = albumTitle,
                genre = genre,
                lastFlushedUtc = flushedUtc,
                playlistName = playlistName,
            )

        fun toFinalizedEvent(
            completed: Boolean,
            skippedAtMs: Long?,
        ): PlayEvent =
            PlayEvent(
                id = id,
                trackId = trackId,
                startedAtUtc = startedAtUtc,
                tzOffsetMinutes = tzOffsetMinutes,
                msPlayed = msPlayed,
                trackDurationMs = trackDurationMs,
                completed = completed,
                skippedAtMs = skippedAtMs,
                source = source,
                sourceId = sourceId,
                offline = offline,
                deviceId = deviceId,
                trackTitle = trackTitle,
                artworkUrl = artworkUrl,
                artistId = artistId,
                artistName = artistName,
                albumId = albumId,
                albumTitle = albumTitle,
                genre = genre,
                counted = PlayCountPolicy.countsAsPlay(msPlayed, trackDurationMs),
                playlistName = playlistName,
            )
    }

    companion object {
        const val MAX_TICK_DELTA_MS: Long = 5_000L
        const val PERIODIC_FLUSH_INTERVAL_MS: Long = 10_000L
        private const val SECONDS_PER_MINUTE = 60
        private val PRIMARY_ARTIST_SPLIT_REGEX =
            Regex("""\s*(?:,|&|\bfeat\.?|\bft\.?|\bwith\b)\s*""", RegexOption.IGNORE_CASE)
        private val TRAILING_CONJUNCTION_REGEX =
            Regex("""\s+(?:y|e|and|with|con|&)$""", RegexOption.IGNORE_CASE)

        internal fun extractPrimaryArtist(rawArtist: String): String =
            rawArtist
                .split(PRIMARY_ARTIST_SPLIT_REGEX)
                .firstOrNull()
                ?.trim()
                ?.replace(TRAILING_CONJUNCTION_REGEX, "")
                ?.trim()
                .orEmpty()
    }
}

private fun OpenPlayEvent.toFinalizedEvent(
    completed: Boolean,
    skippedAtMs: Long?,
): PlayEvent =
    PlayEvent(
        id = id,
        trackId = trackId,
        startedAtUtc = startedAtUtc,
        tzOffsetMinutes = tzOffsetMinutes,
        msPlayed = msPlayed,
        trackDurationMs = trackDurationMs,
        completed = completed,
        skippedAtMs = skippedAtMs,
        source = source,
        sourceId = sourceId,
        offline = offline,
        deviceId = deviceId,
        trackTitle = trackTitle,
        artworkUrl = artworkUrl,
        artistId = artistId,
        artistName = artistName,
        albumId = albumId,
        albumTitle = albumTitle,
        genre = genre,
        counted = PlayCountPolicy.countsAsPlay(msPlayed, trackDurationMs),
        playlistName = playlistName,
    )
