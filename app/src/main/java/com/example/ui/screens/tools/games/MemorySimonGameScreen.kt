package com.example.ui.screens.tools.games

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentSky
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.security.SecureRandom

private enum class SimonPhase { IDLE, SHOWING, PLAYER_TURN, GAME_OVER }

private data class SimonPadSpec(
    val id: Int,
    val label: String,
    val color: Color,
    val tone: Int
)

private val simonPads = listOf(
    SimonPadSpec(0, "绿 · C", AccentEmerald, ToneGenerator.TONE_DTMF_1),
    SimonPadSpec(1, "红 · D", AccentCoral, ToneGenerator.TONE_DTMF_3),
    SimonPadSpec(2, "蓝 · E", AccentSky, ToneGenerator.TONE_DTMF_5),
    SimonPadSpec(3, "黄 · G", AccentAmber, ToneGenerator.TONE_DTMF_7)
)

@Composable
fun MemorySimonGameScreen(
    bestRound: Int,
    onSaveBestRound: (Int) -> Unit,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var phase by remember { mutableStateOf(SimonPhase.IDLE) }
    var sequence by remember { mutableStateOf<List<Int>>(emptyList()) }
    var playerStep by remember { mutableIntStateOf(0) }
    var litPadId by remember { mutableStateOf<Int?>(null) }
    var completedRounds by remember { mutableIntStateOf(0) }
    var localBest by remember(bestRound) { mutableIntStateOf(bestRound) }
    var soundEnabled by remember { mutableStateOf(true) }
    var gameOverAtMs by remember { mutableLongStateOf(0L) }
    var lastRoundSequence by remember { mutableStateOf<List<Int>>(emptyList()) }
    val secureRandom = remember { SecureRandom() }

    val toneGen = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 65) }.getOrNull()
    }

    fun playToneSafely(tone: Int, durationMs: Int) {
        if (!soundEnabled) return
        runCatching { toneGen?.startTone(tone, durationMs) }
    }

    fun generateFreshSequence(stepCount: Int, previous: List<Int>): List<Int> {
        var candidate: List<Int>
        var attempts = 0
        do {
            candidate = buildList(stepCount) {
                for (i in 0 until stepCount) {
                    var next = secureRandom.nextInt(4)
                    // Avoid 3 identical pads in a row for better musical feel
                    if (i >= 2 && this[i - 1] == next && this[i - 2] == next) {
                        next = (next + 1 + secureRandom.nextInt(3)) % 4
                    }
                    add(next)
                }
            }
            attempts++
        } while (attempts < 8 && (candidate == previous || (previous.isNotEmpty() && candidate.first() == previous.first())))
        return candidate
    }

    fun startNewGame() {
        completedRounds = 0
        playerStep = 0
        litPadId = null
        val fresh = generateFreshSequence(stepCount = 2, previous = lastRoundSequence)
        lastRoundSequence = fresh
        sequence = fresh
        phase = SimonPhase.SHOWING
    }

    val currentPhase by rememberUpdatedState(phase)
    val currentHapticEnabled by rememberUpdatedState(hapticEnabled)

    DisposableEffect(lifecycleOwner, toneGen) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && phase == SimonPhase.SHOWING) {
                litPadId = null
                phase = SimonPhase.IDLE
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { toneGen?.release() }
        }
    }

    LaunchedEffect(phase, sequence) {
        if (phase != SimonPhase.SHOWING) return@LaunchedEffect
        val stepDuration = (520L - sequence.size * 22L).coerceAtLeast(220L)
        delay(320L)
        for (padId in sequence) {
            if (phase != SimonPhase.SHOWING) return@LaunchedEffect
            litPadId = padId
            playToneSafely(simonPads[padId].tone, (stepDuration * 0.7f).toInt())
            delay(stepDuration)
            litPadId = null
            delay(130L)
        }
        if (phase == SimonPhase.SHOWING) {
            playerStep = 0
            phase = SimonPhase.PLAYER_TURN
        }
    }

    fun onPadTouchDown(padId: Int) {
        when (currentPhase) {
            SimonPhase.IDLE -> {
                startNewGame()
                return
            }
            SimonPhase.GAME_OVER -> {
                if (SystemClock.elapsedRealtime() - gameOverAtMs > 320L) {
                    startNewGame()
                }
                return
            }
            SimonPhase.SHOWING -> return
            SimonPhase.PLAYER_TURN -> Unit
        }

        litPadId = padId
        playToneSafely(simonPads[padId].tone, 150)
        if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

        scope.launch {
            delay(140L)
            if (litPadId == padId) litPadId = null
        }

        val expected = sequence[playerStep]
        if (padId != expected) {
            playToneSafely(ToneGenerator.TONE_PROP_NACK, 260)
            gameOverAtMs = SystemClock.elapsedRealtime()
            phase = SimonPhase.GAME_OVER
            if (completedRounds > 0) onSaveBestRound(completedRounds)
            if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            return
        }

        val nextStep = playerStep + 1
        if (nextStep >= sequence.size) {
            completedRounds += 1
            if (completedRounds > localBest) {
                localBest = completedRounds
                onSaveBestRound(localBest)
            }
            val nextLen = (completedRounds + 2).coerceAtMost(14)
            val fresh = generateFreshSequence(stepCount = nextLen, previous = sequence)
            lastRoundSequence = fresh
            sequence = fresh
            phase = SimonPhase.SHOWING
        } else {
            playerStep = nextStep
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "色彩记忆闪",
                isFavorite = isFavorite,
                hapticEnabled = hapticEnabled,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("已通过轮数", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "$completedRounds 轮",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("simon_round_text")
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { soundEnabled = !soundEnabled },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                                    contentDescription = if (soundEnabled) "关闭音效" else "开启音效",
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (soundEnabled) "音效开" else "静音",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("最高纪录", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "$localBest 轮",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = AccentEmerald
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    val statusText = when (phase) {
                        SimonPhase.IDLE -> "每关全新随机路径 · 轻触任意色块开始"
                        SimonPhase.SHOWING -> "请记住第 ${completedRounds + 1} 关随机顺序 (${sequence.size} 步)…"
                        SimonPhase.PLAYER_TURN -> "轮到你了：请按下第 ${playerStep + 1} / ${sequence.size} 步"
                        SimonPhase.GAME_OVER -> "记错顺序啦（通过 $completedRounds 轮）· 轻触任意色块重开"
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.widthIn(max = 420.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            for (row in 0 until 2) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    for (col in 0 until 2) {
                                        val pad = simonPads[row * 2 + col]
                                        val isLit = litPadId == pad.id
                                        val bgColor by animateColorAsState(
                                            targetValue = if (isLit) pad.color else pad.color.copy(alpha = 0.24f),
                                            animationSpec = tween(75),
                                            label = "simon_pad_${pad.id}"
                                        )

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(24.dp))
                                                .background(bgColor)
                                                .pointerInput(pad.id) {
                                                    awaitEachGesture {
                                                        val down = awaitFirstDown(requireUnconsumed = false)
                                                        down.consume()
                                                        onPadTouchDown(pad.id)
                                                    }
                                                }
                                                .testTag("simon_pad_${pad.id}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = pad.label,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isLit) Color.White else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
