package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.model.ToolId
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun GameCustomEmblem(
    toolId: ToolId,
    accent: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        // Subtle glossy top-left inner sheen on every game badge
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isDark) 0.14f else 0.35f),
                    Color.Transparent
                )
            ),
            topLeft = Offset.Zero,
            size = Size(size.width, size.height * 0.55f),
            cornerRadius = CornerRadius(14f, 14f)
        )

        when (toolId) {
            ToolId.GAME_DINO_RUN -> drawKangarooEmblem()
            ToolId.GAME_2048 -> draw2048Emblem()
            ToolId.GAME_SNAKE -> drawSnakeEmblem()
            ToolId.GAME_BRICK_BREAKER -> drawBrickBreakerEmblem()
            ToolId.GAME_FLAPPY_HOP -> drawFlappyEmblem()
            ToolId.GAME_MINESWEEPER -> drawMinesweeperEmblem()
            ToolId.GAME_WHACK_A_MOLE -> drawMoleEmblem()
            ToolId.GAME_MEMORY_SIMON -> drawSimonEmblem()
            ToolId.GAME_TETRIS -> drawTetrisEmblem()
            ToolId.GAME_SPACE_SHOOTER -> drawStarfighterEmblem()
            else -> drawCircle(accent, radius = size.minDimension * 0.28f)
        }
    }
}

private fun DrawScope.drawKangarooEmblem() {
    val u = size.minDimension / 16f
    val amber = Color(0xFFF59E0B)
    val belly = Color(0xFFFDE68A)
    val darkEye = Color(0xFF0F172A)
    val turf = Color(0xFF34D399)

    // Ground & hurdle
    drawLine(
        color = turf,
        start = Offset(1.8f * u, 13.4f * u),
        end = Offset(14.2f * u, 13.4f * u),
        strokeWidth = 1.1f * u,
        cap = StrokeCap.Round
    )
    drawRoundRect(
        color = Color(0xFF10B981),
        topLeft = Offset(11.3f * u, 10.5f * u),
        size = Size(2.0f * u, 2.9f * u),
        cornerRadius = CornerRadius(0.5f * u)
    )

    // Pixel kangaroo silhouette (tail, body, ears, snout, belly, legs)
    // Tail
    drawRoundRect(amber, Offset(2.0f * u, 9.8f * u), Size(3.6f * u, 1.5f * u), CornerRadius(0.6f * u))
    drawRoundRect(amber, Offset(1.4f * u, 8.6f * u), Size(1.6f * u, 1.7f * u), CornerRadius(0.5f * u))
    // Torso
    drawRoundRect(amber, Offset(4.8f * u, 6.4f * u), Size(4.4f * u, 4.8f * u), CornerRadius(1.2f * u))
    // Warm belly patch
    drawRoundRect(belly, Offset(7.3f * u, 7.2f * u), Size(1.7f * u, 3.2f * u), CornerRadius(0.8f * u))
    // Neck & head + ears
    drawRoundRect(amber, Offset(7.4f * u, 3.6f * u), Size(3.7f * u, 3.0f * u), CornerRadius(0.9f * u))
    drawRoundRect(amber, Offset(7.2f * u, 1.8f * u), Size(1.1f * u, 2.2f * u), CornerRadius(0.5f * u))
    drawRoundRect(amber, Offset(8.8f * u, 2.0f * u), Size(1.1f * u, 2.0f * u), CornerRadius(0.5f * u))
    // Cute arm & hopping legs
    drawRoundRect(amber, Offset(9.0f * u, 7.3f * u), Size(1.7f * u, 1.1f * u), CornerRadius(0.4f * u))
    drawRoundRect(amber, Offset(5.2f * u, 10.7f * u), Size(1.6f * u, 2.0f * u), CornerRadius(0.5f * u))
    drawRoundRect(amber, Offset(7.5f * u, 10.5f * u), Size(1.7f * u, 1.7f * u), CornerRadius(0.5f * u))
    // Eye & nose
    drawCircle(darkEye, radius = 0.45f * u, center = Offset(9.7f * u, 4.7f * u))
    drawCircle(Color(0xFF78350F), radius = 0.4f * u, center = Offset(10.8f * u, 5.1f * u))
}

