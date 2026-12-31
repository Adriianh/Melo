package com.github.adriianh.core.domain.player

import kotlin.test.Test
import kotlin.test.assertEquals

class JvmMediaSessionSeekTest {
    @Test
    fun `linux seek converts microseconds to milliseconds and clamps to track bounds`() {
        assertEquals(
            15_000L,
            resolveMediaSessionSeekMs(
                rawPosition = 15_000_000L,
                durationMs = 180_000L,
                isLinux = true,
            ),
        )
        assertEquals(
            0L,
            resolveMediaSessionSeekMs(
                rawPosition = -5_000_000L,
                durationMs = 180_000L,
                isLinux = true,
            ),
        )
        assertEquals(
            180_000L,
            resolveMediaSessionSeekMs(
                rawPosition = 250_000_000L,
                durationMs = 180_000L,
                isLinux = true,
            ),
        )
    }

    @Test
    fun `windows seek keeps milliseconds and clamps to track bounds`() {
        assertEquals(
            42_000L,
            resolveMediaSessionSeekMs(
                rawPosition = 42_000L,
                durationMs = 180_000L,
                isLinux = false,
            ),
        )
        assertEquals(
            0L,
            resolveMediaSessionSeekMs(
                rawPosition = -2_000L,
                durationMs = 180_000L,
                isLinux = false,
            ),
        )
        assertEquals(
            180_000L,
            resolveMediaSessionSeekMs(
                rawPosition = 200_000L,
                durationMs = 180_000L,
                isLinux = false,
            ),
        )
    }

    @Test
    fun `unknown duration only clamps negative targets to zero`() {
        assertEquals(
            95_000L,
            resolveMediaSessionSeekMs(
                rawPosition = 95_000_000L,
                durationMs = 0L,
                isLinux = true,
            ),
        )
        assertEquals(
            0L,
            resolveMediaSessionSeekMs(
                rawPosition = -1_000_000L,
                durationMs = 0L,
                isLinux = true,
            ),
        )
    }
}
