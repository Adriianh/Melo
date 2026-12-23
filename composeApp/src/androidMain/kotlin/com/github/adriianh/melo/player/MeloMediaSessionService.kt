package com.github.adriianh.melo.player

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.github.adriianh.core.domain.player.MediaSessionManager
import com.github.adriianh.core.domain.repository.SettingsRepository
import com.github.adriianh.melo.R
import org.koin.android.ext.android.inject

/**
 * MediaSessionService to provide persistent background playback
 * and system notification controls on Android.
 *
 * The service is intentionally self-sufficient: it asks [AndroidMediaSessionManager] for the
 * session (creating it if needed) instead of only reading an already-built one. That way a
 * system-initiated bind can still bring up the notification after the service was stopped.
 */
class MeloMediaSessionService : MediaSessionService() {
    companion object {
        const val NOTIFICATION_CHANNEL_ID = "melo_playback_channel"

        private const val TAG = "MeloMediaSession"
    }

    private val mediaSessionManager: MediaSessionManager by inject()

    private val settingsRepository: SettingsRepository by inject()

    private val androidManager: AndroidMediaSessionManager?
        get() = mediaSessionManager as? AndroidMediaSessionManager

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        try {
            val notificationProvider =
                DefaultMediaNotificationProvider
                    .Builder(this)
                    .setChannelId(NOTIFICATION_CHANNEL_ID)
                    .build()
                    .apply {
                        setSmallIcon(R.drawable.ic_notification)
                    }
            setMediaNotificationProvider(notificationProvider)
        } catch (t: Throwable) {
            Log.w(TAG, "No se pudo configurar la notificación de reproducción", t)
        }

        attachSessionIfAvailable()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        attachSessionIfAvailable()
        return super.onStartCommand(intent, flags, startId)
    }

    /**
     * Media3 keeps the service alive when playback is ongoing (the default), which lets the
     * music continue after the task is swiped away. When the user opts into "stop on close",
     * pause every player and stop the service so the notification disappears, while keeping
     * the [MediaSession] alive so playback can be resumed later.
     */
    @OptIn(UnstableApi::class)
    override fun onTaskRemoved(rootIntent: Intent?) {
        if (settingsRepository.getSettingsSync().stopPlaybackOnTaskRemoval) {
            pauseAllPlayersAndStopSelf()
            return
        }
        super.onTaskRemoved(rootIntent)
    }

    private fun attachSessionIfAvailable() {
        val session = androidManager?.ensureSession() ?: return
        if (sessions.contains(session)) return
        try {
            addSession(session)
        } catch (t: Throwable) {
            Log.w(TAG, "No se pudo adjuntar la MediaSession al servicio", t)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager
            val channel =
                NotificationChannel(
                    NOTIFICATION_CHANNEL_ID,
                    getString(R.string.notification_channel_playback),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = getString(R.string.notification_channel_playback_description)
                    setShowBadge(false)
                }
            notificationManager?.createNotificationChannel(channel)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        attachSessionIfAvailable()
        return androidManager?.mediaSession
    }

    override fun onDestroy() {
        androidManager?.mediaSession?.let { session ->
            try {
                removeSession(session)
            } catch (t: Throwable) {
                Log.w(TAG, "No se pudo desadjuntar la MediaSession del servicio", t)
            }
        }
        super.onDestroy()
    }
}
