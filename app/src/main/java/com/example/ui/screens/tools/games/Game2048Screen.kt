package com.example.ui.screens.tools.games

import android.os.SystemClock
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.sp
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.abs
import kotlin.random.Random

enum class SwipeDir2048 { UP, DOWN, LEFT, RIGHT }

data class MoveResult2048(
    val board: List<Int>,
    val scoreGained: Int,
    val moved: Boolean
)

fun createInitialBoard2048(random: Random = Random.Default): List<Int> {
    var board = List(16) { 0 }
    board = spawnTile2048(board, random)
    board = spawnTile2048(board, random)
    return board
}

fun spawnTile2048(board: List<Int>, random: Random = Random.Default): List<Int> {
    val emptyIndices = board.indices.filter { board[it] == 0 }
    if (emptyIndices.isEmpty()) return board
    val pick = emptyIndices[random.nextInt(emptyIndices.size)]
    val value = if (random.nextFloat() < 0.9f) 2 else 4
    return board.toMutableList().apply { this[pick] = value }
}

private fun mergeLineLeft(line: List<Int>): Pair<List<Int>, Int> {
    val nonZero = line.filter { it != 0 }
    val out = mutableListOf<Int>()
    var gained = 0
    var i = 0
    while (i < nonZero.size) {
        if (i + 1 < nonZero.size && nonZero[i] == nonZero[i + 1]) {
            val merged = nonZero[i] * 2
            out.add(merged)
            gained += merged
            i += 2
        } else {
            out.add(nonZero[i])
            i += 1
        }
    }
    while (out.size < 4) out.add(0)
    return out to gained
}

fun applySwipe2048(board: List<Int>, dir: SwipeDir2048): MoveResult2048 {
    val next = board.toMutableList()
    var totalGained = 0
    for (idx in 0 until 4) {
        val line = when (dir) {
            SwipeDir2048.LEFT -> listOf(board[idx * 4], board[idx * 4 + 1], board[idx * 4 + 2], board[idx * 4 + 3])
            SwipeDir2048.RIGHT -> listOf(board[idx * 4 + 3], board[idx * 4 + 2], board[idx * 4 + 1], board[idx * 4])
            SwipeDir2048.UP -> listOf(board[idx], board[4 + idx], board[8 + idx], board[12 + idx])
            SwipeDir2048.DOWN -> listOf(board[12 + idx], board[8 + idx], board[4 + idx], board[idx])
        }
        val (merged, gained) = mergeLineLeft(line)
        totalGained += gained
        when (dir) {
            SwipeDir2048.LEFT -> for (c in 0 until 4) next[idx * 4 + c] = merged[c]
            SwipeDir2048.RIGHT -> for (c in 0 until 4) next[idx * 4 + (3 - c)] = merged[c]
            SwipeDir2048.UP -> for (r in 0 until 4) next[r * 4 + idx] = merged[r]
            SwipeDir2048.DOWN -> for (r in 0 until 4) next[(3 - r) * 4 + idx] = merged[r]
        }
    }
    return MoveResult2048(
        board = next,
        scoreGained = totalGained,
        moved = next != board
    )
}

fun hasMovesRemaining2048(board: List<Int>): Boolean {
    if (board.any { it == 0 }) return true
    for (r in 0 until 4) {
        for (c in 0 until 4) {
            val v = board[r * 4 + c]
            if (r + 1 < 4 && board[(r + 1) * 4 + c] == v) return true
            if (c + 1 < 4 && board[r * 4 + (c + 1)] == v) return true
        }
    }
    return false
}

