package com.example.service

import android.content.Context
import android.media.AudioAttributes as PlatformAudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import android.graphics.Bitmap
import com.example.audio.AudioEffectsController
import com.example.audio.AudioLibraryPrefs
import com.example.audio.AudioParsers
import com.example.audio.LocalArtworkCache
import com.example.audio.LrcLine
import com.example.network.OnlineAudioParsers
import com.example.network.SafeUrlValidator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

enum class MediaPlaybackMode {
    IDLE,
    TTS,
    LIVE_RADIO,
    AUDIO_TRACK
}

enum class AudioRepeatMode(val label: String) {
    OFF("顺序播放"),
    LIST("列表循环"),
    ONE("单曲循环")
}

data class AudioQueueItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val streamUrl: String,
    val sourceLabel: String,
    val isLive: Boolean = false,
    val durationHintMs: Long = 0L,
    val description: String = ""
)

data class BackgroundMediaUiState(
    val mode: MediaPlaybackMode = MediaPlaybackMode.IDLE,
    val isPlaying: Boolean = false,
    val isPaused: Boolean = false,
    val isBuffering: Boolean = false,
    val activeUtteranceId: String? = null,
    val speechRate: Float = 1.0f,
    val title: String = "轻巧音频播放器",
    val subtitle: String = "准备就绪",
    val sourceLabel: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val queue: List<AudioQueueItem> = emptyList(),
    val queueIndex: Int = -1,
    val repeatMode: AudioRepeatMode = AudioRepeatMode.LIST,
    val isShuffle: Boolean = false,
    val sleepTimerRemainingSec: Int? = null,
    val audioFormatLabel: String = "",
    val artworkBitmap: Bitmap? = null,
    val primaryColorArgb: Int = 0xFF3A4F9A.toInt(),
    val accentColorArgb: Int = 0xFF7B61FF.toInt(),
    val lrcLines: List<LrcLine> = emptyList(),
    val likedIds: Set<String> = emptySet(),
    val recentIds: List<String> = emptyList(),
    val errorMessage: String? = null
) {
    val hasActiveMedia: Boolean
        get() = mode != MediaPlaybackMode.IDLE && (isPlaying || isPaused || isBuffering)

    val isLive: Boolean
        get() = mode == MediaPlaybackMode.LIVE_RADIO

    val canSeek: Boolean
        get() = mode == MediaPlaybackMode.AUDIO_TRACK && durationMs > 0L

    val hasQueue: Boolean
        get() = queue.size > 1

    val currentItem: AudioQueueItem?
        get() = queue.getOrNull(queueIndex)

    val isCurrentLiked: Boolean
        get() = activeUtteranceId != null && activeUtteranceId in likedIds
}

object BackgroundMediaController {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(BackgroundMediaUiState())
    val state: StateFlow<BackgroundMediaUiState> = _state.asStateFlow()

    private var appContext: Context? = null
    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var pendingSpeak: (() -> Unit)? = null

    @Volatile
    var preferredTtsVoiceName: String = ""

    private var exoPlayer: ExoPlayer? = null
    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var sessionToken: Long = 0L
    private var currentIsLive: Boolean = false
    private var activeFallbackUrl: String? = null
    private var onActiveNotice: ((String) -> Unit)? = null

