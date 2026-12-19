package com.github.adriianh.data.provider.audio

import com.github.adriianh.core.domain.model.AudioQuality
import com.github.adriianh.core.domain.model.Settings
import com.github.adriianh.core.domain.provider.AgeRestrictedException
import com.github.adriianh.core.domain.provider.AudioProvider
import com.github.adriianh.core.domain.repository.SettingsRepository
import com.github.adriianh.core.platform.PlatformFileSystem
import com.github.adriianh.core.util.MeloDispatchers
import com.github.adriianh.core.util.retryWithBackoff
import com.github.adriianh.innertube.YouTube
import com.github.adriianh.innertube.models.SongItem
import com.github.adriianh.innertube.models.YouTubeClient
import com.github.adriianh.innertube.models.response.PlayerResponse
import com.github.adriianh.innertube.pages.getNewPipeStreamUrls
import com.github.adriianh.innertube.utils.YouTubeStreamUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlin.concurrent.Volatile
import kotlin.math.abs
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

class InnerTubeAudioProvider(
    private val configDirPath: String? = null,
    private val fallback: AudioProvider? = null,
    private val settingsRepository: SettingsRepository? = null,
    private val ageGateProvider: AudioProvider? = null,
) : AudioProvider {
    companion object {
        private var cachedSignatureTimestamp: Int? = null
        private var stsLastFetchedMs: Long = 0
        private const val STS_CACHE_DURATION_MS = 6 * 60 * 60 * 1000L
        private const val CLIENT_COOLDOWN_MS = 5 * 60 * 1000L
        private val stsMutex = Mutex()

        private val CLIENTS_TO_TRY =
            listOf(
                YouTubeClient.ANDROID_VR_NO_AUTH,
                YouTubeClient.WEB_REMIX,
                YouTubeClient.VISIONOS,
                YouTubeClient.IOS,
            )
    }

    private val resolvedUrlCache = mutableMapOf<String, Pair<String, Long>>()
    private val sourceIdCache = mutableMapOf<String, String>()
    private val clientCooldownUntil = mutableMapOf<String, Long>()
    private val mutex = Mutex()

    @Volatile
    private var preferredClientName: String? = null

    override suspend fun getSourceId(
        artist: String,
        title: String,
        durationMs: Long,
    ): String? =
        withContext(MeloDispatchers.IO) {
            val cacheKey = "$artist$title$durationMs"
            mutex.withLock { sourceIdCache[cacheKey]?.let { return@withContext it } }
            try {
                val query = "$artist - $title"
                val firstItem =
                    retryWithBackoff(maxRetries = 1, initialDelayMs = 200L) {
                        val response =
                            YouTube.search(
                                query,
                                YouTube.SearchFilter.FILTER_SONG,
                                authenticate = false,
                            )
                        val result = response.getOrNull()
                        result
                            ?.items
                            ?.filterIsInstance<SongItem>()
                            ?.firstOrNull()
                            ?.id
                    }
                if (firstItem != null) {
                    mutex.withLock { sourceIdCache[cacheKey] = firstItem }
                    firstItem
                } else {
                    fallback?.getSourceId(artist, title, durationMs)
                }
            } catch (_: Exception) {
                fallback?.getSourceId(artist, title, durationMs)
            }
        }

    override suspend fun invalidateStreamUrl(sourceId: String) {
        mutex.withLock {
            resolvedUrlCache.remove(sourceId)
        }
        fallback?.invalidateStreamUrl(sourceId)
        ageGateProvider?.invalidateStreamUrl(sourceId)
    }

    override suspend fun getStreamUrl(sourceId: String): String? {
        val now = Clock.System.now().toEpochMilliseconds()
        mutex.withLock {
            resolvedUrlCache[sourceId]?.let { (url, expiry) ->
                if (now < expiry) return url
                resolvedUrlCache.remove(sourceId)
            }
        }
        return withContext(MeloDispatchers.IO) {
            coroutineScope {
                resolveStreamUrl(sourceId)
            }
        }
    }

    private suspend fun CoroutineScope.resolveStreamUrl(sourceId: String): String? {
        val settings = settingsRepository?.getSettings() ?: Settings()
        val targetQuality = if (settings.dataSaver) AudioQuality.LOW else settings.audioQuality

        var resolvedUrl: String? = null
        var rqhFallbackUrl: String? = null
        var ageRestricted = false
        var loginGated = false
        var ageGateDeferred: Deferred<String?>? = null
        val baseClients =
            if (YouTube.cookie != null) {
                listOf(
                    YouTubeClient.WEB_REMIX,
                    YouTubeClient.VISIONOS,
                    YouTubeClient.ANDROID_VR_NO_AUTH,
                    YouTubeClient.IOS,
                    YouTubeClient.TVHTML5,
                    YouTubeClient.ANDROID_MUSIC,
                    YouTubeClient.WEB.copy(
                        loginSupported = true,
                        apiUrl = YouTubeClient.API_URL_YOUTUBE,
                        origin = YouTubeClient.ORIGIN_YOUTUBE,
                    ),
                )
            } else {
                CLIENTS_TO_TRY
            }
        val preferred = preferredClientName
        val nowMs = Clock.System.now().toEpochMilliseconds()
        val orderedClients =
            if (preferred != null) {
                baseClients.sortedBy { if (it.clientName == preferred) 0 else 1 }
            } else {
                baseClients
            }
        val activeClients =
            mutex.withLock {
                orderedClients.filter { client ->
                    val until = clientCooldownUntil[client.clientName] ?: 0L
                    nowMs >= until
                }
            }
        val clientsToTry = activeClients.ifEmpty { orderedClients }
        for (client in clientsToTry) {
            if (client.loginRequired && YouTube.cookie == null) continue
            try {
                if (client.clientName == YouTubeClient.VISIONOS.clientName && YouTube.visitorData.isNullOrBlank()) {
                    withTimeoutOrNull(3000L) {
                        YouTube.visitorData().getOrNull()?.let { YouTube.visitorData = it }
                    }
                }
                val sts = if (client.useSignatureTimestamp) getSts(sourceId) else null
                val resp =
                    withTimeoutOrNull(6000L) {
                        YouTube.player(sourceId, null, client, sts).getOrNull()
                    }
                val playability = resp?.playabilityStatus
                // AGE_CHECK_REQUIRED is unambiguous, so its yt-dlp fallback can
                // start in parallel with the remaining clients. LOGIN_REQUIRED is
                // also what YouTube returns for bot checks ("Please sign in"),
                // but it is common on playable tracks, so it is only resolved
                // through the age-gate provider after the cheap clients fail.
                when (playability?.status) {
                    "AGE_CHECK_REQUIRED" -> {
                        ageRestricted = true
                        if (ageGateDeferred == null && ageGateProvider != null) {
                            ageGateDeferred =
                                async {
                                    ageGateProvider.getAgeRestrictedStreamUrl(sourceId)
                                }
                        }
                    }

                    "LOGIN_REQUIRED" -> loginGated = true
                }
                if (playability?.status != "OK") {
                    if (playability?.status != "AGE_CHECK_REQUIRED") {
                        setClientCooldown(client.clientName, blocked = true)
                    }
                    continue
                }
                val adaptiveUrl =
                    resolveAdaptiveUrl(
                        response = resp,
                        targetQuality = targetQuality,
                        sourceId = sourceId,
                        onDeobfError = ::invalidateStsCache,
                        onRqhCandidate = { rqhUrl ->
                            if (rqhFallbackUrl == null) rqhFallbackUrl = rqhUrl
                        },
                    )
                val candidateUrl =
                    adaptiveUrl
                        ?: resolveMuxedUrl(resp, sourceId)
                        ?: resolveHlsAudioUrl(resp, client)
                if (!candidateUrl.isNullOrEmpty()) {
                    resolvedUrl = candidateUrl
                    if (client.clientName != YouTubeClient.VISIONOS.clientName) {
                        preferredClientName = client.clientName
                    }
                    setClientCooldown(client.clientName, blocked = false)
                    ageGateDeferred?.cancel()
                    break
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                setClientCooldown(client.clientName, blocked = true)
            }
        }
        if (resolvedUrl.isNullOrEmpty() && !ageRestricted) {
            val streams =
                try {
                    retryWithBackoff(maxRetries = 1, initialDelayMs = 300L) {
                        getNewPipeStreamUrls(sourceId)
                    }
                } catch (e: Exception) {
                    if (e.message?.contains("age", ignoreCase = true) == true ||
                        e.message?.contains("restricted", ignoreCase = true) == true
                    ) {
                        ageRestricted = true
                    }
                    emptyList()
                }

            val playableStreams = streams.filterNot { (_, url) -> url.contains("rqh=1") }
            val preferredItags =
                when (targetQuality) {
                    AudioQuality.LOW -> listOf(249, 250, 139, 140, 251)
                    AudioQuality.MEDIUM -> listOf(140, 250, 251, 139, 249)
                    AudioQuality.HIGH, AudioQuality.AUTO -> listOf(140, 141, 251, 250, 139)
                }
            resolvedUrl =
                preferredItags
                    .firstNotNullOfOrNull { itag -> playableStreams.firstOrNull { it.first == itag }?.second }
                    ?: playableStreams.firstOrNull()?.second
            if (resolvedUrl.isNullOrEmpty() && rqhFallbackUrl == null) {
                rqhFallbackUrl =
                    preferredItags
                        .firstNotNullOfOrNull { itag -> streams.firstOrNull { it.first == itag }?.second }
                        ?: streams.firstOrNull()?.second
            }
            if (!resolvedUrl.isNullOrEmpty()) {
                ageGateDeferred?.cancel()
            }
        }
        if (resolvedUrl.isNullOrEmpty() && !ageRestricted) {
            ageGateDeferred?.cancel()
            resolvedUrl = resolveFallbackUrl(sourceId)
        }
        if (resolvedUrl.isNullOrEmpty() && (ageRestricted || loginGated)) {
            val ageGateUrl = resolveAgeGateUrl(sourceId, ageGateDeferred)
            if (!ageGateUrl.isNullOrEmpty()) {
                val ageGateExpiry =
                    extractExpiry(ageGateUrl)
                        ?: (Clock.System.now().toEpochMilliseconds() + 5 * 60 * 1000L)
                mutex.withLock {
                    resolvedUrlCache[sourceId] = ageGateUrl to ageGateExpiry
                }
                return ageGateUrl
            }
        }
        if (resolvedUrl.isNullOrEmpty() && ageRestricted) {
            ageGateDeferred?.cancel()
            resolvedUrl = resolveFallbackUrl(sourceId)
        }
        if (resolvedUrl.isNullOrEmpty() && !ageRestricted && !rqhFallbackUrl.isNullOrEmpty()) {
            resolvedUrl = rqhFallbackUrl
        }
        if (resolvedUrl.isNullOrEmpty()) {
            // Only surface the sign-in gate when there are credentials to try;
            // otherwise a logged-out bot check should stay retryable.
            if (ageRestricted || (loginGated && YouTube.cookie != null)) {
                throw AgeRestrictedException(sourceId)
            }
            return null
        }
        val expiry =
            extractExpiry(resolvedUrl) ?: (
                Clock.System
                    .now()
                    .toEpochMilliseconds() + 5 * 60 * 1000L
            )
        mutex.withLock {
            resolvedUrlCache[sourceId] = resolvedUrl to expiry
        }
        return resolvedUrl
    }

    private suspend fun resolveFallbackUrl(sourceId: String): String? =
        try {
            fallback?.getStreamUrl(sourceId)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

    private suspend fun resolveAgeGateUrl(
        sourceId: String,
        ageGateDeferred: Deferred<String?>?,
    ): String? =
        try {
            ageGateDeferred?.await()
                ?: ageGateProvider?.getAgeRestrictedStreamUrl(sourceId)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

    private suspend fun getSts(sourceId: String): Int? {
        val nowMs = Clock.System.now().toEpochMilliseconds()
        return stsMutex.withLock {
            if (cachedSignatureTimestamp != null && (nowMs - stsLastFetchedMs) < STS_CACHE_DURATION_MS) {
                return@withLock cachedSignatureTimestamp
            }
            val stsFile = configDirPath?.let { "$it/sts.txt" }
            stsFile?.let { path ->
                try {
                    PlatformFileSystem.readText(path)?.let { content ->
                        val parts = content.split("|")
                        if (parts.size == 2) {
                            val sts = parts[0].toIntOrNull()
                            val time = parts[1].toLongOrNull()
                            if (sts != null && time != null && (nowMs - time) < STS_CACHE_DURATION_MS) {
                                cachedSignatureTimestamp = sts
                                stsLastFetchedMs = time
                                return@withLock sts
                            }
                        }
                    }
                } catch (_: Exception) {
                }
            }
            val sts =
                withTimeoutOrNull(6000L) {
                    YouTubeStreamUtils.getSignatureTimestamp(sourceId).getOrNull()
                }
            if (sts != null) {
                cachedSignatureTimestamp = sts
                stsLastFetchedMs = nowMs
                stsFile?.let { path ->
                    try {
                        PlatformFileSystem.writeText(path, "$sts|$nowMs")
                    } catch (_: Exception) {
                    }
                }
            }
            sts
        }
    }

    private suspend fun invalidateStsCache() {
        stsMutex.withLock {
            cachedSignatureTimestamp = null
            stsLastFetchedMs = 0
            configDirPath?.let { path ->
                try {
                    PlatformFileSystem.writeText("$path/sts.txt", "")
                } catch (_: Exception) {
                }
            }
        }
    }

    private suspend fun setClientCooldown(
        clientName: String,
        blocked: Boolean,
    ) {
        mutex.withLock {
            if (blocked) {
                clientCooldownUntil[clientName] =
                    Clock.System.now().toEpochMilliseconds() + CLIENT_COOLDOWN_MS
            } else {
                clientCooldownUntil.remove(clientName)
            }
        }
    }

    override suspend fun downloadAudio(
        source: String,
        destination: String,
        format: String,
        quality: String,
        embedMetadata: Boolean,
    ): String? = fallback?.downloadAudio(source, destination, format, quality, embedMetadata)
}

private suspend fun <T> withTimeoutOrNull(
    timeoutMs: Long,
    block: suspend () -> T,
): T? =
    try {
        withTimeout(timeoutMs.milliseconds) { block() }
    } catch (_: TimeoutCancellationException) {
        null
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

private suspend fun resolveAdaptiveUrl(
    response: PlayerResponse,
    targetQuality: AudioQuality,
    sourceId: String,
    onDeobfError: suspend () -> Unit,
    onRqhCandidate: (String) -> Unit,
): String? {
    val fmt = findAudioFormat(response, targetQuality)
    val url =
        fmt?.let { format ->
            val urlResult = YouTubeStreamUtils.getStreamUrl(format, sourceId)
            urlResult.exceptionOrNull()?.let { e ->
                if (e.message?.contains("deobfuscat", ignoreCase = true) == true ||
                    e.message?.contains("parse", ignoreCase = true) == true
                ) {
                    onDeobfError()
                }
            }
            urlResult.getOrNull()?.takeIf { it.isNotEmpty() }
        }
    return when {
        url == null -> null
        url.contains("rqh=1") -> {
            onRqhCandidate(url)
            null
        }
        else -> url
    }
}

private fun resolveMuxedUrl(
    response: PlayerResponse,
    sourceId: String,
): String? {
    // When adaptive audio streams are gated by PO Token (rqh=1 -> HTTP 403),
    // progressive muxed formats (e.g. itag=18 on WEB_REMIX) remain directly
    // playable (HTTP 200) once signature/n-param are solved via EJS.
    val muxFmt = findMuxedAudioFormat(response) ?: return null
    return YouTubeStreamUtils.getStreamUrl(muxFmt, sourceId).getOrNull()
}

private suspend fun resolveHlsAudioUrl(
    response: PlayerResponse,
    client: YouTubeClient,
): String? {
    val manifestUrl = response.streamingData?.hlsManifestUrl?.takeIf { it.isNotBlank() } ?: return null
    return withTimeoutOrNull(4000L) {
        YouTube.hlsAudioPlaylistUrl(manifestUrl, client).getOrNull()
    }
}

private fun findMuxedAudioFormat(response: PlayerResponse): PlayerResponse.StreamingData.Format? {
    val muxed =
        (response.streamingData?.formats ?: emptyList())
            .filter { format ->
                val hasSource = !format.url.isNullOrBlank() || !format.signatureCipher.isNullOrBlank()
                hasSource && format.audioTrack?.isAutoDubbed != true && isHealthyMuxedFormat(format)
            }
    if (muxed.isEmpty()) return null
    return muxed.firstOrNull { it.itag == 18 } ?: muxed.maxByOrNull { it.bitrate ?: 0 }
}

private fun isHealthyMuxedFormat(format: PlayerResponse.StreamingData.Format): Boolean {
    val bitrate = format.bitrate
    if (bitrate != null && bitrate < MIN_VALID_MUXED_BITRATE) return false
    val contentLength = format.contentLength
    val durationMs = format.approxDurationMs?.toLongOrNull()
    val sizeTooSmall =
        contentLength != null &&
            durationMs != null &&
            durationMs >= MIN_DURATION_FOR_SIZE_CHECK_MS &&
            contentLength < (durationMs / 1000L) * MIN_VALID_MUXED_BYTES_PER_SEC
    return !sizeTooSmall
}

private const val MIN_VALID_MUXED_BITRATE = 32_000
private const val MIN_VALID_MUXED_BYTES_PER_SEC = 3_000L
private const val MIN_DURATION_FOR_SIZE_CHECK_MS = 30_000L

private fun findAudioFormat(
    response: PlayerResponse,
    targetQuality: AudioQuality,
): PlayerResponse.StreamingData.Format? {
    val audioFormats =
        (response.streamingData?.adaptiveFormats ?: emptyList())
            .filter {
                (it.mimeType ?: "").startsWith("audio/") && it.audioTrack?.isAutoDubbed != true
            }
    if (audioFormats.isEmpty()) return null
    return when (targetQuality) {
        AudioQuality.LOW -> audioFormats.minByOrNull { it.bitrate ?: 0 }
        AudioQuality.MEDIUM -> audioFormats.minByOrNull { abs((it.bitrate ?: 0) - 128000) }
        AudioQuality.HIGH, AudioQuality.AUTO ->
            audioFormats.maxByOrNull {
                (it.bitrate ?: 0) + (if (it.mimeType?.contains("webm") == true) 10240 else 0)
            }
    }
}

private fun extractExpiry(url: String): Long? =
    Regex("""[?&]expire=(\d+)""")
        .find(url)
        ?.groupValues
        ?.get(1)
        ?.toLongOrNull()
        ?.let { (it - 5 * 60) * 1000L }
