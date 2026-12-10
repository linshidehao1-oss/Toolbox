package com.example.ui.screens.tools.games

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.random.Random

private enum class MoleKind(val title: String, val badge: String) {
    NORMAL("地鼠", "+10"),
    GOLDEN("金鼠", "+30"),
    BOMB("炸弹", "-20")
}

private data class HoleSlot(
    val kind: MoleKind? = null,
    val expiresAtElapsedMs: Long = 0L,
    val hitFlashMs: Long = 0L,
    val lastFeedbackText: String = ""
)

private enum class WhackState { READY, RUNNING, FINISHED }

@Composable
fun WhackAMoleGameScreen(
    bestScore: Int,
    onSaveBestScore: (Int) -> Unit,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var state by remember { mutableStateOf(WhackState.READY) }
    var holes by remember { mutableStateOf(List(9) { HoleSlot() }) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var remainingMs by remember { mutableLongStateOf(30_000L) }
    var localBest by remember(bestScore) { mutableIntStateOf(bestScore) }
    var clockElapsedMs by remember { mutableLongStateOf(0L) }
    var isPausedByLifecycle by remember { mutableStateOf(false) }
    var finishedAtMs by remember { mutableLongStateOf(0L) }

    fun startGame() {
        holes = List(9) { HoleSlot() }
        score = 0
        combo = 0
        remainingMs = 30_000L
        clockElapsedMs = 0L
        state = WhackState.RUNNING
    }

    val currentState by rememberUpdatedState(state)
    val currentHapticEnabled by rememberUpdatedState(hapticEnabled)

    fun whackOrStart(index: Int) {
        when (currentState) {
            WhackState.READY -> {
                startGame()
                if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                return
            }
            WhackState.FINISHED -> {
                if (SystemClock.elapsedRealtime() - finishedAtMs > 320L) {
                    startGame()
                    if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                return
            }
            WhackState.RUNNING -> Unit
        }

        val slot = holes[index]
        val kind = slot.kind ?: return
        val multiplier = if (combo >= 5) 2 else 1

        val (delta, feedback) = when (kind) {
            MoleKind.NORMAL -> {
                combo += 1
                val pts = 10 * multiplier
                pts to "+$pts"
            }
            MoleKind.GOLDEN -> {
                combo += 1
                val pts = 30 * multiplier
                pts to "+$pts"
            }
            MoleKind.BOMB -> {
                combo = 0
                -20 to "-20"
            }
        }

        score = (score + delta).coerceAtLeast(0)
        if (score > localBest) {
            localBest = score
            onSaveBestScore(score)
        }

        val updated = holes.toMutableList()
        updated[index] = HoleSlot(
            kind = null,
            expiresAtElapsedMs = 0L,
            hitFlashMs = clockElapsedMs + 280L,
            lastFeedbackText = feedback
        )
        holes = updated

        if (currentHapticEnabled) {
            haptic.performHapticFeedback(
                if (kind == MoleKind.BOMB) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
            )
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> isPausedByLifecycle = true
                Lifecycle.Event.ON_START -> isPausedByLifecycle = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state, isPausedByLifecycle) {
        if (state != WhackState.RUNNING || isPausedByLifecycle) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        var nextSpawnAt = clockElapsedMs + 120L
        while (state == WhackState.RUNNING && !isPausedByLifecycle) {
            val nowNanos = withFrameNanos { it }
            val dt = ((nowNanos - lastNanos) / 1_000_000L).coerceIn(1L, 80L)
            lastNanos = nowNanos
            clockElapsedMs += dt
            remainingMs = (remainingMs - dt).coerceAtLeast(0L)

            if (remainingMs <= 0L) {
                holes = List(9) { HoleSlot() }
                finishedAtMs = SystemClock.elapsedRealtime()
                state = WhackState.FINISHED
                if (score > 0) onSaveBestScore(score)
                if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                break
            }

            var holesChanged = false
            val updated = holes.map { slot ->
                val expired = slot.kind != null && clockElapsedMs >= slot.expiresAtElapsedMs
                val flashExpired = slot.hitFlashMs != 0L && clockElapsedMs >= slot.hitFlashMs
                if (expired || flashExpired) holesChanged = true
                slot.copy(
                    kind = if (expired) null else slot.kind,
                    hitFlashMs = if (flashExpired) 0L else slot.hitFlashMs,
                    lastFeedbackText = if (flashExpired) "" else slot.lastFeedbackText
                )
            }.toMutableList()

            val progress = 1f - (remainingMs / 30_000f)
            if (clockElapsedMs >= nextSpawnAt) {
                val emptyIndices = updated.indices.filter { updated[it].kind == null }
                if (emptyIndices.isNotEmpty()) {
                    val pickIdx = emptyIndices.random()
                    val roll = Random.nextFloat()
                    val kind = when {
                        roll < 0.16f -> MoleKind.GOLDEN
                        roll < 0.30f -> MoleKind.BOMB
                        else -> MoleKind.NORMAL
                    }
                    val stayDuration = (1150L - (progress * 480f).toLong()).coerceAtLeast(560L)
                    updated[pickIdx] = HoleSlot(
                        kind = kind,
                        expiresAtElapsedMs = clockElapsedMs + stayDuration
                    )
                    holesChanged = true
                }
                val spawnInterval = (660L - (progress * 320f).toLong()).coerceAtLeast(300L)
                nextSpawnAt = clockElapsedMs + spawnInterval
            }

            if (holesChanged) holes = updated
        }
    }

    val feverActive = combo >= 5
    val secLeft = ((remainingMs + 999L) / 1000L).toInt()

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "极速打地鼠",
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
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("本局得分", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "$score",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("whack_score_text")
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("连击加成", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = if (feverActive) "${combo}连 · 2X" else "${combo}连击",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (feverActive) AccentOrange else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("历史最高", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "$localBest",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = AccentEmerald
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = { (remainingMs / 30_000f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (secLeft <= 5) AccentCoral else AccentEmerald
                            )
                            Text(
                                text = "${secLeft}s",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (secLeft <= 5) AccentCoral else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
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
                            .padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.widthIn(max = 420.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            for (row in 0 until 3) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    for (col in 0 until 3) {
                                        val idx = row * 3 + col
                                        val slot = holes[idx]
                                        val targetBg = when (slot.kind) {
                                            MoleKind.NORMAL -> AccentEmerald.copy(alpha = 0.2f)
                                            MoleKind.GOLDEN -> AccentAmber.copy(alpha = 0.28f)
                                            MoleKind.BOMB -> AccentCoral.copy(alpha = 0.24f)
                                            null -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                        }
                                        val bg by animateColorAsState(targetValue = targetBg, label = "hole_bg_$idx")
                                        val borderColor = when (slot.kind) {
                                            MoleKind.NORMAL -> AccentEmerald
                                            MoleKind.GOLDEN -> AccentAmber
                                            MoleKind.BOMB -> AccentCoral
                                            null -> MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                        }

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(20.dp))
                                                .background(bg)
                                                // Finger-down instant whack detection (zero release latency!)
                                                .pointerInput(idx) {
                                                    awaitEachGesture {
                                                        val down = awaitFirstDown(requireUnconsumed = false)
                                                        down.consume()
                                                        whackOrStart(idx)
                                                    }
                                                }
                                                .testTag("whack_hole_$idx"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            when (val k = slot.kind) {
                                                MoleKind.NORMAL -> MoleVisual(k.title, k.badge, AccentEmerald)
                                                MoleKind.GOLDEN -> MoleVisual(k.title, k.badge, AccentAmber)
                                                MoleKind.BOMB -> MoleVisual(k.title, k.badge, AccentCoral)
                                                null -> {
                                                    if (slot.lastFeedbackText.isNotEmpty()) {
                                                        Text(
                                                            text = slot.lastFeedbackText,
                                                            fontFamily = JetBrainsMonoFamily,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = if (slot.lastFeedbackText.startsWith("-")) AccentCoral else AccentEmerald
                                                        )
                                                    } else {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth(0.55f)
                                                                .height(10.dp)
                                                                .clip(CircleShape)
                                                                .background(borderColor.copy(alpha = 0.35f))
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (state != WhackState.RUNNING) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(20.dp)
                                    .pointerInput(Unit) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            down.consume()
                                            whackOrStart(0)
                                        }
                                    },
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (state == WhackState.READY) "轻触洞口开始 30 秒挑战" else "时间到 · 本局 $score 分",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "按下即命中 · 金鼠 +30 · 避开炸弹 · 5 连击双倍",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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

@Composable
private fun MoleVisual(
    label: String,
    badge: String,
    circleColor: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.56f)
                .aspectRatio(1f)
                .clip(CircleShape)
                .background(circleColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = badge,
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = circleColor
        )
    }
}
