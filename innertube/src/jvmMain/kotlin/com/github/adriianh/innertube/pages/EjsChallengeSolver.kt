package com.github.adriianh.innertube.pages

import com.github.adriianh.innertube.models.YouTubeClient
import com.github.adriianh.innertube.models.response.PlayerResponse
import com.github.adriianh.innertube.sharedOkHttpClient
import io.ktor.http.URLBuilder
import io.ktor.http.parseQueryString
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException

/**
 * Persistent JVM challenge solver backed by yt-dlp's EJS scripts (`yt-dlp/ejs`)
 * running inside a long-lived JS JIT worker (`node`, `bun`, or `deno`).
 *
 * Preprocesses YouTube's `base.js` player script once per player version (and
 * caches the preprocessed output on disk), keeping the compiled `sig` and `n`
 * solver functions warm in memory so per-track URL deobfuscation takes ~1-5 ms.
 */
object EjsChallengeSolver {
    private val workerLock = Any()
    private val workerSession = EjsWorkerSession()

    @Volatile
    private var runtimeResolved = false

    @Volatile
    private var detectedRuntime: JsRuntime? = null

    @Volatile
    private var cachedMeta: PlayerMeta? = null

    init {
        runCatching {
            Runtime.getRuntime().addShutdownHook(Thread { shutdown() })
        }
    }

    fun isAvailable(): Boolean = resolveRuntime() != null

    /**
     * Fetches the current YouTube Music player metadata (including the real
     * `signatureTimestamp` from `base.js`), cached in memory and on disk.
     */
    fun getSignatureTimestamp(): Result<Int> =
        runCatching {
            ensurePlayerMeta().sts
        }

    /**
     * Pre-fetches the EJS scripts + player `base.js`, starts the persistent JS
     * worker, and compiles the `sig`/`n` solver functions in memory.
     */
    fun prewarm() {
        runCatching {
            val runtime = resolveRuntime() ?: return
            val meta = ensurePlayerMeta()
            synchronized(workerLock) {
                workerSession.ensureReady(runtime, meta)
            }
        }
    }

    /**
     * Deobfuscates a format's signature (`s`) and throttling parameter (`n`) using
     * the persistent EJS worker. Returns a playable stream URL or failure.
     */
    fun getStreamUrl(format: PlayerResponse.StreamingData.Format): Result<String> =
        runCatching {
            val extracted = extractRawChallenge(format)
            if (extracted.sig == null && extracted.nParam == null) {
                return@runCatching extracted.rawUrl
            }
            val runtime =
                resolveRuntime()
                    ?: error("No JIT JavaScript runtime available for EJS")
            val meta = ensurePlayerMeta()
            val solved =
                synchronized(workerLock) {
                    workerSession.solve(runtime, meta, extracted.sig, extracted.nParam)
                }
            applySolvedChallenge(extracted, solved)
        }

    fun invalidatePlayerCache() {
        synchronized(workerLock) {
            cachedMeta = null
            workerSession.clearLoadedPlayer()
            runCatching { File(ejsCacheDir, "player_meta.json").delete() }
        }
    }

    fun shutdown() {
        synchronized(workerLock) {
            workerSession.destroy()
        }
    }

    private fun ensurePlayerMeta(): PlayerMeta {
        val now = System.currentTimeMillis()
        val cached = cachedMeta?.takeIf { now - it.fetchedAtMs < PLAYER_META_TTL_MS }
        if (cached != null) return cached

        val resolved = readDiskPlayerMeta(now) ?: fetchFreshPlayerMeta(now)
        cachedMeta = resolved
        return resolved
    }

    private fun resolveRuntime(): JsRuntime? {
        if (!runtimeResolved) {
            synchronized(this) {
                if (!runtimeResolved) {
                    detectedRuntime = detectSystemJsRuntime()
                    runtimeResolved = true
                }
            }
        }
        return detectedRuntime
    }
}

