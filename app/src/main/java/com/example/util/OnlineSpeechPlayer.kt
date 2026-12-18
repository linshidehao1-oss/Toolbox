package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.network.SafeUrlValidator
import java.util.Locale
import java.util.UUID

@Stable
class OnlineSpeechPlayer(private val context: Context) {

    var isPlaying by mutableStateOf(false)
        private set

    var activeUtteranceId by mutableStateOf<String?>(null)
        private set

    var speechRate by mutableFloatStateOf(1.0f)

    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var pendingSpeak: (() -> Unit)? = null
    private var mediaPlayer: MediaPlayer? = null

    fun speakText(
        text: String,
        langCode: String,
        tagId: String = "tts",
        onNotice: (String) -> Unit = {}
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) {
            onNotice("暂无可朗读内容")
            return
        }
        if (isPlaying && activeUtteranceId == tagId) {
            stopAll()
            return
        }
        stopAudioOnly()

        val action: () -> Unit = {
            val engine = tts
            if (engine == null || !ttsReady) {
                onNotice("系统语音合成引擎初始化失败，请检查系统 TTS 设置")
                isPlaying = false
                activeUtteranceId = null
            } else {
                val locale = mapLangCodeToLocale(langCode)
                val avail = engine.isLanguageAvailable(locale)
                if (avail == TextToSpeech.LANG_MISSING_DATA || avail == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.language = Locale.US
                    onNotice("当前设备缺少 ${locale.displayLanguage} 语音包，已尝试默认引擎朗读")
                } else {
                    engine.language = locale
                }
                engine.setSpeechRate(speechRate)
                val uid = "$tagId-${UUID.randomUUID()}"
                activeUtteranceId = tagId
                isPlaying = true
                engine.speak(clean.take(2500), TextToSpeech.QUEUE_FLUSH, null, uid)
            }
        }

        if (tts == null) {
            pendingSpeak = action
            initTts(onNotice)
        } else if (!ttsReady) {
            pendingSpeak = action
        } else {
            action()
        }
    }

    fun playAudioUrlOrTts(
        audioUrl: String?,
        fallbackText: String,
        fallbackLangCode: String,
        tagId: String = "audio",
        onNotice: (String) -> Unit = {}
    ) {
        if (isPlaying && activeUtteranceId == tagId) {
            stopAll()
            return
        }
        val trimmedUrl = audioUrl?.trim().orEmpty()
        if (trimmedUrl.isBlank()) {
            speakText(fallbackText, fallbackLangCode, tagId, onNotice)
            return
        }
        val validUrl = SafeUrlValidator.normalizeAndValidateHttpUrl(trimmedUrl).getOrNull()?.toString()
        if (validUrl == null) {
            speakText(fallbackText, fallbackLangCode, tagId, onNotice)
            return
        }

        stopAll()
        activeUtteranceId = tagId
        isPlaying = true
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
                    if (activeUtteranceId == tagId) {
                        player.start()
                    } else {
                        runCatching { player.release() }
                    }
                }
                setOnCompletionListener {
                    if (activeUtteranceId == tagId) {
                        this@OnlineSpeechPlayer.isPlaying = false
                        this@OnlineSpeechPlayer.activeUtteranceId = null
                    }
                    runCatching { it.release() }
                    if (mediaPlayer === it) mediaPlayer = null
                }
                setOnErrorListener { player, _, _ ->
                    runCatching { player.release() }
                    if (mediaPlayer === player) mediaPlayer = null
                    this@OnlineSpeechPlayer.isPlaying = false
                    this@OnlineSpeechPlayer.activeUtteranceId = null
                    if (fallbackText.isNotBlank()) {
                        speakText(fallbackText, fallbackLangCode, tagId, onNotice)
                    } else {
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
                speakText(fallbackText, fallbackLangCode, tagId, onNotice)
            } else {
                onNotice("无法播放该音频")
            }
        }
    }

    fun stopAll() {
        stopAudioOnly()
        runCatching { tts?.stop() }
        isPlaying = false
        activeUtteranceId = null
    }

    fun release() {
        pendingSpeak = null
        stopAll()
        runCatching { tts?.shutdown() }
        tts = null
        ttsReady = false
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

    private fun initTts(onNotice: (String) -> Unit) {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        isPlaying = true
                    }

                    override fun onDone(utteranceId: String?) {
                        isPlaying = false
                        activeUtteranceId = null
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        isPlaying = false
                        activeUtteranceId = null
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        isPlaying = false
                        activeUtteranceId = null
                    }
                })
                val queued = pendingSpeak
                pendingSpeak = null
                queued?.invoke()
            } else {
                ttsReady = false
                pendingSpeak = null
                isPlaying = false
                activeUtteranceId = null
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

@Composable
fun rememberOnlineSpeechPlayer(): OnlineSpeechPlayer {
    val context = LocalContext.current
    val player = remember(context) { OnlineSpeechPlayer(context) }
    DisposableEffect(player) {
        onDispose {
            player.release()
        }
    }
    return player
}