private fun DrawScope.draw2048Emblem() {
    val u = size.minDimension / 16f
    val tileSize = 5.4f * u
    val gap = 1.2f * u
    val left = 2.0f * u
    val top = 2.0f * u

    val tiles = listOf(
        Triple(0, 0, Color(0xFF475569)),
        Triple(1, 0, Color(0xFFF59E0B)),
        Triple(0, 1, Color(0xFFFB7185)),
        Triple(1, 1, Color(0xFFFBBF24))
    )
    tiles.forEach { (col, row, color) ->
        val x = left + col * (tileSize + gap)
        val y = top + row * (tileSize + gap)
        drawRoundRect(
            color = color,
            topLeft = Offset(x, y),
            size = Size(tileSize, tileSize),
            cornerRadius = CornerRadius(1.3f * u)
        )
        // Crisp glyph bar inside each tile
        val barColor = if (col == 1 && row == 1) Color(0xFF78350F) else Color.White.copy(alpha = 0.88f)
        drawRoundRect(
            color = barColor,
            topLeft = Offset(x + 1.4f * u, y + 2.1f * u),
            size = Size(tileSize - 2.8f * u, 1.2f * u),
            cornerRadius = CornerRadius(0.6f * u)
        )
    }
    // Sparkle star on the golden 2048 tile
    val sx = left + tileSize + gap + tileSize * 0.78f
    val sy = top + tileSize + gap + tileSize * 0.24f
    drawCircle(Color.White, radius = 0.65f * u, center = Offset(sx, sy))
}

