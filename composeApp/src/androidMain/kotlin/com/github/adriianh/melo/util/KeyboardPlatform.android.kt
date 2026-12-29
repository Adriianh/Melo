package com.github.adriianh.melo.util

import android.content.Context
import android.content.res.Configuration
import android.hardware.input.InputManager
import android.os.Handler
import android.os.Looper
import android.view.InputDevice
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.github.adriianh.core.domain.shortcuts.DesktopOs

actual fun currentDesktopOs(): DesktopOs = DesktopOs.ANDROID

actual fun isWaylandSession(): Boolean = false

@Composable
actual fun rememberHasPhysicalKeyboard(): Boolean {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val configHasKeyboard = configuration.keyboard == Configuration.KEYBOARD_QWERTY

    var inputManagerHasKeyboard by remember(context) {
        mutableStateOf(hasPhysicalAlphabeticKeyboard(context))
    }

    DisposableEffect(context) {
        val inputManager = context.getSystemService(Context.INPUT_SERVICE) as? InputManager
        if (inputManager == null) {
            onDispose { }
        } else {
            val listener =
                object : InputManager.InputDeviceListener {
                    override fun onInputDeviceAdded(deviceId: Int) {
                        inputManagerHasKeyboard = hasPhysicalAlphabeticKeyboard(context)
                    }

                    override fun onInputDeviceRemoved(deviceId: Int) {
                        inputManagerHasKeyboard = hasPhysicalAlphabeticKeyboard(context)
                    }

                    override fun onInputDeviceChanged(deviceId: Int) {
                        inputManagerHasKeyboard = hasPhysicalAlphabeticKeyboard(context)
                    }
                }
            inputManager.registerInputDeviceListener(listener, Handler(Looper.getMainLooper()))
            onDispose { inputManager.unregisterInputDeviceListener(listener) }
        }
    }

    return configHasKeyboard || inputManagerHasKeyboard
}

private fun hasPhysicalAlphabeticKeyboard(context: Context): Boolean {
    val inputManager = context.getSystemService(Context.INPUT_SERVICE) as? InputManager ?: return false
    return inputManager.inputDeviceIds.any { id ->
        val device = inputManager.getInputDevice(id) ?: return@any false
        val isKeyboard = (device.sources and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD
        val isAlphabetic = device.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC
        isKeyboard && isAlphabetic && !device.isVirtual
    }
}
