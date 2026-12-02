package com.github.adriianh.core.domain

import com.github.adriianh.core.domain.model.PlayCountPolicy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlayCountPolicyTest {
    @Test
    fun countsPlayAt30SecondsForLongTrack() {
        assertEquals(30_000L, PlayCountPolicy.thresholdMs(trackDurationMs = 180_000L))
        assertTrue(PlayCountPolicy.countsAsPlay(msPlayed = 30_000L, trackDurationMs = 180_000L))
        assertTrue(PlayCountPolicy.countsAsPlay(msPlayed = 45_000L, trackDurationMs = 180_000L))
    }

    @Test
    fun doesNotCountAt29999MsForLongTrack() {
        assertFalse(PlayCountPolicy.countsAsPlay(msPlayed = 29_999L, trackDurationMs = 180_000L))
    }

    @Test
    fun countsPlayAtHalfDurationForShortTrack() {
        assertEquals(20_000L, PlayCountPolicy.thresholdMs(trackDurationMs = 40_000L))
        assertFalse(PlayCountPolicy.countsAsPlay(msPlayed = 19_999L, trackDurationMs = 40_000L))
        assertTrue(PlayCountPolicy.countsAsPlay(msPlayed = 20_000L, trackDurationMs = 40_000L))
    }

    @Test
    fun unknownDurationFallsBackTo30Seconds() {
        assertEquals(30_000L, PlayCountPolicy.thresholdMs(trackDurationMs = 0L))
        assertEquals(30_000L, PlayCountPolicy.thresholdMs(trackDurationMs = -1L))
        assertFalse(PlayCountPolicy.countsAsPlay(msPlayed = 29_999L, trackDurationMs = 0L))
        assertTrue(PlayCountPolicy.countsAsPlay(msPlayed = 30_000L, trackDurationMs = 0L))
    }

    @Test
    fun zeroMsNeverCounts() {
        assertFalse(PlayCountPolicy.countsAsPlay(msPlayed = 0L, trackDurationMs = 0L))
        assertFalse(PlayCountPolicy.countsAsPlay(msPlayed = 0L, trackDurationMs = 10_000L))
    }
}
