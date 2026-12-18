package com.example.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

class MediaPlaybackService : Service() {

    private var mediaSession: MediaSession? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ToolboxNotificationHelper.ensureChannels(this)
        mediaSession = MediaSession(this, "LightToolboxMedia").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onStop() {
                    BackgroundMediaController.stopAll()
                }

                override fun onPause() {
                    BackgroundMediaController.stopAll()
                }
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            BackgroundMediaController.stopAll()
            return START_NOT_STICKY
        }

        val state = BackgroundMediaController.state.value
        if (!state.isPlaying) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        updateSessionMetadata(state)
        val notification = buildMediaNotification(state)
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        } else {
            0
        }
        runCatching {
            ServiceCompat.startForeground(
                this,
                ToolboxNotificationHelper.NOTIF_ID_MEDIA_SERVICE,
                notification,
                fgsType
            )
        }.onFailure {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun updateSessionMetadata(state: BackgroundMediaUiState) {
        val session = mediaSession ?: return
        session.setMetadata(
            MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, state.title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, state.subtitle)
                .build()
        )
        session.setPlaybackState(
            PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_STOP or PlaybackState.ACTION_PAUSE)
                .setState(PlaybackState.STATE_PLAYING, 0L, state.speechRate)
                .build()
        )
    }

    private fun buildMediaNotification(state: BackgroundMediaUiState): Notification {
        val openPi = PendingIntent.getActivity(
            this,
            5101,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopPi = PendingIntent.getService(
            this,
            5102,
            Intent(this, MediaPlaybackService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, ToolboxNotificationHelper.CHANNEL_MEDIA_PLAYBACK)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        val stopAction = Notification.Action.Builder(
            android.R.drawable.ic_media_pause,
            "停止播放",
            stopPi
        ).build()

        val style = Notification.MediaStyle()
            .setShowActionsInCompactView(0)
        mediaSession?.sessionToken?.let { style.setMediaSession(it) }

        return builder
            .setSmallIcon(R.drawable.ic_notif_media)
            .setContentTitle(state.title)
            .setContentText(state.subtitle)
            .setOngoing(true)
            .setContentIntent(openPi)
            .addAction(stopAction)
            .setStyle(style)
            .build()
    }

    override fun onDestroy() {
        runCatching {
            mediaSession?.isActive = false
            mediaSession?.release()
        }
        mediaSession = null
        super.onDestroy()
    }

    companion object {
        private const val ACTION_START = "com.example.action.MEDIA_START"
        private const val ACTION_STOP = "com.example.action.MEDIA_STOP"

        fun startOrUpdate(context: Context) {
            val intent = Intent(context, MediaPlaybackService::class.java).apply {
                action = ACTION_START
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, MediaPlaybackService::class.java))
            }
        }
    }
}
