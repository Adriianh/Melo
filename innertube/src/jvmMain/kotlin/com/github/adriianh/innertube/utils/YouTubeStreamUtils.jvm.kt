package com.github.adriianh.innertube.utils

import com.github.adriianh.innertube.models.response.PlayerResponse
import com.github.adriianh.innertube.pages.EjsChallengeSolver
import com.github.adriianh.innertube.pages.NewPipeExtractor

actual object YouTubeStreamUtils {
    actual fun getStreamUrl(
        format: PlayerResponse.StreamingData.Format,
        videoId: String,
    ): Result<String> {
        if (EjsChallengeSolver.isAvailable()) {
            val ejsResult = EjsChallengeSolver.getStreamUrl(format)
            if (ejsResult.isSuccess) return ejsResult
        }
        return NewPipeExtractor.getStreamUrl(format, videoId)
    }

    actual fun getSignatureTimestamp(videoId: String): Result<Int> {
        if (EjsChallengeSolver.isAvailable()) {
            val ejsSts = EjsChallengeSolver.getSignatureTimestamp()
            if (ejsSts.isSuccess) return ejsSts
        }
        return NewPipeExtractor.getSignatureTimestamp(videoId)
    }

    actual fun prewarm(videoId: String) {
        if (EjsChallengeSolver.isAvailable()) {
            EjsChallengeSolver.prewarm()
        } else {
            NewPipeExtractor.prewarm(videoId)
        }
    }
}
