package com.github.adriianh.melo

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.github.adriianh.core.domain.player.PlaybackManager
import com.github.adriianh.melo.shortcuts.HardwareVolumeKeyController
import org.koin.core.context.GlobalContext

private const val VOLUME_LONG_PRESS_MS = 450L

class MainActivity : ComponentActivity() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeVolumeKeyCode: Int? = null
    private var volumeLongPressConsumed = false
    private var pendingVolumeRunnable: Runnable? = null

    private val requestNotificationPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { /* Permission result handled */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            App()
        }
    }

    override fun onKeyDown(
        keyCode: Int,
        event: KeyEvent?,
    ): Boolean {
        val isVolumeUp = keyCode == KeyEvent.KEYCODE_VOLUME_UP
        val isVolumeDown = keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
        if ((isVolumeUp || isVolumeDown) && HardwareVolumeKeyController.hasHandler(isVolumeUp)) {
            if (event?.repeatCount == 0 && activeVolumeKeyCode == null) {
                activeVolumeKeyCode = keyCode
                volumeLongPressConsumed = false
                val runnable =
                    Runnable {
                        volumeLongPressConsumed = true
                        HardwareVolumeKeyController.dispatch(isVolumeUp)
                    }
                pendingVolumeRunnable = runnable
                mainHandler.postDelayed(runnable, VOLUME_LONG_PRESS_MS)
            }
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(
        keyCode: Int,
        event: KeyEvent?,
    ): Boolean {
        if (keyCode == activeVolumeKeyCode) {
            pendingVolumeRunnable?.let(mainHandler::removeCallbacks)
            pendingVolumeRunnable = null
            val wasLongPress = volumeLongPressConsumed
            activeVolumeKeyCode = null
            volumeLongPressConsumed = false
            if (!wasLongPress) {
                val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                val direction =
                    if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
                        AudioManager.ADJUST_RAISE
                    } else {
                        AudioManager.ADJUST_LOWER
                    }
                audioManager?.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
            }
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onStop() {
        super.onStop()
        pendingVolumeRunnable?.let(mainHandler::removeCallbacks)
        pendingVolumeRunnable = null
        activeVolumeKeyCode = null
        volumeLongPressConsumed = false
        GlobalContext.getOrNull()?.getOrNull<PlaybackManager>()?.flushActivePlayEvent()
    }
}
