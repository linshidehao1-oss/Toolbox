package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.annotation.RawRes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object SoundAlertHelper {

    private var activePlayer: MediaPlayer? = null
    private val _playingResId = MutableStateFlow<Int?>(null)
    val playingResId: StateFlow<Int?> = _playingResId.asStateFlow()

    fun play(context: Context, @RawRes resId: Int) {
        stop()
        val appContext = context.applicationContext
        val player = runCatching {
            MediaPlayer.create(appContext, resId)?.apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setOnCompletionListener {
                    if (activePlayer === it) {
                        releaseCurrent()
                    } else {
                        runCatching { it.release() }
                    }
                }
                setOnErrorListener { mp, _, _ ->
                    if (activePlayer === mp) {
                        releaseCurrent()
                    } else {
                        runCatching { mp.release() }
                    }
                    true
                }
            }
        }.getOrNull()

        if (player != null) {
            activePlayer = player
            _playingResId.value = resId
            val started = runCatching {
                player.start()
                true
            }.getOrDefault(false)
            if (!started) {
                releaseCurrent()
            }
        }
    }

    fun stop() {
        releaseCurrent()
    }

    private fun releaseCurrent() {
        val current = activePlayer
        activePlayer = null
        _playingResId.value = null
        if (current != null) {
            runCatching {
                if (current.isPlaying) {
                    current.stop()
                }
            }
            runCatching { current.release() }
        }
    }
}
