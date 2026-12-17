package com.github.adriianh.data.provider.audio

import java.io.File
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.concurrent.TimeUnit
import java.util.logging.Logger

/**
 * Ensures yt-dlp is available on the system before the AudioProvider is used.
 *
 * Resolution order:
 *   1. System PATH (`yt-dlp` or common locations)
 *   2. ~/.config/melo/yt-dlp  (previously self-downloaded)
 *   3. Download from GitHub releases and store in ~/.config/melo/yt-dlp
 */
object YtDlpBootstrap {
    private val log = Logger.getLogger("Melo.YtDlpBootstrap")

    private const val PROBE_TIMEOUT_SECONDS = 10L
    private const val DOWNLOAD_CONNECT_TIMEOUT_MS = 10_000
    private const val DOWNLOAD_READ_TIMEOUT_MS = 30_000

    private val meloConfigDir: File by lazy {
        if (isWindows()) {
            File(System.getenv("APPDATA") ?: System.getProperty("user.home"), "Melo")
        } else {
            File(System.getProperty("user.home"), ".config/melo")
        }
    }

    internal fun bundledBinaryName(osName: String = System.getProperty("os.name").orEmpty()): String =
        if (osName.lowercase().contains("win")) "yt-dlp.exe" else "yt-dlp"

    private val bundledBin: File get() = File(meloConfigDir, bundledBinaryName())

    private fun isWindows(): Boolean =
        System
            .getProperty("os.name")
            .orEmpty()
            .lowercase()
            .contains("win")

    /**
     * Returns the path to a working yt-dlp binary.
     * Downloads it if needed. Throws if it cannot be obtained.
     */
    fun resolve(): String {
        systemBinary()?.let { return it }

        if (bundledBin.exists() && bundledBin.canExecute()) {
            if (probe(bundledBin.absolutePath)) return bundledBin.absolutePath
        }

        return download()
    }

    private fun systemBinary(): String? {
        val candidates =
            if (isWindows()) {
                listOf("yt-dlp.exe", "yt-dlp")
            } else {
                listOf(
                    "yt-dlp",
                    "/usr/local/bin/yt-dlp",
                    "/usr/bin/yt-dlp",
                    "/opt/homebrew/bin/yt-dlp",
                )
            }
        return candidates.firstOrNull { probe(it) }
    }

    private fun probe(bin: String): Boolean =
        try {
            val p =
                ProcessBuilder(bin, "--version")
                    .redirectErrorStream(true)
                    .start()
            val finished = p.waitFor(PROBE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            if (!finished) {
                p.destroyForcibly()
                false
            } else {
                p.exitValue() == 0
            }
        } catch (_: Exception) {
            false
        }

    private fun download(): String {
        meloConfigDir.mkdirs()

        val os = System.getProperty("os.name").lowercase()
        val arch = System.getProperty("os.arch").lowercase()

        val assetName =
            when {
                os.contains("win") -> "yt-dlp.exe"
                os.contains("mac") && arch.contains("arm") -> "yt-dlp_macos_arm"
                os.contains("mac") -> "yt-dlp_macos"
                else -> "yt-dlp"
            }

        val downloadUrl =
            "https://github.com/yt-dlp/yt-dlp/releases/latest/download/$assetName"

        log.fine("yt-dlp not found — downloading from $downloadUrl …")

        try {
            val connection = URI(downloadUrl).toURL().openConnection()
            connection.connectTimeout = DOWNLOAD_CONNECT_TIMEOUT_MS
            connection.readTimeout = DOWNLOAD_READ_TIMEOUT_MS
            connection.getInputStream().use { input ->
                Files.copy(input, bundledBin.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
            bundledBin.setExecutable(true)
        } catch (e: Exception) {
            throw IllegalStateException(
                "Could not download yt-dlp from $downloadUrl.\n" +
                    "Please install it manually: https://github.com/yt-dlp/yt-dlp#installation",
                e,
            )
        }

        if (!probe(bundledBin.absolutePath)) {
            throw IllegalStateException(
                "Downloaded yt-dlp but it does not appear to work on this system.\n" +
                    "Please install it manually: https://github.com/yt-dlp/yt-dlp#installation",
            )
        }

        log.fine("yt-dlp downloaded to ${bundledBin.absolutePath}")
        return bundledBin.absolutePath
    }
}
