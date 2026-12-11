package com.example.ui.screens.tools.games

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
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
import kotlin.math.roundToInt
import kotlin.random.Random

private enum class MoleKind { NORMAL, GOLDEN, BOMB }

private data class HoleSlot(
    val kind: MoleKind? = null,
    val spawnedAtMs: Long = 0L,
    val expiresAtMs: Long = 0L,
    val hitKind: MoleKind? = null,
    val hitAtMs: Long = 0L,
    val popupUntilMs: Long = 0L,
    val popupText: String = "",
    val popupPositive: Boolean = true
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
    var endedByBomb by remember { mutableStateOf(false) }

    fun startGame() {
        holes = List(9) { HoleSlot() }
        score = 0
        combo = 0
        remainingMs = 30_000L
        clockElapsedMs = 0L
        endedByBomb = false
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
        if (kind == MoleKind.BOMB) {
            combo = 0
            endedByBomb = true
            finishedAtMs = SystemClock.elapsedRealtime()
            val updated = holes.toMutableList()
            updated[index] = HoleSlot(
                kind = null,
                hitKind = MoleKind.BOMB,
                hitAtMs = clockElapsedMs,
                popupUntilMs = clockElapsedMs + 600L,
                popupText = "踩到炸弹!",
                popupPositive = false
            )
            holes = updated
            state = WhackState.FINISHED
            if (score > 0) onSaveBestScore(score)
            if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            return
        }

        val multiplier = if (combo >= 5) 2 else 1
        val (delta, feedback) = when (kind) {
            MoleKind.NORMAL -> {
                combo += 1
                val pts = 10 * multiplier
                val tag = if (combo >= 5) "+$pts (${combo}连!)" else "+$pts"
                pts to tag
            }
            MoleKind.GOLDEN -> {
                combo += 1
                val pts = 30 * multiplier
                val tag = if (combo >= 5) "+$pts 金鼠!" else "+$pts"
                pts to tag
            }
            MoleKind.BOMB -> 0 to ""
        }

        score = (score + delta).coerceAtLeast(0)
        if (score > localBest) {
            localBest = score
            onSaveBestScore(score)
        }

        val updated = holes.toMutableList()
        updated[index] = HoleSlot(
            kind = null,
            hitKind = kind,
            hitAtMs = clockElapsedMs,
            popupUntilMs = clockElapsedMs + 480L,
            popupText = feedback,
            popupPositive = true
        )
        holes = updated

        if (currentHapticEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                val expired = slot.kind != null && clockElapsedMs >= slot.expiresAtMs
                val hitAnimExpired = slot.hitKind != null && (clockElapsedMs - slot.hitAtMs) >= 240L
                val popupExpired = slot.popupUntilMs != 0L && clockElapsedMs >= slot.popupUntilMs
                if (expired || hitAnimExpired || popupExpired) holesChanged = true
                slot.copy(
                    kind = if (expired) null else slot.kind,
                    hitKind = if (hitAnimExpired) null else slot.hitKind,
                    popupUntilMs = if (popupExpired) 0L else slot.popupUntilMs,
                    popupText = if (popupExpired) "" else slot.popupText
                )
            }.toMutableList()

            val progress = 1f - (remainingMs / 30_000f)
            if (clockElapsedMs >= nextSpawnAt) {
                val emptyIndices = updated.indices.filter {
                    updated[it].kind == null && updated[it].hitKind == null
                }
                if (emptyIndices.isNotEmpty()) {
                    val pickIdx = emptyIndices.random()
                    val roll = Random.nextFloat()
                    val kind = when {
                        roll < 0.17f -> MoleKind.GOLDEN
                        roll < 0.31f -> MoleKind.BOMB
                        else -> MoleKind.NORMAL
                    }
                    val stayDuration = (1180L - (progress * 470f).toLong()).coerceAtLeast(580L)
                    updated[pickIdx] = updated[pickIdx].copy(
                        kind = kind,
                        spawnedAtMs = clockElapsedMs,
                        expiresAtMs = clockElapsedMs + stayDuration
                    )
                    holesChanged = true
                }
                val spawnInterval = (650L - (progress * 310f).toLong()).coerceAtLeast(300L)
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

                // Turf Lawn Arena with 3x3 Burrow Holes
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
                            .background(Color(0xFF1A2B20).copy(alpha = 0.08f))
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.widthIn(max = 440.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            for (row in 0 until 3) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    for (col in 0 until 3) {
                                        val idx = row * 3 + col
                                        val slot = holes[idx]

                                        // Compute smooth emerge/retreat pop factor [0..1]
                                        val emergeFraction = when {
                                            slot.kind != null -> {
                                                val age = (clockElapsedMs - slot.spawnedAtMs).toFloat()
                                                val remain = (slot.expiresAtMs - clockElapsedMs).toFloat()
                                                val rise = (age / 110f).coerceIn(0f, 1f)
                                                val sink = (remain / 110f).coerceIn(0f, 1f)
                                                minOf(rise, sink)
                                            }
                                            slot.hitKind != null -> {
                                                val hitElapsed = (clockElapsedMs - slot.hitAtMs).toFloat()
                                                (1f - (hitElapsed / 240f)).coerceIn(0f, 1f)
                                            }
                                            else -> 0f
                                        }
                                        val activeVisualKind = slot.kind ?: slot.hitKind
                                        val isWhacked = slot.hitKind != null

                                        val popupProgress = if (slot.popupUntilMs > clockElapsedMs && slot.popupText.isNotEmpty()) {
                                            1f - ((slot.popupUntilMs - clockElapsedMs) / 480f).coerceIn(0f, 1f)
                                        } else null

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(20.dp))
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
                                            Canvas(modifier = Modifier.fillMaxSize()) {
                                                drawMoleBurrow(
                                                    kind = activeVisualKind,
                                                    emerge = emergeFraction,
                                                    isWhacked = isWhacked
                                                )
                                            }

                                            // Floating rising score text (+10, +30 金鼠!, -20 踩雷!)
                                            if (popupProgress != null) {
                                                val floatAlpha = (1f - popupProgress * popupProgress).coerceIn(0f, 1f)
                                                Text(
                                                    text = slot.popupText,
                                                    fontFamily = JetBrainsMonoFamily,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = (if (slot.popupPositive) AccentEmerald else AccentCoral).copy(alpha = floatAlpha),
                                                    modifier = Modifier
                                                        .align(Alignment.TopCenter)
                                                        .offset {
                                                            IntOffset(
                                                                x = 0,
                                                                y = ((14.dp.toPx()) - (popupProgress * 22.dp.toPx())).roundToInt()
                                                            )
                                                        }
                                                )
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
                                        text = when {
                                            state == WhackState.READY -> "轻触洞口开始 30 秒挑战"
                                            endedByBomb -> "点到炸弹 · 本局 $score 分"
                                            else -> "时间到 · 本局 $score 分"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "地鼠 +10 · 皇冠金鼠 +30 · 点到炸弹直接结束 · 5 连击双倍",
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

private fun DrawScope.drawMoleBurrow(
    kind: MoleKind?,
    emerge: Float,
    isWhacked: Boolean
) {
    val w = size.width
    val h = size.height

    // Subtle grass patch card tint
    drawRoundRect(
        color = Color(0xFF2B8A3E).copy(alpha = 0.14f),
        topLeft = Offset(0f, 0f),
        size = Size(w, h),
        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
    )

    // Burrow pit opening (dark earth ellipse near lower half)
    val holeW = w * 0.78f
    val holeH = h * 0.28f
    val holeLeft = (w - holeW) * 0.5f
    val holeTop = h * 0.62f

    // Dirt rim behind hole
    drawOval(
        color = Color(0xFF8C6239),
        topLeft = Offset(holeLeft - w * 0.04f, holeTop - h * 0.03f),
        size = Size(holeW + w * 0.08f, holeH + h * 0.08f)
    )
    // Deep burrow shadow
    drawOval(
        color = Color(0xFF23170E),
        topLeft = Offset(holeLeft, holeTop),
        size = Size(holeW, holeH)
    )

    // Clip above the middle of the burrow opening so mole emerges cleanly from inside the pit
    val clipBottomY = holeTop + holeH * 0.55f
    if (kind != null && emerge > 0.02f) {
        clipRect(left = 0f, top = 0f, right = w, bottom = clipBottomY) {
            val spriteW = w * 0.54f
            val spriteH = h * 0.60f
            val squashScaleY = if (isWhacked) 0.72f else 1f
            val actualH = spriteH * squashScaleY
            val fullyOutTop = clipBottomY - actualH + h * 0.05f
            val hiddenTop = clipBottomY + h * 0.04f
            val topY = hiddenTop + (fullyOutTop - hiddenTop) * emerge
            val leftX = (w - spriteW) * 0.5f

            when (kind) {
                MoleKind.NORMAL -> drawCuteMole(
                    left = leftX,
                    top = topY,
                    w = spriteW,
                    h = actualH,
                    furMain = Color(0xFF9C6644),
                    furBelly = Color(0xFFE6CCB2),
                    isGolden = false,
                    isWhacked = isWhacked
                )
                MoleKind.GOLDEN -> drawCuteMole(
                    left = leftX,
                    top = topY,
                    w = spriteW,
                    h = actualH,
                    furMain = AccentAmber,
                    furBelly = Color(0xFFFFF3BF),
                    isGolden = true,
                    isWhacked = isWhacked
                )
                MoleKind.BOMB -> drawBombSprite(
                    left = leftX,
                    top = topY,
                    w = spriteW,
                    h = actualH,
                    isWhacked = isWhacked
                )
            }
        }
    }

    // Front earth lip overlapping mole's bottom edge to ground it inside the hole
    val frontRimPath = Path().apply {
        moveTo(holeLeft - w * 0.05f, clipBottomY)
        quadraticTo(
            w * 0.5f,
            holeTop + holeH + h * 0.09f,
            holeLeft + holeW + w * 0.05f,
            clipBottomY
        )
        quadraticTo(
            w * 0.5f,
            clipBottomY + h * 0.04f,
            holeLeft - w * 0.05f,
            clipBottomY
        )
        close()
    }
    drawPath(frontRimPath, color = Color(0xFFA67B5B))

    // Impact starburst flash on whack
    if (isWhacked && emerge > 0.1f) {
        val starColor = if (kind == MoleKind.BOMB) AccentCoral else Color(0xFFFFD43B)
        val cx = w * 0.5f
        val cy = h * 0.42f
        val r = w * 0.22f * (1.25f - emerge * 0.35f)
        for (i in 0 until 6) {
            val angle = i * (Math.PI / 3.0)
            val ex = cx + (r * kotlin.math.cos(angle)).toFloat()
            val ey = cy + (r * kotlin.math.sin(angle)).toFloat()
            drawLine(
                color = starColor.copy(alpha = emerge),
                start = Offset(cx + (r * 0.4f * kotlin.math.cos(angle)).toFloat(), cy + (r * 0.4f * kotlin.math.sin(angle)).toFloat()),
                end = Offset(ex, ey),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawCuteMole(
    left: Float,
    top: Float,
    w: Float,
    h: Float,
    furMain: Color,
    furBelly: Color,
    isGolden: Boolean,
    isWhacked: Boolean
) {
    // Ears
    drawCircle(furMain, radius = w * 0.14f, center = Offset(left + w * 0.20f, top + h * 0.20f))
    drawCircle(furMain, radius = w * 0.14f, center = Offset(left + w * 0.80f, top + h * 0.20f))
    drawCircle(Color(0xFFF4ACB7), radius = w * 0.07f, center = Offset(left + w * 0.20f, top + h * 0.20f))
    drawCircle(Color(0xFFF4ACB7), radius = w * 0.07f, center = Offset(left + w * 0.80f, top + h * 0.20f))

    // Main rounded mole head & torso
    drawRoundRect(
        color = furMain,
        topLeft = Offset(left + w * 0.08f, top + h * 0.12f),
        size = Size(w * 0.84f, h * 0.88f),
        cornerRadius = CornerRadius(w * 0.42f, w * 0.42f)
    )

    // Muzzle / light belly patch
    drawOval(
        color = furBelly,
        topLeft = Offset(left + w * 0.20f, top + h * 0.45f),
        size = Size(w * 0.60f, h * 0.46f)
    )

    // Golden Crown on Golden Mole
    if (isGolden) {
        val crownPath = Path().apply {
            val baseY = top + h * 0.14f
            moveTo(left + w * 0.28f, baseY)
            lineTo(left + w * 0.30f, top - h * 0.05f)
            lineTo(left + w * 0.42f, top + h * 0.06f)
            lineTo(left + w * 0.50f, top - h * 0.08f)
            lineTo(left + w * 0.58f, top + h * 0.06f)
            lineTo(left + w * 0.70f, top - h * 0.05f)
            lineTo(left + w * 0.72f, baseY)
            close()
        }
        drawPath(crownPath, color = Color(0xFFFFE066))
    }

    // Eyes (cute dark pupils, or dizzy X when whacked)
    val eyeY = top + h * 0.36f
    val leftEyeX = left + w * 0.34f
    val rightEyeX = left + w * 0.66f
    if (isWhacked) {
        val d = w * 0.06f
        for (ex in listOf(leftEyeX, rightEyeX)) {
            drawLine(Color(0xFF1F1612), Offset(ex - d, eyeY - d), Offset(ex + d, eyeY + d), strokeWidth = 3.2f, cap = StrokeCap.Round)
            drawLine(Color(0xFF1F1612), Offset(ex - d, eyeY + d), Offset(ex + d, eyeY - d), strokeWidth = 3.2f, cap = StrokeCap.Round)
        }
    } else {
        drawCircle(Color(0xFF1E1612), radius = w * 0.075f, center = Offset(leftEyeX, eyeY))
        drawCircle(Color(0xFF1E1612), radius = w * 0.075f, center = Offset(rightEyeX, eyeY))
        drawCircle(Color.White, radius = w * 0.025f, center = Offset(leftEyeX - w * 0.02f, eyeY - h * 0.02f))
        drawCircle(Color.White, radius = w * 0.025f, center = Offset(rightEyeX - w * 0.02f, eyeY - h * 0.02f))
    }

    // Pink nose & whiskers
    drawOval(
        color = Color(0xFFE64980),
        topLeft = Offset(left + w * 0.41f, top + h * 0.48f),
        size = Size(w * 0.18f, h * 0.11f)
    )
    val whiskerColor = Color(0xFF5C4033)
    drawLine(whiskerColor, Offset(left + w * 0.12f, top + h * 0.52f), Offset(left + w * 0.28f, top + h * 0.54f), strokeWidth = 2f)
    drawLine(whiskerColor, Offset(left + w * 0.72f, top + h * 0.54f), Offset(left + w * 0.88f, top + h * 0.52f), strokeWidth = 2f)

    // Little paws gripping hole rim
    drawCircle(furMain, radius = w * 0.09f, center = Offset(left + w * 0.22f, top + h * 0.84f))
    drawCircle(furMain, radius = w * 0.09f, center = Offset(left + w * 0.78f, top + h * 0.84f))
}

private fun DrawScope.drawBombSprite(
    left: Float,
    top: Float,
    w: Float,
    h: Float,
    isWhacked: Boolean
) {
    val bodyRadius = minOf(w, h) * 0.38f
    val cx = left + w * 0.5f
    val cy = top + h * 0.58f

    // Fuse stem & spark
    val fusePath = Path().apply {
        moveTo(cx, cy - bodyRadius)
        quadraticTo(cx + w * 0.14f, top + h * 0.10f, cx + w * 0.24f, top + h * 0.16f)
    }
    drawPath(fusePath, color = Color(0xFFADB5BD), style = Stroke(width = 4f, cap = StrokeCap.Round))
    drawCircle(
        color = if (isWhacked) AccentCoral else Color(0xFFFF6B6B),
        radius = w * 0.09f,
        center = Offset(cx + w * 0.25f, top + h * 0.16f)
    )

    // Bomb sphere
    drawCircle(
        color = if (isWhacked) AccentCoral else Color(0xFF212529),
        radius = bodyRadius,
        center = Offset(cx, cy)
    )
    // Specular glint
    drawCircle(
        color = Color.White.copy(alpha = 0.28f),
        radius = bodyRadius * 0.24f,
        center = Offset(cx - bodyRadius * 0.34f, cy - bodyRadius * 0.34f)
    )
    // Warning X badge on bomb
    val d = bodyRadius * 0.32f
    drawLine(AccentCoral, Offset(cx - d, cy - d), Offset(cx + d, cy + d), strokeWidth = 4.5f, cap = StrokeCap.Round)
    drawLine(AccentCoral, Offset(cx - d, cy + d), Offset(cx + d, cy - d), strokeWidth = 4.5f, cap = StrokeCap.Round)
}
