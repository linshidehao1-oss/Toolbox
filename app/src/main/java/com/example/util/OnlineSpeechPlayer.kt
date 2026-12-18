package com.example.util

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.example.service.BackgroundMediaController
import com.example.service.BackgroundMediaUiState

@Stable
class OnlineSpeechPlayer(private val context: Context) {

    internal val mediaState = mutableStateOf(BackgroundMediaController.state.value)

    val isPlaying: Boolean
        get() = mediaState.value.isPlaying

    val activeUtteranceId: String?
        get() = mediaState.value.activeUtteranceId

    var speechRate: Float
        get() = mediaState.value.speechRate
        set(value) {
            BackgroundMediaController.setSpeechRate(value)
        }

    fun speakText(
        text: String,
        langCode: String,
        tagId: String = "tts",
        onNotice: (String) -> Unit = {}
    ) {
        BackgroundMediaController.speakText(
            context = context,
            text = text,
            langCode = langCode,
            tagId = tagId,
            title = "轻巧语音朗读",
            onNotice = onNotice
        )
    }

    fun playAudioUrlOrTts(
        audioUrl: String?,
        fallbackText: String,
        fallbackLangCode: String,
        tagId: String = "audio",
        onNotice: (String) -> Unit = {}
    ) {
        BackgroundMediaController.playAudioUrlOrTts(
            context = context,
            audioUrl = audioUrl,
            fallbackText = fallbackText,
            fallbackLangCode = fallbackLangCode,
            tagId = tagId,
            title = "音频试听",
            onNotice = onNotice
        )
    }

    fun stopAll() {
        BackgroundMediaController.stopAll()
    }
}

@Composable
fun rememberOnlineSpeechPlayer(): OnlineSpeechPlayer {
    val context = LocalContext.current
    val player = remember(context) { OnlineSpeechPlayer(context) }
    LaunchedEffect(player) {
        BackgroundMediaController.state.collect { next: BackgroundMediaUiState ->
            player.mediaState.value = next
        }
    }
    return player
}
