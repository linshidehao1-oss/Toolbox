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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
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
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.random.Random

private enum class FlappyState { READY, RUNNING, PAUSED, GAME_OVER }

private data class FlappyPipe(
    val x: Float,
    val gapCenterY: Float,
    val gapHeight: Float,
    val passed: Boolean = false
)

@Composable
fun FlappyHopGameScreen(
    bestScore: Int,
    onSaveBestScore: (Int) -> Unit,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var playState by remember { mutableStateOf(FlappyState.READY) }
    var score by remember { mutableIntStateOf(0) }
    var localBest by remember(bestScore) { mutableIntStateOf(bestScore) }
    var birdY by remember { mutableFloatStateOf(0.46f) }
    var birdVel by remember { mutableFloatStateOf(0f) }
    var pipes by remember { mutableStateOf<List<FlappyPipe>>(emptyList()) }
    var gameOverAtMs by remember { mutableLongStateOf(0L) }

    fun resetAndStart() {
        birdY = 0.45f
        birdVel = -0.58f
        score = 0
        pipes = emptyList()
        playState = FlappyState.RUNNING
    }

    val currentPlayState by rememberUpdatedState(playState)
    val currentHapticEnabled by rememberUpdatedState(hapticEnabled)

    fun flapInstant() {
        when (currentPlayState) {
            FlappyState.READY -> {
                resetAndStart()
                if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            FlappyState.PAUSED -> {
                playState = FlappyState.RUNNING
                birdVel = -0.55f
                if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            FlappyState.RUNNING -> {
                birdVel = -0.58f
                if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            FlappyState.GAME_OVER -> {
                if (SystemClock.elapsedRealtime() - gameOverAtMs > 280L) {
                    resetAndStart()
                    if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && playState == FlappyState.RUNNING) {
                playState = FlappyState.PAUSED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(playState) {
        if (playState != FlappyState.RUNNING) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        while (playState == FlappyState.RUNNING) {
            val nowNanos = withFrameNanos { it }
            val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.036f)
            lastNanos = nowNanos

            val gravity = 1.62f
            birdVel = (birdVel + gravity * dt).coerceAtMost(1.25f)
            birdY += birdVel * dt

            val pipeSpeed = (0.34f + score * 0.004f).coerceAtMost(0.56f)
            val gapHeight = (0.28f - score * 0.0018f).coerceAtLeast(0.19f)
            val pipeWidth = 0.13f
            val birdX = 0.25f
            val birdRadius = 0.028f

            var scoredThisTick = false
            val moved = pipes.mapNotNull { pipe ->
                val nx = pipe.x - pipeSpeed * dt
                if (nx + pipeWidth < -0.05f) {
                    null
                } else {
                    val justPassed = !pipe.passed && (nx + pipeWidth < birdX - birdRadius)
                    if (justPassed) scoredThisTick = true
                    pipe.copy(x = nx, passed = pipe.passed || justPassed)
                }
            }

            if (scoredThisTick) {
                score += 1
                if (score > localBest) {
                    localBest = score
                    onSaveBestScore(localBest)
                }
                if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }

            val rightmostX = moved.maxOfOrNull { it.x } ?: 0f
            val spawned = if (moved.isEmpty() || rightmostX < 0.62f) {
                val nextX = if (moved.isEmpty()) 1.08f else maxOf(1.06f, rightmostX + 0.44f)
                val margin = gapHeight * 0.55f + 0.10f
                val centerY = Random.nextFloat() * (0.86f - 2f * margin) + margin
                moved + FlappyPipe(x = nextX, gapCenterY = centerY, gapHeight = gapHeight)
            } else moved
            pipes = spawned

            var collided = birdY - birdRadius <= 0.01f || birdY + birdRadius >= 0.88f
            if (!collided) {
                for (p in spawned) {
                    val withinX = birdX + birdRadius * 0.85f > p.x && birdX - birdRadius * 0.85f < p.x + pipeWidth
                    if (withinX) {
                        val gapTop = p.gapCenterY - p.gapHeight * 0.5f
                        val gapBottom = p.gapCenterY + p.gapHeight * 0.5f
                        if (birdY - birdRadius * 0.85f < gapTop || birdY + birdRadius * 0.85f > gapBottom) {
                            collided = true
                            break
                        }
                    }
                }
            }

            if (collided) {
                gameOverAtMs = SystemClock.elapsedRealtime()
                playState = FlappyState.GAME_OVER
                if (score > 0) onSaveBestScore(score)
                if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                break
            }
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "飞跃管道",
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
                            Text("最高穿越", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "$localBest 根",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = AccentEmerald
                            )
                        }
                        Text(
                            text = "全屏轻触瞬时振翅",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(horizontalAlignment = Alignment.End) {
                            Text("当前得分", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "$score",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("flappy_score_text")
                            )
                        }
                    }
                }

                val isNight = (score / 15) % 2 == 1
                val skyTop = if (isNight) Color(0xFF121826) else Color(0xFFE7F5FF)
                val pipeColor = if (isNight) Color(0xFF20C997) else Color(0xFF12B886)
                val pipeRimColor = if (isNight) Color(0xFF12B886) else Color(0xFF0CA678)
                val groundColor = if (isNight) Color(0xFF2B3242) else Color(0xFFDCE6F2)

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.75f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(22.dp))
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    down.consume()
                                    flapInstant()
                                }
                            }
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("flappy_canvas")
                        ) {
                            drawRect(color = skyTop)

                            val groundTop = size.height * 0.88f
                            val pipeWidthPx = size.width * 0.13f

                            val cloudAlpha = if (isNight) 0.08f else 0.75f
                            drawRoundRect(
                                color = Color.White.copy(alpha = cloudAlpha),
                                topLeft = Offset(size.width * 0.16f, size.height * 0.16f),
                                size = Size(size.width * 0.22f, 22f),
                                cornerRadius = CornerRadius(11f, 11f)
                            )
                            drawRoundRect(
                                color = Color.White.copy(alpha = cloudAlpha),
                                topLeft = Offset(size.width * 0.62f, size.height * 0.25f),
                                size = Size(size.width * 0.26f, 24f),
                                cornerRadius = CornerRadius(12f, 12f)
                            )

                            pipes.forEach { pipe ->
                                val px = pipe.x * size.width
                                val gapTopY = (pipe.gapCenterY - pipe.gapHeight * 0.5f) * size.height
                                val gapBottomY = (pipe.gapCenterY + pipe.gapHeight * 0.5f) * size.height

                                if (gapTopY > 0f) {
                                    drawRoundRect(
                                        color = pipeColor,
                                        topLeft = Offset(px, -8f),
                                        size = Size(pipeWidthPx, gapTopY + 8f),
                                        cornerRadius = CornerRadius(6f, 6f)
                                    )
                                    drawRoundRect(
                                        color = pipeRimColor,
                                        topLeft = Offset(px - 5f, (gapTopY - 18f).coerceAtLeast(0f)),
                                        size = Size(pipeWidthPx + 10f, 18f),
                                        cornerRadius = CornerRadius(6f, 6f)
                                    )
                                }

                                val bottomH = (groundTop - gapBottomY).coerceAtLeast(0f)
                                if (bottomH > 0f) {
                                    drawRoundRect(
                                        color = pipeColor,
                                        topLeft = Offset(px, gapBottomY),
                                        size = Size(pipeWidthPx, bottomH),
                                        cornerRadius = CornerRadius(6f, 6f)
                                    )
                                    drawRoundRect(
                                        color = pipeRimColor,
                                        topLeft = Offset(px - 5f, gapBottomY),
                                        size = Size(pipeWidthPx + 10f, 18f),
                                        cornerRadius = CornerRadius(6f, 6f)
                                    )
                                }
                            }

                            drawRect(
                                color = groundColor,
                                topLeft = Offset(0f, groundTop),
                                size = Size(size.width, size.height - groundTop)
                            )
                            drawLine(
                                color = pipeColor.copy(alpha = 0.7f),
                                start = Offset(0f, groundTop),
                                end = Offset(size.width, groundTop),
                                strokeWidth = 4f
                            )

                            val bx = size.width * 0.25f
                            val by = birdY * size.height
                            val radius = size.minDimension * 0.038f
                            drawCuteSkyBird(
                                cx = bx,
                                cy = by,
                                r = radius,
                                birdVel = birdVel,
                                isDead = playState == FlappyState.GAME_OVER
                            )
                        }

                        if (playState != FlappyState.RUNNING) {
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
                                        text = when (playState) {
                                            FlappyState.READY -> "轻触屏幕立即起飞"
                                            FlappyState.PAUSED -> "轻触屏幕继续飞行"
                                            FlappyState.GAME_OVER -> "撞到障碍 · 本局 $score 根"
                                            FlappyState.RUNNING -> ""
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (playState == FlappyState.GAME_OVER) {
                                            "轻触屏幕任意位置重新开始"
                                        } else {
                                            "手指按下即刻振翅 · 每 15 分自动切换昼夜"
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

private fun DrawScope.drawCuteSkyBird(
    cx: Float,
    cy: Float,
    r: Float,
    birdVel: Float,
    isDead: Boolean
) {
    val tiltDeg = if (isDead) 35f else (birdVel * 48f).coerceIn(-24f, 46f)
    val bodyGold = Color(0xFFFBBF24)
    val bodyShade = Color(0xFFF59E0B)
    val bellyCream = Color(0xFFFEF3C7)
    val cheekPink = Color(0xFFFB7185)
    val beakOrange = Color(0xFFF97316)

    withTransform({
        rotate(degrees = tiltDeg, pivot = Offset(cx, cy))
    }) {
        // Fluffy fan tail feathers on left
        val tailPath = Path().apply {
            moveTo(cx - r * 0.85f, cy - r * 0.1f)
            lineTo(cx - r * 1.45f, cy - r * 0.42f)
            lineTo(cx - r * 1.25f, cy + r * 0.02f)
            lineTo(cx - r * 1.48f, cy + r * 0.28f)
            lineTo(cx - r * 0.82f, cy + r * 0.30f)
            close()
        }
        drawPath(tailPath, color = bodyShade)

        // Cute head crest tufts on top
        drawCircle(bodyGold, radius = r * 0.26f, center = Offset(cx - r * 0.18f, cy - r * 0.96f))
        drawCircle(bodyShade, radius = r * 0.20f, center = Offset(cx + r * 0.08f, cy - r * 1.02f))

        // Chubby round bird body
        drawOval(
            color = bodyGold,
            topLeft = Offset(cx - r * 1.05f, cy - r * 0.92f),
            size = Size(r * 2.10f, r * 1.84f)
        )
        // Soft cream belly patch
        drawOval(
            color = bellyCream,
            topLeft = Offset(cx - r * 0.52f, cy + r * 0.05f),
            size = Size(r * 1.25f, r * 0.80f)
        )

        // Rosy blush cheek
        drawOval(
            color = cheekPink.copy(alpha = 0.55f),
            topLeft = Offset(cx + r * 0.12f, cy + r * 0.02f),
            size = Size(r * 0.44f, r * 0.26f)
        )

        // Plump orange triangular beak
        val beakPath = Path().apply {
            moveTo(cx + r * 0.82f, cy - r * 0.14f)
            lineTo(cx + r * 1.48f, cy + r * 0.08f)
            lineTo(cx + r * 0.80f, cy + r * 0.34f)
            close()
        }
        drawPath(beakPath, color = beakOrange)

        // Expressive eye (big shiny eye with catchlight, or cute X when hit)
        val eyeCx = cx + r * 0.46f
        val eyeCy = cy - r * 0.28f
        if (isDead) {
            val d = r * 0.18f
            drawLine(Color(0xFF1E293B), Offset(eyeCx - d, eyeCy - d), Offset(eyeCx + d, eyeCy + d), strokeWidth = r * 0.13f, cap = StrokeCap.Round)
            drawLine(Color(0xFF1E293B), Offset(eyeCx + d, eyeCy - d), Offset(eyeCx - d, eyeCy + d), strokeWidth = r * 0.13f, cap = StrokeCap.Round)
        } else {
            drawCircle(Color.White, radius = r * 0.31f, center = Offset(eyeCx, eyeCy))
            drawCircle(Color(0xFF0F172A), radius = r * 0.18f, center = Offset(eyeCx + r * 0.05f, eyeCy))
            drawCircle(Color.White, radius = r * 0.07f, center = Offset(eyeCx + r * 0.10f, eyeCy - r * 0.07f))
        }

        // Animated flapping wing
        val flapLift = if (birdVel < -0.05f) -r * 0.22f else r * 0.16f
        val wingAngle = if (birdVel < -0.05f) -18f else 14f
        withTransform({
            rotate(degrees = wingAngle, pivot = Offset(cx - r * 0.10f, cy + flapLift))
        }) {
            drawOval(
                color = Color.White.copy(alpha = 0.92f),
                topLeft = Offset(cx - r * 0.72f, cy - r * 0.16f + flapLift),
                size = Size(r * 0.92f, r * 0.56f)
            )
            drawOval(
                color = bodyShade.copy(alpha = 0.45f),
                topLeft = Offset(cx - r * 0.72f, cy - r * 0.16f + flapLift),
                size = Size(r * 0.92f, r * 0.56f),
                style = Stroke(width = r * 0.08f)
            )
        }
    }
}

