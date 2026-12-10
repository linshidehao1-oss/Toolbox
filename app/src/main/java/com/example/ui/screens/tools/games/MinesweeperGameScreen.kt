package com.example.ui.screens.tools.games

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.AccentSky
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.random.Random

enum class MineDifficulty(val label: String, val gridSize: Int, val mineCount: Int) {
    EASY("9×9 · 10雷", 9, 10),
    MEDIUM("12×12 · 22雷", 12, 22),
    HARD("14×14 · 36雷", 14, 36)
}

data class MineCell(
    val isMine: Boolean = false,
    val isRevealed: Boolean = false,
    val isFlagged: Boolean = false,
    val adjacentMines: Int = 0
)

enum class MineStatus { READY, PLAYING, WON, LOST }

data class MineStepResult(
    val board: List<MineCell>,
    val hitMine: Boolean,
    val won: Boolean
)

fun createEmptyMinefield(gridSize: Int): List<MineCell> =
    List(gridSize * gridSize) { MineCell() }

fun generateMinefield(
    gridSize: Int,
    mineCount: Int,
    safeIndex: Int,
    random: Random = Random.Default
): List<MineCell> {
    val total = gridSize * gridSize
    val safeRow = safeIndex / gridSize
    val safeCol = safeIndex % gridSize

    val excluded = mutableSetOf<Int>()
    for (dr in -1..1) {
        for (dc in -1..1) {
            val nr = safeRow + dr
            val nc = safeCol + dc
            if (nr in 0 until gridSize && nc in 0 until gridSize) {
                excluded.add(nr * gridSize + nc)
            }
        }
    }

    val candidates = (0 until total).filter { it !in excluded }.shuffled(random)
    val chosen = candidates.take(mineCount.coerceAtMost(candidates.size)).toSet()

    val cells = MutableList(total) { idx ->
        MineCell(isMine = idx in chosen)
    }

    for (r in 0 until gridSize) {
        for (c in 0 until gridSize) {
            val idx = r * gridSize + c
            if (cells[idx].isMine) continue
            var count = 0
            for (dr in -1..1) {
                for (dc in -1..1) {
                    if (dr == 0 && dc == 0) continue
                    val nr = r + dr
                    val nc = c + dc
                    if (nr in 0 until gridSize && nc in 0 until gridSize) {
                        if (cells[nr * gridSize + nc].isMine) count++
                    }
                }
            }
            cells[idx] = cells[idx].copy(adjacentMines = count)
        }
    }
    return cells
}

fun revealMineCell(
    board: List<MineCell>,
    gridSize: Int,
    index: Int
): MineStepResult {
    if (index !in board.indices) return MineStepResult(board, hitMine = false, won = false)
    val target = board[index]
    if (target.isFlagged) return MineStepResult(board, hitMine = false, won = false)

    val mutable = board.toMutableList()

    if (target.isRevealed) {
        if (target.adjacentMines > 0) {
            val r = index / gridSize
            val c = index % gridSize
            val neighbors = mutableListOf<Int>()
            var flagCount = 0
            for (dr in -1..1) {
                for (dc in -1..1) {
                    if (dr == 0 && dc == 0) continue
                    val nr = r + dr
                    val nc = c + dc
                    if (nr in 0 until gridSize && nc in 0 until gridSize) {
                        val nIdx = nr * gridSize + nc
                        neighbors.add(nIdx)
                        if (mutable[nIdx].isFlagged) flagCount++
                    }
                }
            }
            if (flagCount == target.adjacentMines) {
                for (nIdx in neighbors) {
                    val neighbor = mutable[nIdx]
                    if (!neighbor.isRevealed && !neighbor.isFlagged) {
                        if (neighbor.isMine) {
                            revealAllMines(mutable)
                            return MineStepResult(mutable, hitMine = true, won = false)
                        }
                        floodReveal(mutable, gridSize, nIdx)
                    }
                }
            }
        }
        val won = isMinefieldCleared(mutable)
        return MineStepResult(mutable, hitMine = false, won = won)
    }

    if (target.isMine) {
        revealAllMines(mutable)
        return MineStepResult(mutable, hitMine = true, won = false)
    }

    floodReveal(mutable, gridSize, index)
    val won = isMinefieldCleared(mutable)
    return MineStepResult(mutable, hitMine = false, won = won)
}

