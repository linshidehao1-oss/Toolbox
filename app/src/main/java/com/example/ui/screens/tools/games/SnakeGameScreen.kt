package com.example.ui.screens.tools.games

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.abs
import kotlin.random.Random

private enum class SnakeDir { UP, DOWN, LEFT, RIGHT }
private enum class SnakeState { READY, RUNNING, PAUSED, GAME_OVER }
private data class GridPt(val x: Int, val y: Int)

private const val SNAKE_GRID = 18

@Composable
fun SnakeGameScreen(
    bestScore: Int,
    onSaveBestScore: (Int) -> Unit,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var gameState by remember { mutableStateOf(SnakeState.READY) }
    var wrapWalls by remember { mutableStateOf(false) }
    var snake by remember {
        mutableStateOf(listOf(GridPt(9, 9), GridPt(8, 9), GridPt(7, 9)))
    }
    var currentDir by remember { mutableStateOf(SnakeDir.RIGHT) }
    val dirQueue = remember { ArrayDeque<SnakeDir>(2) }
    var food by remember { mutableStateOf(GridPt(14, 9)) }
    var bonusFood by remember { mutableStateOf<GridPt?>(null) }
    var bonusTicks by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var localBest by remember(bestScore) { mutableIntStateOf(bestScore) }
    var gameOverAtMs by remember { mutableLongStateOf(0L) }

    fun spawnCell(occupied: List<GridPt>): GridPt {
        val free = buildList {
            for (y in 0 until SNAKE_GRID) {
                for (x in 0 until SNAKE_GRID) {
                    val p = GridPt(x, y)
                    if (p !in occupied) add(p)
                }
            }
        }
        return free.randomOrNull() ?: GridPt(0, 0)
    }

    fun isOpposite(a: SnakeDir, b: SnakeDir): Boolean =
        (a == SnakeDir.UP && b == SnakeDir.DOWN) ||
            (a == SnakeDir.DOWN && b == SnakeDir.UP) ||
            (a == SnakeDir.LEFT && b == SnakeDir.RIGHT) ||
            (a == SnakeDir.RIGHT && b == SnakeDir.LEFT)

    fun enqueueDir(next: SnakeDir) {
        val lastPlanned = dirQueue.lastOrNull() ?: currentDir
        if (!isOpposite(lastPlanned, next) && next != lastPlanned && dirQueue.size < 2) {
            dirQueue.addLast(next)
        }
    }

    fun restart() {
        val init = listOf(GridPt(9, 9), GridPt(8, 9), GridPt(7, 9))
        snake = init
        currentDir = SnakeDir.RIGHT
        dirQueue.clear()
        food = spawnCell(init)
        bonusFood = null
        bonusTicks = 0
        score = 0
        gameState = SnakeState.RUNNING
    }

    val currentGameState by rememberUpdatedState(gameState)
    val currentHapticEnabled by rememberUpdatedState(hapticEnabled)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && gameState == SnakeState.RUNNING) {
                gameState = SnakeState.PAUSED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(gameState) {
        if (gameState != SnakeState.RUNNING) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        var stepAccMs = 0f

        while (gameState == SnakeState.RUNNING) {
            val nowNanos = withFrameNanos { it }
            val dtMs = ((nowNanos - lastNanos) / 1_000_000f).coerceIn(1f, 50f)
            lastNanos = nowNanos
            stepAccMs += dtMs

            val stepIntervalMs = (150f - (score / 15f) * 3.5f).coerceAtLeast(74f)
            if (stepAccMs < stepIntervalMs) continue
            stepAccMs -= stepIntervalMs

            val nextDir = dirQueue.removeFirstOrNull() ?: currentDir
            currentDir = nextDir

            val head = snake.first()
            var nx = head.x + when (nextDir) {
                SnakeDir.LEFT -> -1
                SnakeDir.RIGHT -> 1
                else -> 0
            }
            var ny = head.y + when (nextDir) {
                SnakeDir.UP -> -1
                SnakeDir.DOWN -> 1
                else -> 0
            }

            if (wrapWalls) {
                nx = (nx + SNAKE_GRID) % SNAKE_GRID
                ny = (ny + SNAKE_GRID) % SNAKE_GRID
            } else if (nx !in 0 until SNAKE_GRID || ny !in 0 until SNAKE_GRID) {
                gameOverAtMs = SystemClock.elapsedRealtime()
                gameState = SnakeState.GAME_OVER
                if (score > 0) onSaveBestScore(score)
                if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                break
            }

            val nextHead = GridPt(nx, ny)
            val ateNormal = nextHead == food
            val ateBonus = nextHead == bonusFood
            val bodyToCheck = if (ateNormal || ateBonus) snake else snake.dropLast(1)
            if (nextHead in bodyToCheck) {
                gameOverAtMs = SystemClock.elapsedRealtime()
                gameState = SnakeState.GAME_OVER
                if (score > 0) onSaveBestScore(score)
                if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                break
            }

            val nextSnake = if (ateNormal || ateBonus) {
                listOf(nextHead) + snake
            } else {
                listOf(nextHead) + snake.dropLast(1)
            }
            snake = nextSnake

            if (ateNormal) {
                score += 10
                if (score > localBest) {
                    localBest = score
                    onSaveBestScore(score)
                }
                food = spawnCell(nextSnake + listOfNotNull(bonusFood))
                if (bonusFood == null && Random.nextFloat() < 0.22f) {
                    bonusFood = spawnCell(nextSnake + food)
                    bonusTicks = 38
                }
                if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } else if (ateBonus) {
                score += 30
                if (score > localBest) {
                    localBest = score
                    onSaveBestScore(score)
                }
                bonusFood = null
                bonusTicks = 0
                if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }

            if (bonusFood != null) {
                bonusTicks--
                if (bonusTicks <= 0) bonusFood = null
            }
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "霓虹贪吃蛇",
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
            // Whole screen area accepts continuous multi-turn swipe gestures
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 580.dp)
                    .padding(14.dp)
                    .pointerInput(Unit) {
                        val turnThreshold = 16.dp.toPx()
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            var anchor = down.position

                            when (currentGameState) {
                                SnakeState.READY -> gameState = SnakeState.RUNNING
                                SnakeState.PAUSED -> gameState = SnakeState.RUNNING
                                SnakeState.GAME_OVER -> {
                                    if (SystemClock.elapsedRealtime() - gameOverAtMs > 280L) {
                                        restart()
                                    }
                                }
                                SnakeState.RUNNING -> Unit
                            }

                            while (true) {
                                val event = awaitPointerEvent()
                                val active = event.changes.firstOrNull { it.id == down.id }
                                if (active == null || !active.pressed) break
                                active.consume()

                                val dx = active.position.x - anchor.x
                                val dy = active.position.y - anchor.y
                                if (abs(dx) >= turnThreshold || abs(dy) >= turnThreshold) {
                                    val d = if (abs(dx) > abs(dy)) {
                                        if (dx > 0f) SnakeDir.RIGHT else SnakeDir.LEFT
                                    } else {
                                        if (dy > 0f) SnakeDir.DOWN else SnakeDir.UP
                                    }
                                    enqueueDir(d)
                                    // Reset anchor so user can chain consecutive turns in one swipe without lifting finger
                                    anchor = active.position
                                }
                            }
                        }
                    },
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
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
                            text = "得分 $score · 最高 $localBest",
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { wrapWalls = !wrapWalls },
                            color = if (wrapWalls) AccentEmerald.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = if (wrapWalls) "穿墙模式 · 开" else "撞墙模式",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (wrapWalls) AccentEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(22.dp))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().testTag("snake_canvas")) {
                            drawRect(Color(0xFF101521))
                            val cell = size.width / SNAKE_GRID
                            for (i in 1 until SNAKE_GRID) {
                                val pos = i * cell
                                drawLine(Color.White.copy(alpha = 0.04f), Offset(pos, 0f), Offset(pos, size.height))
                                drawLine(Color.White.copy(alpha = 0.04f), Offset(0f, pos), Offset(size.width, pos))
                            }

                            drawCircle(
                                color = AccentCoral,
                                radius = cell * 0.38f,
                                center = Offset((food.x + 0.5f) * cell, (food.y + 0.5f) * cell)
                            )
                            bonusFood?.let { bf ->
                                drawCircle(
                                    color = AccentAmber,
                                    radius = cell * 0.44f,
                                    center = Offset((bf.x + 0.5f) * cell, (bf.y + 0.5f) * cell)
                                )
                            }

                            snake.forEachIndexed { idx, pt ->
                                val isHead = idx == 0
                                val pad = if (isHead) 1.5f else 2.5f
                                drawRoundRect(
                                    color = if (isHead) AccentCyan else AccentEmerald.copy(alpha = (1f - idx * 0.02f).coerceAtLeast(0.45f)),
                                    topLeft = Offset(pt.x * cell + pad, pt.y * cell + pad),
                                    size = Size(cell - pad * 2, cell - pad * 2),
                                    cornerRadius = CornerRadius(cell * 0.25f, cell * 0.25f)
                                )
                            }
                        }

                        if (gameState != SnakeState.RUNNING) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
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
                                                SnakeState.READY -> "任意滑动或轻触立即开跑"
                                                SnakeState.PAUSED -> "轻触继续贪吃蛇"
                                                SnakeState.GAME_OVER -> "游戏结束 · $score 分"
                                                SnakeState.RUNNING -> ""
                                            },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "支持不抬手连续拐弯手势 · 屏幕下方空白区也可滑动",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "在屏幕任意位置上下左右连续滑动控向，无需抬手",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
