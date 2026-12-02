package com.github.adriianh.data.repository

import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

class FakeClock(
    initial: Instant = Instant.parse("2026-10-15T18:00:00Z"),
) : Clock {
    private var current: Instant = initial

    override fun now(): Instant = current

    fun advanceBy(duration: Duration) {
        current += duration
    }

    fun set(instant: Instant) {
        current = instant
    }
}