private fun floodReveal(board: MutableList<MineCell>, gridSize: Int, startIndex: Int) {
    val queue = ArrayDeque<Int>()
    queue.addLast(startIndex)
    while (queue.isNotEmpty()) {
        val current = queue.removeFirst()
        val cell = board[current]
        if (cell.isRevealed || cell.isFlagged || cell.isMine) continue
        board[current] = cell.copy(isRevealed = true)
        if (cell.adjacentMines == 0) {
            val r = current / gridSize
            val c = current % gridSize
            for (dr in -1..1) {
                for (dc in -1..1) {
                    if (dr == 0 && dc == 0) continue
                    val nr = r + dr
                    val nc = c + dc
                    if (nr in 0 until gridSize && nc in 0 until gridSize) {
                        val nIdx = nr * gridSize + nc
                        if (!board[nIdx].isRevealed && !board[nIdx].isFlagged && !board[nIdx].isMine) {
                            queue.addLast(nIdx)
                        }
                    }
                }
            }
        }
    }
}

private fun revealAllMines(board: MutableList<MineCell>) {
    for (i in board.indices) {
        if (board[i].isMine) {
            board[i] = board[i].copy(isRevealed = true)
        }
    }
}

private fun isMinefieldCleared(board: List<MineCell>): Boolean =
    board.all { it.isMine || it.isRevealed }

