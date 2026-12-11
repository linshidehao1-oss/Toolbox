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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.random.Random

private enum class RunnerPlayState { READY, RUNNING, GAME_OVER }

// Resolution-independent logical units:
// Standing kangaroo = 42w x 48h units; Ducking kangaroo = 56w x 26h units
private data class RunnerObstacle(
    val x: Float,
    val width: Float,
    val height: Float,
    val yFromGround: Float,
    val isFlying: Boolean,
    val variant: Int
)

private data class RunnerCloud(val x: Float, val yRatio: Float, val widthUnits: Float)
private data class RunnerStar(val xRatio: Float, val yRatio: Float, val sizeDp: Float)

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
    val gestureScope = rememberCoroutineScope()

    var playState by remember { mutableStateOf(RunnerPlayState.READY) }
    var score by remember { mutableIntStateOf(0) }
    var localBest by remember(bestScore) { mutableIntStateOf(bestScore) }
    var runnerY by remember { mutableFloatStateOf(0f) }
    var velocityY by remember { mutableFloatStateOf(0f) }
    var isDucking by remember { mutableStateOf(false) }
    var legPhase by remember { mutableIntStateOf(0) }
    var distanceAcc by remember { mutableFloatStateOf(0f) }
    var obstacles by remember { mutableStateOf<List<RunnerObstacle>>(emptyList()) }
    var clouds by remember {
        mutableStateOf(
            listOf(
                RunnerCloud(0.18f, 0.24f, 44f),
                RunnerCloud(0.58f, 0.35f, 54f),
                RunnerCloud(0.95f, 0.20f, 38f)
            )
        )
    }
    val stars = remember {
        listOf(
            RunnerStar(0.12f, 0.16f, 2f),
            RunnerStar(0.28f, 0.32f, 1.5f),
            RunnerStar(0.41f, 0.19f, 2.2f),
            RunnerStar(0.55f, 0.27f, 1.6f),
            RunnerStar(0.73f, 0.15f, 2.4f),
            RunnerStar(0.88f, 0.30f, 1.8f)
        )
    }
    var worldLogicalWidth by remember { mutableFloatStateOf(300f) }
    var gameOverAtMs by remember { mutableLongStateOf(0L) }
    var speedBannerUntilMs by remember { mutableLongStateOf(0L) }
    var clockNowMs by remember { mutableLongStateOf(0L) }
    var jumpBufferUntilMs by remember { mutableLongStateOf(0L) }
    var landscapeHintDismissed by remember { mutableStateOf(false) }

    fun speedForScore(s: Int): Float {
        val tier = s / 100
        return when {
            tier <= 10 -> 155f + tier * 17f            // 0..1000: 155 -> 325
            tier <= 30 -> 325f + (tier - 10) * 11f     // 1100..3000: 336 -> 545
            tier <= 60 -> 545f + (tier - 30) * 7f      // 3100..6000: 552 -> 755
            else -> (755f + (tier - 60) * 4.5f).coerceAtMost(980f) // 6100..11000: 759.5 -> 980
        }
    }

    fun jumpSnapForSpeed(speed: Float): Float = (1f + (speed - 155f) / 850f).coerceIn(1f, 1.65f)

    fun resetAndStart(withJump: Boolean = true) {
        runnerY = 0f
        velocityY = if (withJump) 580f else 0f
        isDucking = false
        distanceAcc = 0f
        score = 0
        speedBannerUntilMs = 0L
        jumpBufferUntilMs = 0L
        obstacles = emptyList()
        playState = RunnerPlayState.RUNNING
    }

    val currentPlayState by rememberUpdatedState(playState)
    val currentHapticEnabled by rememberUpdatedState(hapticEnabled)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && playState == RunnerPlayState.RUNNING) {
                isDucking = false
                playState = RunnerPlayState.READY
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(playState) {
        if (playState != RunnerPlayState.RUNNING) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        var strideAcc = 0f
        val runnerLeftLogical = 24f

        while (playState == RunnerPlayState.RUNNING) {
            val nowNanos = withFrameNanos { it }
            val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.036f)
            lastNanos = nowNanos
            val nowElapsed = SystemClock.elapsedRealtime()
            clockNowMs = nowElapsed

            // Continuous step-up every 100 points all the way past 10,000+
            val currentSpeed = speedForScore(score)
            val speedTier = score / 100
            val airScale = jumpSnapForSpeed(currentSpeed)

            distanceAcc += currentSpeed * dt
            val newScore = (distanceAcc / 15f).toInt()
            if (newScore != score) {
                val oldTier = score / 100
                score = newScore
                if (newScore / 100 > oldTier) {
                    speedBannerUntilMs = nowElapsed + 1100L
                }
                if (score > localBest) {
                    localBest = score
                    onSaveBestScore(score)
                }
            }

            strideAcc += dt
            val strideInterval = (0.095f - speedTier * 0.002f).coerceAtLeast(0.045f)
            if (strideAcc >= strideInterval) {
                strideAcc = 0f
                legPhase = (legPhase + 1) % 2
            }

            // Peak height stays constant at ~82 units while jump duration tightens cleanly at higher speeds
            val gravity = if (isDucking) -3600f * airScale * airScale else -2050f * airScale * airScale
            runnerY += velocityY * dt
            velocityY += gravity * dt
            if (runnerY <= 0f) {
                runnerY = 0f
                if (!isDucking && nowElapsed <= jumpBufferUntilMs) {
                    jumpBufferUntilMs = 0L
                    velocityY = 580f * airScale
                    if (currentHapticEnabled) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                } else {
                    velocityY = 0f
                }
            }

            clouds = clouds.map { c ->
                val nx = c.x - ((0.038f + speedTier * 0.002f).coerceAtMost(0.18f) * dt)
                if (nx < -0.15f) c.copy(x = 1.12f, yRatio = Random.nextFloat() * 0.22f + 0.16f) else c.copy(x = nx)
            }

            val moved = obstacles.map { it.copy(x = it.x - currentSpeed * dt) }.filter { it.x + it.width > -30f }
            val rightmostX = moved.maxOfOrNull { it.x + it.width } ?: 0f
            val minGap = (132f + currentSpeed * 0.42f)
            val spawnAnchor = maxOf(worldLogicalWidth, 260f)
            val updatedObstacles = if (moved.isEmpty() || (spawnAnchor - rightmostX) > minGap + Random.nextFloat() * 95f) {
                val spawnFlying = score >= 60 && Random.nextFloat() < 0.34f
                val spawnObs = if (spawnFlying) {
                    // Mid-height (28f) overlaps standing kangaroo (top 45f) -> hits if running upright,
                    // while ducking (top 24f) slides safely beneath it.
                    val roll = Random.nextFloat()
                    val birdY = when {
                        roll < 0.55f -> 28f
                        roll < 0.80f -> 10f
                        else -> 52f
                    }
                    RunnerObstacle(
                        x = spawnAnchor + 24f,
                        width = 40f,
                        height = 24f,
                        yFromGround = birdY,
                        isFlying = true,
                        variant = 0
                    )
                } else {
                    val variant = when {
                        score < 70 -> 1
                        score < 220 -> Random.nextInt(1, 3)
                        else -> Random.nextInt(1, 4)
                    }
                    val (w, h) = when (variant) {
                        1 -> 22f to 40f   // Timber fence hurdle
                        2 -> 38f to 44f   // Outback rock & bush
                        else -> 50f to 46f // Double log & stump barrier
                    }
                    RunnerObstacle(
                        x = spawnAnchor + 24f,
                        width = w,
                        height = h,
                        yFromGround = 0f,
                        isFlying = false,
                        variant = variant
                    )
                }
                moved + spawnObs
            } else moved
            obstacles = updatedObstacles

            val duckingOnGround = isDucking && runnerY <= 2f
            val hitLeft = runnerLeftLogical + 8f
            val hitW = if (duckingOnGround) 46f else 28f
            val hitH = if (duckingOnGround) 26f else 48f
            val hitRight = hitLeft + hitW - 4f
            val hitBottom = runnerY + 3f
            val hitTop = runnerY + hitH - 3f

            val hit = updatedObstacles.any { obs ->
                val obsLeft = obs.x + 4f
                val obsRight = obs.x + obs.width - 4f
                val obsBottom = obs.yFromGround + 2f
                val obsTop = obs.yFromGround + obs.height - 2f
                hitRight > obsLeft && hitLeft < obsRight && hitTop > obsBottom && hitBottom < obsTop
            }

            if (hit) {
                isDucking = false
                gameOverAtMs = SystemClock.elapsedRealtime()
                playState = RunnerPlayState.GAME_OVER
                if (score > 0) onSaveBestScore(score)
                if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                break
            }
        }
    }

    val speedTier = score / 100
    val currentSpeedMultiplier = speedForScore(score) / 155f

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "袋鼠酷跑",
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
            contentAlignment = Alignment.Center
        ) {
            val isPortrait = maxHeight > maxWidth
            LaunchedEffect(isPortrait) {
                if (!isPortrait) {
                    landscapeHintDismissed = true
                }
            }

            // Subtle dark biome palette shifting every 500 points while keeping consistent dark mode
            val biomeIndex = (score / 500) % 3
            val skyColor = when (biomeIndex) {
                1 -> Color(0xFF141225)
                2 -> Color(0xFF0D1A22)
                else -> Color(0xFF101420)
            }
            val fgColor = Color(0xFFCBD5E1)
            val groundColor = Color(0xFF1E293B)

            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 980.dp)
                    .padding(horizontal = 12.dp, vertical = if (isPortrait) 12.dp else 8.dp),
                shape = RoundedCornerShape(22.dp),
                color = skyColor,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(22.dp))
                        .pointerInput(Unit) {
                            val duckThreshold = 7.dp.toPx()
                            val upJumpThreshold = -6.dp.toPx()
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()
                                landscapeHintDismissed = true
                                val startY = down.position.y

                                fun triggerJump() {
                                    if (runnerY <= 2f) {
                                        isDucking = false
                                        jumpBufferUntilMs = 0L
                                        velocityY = 580f * jumpSnapForSpeed(speedForScore(score))
                                        if (currentHapticEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    } else {
                                        jumpBufferUntilMs = SystemClock.elapsedRealtime() + 120L
                                    }
                                }

                                var gestureStartedWhileRunning = false
                                when (currentPlayState) {
                                    RunnerPlayState.READY -> {
                                        resetAndStart(withJump = true)
                                        if (currentHapticEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                    RunnerPlayState.GAME_OVER -> {
                                        if (SystemClock.elapsedRealtime() - gameOverAtMs > 280L) {
                                            resetAndStart(withJump = true)
                                            if (currentHapticEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                    }
                                    RunnerPlayState.RUNNING -> {
                                        gestureStartedWhileRunning = true
                                    }
                                }

                                var decided = !gestureStartedWhileRunning
                                var duckTriggered = false
                                val pendingJumpJob: Job? = if (gestureStartedWhileRunning) {
                                    gestureScope.launch {
                                        delay(34L)
                                        if (!decided && currentPlayState == RunnerPlayState.RUNNING) {
                                            decided = true
                                            triggerJump()
                                        }
                                    }
                                } else {
                                    null
                                }

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val active = event.changes.firstOrNull { it.id == down.id }
                                        if (active == null || !active.pressed) break
                                        active.consume()

                                        if (gestureStartedWhileRunning && currentPlayState == RunnerPlayState.RUNNING) {
                                            val dy = active.position.y - startY
                                            if (!decided) {
                                                if (dy > duckThreshold) {
                                                    decided = true
                                                    pendingJumpJob?.cancel()
                                                    duckTriggered = true
                                                    isDucking = true
                                                    jumpBufferUntilMs = 0L
                                                    if (runnerY > 0f) {
                                                        velocityY = minOf(velocityY, -880f * jumpSnapForSpeed(speedForScore(score)))
                                                    }
                                                } else if (dy < upJumpThreshold) {
                                                    decided = true
                                                    pendingJumpJob?.cancel()
                                                    triggerJump()
                                                }
                                            } else {
                                                if (dy > duckThreshold * 1.6f && !duckTriggered) {
                                                    duckTriggered = true
                                                    isDucking = true
                                                    jumpBufferUntilMs = 0L
                                                    if (runnerY > 0f) {
                                                        velocityY = minOf(velocityY, -880f * jumpSnapForSpeed(speedForScore(score)))
                                                    }
                                                } else if (dy < -duckThreshold && duckTriggered) {
                                                    duckTriggered = false
                                                    isDucking = false
                                                    triggerJump()
                                                }
                                            }
                                        }
                                    }
                                    pendingJumpJob?.cancel()
                                    if (gestureStartedWhileRunning && !decided && currentPlayState == RunnerPlayState.RUNNING) {
                                        triggerJump()
                                    }
                                } finally {
                                    pendingJumpJob?.cancel()
                                    isDucking = false
                                }
                            }
                        }
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("dino_canvas")
                    ) {
                        val landscapeLayout = size.width > size.height
                        val groundRatio = if (landscapeLayout) 0.80f else 0.65f
                        val groundY = size.height * groundRatio
                        // Reserve 182 logical units above ground (top transparent HUD + 82u jump + 48u kangaroo + margin)
                        // so jump apex never touches or clips the top edge in landscape or portrait.
                        val maxScaleByHeight = groundY / 182f
                        val unitScale = if (landscapeLayout) {
                            minOf(maxScaleByHeight, 1.12f * density).coerceAtLeast(0.80f * density)
                        } else {
                            minOf(maxScaleByHeight, (size.width / 350f).coerceIn(0.95f * density, 1.25f * density))
                        }
                        worldLogicalWidth = size.width / unitScale

                        drawRect(color = skyColor)

                        // Distant starry dots
                        stars.forEach { st ->
                            drawRect(
                                color = fgColor.copy(alpha = 0.22f),
                                topLeft = Offset(st.xRatio * size.width, st.yRatio * groundY),
                                size = Size(st.sizeDp * density, st.sizeDp * density)
                            )
                        }

                        // Soft dark drifting clouds
                        clouds.forEach { cloud ->
                            drawRoundRect(
                                color = fgColor.copy(alpha = 0.09f),
                                topLeft = Offset(cloud.x * size.width, groundY * cloud.yRatio),
                                size = Size(cloud.widthUnits * unitScale * 0.72f, 9f * unitScale * 0.6f),
                                cornerRadius = CornerRadius(5f * unitScale, 5f * unitScale)
                            )
                        }

                        // Subtle horizontal speed streaks when running fast (score >= 200)
                        if (speedTier >= 2 && playState == RunnerPlayState.RUNNING) {
                            val streakCount = (speedTier / 2).coerceIn(1, 5)
                            for (i in 0 until streakCount) {
                                val sy = groundY * (0.28f + i * 0.13f)
                                val sx = size.width - (((distanceAcc * 1.4f * unitScale) + i * 190f) % (size.width + 140f))
                                drawRect(
                                    color = AccentAmber.copy(alpha = 0.14f),
                                    topLeft = Offset(sx, sy),
                                    size = Size(26f * unitScale, 1.5f * unitScale)
                                )
                            }
                        }

                        // Ground plane & scrolling outback pebbles
                        drawRect(
                            color = groundColor.copy(alpha = 0.52f),
                            topLeft = Offset(0f, groundY),
                            size = Size(size.width, size.height - groundY)
                        )
                        drawLine(
                            color = Color(0xFF64748B).copy(alpha = 0.72f),
                            start = Offset(0f, groundY),
                            end = Offset(size.width, groundY),
                            strokeWidth = (1.6f * unitScale).coerceAtLeast(3f)
                        )
                        val pebbleSpacingPx = 30f * unitScale
                        val scrollOffsetPx = ((distanceAcc * unitScale) % pebbleSpacingPx)
                        var px = -scrollOffsetPx
                        var idx = 0
                        while (px < size.width) {
                            val pw = (if (idx % 2 == 0) 7f else 3f) * unitScale
                            val py = groundY + (if (idx % 3 == 0) 7f else 13f) * unitScale
                            val ph = (1.6f * unitScale).coerceAtLeast(3f)
                            drawRect(fgColor.copy(alpha = 0.24f), Offset(px, py), Size(pw, ph))
                            px += pebbleSpacingPx
                            idx++
                        }

                        obstacles.forEach { obs ->
                            val ox = obs.x * unitScale
                            if (obs.isFlying) {
                                drawPixelEagle(
                                    x = ox,
                                    y = groundY - (obs.yFromGround + obs.height) * unitScale,
                                    s = unitScale,
                                    flapUp = legPhase == 0
                                )
                            } else {
                                drawOutbackObstacle(
                                    x = ox,
                                    groundY = groundY,
                                    s = unitScale,
                                    variant = obs.variant
                                )
                            }
                        }

                        drawPixelKangaroo(
                            left = 24f * unitScale,
                            groundY = groundY,
                            yAboveGroundUnits = runnerY,
                            s = unitScale,
                            isDucking = isDucking && runnerY <= 2f,
                            legPhase = legPhase,
                            isDead = playState == RunnerPlayState.GAME_OVER
                        )
                    }

                    // Transparent integrated top HUD inside the game area (frees full vertical space in landscape)
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = "HI-SCORE",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8)
                            )
                            Text(
                                text = localBest.toString().padStart(5, '0'),
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = AccentEmerald
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "轻触跳跃 · 下滑俯冲",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8)
                            )
                            val speedBoostActive = clockNowMs < speedBannerUntilMs
                            Text(
                                text = if (speedBoostActive) {
                                    "提速! x${"%.1f".format(currentSpeedMultiplier)}"
                                } else {
                                    "SPEED x${"%.1f".format(currentSpeedMultiplier)}"
                                },
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (speedBoostActive) FontWeight.Bold else FontWeight.Medium,
                                color = if (speedBoostActive) AccentCoral else AccentAmber.copy(alpha = 0.85f)
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "CURRENT",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8)
                            )
                            Text(
                                text = score.toString().padStart(5, '0'),
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF1F5F9),
                                modifier = Modifier.testTag("dino_score_text")
                            )
                        }
                    }

                    // Lightweight portrait orientation hint positioned cleanly below transparent HUD
                    AnimatedVisibility(
                        visible = isPortrait && !landscapeHintDismissed,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 56.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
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

                    if (playState != RunnerPlayState.RUNNING) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 24.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFF1A2234).copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, Color(0xFF475569).copy(alpha = 0.7f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (playState == RunnerPlayState.READY) "轻触屏幕立即起跳" else "GAME OVER · 本局 $score 分",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF1F5F9)
                                )
                                Text(
                                    text = if (playState == RunnerPlayState.READY) {
                                        "跳跃躲木桩路障 · 下滑俯冲躲中低空飞鹰"
                                    } else {
                                        "轻触屏幕任意位置立即重开"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFCBD5E1)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Side-view pixel kangaroo facing right with animated running stride, mid-air jump tuck, and low duck dash.
 */
private fun DrawScope.drawPixelKangaroo(
    left: Float,
    groundY: Float,
    yAboveGroundUnits: Float,
    s: Float,
    isDucking: Boolean,
    legPhase: Int,
    isDead: Boolean
) {
    val furMain = Color(0xFFE68A3E)
    val furDark = Color(0xFFB85D1F)
    val bellyCream = Color(0xFFFDE68A)
    val eyeColor = if (isDead) AccentCoral else Color(0xFF0F172A)
    val p = 2f * s // 1 pixel cell = 2 logical units

    if (isDucking) {
        val top = groundY - 13f * p // 26 logical units tall
        // Long horizontal tail
        drawRect(furDark, Offset(left, top + 6f * p), Size(4f * p, 2.5f * p))
        drawRect(furMain, Offset(left + 4f * p, top + 5.5f * p), Size(5f * p, 3f * p))
        // Crouched torso + belly pouch
        drawRect(furMain, Offset(left + 9f * p, top + 4f * p), Size(10f * p, 5.5f * p))
        drawRect(bellyCream, Offset(left + 12f * p, top + 7f * p), Size(6f * p, 2.5f * p))
        // Laid-back ears + low forward head
        drawRect(furDark, Offset(left + 16f * p, top + 1f * p), Size(4.5f * p, 1.8f * p))
        drawRect(furMain, Offset(left + 19f * p, top + 2.5f * p), Size(6f * p, 4.5f * p))
        drawRect(furMain, Offset(left + 24f * p, top + 3.5f * p), Size(3.5f * p, 2.5f * p))
        drawRect(eyeColor, Offset(left + 22f * p, top + 3.5f * p), Size(1.3f * p, 1.3f * p))
        drawRect(Color(0xFF1E293B), Offset(left + 26.5f * p, top + 3.5f * p), Size(1f * p, 1f * p))
        // Rapidly pumping hind legs
        val backShift = if (legPhase == 0) 0f else 2f * p
        val frontShift = if (legPhase == 0) 2f * p else 0f
        drawRect(furDark, Offset(left + 10f * p + backShift, top + 9.5f * p), Size(3.5f * p, 2f * p))
        drawRect(furMain, Offset(left + 11f * p + backShift, top + 11.5f * p), Size(4.5f * p, 1.5f * p))
        drawRect(furMain, Offset(left + 14.5f * p + frontShift, top + 9.5f * p), Size(3.5f * p, 2f * p))
        drawRect(bellyCream, Offset(left + 15.5f * p + frontShift, top + 11.5f * p), Size(4.5f * p, 1.5f * p))
        return
    }

    val isJumping = yAboveGroundUnits > 2f
    val bob = if (!isJumping && legPhase == 1) -1f * s else 0f
    val top = groundY - (yAboveGroundUnits + 48f) * s + bob

    // Tall kangaroo ears (tilted slightly back during jump)
    val earShift = if (isJumping) -0.8f * p else 0f
    drawRect(furDark, Offset(left + 10.5f * p + earShift, top + 0.5f * p), Size(2f * p, 3.8f * p))
    drawRect(furMain, Offset(left + 13f * p + earShift, top), Size(2f * p, 4.2f * p))
    drawRect(bellyCream.copy(alpha = 0.7f), Offset(left + 13.5f * p + earShift, top + 0.8f * p), Size(1f * p, 2.5f * p))

    // Head & snout facing right
    drawRect(furMain, Offset(left + 10.5f * p, top + 4f * p), Size(5.5f * p, 4.5f * p))
    drawRect(furMain, Offset(left + 15.5f * p, top + 5f * p), Size(3.5f * p, 3f * p))
    drawRect(Color(0xFF1E293B), Offset(left + 18.2f * p, top + 5f * p), Size(1f * p, 1f * p)) // nose
    drawRect(eyeColor, Offset(left + 14.2f * p, top + 5f * p), Size(1.3f * p, 1.3f * p))

    // Neck & upright slender kangaroo body
    drawRect(furMain, Offset(left + 9.5f * p, top + 8.5f * p), Size(4.5f * p, 3.5f * p))
    drawRect(furMain, Offset(left + 7.5f * p, top + 11.5f * p), Size(7f * p, 7.5f * p))
    // Cream chest & kangaroo pouch
    drawRect(bellyCream, Offset(left + 12f * p, top + 12.5f * p), Size(3f * p, 5.5f * p))
    drawRect(furDark, Offset(left + 12f * p, top + 14.8f * p), Size(3f * p, 1f * p))
    // Short front paws tucked forward
    val pawY = top + (if (isJumping) 10.5f else 11.5f) * p
    drawRect(furMain, Offset(left + 14.5f * p, pawY), Size(3f * p, 1.6f * p))
    drawRect(furDark, Offset(left + 16.5f * p, pawY + 1.2f * p), Size(1.4f * p, 1.6f * p))

    // Balancing thick tail extending out to the left
    val tailTipDrop = if (isJumping) 1.5f * p else 0f
    drawRect(furMain, Offset(left + 4.5f * p, top + 16.5f * p), Size(3.5f * p, 3f * p))
    drawRect(furDark, Offset(left + 1.8f * p, top + 15.5f * p + tailTipDrop), Size(3.2f * p, 2.5f * p))
    drawRect(furMain, Offset(left, top + 14.2f * p + tailTipDrop * 1.4f), Size(2.2f * p, 2f * p))

    // Strong kangaroo hind legs (bent thighs + long feet)
    if (isJumping) {
        // Mid-leap tucked hind legs
        drawRect(furDark, Offset(left + 7.5f * p, top + 18f * p), Size(4f * p, 3f * p))
        drawRect(furMain, Offset(left + 10.5f * p, top + 19f * p), Size(4.5f * p, 2.5f * p))
        drawRect(bellyCream, Offset(left + 13.5f * p, top + 20f * p), Size(4f * p, 1.8f * p))
    } else if (legPhase == 0) {
        // Back leg kicked behind, front leg forward
        drawRect(furDark, Offset(left + 7f * p, top + 18.5f * p), Size(3f * p, 3.5f * p))
        drawRect(furDark, Offset(left + 6.5f * p, top + 22f * p), Size(4.2f * p, 1.6f * p))
        drawRect(furMain, Offset(left + 11f * p, top + 18.5f * p), Size(3.2f * p, 4f * p))
        drawRect(furMain, Offset(left + 12f * p, top + 22.5f * p), Size(5f * p, 1.5f * p))
    } else {
        // Alternate hop stride
        drawRect(furDark, Offset(left + 10f * p, top + 18f * p), Size(3f * p, 3f * p))
        drawRect(furDark, Offset(left + 11f * p, top + 20.8f * p), Size(4.5f * p, 1.5f * p))
        drawRect(furMain, Offset(left + 7.8f * p, top + 18.5f * p), Size(3.4f * p, 4f * p))
        drawRect(furMain, Offset(left + 8.8f * p, top + 22.5f * p), Size(5f * p, 1.5f * p))
    }
}

/**
 * Minimalist pixel outback obstacles (wooden fences, boulder & shrub clusters, stacked timber hurdles).
 */
private fun DrawScope.drawOutbackObstacle(
    x: Float,
    groundY: Float,
    s: Float,
    variant: Int
) {
    val woodMain = Color(0xFFD97706)
    val woodDark = Color(0xFF92400E)
    val woodLight = Color(0xFFFBBF24)
    val rockMain = Color(0xFF64748B)
    val rockLight = Color(0xFF94A3B8)
    val leafMain = Color(0xFF10B981)
    val leafDark = Color(0xFF059669)

    when (variant) {
        1 -> {
            // Timber fence hurdle (22w x 40h units)
            val top = groundY - 40f * s
            drawRect(woodDark, Offset(x + 2f * s, top + 4f * s), Size(6f * s, 36f * s))
            drawRect(woodMain, Offset(x + 12f * s, top), Size(7f * s, 40f * s))
            drawRect(woodMain, Offset(x, top + 10f * s), Size(22f * s, 7f * s))
            drawRect(woodLight.copy(alpha = 0.65f), Offset(x + 1f * s, top + 10f * s), Size(20f * s, 2f * s))
            drawRect(woodDark, Offset(x, top + 23f * s), Size(22f * s, 6f * s))
        }
        2 -> {
            // Outback boulder & green bush cluster (38w x 44h units)
            val top = groundY - 44f * s
            drawRect(rockMain, Offset(x + 2f * s, groundY - 26f * s), Size(18f * s, 26f * s))
            drawRect(rockLight, Offset(x + 5f * s, groundY - 32f * s), Size(12f * s, 8f * s))
            drawRect(leafDark, Offset(x + 16f * s, top + 12f * s), Size(20f * s, 32f * s))
            drawRect(leafMain, Offset(x + 19f * s, top), Size(14f * s, 22f * s))
            drawRect(Color(0xFF6EE7B7), Offset(x + 22f * s, top + 4f * s), Size(5f * s, 5f * s))
        }
        else -> {
            // Double stacked timber & stump barrier (50w x 46h units)
            val top = groundY - 46f * s
            drawRect(woodDark, Offset(x + 2f * s, top + 8f * s), Size(10f * s, 38f * s))
            drawRect(woodMain, Offset(x + 20f * s, top), Size(11f * s, 46f * s))
            drawRect(woodDark, Offset(x + 38f * s, top + 10f * s), Size(10f * s, 36f * s))
            drawRect(woodLight, Offset(x, top + 14f * s), Size(50f * s, 6f * s))
            drawRect(woodMain, Offset(x + 4f * s, top + 28f * s), Size(42f * s, 6f * s))
            drawRect(leafMain, Offset(x + 23f * s, top - 4f * s), Size(6f * s, 5f * s))
        }
    }
}

/**
 * Pixel desert eagle/hawk flying left with flapping wings and yellow beak.
 */
private fun DrawScope.drawPixelEagle(
    x: Float,
    y: Float,
    s: Float,
    flapUp: Boolean
) {
    val body = AccentCoral
    val darkWing = Color(0xFFE11D48)
    val beak = AccentAmber

    // Sharp yellow beak pointing left + head + body + tail
    drawRect(beak, Offset(x, y + 10f * s), Size(6f * s, 5f * s))
    drawRect(body, Offset(x + 6f * s, y + 7f * s), Size(9f * s, 9f * s))
    drawRect(Color(0xFF0F172A), Offset(x + 8f * s, y + 9f * s), Size(2.5f * s, 2.5f * s))
    drawRect(body, Offset(x + 14f * s, y + 9f * s), Size(18f * s, 8f * s))
    drawRect(darkWing, Offset(x + 31f * s, y + 8f * s), Size(9f * s, 6f * s))

    // Flapping wing silhouette
    if (flapUp) {
        drawRect(darkWing, Offset(x + 16f * s, y), Size(12f * s, 9f * s))
        drawRect(body, Offset(x + 18f * s, y + 3f * s), Size(8f * s, 7f * s))
    } else {
        drawRect(darkWing, Offset(x + 16f * s, y + 16f * s), Size(12f * s, 8f * s))
        drawRect(body, Offset(x + 18f * s, y + 14f * s), Size(8f * s, 6f * s))
    }
}