private class EjsWorkerSession {
    private val readerExecutor =
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "Melo-EjsWorkerReader").apply { isDaemon = true }
        }

    private var process: Process? = null
    private var writer: BufferedWriter? = null
    private var reader: BufferedReader? = null
    private var loadedPlayerId: String? = null

    fun clearLoadedPlayer() {
        loadedPlayerId = null
    }

    fun solve(
        runtime: JsRuntime,
        meta: PlayerMeta,
        sig: String?,
        nParam: String?,
    ): WorkerResponse {
        ensureReady(runtime, meta)
        val request = WorkerRequest(cmd = "solve", s = sig, n = nParam)
        val firstAttempt = runCatching { sendRequest(request, SOLVE_TIMEOUT_MS) }
        if (firstAttempt.isSuccess && firstAttempt.getOrThrow().ok) {
            return firstAttempt.getOrThrow()
        }
        destroy()
        ensureReady(runtime, meta)
        val retry = sendRequest(request, SOLVE_TIMEOUT_MS)
        check(retry.ok) { retry.error ?: "EJS solve failed" }
        return retry
    }

    fun ensureReady(
        runtime: JsRuntime,
        meta: PlayerMeta,
    ) {
        val alive = process?.isAlive == true
        if (alive && loadedPlayerId == meta.playerId) return
        if (!alive) startProcess(runtime)

        val preprocessedFile = File(ejsCacheDir, "preprocessed_${meta.playerId}.js")
        if (tryLoadPreprocessed(preprocessedFile, meta.playerId)) return

        val (libFile, coreFile) = ensureSolverAssets()
        val baseJsFile = ensureBaseJsFile(meta)
        val preResp =
            sendRequest(
                WorkerRequest(
                    cmd = "preprocess",
                    libPath = libFile.absolutePath,
                    corePath = coreFile.absolutePath,
                    baseJsPath = baseJsFile.absolutePath,
                    outPath = preprocessedFile.absolutePath,
                ),
                PREPROCESS_TIMEOUT_MS,
            )
        check(preResp.ok && preResp.hasSig && preResp.hasN) {
            preResp.error ?: "EJS preprocess failed (hasSig=${preResp.hasSig}, hasN=${preResp.hasN})"
        }
        loadedPlayerId = meta.playerId
    }

    fun destroy() {
        runCatching { writer?.close() }
        runCatching { reader?.close() }
        process?.let { proc ->
            if (proc.isAlive) {
                proc.destroy()
                if (!proc.waitFor(500, TimeUnit.MILLISECONDS)) {
                    proc.destroyForcibly()
                }
            }
        }
        writer = null
        reader = null
        process = null
        loadedPlayerId = null
    }

    private fun tryLoadPreprocessed(
        preprocessedFile: File,
        playerId: String,
    ): Boolean {
        if (!preprocessedFile.isFile || preprocessedFile.length() <= 10_000L) return false
        val loadResp =
            sendRequest(
                WorkerRequest(cmd = "load_preprocessed", path = preprocessedFile.absolutePath),
                PREPROCESS_TIMEOUT_MS,
            )
        val loaded = loadResp.ok && loadResp.hasSig && loadResp.hasN
        if (loaded) {
            loadedPlayerId = playerId
        } else {
            preprocessedFile.delete()
        }
        return loaded
    }

    private fun startProcess(runtime: JsRuntime) {
        destroy()
        val workerFile = File(ejsCacheDir, WORKER_FILE_NAME)
        if (!workerFile.isFile || workerFile.readText(StandardCharsets.UTF_8) != WORKER_SCRIPT) {
            workerFile.writeText(WORKER_SCRIPT, StandardCharsets.UTF_8)
        }
        val proc =
            ProcessBuilder(buildWorkerCommand(runtime, workerFile, ejsCacheDir))
                .redirectErrorStream(false)
                .start()
        process = proc
        writer = BufferedWriter(OutputStreamWriter(proc.outputStream, StandardCharsets.UTF_8))
        reader = BufferedReader(InputStreamReader(proc.inputStream, StandardCharsets.UTF_8))
        Thread(
            { runCatching { proc.errorStream.bufferedReader().forEachLine { } } },
            "Melo-EjsWorkerStderr",
        ).apply { isDaemon = true }.start()
    }

    private fun sendRequest(
        request: WorkerRequest,
        timeoutMs: Long,
    ): WorkerResponse {
        val activeWriter = writer ?: error("EJS worker writer not initialized")
        val activeReader = reader ?: error("EJS worker reader not initialized")
        activeWriter.write(ejsJson.encodeToString(WorkerRequest.serializer(), request))
        activeWriter.newLine()
        activeWriter.flush()

        val future = readerExecutor.submit(Callable { activeReader.readLine() })
        val responseLine =
            try {
                future.get(timeoutMs, TimeUnit.MILLISECONDS)
            } catch (e: TimeoutException) {
                future.cancel(true)
                destroy()
                throw IllegalStateException("EJS worker timed out after ${timeoutMs}ms", e)
            } ?: run {
                destroy()
                error("EJS worker closed stdout unexpectedly")
            }

        return ejsJson.decodeFromString(WorkerResponse.serializer(), responseLine)
    }
}

