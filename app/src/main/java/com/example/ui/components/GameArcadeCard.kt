package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ToolId
import com.example.model.ToolSpec
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.JetBrainsMonoFamily

private fun gameGenreTag(toolId: ToolId): String = when (toolId) {
    ToolId.GAME_DINO_RUN -> "跑酷"
    ToolId.GAME_2048 -> "益智"
    ToolId.GAME_SNAKE -> "街机"
    ToolId.GAME_BRICK_BREAKER -> "闯关"
    ToolId.GAME_FLAPPY_HOP -> "节奏"
    ToolId.GAME_MINESWEEPER -> "推理"
    ToolId.GAME_WHACK_A_MOLE -> "手速"
    ToolId.GAME_MEMORY_SIMON -> "记忆"
    ToolId.GAME_TETRIS -> "经典"
    ToolId.GAME_SPACE_SHOOTER -> "弹幕"
    else -> "休闲"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GameArcadeCard(
    tool: ToolSpec,
    bestScore: Int?,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val accent = tool.tintColor

    val cardBaseColor = if (isDark) {
        Color(0xFF131926)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val cardBorderColor = accent.copy(
        alpha = when {
            bestScore != null && isDark -> 0.42f
            bestScore != null -> 0.48f
            isDark -> 0.24f
            else -> 0.30f
        }
    )
    val iconPlateBrush = Brush.linearGradient(
        colors = listOf(
            accent.copy(alpha = if (isDark) 0.30f else 0.20f),
            accent.copy(alpha = if (isDark) 0.12f else 0.08f)
        )
    )
    val footerBgColor = if (isDark) {
        Color(0xFF0C111B).copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onClick = {
                    if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
                onLongClick = {
                    if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
            .testTag("game_card_${tool.id.key}"),
        color = cardBaseColor,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, cardBorderColor),
        shadowElevation = if (isDark) 2.dp else 1.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Atmospheric game-themed glow and bespoke pixel/vector motif in top-right
            Canvas(
                modifier = Modifier
                    .matchParentSize()
            ) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = if (isDark) 0.19f else 0.12f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.84f, size.height * 0.20f),
                        radius = size.width * 0.62f
                    ),
                    radius = size.width * 0.62f,
                    center = Offset(size.width * 0.84f, size.height * 0.20f)
                )

                // Top-right themed mini artwork
                drawGameCardMotif(
                    toolId = tool.id,
                    accent = accent,
                    alpha = if (isDark) 0.24f else 0.18f
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(13.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header row: neon arcade icon plate + genre badge & favorite star
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(iconPlateBrush)
                            .border(
                                width = 1.dp,
                                color = accent.copy(alpha = if (isDark) 0.48f else 0.36f),
                                shape = RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        GameCustomEmblem(
                            toolId = tool.id,
                            accent = accent,
                            isDark = isDark
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isFavorite) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = "已收藏",
                                tint = AccentAmber,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(accent.copy(alpha = if (isDark) 0.18f else 0.12f))
                                .border(
                                    width = 0.7.dp,
                                    color = accent.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = gameGenreTag(tool.id),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = accent,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Title & subtitle
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = tool.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tool.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Footer arcade record pill + mini play button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(footerBgColor)
                        .border(
                            width = 0.6.dp,
                            color = if (bestScore != null) accent.copy(alpha = 0.25f) else Color.Transparent,
                            shape = RoundedCornerShape(11.dp)
                        )
                        .padding(start = 8.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = if (bestScore != null) AccentAmber else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            modifier = Modifier.size(14.dp)
                        )
                        val bestLabel = when {
                            bestScore == null -> "待挑战"
                            tool.id == ToolId.GAME_MINESWEEPER -> "最快 ${bestScore}s"
                            tool.id == ToolId.GAME_MEMORY_SIMON -> "最高 ${bestScore} 轮"
                            else -> "最高 $bestScore"
                        }
                        Text(
                            text = bestLabel,
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (bestScore != null) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (bestScore != null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = if (isDark) 0.22f else 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "开始游戏",
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawGameCardMotif(
    toolId: ToolId,
    accent: Color,
    alpha: Float
) {
    val c = accent.copy(alpha = alpha)
    val soft = accent.copy(alpha = alpha * 0.55f)
    val anchorX = size.width - 54.dp.toPx()
    val anchorY = 14.dp.toPx()

    when (toolId) {
        ToolId.GAME_DINO_RUN -> {
            // Pixel horizon + jumping arc dots + obstacle block
            drawLine(
                color = soft,
                start = Offset(anchorX - 10.dp.toPx(), anchorY + 34.dp.toPx()),
                end = Offset(size.width - 10.dp.toPx(), anchorY + 34.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawRect(c, Offset(anchorX + 26.dp.toPx(), anchorY + 20.dp.toPx()), Size(6.dp.toPx(), 14.dp.toPx()))
            drawCircle(c, 3.dp.toPx(), Offset(anchorX + 6.dp.toPx(), anchorY + 14.dp.toPx()))
            drawCircle(soft, 2.dp.toPx(), Offset(anchorX + 16.dp.toPx(), anchorY + 8.dp.toPx()))
        }
        ToolId.GAME_2048 -> {
            // Mini 2x2 sliding tiles
            val s = 12.dp.toPx()
            val g = 3.dp.toPx()
            drawRoundRect(soft, Offset(anchorX + 12.dp.toPx(), anchorY + 6.dp.toPx()), Size(s, s), CornerRadius(3.dp.toPx()))
            drawRoundRect(c, Offset(anchorX + 12.dp.toPx() + s + g, anchorY + 6.dp.toPx()), Size(s, s), CornerRadius(3.dp.toPx()))
            drawRoundRect(c, Offset(anchorX + 12.dp.toPx(), anchorY + 6.dp.toPx() + s + g), Size(s, s), CornerRadius(3.dp.toPx()))
            drawRoundRect(soft, Offset(anchorX + 12.dp.toPx() + s + g, anchorY + 6.dp.toPx() + s + g), Size(s, s), CornerRadius(3.dp.toPx()))
        }
        ToolId.GAME_SNAKE -> {
            // Segmented snake zig-zag + glowing pellet
            val path = Path().apply {
                moveTo(anchorX, anchorY + 28.dp.toPx())
                lineTo(anchorX + 16.dp.toPx(), anchorY + 28.dp.toPx())
                lineTo(anchorX + 16.dp.toPx(), anchorY + 12.dp.toPx())
                lineTo(anchorX + 34.dp.toPx(), anchorY + 12.dp.toPx())
            }
            drawPath(path, c, style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round))
            drawCircle(c, 3.5.dp.toPx(), Offset(anchorX + 40.dp.toPx(), anchorY + 26.dp.toPx()))
        }
        ToolId.GAME_BRICK_BREAKER -> {
            // Mini pixel bricks + ball + paddle
            val bw = 9.dp.toPx()
            val bh = 4.dp.toPx()
            for (r in 0..1) {
                for (col in 0..2) {
                    drawRoundRect(
                        color = if ((r + col) % 2 == 0) c else soft,
                        topLeft = Offset(anchorX + 6.dp.toPx() + col * 11.dp.toPx(), anchorY + 6.dp.toPx() + r * 6.dp.toPx()),
                        size = Size(bw, bh),
                        cornerRadius = CornerRadius(1.5.dp.toPx())
                    )
                }
            }
            drawCircle(c, 3.dp.toPx(), Offset(anchorX + 24.dp.toPx(), anchorY + 24.dp.toPx()))
            drawRoundRect(c, Offset(anchorX + 12.dp.toPx(), anchorY + 33.dp.toPx()), Size(22.dp.toPx(), 3.5.dp.toPx()), CornerRadius(2.dp.toPx()))
        }
        ToolId.GAME_FLAPPY_HOP -> {
            // Top & bottom pipes + wing arc
            drawRoundRect(soft, Offset(anchorX + 24.dp.toPx(), anchorY + 2.dp.toPx()), Size(10.dp.toPx(), 13.dp.toPx()), CornerRadius(2.dp.toPx()))
            drawRoundRect(c, Offset(anchorX + 24.dp.toPx(), anchorY + 24.dp.toPx()), Size(10.dp.toPx(), 14.dp.toPx()), CornerRadius(2.dp.toPx()))
            drawCircle(c, 4.dp.toPx(), Offset(anchorX + 10.dp.toPx(), anchorY + 18.dp.toPx()))
        }
        ToolId.GAME_MINESWEEPER -> {
            // Mine starburst + grid cells
            val cx = anchorX + 26.dp.toPx()
            val cy = anchorY + 18.dp.toPx()
            drawCircle(c, 6.5.dp.toPx(), Offset(cx, cy))
            for (i in 0..3) {
                val angle = i * (Math.PI / 4)
                val dx = (kotlin.math.cos(angle) * 11.dp.toPx()).toFloat()
                val dy = (kotlin.math.sin(angle) * 11.dp.toPx()).toFloat()
                drawLine(c, Offset(cx - dx, cy - dy), Offset(cx + dx, cy + dy), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        ToolId.GAME_WHACK_A_MOLE -> {
            // Hole ellipse + popping dome + impact burst
            drawOval(soft, Offset(anchorX + 10.dp.toPx(), anchorY + 26.dp.toPx()), Size(28.dp.toPx(), 9.dp.toPx()))
            drawArc(c, startAngle = 180f, sweepAngle = 180f, useCenter = true, topLeft = Offset(anchorX + 14.dp.toPx(), anchorY + 12.dp.toPx()), size = Size(20.dp.toPx(), 24.dp.toPx()))
            drawCircle(c, 2.dp.toPx(), Offset(anchorX + 36.dp.toPx(), anchorY + 8.dp.toPx()))
        }
        ToolId.GAME_MEMORY_SIMON -> {
            // 4-quadrant Simon ring
            val s = 26.dp.toPx()
            val tl = Offset(anchorX + 12.dp.toPx(), anchorY + 6.dp.toPx())
            drawArc(c, 188f, 74f, false, tl, Size(s, s), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
            drawArc(soft, 278f, 74f, false, tl, Size(s, s), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
            drawArc(c, 8f, 74f, false, tl, Size(s, s), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
            drawArc(soft, 98f, 74f, false, tl, Size(s, s), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
        }
        ToolId.GAME_TETRIS -> {
            // T-tetromino falling blocks
            val b = 8.dp.toPx()
            val gx = anchorX + 12.dp.toPx()
            val gy = anchorY + 8.dp.toPx()
            drawRoundRect(c, Offset(gx + b, gy), Size(b - 1f, b - 1f), CornerRadius(2f))
            drawRoundRect(c, Offset(gx, gy + b), Size(b - 1f, b - 1f), CornerRadius(2f))
            drawRoundRect(c, Offset(gx + b, gy + b), Size(b - 1f, b - 1f), CornerRadius(2f))
            drawRoundRect(c, Offset(gx + b * 2, gy + b), Size(b - 1f, b - 1f), CornerRadius(2f))
            drawRoundRect(soft, Offset(gx + b * 2, gy + b * 2.5f), Size(b - 1f, b - 1f), CornerRadius(2f))
        }
        ToolId.GAME_SPACE_SHOOTER -> {
            // Delta starfighter silhouette + twin laser streaks
            val sx = anchorX + 26.dp.toPx()
            val sy = anchorY + 18.dp.toPx()
            val ship = Path().apply {
                moveTo(sx, sy - 11.dp.toPx())
                lineTo(sx + 10.dp.toPx(), sy + 9.dp.toPx())
                lineTo(sx, sy + 4.dp.toPx())
                lineTo(sx - 10.dp.toPx(), sy + 9.dp.toPx())
                close()
            }
            drawPath(ship, c)
            drawLine(soft, Offset(sx - 4.dp.toPx(), sy - 16.dp.toPx()), Offset(sx - 4.dp.toPx(), sy - 10.dp.toPx()), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            drawLine(soft, Offset(sx + 4.dp.toPx(), sy - 16.dp.toPx()), Offset(sx + 4.dp.toPx(), sy - 10.dp.toPx()), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        }
        else -> {
            drawCircle(soft, 14.dp.toPx(), Offset(anchorX + 26.dp.toPx(), anchorY + 18.dp.toPx()))
        }
    }
}