private fun DrawScope.drawSnakeEmblem() {
    val u = size.minDimension / 16f
    val snakePath = Path().apply {
        moveTo(3.0f * u, 12.2f * u)
        lineTo(8.0f * u, 12.2f * u)
        cubicTo(10.5f * u, 12.2f * u, 10.5f * u, 8.2f * u, 8.0f * u, 8.2f * u)
        lineTo(6.0f * u, 8.2f * u)
        cubicTo(3.5f * u, 8.2f * u, 3.5f * u, 4.2f * u, 6.4f * u, 4.2f * u)
        lineTo(9.4f * u, 4.2f * u)
    }
    drawPath(
        path = snakePath,
        brush = Brush.linearGradient(
            listOf(Color(0xFF10B981), Color(0xFF22D3EE))
        ),
        style = Stroke(width = 2.6f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Snake head
    drawCircle(Color(0xFF22D3EE), radius = 1.65f * u, center = Offset(9.7f * u, 4.2f * u))
    drawCircle(Color.White, radius = 0.48f * u, center = Offset(10.1f * u, 3.6f * u))
    drawCircle(Color(0xFF0F172A), radius = 0.24f * u, center = Offset(10.2f * u, 3.6f * u))

    // Glowing red apple target
    drawCircle(Color(0xFFFB7185).copy(alpha = 0.35f), radius = 2.3f * u, center = Offset(12.8f * u, 10.6f * u))
    drawCircle(Color(0xFFF43F5E), radius = 1.55f * u, center = Offset(12.8f * u, 10.6f * u))
    drawLine(
        color = Color(0xFF34D399),
        start = Offset(12.8f * u, 9.1f * u),
        end = Offset(13.5f * u, 8.0f * u),
        strokeWidth = 0.7f * u,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawBrickBreakerEmblem() {
    val u = size.minDimension / 16f
    val rowColors = listOf(
        listOf(Color(0xFFF43F5E), Color(0xFFFB923C), Color(0xFFFBBF24)),
        listOf(Color(0xFF38BDF8), Color(0xFF34D399), Color(0xFFA78BFA))
    )
    rowColors.forEachIndexed { r, cols ->
        cols.forEachIndexed { c, colColor ->
            drawRoundRect(
                color = colColor,
                topLeft = Offset(2.0f * u + c * 4.2f * u, 2.4f * u + r * 2.5f * u),
                size = Size(3.6f * u, 1.9f * u),
                cornerRadius = CornerRadius(0.55f * u)
            )
        }
    }
    // Bouncing ball trail & energy orb
    drawLine(
        color = Color.White.copy(alpha = 0.45f),
        start = Offset(5.6f * u, 12.2f * u),
        end = Offset(9.2f * u, 8.8f * u),
        strokeWidth = 1.0f * u,
        cap = StrokeCap.Round
    )
    drawCircle(Color(0xFFFDE047), radius = 1.25f * u, center = Offset(9.5f * u, 8.5f * u))
    drawCircle(Color.White, radius = 0.55f * u, center = Offset(9.2f * u, 8.2f * u))
    // Paddle
    drawRoundRect(
        brush = Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFF22D3EE))),
        topLeft = Offset(4.0f * u, 12.4f * u),
        size = Size(8.0f * u, 1.6f * u),
        cornerRadius = CornerRadius(0.8f * u)
    )
}

private fun DrawScope.drawFlappyEmblem() {
    val u = size.minDimension / 16f
    val pipeGreen = Color(0xFF10B981)
    val pipeCap = Color(0xFF34D399)
    // Top & bottom pipes on right
    drawRoundRect(pipeGreen, Offset(10.0f * u, 1.4f * u), Size(3.4f * u, 4.4f * u), CornerRadius(0.6f * u))
    drawRoundRect(pipeCap, Offset(9.4f * u, 4.8f * u), Size(4.6f * u, 1.4f * u), CornerRadius(0.6f * u))
    drawRoundRect(pipeGreen, Offset(10.0f * u, 10.6f * u), Size(3.4f * u, 4.0f * u), CornerRadius(0.6f * u))
    drawRoundRect(pipeCap, Offset(9.4f * u, 9.8f * u), Size(4.6f * u, 1.4f * u), CornerRadius(0.6f * u))

    // Cute sky bird
    drawOval(Color(0xFF38BDF8), Offset(2.2f * u, 5.4f * u), Size(6.4f * u, 5.2f * u))
    drawOval(Color(0xFFBAE6FD), Offset(3.0f * u, 7.0f * u), Size(3.4f * u, 2.4f * u))
    // Beak
    val beak = Path().apply {
        moveTo(8.2f * u, 7.2f * u)
        lineTo(10.4f * u, 8.0f * u)
        lineTo(8.2f * u, 8.8f * u)
        close()
    }
    drawPath(beak, Color(0xFFF59E0B))
    // Eye
    drawCircle(Color.White, radius = 1.05f * u, center = Offset(6.8f * u, 7.0f * u))
    drawCircle(Color(0xFF0F172A), radius = 0.55f * u, center = Offset(7.0f * u, 7.0f * u))
}

private fun DrawScope.drawMinesweeperEmblem() {
    val u = size.minDimension / 16f
    // Spiked naval mine on left-bottom
    val mx = 6.2f * u
    val my = 9.4f * u
    for (i in 0 until 8) {
        val angle = i * (Math.PI / 4.0)
        val sx = mx + (cos(angle) * 4.1f * u).toFloat()
        val sy = my + (sin(angle) * 4.1f * u).toFloat()
        drawLine(Color(0xFF94A3B8), Offset(mx, my), Offset(sx, sy), strokeWidth = 1.1f * u, cap = StrokeCap.Round)
    }
    drawCircle(Color(0xFF1E293B), radius = 2.9f * u, center = Offset(mx, my))
    drawCircle(Color(0xFFCBD5E1), radius = 0.8f * u, center = Offset(mx - 0.9f * u, my - 0.9f * u))

    // Crimson flag on top-right
    drawLine(
        color = Color(0xFFE2E8F0),
        start = Offset(11.6f * u, 2.2f * u),
        end = Offset(11.6f * u, 13.0f * u),
        strokeWidth = 1.0f * u,
        cap = StrokeCap.Round
    )
    val flag = Path().apply {
        moveTo(11.6f * u, 2.4f * u)
        lineTo(7.2f * u, 4.4f * u)
        lineTo(11.6f * u, 6.4f * u)
        close()
    }
    drawPath(flag, Color(0xFFF43F5E))
    drawRoundRect(Color(0xFF64748B), Offset(9.6f * u, 12.2f * u), Size(4.0f * u, 1.4f * u), CornerRadius(0.6f * u))
}

private fun DrawScope.drawMoleEmblem() {
    val u = size.minDimension / 16f
    // Mound base
    drawOval(Color(0xFF451A03), Offset(2.0f * u, 10.6f * u), Size(12.0f * u, 3.6f * u))
    // Mole head popping up
    drawRoundRect(
        color = Color(0xFFD97706),
        topLeft = Offset(3.8f * u, 4.2f * u),
        size = Size(8.4f * u, 8.2f * u),
        cornerRadius = CornerRadius(4.0f * u)
    )
    // Snout
    drawOval(Color(0xFFFDE68A), Offset(5.4f * u, 7.5f * u), Size(5.2f * u, 3.2f * u))
    drawCircle(Color(0xFFFB7185), radius = 0.85f * u, center = Offset(8.0f * u, 8.5f * u))
    // Eyes
    drawCircle(Color(0xFF1E293B), radius = 0.65f * u, center = Offset(6.2f * u, 6.4f * u))
    drawCircle(Color(0xFF1E293B), radius = 0.65f * u, center = Offset(9.8f * u, 6.4f * u))
    // Playful dizzy/hit star top-right
    drawCircle(Color(0xFFFDE047), radius = 1.0f * u, center = Offset(12.8f * u, 3.4f * u))
    drawCircle(Color(0xFFFBBF24), radius = 0.65f * u, center = Offset(3.4f * u, 3.6f * u))
}

private fun DrawScope.drawSimonEmblem() {
    val u = size.minDimension / 16f
    val tl = Offset(2.3f * u, 2.3f * u)
    val arcSize = Size(11.4f * u, 11.4f * u)
    val stroke = Stroke(width = 3.2f * u, cap = StrokeCap.Butt)

    drawArc(Color(0xFF10B981), startAngle = 186f, sweepAngle = 78f, useCenter = false, topLeft = tl, size = arcSize, style = stroke)
    drawArc(Color(0xFFF43F5E), startAngle = 276f, sweepAngle = 78f, useCenter = false, topLeft = tl, size = arcSize, style = stroke)
    drawArc(Color(0xFF3B82F6), startAngle = 6f, sweepAngle = 78f, useCenter = false, topLeft = tl, size = arcSize, style = stroke)
    drawArc(Color(0xFFF59E0B), startAngle = 96f, sweepAngle = 78f, useCenter = false, topLeft = tl, size = arcSize, style = stroke)

    drawCircle(Color(0xFF1E293B), radius = 2.4f * u, center = Offset(8.0f * u, 8.0f * u))
    drawCircle(Color(0xFFE2E8F0), radius = 1.1f * u, center = Offset(8.0f * u, 8.0f * u))
}

private fun DrawScope.drawTetrisEmblem() {
    val u = size.minDimension / 16f
    val b = 3.2f * u
    val blocks = listOf(
        // Violet T-tetromino falling from top
        Triple(6.4f * u, 2.0f * u, Color(0xFFA855F7)),
        Triple(3.2f * u, 5.2f * u, Color(0xFFA855F7)),
        Triple(6.4f * u, 5.2f * u, Color(0xFFA855F7)),
        Triple(9.6f * u, 5.2f * u, Color(0xFFA855F7)),
        // Coral & Emerald stacked base blocks
        Triple(2.4f * u, 10.6f * u, Color(0xFFFB7185)),
        Triple(5.6f * u, 10.6f * u, Color(0xFFFB7185)),
        Triple(10.0f * u, 10.6f * u, Color(0xFF10B981))
    )
    blocks.forEach { (x, y, col) ->
        drawRoundRect(
            color = col,
            topLeft = Offset(x, y),
            size = Size(b - 0.35f * u, b - 0.35f * u),
            cornerRadius = CornerRadius(0.6f * u)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.28f),
            topLeft = Offset(x + 0.35f * u, y + 0.35f * u),
            size = Size(b - 1.1f * u, 0.7f * u),
            cornerRadius = CornerRadius(0.3f * u)
        )
    }
}

