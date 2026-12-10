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
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentSky
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private enum class BrickGameState { READY, RUNNING, PAUSED, GAME_OVER }

private data class BrickBlock(
    val row: Int,
    val col: Int,
    val hp: Int,
    val color: Color
)

private fun buildBricksForLevel(level: Int): List<BrickBlock> {
    val palette = listOf(AccentCoral, AccentAmber, AccentEmerald, AccentCyan, AccentSky, AccentViolet)
    val rows = (5 + (level - 1).coerceAtMost(2))
    val cols = 7
    return buildList {
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val armored = r == 0 || (level >= 2 && r == 1 && c % 2 == 0)
                add(BrickBlock(row = r, col = c, hp = if (armored) 2 else 1, color = palette[r % palette.size]))
            }
        }
    }
}

@Composable
fun BrickBreakerGameScreen(
    bestScore: Int,
    onSaveBestScore: (Int) -> Unit,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var gameState by remember { mutableStateOf(BrickGameState.READY) }
    var level by remember { mutableIntStateOf(1) }
    var lives by remember { mutableIntStateOf(3) }
    var score by remember { mutableIntStateOf(0) }
    var localBest by remember(bestScore) { mutableIntStateOf(bestScore) }

    var bricks by remember { mutableStateOf(buildBricksForLevel(1)) }
    var paddleX by remember { mutableFloatStateOf(0.5f) }
    var ballX by remember { mutableFloatStateOf(0.5f) }
    var ballY by remember { mutableFloatStateOf(0.84f) }
    var ballVx by remember { mutableFloatStateOf(0.42f) }
    var ballVy by remember { mutableFloatStateOf(-0.62f) }
    var gameOverAtMs by remember { mutableLongStateOf(0L) }

    fun resetBallOnPaddle(lvl: Int) {
        val speedBoost = 1f + (lvl - 1) * 0.08f
        ballX = paddleX
        ballY = 0.84f
        ballVx = 0.40f * speedBoost
        ballVy = -0.64f * speedBoost
    }

    fun startFreshGame() {
        level = 1
        lives = 3
        score = 0
        bricks = buildBricksForLevel(1)
        resetBallOnPaddle(1)
        gameState = BrickGameState.RUNNING
    }

    val currentGameState by rememberUpdatedState(gameState)
    val currentHapticEnabled by rememberUpdatedState(hapticEnabled)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && gameState == BrickGameState.RUNNING) {
                gameState = BrickGameState.PAUSED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(gameState) {
        if (gameState != BrickGameState.RUNNING) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        val paddleHalfW = 0.135f
        val paddleTopY = 0.89f
        val ballRadius = 0.018f

        while (gameState == BrickGameState.RUNNING) {
            val nowNanos = withFrameNanos { it }
            val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.032f)
            lastNanos = nowNanos

            var nx = ballX + ballVx * dt
            var ny = ballY + ballVy * dt
            var vx = ballVx
            var vy = ballVy

            if (nx - ballRadius < 0f) {
                nx = ballRadius
                vx = abs(vx)
            } else if (nx + ballRadius > 1f) {
                nx = 1f - ballRadius
                vx = -abs(vx)
            }
            if (ny - ballRadius < 0f) {
                ny = ballRadius
                vy = abs(vy)
            }

            if (vy > 0f && ny + ballRadius >= paddleTopY && ny - ballRadius <= paddleTopY + 0.032f &&
                nx >= paddleX - paddleHalfW - ballRadius && nx <= paddleX + paddleHalfW + ballRadius
            ) {
                val hitOffset = ((nx - paddleX) / paddleHalfW).coerceIn(-0.92f, 0.92f)
                val speed = sqrt(vx * vx + vy * vy)
                val angle = hitOffset * 1.1f
                vx = speed * sin(angle)
                vy = -speed * cos(angle)
                ny = paddleTopY - ballRadius
                if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }

            val cols = 7
            val margin = 0.02f
            val brickGap = 0.012f
            val brickW = (1f - margin * 2 - brickGap * (cols - 1)) / cols
            val brickH = 0.042f
            val topOffset = 0.08f

            var hitIndex = -1
            for (idx in bricks.indices) {
                val b = bricks[idx]
                val bx = margin + b.col * (brickW + brickGap)
                val by = topOffset + b.row * (brickH + brickGap)
                if (nx + ballRadius >= bx && nx - ballRadius <= bx + brickW &&
                    ny + ballRadius >= by && ny - ballRadius <= by + brickH
                ) {
                    hitIndex = idx
                    val overlapLeft = abs((nx + ballRadius) - bx)
                    val overlapRight = abs((bx + brickW) - (nx - ballRadius))
                    val overlapTop = abs((ny + ballRadius) - by)
                    val overlapBottom = abs((by + brickH) - (ny - ballRadius))
                    if (minOf(overlapLeft, overlapRight) < minOf(overlapTop, overlapBottom)) {
                        vx = -vx
                    } else {
                        vy = -vy
                    }
                    break
                }
            }

            if (hitIndex >= 0) {
                val target = bricks[hitIndex]
                val mutable = bricks.toMutableList()
                if (target.hp > 1) {
                    mutable[hitIndex] = target.copy(hp = target.hp - 1)
                    score += 10
                } else {
                    mutable.removeAt(hitIndex)
                    score += 20
                }
                bricks = mutable
                if (score > localBest) {
                    localBest = score
                    onSaveBestScore(score)
                }
                if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

                if (mutable.isEmpty()) {
                    level++
                    score += 100
                    if (score > localBest) {
                        localBest = score
                        onSaveBestScore(score)
                    }
                    bricks = buildBricksForLevel(level)
                    resetBallOnPaddle(level)
                    delay(260L)
                    lastNanos = withFrameNanos { it }
                    continue
                }
            }

            if (ny > 1.03f) {
                lives--
                if (lives <= 0) {
                    gameOverAtMs = SystemClock.elapsedRealtime()
                    gameState = BrickGameState.GAME_OVER
                    if (score > 0) onSaveBestScore(score)
                    if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    break
                } else {
                    resetBallOnPaddle(level)
                    delay(240L)
                    lastNanos = withFrameNanos { it }
                    continue
                }
            }

            ballX = nx
            ballY = ny
            ballVx = vx
            ballVy = vy
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "极速打砖块",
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
                    .widthIn(max = 580.dp)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "第 $level 关 · ♥ $lives",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "得分 $score / 最高 $localBest",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = AccentCoral
                        )
                    }
                }

                // Zero-slop raw touch tracking: paddle follows finger immediately from down to release
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                val widthPx = size.width.toFloat().coerceAtLeast(1f)
                                val touchedX = (down.position.x / widthPx).coerceIn(0.135f, 0.865f)
                                paddleX = touchedX

                                when (currentGameState) {
                                    BrickGameState.READY -> {
                                        startFreshGame()
                                        if (currentHapticEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                    BrickGameState.PAUSED -> {
                                        gameState = BrickGameState.RUNNING
                                    }
                                    BrickGameState.GAME_OVER -> {
                                        if (SystemClock.elapsedRealtime() - gameOverAtMs > 280L) {
                                            startFreshGame()
                                            if (currentHapticEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                    }
                                    BrickGameState.RUNNING -> Unit
                                }

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val active = event.changes.firstOrNull { it.id == down.id }
                                    if (active == null || !active.pressed) break
                                    active.consume()
                                    paddleX = (active.position.x / widthPx).coerceIn(0.135f, 0.865f)
                                }
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().testTag("brick_canvas")) {
                        drawRect(Color(0xFF101420))
                        val w = size.width
                        val h = size.height

                        val cols = 7
                        val margin = 0.02f * w
                        val gap = 0.012f * w
                        val brickW = (w - margin * 2 - gap * (cols - 1)) / cols
                        val brickH = 0.042f * h
                        val topOffset = 0.08f * h

                        bricks.forEach { b ->
                            val bx = margin + b.col * (brickW + gap)
                            val by = topOffset + b.row * (brickH + gap)
                            drawRoundRect(
                                color = if (b.hp > 1) b.color else b.color.copy(alpha = 0.82f),
                                topLeft = Offset(bx, by),
                                size = Size(brickW, brickH),
                                cornerRadius = CornerRadius(8f, 8f)
                            )
                            if (b.hp > 1) {
                                drawRoundRect(
                                    color = Color.White.copy(alpha = 0.45f),
                                    topLeft = Offset(bx + 4f, by + 4f),
                                    size = Size(brickW - 8f, 3f),
                                    cornerRadius = CornerRadius(2f, 2f)
                                )
                            }
                        }

                        val pw = 0.27f * w
                        val ph = 18f
                        drawRoundRect(
                            color = AccentSky,
                            topLeft = Offset(paddleX * w - pw / 2f, 0.89f * h),
                            size = Size(pw, ph),
                            cornerRadius = CornerRadius(9f, 9f)
                        )

                        drawCircle(
                            color = Color.White,
                            radius = 0.018f * minOf(w, h),
                            center = Offset(ballX * w, ballY * h)
                        )
                    }

                    if (gameState != BrickGameState.RUNNING) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Surface(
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
                                        text = when (gameState) {
                                            BrickGameState.READY -> "轻触发射 · 左右滑动接球"
                                            BrickGameState.PAUSED -> "轻触屏幕继续游戏"
                                            BrickGameState.GAME_OVER -> "游戏结束 · $score 分"
                                            BrickGameState.RUNNING -> ""
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (gameState == BrickGameState.GAME_OVER) {
                                            "轻触屏幕任意位置再来一局"
                                        } else {
                                            "挡板零延迟跟随手指位置移动"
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
