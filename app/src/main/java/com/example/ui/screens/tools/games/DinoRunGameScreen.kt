package com.example.ui.screens.tools.games

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.random.Random

private enum class DinoPlayState { READY, RUNNING, GAME_OVER }

private data class DinoObstacle(
    val x: Float,
    val width: Float,
    val height: Float,
    val yFromGround: Float,
    val isBird: Boolean,
    val variant: Int
)

private data class DinoCloud(val x: Float, val yRatio: Float, val width: Float)

@Composable
fun DinoRunGameScreen(
    bestScore: Int,
    onSaveBestScore: (Int) -> Unit,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var playState by remember { mutableStateOf(DinoPlayState.READY) }
    var score by remember { mutableIntStateOf(0) }
    var localBest by remember(bestScore) { mutableIntStateOf(bestScore) }
    var dinoY by remember { mutableFloatStateOf(0f) }
    var velocityY by remember { mutableFloatStateOf(0f) }
    var isDucking by remember { mutableStateOf(false) }
    var legPhase by remember { mutableIntStateOf(0) }
    var distanceAcc by remember { mutableFloatStateOf(0f) }
    var obstacles by remember { mutableStateOf<List<DinoObstacle>>(emptyList()) }
    var clouds by remember {
        mutableStateOf(
            listOf(
                DinoCloud(0.25f, 0.22f, 54f),
                DinoCloud(0.68f, 0.34f, 68f),
                DinoCloud(1.05f, 0.18f, 48f)
            )
        )
    }
    var worldWidth by remember { mutableFloatStateOf(1000f) }
    var gameOverAtMs by remember { mutableLongStateOf(0L) }

    fun resetAndStart(withJump: Boolean = true) {
        dinoY = 0f
        velocityY = if (withJump) 790f else 0f
        isDucking = false
        distanceAcc = 0f
        score = 0
        obstacles = emptyList()
        playState = DinoPlayState.RUNNING
    }

    val currentPlayState by rememberUpdatedState(playState)
    val currentHapticEnabled by rememberUpdatedState(hapticEnabled)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && playState == DinoPlayState.RUNNING) {
                isDucking = false
                playState = DinoPlayState.READY
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(playState) {
        if (playState != DinoPlayState.RUNNING) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        var strideAcc = 0f
        while (playState == DinoPlayState.RUNNING) {
            val nowNanos = withFrameNanos { it }
            val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.036f)
            lastNanos = nowNanos

            val speed = (410f + (score / 7f)).coerceAtMost(900f)
            distanceAcc += speed * dt
            val newScore = (distanceAcc / 26f).toInt()
            if (newScore != score) {
                score = newScore
                if (score > localBest) {
                    localBest = score
                    onSaveBestScore(score)
                }
            }

            strideAcc += dt
            if (strideAcc >= 0.095f) {
                strideAcc = 0f
                legPhase = (legPhase + 1) % 2
            }

            // Smooth jump & fast-fall gravity
            val gravity = if (isDucking) -3600f else -2250f
            dinoY += velocityY * dt
            velocityY += gravity * dt
            if (dinoY <= 0f) {
                dinoY = 0f
                velocityY = 0f
            }

            clouds = clouds.map { c ->
                val nx = c.x - (0.045f * dt)
                if (nx < -0.15f) c.copy(x = 1.12f, yRatio = Random.nextFloat() * 0.25f + 0.14f) else c.copy(x = nx)
            }

            val moved = obstacles.map { it.copy(x = it.x - speed * dt) }.filter { it.x + it.width > -40f }
            val rightmostX = moved.maxOfOrNull { it.x + it.width } ?: 0f
            val minGap = (255f + speed * 0.28f)
            val updatedObstacles = if (moved.isEmpty() || (worldWidth - rightmostX) > minGap + Random.nextFloat() * 190f) {
                val spawnBird = score >= 160 && Random.nextFloat() < 0.28f
                val spawnObs = if (spawnBird) {
                    val birdY = listOf(18f, 52f, 92f).random()
                    DinoObstacle(
                        x = worldWidth + 40f,
                        width = 48f,
                        height = 30f,
                        yFromGround = birdY,
                        isBird = true,
                        variant = 0
                    )
                } else {
                    val count = when {
                        score < 80 -> 1
                        score < 240 -> Random.nextInt(1, 3)
                        else -> Random.nextInt(1, 4)
                    }
                    DinoObstacle(
                        x = worldWidth + 40f,
                        width = 22f * count + 6f,
                        height = if (count == 1) 46f else 54f,
                        yFromGround = 0f,
                        isBird = false,
                        variant = count
                    )
                }
                moved + spawnObs
            } else moved
            obstacles = updatedObstacles

            val duckingOnGround = isDucking && dinoY <= 2f
            val dinoLeft = 64f + 8f
            val dinoW = if (duckingOnGround) 56f else 36f
            val dinoH = if (duckingOnGround) 28f else 50f
            val dinoRight = dinoLeft + dinoW - 6f
            val dinoBottom = dinoY + 4f
            val dinoTop = dinoY + dinoH - 4f

            val hit = updatedObstacles.any { obs ->
                val obsLeft = obs.x + 5f
                val obsRight = obs.x + obs.width - 5f
                val obsBottom = obs.yFromGround + 3f
                val obsTop = obs.yFromGround + obs.height - 3f
                dinoRight > obsLeft && dinoLeft < obsRight && dinoTop > obsBottom && dinoBottom < obsTop
            }

            if (hit) {
                isDucking = false
                gameOverAtMs = SystemClock.elapsedRealtime()
                playState = DinoPlayState.GAME_OVER
                if (score > 0) onSaveBestScore(score)
                if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                break
            }
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "像素恐龙跑酷",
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
                            Text("HI-SCORE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = localBest.toString().padStart(5, '0'),
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = AccentEmerald
                            )
                        }
                        Text(
                            text = "轻触跳跃 · 下滑俯冲",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(horizontalAlignment = Alignment.End) {
                            Text("CURRENT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = score.toString().padStart(5, '0'),
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("dino_score_text")
                            )
                        }
                    }
                }

                val isNight = (score / 500) % 2 == 1
                val skyColor = if (isNight) Color(0xFF151923) else Color(0xFFF6F8FC)
                val fgColor = if (isNight) Color(0xFFE2E8F0) else Color(0xFF334155)
                val accentCactus = if (isNight) Color(0xFF34D399) else Color(0xFF15803D)

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.75f))
                ) {
                    // Instant zero-latency gesture surface: jumps on press-down, ducks on downward drag
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(22.dp))
                            .pointerInput(Unit) {
                                val duckThreshold = 16.dp.toPx()
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    down.consume()
                                    val startY = down.position.y

                                    when (currentPlayState) {
                                        DinoPlayState.READY -> {
                                            resetAndStart(withJump = true)
                                            if (currentHapticEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                        DinoPlayState.GAME_OVER -> {
                                            if (SystemClock.elapsedRealtime() - gameOverAtMs > 280L) {
                                                resetAndStart(withJump = true)
                                                if (currentHapticEnabled) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            }
                                        }
                                        DinoPlayState.RUNNING -> {
                                            if (dinoY <= 2f) {
                                                isDucking = false
                                                velocityY = 790f
                                                if (currentHapticEnabled) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            }
                                        }
                                    }

                                    var duckTriggered = false
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val active = event.changes.firstOrNull { it.id == down.id }
                                        if (active == null || !active.pressed) break
                                        active.consume()

                                        if (currentPlayState == DinoPlayState.RUNNING) {
                                            val dy = active.position.y - startY
                                            if (dy > duckThreshold && !duckTriggered) {
                                                duckTriggered = true
                                                isDucking = true
                                                if (dinoY > 0f) {
                                                    velocityY = minOf(velocityY, -920f)
                                                }
                                            } else if (dy < -duckThreshold && duckTriggered) {
                                                duckTriggered = false
                                                isDucking = false
                                                if (dinoY <= 2f) velocityY = 790f
                                            }
                                        }
                                    }
                                    isDucking = false
                                }
                            }
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("dino_canvas")
                        ) {
                            worldWidth = size.width
                            drawRect(color = skyColor)

                            val groundY = size.height * 0.78f
                            clouds.forEach { cloud ->
                                drawRoundRect(
                                    color = fgColor.copy(alpha = 0.14f),
                                    topLeft = Offset(cloud.x * size.width, groundY * cloud.yRatio),
                                    size = Size(cloud.width, 16f),
                                    cornerRadius = CornerRadius(8f, 8f)
                                )
                            }

                            drawLine(
                                color = fgColor.copy(alpha = 0.55f),
                                start = Offset(0f, groundY),
                                end = Offset(size.width, groundY),
                                strokeWidth = 3f
                            )
                            val scrollOffset = (distanceAcc % 48f)
                            var px = -scrollOffset
                            var idx = 0
                            while (px < size.width) {
                                val pw = if (idx % 2 == 0) 10f else 4f
                                val py = groundY + if (idx % 3 == 0) 10f else 18f
                                drawRect(fgColor.copy(alpha = 0.35f), Offset(px, py), Size(pw, 3f))
                                px += 48f
                                idx++
                            }

                            obstacles.forEach { obs ->
                                if (obs.isBird) {
                                    drawPixelBird(
                                        x = obs.x,
                                        y = groundY - obs.yFromGround - obs.height,
                                        flapUp = legPhase == 0,
                                        color = AccentCoral
                                    )
                                } else {
                                    drawCactusCluster(
                                        x = obs.x,
                                        groundY = groundY,
                                        count = obs.variant,
                                        height = obs.height,
                                        color = accentCactus
                                    )
                                }
                            }

                            drawPixelDino(
                                left = 64f,
                                groundY = groundY,
                                yAboveGround = dinoY,
                                isDucking = isDucking && dinoY <= 2f,
                                legPhase = legPhase,
                                isDead = playState == DinoPlayState.GAME_OVER,
                                bodyColor = fgColor,
                                eyeColor = skyColor
                            )
                        }

                        if (playState != DinoPlayState.RUNNING) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(24.dp),
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = if (playState == DinoPlayState.READY) "轻触屏幕立即起跳" else "GAME OVER · 本局 $score 分",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (playState == DinoPlayState.READY) {
                                            "按下即跳 · 下滑按住俯冲躲避低空翼龙"
                                        } else {
                                            "轻触屏幕任意位置立即重开"
                                        },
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

