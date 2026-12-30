@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.shortcuts

import androidx.compose.runtime.Composable
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureOverrides
import kotlin.math.abs
import kotlin.math.sqrt

private const val STANDARD_GRAVITY = 9.80665f
private const val SHAKE_WINDOW_MS = 450L
private const val SHAKE_COOLDOWN_MS = 1_200L
private const val FLIP_HOLD_MS = 450L
private const val FLIP_FACE_DOWN_Z = -8.2f
private const val FLIP_FLAT_XY_LIMIT = 3.5f
private const val FLIP_RESET_Z = -5.0f

enum class MotionGestureEvent {
    SHAKE,
    FLIP_FACE_DOWN,
}

/**
 * Pure-Kotlin accelerometer state machine for mobile motion gestures:
 * - Shake: requires two acceleration spikes >= [shakeThresholdG] within 450 ms, with a 1.2 s cooldown.
 * - Flip face down: requires transitioning from upright/face-up to flat face-down for >= 450 ms,
 *   firing once per flip until the device is lifted again.
 */
class MotionGestureDetector(
    private val shakeThresholdG: Float,
    private val shakeEnabled: Boolean,
    private val flipEnabled: Boolean,
) {
    private var firstSpikeTimeMs: Long = 0L
    private var lastShakeTimeMs: Long = 0L
    private var sawNotFaceDown: Boolean = false
    private var faceDownSinceMs: Long = 0L
    private var flipFiredWhileDown: Boolean = false

    fun onAccelerometerSample(
        ax: Float,
        ay: Float,
        az: Float,
        timestampMs: Long,
    ): MotionGestureEvent? {
        if (shakeEnabled) {
            val shakeEvent = evaluateShake(ax, ay, az, timestampMs)
            if (shakeEvent != null) return shakeEvent
        }
        return if (flipEnabled) evaluateFlip(ax, ay, az, timestampMs) else null
    }

    private fun evaluateShake(
        ax: Float,
        ay: Float,
        az: Float,
        timestampMs: Long,
    ): MotionGestureEvent? {
        val gx = ax / STANDARD_GRAVITY
        val gy = ay / STANDARD_GRAVITY
        val gz = az / STANDARD_GRAVITY
        val gForce = sqrt(gx * gx + gy * gy + gz * gz)
        val inCooldown = lastShakeTimeMs > 0L && timestampMs - lastShakeTimeMs < SHAKE_COOLDOWN_MS
        if (gForce < shakeThresholdG || inCooldown) return null

        return if (firstSpikeTimeMs > 0L && timestampMs - firstSpikeTimeMs <= SHAKE_WINDOW_MS) {
            firstSpikeTimeMs = 0L
            lastShakeTimeMs = timestampMs
            MotionGestureEvent.SHAKE
        } else {
            firstSpikeTimeMs = timestampMs
            null
        }
    }

    private fun evaluateFlip(
        ax: Float,
        ay: Float,
        az: Float,
        timestampMs: Long,
    ): MotionGestureEvent? {
        val isFlatFaceDown =
            az <= FLIP_FACE_DOWN_Z && abs(ax) < FLIP_FLAT_XY_LIMIT && abs(ay) < FLIP_FLAT_XY_LIMIT
        return when {
            az > FLIP_RESET_Z -> {
                sawNotFaceDown = true
                faceDownSinceMs = 0L
                flipFiredWhileDown = false
                null
            }
            !isFlatFaceDown -> {
                faceDownSinceMs = 0L
                null
            }
            !sawNotFaceDown || flipFiredWhileDown -> null
            faceDownSinceMs == 0L -> {
                faceDownSinceMs = timestampMs
                null
            }
            timestampMs - faceDownSinceMs >= FLIP_HOLD_MS -> {
                flipFiredWhileDown = true
                MotionGestureEvent.FLIP_FACE_DOWN
            }
            else -> null
        }
    }
}

@Composable
expect fun MobileSensorGesturesEffect(
    overrides: MobileGestureOverrides?,
    hasTrack: Boolean,
    onAction: (actionId: String) -> Unit,
)
