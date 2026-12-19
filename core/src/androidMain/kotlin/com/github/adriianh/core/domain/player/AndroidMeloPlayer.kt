package com.github.adriianh.core.domain.player

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.github.adriianh.core.domain.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import kotlin.time.Duration.Companion.milliseconds

@OptIn(UnstableApi::class)
class AndroidMeloPlayer(
    context: Context,
) : MeloPlayer {
    companion object {
        @Volatile
        private var simpleCache: SimpleCache? = null
        private val cacheLock = Any()
        private const val MAX_AUDIO_CACHE_SIZE_BYTES = 350L * 1024 * 1024 // 350 MB

        fun getAudioCache(context: Context): SimpleCache =
            simpleCache ?: synchronized(cacheLock) {
                simpleCache ?: run {
                    val cacheDir = File(context.cacheDir, "melo_audio_cache")
                    val databaseProvider = StandaloneDatabaseProvider(context)
                    val evictor = LeastRecentlyUsedCacheEvictor(MAX_AUDIO_CACHE_SIZE_BYTES)
                    SimpleCache(cacheDir, evictor, databaseProvider).also {
                        simpleCache = it
                    }
                }
            }
    }

    private val audioAttributes =
        AudioAttributes
            .Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

    private val loadControl =
        DefaultLoadControl
            .Builder()
            .setBufferDurationsMs(
                // minBufferMs =
                15_000,
                // maxBufferMs =
                60_000,
                // bufferForPlaybackMs =
                500,
                // bufferForPlaybackAfterRebufferMs =
                1000,
            ).setPrioritizeTimeOverSizeThresholds(true)
            .build()

    private val httpDataSourceFactory =
        DefaultHttpDataSource
            .Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(8000)
            .setReadTimeoutMs(8000)

    private val upstreamFactory = DefaultDataSource.Factory(context, httpDataSourceFactory)

    private val resolvingUpstreamFactory =
        ResolvingDataSource.Factory(upstreamFactory) { dataSpec ->
            resolveGoogleVideoHeaders(dataSpec)
        }

    private val cacheDataSourceFactory =
        CacheDataSource
            .Factory()
            .setCache(getAudioCache(context))
            .setUpstreamDataSourceFactory(resolvingUpstreamFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

    private val mediaSourceFactory =
        DefaultMediaSourceFactory(context)
            .setDataSourceFactory(cacheDataSourceFactory)

    private val mainHandler = Handler(Looper.getMainLooper())

    private inline fun runOnMain(crossinline action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post { action() }
        }
    }

    val exoPlayer: ExoPlayer =
        ExoPlayer
            .Builder(context)
            .setLooper(Looper.getMainLooper())
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
    private val _state = MutableStateFlow(PlaybackState())
    override val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private var progressJob: Job? = null

    @Volatile
    private var hasStartedPlayingCurrentTrack = false

    init {
        exoPlayer.addListener(
            object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (isPlaying && exoPlayer.currentMediaItem?.mediaId == _state.value.currentTrack?.id) {
                        hasStartedPlayingCurrentTrack = true
                    }
                    _state.update { it.copy(isPlaying = isPlaying) }
                    if (isPlaying) startProgressUpdate() else stopProgressUpdate()
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    val activeMediaId = exoPlayer.currentMediaItem?.mediaId
                    val matchesCurrentTrack =
                        activeMediaId != null && activeMediaId == _state.value.currentTrack?.id
                    val endedPrematurely =
                        playbackState == Player.STATE_ENDED &&
                            matchesCurrentTrack &&
                            !hasStartedPlayingCurrentTrack &&
                            exoPlayer.currentPosition <= 0L
                    _state.update {
                        if (endedPrematurely) {
                            it.copy(
                                isPlaying = false,
                                isBuffering = false,
                                isFinished = false,
                                error = "Stream ended before playback started.",
                            )
                        } else {
                            it.copy(
                                isBuffering = playbackState == Player.STATE_BUFFERING,
                                isFinished = playbackState == Player.STATE_ENDED && matchesCurrentTrack,
                                durationMs = if (playbackState == Player.STATE_READY) exoPlayer.duration else it.durationMs,
                            )
                        }
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            error = error.message ?: "Playback error",
                        )
                    }
                }
            },
        )
    }

    override fun load(
        url: String,
        track: Track,
        initialPositionMs: Long,
    ) {
        val metadata =
            MediaMetadata
                .Builder()
                .setTitle(track.title)
                .setArtist(track.artist)
                .setAlbumTitle(track.album)
                .setAlbumArtist(track.artist)
                .setArtworkUri(track.artworkUrl?.let { Uri.parse(it) })
                .build()

        val isHls = url.contains("hls_playlist") || url.contains(".m3u8")
        val mediaItemBuilder =
            MediaItem
                .Builder()
                .setUri(url)
                .setMediaId(track.id)
                .setMediaMetadata(metadata)
        if (isHls) {
            mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
        }
        val mediaItem = mediaItemBuilder.build()

        hasStartedPlayingCurrentTrack = false
        _state.update {
            it.copy(
                currentTrack = track,
                progressMs = initialPositionMs,
                durationMs = track.durationMs,
                isBuffering = true,
                isFinished = false,
                error = null,
            )
        }

        runOnMain {
            if (initialPositionMs > 0) {
                exoPlayer.setMediaItem(mediaItem, initialPositionMs)
            } else {
                exoPlayer.setMediaItem(mediaItem)
            }
            exoPlayer.prepare()
            exoPlayer.play()
        }
    }

    override fun play() {
        runOnMain {
            // ExoPlayer ignores play() while idle: resume only after re-preparing the item
            // left by stop(), otherwise the media controls become a no-op.
            if (exoPlayer.playbackState == Player.STATE_IDLE && exoPlayer.mediaItemCount > 0) {
                exoPlayer.prepare()
            }
            exoPlayer.play()
        }
    }

    override fun pause() {
        runOnMain {
            exoPlayer.pause()
        }
    }

    override fun stop() {
        hasStartedPlayingCurrentTrack = false
        stopProgressUpdate()
        _state.update {
            it.copy(
                isPlaying = false,
                isBuffering = false,
                isFinished = false,
                error = null,
            )
        }
        runOnMain {
            exoPlayer.stop()
        }
    }

    override fun seekTo(positionMs: Long) {
        runOnMain {
            exoPlayer.seekTo(positionMs)
        }
    }

    override fun setVolume(volume: Float) {
        runOnMain {
            exoPlayer.volume = volume.coerceIn(0f, 1f)
        }
    }

    override fun release() {
        stopProgressUpdate()
        scope.cancel()
        runOnMain {
            exoPlayer.release()
        }
    }

    override fun setIdleTrack(
        track: Track,
        initialPositionMs: Long,
    ) {
        runOnMain {
            exoPlayer.stop()
            val metadata =
                MediaMetadata
                    .Builder()
                    .setTitle(track.title)
                    .setArtist(track.artist)
                    .setAlbumTitle(track.album)
                    .setAlbumArtist(track.artist)
                    .setArtworkUri(track.artworkUrl?.let { Uri.parse(it) })
                    .build()
            exoPlayer.playlistMetadata = metadata
            _state.update {
                it.copy(
                    currentTrack = track,
                    progressMs = initialPositionMs,
                    durationMs = track.durationMs,
                    isPlaying = false,
                    isBuffering = false,
                    isFinished = false,
                    error = null,
                )
            }
        }
    }

    private fun startProgressUpdate() {
        runOnMain {
            progressJob?.cancel()
            progressJob =
                scope.launch {
                    while (true) {
                        _state.update { it.copy(progressMs = exoPlayer.currentPosition) }
                        delay(200.milliseconds)
                    }
                }
        }
    }

    private fun stopProgressUpdate() {
        runOnMain {
            progressJob?.cancel()
            progressJob = null
        }
    }
}

