package com.example.ui.screens.tools.games

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material3.Icon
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

// All obstacle & physics coordinates live in resolution-independent logical units
// (standing dino height = 52 units, standing dino width = 44 units)
private data class DinoObstacle(
    val x: Float,
    val width: Float,
    val height: Float,
    val yFromGround: Float,
    val isBird: Boolean,
    val variant: Int
)

private data class DinoCloud(val x: Float, val yRatio: Float, val widthUnits: Float)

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
                DinoCloud(0.22f, 0.24f, 44f),
                DinoCloud(0.64f, 0.36f, 56f),
                DinoCloud(1.06f, 0.18f, 38f)
            )
        )
    }
    var worldLogicalWidth by remember { mutableFloatStateOf(260f) }
    var gameOverAtMs by remember { mutableLongStateOf(0L) }
    var landscapeHintDismissed by remember { mutableStateOf(false) }

    fun resetAndStart(withJump: Boolean = true) {
        dinoY = 0f
        velocityY = if (withJump) 635f else 0f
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
        val dinoLeftLogical = 22f

        while (playState == DinoPlayState.RUNNING) {
            val nowNanos = withFrameNanos { it }
            val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.036f)
            lastNanos = nowNanos

            // Consistent logical speed (~160..340 logical units/s) across portrait/landscape & any DPI
            val speed = (165f + (score * 0.22f)).coerceAtMost(345f)
            distanceAcc += speed * dt
            val newScore = (distanceAcc / 13f).toInt()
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

            // Jump & fast-fall gravity in logical units (peak height ~98 units)
            val gravity = if (isDucking) -3200f else -2060f
            dinoY += velocityY * dt
            velocityY += gravity * dt
            if (dinoY <= 0f) {
                dinoY = 0f
                velocityY = 0f
            }

            clouds = clouds.map { c ->
                val nx = c.x - (0.045f * dt)
                if (nx < -0.15f) c.copy(x = 1.12f, yRatio = Random.nextFloat() * 0.24f + 0.14f) else c.copy(x = nx)
            }

            val moved = obstacles.map { it.copy(x = it.x - speed * dt) }.filter { it.x + it.width > -30f }
            val rightmostX = moved.maxOfOrNull { it.x + it.width } ?: 0f
            val minGap = (125f + speed * 0.34f)
            val spawnAnchor = maxOf(worldLogicalWidth, 240f)
            val updatedObstacles = if (moved.isEmpty() || (spawnAnchor - rightmostX) > minGap + Random.nextFloat() * 85f) {
                val spawnBird = score >= 140 && Random.nextFloat() < 0.28f
                val spawnObs = if (spawnBird) {
                    val birdY = listOf(16f, 44f, 76f).random()
                    DinoObstacle(
                        x = spawnAnchor + 24f,
                        width = 44f,
                        height = 28f,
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
                        x = spawnAnchor + 24f,
                        width = 20f * count + 6f,
                        height = if (count == 1) 44f else 50f,
                        yFromGround = 0f,
                        isBird = false,
                        variant = count
                    )
                }
                moved + spawnObs
            } else moved
            obstacles = updatedObstacles

            val duckingOnGround = isDucking && dinoY <= 2f
            val dinoHitLeft = dinoLeftLogical + 8f
            val dinoW = if (duckingOnGround) 56f else 34f
            val dinoH = if (duckingOnGround) 28f else 48f
            val dinoRight = dinoHitLeft + dinoW - 6f
            val dinoBottom = dinoY + 4f
            val dinoTop = dinoY + dinoH - 4f

            val hit = updatedObstacles.any { obs ->
                val obsLeft = obs.x + 5f
                val obsRight = obs.x + obs.width - 5f
                val obsBottom = obs.yFromGround + 3f
                val obsTop = obs.yFromGround + obs.height - 3f
                dinoRight > obsLeft && dinoHitLeft < obsRight && dinoTop > obsBottom && dinoBottom < obsTop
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
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val isPortrait = maxHeight > maxWidth
            LaunchedEffect(isPortrait) {
                if (!isPortrait) {
                    landscapeHintDismissed = true
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 920.dp)
                    .padding(horizontal = 16.dp, vertical = if (isPortrait) 14.dp else 8.dp),
                verticalArrangement = Arrangement.spacedBy(if (isPortrait) 12.dp else 8.dp)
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
                            .padding(horizontal = 18.dp, vertical = if (isPortrait) 12.dp else 8.dp),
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
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(22.dp))
                            .pointerInput(Unit) {
                                val duckThreshold = 16.dp.toPx()
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    down.consume()
                                    landscapeHintDismissed = true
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
                                                velocityY = 635f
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
                                                    velocityY = minOf(velocityY, -820f)
                                                }
                                            } else if (dy < -duckThreshold && duckTriggered) {
                                                duckTriggered = false
                                                isDucking = false
                                                if (dinoY <= 2f) velocityY = 635f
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
                            // Dynamic resolution-aware scale so Dino & obstacles are large and crisp
                            // in both portrait (~68-78dp tall) and landscape (~55-65dp tall).
                            val landscapeLayout = size.width > size.height
                            val maxClearanceUnits = 152f
                            val groundRatio = if (landscapeLayout) 0.80f else 0.64f
                            val groundY = size.height * groundRatio
                            val unitScale = if (landscapeLayout) {
                                (groundY / maxClearanceUnits).coerceIn(1.35f * density, 2.25f * density)
                            } else {
                                (size.width / 235f).coerceIn(1.45f * density, 2.35f * density)
                            }
                            worldLogicalWidth = size.width / unitScale

                            drawRect(color = skyColor)

                            // Subtle sand/ground tint beneath horizon so portrait lower region feels grounded
                            drawRect(
                                color = fgColor.copy(alpha = if (isNight) 0.05f else 0.035f),
                                topLeft = Offset(0f, groundY),
                                size = Size(size.width, size.height - groundY)
                            )

                            clouds.forEach { cloud ->
                                drawRoundRect(
                                    color = fgColor.copy(alpha = 0.14f),
                                    topLeft = Offset(cloud.x * size.width, groundY * cloud.yRatio),
                                    size = Size(cloud.widthUnits * unitScale * 0.65f, 9f * unitScale * 0.55f),
                                    cornerRadius = CornerRadius(6f * unitScale, 6f * unitScale)
                                )
                            }

                            // Horizon line & scrolling ground pebbles
                            drawLine(
                                color = fgColor.copy(alpha = 0.58f),
                                start = Offset(0f, groundY),
                                end = Offset(size.width, groundY),
                                strokeWidth = (1.5f * unitScale).coerceAtLeast(3f)
                            )
                            val pebbleSpacingPx = 28f * unitScale
                            val scrollOffsetPx = ((distanceAcc * unitScale) % pebbleSpacingPx)
                            var px = -scrollOffsetPx
                            var idx = 0
                            while (px < size.width) {
                                val pw = (if (idx % 2 == 0) 7f else 3f) * unitScale
                                val py = groundY + (if (idx % 3 == 0) 6f else 12f) * unitScale
                                val ph = (1.6f * unitScale).coerceAtLeast(3f)
                                drawRect(fgColor.copy(alpha = 0.35f), Offset(px, py), Size(pw, ph))
                                px += pebbleSpacingPx
                                idx++
                            }

                            obstacles.forEach { obs ->
                                val ox = obs.x * unitScale
                                if (obs.isBird) {
                                    drawPixelBird(
                                        x = ox,
                                        y = groundY - (obs.yFromGround + obs.height) * unitScale,
                                        s = unitScale,
                                        flapUp = legPhase == 0,
                                        color = AccentCoral
                                    )
                                } else {
                                    drawCactusCluster(
                                        x = ox,
                                        groundY = groundY,
                                        s = unitScale,
                                        count = obs.variant,
                                        heightUnits = obs.height,
                                        color = accentCactus
                                    )
                                }
                            }

                            drawPixelDino(
                                left = 22f * unitScale,
                                groundY = groundY,
                                yAboveGroundUnits = dinoY,
                                s = unitScale,
                                isDucking = isDucking && dinoY <= 2f,
                                legPhase = legPhase,
                                isDead = playState == DinoPlayState.GAME_OVER,
                                bodyColor = fgColor,
                                eyeColor = skyColor
                            )
                        }

                        // Lightweight non-blocking portrait orientation hint (auto hides on touch or rotation)
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isPortrait && !landscapeHintDismissed,
                            enter = fadeIn(),
                            exit = fadeOut(),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 14.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                                shadowElevation = 1.dp,
                                modifier = Modifier.testTag("dino_landscape_hint")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ScreenRotation,
                                        contentDescription = "建议横屏",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "建议横屏体验更佳",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (playState != DinoPlayState.RUNNING) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 24.dp),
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
    yAboveGroundUnits: Float,
    s: Float,
    isDucking: Boolean,
    legPhase: Int,
    isDead: Boolean,
    bodyColor: Color,
    eyeColor: Color
) {
    if (isDucking) {
        val top = groundY - 30f * s
        drawRect(bodyColor, Offset(left, top + 6f * s), Size(44f * s, 18f * s))
        drawRect(bodyColor, Offset(left + 38f * s, top), Size(22f * s, 16f * s))
        drawRect(eyeColor, Offset(left + 48f * s, top + 4f * s), Size(4f * s, 4f * s))
        val l1 = (if (legPhase == 0) 10f else 4f) * s
        val l2 = (if (legPhase == 0) 4f else 10f) * s
        drawRect(bodyColor, Offset(left + 12f * s, top + 24f * s), Size(6f * s, l1))
        drawRect(bodyColor, Offset(left + 26f * s, top + 24f * s), Size(6f * s, l2))
    } else {
        val top = groundY - (yAboveGroundUnits + 52f) * s
        drawRect(bodyColor, Offset(left, top + 20f * s), Size(10f * s, 14f * s))
        drawRect(bodyColor, Offset(left + 10f * s, top + 14f * s), Size(24f * s, 24f * s))
        drawRect(bodyColor, Offset(left + 22f * s, top), Size(22f * s, 18f * s))
        drawRect(bodyColor, Offset(left + 28f * s, top + 14f * s), Size(12f * s, 6f * s))
        drawRect(bodyColor, Offset(left + 34f * s, top + 22f * s), Size(7f * s, 5f * s))
        if (isDead) {
            drawRect(AccentCoral, Offset(left + 32f * s, top + 4f * s), Size(5f * s, 5f * s))
        } else {
            drawRect(eyeColor, Offset(left + 32f * s, top + 4f * s), Size(4f * s, 4f * s))
        }
        val l1 = (if (yAboveGroundUnits > 2f || legPhase == 0) 14f else 8f) * s
        val l2 = (if (yAboveGroundUnits > 2f || legPhase == 1) 14f else 8f) * s
        drawRect(bodyColor, Offset(left + 13f * s, top + 38f * s), Size(6f * s, l1))
        drawRect(bodyColor, Offset(left + 25f * s, top + 38f * s), Size(6f * s, l2))
    }
}

