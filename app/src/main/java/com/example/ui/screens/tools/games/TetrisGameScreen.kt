package com.example.ui.screens.tools.games

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.AccentSky
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.random.Random

private enum class TetrisState { READY, RUNNING, PAUSED, GAME_OVER }

private const val TETRIS_COLS = 10
private const val TETRIS_ROWS = 20

private data class TetrominoDef(
    val colorId: Int,
    val rotations: List<List<Pair<Int, Int>>>
)

private val TETROMINOES = listOf(
    // I
    TetrominoDef(
        1,
        listOf(
            listOf(0 to 1, 1 to 1, 2 to 1, 3 to 1),
            listOf(2 to 0, 2 to 1, 2 to 2, 2 to 3),
            listOf(0 to 2, 1 to 2, 2 to 2, 3 to 2),
            listOf(1 to 0, 1 to 1, 1 to 2, 1 to 3)
        )
    ),
    // O
    TetrominoDef(
        2,
        listOf(
            listOf(1 to 0, 2 to 0, 1 to 1, 2 to 1),
            listOf(1 to 0, 2 to 0, 1 to 1, 2 to 1),
            listOf(1 to 0, 2 to 0, 1 to 1, 2 to 1),
            listOf(1 to 0, 2 to 0, 1 to 1, 2 to 1)
        )
    ),
    // T
    TetrominoDef(
        3,
        listOf(
            listOf(1 to 0, 0 to 1, 1 to 1, 2 to 1),
            listOf(1 to 0, 1 to 1, 2 to 1, 1 to 2),
            listOf(0 to 1, 1 to 1, 2 to 1, 1 to 2),
            listOf(1 to 0, 0 to 1, 1 to 1, 1 to 2)
        )
    ),
    // S
    TetrominoDef(
        4,
        listOf(
            listOf(1 to 0, 2 to 0, 0 to 1, 1 to 1),
            listOf(1 to 0, 1 to 1, 2 to 1, 2 to 2),
            listOf(1 to 1, 2 to 1, 0 to 2, 1 to 2),
            listOf(0 to 0, 0 to 1, 1 to 1, 1 to 2)
        )
    ),
    // Z
    TetrominoDef(
        5,
        listOf(
            listOf(0 to 0, 1 to 0, 1 to 1, 2 to 1),
            listOf(2 to 0, 1 to 1, 2 to 1, 1 to 2),
            listOf(0 to 1, 1 to 1, 1 to 2, 2 to 2),
            listOf(1 to 0, 0 to 1, 1 to 1, 0 to 2)
        )
    ),
    // J
    TetrominoDef(
        6,
        listOf(
            listOf(0 to 0, 0 to 1, 1 to 1, 2 to 1),
            listOf(1 to 0, 2 to 0, 1 to 1, 1 to 2),
            listOf(0 to 1, 1 to 1, 2 to 1, 2 to 2),
            listOf(1 to 0, 1 to 1, 0 to 2, 1 to 2)
        )
    ),
    // L
    TetrominoDef(
        7,
        listOf(
            listOf(2 to 0, 0 to 1, 1 to 1, 2 to 1),
            listOf(1 to 0, 1 to 1, 1 to 2, 2 to 2),
            listOf(0 to 1, 1 to 1, 2 to 1, 0 to 2),
            listOf(0 to 0, 1 to 0, 1 to 1, 1 to 2)
        )
    )
)

private val TETRIS_PALETTE = mapOf(
    1 to AccentCyan,
    2 to AccentAmber,
    3 to AccentViolet,
    4 to AccentEmerald,
    5 to AccentCoral,
    6 to AccentSky,
    7 to AccentOrange
)

private data class ActivePiece(
    val shapeIdx: Int,
    val rotation: Int,
    val x: Int,
    val y: Int
)

private fun pieceCells(piece: ActivePiece): List<Pair<Int, Int>> =
    TETROMINOES[piece.shapeIdx].rotations[piece.rotation].map { (dx, dy) -> (piece.x + dx) to (piece.y + dy) }

private fun canPlacePiece(board: List<Int>, piece: ActivePiece): Boolean {
    return pieceCells(piece).all { (cx, cy) ->
        cx in 0 until TETRIS_COLS && cy < TETRIS_ROWS && (cy < 0 || board[cy * TETRIS_COLS + cx] == 0)
    }
}

private fun computeGhostY(board: List<Int>, piece: ActivePiece): Int {
    var test = piece
    while (canPlacePiece(board, test.copy(y = test.y + 1))) {
        test = test.copy(y = test.y + 1)
    }
    return test.y
}

