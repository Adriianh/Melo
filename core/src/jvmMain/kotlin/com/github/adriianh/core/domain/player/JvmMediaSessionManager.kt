package com.github.adriianh.core.domain.player

import com.github.adriianh.core.domain.model.Track
import io.github.selemba1000.JMTC
import io.github.selemba1000.JMTCButtonCallback
import io.github.selemba1000.JMTCCallbacks
import io.github.selemba1000.JMTCEnabledButtons
import io.github.selemba1000.JMTCMediaType
import io.github.selemba1000.JMTCMusicProperties
import io.github.selemba1000.JMTCPlayingState
import io.github.selemba1000.JMTCSeekCallback
import io.github.selemba1000.JMTCSettings
import io.github.selemba1000.JMTCTimelineProperties
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.readRawBytes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.file.Files

/**
 * Shared JVM (Desktop) OS media-session integration via JMTC:
 *   - Linux  → MPRIS2 over D-Bus
 *   - Windows → SystemMediaTransportControls (SMTC)
 *   - macOS  → not yet supported by JMTC (gracefully no-ops)
 *
 * Used by both Melo UIs on Desktop:
 *  - **Reactive mode** (Compose app): constructed with a [PlaybackManager];
 *    now-playing metadata, timeline and button availability are derived from
 *    its `playbackState`/`queueState` flows, and OS media keys drive it.
 *  - **Imperative mode** (TUI): constructed with control callbacks; the app
 *    pushes track/position/state changes via [updateTrack], [updatePosition],
 *    [notifyPaused], [notifyResumed] and [notifyStopped].
 */