@Composable
fun Game2048Screen(
    bestScore: Int,
    onSaveBestScore: (Int) -> Unit,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var board by remember { mutableStateOf(createInitialBoard2048()) }
    var score by remember { mutableIntStateOf(0) }
    var localBest by remember(bestScore) { mutableIntStateOf(bestScore) }
    var prevBoard by remember { mutableStateOf<List<Int>?>(null) }
    var prevScore by remember { mutableIntStateOf(0) }
    var undosLeft by remember { mutableIntStateOf(3) }
    var isGameOver by remember { mutableStateOf(false) }
    var gameOverAtMs by remember { mutableLongStateOf(0L) }
    var lastTapMs by remember { mutableLongStateOf(0L) }

    fun restart() {
        board = createInitialBoard2048()
        score = 0
        prevBoard = null
        prevScore = 0
        undosLeft = 3
        isGameOver = false
    }

    fun tryUndo() {
        val pb = prevBoard ?: return
        if (undosLeft <= 0 || isGameOver) return
        board = pb
        score = prevScore
        prevBoard = null
        undosLeft--
        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun handleSwipe(dir: SwipeDir2048) {
        if (isGameOver) return
        val result = applySwipe2048(board, dir)
        if (!result.moved) return

        prevBoard = board
        prevScore = score
        val nextBoard = spawnTile2048(result.board)
        val nextScore = score + result.scoreGained
        board = nextBoard
        score = nextScore
        if (nextScore > localBest) {
            localBest = nextScore
            onSaveBestScore(nextScore)
        }
        if (hapticEnabled) {
            haptic.performHapticFeedback(
                if (result.scoreGained > 0) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
            )
        }
        if (!hasMovesRemaining2048(nextBoard)) {
            gameOverAtMs = SystemClock.elapsedRealtime()
            isGameOver = true
        }
    }

    val currentGameOver by rememberUpdatedState(isGameOver)
    val currentHapticEnabled by rememberUpdatedState(hapticEnabled)

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "2048 合体",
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
            // Whole screen area tracks low-latency zero-slop swipes + double-tap undo
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .padding(16.dp)
                    .pointerInput(Unit) {
                        val swipeThreshold = 18.dp.toPx()
                        val tapSlop = 10.dp.toPx()
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            val downPos = down.position
                            val downMs = SystemClock.elapsedRealtime()
                            var maxDist = 0f
                            var swipedThisStroke = false
                            var longPressResetFired = false

                            if (currentGameOver && downMs - gameOverAtMs > 280L) {
                                restart()
                                if (currentHapticEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                return@awaitEachGesture
                            }

                            while (true) {
                                val event = awaitPointerEvent()
                                val active = event.changes.firstOrNull { it.id == down.id }
                                if (active == null || !active.pressed) break
                                active.consume()

                                val dx = active.position.x - downPos.x
                                val dy = active.position.y - downPos.y
                                val dist = maxOf(abs(dx), abs(dy))
                                if (dist > maxDist) maxDist = dist

                                if (!swipedThisStroke && dist >= swipeThreshold) {
                                    swipedThisStroke = true
                                    val dir = if (abs(dx) > abs(dy)) {
                                        if (dx > 0f) SwipeDir2048.RIGHT else SwipeDir2048.LEFT
                                    } else {
                                        if (dy > 0f) SwipeDir2048.DOWN else SwipeDir2048.UP
                                    }
                                    handleSwipe(dir)
                                } else if (!swipedThisStroke && !longPressResetFired && maxDist < tapSlop &&
                                    SystemClock.elapsedRealtime() - downMs > 650L
                                ) {
                                    longPressResetFired = true
                                    restart()
                                    if (currentHapticEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                }
                            }

                            if (!swipedThisStroke && !longPressResetFired && maxDist < tapSlop) {
                                val upMs = SystemClock.elapsedRealtime()
                                if (upMs - lastTapMs <= 300L) {
                                    lastTapMs = 0L
                                    tryUndo()
                                } else {
                                    lastTapMs = upMs
                                }
                            }
                        }
                    },
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("当前分数", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "$score",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("最高纪录", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "$localBest",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = AccentAmber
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
                            .background(Color(0xFFBBADA0))
                            .padding(10.dp)
                            .testTag("board_2048")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            for (r in 0 until 4) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    for (c in 0 until 4) {
                                        val value = board[r * 4 + c]
                                        val (bg, fg) = tileColors2048(value)
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(bg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (value > 0) {
                                                Text(
                                                    text = "$value",
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = when {
                                                        value < 100 -> 26.sp
                                                        value < 1000 -> 22.sp
                                                        else -> 18.sp
                                                    },
                                                    color = fg
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (isGameOver) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.55f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("无法继续移动", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                        Text("本局得分：$score（最高块 ${board.maxOrNull() ?: 0}）", style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            text = "轻触屏幕任意位置再来一局",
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
                    text = "上下左右滑动合体 · 双击撤回上步（剩 $undosLeft 次）· 长按重开",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun tileColors2048(value: Int): Pair<Color, Color> = when (value) {
    0 -> Color(0xFFCDC1B4) to Color.Transparent
    2 -> Color(0xFFEEE4DA) to Color(0xFF776E65)
    4 -> Color(0xFFEDE0C8) to Color(0xFF776E65)
    8 -> Color(0xFFF2B179) to Color.White
    16 -> Color(0xFFF59563) to Color.White
    32 -> Color(0xFFF67C5F) to Color.White
    64 -> Color(0xFFF65E3B) to Color.White
    128 -> Color(0xFFEDCF72) to Color.White
    256 -> Color(0xFFEDCC61) to Color.White
    512 -> Color(0xFFEDC850) to Color.White
    1024 -> Color(0xFFEDC53F) to Color.White
    2048 -> Color(0xFFEDC22E) to Color.White
    else -> Color(0xFF3C3A32) to Color.White
}