private const val ANDROID_BROWSER_UA =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

@OptIn(UnstableApi::class)
private fun resolveGoogleVideoHeaders(dataSpec: DataSpec): DataSpec {
    val uri = dataSpec.uri
    val host = uri.host ?: return dataSpec
    if (!host.contains("googlevideo.com")) return dataSpec
    val rawClient = uri.getQueryParameter("c").orEmpty()
    val client =
        if (rawClient.isEmpty() && (uri.toString().contains("hls_playlist") || uri.toString().contains(".m3u8"))) {
            "VISIONOS"
        } else {
            rawClient
        }
    val ua = androidYouTubeUserAgent(client)
    val origin =
        if (client == "ANDROID_MUSIC" || client == "WEB_REMIX") {
            "https://music.youtube.com"
        } else {
            "https://www.youtube.com"
        }
    val headers =
        mapOf(
            "User-Agent" to ua,
            "Referer" to "$origin/",
        )
    return dataSpec.withAdditionalHeaders(headers)
}

private fun androidYouTubeUserAgent(client: String): String =
    when (client) {
        "IOS" -> "com.google.ios.youtube/20.51.39 (iPhone16,2; U; CPU iOS 18_2 like Mac OS X;)"
        "ANDROID_VR" ->
            "com.google.android.apps.youtube.vr.oculus/1.61.48 " +
                "(Linux; U; Android 12; en_US; Quest 3; Build/SQ3A.220605.009.A1; Cronet/132.0.6808.3)"
        "ANDROID_MUSIC" ->
            "com.google.android.apps.youtube.music/7.21.50 " +
                "(Linux; U; Android 14; en_US; Pixel 8 Pro; Build/UD1A.231105.004; Cronet/132.0.6808.3) gzip"
        "TVHTML5" ->
            "Mozilla/5.0(SMART-TV; Linux; Tizen 4.0.0.2) " +
                "AppleWebkit/605.1.15 (KHTML, like Gecko) SamsungBrowser/9.2 TV Safari/605.1.15"
        "TVHTML5_SIMPLY_EMBEDDED_PLAYER" ->
            "Mozilla/5.0 (PlayStation; PlayStation 4/12.02) " +
                "AppleWebKit/605.1.15 (KHTML, like Gecko) Version/15.4 Safari/605.1.15"
        "VISIONOS" ->
            "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) " +
                "AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15"
        else -> ANDROID_BROWSER_UA
    }
