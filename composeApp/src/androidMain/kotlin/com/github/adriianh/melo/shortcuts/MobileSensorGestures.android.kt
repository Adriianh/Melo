@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.shortcuts

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureOverrides
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureResolver
import com.github.adriianh.core.domain.model.shortcuts.MobileGestureSlot

internal object HardwareVolumeKeyController {
    private var volumeUpHandler: (() -> Boolean)? = null
    private var volumeDownHandler: (() -> Boolean)? = null

    fun setHandlers(
        onVolumeUpLongPress: (() -> Boolean)?,
        onVolumeDownLongPress: (() -> Boolean)?,
    ) {
        volumeUpHandler = onVolumeUpLongPress
        volumeDownHandler = onVolumeDownLongPress
    }

    fun hasHandler(isVolumeUp: Boolean): Boolean = if (isVolumeUp) volumeUpHandler != null else volumeDownHandler != null

    fun dispatch(isVolumeUp: Boolean): Boolean {
        val handler = if (isVolumeUp) volumeUpHandler else volumeDownHandler
        return handler?.invoke() == true
    }
}

@Suppress("LongMethod")
@Composable
actual fun MobileSensorGesturesEffect(
    overrides: MobileGestureOverrides?,
    hasTrack: Boolean,
    onAction: (actionId: String) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val latestOnAction by rememberUpdatedState(onAction)

    val gesturesEnabled = overrides?.enabled != false
    val hapticEnabled = overrides?.hapticFeedback != false
    val shakeSensitivity = overrides?.shakeSensitivity ?: MobileGestureOverrides().shakeSensitivity

    val shakeAction = MobileGestureResolver.resolveActionId(MobileGestureSlot.SENSOR_SHAKE, overrides)
    val flipAction = MobileGestureResolver.resolveActionId(MobileGestureSlot.SENSOR_FLIP_FACE_DOWN, overrides)
    val volUpAction =
        MobileGestureResolver.resolveActionId(MobileGestureSlot.HARDWARE_VOLUME_UP_LONG_PRESS, overrides)
    val volDownAction =
        MobileGestureResolver.resolveActionId(MobileGestureSlot.HARDWARE_VOLUME_DOWN_LONG_PRESS, overrides)

    DisposableEffect(gesturesEnabled, hasTrack, hapticEnabled, volUpAction, volDownAction) {
        val upHandler: (() -> Boolean)? =
            if (gesturesEnabled && hasTrack && volUpAction != null) {
                {
                    if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    latestOnAction(volUpAction)
                    true
                }
            } else {
                null
            }
        val downHandler: (() -> Boolean)? =
            if (gesturesEnabled && hasTrack && volDownAction != null) {
                {
                    if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    latestOnAction(volDownAction)
                    true
                }
            } else {
                null
            }
        HardwareVolumeKeyController.setHandlers(upHandler, downHandler)
        onDispose {
            HardwareVolumeKeyController.setHandlers(null, null)
        }
    }

    val needsAccelerometer = gesturesEnabled && hasTrack && (shakeAction != null || flipAction != null)
    DisposableEffect(
        context,
        lifecycleOwner,
        needsAccelerometer,
        shakeSensitivity,
        shakeAction,
        flipAction,
        hapticEnabled,
    ) {
        if (!needsAccelerometer) {
            onDispose { }
        } else {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            if (sensorManager == null || accelerometer == null) {
                onDispose { }
            } else {
                val detector =
                    MotionGestureDetector(
                        shakeThresholdG = shakeSensitivity.thresholdG,
                        shakeEnabled = shakeAction != null,
                        flipEnabled = flipAction != null,
                    )
                val listener =
                    object : SensorEventListener {
                        override fun onSensorChanged(event: SensorEvent) {
                            val triggered =
                                detector.onAccelerometerSample(
                                    ax = event.values[0],
                                    ay = event.values[1],
                                    az = event.values[2],
                                    timestampMs = System.currentTimeMillis(),
                                )
                            when (triggered) {
                                MotionGestureEvent.SHAKE -> {
                                    shakeAction?.let { id ->
                                        if (hapticEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        latestOnAction(id)
                                    }
                                }
                                MotionGestureEvent.FLIP_FACE_DOWN -> {
                                    flipAction?.let { id ->
                                        if (hapticEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        latestOnAction(id)
                                    }
                                }
                                null -> Unit
                            }
                        }

                        override fun onAccuracyChanged(
                            sensor: Sensor?,
                            accuracy: Int,
                        ) = Unit
                    }

                var registered = false

                fun register() {
                    if (!registered) {
                        sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
                        registered = true
                    }
                }

                fun unregister() {
                    if (registered) {
                        sensorManager.unregisterListener(listener)
                        registered = false
                    }
                }

                if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                    register()
                }
                val observer =
                    LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_RESUME -> register()
                            Lifecycle.Event.ON_PAUSE -> unregister()
                            else -> Unit
                        }
                    }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    unregister()
                }
            }
        }
    }
}