private const val EJS_VERSION = "0.9.0"
private const val LIB_URL =
    "https://github.com/yt-dlp/ejs/releases/download/$EJS_VERSION/yt.solver.lib.min.js"
private const val CORE_URL =
    "https://github.com/yt-dlp/ejs/releases/download/$EJS_VERSION/yt.solver.core.min.js"
private const val PLAYER_META_TTL_MS = 6 * 60 * 60 * 1000L
private const val PROBE_TIMEOUT_SECONDS = 5L
private const val PREPROCESS_TIMEOUT_MS = 25_000L
private const val SOLVE_TIMEOUT_MS = 3_000L
private const val WORKER_FILE_NAME = "ejs_worker_v1.mjs"

private val JS_URL_REGEX = Regex(""""jsUrl":"([^"]+)"""")
private val PLAYER_ID_REGEX = Regex("""/s/player/([a-zA-Z0-9_-]+)/""")
private val STS_REGEX = Regex("""signatureTimestamp:(\d+)""")

private val ejsJson =
    Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

private val ejsHttpClient: OkHttpClient by lazy {
    sharedOkHttpClient
        .newBuilder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()
}

private val ejsCacheDir: File by lazy {
    val os =
        System
            .getProperty("os.name")
            .orEmpty()
            .lowercase()
    val baseDir =
        if (os.contains("win")) {
            File(System.getenv("APPDATA") ?: System.getProperty("user.home"), "Melo")
        } else {
            File(System.getProperty("user.home"), ".config/melo")
        }
    File(baseDir, "ejs_cache").apply { mkdirs() }
}

private enum class JsRuntimeKind { NODE, BUN, DENO }

private data class JsRuntime(
    val kind: JsRuntimeKind,
    val binary: String,
)

private data class RawChallenge(
    val rawUrl: String,
    val sig: String?,
    val sigParam: String,
    val nParam: String?,
)

@Serializable
private data class PlayerMeta(
    val playerId: String,
    val jsUrl: String,
    val sts: Int,
    val fetchedAtMs: Long,
)

@Serializable
private data class WorkerRequest(
    val cmd: String,
    val path: String? = null,
    val libPath: String? = null,
    val corePath: String? = null,
    val baseJsPath: String? = null,
    val outPath: String? = null,
    val s: String? = null,
    val n: String? = null,
)

@Serializable
private data class WorkerResponse(
    val ok: Boolean,
    val hasSig: Boolean = false,
    val hasN: Boolean = false,
    val s: String? = null,
    val n: String? = null,
    val error: String? = null,
)

private fun extractRawChallenge(format: PlayerResponse.StreamingData.Format): RawChallenge {
    val directUrl = format.url
    if (!directUrl.isNullOrBlank()) {
        val nParam = URLBuilder(directUrl).parameters["n"]
        return RawChallenge(rawUrl = directUrl, sig = null, sigParam = "sig", nParam = nParam)
    }
    val cipher =
        format.signatureCipher
            ?: error("Format has neither url nor signatureCipher")
    val params = parseQueryString(cipher)
    val rawUrl = params["url"] ?: error("Could not parse cipher url")
    val sig = params["s"] ?: error("Could not parse cipher signature")
    val sigParam = params["sp"] ?: "sig"
    val nParam = URLBuilder(rawUrl).parameters["n"]
    return RawChallenge(rawUrl = rawUrl, sig = sig, sigParam = sigParam, nParam = nParam)
}

private fun applySolvedChallenge(
    extracted: RawChallenge,
    solved: WorkerResponse,
): String {
    val builder = URLBuilder(extracted.rawUrl)
    if (extracted.sig != null) {
        val decryptedSig =
            solved.s?.takeIf { it.isNotBlank() }
                ?: error("EJS worker did not return decrypted signature")
        builder.parameters[extracted.sigParam] = decryptedSig
    }
    if (extracted.nParam != null) {
        val decryptedN =
            solved.n?.takeIf { it.isNotBlank() }
                ?: error("EJS worker did not return decrypted n parameter")
        builder.parameters["n"] = decryptedN
    }
    return builder.buildString()
}

private fun buildWorkerCommand(
    runtime: JsRuntime,
    workerFile: File,
    cacheDir: File,
): List<String> =
    when (runtime.kind) {
        JsRuntimeKind.NODE -> listOf(runtime.binary, workerFile.absolutePath)
        JsRuntimeKind.BUN -> listOf(runtime.binary, "run", workerFile.absolutePath)
        JsRuntimeKind.DENO ->
            listOf(
                runtime.binary,
                "run",
                "--quiet",
                "--allow-read=${cacheDir.absolutePath}",
                "--allow-write=${cacheDir.absolutePath}",
                workerFile.absolutePath,
            )
    }

private fun readDiskPlayerMeta(now: Long): PlayerMeta? {
    val metaFile = File(ejsCacheDir, "player_meta.json")
    if (!metaFile.isFile) return null
    return runCatching {
        val diskMeta = ejsJson.decodeFromString(PlayerMeta.serializer(), metaFile.readText())
        diskMeta.takeIf { now - it.fetchedAtMs < PLAYER_META_TTL_MS && it.sts > 0 }
    }.getOrNull()
}

private fun fetchFreshPlayerMeta(now: Long): PlayerMeta {
    val html = fetchEjsText("https://music.youtube.com/")
    val jsPath =
        JS_URL_REGEX.find(html)?.groupValues?.get(1)
            ?: error("Could not locate YouTube player jsUrl")
    val playerId =
        PLAYER_ID_REGEX.find(jsPath)?.groupValues?.get(1)
            ?: jsPath.hashCode().toUInt().toString(16)
    val fullJsUrl =
        if (jsPath.startsWith("http")) jsPath else "https://music.youtube.com$jsPath"

    val baseJsFile = File(ejsCacheDir, "base_$playerId.js")
    val baseJs =
        if (baseJsFile.isFile && baseJsFile.length() > 100_000L) {
            baseJsFile.readText(StandardCharsets.UTF_8)
        } else {
            fetchEjsText(fullJsUrl).also { baseJsFile.writeText(it, StandardCharsets.UTF_8) }
        }

    val sts =
        STS_REGEX
            .find(baseJs)
            ?.groupValues
            ?.get(1)
            ?.toIntOrNull()
            ?: error("Could not extract signatureTimestamp from base.js")

    val meta =
        PlayerMeta(
            playerId = playerId,
            jsUrl = fullJsUrl,
            sts = sts,
            fetchedAtMs = now,
        )
    runCatching {
        File(ejsCacheDir, "player_meta.json").writeText(
            ejsJson.encodeToString(PlayerMeta.serializer(), meta),
            StandardCharsets.UTF_8,
        )
    }
    return meta
}

private fun ensureBaseJsFile(meta: PlayerMeta): File {
    val file = File(ejsCacheDir, "base_${meta.playerId}.js")
    if (!file.isFile || file.length() < 100_000L) {
        file.writeText(fetchEjsText(meta.jsUrl), StandardCharsets.UTF_8)
    }
    return file
}

private fun ensureSolverAssets(): Pair<File, File> {
    val libFile = File(ejsCacheDir, "yt.solver.lib.$EJS_VERSION.min.js")
    val coreFile = File(ejsCacheDir, "yt.solver.core.$EJS_VERSION.min.js")
    if (!libFile.isFile || libFile.length() < 50_000L) {
        libFile.writeText(fetchEjsText(LIB_URL), StandardCharsets.UTF_8)
    }
    if (!coreFile.isFile || coreFile.length() < 5_000L) {
        coreFile.writeText(fetchEjsText(CORE_URL), StandardCharsets.UTF_8)
    }
    return libFile to coreFile
}

private fun fetchEjsText(url: String): String {
    val request =
        Request
            .Builder()
            .url(url)
            .header("User-Agent", YouTubeClient.USER_AGENT_WEB)
            .build()
    ejsHttpClient.newCall(request).execute().use { response ->
        check(response.isSuccessful) { "HTTP ${response.code} fetching $url" }
        return response.body.string()
    }
}

private fun detectSystemJsRuntime(): JsRuntime? {
    val isWindows =
        System
            .getProperty("os.name")
            .orEmpty()
            .lowercase()
            .contains("win")
    val candidates =
        if (isWindows) {
            listOf(
                JsRuntime(JsRuntimeKind.NODE, "node.exe"),
                JsRuntime(JsRuntimeKind.NODE, "node"),
                JsRuntime(JsRuntimeKind.BUN, "bun.exe"),
                JsRuntime(JsRuntimeKind.BUN, "bun"),
                JsRuntime(JsRuntimeKind.DENO, "deno.exe"),
                JsRuntime(JsRuntimeKind.DENO, "deno"),
            )
        } else {
            listOf(
                JsRuntime(JsRuntimeKind.NODE, "node"),
                JsRuntime(JsRuntimeKind.BUN, "bun"),
                JsRuntime(JsRuntimeKind.DENO, "deno"),
            )
        }
    return candidates.firstOrNull { probeRuntimeBinary(it.binary) }
}

private fun probeRuntimeBinary(binary: String): Boolean =
    try {
        val proc =
            ProcessBuilder(binary, "--version")
                .redirectErrorStream(true)
                .start()
        val finished = proc.waitFor(PROBE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        if (!finished) {
            proc.destroyForcibly()
            false
        } else {
            proc.exitValue() == 0
        }
    } catch (_: Exception) {
        false
    }

private const val WORKER_SCRIPT = """
import fs from 'node:fs';
import vm from 'node:vm';
import readline from 'node:readline';

let solverObj = null;

function evalPreprocessed(code) {
  const target = { sig: null, n: null };
  const initFn = new Function('_result', code);
  initFn(target);
  solverObj = target;
  return { hasSig: typeof target.sig === 'function', hasN: typeof target.n === 'function' };
}

function handle(req) {
  if (req.cmd === 'load_preprocessed') {
    const code = fs.readFileSync(req.path, 'utf8');
    const info = evalPreprocessed(code);
    return { ok: true, hasSig: info.hasSig, hasN: info.hasN };
  }
  if (req.cmd === 'preprocess') {
    const libCode = fs.readFileSync(req.libPath, 'utf8');
    const coreCode = fs.readFileSync(req.corePath, 'utf8');
    const baseJs = fs.readFileSync(req.baseJsPath, 'utf8');
    const ctx = vm.createContext({
      console, Math, Date, RegExp, Array, Object, String, Number, Boolean,
      Error, TypeError, RangeError, SyntaxError, JSON, Map, Set,
      Uint8Array, Int32Array, Float64Array, parseInt, parseFloat, isNaN, isFinite,
      decodeURIComponent, encodeURIComponent, structuredClone, URL, URLSearchParams, atob, btoa
    });
    vm.runInContext(libCode, ctx);
    const libObj = ctx.lib?.lib || ctx.lib;
    ctx.require = (name) => {
      if (libObj && name in libObj) return libObj[name];
      throw new Error('Unknown module: ' + name);
    };
    vm.runInContext(coreCode, ctx);
    const jsc = ctx.jsc?.default || ctx.jsc;
    const pre = jsc({
      type: 'player',
      player: baseJs,
      requests: [],
      output_preprocessed: true,
    });
    const preprocessed = pre?.preprocessed_player;
    if (typeof preprocessed !== 'string' || preprocessed.length < 1000) {
      throw new Error('Empty preprocessed_player output');
    }
    if (req.outPath) {
      fs.writeFileSync(req.outPath, preprocessed, 'utf8');
    }
    const info = evalPreprocessed(preprocessed);
    return { ok: true, hasSig: info.hasSig, hasN: info.hasN };
  }
  if (req.cmd === 'solve') {
    if (!solverObj) throw new Error('Solver not initialized');
    const out = { ok: true };
    if (req.s != null) {
      if (typeof solverObj.sig !== 'function') throw new Error('sig function missing');
      out.s = solverObj.sig(req.s);
    }
    if (req.n != null) {
      if (typeof solverObj.n !== 'function') throw new Error('n function missing');
      out.n = solverObj.n(req.n);
    }
    return out;
  }
  throw new Error('Unknown command: ' + req.cmd);
}

const rl = readline.createInterface({ input: process.stdin, crlfDelay: Infinity });
rl.on('line', (line) => {
  if (!line.trim()) return;
  try {
    const req = JSON.parse(line);
    process.stdout.write(JSON.stringify(handle(req)) + '\n');
  } catch (err) {
    process.stdout.write(JSON.stringify({ ok: false, error: String(err?.message || err) }) + '\n');
  }
});
"""
