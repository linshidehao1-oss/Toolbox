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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private enum class BrickGameState { READY, RUNNING, PAUSED, GAME_OVER }
private enum class BrickKind { NORMAL, ARMORED, SPLIT }

private data class BrickBlock(
    val row: Int,
    val col: Int,
    val hp: Int,
    val maxHp: Int,
    val kind: BrickKind,
    val color: Color
)

private data class BrickBall(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float
)

private data class BrickBarrier(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val vx: Float = 0f,
    val minX: Float = 0.04f,
    val maxX: Float = 0.96f
)

private const val BRICK_COLS = 12
private const val BRICK_MARGIN = 0.018f
private const val BRICK_GAP = 0.0045f
private const val BRICK_W = (1f - BRICK_MARGIN * 2 - BRICK_GAP * (BRICK_COLS - 1)) / BRICK_COLS
private const val BRICK_H = 0.024f
private const val BRICK_TOP_OFFSET = 0.055f

private fun buildBricksForLevel(level: Int): List<BrickBlock> {
    val palette = listOf(AccentCoral, AccentAmber, AccentEmerald, AccentCyan, AccentSky, AccentViolet)
    val rows = (8 + (level - 1).coerceAtMost(3)) // 96..132 tightly-packed small pixel blocks

    val splitCoords = buildSet {
        add(3 to 2)
        add(3 to 9)
        add(5 to 5)
        if (level >= 2) add(6 to 6)
        if (level >= 3) {
            add(2 to 4)
            add(2 to 7)
        }
    }

    return buildList {
        for (r in 0 until rows) {
            for (c in 0 until BRICK_COLS) {
                val isSplit = (r to c) in splitCoords
                if (isSplit) {
                    add(
                        BrickBlock(
                            row = r,
                            col = c,
                            hp = 1,
                            maxHp = 1,
                            kind = BrickKind.SPLIT,
                            color = AccentAmber
                        )
                    )
                } else {
                    val hp = when {
                        r == 0 && level >= 3 -> 3
                        r == 0 || (level >= 2 && r == 1 && c % 2 == 0) || (level >= 4 && r == 2 && c % 3 == 0) -> 2
                        else -> 1
                    }
                    add(
                        BrickBlock(
                            row = r,
                            col = c,
                            hp = hp,
                            maxHp = hp,
                            kind = if (hp > 1) BrickKind.ARMORED else BrickKind.NORMAL,
                            color = palette[r % palette.size]
                        )
                    )
                }
            }
        }
    }
}

private fun buildObstaclesForLevel(level: Int): List<BrickBarrier> {
    if (level <= 1) return emptyList()
    return when (level) {
        2 -> listOf(
            BrickBarrier(x = 0.14f, y = 0.50f, w = 0.21f, h = 0.022f),
            BrickBarrier(x = 0.65f, y = 0.50f, w = 0.21f, h = 0.022f)
        )
        3 -> listOf(
            BrickBarrier(x = 0.10f, y = 0.47f, w = 0.20f, h = 0.022f),
            BrickBarrier(x = 0.70f, y = 0.47f, w = 0.20f, h = 0.022f),
            BrickBarrier(x = 0.37f, y = 0.60f, w = 0.26f, h = 0.022f)
        )
        4 -> listOf(
            BrickBarrier(x = 0.12f, y = 0.46f, w = 0.19f, h = 0.022f),
            BrickBarrier(x = 0.69f, y = 0.46f, w = 0.19f, h = 0.022f),
            BrickBarrier(x = 0.38f, y = 0.57f, w = 0.24f, h = 0.022f, vx = 0.18f, minX = 0.16f, maxX = 0.84f),
            BrickBarrier(x = 0.44f, y = 0.68f, w = 0.12f, h = 0.020f)
        )
        else -> {
            val extraCount = (level - 4).coerceAtMost(2)
            buildList {
                add(BrickBarrier(x = 0.08f, y = 0.46f, w = 0.19f, h = 0.022f))
                add(BrickBarrier(x = 0.73f, y = 0.46f, w = 0.19f, h = 0.022f))
                add(BrickBarrier(x = 0.37f, y = 0.54f, w = 0.26f, h = 0.022f, vx = 0.22f, minX = 0.14f, maxX = 0.86f))
                add(BrickBarrier(x = 0.20f, y = 0.65f, w = 0.16f, h = 0.020f))
                add(BrickBarrier(x = 0.64f, y = 0.65f, w = 0.16f, h = 0.020f))
                if (extraCount >= 2) {
                    add(BrickBarrier(x = 0.42f, y = 0.73f, w = 0.16f, h = 0.020f, vx = -0.19f, minX = 0.20f, maxX = 0.80f))
                }
            }
        }
    }
}