private fun DrawScope.drawCactusCluster(
    x: Float,
    groundY: Float,
    s: Float,
    count: Int,
    heightUnits: Float,
    color: Color
) {
    for (i in 0 until count) {
        val cx = x + (i * 20f + 5f) * s
        val stemH = (if (i % 2 == 0) heightUnits else heightUnits * 0.82f) * s
        val top = groundY - stemH
        drawRect(color, Offset(cx, top), Size(10f * s, stemH))
        drawRect(color, Offset(cx - 5f * s, top + 10f * s), Size(5f * s, 12f * s))
        drawRect(color, Offset(cx + 10f * s, top + 14f * s), Size(5f * s, 11f * s))
    }
}

private fun DrawScope.drawPixelBird(
    x: Float,
    y: Float,
    s: Float,
    flapUp: Boolean,
    color: Color
) {
    drawRect(color, Offset(x, y + 10f * s), Size(12f * s, 8f * s))
    drawRect(color, Offset(x + 12f * s, y + 12f * s), Size(26f * s, 10f * s))
    if (flapUp) {
        drawRect(color, Offset(x + 18f * s, y), Size(12f * s, 12f * s))
    } else {
        drawRect(color, Offset(x + 18f * s, y + 20f * s), Size(12f * s, 10f * s))
    }
}