@Composable
fun MinesweeperGameScreen(
    bestTimeSec: Int,
    onSaveBestTimeSec: (Int) -> Unit,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var difficulty by remember { mutableStateOf(MineDifficulty.EASY) }
    var board by remember { mutableStateOf(createEmptyMinefield(difficulty.gridSize)) }
    var status by remember { mutableStateOf(MineStatus.READY) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var localBest by remember(bestTimeSec) { mutableIntStateOf(bestTimeSec) }
    var isBackgroundPaused by remember { mutableStateOf(false) }

    fun resetGame(newDiff: MineDifficulty = difficulty) {
        difficulty = newDiff
        board = createEmptyMinefield(newDiff.gridSize)
        status = MineStatus.READY
        elapsedSec = 0
    }

    fun toggleFlag(index: Int) {
        if (status == MineStatus.WON || status == MineStatus.LOST) return
        val cell = board.getOrNull(index) ?: return
        if (cell.isRevealed) return
        val updated = board.toMutableList()
        updated[index] = cell.copy(isFlagged = !cell.isFlagged)
        board = updated
        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun revealAt(index: Int) {
        if (status == MineStatus.WON || status == MineStatus.LOST) {
            resetGame()
            return
        }
        val currentBoard = if (status == MineStatus.READY) {
            status = MineStatus.PLAYING
            generateMinefield(difficulty.gridSize, difficulty.mineCount, index)
        } else {
            board
        }

        val result = revealMineCell(currentBoard, difficulty.gridSize, index)
        board = result.board
        if (result.hitMine) {
            status = MineStatus.LOST
            if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        } else if (result.won) {
            status = MineStatus.WON
            val sec = elapsedSec.coerceAtLeast(1)
            if (localBest == 0 || sec < localBest) {
                localBest = sec
            }
            onSaveBestTimeSec(sec)
            if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        } else {
            if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> isBackgroundPaused = true
                Lifecycle.Event.ON_START -> isBackgroundPaused = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(status, isBackgroundPaused) {
        if (status != MineStatus.PLAYING || isBackgroundPaused) return@LaunchedEffect
        var last = SystemClock.elapsedRealtime()
        var acc = 0L
        while (status == MineStatus.PLAYING && !isBackgroundPaused) {
            delay(250L)
            val now = SystemClock.elapsedRealtime()
            acc += (now - last).coerceIn(0L, 500L)
            last = now
            if (acc >= 1000L) {
                elapsedSec += (acc / 1000L).toInt()
                acc %= 1000L
            }
        }
    }

    val flaggedCount = board.count { it.isFlagged }
    val minesRemaining = difficulty.mineCount - flaggedCount

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "经典扫雷",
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
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // HUD Card with tappable difficulty switcher (no bulky buttons)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("剩余雷数", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "$minesRemaining",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = AccentCoral,
                                modifier = Modifier.testTag("mines_remaining_text")
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val entries = MineDifficulty.entries
                                    val next = entries[(difficulty.ordinal + 1) % entries.size]
                                    resetGame(next)
                                },
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "${difficulty.label} ▾",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (localBest > 0) "用时 / 最佳 ${localBest}s" else "用时",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${elapsedSec}s",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (status == MineStatus.WON || status == MineStatus.LOST) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { resetGame() },
                        shape = RoundedCornerShape(14.dp),
                        color = if (status == MineStatus.WON) AccentEmerald.copy(alpha = 0.14f) else AccentCoral.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, if (status == MineStatus.WON) AccentEmerald else AccentCoral)
                    ) {
                        Text(
                            text = if (status == MineStatus.WON) {
                                "排雷成功（用时 ${elapsedSec} 秒）· 轻触此处开启新一局"
                            } else {
                                "踩到地雷啦！轻触此处或棋盘立即重开"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (status == MineStatus.WON) AccentEmerald else AccentCoral,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }

                // Isolated Grid Board so timer ticks do NOT recompose 81/144/196 cells!
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    MinefieldBoard(
                        gridSize = difficulty.gridSize,
                        board = board,
                        onReveal = ::revealAt,
                        onToggleFlag = ::toggleFlag
                    )
                }

                Text(
                    text = "轻触格子挖开 · 长按 0.28s 快速插旗 · 点数字自动展开安全格",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MinefieldBoard(
    gridSize: Int,
    board: List<MineCell>,
    onReveal: (Int) -> Unit,
    onToggleFlag: (Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f))
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            val spacing = if (gridSize >= 14) 2.dp else 3.dp
            val cellSize = ((maxWidth - spacing * (gridSize - 1)) / gridSize)
            val fontSize = when {
                gridSize <= 9 -> 15.sp
                gridSize <= 12 -> 12.sp
                else -> 10.sp
            }
            val cornerRadius = if (gridSize >= 14) 4.dp else 6.dp
            val revealedBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            val hiddenBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            val outlineBase = MaterialTheme.colorScheme.outline
            val defaultNumColor = MaterialTheme.colorScheme.onSurface

            // Single board-level pointer handler avoids creating 196 separate gesture detectors!
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(gridSize) {
                        val stepPx = (cellSize + spacing).toPx()
                        val moveSlop = 12.dp.toPx()
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            val col = (down.position.x / stepPx).toInt().coerceIn(0, gridSize - 1)
                            val row = (down.position.y / stepPx).toInt().coerceIn(0, gridSize - 1)
                            val cellIndex = row * gridSize + col
                            var cancelled = false
                            var longPressed = false

                            // Fast 260ms long-press flag detection without waiting for lift
                            withTimeoutOrNull(260L) {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val active = event.changes.firstOrNull { it.id == down.id }
                                    if (active == null || !active.pressed) {
                                        return@withTimeoutOrNull true
                                    }
                                    val dist = maxOf(
                                        abs(active.position.x - down.position.x),
                                        abs(active.position.y - down.position.y)
                                    )
                                    if (dist > moveSlop) {
                                        cancelled = true
                                        return@withTimeoutOrNull true
                                    }
                                }
                            } ?: run {
                                if (!cancelled) {
                                    longPressed = true
                                    onToggleFlag(cellIndex)
                                }
                            }

                            if (!cancelled && !longPressed) {
                                onReveal(cellIndex)
                            }
                        }
                    }
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
                    for (r in 0 until gridSize) {
                        Row(horizontalArrangement = Arrangement.spacedBy(spacing)) {
                            for (c in 0 until gridSize) {
                                val idx = r * gridSize + c
                                val cell = board[idx]
                                val bgColor = when {
                                    cell.isRevealed && cell.isMine -> AccentCoral.copy(alpha = 0.88f)
                                    cell.isRevealed -> revealedBg
                                    cell.isFlagged -> AccentAmber.copy(alpha = 0.22f)
                                    else -> hiddenBg
                                }
                                val numberColor = when (cell.adjacentMines) {
                                    1 -> BrandIndigo
                                    2 -> AccentEmerald
                                    3 -> AccentCoral
                                    4 -> AccentViolet
                                    5 -> AccentOrange
                                    6 -> AccentSky
                                    else -> defaultNumColor
                                }

                                Box(
                                    modifier = Modifier
                                        .size(cellSize)
                                        .clip(RoundedCornerShape(cornerRadius))
                                        .background(bgColor)
                                        .border(
                                            width = 0.6.dp,
                                            color = outlineBase.copy(alpha = if (cell.isRevealed) 0.35f else 0.7f),
                                            shape = RoundedCornerShape(cornerRadius)
                                        )
                                        .testTag("mine_cell_$idx"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when {
                                        cell.isRevealed && cell.isMine -> Text(
                                            text = "✕",
                                            fontSize = fontSize,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White
                                        )
                                        cell.isRevealed && cell.adjacentMines > 0 -> Text(
                                            text = "${cell.adjacentMines}",
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = fontSize,
                                            fontWeight = FontWeight.Bold,
                                            color = numberColor
                                        )
                                        !cell.isRevealed && cell.isFlagged -> Icon(
                                            imageVector = Icons.Rounded.Flag,
                                            contentDescription = "已插旗",
                                            tint = AccentCoral,
                                            modifier = Modifier.size(cellSize * 0.55f)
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