@Composable
fun TetrisGameScreen(
    bestScore: Int,
    onSaveBestScore: (Int) -> Unit,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var gameState by remember { mutableStateOf(TetrisState.READY) }
    var board by remember { mutableStateOf(List(TETRIS_COLS * TETRIS_ROWS) { 0 }) }
    var activePiece by remember { mutableStateOf(ActivePiece(Random.nextInt(TETROMINOES.size), 0, 3, -1)) }
    var nextShapeIdx by remember { mutableIntStateOf(Random.nextInt(TETROMINOES.size)) }
    var score by remember { mutableIntStateOf(0) }
    var clearedLines by remember { mutableIntStateOf(0) }
    var localBest by remember(bestScore) { mutableIntStateOf(bestScore) }
    var dropAccSec by remember { mutableFloatStateOf(0f) }
    var cellSizePx by remember { mutableFloatStateOf(40f) }
    var gameOverAtMs by remember { mutableLongStateOf(0L) }

    val currentGameState by rememberUpdatedState(gameState)
    val currentHapticEnabled by rememberUpdatedState(hapticEnabled)

    fun startFreshGame() {
        val firstShape = Random.nextInt(TETROMINOES.size)
        nextShapeIdx = Random.nextInt(TETROMINOES.size)
        board = List(TETRIS_COLS * TETRIS_ROWS) { 0 }
        activePiece = ActivePiece(firstShape, 0, 3, -1)
        score = 0
        clearedLines = 0
        dropAccSec = 0f
        gameState = TetrisState.RUNNING
    }

    fun lockAndAdvancePiece(finalPiece: ActivePiece, dropBonus: Int) {
        val nextBoard = board.toMutableList()
        val colorId = TETROMINOES[finalPiece.shapeIdx].colorId
        var toppedOut = false
        for ((cx, cy) in pieceCells(finalPiece)) {
            if (cy < 0) {
                toppedOut = true
            } else if (cx in 0 until TETRIS_COLS && cy in 0 until TETRIS_ROWS) {
                nextBoard[cy * TETRIS_COLS + cx] = colorId
            }
        }

        if (toppedOut) {
            board = nextBoard
            gameOverAtMs = SystemClock.elapsedRealtime()
            gameState = TetrisState.GAME_OVER
            if (score > 0) onSaveBestScore(score)
            if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            return
        }

        // Clear full rows
        val remainingRows = mutableListOf<List<Int>>()
        var linesNow = 0
        for (r in 0 until TETRIS_ROWS) {
            val rowSlice = nextBoard.subList(r * TETRIS_COLS, (r + 1) * TETRIS_COLS)
            if (rowSlice.all { it != 0 }) {
                linesNow++
            } else {
                remainingRows += rowSlice.toList()
            }
        }

        val rebuilt = MutableList(TETRIS_COLS * TETRIS_ROWS) { 0 }
        val offsetRow = TETRIS_ROWS - remainingRows.size
        remainingRows.forEachIndexed { idx, rowData ->
            val targetRow = offsetRow + idx
            for (c in 0 until TETRIS_COLS) {
                rebuilt[targetRow * TETRIS_COLS + c] = rowData[c]
            }
        }
        board = rebuilt

        val level = 1 + clearedLines / 10
        val linePoints = when (linesNow) {
            1 -> 100 * level
            2 -> 300 * level
            3 -> 500 * level
            4 -> 800 * level
            else -> 0
        }
        clearedLines += linesNow
        score += linePoints + dropBonus
        if (score > localBest) {
            localBest = score
            onSaveBestScore(score)
        }
        if (linesNow > 0 && currentHapticEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }

        val spawned = ActivePiece(nextShapeIdx, 0, 3, -1)
        nextShapeIdx = Random.nextInt(TETROMINOES.size)
        if (!canPlacePiece(rebuilt, spawned)) {
            gameOverAtMs = SystemClock.elapsedRealtime()
            gameState = TetrisState.GAME_OVER
            if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        } else {
            activePiece = spawned
            dropAccSec = 0f
        }
    }

    fun tryMoveHorizontal(dx: Int): Boolean {
        val candidate = activePiece.copy(x = activePiece.x + dx)
        return if (canPlacePiece(board, candidate)) {
            activePiece = candidate
            true
        } else false
    }

    fun tryRotate(): Boolean {
        val nextRot = (activePiece.rotation + 1) % 4
        val kicks = listOf(0, -1, 1, -2, 2)
        for (kx in kicks) {
            val candidate = activePiece.copy(rotation = nextRot, x = activePiece.x + kx)
            if (canPlacePiece(board, candidate)) {
                activePiece = candidate
                return true
            }
        }
        return false
    }

    fun stepDown(softBonus: Int = 0) {
        val candidate = activePiece.copy(y = activePiece.y + 1)
        if (canPlacePiece(board, candidate)) {
            activePiece = candidate
            if (softBonus > 0) {
                score += softBonus
                if (score > localBest) {
                    localBest = score
                    onSaveBestScore(score)
                }
            }
        } else {
            lockAndAdvancePiece(activePiece, dropBonus = 0)
        }
    }

    fun hardDrop() {
        val ghostY = computeGhostY(board, activePiece)
        val rowsDropped = (ghostY - activePiece.y).coerceAtLeast(0)
        lockAndAdvancePiece(activePiece.copy(y = ghostY), dropBonus = rowsDropped * 2)
        if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && gameState == TetrisState.RUNNING) {
                gameState = TetrisState.PAUSED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(gameState) {
        if (gameState != TetrisState.RUNNING) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        while (gameState == TetrisState.RUNNING) {
            val nowNanos = withFrameNanos { it }
            val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
            lastNanos = nowNanos

            val level = 1 + clearedLines / 10
            val intervalSec = (0.72f - (level - 1) * 0.058f).coerceAtLeast(0.11f)
            dropAccSec += dt
            if (dropAccSec >= intervalSec) {
                dropAccSec -= intervalSec
                stepDown()
            }
        }
    }

    val currentLevel = 1 + clearedLines / 10

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "像素俄罗斯",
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
            val isPortrait = maxHeight > maxWidth

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .padding(horizontal = 14.dp, vertical = if (isPortrait) 10.dp else 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Compact HUD with next-piece pixel preview
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "得分 $score · LV.$currentLevel",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("tetris_score_text")
                            )
                            Text(
                                text = "消行 $clearedLines · 最高 $localBest",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "下一个",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Canvas(modifier = Modifier.size(width = 40.dp, height = 28.dp)) {
                                val def = TETROMINOES[nextShapeIdx]
                                val previewColor = TETRIS_PALETTE[def.colorId] ?: AccentCyan
                                val cells = def.rotations[0]
                                val cell = minOf(size.width / 4f, size.height / 3f)
                                cells.forEach { (cx, cy) ->
                                    drawRoundRect(
                                        color = previewColor,
                                        topLeft = Offset(cx * cell + 1f, cy * cell + 1f),
                                        size = Size(cell - 2f, cell - 2f),
                                        cornerRadius = CornerRadius(2f, 2f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Pure-gesture playfield (tap = rotate, horizontal drag = shift, slow down = soft drop, flick down = hard drop)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF0E131F),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.75f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(20.dp))
                            .pointerInput(Unit) {
                                val tapMaxDist = 14.dp.toPx()
                                val flickDownDist = 42.dp.toPx()
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    down.consume()

                                    when (currentGameState) {
                                        TetrisState.READY -> {
                                            startFreshGame()
                                            if (currentHapticEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            return@awaitEachGesture
                                        }
                                        TetrisState.PAUSED -> {
                                            gameState = TetrisState.RUNNING
                                            return@awaitEachGesture
                                        }
                                        TetrisState.GAME_OVER -> {
                                            if (SystemClock.elapsedRealtime() - gameOverAtMs > 280L) {
                                                startFreshGame()
                                                if (currentHapticEnabled) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            }
                                            return@awaitEachGesture
                                        }
                                        TetrisState.RUNNING -> Unit
                                    }

                                    val startTime = SystemClock.elapsedRealtime()
                                    val startPos = down.position
                                    var prevPos = down.position
                                    var accX = 0f
                                    var accY = 0f
                                    var totalDrag = 0f
                                    var didMoveOrDrop = false
                                    var didHardDrop = false

                                    val stepX = cellSizePx.coerceIn(18.dp.toPx(), 42.dp.toPx()) * 0.9f
                                    val stepY = cellSizePx.coerceIn(18.dp.toPx(), 42.dp.toPx()) * 0.75f

                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val active = event.changes.firstOrNull { it.id == down.id }
                                        if (active == null || !active.pressed) break
                                        active.consume()

                                        if (currentGameState != TetrisState.RUNNING || didHardDrop) continue

                                        val dx = active.position.x - prevPos.x
                                        val dy = active.position.y - prevPos.y
                                        prevPos = active.position
                                        totalDrag += hypot(dx, dy)
                                        accX += dx
                                        accY += dy

                                        while (abs(accX) >= stepX) {
                                            val dir = if (accX > 0f) 1 else -1
                                            if (tryMoveHorizontal(dir) && currentHapticEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                            accX -= dir * stepX
                                            didMoveOrDrop = true
                                        }

                                        val totalDy = active.position.y - startPos.y
                                        val totalDx = abs(active.position.x - startPos.x)
                                        val elapsed = SystemClock.elapsedRealtime() - startTime
                                        if (elapsed < 220L && totalDy > flickDownDist && totalDy > totalDx * 1.6f) {
                                            hardDrop()
                                            didHardDrop = true
                                            didMoveOrDrop = true
                                        } else if (accY >= stepY) {
                                            while (accY >= stepY) {
                                                stepDown(softBonus = 1)
                                                accY -= stepY
                                            }
                                            didMoveOrDrop = true
                                        }
                                    }

                                    if (!didMoveOrDrop && totalDrag < tapMaxDist && currentGameState == TetrisState.RUNNING) {
                                        if (tryRotate() && currentHapticEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("tetris_canvas")
                        ) {
                            drawRect(Color(0xFF0E131F))
                            val pad = 8.dp.toPx()
                            val availW = (size.width - pad * 2f).coerceAtLeast(100f)
                            val availH = (size.height - pad * 2f).coerceAtLeast(200f)
                            val cell = minOf(availW / TETRIS_COLS, availH / TETRIS_ROWS)
                            cellSizePx = cell

                            val boardW = cell * TETRIS_COLS
                            val boardH = cell * TETRIS_ROWS
                            val ox = (size.width - boardW) * 0.5f
                            val oy = (size.height - boardH) * 0.5f

                            // Matrix grid background & border
                            drawRect(
                                color = Color(0xFF141B2D),
                                topLeft = Offset(ox, oy),
                                size = Size(boardW, boardH)
                            )
                            val gridColor = Color(0xFF1E293B)
                            for (c in 0..TETRIS_COLS) {
                                drawLine(gridColor, Offset(ox + c * cell, oy), Offset(ox + c * cell, oy + boardH), 1f)
                            }
                            for (r in 0..TETRIS_ROWS) {
                                drawLine(gridColor, Offset(ox, oy + r * cell), Offset(ox + boardW, oy + r * cell), 1f)
                            }

                            fun drawCell(cx: Int, cy: Int, color: Color, alpha: Float = 1f) {
                                if (cy !in 0 until TETRIS_ROWS || cx !in 0 until TETRIS_COLS) return
                                val px = ox + cx * cell + 1.5f
                                val py = oy + cy * cell + 1.5f
                                val sz = cell - 3f
                                drawRoundRect(
                                    color = color.copy(alpha = alpha),
                                    topLeft = Offset(px, py),
                                    size = Size(sz, sz),
                                    cornerRadius = CornerRadius(3f, 3f)
                                )
                                drawRect(
                                    color = Color.White.copy(alpha = 0.28f * alpha),
                                    topLeft = Offset(px, py),
                                    size = Size(sz, (sz * 0.18f).coerceAtLeast(2f))
                                )
                            }

                            // Locked cells
                            for (r in 0 until TETRIS_ROWS) {
                                for (c in 0 until TETRIS_COLS) {
                                    val cid = board[r * TETRIS_COLS + c]
                                    if (cid != 0) {
                                        drawCell(c, r, TETRIS_PALETTE[cid] ?: AccentCyan)
                                    }
                                }
                            }

                            // Ghost landing shadow + active falling piece
                            if (gameState != TetrisState.READY) {
                                val pieceColor = TETRIS_PALETTE[TETROMINOES[activePiece.shapeIdx].colorId] ?: AccentCyan
                                val ghostY = computeGhostY(board, activePiece)
                                val ghostPiece = activePiece.copy(y = ghostY)
                                pieceCells(ghostPiece).forEach { (gx, gy) ->
                                    if (gy in 0 until TETRIS_ROWS && gx in 0 until TETRIS_COLS) {
                                        drawRoundRect(
                                            color = pieceColor.copy(alpha = 0.35f),
                                            topLeft = Offset(ox + gx * cell + 2f, oy + gy * cell + 2f),
                                            size = Size(cell - 4f, cell - 4f),
                                            cornerRadius = CornerRadius(3f, 3f),
                                            style = Stroke(width = 2f)
                                        )
                                    }
                                }
                                pieceCells(activePiece).forEach { (ax, ay) ->
                                    drawCell(ax, ay, pieceColor)
                                }
                            }

                            drawRect(
                                color = Color(0xFF475569).copy(alpha = 0.6f),
                                topLeft = Offset(ox, oy),
                                size = Size(boardW, boardH),
                                style = Stroke(width = 2f)
                            )
                        }

                        if (gameState != TetrisState.RUNNING) {
                            Surface(
                                modifier = Modifier.padding(24.dp),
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
                                        text = when (gameState) {
                                            TetrisState.READY -> "轻触屏幕立即开始"
                                            TetrisState.PAUSED -> "轻触继续 · 已消 $clearedLines 行"
                                            TetrisState.GAME_OVER -> "堆栈触顶 · $score 分"
                                            TetrisState.RUNNING -> ""
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (gameState == TetrisState.GAME_OVER) {
                                            "轻触屏幕任意位置重新挑战"
                                        } else {
                                            "轻点旋转 · 左右拖动平移 · 快速下滑直落"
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
