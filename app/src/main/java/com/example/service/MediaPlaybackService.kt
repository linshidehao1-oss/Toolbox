package com.example.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.linshidehao.toolbox.R
import com.example.model.ToolId
import com.example.util.ToolboxLinks

class MediaPlaybackService : Service() {

    private var mediaSession: MediaSession? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ToolboxNotificationHelper.ensureChannels(this)
        mediaSession = MediaSession(this, "LightToolboxMedia").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    BackgroundMediaController.resumeMedia()
                }

                override fun onPause() {
                    BackgroundMediaController.togglePlayPause(this@MediaPlaybackService)
                }

                override fun onStop() {
                    BackgroundMediaController.stopAll()
                }

                override fun onSkipToNext() {
                    BackgroundMediaController.skipToNext(this@MediaPlaybackService)
                }

                override fun onSkipToPrevious() {
                    BackgroundMediaController.skipToPrevious(this@MediaPlaybackService)
                }

                override fun onSeekTo(pos: Long) {
                    BackgroundMediaController.seekTo(pos)
                }
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                BackgroundMediaController.stopAll()
                return START_NOT_STICKY
            }
            ACTION_TOGGLE_PAUSE -> {
                BackgroundMediaController.togglePlayPause(this)
                return START_NOT_STICKY
            }
            ACTION_PREV -> {
                BackgroundMediaController.skipToPrevious(this)
                return START_NOT_STICKY
            }
            ACTION_NEXT -> {
                BackgroundMediaController.skipToNext(this)
                return START_NOT_STICKY
            }
        }

        val state = BackgroundMediaController.state.value
        if (!state.hasActiveMedia) {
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
        val metaBuilder = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, state.title)
            .putString(
                MediaMetadata.METADATA_KEY_ARTIST,
                listOf(state.sourceLabel, state.subtitle).filter { it.isNotBlank() }.joinToString(" · ")
            )
        if (state.canSeek) {
            metaBuilder.putLong(MediaMetadata.METADATA_KEY_DURATION, state.durationMs)
        }
        state.artworkBitmap?.let { art ->
            metaBuilder.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, art)
        }
        session.setMetadata(metaBuilder.build())

        var actions = PlaybackState.ACTION_STOP or PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE
        if (state.hasQueue) {
            actions = actions or PlaybackState.ACTION_SKIP_TO_PREVIOUS or PlaybackState.ACTION_SKIP_TO_NEXT
        }
        if (state.canSeek) {
            actions = actions or PlaybackState.ACTION_SEEK_TO
        }
        val pbState = when {
            state.isBuffering -> PlaybackState.STATE_BUFFERING
            state.isPlaying -> PlaybackState.STATE_PLAYING
            state.isPaused -> PlaybackState.STATE_PAUSED
            else -> PlaybackState.STATE_STOPPED
        }
        val speed = if (state.isPlaying) state.speechRate else 0f
        session.setPlaybackState(
            PlaybackState.Builder()
                .setActions(actions)
                .setState(pbState, state.positionMs, speed)
                .build()
        )
    }

    private fun serviceActionIntent(action: String, requestCode: Int): PendingIntent {
        return PendingIntent.getService(
            this,
            requestCode,
            Intent(this, MediaPlaybackService::class.java).apply { this.action = action },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildAction(iconRes: Int, label: String, pendingIntent: PendingIntent): Notification.Action {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Notification.Action.Builder(
                Icon.createWithResource(this, iconRes),
                label,
                pendingIntent
            ).build()
        } else {
            @Suppress("DEPRECATION")
            Notification.Action.Builder(iconRes, label, pendingIntent).build()
        }
    }

    private fun buildMediaNotification(state: BackgroundMediaUiState): Notification {
        val openToolKey = if (state.mode == MediaPlaybackMode.LIVE_RADIO || state.mode == MediaPlaybackMode.AUDIO_TRACK) {
            ToolId.ONLINE_MUSIC_SEARCH.key
        } else {
            ToolId.ONLINE_DICT_WIKI.key
        }
        val openPi = ToolboxLinks.createToolPendingIntent(this, openToolKey, 5101)

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, ToolboxNotificationHelper.CHANNEL_MEDIA_PLAYBACK)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        val actionsList = mutableListOf<Notification.Action>()
        val compactIndices = mutableListOf<Int>()

        if (state.hasQueue) {
            actionsList.add(buildAction(R.drawable.ic_notif_prev, "上一首", serviceActionIntent(ACTION_PREV, 5103)))
        }
        if (state.mode == MediaPlaybackMode.TTS) {
            actionsList.add(buildAction(R.drawable.ic_notif_stop, "停止", serviceActionIntent(ACTION_STOP, 5102)))
            compactIndices.add(actionsList.lastIndex)
        } else {
            val isActiveOrBuffering = state.isPlaying || state.isBuffering
            val toggleIcon = if (isActiveOrBuffering) R.drawable.ic_notif_pause else R.drawable.ic_notif_play
            val toggleLabel = if (isActiveOrBuffering) "暂停" else "播放"
            actionsList.add(buildAction(toggleIcon, toggleLabel, serviceActionIntent(ACTION_TOGGLE_PAUSE, 5104)))
            val toggleIdx = actionsList.lastIndex
            if (state.hasQueue) {
                compactIndices.add(0)
                compactIndices.add(toggleIdx)
            } else {
                compactIndices.add(toggleIdx)
            }
        }
        if (state.hasQueue) {
            actionsList.add(buildAction(R.drawable.ic_notif_next, "下一首", serviceActionIntent(ACTION_NEXT, 5105)))
            compactIndices.add(actionsList.lastIndex)
        } else {
            if (state.mode != MediaPlaybackMode.TTS) {
                actionsList.add(buildAction(R.drawable.ic_notif_stop, "停止", serviceActionIntent(ACTION_STOP, 5102)))
                compactIndices.add(actionsList.lastIndex)
            }
        }

        actionsList.forEach { builder.addAction(it) }

        val style = Notification.MediaStyle()
            .setShowActionsInCompactView(*compactIndices.take(3).toIntArray())
        mediaSession?.sessionToken?.let { style.setMediaSession(it) }

        val displaySubtitle = buildString {
            if (state.isBuffering) {
                append("缓冲中 · ")
            } else if (state.isPaused) {
                append("已暂停 · ")
            } else if (state.isLive) {
                append("直播中 · ")
            }
            if (state.sourceLabel.isNotBlank()) {
                append(state.sourceLabel)
                if (state.subtitle.isNotBlank()) append(" · ")
            }
            append(state.subtitle)
        }

        return builder
            .setSmallIcon(R.drawable.ic_notif_media)
            .apply {
                state.artworkBitmap?.let { setLargeIcon(it) }
            }
            .setContentTitle(state.title)
            .setContentText(displaySubtitle)
            .setOngoing(state.isPlaying || state.isBuffering)
            .setContentIntent(openPi)
            .setStyle(style)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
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
        private const val ACTION_TOGGLE_PAUSE = "com.example.action.MEDIA_TOGGLE_PAUSE"
        private const val ACTION_PREV = "com.example.action.MEDIA_PREV"
        private const val ACTION_NEXT = "com.example.action.MEDIA_NEXT"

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
