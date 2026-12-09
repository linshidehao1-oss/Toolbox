package com.example.ui.screens.tools.efficiency

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

private class ClickSynthEngine {
    private val sampleRate = 44100
    private val accentTrack: AudioTrack? = createStaticClickTrack(freqHz = 1240.0, durationMs = 26)
    private val normalTrack: AudioTrack? = createStaticClickTrack(freqHz = 780.0, durationMs = 22)

    private fun createStaticClickTrack(freqHz: Double, durationMs: Int): AudioTrack? = runCatching {
        val sampleCount = (sampleRate * durationMs) / 1000
        val pcm = ShortArray(sampleCount) { i ->
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 140.0)
            val wave = sin(2.0 * PI * freqHz * t)
            (wave * env * Short.MAX_VALUE * 0.85).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        val bytesCount = pcm.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bytesCount)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(pcm, 0, pcm.size)
        track
    }.getOrNull()

    fun play(isAccent: Boolean) {
        val target = if (isAccent) accentTrack else normalTrack
        if (target != null) {
            runCatching {
                if (target.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    target.stop()
                }
                target.reloadStaticData()
                target.play()
            }
        }
    }

    fun release() {
        runCatching { accentTrack?.release() }
        runCatching { normalTrack?.release() }
    }
}

private fun tempoLabel(bpm: Int): String = when {
    bpm < 60 -> "广板 Largo"
    bpm < 76 -> "慢板 Adagio"
    bpm < 108 -> "行板 Andante"
    bpm < 120 -> "中板 Moderato"
    bpm < 168 -> "快板 Allegro"
    else -> "急板 Presto"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MetronomeScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val synth = remember { ClickSynthEngine() }

    var bpm by remember { mutableIntStateOf(100) }
    var beatsPerBar by remember { mutableIntStateOf(4) }
    var soundEnabled by remember { mutableStateOf(true) }
    var vibrateAccent by remember { mutableStateOf(true) }
    var isRunning by remember { mutableStateOf(false) }
    var currentBeat by remember { mutableIntStateOf(0) } // 1..beatsPerBar, 0 = stopped

    val tapTimestamps = remember { mutableStateListOf<Long>() }

    DisposableEffect(isRunning, view) {
        val prev = view.keepScreenOn
        if (isRunning) view.keepScreenOn = true
        onDispose { view.keepScreenOn = prev }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                isRunning = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            synth.release()
        }
    }

    LaunchedEffect(isRunning, bpm, beatsPerBar, soundEnabled, vibrateAccent, hapticEnabled) {
        if (!isRunning) {
            currentBeat = 0
            return@LaunchedEffect
        }
        var beatIdx = 0
        var nextBeatMs = SystemClock.elapsedRealtime()
        while (isActive) {
            val activeBeat = (beatIdx % beatsPerBar) + 1
            val isAccent = activeBeat == 1 && beatsPerBar > 1
            currentBeat = activeBeat
            if (soundEnabled) {
                launch(Dispatchers.Default) {
                    synth.play(isAccent = isAccent)
                }
            }
            if (hapticEnabled && vibrateAccent && isAccent) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            beatIdx++
            val intervalMs = (60_000.0 / bpm).roundToInt().toLong().coerceAtLeast(150L)
            nextBeatMs += intervalMs
            val wait = (nextBeatMs - SystemClock.elapsedRealtime()).coerceAtLeast(10L)
            delay(wait)
        }
    }

    fun handleTapTempo() {
        val now = SystemClock.elapsedRealtime()
        val last = tapTimestamps.lastOrNull()
        if (last != null && now - last > 2200L) {
            tapTimestamps.clear()
        }
        tapTimestamps.add(now)
        if (tapTimestamps.size > 5) {
            tapTimestamps.removeAt(0)
        }
        if (tapTimestamps.size >= 2) {
            val intervals = tapTimestamps.zipWithNext { a, b -> b - a }
            val avgMs = intervals.average()
            if (avgMs > 0) {
                bpm = (60_000.0 / avgMs).roundToInt().coerceIn(40, 240)
            }
        }
        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    @Composable
    fun BeatDisplayCard() {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)),
            shadowElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = tempoLabel(bpm),
                    style = MaterialTheme.typography.labelLarge,
                    color = AccentViolet,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    IconButton(
                        onClick = { if (bpm > 40) bpm-- },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "减慢1 BPM")
                    }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = "$bpm",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 52.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("metronome_bpm_text")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "BPM",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }
                    IconButton(
                        onClick = { if (bpm < 240) bpm++ },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "加快1 BPM")
                    }
                }

                // Visual Beat Dots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (b in 1..beatsPerBar) {
                        val isLit = isRunning && currentBeat == b
                        val isAccentBeat = b == 1 && beatsPerBar > 1
                        val targetColor = when {
                            isLit && isAccentBeat -> AccentCoral
                            isLit -> AccentEmerald
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        val animColor by animateColorAsState(targetColor, label = "beat_dot")
                        Surface(
                            modifier = Modifier
                                .padding(horizontal = 6.dp)
                                .size(if (isAccentBeat) 28.dp else 22.dp),
                            shape = CircleShape,
                            color = animColor,
                            border = BorderStroke(
                                1.5.dp,
                                if (isAccentBeat) AccentCoral.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$b",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isLit) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = { handleTapTempo() },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("metronome_tap_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("轻敲测速")
                    }
                    Button(
                        onClick = { isRunning = !isRunning },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRunning) AccentCoral else AccentViolet
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("metronome_toggle_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isRunning) "停止节拍" else "开始打拍")
                    }
                }
            }
        }
    }

    @Composable
    fun SettingsCard() {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("速度滑杆 (40 - 240 BPM)", style = MaterialTheme.typography.titleMedium)
                Slider(
                    value = bpm.toFloat(),
                    onValueChange = { bpm = it.roundToInt().coerceIn(40, 240) },
                    valueRange = 40f..240f
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(60, 80, 100, 120, 150, 180).forEach { preset ->
                        FilterChip(
                            selected = bpm == preset,
                            onClick = { bpm = preset },
                            label = { Text("$preset") }
                        )
                    }
                }

                Text("拍号设置", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        1 to "1/4 无重音",
                        2 to "2/4 拍",
                        3 to "3/4 拍",
                        4 to "4/4 拍",
                        6 to "6/8 拍"
                    ).forEach { (beats, label) ->
                        FilterChip(
                            selected = beatsPerBar == beats,
                            onClick = { beatsPerBar = beats },
                            label = { Text(label) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("低延迟节拍音效", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = soundEnabled, onCheckedChange = { soundEnabled = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("重音首拍震动提示", style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = vibrateAccent, onCheckedChange = { vibrateAccent = it })
                }
            }
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "节拍器",
                isFavorite = isFavorite,
                hapticEnabled = hapticEnabled,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val isLandscape = maxWidth > maxHeight && maxWidth >= 520.dp
            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 960.dp)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        BeatDisplayCard()
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        SettingsCard()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 580.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    BeatDisplayCard()
                    SettingsCard()
                }
            }
        }
    }
}
