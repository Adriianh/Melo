package com.github.adriianh.data.provider.audio

import android.content.Context
import com.github.adriianh.innertube.models.YouTubeClient
import com.github.adriianh.innertube.models.response.PlayerResponse
import com.github.adriianh.innertube.utils.AndroidEjsStreamDelegate
import com.github.adriianh.innertube.utils.YouTubeStreamUtils
import com.github.adriianh.ytdlpipe.AndroidEjsV8Solver
import io.ktor.http.URLBuilder
import io.ktor.http.parseQueryString
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

/**
 * Android lifecycle facade mirroring Desktop's `StreamSolverLifecycle`: wires
 * the persistent V8 EJS solver into `YouTubeStreamUtils` and prewarms it at startup.
 */
object StreamSolverLifecycle {
    @Volatile
    private var solver: AndroidEjsChallengeSolver? = null

    fun register(context: Context) {
        val instance =
            solver ?: synchronized(this) {
                solver ?: AndroidEjsChallengeSolver(context.applicationContext).also { solver = it }
            }
        YouTubeStreamUtils.androidEjsDelegate = instance
    }

    fun prewarm() {
        YouTubeStreamUtils.prewarm()
    }
}

/**
 * Persistent Android EJS solver backed by [AndroidEjsV8Solver] (`JavaScriptSandbox` V8).
 * Caches `yt-dlp/ejs` 0.9.0 assets, player metadata (`sts`), and `preprocessed_<playerId>.js`
 * in `filesDir/ejs_cache` so per-track deobfuscation runs in ~1-5 ms without Chaquopy/yt-dlp.
 */
internal class AndroidEjsChallengeSolver(
    context: Context,
) : AndroidEjsStreamDelegate {
    private val appContext = context.applicationContext
    private val cacheDir = File(appContext.filesDir, "ejs_cache").apply { mkdirs() }
    private val v8Solver = AndroidEjsV8Solver(appContext)
    private val lock = Any()

    @Volatile
    private var cachedMeta: AndroidPlayerMeta? = null

    override fun isAvailable(): Boolean = v8Solver.isSupported()

    override fun getSignatureTimestamp(): Result<Int> =
        runCatching {
            ensurePlayerMeta().sts
        }

    override fun prewarm() {
        runCatching {
            if (!isAvailable()) return
            val meta = ensurePlayerMeta()
            synchronized(lock) {
                ensureIsolateReadyLocked(meta)
            }
        }
    }

    override fun getStreamUrl(format: PlayerResponse.StreamingData.Format): Result<String> =
        runCatching {
            val extracted = extractAndroidChallenge(format)
            if (extracted.sig == null && extracted.nParam == null) {
                return@runCatching extracted.rawUrl
            }
            check(isAvailable()) { "Android JavaScriptSandbox V8 is not supported" }

            val meta = ensurePlayerMeta()
            val solved =
                synchronized(lock) {
                    solveWithRetryLocked(meta, extracted.sig, extracted.nParam)
                }
            applyAndroidSolvedChallenge(extracted, solved)
        }

    private fun solveWithRetryLocked(
        meta: AndroidPlayerMeta,
        sig: String?,
        nParam: String?,
    ): AndroidEjsV8Solver.SolveResult {
        ensureIsolateReadyLocked(meta)
        val first = runCatching { v8Solver.solve(sig, nParam) }
        if (first.isSuccess) return first.getOrThrow()

        // Isolate/sandbox may have been reclaimed by Android in the background; reload once.
        ensureIsolateReadyLocked(meta)
        return v8Solver.solve(sig, nParam)
    }

    private fun ensureIsolateReadyLocked(meta: AndroidPlayerMeta) {
        if (v8Solver.isPlayerLoaded(meta.playerId)) return

        val preprocessedFile = File(cacheDir, "preprocessed_${meta.playerId}.js")
        if (preprocessedFile.isFile && preprocessedFile.length() > 10_000L) {
            val loaded =
                runCatching {
                    v8Solver.loadPreprocessedPlayer(
                        meta.playerId,
                        preprocessedFile.readText(StandardCharsets.UTF_8),
                    )
                }.getOrDefault(false)
            if (loaded) return
            preprocessedFile.delete()
        }

        val (libFile, coreFile) = ensureAndroidSolverAssets(cacheDir)
        val baseJsFile = ensureAndroidBaseJsFile(cacheDir, meta)
        val preprocessed =
            v8Solver.preprocessPlayer(
                libFile.readText(StandardCharsets.UTF_8),
                coreFile.readText(StandardCharsets.UTF_8),
                baseJsFile.readText(StandardCharsets.UTF_8),
            )
        preprocessedFile.writeText(preprocessed, StandardCharsets.UTF_8)
        check(v8Solver.loadPreprocessedPlayer(meta.playerId, preprocessed)) {
            "V8 solver could not load preprocessed player ${meta.playerId}"
        }
    }

    private fun ensurePlayerMeta(): AndroidPlayerMeta {
        val now = System.currentTimeMillis()
        val cached = cachedMeta?.takeIf { now - it.fetchedAtMs < ANDROID_PLAYER_META_TTL_MS }
        if (cached != null) return cached

        val resolved = readAndroidDiskMeta(cacheDir, now) ?: fetchAndroidFreshMeta(cacheDir, now)
        cachedMeta = resolved
        return resolved
    }
}

