package com.github.adriianh.data.provider.audio

import kotlin.test.Test
import kotlin.test.assertEquals

class YtDlpBootstrapTest {
    @Test
    fun `bundledBinaryName appends exe extension on Windows`() {
        assertEquals("yt-dlp.exe", YtDlpBootstrap.bundledBinaryName("Windows 11"))
        assertEquals("yt-dlp.exe", YtDlpBootstrap.bundledBinaryName("Windows 10"))
    }

    @Test
    fun `bundledBinaryName omits extension on non-Windows OS`() {
        assertEquals("yt-dlp", YtDlpBootstrap.bundledBinaryName("Linux"))
        assertEquals("yt-dlp", YtDlpBootstrap.bundledBinaryName("Mac OS X"))
    }
}
