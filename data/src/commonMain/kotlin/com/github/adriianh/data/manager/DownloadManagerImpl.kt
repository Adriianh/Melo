package com.github.adriianh.data.manager

import com.github.adriianh.core.domain.manager.DownloadManager
import com.github.adriianh.core.domain.model.DownloadStatus
import com.github.adriianh.core.domain.model.DownloadType
import com.github.adriianh.core.domain.model.OfflineTrack
import com.github.adriianh.core.domain.model.Track
import com.github.adriianh.core.domain.repository.LyricsRepository
import com.github.adriianh.core.domain.repository.OfflineRepository
import com.github.adriianh.core.domain.usecase.playback.GetStreamUseCase
import com.github.adriianh.core.domain.usecase.settings.GetSettingsUseCase
import com.github.adriianh.core.platform.PlatformFileSystem
import com.github.adriianh.core.util.MeloDispatchers
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.pluginOrNull
import io.ktor.client.plugins.timeout
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import io.ktor.utils.io.ByteReadChannel
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Clock

class DownloadManagerImpl(
    private val httpClient: HttpClient,
    private val getStreamUseCase: GetStreamUseCase,
    private val getSettingsUseCase: GetSettingsUseCase,
    private val offlineRepository: OfflineRepository,
    private val lyricsRepository: LyricsRepository? = null,
    private val configDirPath: String,
    private val dispatcher: CoroutineDispatcher = MeloDispatchers.IO,
) : DownloadManager {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val _activeDownloads = MutableStateFlow<Map<String, Float>>(emptyMap())
    override val activeDownloads: StateFlow<Map<String, Float>> = _activeDownloads.asStateFlow()

    private val downloadJobs = mutableMapOf<String, Job>()

    override suspend fun downloadTrack(
        track: Track,
        customPath: String?,
    ): Boolean {
        return withContext(dispatcher) {
            val existing = offlineRepository.getOfflineTrack(track.id)
            val existingPath = existing?.localFilePath
            val isCompleted =
                existing?.downloadStatus == DownloadStatus.COMPLETED &&
                    existingPath != null &&
                    PlatformFileSystem.fileExists(existingPath)

            val settings = getSettingsUseCase.getSnapshot()
            val formatExtension = settings.downloadFormat.displayName.lowercase()
            val safeFileName =
                "${track.artist} - ${track.title}"
                    .replace(Regex("[\\\\/:*?\"<>|]"), "_") + ".$formatExtension"

            val targetFolder =
                customPath
                    ?: settings.downloadPath
                    ?: "$configDirPath/downloads"

            PlatformFileSystem.makeDirs(targetFolder)
            val targetFilePath = "$targetFolder/$safeFileName"

            if (isCompleted) {
                if (existing.downloadType == DownloadType.MANUAL && existingPath == targetFilePath) {
                    return@withContext true
                }
                if (existingPath != targetFilePath &&
                    PlatformFileSystem.fileExists(
                        existingPath,
                    )
                ) {
                    PlatformFileSystem.copyFile(existingPath, targetFilePath)
                }

                val promotedTrack =
                    existing.copy(
                        track = resolveLocalArtwork(existing.track),
                        localFilePath = targetFilePath,
                        downloadStatus = DownloadStatus.COMPLETED,
                        downloadType = DownloadType.MANUAL,
                        downloadedAt = Clock.System.now().toEpochMilliseconds(),
                        fileSize = existing.fileSize,
                    )
                offlineRepository.saveOfflineTrack(promotedTrack)
                try {
                    offlineRepository.updateTrackMetadata(
                        trackId = track.id,
                        title = track.title,
                        artist = track.artist,
                        album = track.album,
                    )
                } catch (_: Exception) {
                }
                return@withContext true
            }

            val offlineTrack =
                OfflineTrack(
                    track = track,
                    localFilePath = targetFilePath,
                    downloadStatus = DownloadStatus.DOWNLOADING,
                    downloadType = DownloadType.MANUAL,
                )
            offlineRepository.saveOfflineTrack(offlineTrack)
            _activeDownloads.update { it + (track.id to 0f) }

            val tempFilePath = "$targetFilePath.tmp"

            try {
                val streamUrl = getStreamUseCase(track)
                if (streamUrl == null) {
                    offlineRepository.saveOfflineTrack(
                        offlineTrack.copy(
                            downloadStatus = DownloadStatus.FAILED,
                            localFilePath = null,
                        ),
                    )
                    _activeDownloads.update { it - track.id }
                    return@withContext false
                }

                val totalBytes =
                    streamToFile(streamUrl, tempFilePath) { written, total ->
                        if (total != null && total > 0) {
                            val progress = (written.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                            _activeDownloads.update { it + (track.id to progress) }
                        }
                    }

                if (totalBytes <= MIN_VALID_AUDIO_BYTES) {
                    throw IllegalStateException("Downloaded audio file is too small ($totalBytes bytes)")
                }

                if (!PlatformFileSystem.copyFile(tempFilePath, targetFilePath)) {
                    throw IllegalStateException("Failed to copy downloaded audio to $targetFilePath")
                }
                PlatformFileSystem.deleteFile(tempFilePath)

                val completedTrack =
                    offlineTrack.copy(
                        track = resolveLocalArtwork(track),
                        localFilePath = targetFilePath,
                        downloadStatus = DownloadStatus.COMPLETED,
                        downloadedAt = Clock.System.now().toEpochMilliseconds(),
                        fileSize = totalBytes,
                    )
                offlineRepository.saveOfflineTrack(completedTrack)
                try {
                    lyricsRepository?.getTrackLyrics(track.artist, track.title)
                } catch (_: Exception) {
                }

                try {
                    offlineRepository.updateTrackMetadata(
                        trackId = track.id,
                        title = track.title,
                        artist = track.artist,
                        album = track.album,
                    )
                } catch (_: Exception) {
                }
                _activeDownloads.update { it - track.id }
                true
            } catch (_: Exception) {
                offlineRepository.saveOfflineTrack(
                    offlineTrack.copy(downloadStatus = DownloadStatus.FAILED, localFilePath = null),
                )
                _activeDownloads.update { it - track.id }
                PlatformFileSystem.deleteFile(tempFilePath)
                PlatformFileSystem.deleteFile(targetFilePath)
                false
            }
        }
    }

    override suspend fun cacheTrack(track: Track): Boolean =
        when {
            track.id.startsWith("local:") -> true
            track.durationMs !in 1..MAX_AUTO_CACHE_DURATION_MS -> false
            else -> withContext(dispatcher) { performCacheTrack(track) }
        }

    private suspend fun performCacheTrack(track: Track): Boolean {
        val existing = offlineRepository.getOfflineTrack(track.id)
        if (isCachedAndValid(existing)) {
            offlineRepository.markTrackAsAccessed(track.id)
            return true
        }

        val settings = getSettingsUseCase.getSnapshot()
        val formatExtension = settings.downloadFormat.displayName.lowercase()
        val safeFileName = "cache_${track.id.hashCode()}.$formatExtension"
        val targetFolder = settings.cachePath ?: "$configDirPath/cache"

        PlatformFileSystem.makeDirs(targetFolder)
        val targetFilePath = "$targetFolder/$safeFileName"
        val tempFilePath = "$targetFilePath.tmp"

        return executeCacheDownload(track, targetFilePath, tempFilePath, settings.maxOfflineSizeMb)
    }

    private suspend fun executeCacheDownload(
        track: Track,
        targetFilePath: String,
        tempFilePath: String,
        maxOfflineSizeMb: Int,
    ): Boolean =
        try {
            val streamUrl = getStreamUseCase(track)
            if (streamUrl == null || streamUrl.contains("hls_playlist") || streamUrl.contains(".m3u8")) {
                false
            } else {
                val totalBytes = streamToFile(streamUrl, tempFilePath)
                if (totalBytes <= MIN_VALID_AUDIO_BYTES) {
                    throw IllegalStateException("Cached audio file is too small ($totalBytes bytes)")
                }

                if (!PlatformFileSystem.copyFile(tempFilePath, targetFilePath)) {
                    throw IllegalStateException("Failed to copy cached audio to $targetFilePath")
                }
                PlatformFileSystem.deleteFile(tempFilePath)

                val cachedTrack =
                    OfflineTrack(
                        track = resolveLocalArtwork(track),
                        localFilePath = targetFilePath,
                        downloadStatus = DownloadStatus.COMPLETED,
                        downloadType = DownloadType.CACHE,
                        downloadedAt = Clock.System.now().toEpochMilliseconds(),
                        lastAccessedAt = Clock.System.now().toEpochMilliseconds(),
                        fileSize = totalBytes,
                    )
                offlineRepository.saveOfflineTrack(cachedTrack)

                if (maxOfflineSizeMb > 0) {
                    offlineRepository.cleanupCache(maxOfflineSizeMb)
                }
                true
            }
        } catch (_: Exception) {
            PlatformFileSystem.deleteFile(tempFilePath)
            PlatformFileSystem.deleteFile(targetFilePath)
            false
        }

    private suspend fun streamToFile(
        streamUrl: String,
        tempFilePath: String,
        onProgress: ((bytesWritten: Long, totalBytes: Long?) -> Unit)? = null,
    ): Long =
        httpClient
            .prepareGet(streamUrl) {
                if (httpClient.pluginOrNull(HttpTimeout) != null) {
                    timeout {
                        requestTimeoutMillis = DOWNLOAD_REQUEST_TIMEOUT_MS
                        socketTimeoutMillis = DOWNLOAD_SOCKET_TIMEOUT_MS
                    }
                }
                applyStreamHeaders(streamUrl)
            }.execute { response ->
                if (!response.status.isSuccess()) {
                    val status = response.status
                    throw IllegalStateException("HTTP ${status.value} downloading stream: ${status.description}")
                }
                val contentLength = response.contentLength()
                val channel: ByteReadChannel = response.bodyAsChannel()
                var bytesWritten = 0L
                val buffer = ByteArray(STREAM_BUFFER_SIZE)

                val written =
                    PlatformFileSystem.writeStream(tempFilePath) { writeChunk ->
                        while (!channel.isClosedForRead) {
                            val bytesRead = channel.readAvailable(buffer, 0, buffer.size)
                            if (bytesRead <= 0) break
                            writeChunk(buffer, 0, bytesRead)
                            bytesWritten += bytesRead
                            onProgress?.invoke(bytesWritten, contentLength)
                        }
                    }
                channel.closedCause?.let { throw it }
                if (written != bytesWritten) {
                    throw IllegalStateException(
                        "Incomplete write: expected $bytesWritten bytes, wrote $written",
                    )
                }
                if (contentLength != null && contentLength > 0L && bytesWritten < contentLength) {
                    throw IllegalStateException(
                        "Incomplete audio stream: received $bytesWritten of $contentLength bytes",
                    )
                }
                bytesWritten
            }

    private fun isCachedAndValid(existing: OfflineTrack?): Boolean {
        val path = existing?.localFilePath ?: return false
        return existing.downloadStatus == DownloadStatus.COMPLETED &&
            PlatformFileSystem.fileExists(path) &&
            PlatformFileSystem.fileSize(path) > MIN_VALID_AUDIO_BYTES
    }

    private suspend fun resolveLocalArtwork(track: Track): Track {
        val rawUrl = extractArtworkUrl(track)
        if (rawUrl == null || rawUrl.startsWith("file:") || rawUrl.startsWith("content:")) {
            return track
        }

        val artworksDir = "$configDirPath/artworks"
        PlatformFileSystem.makeDirs(artworksDir)
        val artPath = "$artworksDir/art_${track.id.hashCode()}.jpg"

        val localUri =
            if (PlatformFileSystem.fileExists(artPath) && PlatformFileSystem.fileSize(artPath) > 0L) {
                PlatformFileSystem.toFileUri(artPath)
            } else {
                fetchAndSaveArtwork(httpClient, rawUrl, artPath)
            }

        return if (localUri != null) track.copy(artworkUrl = localUri) else track
    }

    override suspend fun downloadTracks(
        tracks: List<Track>,
        customPath: String?,
    ) {
        scope.launch {
            for (track in tracks) {
                downloadTrack(track, customPath)
            }
        }
    }

    override suspend fun cancelDownload(trackId: String) {
        downloadJobs[trackId]?.cancel()
        downloadJobs.remove(trackId)
        _activeDownloads.update { it - trackId }
        val offlineTrack = offlineRepository.getOfflineTrack(trackId)
        val path = offlineTrack?.localFilePath
        if (offlineTrack != null && offlineTrack.downloadStatus == DownloadStatus.DOWNLOADING) {
            offlineRepository.removeOfflineTrack(trackId)
            if (path != null) {
                PlatformFileSystem.deleteFile(path)
            }
        }
    }

    override suspend fun deleteDownload(trackId: String) {
        cancelDownload(trackId)
        offlineRepository.removeOfflineTrack(trackId)

        val artPath = "$configDirPath/artworks/art_${trackId.hashCode()}.jpg"
        if (PlatformFileSystem.fileExists(artPath)) {
            PlatformFileSystem.deleteFile(artPath)
        }
    }

    override suspend fun isDownloaded(trackId: String): Boolean {
        val track = offlineRepository.getOfflineTrack(trackId)
        val path = track?.localFilePath
        val isManualCompleted =
            track?.downloadStatus == DownloadStatus.COMPLETED &&
                track.downloadType == DownloadType.MANUAL
        return isManualCompleted &&
            path != null &&
            PlatformFileSystem.fileExists(path) &&
            PlatformFileSystem.fileSize(path) > MIN_VALID_AUDIO_BYTES
    }

    companion object {
        const val MAX_AUTO_CACHE_DURATION_MS = 45 * 60 * 1000L
        private const val STREAM_BUFFER_SIZE = 64 * 1024
        private const val MIN_VALID_AUDIO_BYTES = 64 * 1024L
        private const val DOWNLOAD_REQUEST_TIMEOUT_MS = 10 * 60 * 1000L
        private const val DOWNLOAD_SOCKET_TIMEOUT_MS = 30_000L
    }
}

private const val BROWSER_USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

private fun HttpRequestBuilder.applyStreamHeaders(streamUrl: String) {
    header(HttpHeaders.Accept, "*/*")
    if (!streamUrl.contains("googlevideo.com")) {
        header(HttpHeaders.UserAgent, BROWSER_USER_AGENT)
        return
    }
    val client =
        streamUrl
            .substringAfter("?", "")
            .split("&")
            .map { it.split("=", limit = 2) }
            .firstOrNull { it.size == 2 && it[0] == "c" }
            ?.get(1)
            .orEmpty()
    header(HttpHeaders.UserAgent, youTubeClientUserAgent(client))
    val origin =
        if (client == "ANDROID_MUSIC") "https://music.youtube.com" else "https://www.youtube.com"
    header(HttpHeaders.Referrer, "$origin/")
}

private fun youTubeClientUserAgent(client: String): String =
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
        else -> BROWSER_USER_AGENT
    }

private fun extractArtworkUrl(track: Track): String? {
    val existing = track.artworkUrl?.takeIf { it.isNotBlank() }
    if (existing != null) return existing

    val videoId =
        track.sourceId?.takeIf { it.isNotBlank() }
            ?: if (track.id.startsWith("piped:")) track.id.removePrefix("piped:") else null

    return videoId?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" }
}

private suspend fun fetchAndSaveArtwork(
    httpClient: HttpClient,
    url: String,
    targetPath: String,
): String? =
    try {
        val response =
            httpClient.get(url) {
                header(
                    HttpHeaders.UserAgent,
                    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                        "(KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
                )
            }

        if (response.status.isSuccess()) {
            val bytes: ByteArray = response.body()
            if (bytes.isNotEmpty()) {
                PlatformFileSystem.writeBytes(targetPath, bytes)
                PlatformFileSystem.toFileUri(targetPath)
            } else {
                null
            }
        } else {
            null
        }
    } catch (_: Exception) {
        null
    }
