package com.example.service

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.network.SafeUrlValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import java.util.UUID

data class BackgroundMediaUiState(
    val isPlaying: Boolean = false,
    val activeUtteranceId: String? = null,
    val speechRate: Float = 1.0f,
    val title: String = "轻巧语音朗读",
    val subtitle: String = "朗读中"
)

object BackgroundMediaController {
    private val _state = MutableStateFlow(BackgroundMediaUiState())
    val state: StateFlow<BackgroundMediaUiState> = _state.asStateFlow()

    private var appContext: Context? = null
    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var pendingSpeak: (() -> Unit)? = null
    private var mediaPlayer: MediaPlayer? = null

    fun setSpeechRate(rate: Float) {
        val clamped = rate.coerceIn(0.6f, 2.0f)
        _state.update { it.copy(speechRate = clamped) }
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
                _state.update { it.copy(isPlaying = false, activeUtteranceId = null) }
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
                        isPlaying = true,
                        activeUtteranceId = tagId,
                        title = title,
                        subtitle = preview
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
        onNotice: (String) -> Unit = {}
    ) {
        val ctx = context.applicationContext
        appContext = ctx
        if (_state.value.isPlaying && _state.value.activeUtteranceId == tagId) {
            stopAll()
            return
        }
        val trimmedUrl = audioUrl?.trim().orEmpty()
        if (trimmedUrl.isBlank()) {
            speakText(ctx, fallbackText, fallbackLangCode, tagId, title, onNotice)
            return
        }
        val validUrl = SafeUrlValidator.normalizeAndValidateHttpUrl(trimmedUrl).getOrNull()?.toString()
        if (validUrl == null) {
            speakText(ctx, fallbackText, fallbackLangCode, tagId, title, onNotice)
            return
        }

        stopAll()
        _state.update {
            it.copy(
                isPlaying = true,
                activeUtteranceId = tagId,
                title = title,
                subtitle = fallbackText.ifBlank { "在线音频播放中" }.take(60)
            )
        }
        MediaPlaybackService.startOrUpdate(ctx)

        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(validUrl)
                setOnPreparedListener { player ->
                    if (_state.value.activeUtteranceId == tagId) {
                        player.start()
                    } else {
                        runCatching { player.release() }
                    }
                }
                setOnCompletionListener {
                    if (_state.value.activeUtteranceId == tagId) {
                        _state.update { it.copy(isPlaying = false, activeUtteranceId = null) }
                        MediaPlaybackService.stop(ctx)
                    }
                    runCatching { it.release() }
                    if (mediaPlayer === it) mediaPlayer = null
                }
                setOnErrorListener { player, _, _ ->
                    runCatching { player.release() }
                    if (mediaPlayer === player) mediaPlayer = null
                    _state.update { it.copy(isPlaying = false, activeUtteranceId = null) }
                    if (fallbackText.isNotBlank()) {
                        speakText(ctx, fallbackText, fallbackLangCode, tagId, title, onNotice)
                    } else {
                        MediaPlaybackService.stop(ctx)
                        onNotice("音频加载失败，请检查网络连接")
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        }.onFailure {
            stopAudioOnly()
            if (fallbackText.isNotBlank()) {
                speakText(ctx, fallbackText, fallbackLangCode, tagId, title, onNotice)
            } else {
                MediaPlaybackService.stop(ctx)
                onNotice("无法播放该音频")
            }
        }
    }

    fun stopAll() {
        stopAudioOnly()
        runCatching { tts?.stop() }
        _state.update { it.copy(isPlaying = false, activeUtteranceId = null) }
        appContext?.let { MediaPlaybackService.stop(it) }
    }

    private fun stopAudioOnly() {
        mediaPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        mediaPlayer = null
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
                        _state.update { it.copy(isPlaying = false, activeUtteranceId = null) }
                        appContext?.let { MediaPlaybackService.stop(it) }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _state.update { it.copy(isPlaying = false, activeUtteranceId = null) }
                        appContext?.let { MediaPlaybackService.stop(it) }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        _state.update { it.copy(isPlaying = false, activeUtteranceId = null) }
                        appContext?.let { MediaPlaybackService.stop(it) }
                    }
                })
                val queued = pendingSpeak
                pendingSpeak = null
                queued?.invoke()
            } else {
                ttsReady = false
                pendingSpeak = null
                _state.update { it.copy(isPlaying = false, activeUtteranceId = null) }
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
}
