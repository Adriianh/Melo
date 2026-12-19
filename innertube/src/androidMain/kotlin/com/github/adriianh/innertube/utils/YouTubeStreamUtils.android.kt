package com.github.adriianh.innertube.utils

import com.github.adriianh.innertube.models.response.PlayerResponse
import com.github.adriianh.innertube.pages.NewPipeExtractor

/**
 * Optional Android stream deobfuscation delegate (backed by `:ytdlpipe`'s V8
 * `JavaScriptSandbox` EJS solver) so `:innertube` does not need a direct
 * dependency on `:ytdlpipe`.
 */
interface AndroidEjsStreamDelegate {
    fun isAvailable(): Boolean

    fun getStreamUrl(format: PlayerResponse.StreamingData.Format): Result<String>

    fun getSignatureTimestamp(): Result<Int>

    fun prewarm()
}

actual object YouTubeStreamUtils {
    @Volatile
    var androidEjsDelegate: AndroidEjsStreamDelegate? = null

    actual fun getStreamUrl(
        format: PlayerResponse.StreamingData.Format,
        videoId: String,
    ): Result<String> {
        val delegate = androidEjsDelegate
        if (delegate != null && delegate.isAvailable()) {
            val ejsResult = delegate.getStreamUrl(format)
            if (ejsResult.isSuccess) return ejsResult
        }
        return NewPipeExtractor.getStreamUrl(format, videoId)
    }

    actual fun getSignatureTimestamp(videoId: String): Result<Int> {
        val delegate = androidEjsDelegate
        if (delegate != null && delegate.isAvailable()) {
            val ejsSts = delegate.getSignatureTimestamp()
            if (ejsSts.isSuccess) return ejsSts
        }
        return NewPipeExtractor.getSignatureTimestamp(videoId)
    }

    actual fun prewarm(videoId: String) {
        val delegate = androidEjsDelegate
        if (delegate != null && delegate.isAvailable()) {
            delegate.prewarm()
        } else {
            NewPipeExtractor.prewarm(videoId)
        }
    }
}
