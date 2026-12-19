package com.github.adriianh.data.provider.audio

import com.github.adriianh.innertube.pages.EjsChallengeSolver
import com.github.adriianh.innertube.utils.YouTubeStreamUtils

/**
 * JVM lifecycle facade for prewarming and shutting down the persistent stream
 * challenge solver without exposing `:innertube` directly to UI modules.
 */
object StreamSolverLifecycle {
    fun prewarm() {
        YouTubeStreamUtils.prewarm()
    }

    fun shutdown() {
        EjsChallengeSolver.shutdown()
    }
}