class JvmMediaSessionManager(
    private val httpClient: HttpClient,
    onPlayPause: () -> Unit = {},
    onNext: () -> Unit = {},
    onPrevious: () -> Unit = {},
    onStop: () -> Unit = {},
    onSeek: (Long) -> Unit = {},
    private val playbackManager: PlaybackManager? = null,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Default + SupervisorJob()),
    /**
     * Process identity shared with the playback-session repository. It owns the MPRIS
     * bus name (`Melo`, `Melo.tui`, `Melo.instance<PID>`) and the matching instance key.
     */
    private val instanceIdentity: InstanceIdentity,
) : MediaSessionManager {
    private var jmtc: JMTC? = null

    @Volatile
    private var initialized = false

    private var observerJob: Job? = null
    private var artworkJob: Job? = null

    @Volatile
    private var currentTrackId: String? = null

    @Volatile
    private var currentDurationMs: Long = 0L

    @Volatile
    private var currentArtFile: File? = null
    private val isLinux = System.getProperty("os.name")?.lowercase()?.contains("linux") == true

    private val onTogglePlayPause: () -> Unit =
        if (playbackManager != null) ({ playbackManager.togglePlayPause() }) else onPlayPause
    private val onPlayNext: () -> Unit =
        if (playbackManager != null) ({ playbackManager.playNext() }) else onNext
    private val onPlayPrevious: () -> Unit =
        if (playbackManager != null) ({ playbackManager.playPrevious() }) else onPrevious
    private val onStopPlayback: () -> Unit =
        if (playbackManager != null) ({ playbackManager.release() }) else onStop
    private val onSeekTo: (Long) -> Unit =
        if (playbackManager != null) ({ playbackManager.seekTo(it) }) else onSeek

    private fun toMediaSessionTime(timeMs: Long): Long = if (isLinux) timeMs * 1_000L else timeMs

    override fun init() {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            try {
                val isWindows = System.getProperty("os.name")?.lowercase()?.contains("win") == true
                if (isWindows) {
                    val localAppData = System.getenv("LOCALAPPDATA")
                    val existing = System.getProperty("jna.library.path") ?: ""
                    val extraPaths =
                        listOfNotNull(
                            localAppData?.let { "$it\\melo-tui" },
                            localAppData?.let { "$it\\melo-tui\\bin" },
                            File(".").absolutePath,
                        )
                    val combined = (listOf(existing).filter { it.isNotBlank() } + extraPaths).joinToString(File.pathSeparator)
                    System.setProperty("jna.library.path", combined)
                }

                // JMTC fixes the D-Bus name and the MPRIS Identity to playerName in its
                // constructor, and JMTC.getInstance is a process-wide singleton, so the
                // name is decided once per JVM. Instances that cannot take the canonical
                // name fall back to the MPRIS "<name>.instance<PID>" convention.
                val playerName = instanceIdentity.mprisName
                val instance = JMTC.getInstance(JMTCSettings(playerName, "melo"))
                jmtc = instance

                val callbacks = JMTCCallbacks()
                callbacks.onPlay =
                    JMTCButtonCallback {
                        scope.launch {
                            try {
                                onTogglePlayPause()
                            } catch (_: Throwable) {
                            }
                        }
                    }
                callbacks.onPause =
                    JMTCButtonCallback {
                        scope.launch {
                            try {
                                onTogglePlayPause()
                            } catch (_: Throwable) {
                            }
                        }
                    }
                callbacks.onStop =
                    JMTCButtonCallback {
                        scope.launch {
                            try {
                                onStopPlayback()
                            } catch (_: Throwable) {
                            }
                        }
                    }
                callbacks.onNext =
                    JMTCButtonCallback {
                        scope.launch {
                            try {
                                onPlayNext()
                            } catch (_: Throwable) {
                            }
                        }
                    }
                callbacks.onPrevious =
                    JMTCButtonCallback {
                        scope.launch {
                            try {
                                onPlayPrevious()
                            } catch (_: Throwable) {
                            }
                        }
                    }
                callbacks.onSeek =
                    JMTCSeekCallback { rawPosition ->
                        handleSeekCallback(instance, rawPosition)
                    }

                instance.setCallbacks(callbacks)
                instance.mediaType = JMTCMediaType.Music
                instance.enabledButtons =
                    JMTCEnabledButtons(
                        true,
                        true,
                        false,
                        true,
                        true,
                    )
                instance.enabled = true
                instance.playingState = JMTCPlayingState.STOPPED
                instance.updateDisplay()

                if (playbackManager != null && observerJob == null) {
                    startObservers()
                }
                initialized = true
            } catch (e: Throwable) {
                // The identity (and its lock) stays owned by the process even if the OS
                // media session fails to come up; it still scopes the playback session.
                System.err.println("[Melo] Failed to initialize MediaSession (SMTC/MPRIS): ${e.message}")
                if (System.getProperty("melo.debug") == "true" || System.getenv("MELO_DEBUG") == "1") {
                    e.printStackTrace()
                }
            }
        }
    }

    private fun handleSeekCallback(
        instance: JMTC,
        rawPosition: Long?,
    ) {
        if (rawPosition == null) return
        val targetMs =
            resolveMediaSessionSeekMs(
                rawPosition = rawPosition,
                durationMs = currentDurationMs,
                isLinux = isLinux,
            )
        try {
            instance.setPosition(toMediaSessionTime(targetMs))
        } catch (_: Throwable) {
        }
        scope.launch {
            try {
                onSeekTo(targetMs)
            } catch (_: Throwable) {
            }
        }
    }

    private fun startObservers() {
        val pm = playbackManager ?: return
        observerJob =
            scope.launch {
                launch {
                    pm.queueState.collect { queue ->
                        val instance = jmtc ?: return@collect
                        try {
                            val hasNext = queue.currentIndex < queue.tracks.lastIndex
                            val hasPrev = queue.currentIndex > 0
                            instance.enabledButtons =
                                JMTCEnabledButtons(
                                    true,
                                    true,
                                    false,
                                    hasNext,
                                    hasPrev,
                                )
                        } catch (_: Throwable) {
                        }
                    }
                }

                launch {
                    var lastPlaying: Boolean? = null
                    pm.playbackState.collect { state ->
                        val instance = jmtc ?: return@collect
                        try {
                            val track = state.currentTrack
                            if (track == null) {
                                if (currentTrackId != null) {
                                    currentTrackId = null
                                    currentDurationMs = 0L
                                    lastPlaying = null
                                    cleanupCurrentArt()
                                    instance.playingState = JMTCPlayingState.STOPPED
                                    instance.updateDisplay()
                                }
                                return@collect
                            }

                            val effectiveDurationMs =
                                when {
                                    state.durationMs > 0 -> state.durationMs
                                    track.durationMs > 0 -> track.durationMs
                                    else -> 0L
                                }

                            val trackChanged = track.id != currentTrackId
                            if (trackChanged) {
                                currentTrackId = track.id
                                currentDurationMs = effectiveDurationMs
                                updateTrack(track, effectiveDurationMs)
                            } else if (effectiveDurationMs > 0 && effectiveDurationMs != currentDurationMs) {
                                currentDurationMs = effectiveDurationMs
                                updateTimeline(effectiveDurationMs)
                            }

                            if (state.isPlaying != lastPlaying) {
                                lastPlaying = state.isPlaying
                                instance.playingState =
                                    if (state.isPlaying) {
                                        JMTCPlayingState.PLAYING
                                    } else {
                                        JMTCPlayingState.PAUSED
                                    }
                                instance.updateDisplay()
                            }

                            if (state.progressMs >= 0) {
                                instance.setPosition(toMediaSessionTime(state.progressMs))
                            }
                        } catch (_: Throwable) {
                        }
                    }
                }
            }
    }

    /** Called when a new track starts playing (or its rich metadata resolves). */
    fun updateTrack(
        track: Track,
        durationMs: Long,
    ) {
        val instance = jmtc ?: return
        val effectiveDurationMs = if (durationMs > 0) durationMs else track.durationMs
        currentTrackId = track.id
        currentDurationMs = effectiveDurationMs
        try {
            cleanupCurrentArt()
            instance.mediaProperties =
                JMTCMusicProperties(
                    track.title,
                    track.artist,
                    track.album,
                    track.artist,
                    emptyArray(),
                    0,
                    0,
                    null,
                )
            updateTimeline(effectiveDurationMs)
            instance.playingState = JMTCPlayingState.PLAYING
            instance.updateDisplay()

            // Asynchronously download and apply album artwork using cache-busting unique temp files
            artworkJob?.cancel()
            val artworkUrl = track.artworkUrl
            if (!artworkUrl.isNullOrBlank()) {
                artworkJob =
                    scope.launch(Dispatchers.IO) {
                        val file = downloadArtwork(artworkUrl)
                        if (file != null && currentTrackId == track.id) {
                            try {
                                val oldFile = currentArtFile
                                currentArtFile = file
                                instance.mediaProperties =
                                    JMTCMusicProperties(
                                        track.title,
                                        track.artist,
                                        track.album,
                                        track.artist,
                                        emptyArray(),
                                        0,
                                        0,
                                        file,
                                    )
                                instance.updateDisplay()
                                try {
                                    oldFile?.delete()
                                } catch (_: Throwable) {
                                }
                            } catch (_: Throwable) {
                            }
                        }
                    }
            }
        } catch (_: Throwable) {
        }
    }

    /** Called when the total duration is resolved later. */
    fun updateTimeline(durationMs: Long) {
        val instance = jmtc ?: return
        try {
            instance.setTimelineProperties(
                JMTCTimelineProperties(
                    0L,
                    toMediaSessionTime(durationMs),
                    0L,
                    toMediaSessionTime(durationMs),
                ),
            )
            instance.updateDisplay()
        } catch (_: Throwable) {
        }
    }

    /** Called when playback position changes. [positionMs] in milliseconds. */
    fun updatePosition(positionMs: Long) {
        try {
            jmtc?.setPosition(toMediaSessionTime(positionMs))
        } catch (_: Throwable) {
        }
    }

    /** Called when playback is paused. */
    fun notifyPaused() {
        try {
            jmtc?.playingState = JMTCPlayingState.PAUSED
            jmtc?.updateDisplay()
        } catch (_: Throwable) {
        }
    }

    /** Called when playback is resumed. */
    fun notifyResumed() {
        try {
            jmtc?.playingState = JMTCPlayingState.PLAYING
            jmtc?.updateDisplay()
        } catch (_: Throwable) {
        }
    }

    /** Called when playback stops entirely. */
    fun notifyStopped() {
        try {
            jmtc?.playingState = JMTCPlayingState.STOPPED
            jmtc?.updateDisplay()
        } catch (_: Throwable) {
        }
    }

    /** Legacy alias kept for the TUI/CLI call sites that use [release]. */
    fun destroy() = release()

    override fun release() {
        observerJob?.cancel()
        observerJob = null
        artworkJob?.cancel()
        artworkJob = null
        scope.coroutineContext[Job]?.cancelChildren()
        cleanupCurrentArt()
        try {
            jmtc?.enabled = false
        } catch (_: Throwable) {
        }
        // Only after the bus name is released, so the next instance can take it cleanly.
        instanceIdentity.release()
        jmtc = null
        initialized = false
        currentTrackId = null
        currentDurationMs = 0L
    }

    private suspend fun downloadArtwork(url: String): File? =
        try {
            val rawUrl = if (url.startsWith("//")) "https:$url" else url
            val formattedUrl = compactArtworkUrl(rawUrl)
            val bytes = httpClient.get(formattedUrl).readRawBytes()
            if (bytes.isEmpty()) {
                null
            } else {
                val tempFile =
                    withContext(Dispatchers.IO) {
                        Files.createTempFile("melo-art-${System.currentTimeMillis()}-", ".jpg")
                    }.toFile()
                        .also {
                            it.deleteOnExit()
                        }
                tempFile.writeBytes(bytes)
                tempFile
            }
        } catch (_: Throwable) {
            null
        }

    private fun cleanupCurrentArt() {
        try {
            currentArtFile?.delete()
        } catch (_: Throwable) {
        }
        currentArtFile = null
    }

    private fun compactArtworkUrl(url: String): String =
        if (url.contains("googleusercontent.com") || url.contains("ggpht.com")) {
            url
                .replace(ARTWORK_WH_REGEX, "=w256-h256-l85-rj")
                .replace(ARTWORK_S_REGEX, "=s256-c")
        } else {
            url
        }

    companion object {
        private val ARTWORK_WH_REGEX = Regex("=w\\d+-h\\d+[^?&]*")
        private val ARTWORK_S_REGEX = Regex("=s\\d+[^?&]*")
    }
}

internal fun resolveMediaSessionSeekMs(
    rawPosition: Long,
    durationMs: Long,
    isLinux: Boolean,
): Long {
    val targetMs = if (isLinux) rawPosition / 1_000L else rawPosition
    return if (durationMs > 0L) {
        targetMs.coerceIn(0L, durationMs)
    } else {
        targetMs.coerceAtLeast(0L)
    }
}