private const val ANDROID_EJS_VERSION = "0.9.0"
private const val ANDROID_LIB_URL =
    "https://github.com/yt-dlp/ejs/releases/download/$ANDROID_EJS_VERSION/yt.solver.lib.min.js"
private const val ANDROID_CORE_URL =
    "https://github.com/yt-dlp/ejs/releases/download/$ANDROID_EJS_VERSION/yt.solver.core.min.js"
private const val ANDROID_PLAYER_META_TTL_MS = 6 * 60 * 60 * 1000L
private const val HTTP_CONNECT_TIMEOUT_MS = 10_000
private const val HTTP_READ_TIMEOUT_MS = 15_000

private val ANDROID_JS_URL_REGEX = Regex(""""jsUrl":"([^"]+)"""")
private val ANDROID_PLAYER_ID_REGEX = Regex("""/s/player/([a-zA-Z0-9_-]+)/""")
private val ANDROID_STS_REGEX = Regex("""signatureTimestamp:(\d+)""")

private val androidEjsJson =
    Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

private data class AndroidRawChallenge(
    val rawUrl: String,
    val sig: String?,
    val sigParam: String,
    val nParam: String?,
)

@Serializable
private data class AndroidPlayerMeta(
    val playerId: String,
    val jsUrl: String,
    val sts: Int,
    val fetchedAtMs: Long,
)

private fun extractAndroidChallenge(format: PlayerResponse.StreamingData.Format): AndroidRawChallenge {
    val directUrl = format.url
    if (!directUrl.isNullOrBlank()) {
        val nParam = URLBuilder(directUrl).parameters["n"]
        return AndroidRawChallenge(rawUrl = directUrl, sig = null, sigParam = "sig", nParam = nParam)
    }
    val cipher =
        format.signatureCipher
            ?: error("Format has neither url nor signatureCipher")
    val params = parseQueryString(cipher)
    val rawUrl = params["url"] ?: error("Could not parse cipher url")
    val sig = params["s"] ?: error("Could not parse cipher signature")
    val sigParam = params["sp"] ?: "sig"
    val nParam = URLBuilder(rawUrl).parameters["n"]
    return AndroidRawChallenge(rawUrl = rawUrl, sig = sig, sigParam = sigParam, nParam = nParam)
}

private fun applyAndroidSolvedChallenge(
    extracted: AndroidRawChallenge,
    solved: AndroidEjsV8Solver.SolveResult,
): String {
    val builder = URLBuilder(extracted.rawUrl)
    if (extracted.sig != null) {
        val decryptedSig =
            solved.sig?.takeIf { it.isNotBlank() }
                ?: error("Android V8 EJS solver did not return decrypted signature")
        builder.parameters[extracted.sigParam] = decryptedSig
    }
    if (extracted.nParam != null) {
        val decryptedN =
            solved.n?.takeIf { it.isNotBlank() }
                ?: error("Android V8 EJS solver did not return decrypted n parameter")
        builder.parameters["n"] = decryptedN
    }
    return builder.buildString()
}

private fun readAndroidDiskMeta(
    cacheDir: File,
    now: Long,
): AndroidPlayerMeta? {
    val metaFile = File(cacheDir, "player_meta.json")
    if (!metaFile.isFile) return null
    return runCatching {
        val diskMeta = androidEjsJson.decodeFromString(AndroidPlayerMeta.serializer(), metaFile.readText())
        diskMeta.takeIf { now - it.fetchedAtMs < ANDROID_PLAYER_META_TTL_MS && it.sts > 0 }
    }.getOrNull()
}

private fun fetchAndroidFreshMeta(
    cacheDir: File,
    now: Long,
): AndroidPlayerMeta {
    val html = fetchAndroidText("https://music.youtube.com/")
    val jsPath =
        ANDROID_JS_URL_REGEX.find(html)?.groupValues?.get(1)
            ?: error("Could not locate YouTube player jsUrl")
    val playerId =
        ANDROID_PLAYER_ID_REGEX.find(jsPath)?.groupValues?.get(1)
            ?: jsPath.hashCode().toUInt().toString(16)
    val fullJsUrl =
        if (jsPath.startsWith("http")) jsPath else "https://music.youtube.com$jsPath"

    val baseJsFile = File(cacheDir, "base_$playerId.js")
    val baseJs =
        if (baseJsFile.isFile && baseJsFile.length() > 100_000L) {
            baseJsFile.readText(StandardCharsets.UTF_8)
        } else {
            fetchAndroidText(fullJsUrl).also { baseJsFile.writeText(it, StandardCharsets.UTF_8) }
        }

    val sts =
        ANDROID_STS_REGEX
            .find(baseJs)
            ?.groupValues
            ?.get(1)
            ?.toIntOrNull()
            ?: error("Could not extract signatureTimestamp from base.js")

    val meta =
        AndroidPlayerMeta(
            playerId = playerId,
            jsUrl = fullJsUrl,
            sts = sts,
            fetchedAtMs = now,
        )
    runCatching {
        File(cacheDir, "player_meta.json").writeText(
            androidEjsJson.encodeToString(AndroidPlayerMeta.serializer(), meta),
            StandardCharsets.UTF_8,
        )
    }
    return meta
}

private fun ensureAndroidBaseJsFile(
    cacheDir: File,
    meta: AndroidPlayerMeta,
): File {
    val file = File(cacheDir, "base_${meta.playerId}.js")
    if (!file.isFile || file.length() < 100_000L) {
        file.writeText(fetchAndroidText(meta.jsUrl), StandardCharsets.UTF_8)
    }
    return file
}

private fun ensureAndroidSolverAssets(cacheDir: File): Pair<File, File> {
    val libFile = File(cacheDir, "yt.solver.lib.$ANDROID_EJS_VERSION.min.js")
    val coreFile = File(cacheDir, "yt.solver.core.$ANDROID_EJS_VERSION.min.js")
    if (!libFile.isFile || libFile.length() < 50_000L) {
        libFile.writeText(fetchAndroidText(ANDROID_LIB_URL), StandardCharsets.UTF_8)
    }
    if (!coreFile.isFile || coreFile.length() < 5_000L) {
        coreFile.writeText(fetchAndroidText(ANDROID_CORE_URL), StandardCharsets.UTF_8)
    }
    return libFile to coreFile
}

private fun fetchAndroidText(urlString: String): String {
    val connection = (URL(urlString).openConnection() as HttpURLConnection)
    return try {
        connection.connectTimeout = HTTP_CONNECT_TIMEOUT_MS
        connection.readTimeout = HTTP_READ_TIMEOUT_MS
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("User-Agent", YouTubeClient.USER_AGENT_WEB)
        val status = connection.responseCode
        check(status in 200..299) { "HTTP $status fetching $urlString" }
        connection.inputStream.bufferedReader(StandardCharsets.UTF_8).use { it.readText() }
    } finally {
        connection.disconnect()
    }
}