private fun initialBallForLevel(paddleX: Float, lvl: Int): BrickBall {
    val speedBoost = 1f + (lvl - 1) * 0.07f
    return BrickBall(
        x = paddleX,
        y = 0.84f,
        vx = 0.40f * speedBoost,
        vy = -0.65f * speedBoost
    )
}

private fun normalizeBallVelocity(vx: Float, vy: Float, targetSpeed: Float): Pair<Float, Float> {
    var nx = vx
    var ny = vy
    val minVertical = targetSpeed * 0.20f
    if (abs(ny) < minVertical) {
        ny = if (ny >= 0f) minVertical else -minVertical
    }
    val mag = sqrt(nx * nx + ny * ny).coerceAtLeast(0.001f)
    return (nx / mag * targetSpeed) to (ny / mag * targetSpeed)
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
    var obstacles by remember { mutableStateOf(buildObstaclesForLevel(1)) }
    var paddleX by remember { mutableFloatStateOf(0.5f) }
    var balls by remember { mutableStateOf(listOf(initialBallForLevel(0.5f, 1))) }
    var splitBannerUntilMs by remember { mutableLongStateOf(0L) }
    var clockElapsedMs by remember { mutableLongStateOf(0L) }
    var gameOverAtMs by remember { mutableLongStateOf(0L) }

    fun resetBallOnPaddle(lvl: Int) {
        balls = listOf(initialBallForLevel(paddleX, lvl))
    }

    fun startFreshGame() {
        level = 1
        lives = 3
        score = 0
        bricks = buildBricksForLevel(1)
        obstacles = buildObstaclesForLevel(1)
        splitBannerUntilMs = 0L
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
        val ballRadius = 0.013f

        while (gameState == BrickGameState.RUNNING) {
            val nowNanos = withFrameNanos { it }
            val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.030f)
            lastNanos = nowNanos
            clockElapsedMs = SystemClock.elapsedRealtime()

            // Move any dynamic level barriers smoothly
            if (obstacles.any { it.vx != 0f }) {
                obstacles = obstacles.map { obs ->
                    if (obs.vx == 0f) obs
                    else {
                        var nx = obs.x + obs.vx * dt
                        var nvx = obs.vx
                        if (nx < obs.minX) {
                            nx = obs.minX
                            nvx = abs(nvx)
                        } else if (nx + obs.w > obs.maxX) {
                            nx = obs.maxX - obs.w
                            nvx = -abs(nvx)
                        }
                        obs.copy(x = nx, vx = nvx)
                    }
                }
            }

            val baseSpeed = 0.76f * (1f + (level - 1) * 0.07f).coerceAtMost(1.48f)
            val mutableBricks = bricks.toMutableList()
            var bricksChanged = false
            var hitAny = false
            val spawnedSplitBalls = mutableListOf<BrickBall>()

            val subSteps = 2
            val subDt = dt / subSteps
            var workingBalls = balls

            for (step in 0 until subSteps) {
                val surviving = ArrayList<BrickBall>(workingBalls.size)
                for (b in workingBalls) {
                    var nx = b.x + b.vx * subDt
                    var ny = b.y + b.vy * subDt
                    var vx = b.vx
                    var vy = b.vy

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

                    // Paddle bounce
                    if (vy > 0f && ny + ballRadius >= paddleTopY && ny - ballRadius <= paddleTopY + 0.032f &&
                        nx >= paddleX - paddleHalfW - ballRadius && nx <= paddleX + paddleHalfW + ballRadius
                    ) {
                        val hitOffset = ((nx - paddleX) / paddleHalfW).coerceIn(-0.92f, 0.92f)
                        val speed = sqrt(vx * vx + vy * vy).coerceAtLeast(baseSpeed)
                        val angle = hitOffset * 1.08f
                        vx = speed * sin(angle)
                        vy = -speed * cos(angle)
                        ny = paddleTopY - ballRadius
                        hitAny = true
                    }

                    // Indestructible level barriers (Lv2+)
                    for (obs in obstacles) {
                        if (nx + ballRadius >= obs.x && nx - ballRadius <= obs.x + obs.w &&
                            ny + ballRadius >= obs.y && ny - ballRadius <= obs.y + obs.h
                        ) {
                            val overlapLeft = abs((nx + ballRadius) - obs.x)
                            val overlapRight = abs((obs.x + obs.w) - (nx - ballRadius))
                            val overlapTop = abs((ny + ballRadius) - obs.y)
                            val overlapBottom = abs((obs.y + obs.h) - (ny - ballRadius))
                            val minOverlap = minOf(overlapLeft, overlapRight, overlapTop, overlapBottom)
                            when (minOverlap) {
                                overlapLeft -> {
                                    nx = obs.x - ballRadius
                                    vx = -abs(vx)
                                }
                                overlapRight -> {
                                    nx = obs.x + obs.w + ballRadius
                                    vx = abs(vx)
                                }
                                overlapTop -> {
                                    ny = obs.y - ballRadius
                                    vy = -abs(vy)
                                }
                                else -> {
                                    ny = obs.y + obs.h + ballRadius
                                    vy = abs(vy)
                                }
                            }
                            val speed = sqrt(vx * vx + vy * vy).coerceAtLeast(baseSpeed)
                            val norm = normalizeBallVelocity(vx, vy, speed)
                            vx = norm.first
                            vy = norm.second
                            hitAny = true
                            break
                        }
                    }

                    // Pixel brick collision (1 brick per ball per sub-step)
                    var hitIdx = -1
                    for (idx in mutableBricks.indices) {
                        val brick = mutableBricks[idx]
                        val bx = BRICK_MARGIN + brick.col * (BRICK_W + BRICK_GAP)
                        val by = BRICK_TOP_OFFSET + brick.row * (BRICK_H + BRICK_GAP)
                        if (nx + ballRadius >= bx && nx - ballRadius <= bx + BRICK_W &&
                            ny + ballRadius >= by && ny - ballRadius <= by + BRICK_H
                        ) {
                            hitIdx = idx
                            val overlapLeft = abs((nx + ballRadius) - bx)
                            val overlapRight = abs((bx + BRICK_W) - (nx - ballRadius))
                            val overlapTop = abs((ny + ballRadius) - by)
                            val overlapBottom = abs((by + BRICK_H) - (ny - ballRadius))
                            if (minOf(overlapLeft, overlapRight) < minOf(overlapTop, overlapBottom)) {
                                vx = -vx
                            } else {
                                vy = -vy
                            }
                            val speed = sqrt(vx * vx + vy * vy).coerceAtLeast(baseSpeed)
                            val norm = normalizeBallVelocity(vx, vy, speed)
                            vx = norm.first
                            vy = norm.second
                            break
                        }
                    }

                    if (hitIdx >= 0) {
                        val target = mutableBricks[hitIdx]
                        bricksChanged = true
                        hitAny = true
                        if (target.hp > 1) {
                            mutableBricks[hitIdx] = target.copy(hp = target.hp - 1)
                            score += 10
                        } else {
                            mutableBricks.removeAt(hitIdx)
                            score += if (target.kind == BrickKind.SPLIT) 40 else 20

                            // Split skill brick -> spawn multi-balls (at least 3 active balls total!)
                            if (target.kind == BrickKind.SPLIT) {
                                val cx = BRICK_MARGIN + target.col * (BRICK_W + BRICK_GAP) + BRICK_W * 0.5f
                                val cy = BRICK_TOP_OFFSET + target.row * (BRICK_H + BRICK_GAP) + BRICK_H * 0.5f
                                val speed = sqrt(vx * vx + vy * vy).coerceAtLeast(baseSpeed)
                                val baseAngle = atan2(vy, vx)
                                val neededCount = maxOf(2, 3 - (workingBalls.size + spawnedSplitBalls.size))
                                val offsets = when (neededCount) {
                                    1 -> listOf(0.45f)
                                    2 -> listOf(-0.46f, 0.46f)
                                    else -> listOf(-0.55f, 0.35f, -0.25f)
                                }
                                offsets.forEach { deltaAngle ->
                                    if (workingBalls.size + spawnedSplitBalls.size < 9) {
                                        val ang = baseAngle + deltaAngle
                                        val norm = normalizeBallVelocity(speed * cos(ang), speed * sin(ang), speed)
                                        spawnedSplitBalls += BrickBall(
                                            x = cx.coerceIn(0.04f, 0.96f),
                                            y = cy.coerceIn(0.06f, 0.82f),
                                            vx = norm.first,
                                            vy = norm.second
                                        )
                                    }
                                }
                                splitBannerUntilMs = SystemClock.elapsedRealtime() + 1300L
                            }
                        }
                    }

                    if (ny <= 1.03f) {
                        surviving.add(BrickBall(nx, ny, vx, vy))
                    }
                }
                workingBalls = (surviving + spawnedSplitBalls).take(9)
                spawnedSplitBalls.clear()
                if (workingBalls.isEmpty() || mutableBricks.isEmpty()) break
            }

            if (bricksChanged) {
                bricks = mutableBricks
                if (score > localBest) {
                    localBest = score
                    onSaveBestScore(score)
                }
            }
            if (hitAny && currentHapticEnabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }

            if (mutableBricks.isEmpty()) {
                level++
                score += 100
                if (score > localBest) {
                    localBest = score
                    onSaveBestScore(score)
                }
                bricks = buildBricksForLevel(level)
                obstacles = buildObstaclesForLevel(level)
                splitBannerUntilMs = 0L
                resetBallOnPaddle(level)
                delay(280L)
                lastNanos = withFrameNanos { it }
                continue
            }

            if (workingBalls.isEmpty()) {
                lives--
                if (lives <= 0) {
                    balls = emptyList()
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
            } else {
                balls = workingBalls
            }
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
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "第 $level 关 · ♥ $lives",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (balls.size > 1) {
                                Text(
                                    text = "●×${balls.size}",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AccentAmber
                                )
                            }
                        }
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

                        val marginPx = BRICK_MARGIN * w
                        val gapPx = BRICK_GAP * w
                        val brickW = BRICK_W * w
                        val brickH = BRICK_H * h
                        val topOffsetPx = BRICK_TOP_OFFSET * h
                        val pxBevel = (2f * density).coerceAtLeast(2f)

                        // Tightly packed pixel-block style bricks
                        bricks.forEach { b ->
                            val bx = marginPx + b.col * (brickW + gapPx)
                            val by = topOffsetPx + b.row * (brickH + BRICK_GAP * h)
                            val baseColor = when (b.kind) {
                                BrickKind.SPLIT -> Color(0xFFFFC83D)
                                BrickKind.ARMORED -> if (b.hp >= 2) b.color else b.color.copy(alpha = 0.72f)
                                BrickKind.NORMAL -> b.color.copy(alpha = 0.90f)
                            }
                            drawRoundRect(
                                color = baseColor,
                                topLeft = Offset(bx, by),
                                size = Size(brickW, brickH),
                                cornerRadius = CornerRadius(2f, 2f)
                            )
                            // Pixel bevel highlight (top/left) & shadow (bottom/right)
                            drawRect(
                                color = Color.White.copy(alpha = if (b.kind == BrickKind.SPLIT) 0.55f else 0.30f),
                                topLeft = Offset(bx, by),
                                size = Size(brickW, pxBevel)
                            )
                            drawRect(
                                color = Color.Black.copy(alpha = 0.30f),
                                topLeft = Offset(bx, by + brickH - pxBevel),
                                size = Size(brickW, pxBevel)
                            )

                            if (b.kind == BrickKind.SPLIT) {
                                // 3-dot cyan prism emblem indicating >=3 ball split powerup
                                val dotSize = (minOf(brickW, brickH) * 0.24f).coerceAtLeast(3f)
                                val cy = by + (brickH - dotSize) * 0.5f
                                val cx = bx + brickW * 0.5f
                                val spread = dotSize * 1.45f
                                drawRect(Color(0xFF0E7490), Offset(cx - spread - dotSize * 0.5f, cy), Size(dotSize, dotSize))
                                drawRect(Color(0xFF06B6D4), Offset(cx - dotSize * 0.5f, cy), Size(dotSize, dotSize))
                                drawRect(Color(0xFF0E7490), Offset(cx + spread - dotSize * 0.5f, cy), Size(dotSize, dotSize))
                            } else if (b.hp > 1) {
                                // Armor pixel studs
                                val studSize = (minOf(brickW, brickH) * 0.22f).coerceAtLeast(2.5f)
                                drawRect(
                                    color = Color.White.copy(alpha = 0.75f),
                                    topLeft = Offset(bx + studSize, by + (brickH - studSize) * 0.5f),
                                    size = Size(studSize, studSize)
                                )
                                if (b.hp >= 3) {
                                    drawRect(
                                        color = Color.White.copy(alpha = 0.75f),
                                        topLeft = Offset(bx + brickW - studSize * 2f, by + (brickH - studSize) * 0.5f),
                                        size = Size(studSize, studSize)
                                    )
                                }
                            }
                        }

                        // Indestructible steel barriers (Level 2+)
                        obstacles.forEach { obs ->
                            val ox = obs.x * w
                            val oy = obs.y * h
                            val ow = obs.w * w
                            val oh = obs.h * h
                            drawRoundRect(
                                color = Color(0xFF475569),
                                topLeft = Offset(ox, oy),
                                size = Size(ow, oh),
                                cornerRadius = CornerRadius(3f, 3f)
                            )
                            drawRect(
                                color = Color(0xFF94A3B8),
                                topLeft = Offset(ox, oy),
                                size = Size(ow, pxBevel * 1.2f)
                            )
                            drawRect(
                                color = Color(0xFF1E293B),
                                topLeft = Offset(ox, oy + oh - pxBevel),
                                size = Size(ow, pxBevel)
                            )
                            // Steel corner rivets
                            val rivet = (oh * 0.34f).coerceAtLeast(3f)
                            val ry = oy + (oh - rivet) * 0.5f
                            drawRect(Color(0xFFE2E8F0), Offset(ox + rivet, ry), Size(rivet, rivet))
                            drawRect(Color(0xFFE2E8F0), Offset(ox + ow - rivet * 2f, ry), Size(rivet, rivet))
                        }

                        // Paddle
                        val pw = 0.27f * w
                        val ph = 16f * density * 0.6f
                        drawRoundRect(
                            color = AccentSky,
                            topLeft = Offset(paddleX * w - pw / 2f, 0.89f * h),
                            size = Size(pw, ph),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        drawRect(
                            color = Color.White.copy(alpha = 0.4f),
                            topLeft = Offset(paddleX * w - pw / 2f + 4f, 0.89f * h + 2f),
                            size = Size(pw - 8f, 3f)
                        )

                        // Active balls
                        val ballRadiusPx = 0.013f * minOf(w, h)
                        balls.forEachIndexed { idx, ball ->
                            val tint = if (idx == 0) Color.White else Color(0xFFFDE68A)
                            drawCircle(
                                color = tint,
                                radius = ballRadiusPx,
                                center = Offset(ball.x * w, ball.y * h)
                            )
                        }
                    }

                    // Transient multi-ball split notification banner
                    if (gameState == BrickGameState.RUNNING && clockElapsedMs < splitBannerUntilMs) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 10.dp),
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF1E293B).copy(alpha = 0.88f),
                            border = BorderStroke(0.8.dp, AccentAmber.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = "分裂能量块命中 · 多球齐发!",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = AccentAmber,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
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
                                            "击碎金色能量砖分裂多球 · 第2关起出现金属障碍挡板"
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