private fun DrawScope.drawPixelDino(
    left: Float,
    groundY: Float,
    yAboveGround: Float,
    isDucking: Boolean,
    legPhase: Int,
    isDead: Boolean,
    bodyColor: Color,
    eyeColor: Color
) {
    if (isDucking) {
        val top = groundY - 30f
        drawRect(bodyColor, Offset(left, top + 6f), Size(44f, 18f))
        drawRect(bodyColor, Offset(left + 38f, top), Size(22f, 16f))
        drawRect(eyeColor, Offset(left + 48f, top + 4f), Size(4f, 4f))
        val l1 = if (legPhase == 0) 10f else 4f
        val l2 = if (legPhase == 0) 4f else 10f
        drawRect(bodyColor, Offset(left + 12f, top + 24f), Size(6f, l1))
        drawRect(bodyColor, Offset(left + 26f, top + 24f), Size(6f, l2))
    } else {
        val top = groundY - yAboveGround - 52f
        drawRect(bodyColor, Offset(left, top + 20f), Size(10f, 14f))
        drawRect(bodyColor, Offset(left + 10f, top + 14f), Size(24f, 24f))
        drawRect(bodyColor, Offset(left + 22f, top), Size(22f, 18f))
        drawRect(bodyColor, Offset(left + 28f, top + 14f), Size(12f, 6f))
        drawRect(bodyColor, Offset(left + 34f, top + 22f), Size(7f, 5f))
        if (isDead) {
            drawRect(AccentCoral, Offset(left + 32f, top + 4f), Size(5f, 5f))
        } else {
            drawRect(eyeColor, Offset(left + 32f, top + 4f), Size(4f, 4f))
        }
        val l1 = if (yAboveGround > 2f || legPhase == 0) 14f else 8f
        val l2 = if (yAboveGround > 2f || legPhase == 1) 14f else 8f
        drawRect(bodyColor, Offset(left + 13f, top + 38f), Size(6f, l1))
        drawRect(bodyColor, Offset(left + 25f, top + 38f), Size(6f, l2))
    }
}

private fun DrawScope.drawCactusCluster(
    x: Float,
    groundY: Float,
    count: Int,
    height: Float,
    color: Color
) {
    for (i in 0 until count) {
        val cx = x + i * 22f + 6f
        val stemH = if (i % 2 == 0) height else height * 0.82f
        val top = groundY - stemH
        drawRect(color, Offset(cx, top), Size(10f, stemH))
        drawRect(color, Offset(cx - 5f, top + 10f), Size(5f, 12f))
        drawRect(color, Offset(cx + 10f, top + 15f), Size(5f, 11f))
    }
}

private fun DrawScope.drawPixelBird(
    x: Float,
    y: Float,
    flapUp: Boolean,
    color: Color
) {
    drawRect(color, Offset(x, y + 10f), Size(12f, 8f))
    drawRect(color, Offset(x + 12f, y + 12f), Size(26f, 10f))
    if (flapUp) {
        drawRect(color, Offset(x + 18f, y), Size(12f, 12f))
    } else {
        drawRect(color, Offset(x + 18f, y + 22f), Size(12f, 10f))
    }
}
