package com.example.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.os.PowerManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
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
    val sleepTimerRemainingSec: Int? = null,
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
}

object BackgroundMediaController {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(BackgroundMediaUiState())
    val state: StateFlow<BackgroundMediaUiState> = _state.asStateFlow()

    private var appContext: Context? = null
    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var pendingSpeak: (() -> Unit)? = null
    private var mediaPlayer: MediaPlayer? = null
    private var prepared: Boolean = false

    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var sessionToken: Long = 0L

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
                runCatching { mediaPlayer?.setVolume(0.25f, 0.25f) }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                runCatching { mediaPlayer?.setVolume(1.0f, 1.0f) }
                if (pausedByTransientFocus && _state.value.isPaused) {
                    pausedByTransientFocus = false
                    resumeMedia()
                }
            }
        }
    }

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.6f, 2.0f)
        _state.update { it.copy(speechRate = clamped) }
        if (_state.value.mode == MediaPlaybackMode.AUDIO_TRACK && prepared) {
            applyPlaybackSpeedToPlayer(clamped)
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

        // Tap active item -> toggle play/pause
        if (current.activeUtteranceId == target.id && (current.isPlaying || current.isPaused || current.isBuffering)) {
            togglePlayPause(context)
            return
        }

        val ctx = context.applicationContext
        appContext = ctx
        val validUrl = SafeUrlValidator.normalizeAndValidateHttpUrl(target.streamUrl).getOrNull()?.toString()
        if (validUrl == null) {
            _state.update { it.copy(errorMessage = "该音频地址不安全或格式无效") }
            onNotice("该音频地址不安全或格式无效")
            return
        }

        stopInternal(keepSleepTimer = true, abandonFocus = false)
        requestAudioFocus(ctx)
        val myToken = ++sessionToken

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
                errorMessage = null
            )
        }
        MediaPlaybackService.startOrUpdate(ctx)

        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(if (target.isLive) AudioAttributes.CONTENT_TYPE_MUSIC else AudioAttributes.CONTENT_TYPE_SPEECH)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setWakeMode(ctx, PowerManager.PARTIAL_WAKE_LOCK)
                setDataSource(validUrl)
                setOnPreparedListener { player ->
                    if (sessionToken != myToken) {
                        runCatching { player.release() }
                        return@setOnPreparedListener
                    }
                    prepared = true
                    val dur = if (target.isLive) 0L else runCatching { player.duration.toLong() }.getOrDefault(0L).coerceAtLeast(0L)
                    if (!target.isLive && _state.value.speechRate != 1.0f) {
                        applyPlaybackSpeedToPlayer(_state.value.speechRate)
                    }
                    player.start()
                    _state.update {
                        it.copy(
                            isPlaying = true,
                            isPaused = false,
                            isBuffering = false,
                            durationMs = if (dur > 0L) dur else it.durationMs,
                            errorMessage = null
                        )
                    }
                    MediaPlaybackService.startOrUpdate(ctx)
                    startProgressPolling(myToken)
                }
                setOnInfoListener { _, what, _ ->
                    if (sessionToken != myToken) return@setOnInfoListener false
                    when (what) {
                        MediaPlayer.MEDIA_INFO_BUFFERING_START -> {
                            _state.update { it.copy(isBuffering = true) }
                            true
                        }
                        MediaPlayer.MEDIA_INFO_BUFFERING_END -> {
                            _state.update { it.copy(isBuffering = false) }
                            true
                        }
                        else -> false
                    }
                }
                setOnCompletionListener { player ->
                    if (sessionToken != myToken) {
                        runCatching { player.release() }
                        return@setOnCompletionListener
                    }
                    handleTrackCompleted(ctx)
                }
                setOnErrorListener { player, _, _ ->
                    if (sessionToken == myToken) {
                        runCatching { player.release() }
                        if (mediaPlayer === player) mediaPlayer = null
                        prepared = false
                        progressJob?.cancel()
                        val msg = if (target.isLive) {
                            "该电台直播流暂时无法连接，请切换其他台重试"
                        } else {
                            "音频流加载失败，请检查网络或更换音源"
                        }
                        _state.update {
                            it.copy(
                                isPlaying = false,
                                isPaused = false,
                                isBuffering = false,
                                errorMessage = msg
                            )
                        }
                        abandonAudioFocus(ctx)
                        MediaPlaybackService.stop(ctx)
                        onNotice(msg)
                    } else {
                        runCatching { player.release() }
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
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
        val mp = mediaPlayer ?: return
        if (!prepared) {
            stopAll()
            return
        }
        runCatching {
            if (mp.isPlaying) mp.pause()
        }
        progressJob?.cancel()
        _state.update {
            it.copy(
                isPlaying = false,
                isPaused = true,
                isBuffering = false,
                positionMs = runCatching { mp.currentPosition.toLong() }.getOrDefault(it.positionMs)
            )
        }
        appContext?.let { MediaPlaybackService.startOrUpdate(it) }
    }

    fun resumeMedia() {
        val ctx = appContext ?: return
        val mp = mediaPlayer
        val cur = _state.value
        if (mp == null || !prepared) {
            val item = cur.currentItem ?: return
            playQueue(ctx, cur.queue, cur.queueIndex)
            return
        }
        requestAudioFocus(ctx)
        runCatching {
            if (cur.mode == MediaPlaybackMode.AUDIO_TRACK) {
                applyPlaybackSpeedToPlayer(cur.speechRate)
            }
            mp.start()
        }.onFailure {
            val item = cur.currentItem ?: return
            playQueue(ctx, cur.queue, cur.queueIndex)
            return
        }
        _state.update { it.copy(isPlaying = true, isPaused = false, isBuffering = false, errorMessage = null) }
        MediaPlaybackService.startOrUpdate(ctx)
        startProgressPolling(sessionToken)
    }

    fun seekTo(positionMs: Long) {
        val mp = mediaPlayer ?: return
        val cur = _state.value
        if (!prepared || cur.isLive || cur.durationMs <= 0L) return
        val target = positionMs.coerceIn(0L, cur.durationMs)
        runCatching { mp.seekTo(target.toInt()) }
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
        val nextIndex = if (cur.queueIndex + 1 < cur.queue.size) cur.queueIndex + 1 else 0
        playQueue(ctx, cur.queue, nextIndex)
    }

    fun skipToPrevious(context: Context? = appContext) {
        val ctx = context?.applicationContext ?: appContext ?: return
        val cur = _state.value
        if (cur.queue.isEmpty()) return
        if (!cur.isLive && cur.positionMs > 4_000L && prepared) {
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
                    onNotice("当前设备缺少 ${locale.displayLanguage} 语音包，已尝试默认引擎朗读")
                } else {
                    engine.language = locale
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
                        sourceLabel = "TTS 朗读",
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

    fun playAudioUrlOrTts(
        context: Context,
        audioUrl: String?,
        fallbackText: String,
        fallbackLangCode: String,
        tagId: String = "audio",
        title: String = "音频试听",
        subtitle: String = "",
        sourceLabel: String = "音频试听",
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
        prepared = false
        mediaPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        }
        mediaPlayer = null
    }

    private fun startProgressPolling(token: Long) {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive && sessionToken == token && _state.value.isPlaying) {
                val mp = mediaPlayer
                if (mp != null && prepared && !_state.value.isLive) {
                    val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L).coerceAtLeast(0L)
                    val dur = runCatching { mp.duration.toLong() }.getOrDefault(0L).coerceAtLeast(0L)
                    _state.update { cur ->
                        cur.copy(
                            positionMs = pos,
                            durationMs = if (dur > 0L) dur else cur.durationMs
                        )
                    }
                }
                delay(500L)
            }
        }
    }

    private fun applyPlaybackSpeedToPlayer(speed: Float) {
        val mp = mediaPlayer ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                val wasPlaying = mp.isPlaying
                val params = PlaybackParams().setSpeed(speed.coerceIn(0.6f, 2.0f))
                mp.playbackParams = params
                if (!wasPlaying && mp.isPlaying) mp.pause()
            }
        }
    }

    private fun requestAudioFocus(ctx: Context) {
        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val req = audioFocusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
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
            norm.startsWith("en") -> Locale.US
            norm.startsWith("ja") -> Locale.JAPANESE
            norm.startsWith("ko") -> Locale.KOREAN
            norm.startsWith("fr") -> Locale.FRENCH
            norm.startsWith("de") -> Locale.GERMAN
            norm.startsWith("it") -> Locale.ITALIAN
            else -> Locale.forLanguageTag(code)
        }
    }

    fun formatDurationMs(ms: Long): String = com.example.network.OnlineAudioParsers.formatDurationMs(ms)
}