    private var audioFocusRequest: AudioFocusRequest? = null
    private var pausedByTransientFocus: Boolean = false

    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                pausedByTransientFocus = false
                if (_state.value.mode == MediaPlaybackMode.TTS) {
                    stopAll()
                } else if (_state.value.isPlaying || _state.value.isBuffering) {
                    pauseMedia()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (_state.value.isPlaying && _state.value.mode != MediaPlaybackMode.TTS) {
                    pausedByTransientFocus = true
                    pauseMedia()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                runCatching { exoPlayer?.volume = 0.25f }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                runCatching { exoPlayer?.volume = 1.0f }
                if (pausedByTransientFocus && _state.value.isPaused) {
                    pausedByTransientFocus = false
                    resumeMedia()
                }
            }
        }
    }

    @OptIn(UnstableApi::class)
    private fun ensureExoPlayer(ctx: Context): ExoPlayer {
        exoPlayer?.let { return it }
        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("LightToolbox/0.0.1.rc.01 (Android; Media3)")
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(12_000)
            .setAllowCrossProtocolRedirects(true)
        val dataSourceFactory = DefaultDataSource.Factory(ctx, httpFactory)
        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)
        val player = ExoPlayer.Builder(ctx)
            .setMediaSourceFactory(mediaSourceFactory)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                false
            )
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                val ctxLocal = appContext ?: return
                when (playbackState) {
                    Player.STATE_BUFFERING -> {
                        _state.update { it.copy(isBuffering = true) }
                        MediaPlaybackService.startOrUpdate(ctxLocal)
                    }
                    Player.STATE_READY -> {
                        val dur = if (currentIsLive) 0L else player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
                        val playing = player.playWhenReady && player.isPlaying
                        runCatching { AudioEffectsController.attachToSession(ctxLocal, player.audioSessionId) }
                        _state.update {
                            it.copy(
                                isPlaying = playing || player.playWhenReady,
                                isPaused = !player.playWhenReady,
                                isBuffering = false,
                                durationMs = if (dur > 0L) dur else it.durationMs,
                                errorMessage = null
                            )
                        }
                        MediaPlaybackService.startOrUpdate(ctxLocal)
                        if (player.playWhenReady) {
                            startProgressPolling(sessionToken)
                        }
                    }
                    Player.STATE_ENDED -> {
                        if (_state.value.mode != MediaPlaybackMode.IDLE) {
                            handleTrackCompleted(ctxLocal)
                        }
                    }
                    Player.STATE_IDLE -> Unit
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                val ctxLocal = appContext ?: return
                if (_state.value.mode == MediaPlaybackMode.TTS || _state.value.mode == MediaPlaybackMode.IDLE) return
                _state.update {
                    it.copy(
                        isPlaying = isPlaying,
                        isPaused = !isPlaying && player.playbackState != Player.STATE_BUFFERING && player.playbackState != Player.STATE_IDLE,
                        isBuffering = player.playbackState == Player.STATE_BUFFERING
                    )
                }
                MediaPlaybackService.startOrUpdate(ctxLocal)
                if (isPlaying) {
                    startProgressPolling(sessionToken)
                } else {
                    progressJob?.cancel()
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                if (_state.value.mode == MediaPlaybackMode.TTS || _state.value.mode == MediaPlaybackMode.IDLE) return
                val audioFormat = tracks.groups
                    .filter { it.type == C.TRACK_TYPE_AUDIO && it.isSelected }
                    .firstNotNullOfOrNull { g ->
                        (0 until g.length).firstOrNull { g.isTrackSelected(it) }?.let { g.getTrackFormat(it) }
                    }
                if (audioFormat != null) {
                    val label = AudioParsers.formatAudioFormatLabel(
                        mimeType = audioFormat.sampleMimeType,
                        bitrateBps = audioFormat.bitrate.takeIf { it > 0 } ?: audioFormat.averageBitrate,
                        sampleRateHz = audioFormat.sampleRate,
                        channelCount = audioFormat.channelCount,
                        isLive = currentIsLive
                    )
                    if (label.isNotBlank()) {
                        _state.update { it.copy(audioFormatLabel = label) }
                    }
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                val ctxLocal = appContext ?: return
                if (audioSessionId > 0) {
                    runCatching { AudioEffectsController.attachToSession(ctxLocal, audioSessionId) }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val ctxLocal = appContext ?: return
                val fallback = activeFallbackUrl
                if (!fallback.isNullOrBlank()) {
                    activeFallbackUrl = null
                    runCatching {
                        player.setMediaItem(MediaItem.fromUri(Uri.parse(fallback)))
                        player.prepare()
                        player.playWhenReady = true
                    }
                    return
                }
                progressJob?.cancel()
                val msg = if (currentIsLive) {
                    "该电台直播流暂时无法连接（可能网络波动或节点离线），请切换其他电台"
                } else {
                    "音频加载失败，请检查网络或更换音源"
                }
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isPaused = false,
                        isBuffering = false,
                        errorMessage = msg
                    )
                }
                abandonAudioFocus(ctxLocal)
                MediaPlaybackService.stop(ctxLocal)
                onActiveNotice?.invoke(msg)
            }
        })

        exoPlayer = player
        return player
    }

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.6f, 2.0f)
        _state.update { it.copy(speechRate = clamped) }
        if (_state.value.mode == MediaPlaybackMode.AUDIO_TRACK) {
            runCatching { exoPlayer?.setPlaybackSpeed(clamped) }
        }
        if (_state.value.hasActiveMedia) {
            appContext?.let { MediaPlaybackService.startOrUpdate(it) }
        }
    }

    fun cycleRepeatMode() {
        _state.update { cur ->
            val next = when (cur.repeatMode) {
                AudioRepeatMode.LIST -> AudioRepeatMode.ONE
                AudioRepeatMode.ONE -> AudioRepeatMode.OFF
                AudioRepeatMode.OFF -> AudioRepeatMode.LIST
            }
            cur.copy(repeatMode = next)
        }
    }

    fun toggleShuffle() {
        _state.update { it.copy(isShuffle = !it.isShuffle) }
    }

    fun ensureLibraryPrefsLoaded(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        _state.update { cur ->
            cur.copy(
                likedIds = AudioLibraryPrefs.loadLikedIds(ctx),
                recentIds = AudioLibraryPrefs.loadRecentIds(ctx)
            )
        }
    }

    fun toggleLikeTrack(context: Context, trackId: String): Boolean {
        val ctx = context.applicationContext
        appContext = ctx
        val updated = AudioLibraryPrefs.toggleLiked(ctx, trackId)
        _state.update { it.copy(likedIds = updated) }
        return trackId in updated
    }

    fun setLyricsForCurrent(context: Context, rawLrc: String) {
        val curId = _state.value.activeUtteranceId ?: return
        val lines = AudioParsers.parseLrcLyrics(rawLrc)
        AudioLibraryPrefs.saveCustomLyrics(context, curId, rawLrc)
        _state.update { it.copy(lrcLines = lines) }
    }

    fun playNextInQueue(item: AudioQueueItem) {
        _state.update { cur ->
            if (cur.queue.isEmpty()) return@update cur
            val mutable = cur.queue.filterNot { it.id == item.id }.toMutableList()
            val curIdx = mutable.indexOfFirst { it.id == cur.activeUtteranceId }
            val insertAt = (if (curIdx >= 0) curIdx + 1 else cur.queueIndex + 1).coerceIn(0, mutable.size)
            mutable.add(insertAt, item)
            val newCurIdx = mutable.indexOfFirst { it.id == cur.activeUtteranceId }.coerceAtLeast(0)
            cur.copy(queue = mutable, queueIndex = newCurIdx)
        }
    }

    fun removeFromQueue(index: Int) {
        _state.update { cur ->
            if (index !in cur.queue.indices || cur.queue.size <= 1) return@update cur
            val mutable = cur.queue.toMutableList()
            mutable.removeAt(index)
            val newIdx = when {
                index < cur.queueIndex -> cur.queueIndex - 1
                index == cur.queueIndex -> cur.queueIndex.coerceAtMost(mutable.lastIndex)
                else -> cur.queueIndex
            }
            cur.copy(queue = mutable, queueIndex = newIdx)
        }
    }

    fun moveInQueue(fromIndex: Int, toIndex: Int) {
        _state.update { cur ->
            if (fromIndex !in cur.queue.indices || toIndex !in cur.queue.indices || fromIndex == toIndex) {
                return@update cur
            }
            val mutable = cur.queue.toMutableList()
            val moved = mutable.removeAt(fromIndex)
            mutable.add(toIndex, moved)
            val newIdx = mutable.indexOfFirst { it.id == cur.activeUtteranceId }.coerceAtLeast(0)
            cur.copy(queue = mutable, queueIndex = newIdx)
        }
    }

    fun setSleepTimerMinutes(minutes: Int?) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        if (minutes == null || minutes <= 0) {
            _state.update { it.copy(sleepTimerRemainingSec = null) }
            return
        }
        var remaining = minutes.coerceIn(1, 240) * 60
        _state.update { it.copy(sleepTimerRemainingSec = remaining) }
        sleepTimerJob = scope.launch {
            while (isActive && remaining > 0) {
                delay(1_000L)
                remaining -= 1
                _state.update { it.copy(sleepTimerRemainingSec = remaining) }
            }
            if (isActive && remaining <= 0) {
                _state.update { it.copy(sleepTimerRemainingSec = null) }
                stopAll()
            }
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun isLocalUri(raw: String): Boolean {
        val lower = raw.trim().lowercase()
        return lower.startsWith("content://") || lower.startsWith("file://")
    }

    fun playQueue(
        context: Context,
        items: List<AudioQueueItem>,
        startIndex: Int,
        onNotice: (String) -> Unit = {}
    ) {
        if (items.isEmpty()) return
        val idx = startIndex.coerceIn(items.indices)
        val target = items[idx]
        val current = _state.value

        if (current.activeUtteranceId == target.id && (current.isPlaying || current.isPaused || current.isBuffering)) {
            togglePlayPause(context)
            return
        }

        val ctx = context.applicationContext
        appContext = ctx
        onActiveNotice = onNotice

        val rawUrl = target.streamUrl.trim()
        val local = isLocalUri(rawUrl)
        val primaryUrl: String
        val fallbackUrl: String?

        if (local) {
            primaryUrl = rawUrl
            fallbackUrl = null
        } else {
            val validHttp = SafeUrlValidator.normalizeAndValidateHttpUrl(rawUrl).getOrNull()?.toString()
            if (validHttp == null) {
                val msg = "该音频地址不安全或格式无效"
                _state.update { it.copy(errorMessage = msg) }
                onNotice(msg)
                return
            }
            // Prefer HTTPS upgrade first for remote HTTP podcast/radio streams, keep original HTTP as fallback
            if (!target.isLive && validHttp.startsWith("http://", ignoreCase = true)) {
                primaryUrl = "https://" + validHttp.substring(7)
                fallbackUrl = validHttp
            } else {
                primaryUrl = validHttp
                fallbackUrl = null
            }
        }

        stopInternal(keepSleepTimer = true, abandonFocus = false)
        requestAudioFocus(ctx)
        sessionToken++
        currentIsLive = target.isLive
        activeFallbackUrl = fallbackUrl

        val recentUpdated = AudioLibraryPrefs.recordRecent(ctx, target.id)
        val likedNow = AudioLibraryPrefs.loadLikedIds(ctx)
        val (seedPrimary, seedAccent) = LocalArtworkCache.paletteForSeed(target.id + target.title)
        val savedLrc = AudioLibraryPrefs.loadCustomLyrics(ctx, target.id)
        val initialLrc = savedLrc?.let { AudioParsers.parseLrcLyrics(it) }.orEmpty()
        val myToken = sessionToken

        _state.update {
            it.copy(
                mode = if (target.isLive) MediaPlaybackMode.LIVE_RADIO else MediaPlaybackMode.AUDIO_TRACK,
                isPlaying = false,
                isPaused = false,
                isBuffering = true,
                activeUtteranceId = target.id,
                title = target.title,
                subtitle = target.subtitle,
                sourceLabel = target.sourceLabel,
                positionMs = 0L,
                durationMs = if (target.isLive) 0L else target.durationHintMs,
                queue = items,
                queueIndex = idx,
                audioFormatLabel = if (target.isLive) "LIVE" else "",
                artworkBitmap = LocalArtworkCache.getCachedBitmap(rawUrl),
                primaryColorArgb = seedPrimary,
                accentColorArgb = seedAccent,
                lrcLines = initialLrc,
                likedIds = likedNow,
                recentIds = recentUpdated,
                errorMessage = null
            )
        }
        MediaPlaybackService.startOrUpdate(ctx)

        scope.launch {
            val visual = LocalArtworkCache.loadVisual(ctx, rawUrl, target.id + target.title)
            val sidecarLrc = if (initialLrc.isEmpty() && local) {
                LocalArtworkCache.loadEmbeddedLyrics(ctx, rawUrl)?.let { AudioParsers.parseLrcLyrics(it) }.orEmpty()
            } else {
                emptyList()
            }
            if (sessionToken == myToken) {
                _state.update {
                    it.copy(
                        artworkBitmap = visual.bitmap,
                        primaryColorArgb = visual.primaryArgb,
                        accentColorArgb = visual.accentArgb,
                        lrcLines = if (it.lrcLines.isEmpty() && sidecarLrc.isNotEmpty()) sidecarLrc else it.lrcLines
                    )
                }
                if (visual.bitmap != null) {
                    MediaPlaybackService.startOrUpdate(ctx)
                }
            }
        }

        runCatching {
            val player = ensureExoPlayer(ctx)
            player.volume = 1.0f
            player.setMediaItem(MediaItem.fromUri(Uri.parse(primaryUrl)))
            player.setPlaybackSpeed(if (target.isLive) 1.0f else _state.value.speechRate)
            player.prepare()
            player.playWhenReady = true
        }.onFailure { err ->
            stopInternal(keepSleepTimer = true, abandonFocus = true)
            val msg = err.message?.takeIf { it.isNotBlank() } ?: "无法启动播放"
            _state.update { it.copy(mode = MediaPlaybackMode.IDLE, errorMessage = msg) }
            onNotice(msg)
        }
    }

    fun togglePlayPause(context: Context? = appContext) {
        val cur = _state.value
        if (cur.mode == MediaPlaybackMode.TTS) {
            stopAll()
            return
        }
        if (cur.isPlaying || cur.isBuffering) {
            pauseMedia()
        } else if (cur.isPaused) {
            context?.let { appContext = it.applicationContext }
            resumeMedia()
        } else if (cur.currentItem != null && context != null) {
            playQueue(context, cur.queue, cur.queueIndex)
        }
    }

    fun pauseMedia() {
        val player = exoPlayer ?: return
        runCatching { player.playWhenReady = false }
        progressJob?.cancel()
        _state.update {
            it.copy(
                isPlaying = false,
                isPaused = true,
                isBuffering = false,
                positionMs = player.currentPosition.coerceAtLeast(0L)
            )
        }
        appContext?.let { MediaPlaybackService.startOrUpdate(it) }
    }

    fun resumeMedia() {
        val ctx = appContext ?: return
        val player = exoPlayer
        val cur = _state.value
        if (player == null || player.mediaItemCount == 0) {
            if (cur.currentItem != null) playQueue(ctx, cur.queue, cur.queueIndex)
            return
        }
        requestAudioFocus(ctx)
        runCatching {
            player.setPlaybackSpeed(if (cur.isLive) 1.0f else cur.speechRate)
            if (player.playbackState == Player.STATE_IDLE) {
                player.prepare()
            }
            player.playWhenReady = true
        }
        _state.update { it.copy(isPlaying = true, isPaused = false, errorMessage = null) }
        MediaPlaybackService.startOrUpdate(ctx)
        startProgressPolling(sessionToken)
    }

    fun seekTo(positionMs: Long) {
        val player = exoPlayer ?: return
        val cur = _state.value
        if (cur.isLive || cur.durationMs <= 0L) return
        val target = positionMs.coerceIn(0L, cur.durationMs)
        runCatching { player.seekTo(target) }
        _state.update { it.copy(positionMs = target) }
        appContext?.let { MediaPlaybackService.startOrUpdate(it) }
    }

    fun skipByMs(deltaMs: Long) {
        val cur = _state.value
        if (!cur.canSeek) return
        seekTo(cur.positionMs + deltaMs)
    }

    fun skipToNext(context: Context? = appContext) {
        val ctx = context?.applicationContext ?: appContext ?: return
        val cur = _state.value
        if (cur.queue.isEmpty()) return
        val nextIndex = if (cur.isShuffle && cur.queue.size > 1) {
            val candidates = cur.queue.indices.filter { it != cur.queueIndex }
            candidates.random()
        } else {
            if (cur.queueIndex + 1 < cur.queue.size) cur.queueIndex + 1 else 0
        }
        playQueue(ctx, cur.queue, nextIndex)
    }

    fun skipToPrevious(context: Context? = appContext) {
        val ctx = context?.applicationContext ?: appContext ?: return
        val cur = _state.value
        if (cur.queue.isEmpty()) return
        if (!cur.isLive && cur.positionMs > 4_000L) {
            seekTo(0L)
            return
        }
        val prevIndex = if (cur.queueIndex - 1 >= 0) cur.queueIndex - 1 else cur.queue.lastIndex
        playQueue(ctx, cur.queue, prevIndex)
    }

    private fun handleTrackCompleted(ctx: Context) {
        val cur = _state.value
        when {
            cur.mode == MediaPlaybackMode.AUDIO_TRACK && cur.repeatMode == AudioRepeatMode.ONE -> {
                seekTo(0L)
                resumeMedia()
            }
            cur.isShuffle && cur.queue.size > 1 && cur.repeatMode != AudioRepeatMode.OFF -> {
                val candidates = cur.queue.indices.filter { it != cur.queueIndex }
                playQueue(ctx, cur.queue, candidates.random())
            }
            cur.queue.size > 1 && cur.queueIndex + 1 < cur.queue.size -> {
                playQueue(ctx, cur.queue, cur.queueIndex + 1)
            }
            cur.queue.size > 1 && cur.repeatMode == AudioRepeatMode.LIST -> {
                playQueue(ctx, cur.queue, 0)
            }
            else -> {
                progressJob?.cancel()
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isPaused = false,
                        isBuffering = false,
                        positionMs = it.durationMs
                    )
                }
                abandonAudioFocus(ctx)
                MediaPlaybackService.stop(ctx)
            }
        }
    }

    fun speakText(
        context: Context,
        text: String,
        langCode: String,
        tagId: String = "tts",
        title: String = "语音朗读",
        onNotice: (String) -> Unit = {}
    ) {
        val ctx = context.applicationContext
        appContext = ctx
        val clean = text.trim()
        if (clean.isEmpty()) {
            onNotice("暂无可朗读内容")
            return
        }
        if (_state.value.isPlaying && _state.value.activeUtteranceId == tagId) {
            stopAll()
            return
        }
        stopAudioOnly()

        val preview = clean.take(60).replace('\n', ' ')
        val action: () -> Unit = {
            val engine = tts
            if (engine == null || !ttsReady) {
                onNotice("系统语音合成引擎初始化失败，请检查系统 TTS 设置")
                _state.update { it.copy(mode = MediaPlaybackMode.IDLE, isPlaying = false, activeUtteranceId = null) }
                MediaPlaybackService.stop(ctx)
            } else {
                val locale = mapLangCodeToLocale(langCode)
                val avail = engine.isLanguageAvailable(locale)
                if (avail == TextToSpeech.LANG_MISSING_DATA || avail == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.language = Locale.US
                    selectBestVoiceForLocale(engine, Locale.US)
                    onNotice("当前设备缺少 ${locale.displayLanguage} 语音包，已尝试默认引擎朗读")
                } else {
                    engine.language = locale
                    selectBestVoiceForLocale(engine, locale)
                }
                engine.setSpeechRate(_state.value.speechRate)
                val uid = "$tagId-${UUID.randomUUID()}"
                _state.update {
                    it.copy(
                        mode = MediaPlaybackMode.TTS,
                        isPlaying = true,
                        isPaused = false,
                        isBuffering = false,
                        activeUtteranceId = tagId,
                        title = title,
                        subtitle = preview,
                        sourceLabel = "TTS 高清朗读",
                        positionMs = 0L,
                        durationMs = 0L,
                        queue = emptyList(),
                        queueIndex = -1,
                        errorMessage = null
                    )
                }
                MediaPlaybackService.startOrUpdate(ctx)
                engine.speak(clean.take(2500), TextToSpeech.QUEUE_FLUSH, null, uid)
            }
        }

        if (tts == null) {
            pendingSpeak = action
            initTts(ctx, onNotice)
        } else if (!ttsReady) {
            pendingSpeak = action
        } else {
            action()
        }
    }

    private fun selectBestVoiceForLocale(engine: TextToSpeech, locale: Locale) {
        runCatching {
            val voices = engine.voices ?: return
            if (preferredTtsVoiceName.isNotBlank()) {
                val exact = voices.firstOrNull {
                    it.name == preferredTtsVoiceName && it.locale.language.equals(locale.language, true)
                }
                if (exact != null) {
                    engine.voice = exact
                    return
                }
            }
            val matching = voices.filter { v ->
                v.locale.language.equals(locale.language, ignoreCase = true)
            }
            if (matching.isEmpty()) return
            val best = matching.maxByOrNull { v ->
                var score = v.quality * 10
                val n = v.name.lowercase()
                if (v.locale.country.equals(locale.country, ignoreCase = true)) score += 350
                if ("neural" in n || "wavenet" in n || "natural" in n || "enhanced" in n || "network" in n) {
                    score += 500
                }
                if (v.quality >= Voice.QUALITY_HIGH) score += 200
                if (!v.isNetworkConnectionRequired) score += 40
                score
            }
            if (best != null) {
                engine.voice = best
            }
        }
    }

    fun playAudioUrlOrTts(
        context: Context,
        audioUrl: String?,
        fallbackText: String,
        fallbackLangCode: String,
        tagId: String = "audio",
        title: String = "音频试听",
        subtitle: String = "",
        sourceLabel: String = "真人原声",
        onNotice: (String) -> Unit = {}
    ) {
        val ctx = context.applicationContext
        appContext = ctx
        if (_state.value.isPlaying && _state.value.activeUtteranceId == tagId) {
            stopAll()
            return
        }
        val trimmedUrl = audioUrl?.trim().orEmpty()
        if (trimmedUrl.isBlank() || SafeUrlValidator.normalizeAndValidateHttpUrl(trimmedUrl).isFailure) {
            if (fallbackText.isNotBlank()) {
                speakText(ctx, fallbackText, fallbackLangCode, tagId, title, onNotice)
            } else {
                onNotice("暂无可用音频地址")
            }
            return
        }
        val item = AudioQueueItem(
            id = tagId,
            title = title,
            subtitle = subtitle.ifBlank { fallbackText.ifBlank { "在线音频" }.take(60) },
            streamUrl = trimmedUrl,
            sourceLabel = sourceLabel,
            isLive = false
        )
        playQueue(ctx, listOf(item), 0, onNotice)
    }

    fun stopAll() {
        stopInternal(keepSleepTimer = false, abandonFocus = true)
        _state.update {
            it.copy(
                mode = MediaPlaybackMode.IDLE,
                isPlaying = false,
                isPaused = false,
                isBuffering = false,
                activeUtteranceId = null,
                positionMs = 0L,
                durationMs = 0L,
                sleepTimerRemainingSec = null,
                errorMessage = null
            )
        }
        appContext?.let { MediaPlaybackService.stop(it) }
    }

    private fun stopInternal(keepSleepTimer: Boolean, abandonFocus: Boolean) {
        sessionToken++
        activeFallbackUrl = null
        progressJob?.cancel()
        progressJob = null
        if (!keepSleepTimer) {
            sleepTimerJob?.cancel()
            sleepTimerJob = null
        }
        stopAudioOnly()
        runCatching { tts?.stop() }
        pausedByTransientFocus = false
        if (abandonFocus) {
            appContext?.let { abandonAudioFocus(it) }
        }
    }

    private fun stopAudioOnly() {
        runCatching {
            exoPlayer?.stop()
            exoPlayer?.clearMediaItems()
        }
    }

    private fun startProgressPolling(token: Long) {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive && sessionToken == token && _state.value.isPlaying) {
                val player = exoPlayer
                if (player != null && !currentIsLive) {
                    val pos = player.currentPosition.coerceAtLeast(0L)
                    val dur = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
                    _state.update { cur ->
                        cur.copy(
                            positionMs = pos,
                            durationMs = if (dur > 0L) dur else cur.durationMs
                        )
                    }
                }
                delay(280L)
            }
        }
    }

    private fun requestAudioFocus(ctx: Context) {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = audioFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    PlatformAudioAttributes.Builder()
                        .setUsage(PlatformAudioAttributes.USAGE_MEDIA)
                        .setContentType(PlatformAudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setOnAudioFocusChangeListener(focusChangeListener)
                .build()
                .also { audioFocusRequest = it }
            am.requestAudioFocus(req)
        } else {
            @Suppress("DEPRECATION")
            am.requestAudioFocus(
                focusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
        }
    }

    private fun abandonAudioFocus(ctx: Context) {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
        } else {
            @Suppress("DEPRECATION")
            am.abandonAudioFocus(focusChangeListener)
        }
    }

    private fun initTts(ctx: Context, onNotice: (String) -> Unit) {
        tts = TextToSpeech(ctx) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _state.update { it.copy(isPlaying = true) }
                    }

                    override fun onDone(utteranceId: String?) {
                        _state.update {
                            it.copy(
                                mode = MediaPlaybackMode.IDLE,
                                isPlaying = false,
                                activeUtteranceId = null
                            )
                        }
                        appContext?.let { MediaPlaybackService.stop(it) }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _state.update {
                            it.copy(
                                mode = MediaPlaybackMode.IDLE,
                                isPlaying = false,
                                activeUtteranceId = null
                            )
                        }
                        appContext?.let { MediaPlaybackService.stop(it) }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        _state.update {
                            it.copy(
                                mode = MediaPlaybackMode.IDLE,
                                isPlaying = false,
                                activeUtteranceId = null
                            )
                        }
                        appContext?.let { MediaPlaybackService.stop(it) }
                    }
                })
                val queued = pendingSpeak
                pendingSpeak = null
                queued?.invoke()
            } else {
                ttsReady = false
                pendingSpeak = null
                _state.update {
                    it.copy(mode = MediaPlaybackMode.IDLE, isPlaying = false, activeUtteranceId = null)
                }
                MediaPlaybackService.stop(ctx)
                onNotice("当前设备未启用文字转语音引擎")
            }
        }
    }

    private fun mapLangCodeToLocale(code: String): Locale {
        val norm = code.trim().lowercase()
        return when {
            norm.startsWith("zh-tw") || norm.startsWith("zh-hk") -> Locale.TRADITIONAL_CHINESE
            norm.startsWith("zh") -> Locale.SIMPLIFIED_CHINESE
            norm.startsWith("en-gb") -> Locale.UK
            norm.startsWith("en") -> Locale.US
            norm.startsWith("ja") -> Locale.JAPANESE
            norm.startsWith("ko") -> Locale.KOREAN
            norm.startsWith("fr") -> Locale.FRENCH
            norm.startsWith("de") -> Locale.GERMAN
            norm.startsWith("it") -> Locale.ITALIAN
            else -> Locale.forLanguageTag(code)
        }
    }

    fun formatDurationMs(ms: Long): String = OnlineAudioParsers.formatDurationMs(ms)
}