private fun DrawScope.drawStarfighterEmblem() {
    val u = size.minDimension / 16f
    // Twin plasma bolts
    drawLine(Color(0xFF22D3EE), Offset(5.2f * u, 2.0f * u), Offset(5.2f * u, 4.4f * u), strokeWidth = 1.0f * u, cap = StrokeCap.Round)
    drawLine(Color(0xFF22D3EE), Offset(10.8f * u, 2.0f * u), Offset(10.8f * u, 4.4f * u), strokeWidth = 1.0f * u, cap = StrokeCap.Round)

    // Thruster flames
    drawOval(Color(0xFFF59E0B), Offset(6.5f * u, 11.4f * u), Size(3.0f * u, 3.0f * u))
    drawOval(Color(0xFFFDE047), Offset(7.2f * u, 11.6f * u), Size(1.6f * u, 2.0f * u))

    // Outer swept wings
    val wings = Path().apply {
        moveTo(8.0f * u, 2.8f * u)
        lineTo(13.6f * u, 10.8f * u)
        lineTo(10.0f * u, 10.2f * u)
        lineTo(8.0f * u, 12.2f * u)
        lineTo(6.0f * u, 10.2f * u)
        lineTo(2.4f * u, 10.8f * u)
        close()
    }
    drawPath(
        path = wings,
        brush = Brush.linearGradient(listOf(Color(0xFFE0F2FE), Color(0xFF38BDF8)))
    )
    // Cockpit canopy
    drawOval(Color(0xFF0284C7), Offset(6.8f * u, 5.4f * u), Size(2.4f * u, 4.2f * u))
    drawOval(Color(0xFF7DD3FC), Offset(7.3f * u, 6.0f * u), Size(1.1f * u, 1.8f * u))
}
