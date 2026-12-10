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
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import com.example.ui.theme.AccentSky
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

private enum class SpaceState { READY, RUNNING, PAUSED, GAME_OVER }
private enum class EnemyKind { SCOUT, ZIGZAG, CRUISER }
private enum class CapsuleKind { WEAPON, SHIELD }

private data class SpaceBullet(val x: Float, val y: Float, val vx: Float, val vy: Float, val isEnemy: Boolean = false)
private data class SpaceEnemy(
    val x: Float,
    val y: Float,
    val vy: Float,
    val phase: Float,
    val hp: Int,
    val maxHp: Int,
    val kind: EnemyKind,
    val shotCooldown: Float
)
private data class SpaceCapsule(val x: Float, val y: Float, val kind: CapsuleKind)
private data class SpaceSpark(val x: Float, val y: Float, val vx: Float, val vy: Float, val life: Float, val color: Color)
private data class StarFieldDot(val x: Float, val y: Float, val speed: Float, val sizePx: Float, val alpha: Float)

@Composable
fun SpaceShooterGameScreen(
    bestScore: Int,
    onSaveBestScore: (Int) -> Unit,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var gameState by remember { mutableStateOf(SpaceState.READY) }
    var score by remember { mutableIntStateOf(0) }
    var wave by remember { mutableIntStateOf(1) }
    var lives by remember { mutableIntStateOf(3) }
    var weaponLevel by remember { mutableIntStateOf(1) }
    var hasShield by remember { mutableStateOf(false) }
    var localBest by remember(bestScore) { mutableIntStateOf(bestScore) }

    var shipX by remember { mutableFloatStateOf(0.5f) }
    var shipY by remember { mutableFloatStateOf(0.84f) }
    var invulnSec by remember { mutableFloatStateOf(0f) }

    var bullets by remember { mutableStateOf<List<SpaceBullet>>(emptyList()) }
    var enemies by remember { mutableStateOf<List<SpaceEnemy>>(emptyList()) }
    var capsules by remember { mutableStateOf<List<SpaceCapsule>>(emptyList()) }
    var sparks by remember { mutableStateOf<List<SpaceSpark>>(emptyList()) }
    var stars by remember {
        mutableStateOf(
            List(36) {
                StarFieldDot(
                    x = Random.nextFloat(),
                    y = Random.nextFloat(),
                    speed = 0.08f + Random.nextFloat() * 0.24f,
                    sizePx = 2f + Random.nextFloat() * 2.5f,
                    alpha = 0.20f + Random.nextFloat() * 0.45f
                )
            }
        )
    }
    var gameOverAtMs by remember { mutableLongStateOf(0L) }

    val currentGameState by rememberUpdatedState(gameState)
    val currentHapticEnabled by rememberUpdatedState(hapticEnabled)

    fun startFreshGame() {
        score = 0
        wave = 1
        lives = 3
        weaponLevel = 1
        hasShield = false
        shipX = 0.5f
        shipY = 0.84f
        invulnSec = 0.8f
        bullets = emptyList()
        enemies = emptyList()
        capsules = emptyList()
        sparks = emptyList()
        gameState = SpaceState.RUNNING
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && gameState == SpaceState.RUNNING) {
                gameState = SpaceState.PAUSED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(gameState) {
        if (gameState != SpaceState.RUNNING) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        var fireCooldown = 0f
        var spawnCooldown = 0.35f
        var elapsedSec = 0f

        while (gameState == SpaceState.RUNNING) {
            val nowNanos = withFrameNanos { it }
            val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.036f)
            lastNanos = nowNanos
            elapsedSec += dt

            if (invulnSec > 0f) invulnSec = (invulnSec - dt).coerceAtLeast(0f)

            val newWave = 1 + (elapsedSec / 14f).toInt()
            if (newWave > wave) wave = newWave

            stars = stars.map { st ->
                val ny = st.y + st.speed * dt
                if (ny > 1.02f) st.copy(y = -0.02f, x = Random.nextFloat()) else st.copy(y = ny)
            }

            // Auto-fire neon bolts
            fireCooldown -= dt
            val newBullets = bullets.toMutableList()
            if (fireCooldown <= 0f) {
                fireCooldown = when (weaponLevel) {
                    1 -> 0.19f
                    2 -> 0.16f
                    else -> 0.14f
                }
                when (weaponLevel) {
                    1 -> {
                        newBullets += SpaceBullet(shipX - 0.018f, shipY - 0.035f, 0f, -1.25f)
                        newBullets += SpaceBullet(shipX + 0.018f, shipY - 0.035f, 0f, -1.25f)
                    }
                    2 -> {
                        newBullets += SpaceBullet(shipX, shipY - 0.042f, 0f, -1.32f)
                        newBullets += SpaceBullet(shipX - 0.024f, shipY - 0.03f, -0.16f, -1.26f)
                        newBullets += SpaceBullet(shipX + 0.024f, shipY - 0.03f, 0.16f, -1.26f)
                    }
                    else -> {
                        newBullets += SpaceBullet(shipX - 0.014f, shipY - 0.042f, 0f, -1.35f)
                        newBullets += SpaceBullet(shipX + 0.014f, shipY - 0.042f, 0f, -1.35f)
                        newBullets += SpaceBullet(shipX - 0.028f, shipY - 0.03f, -0.24f, -1.28f)
                        newBullets += SpaceBullet(shipX + 0.028f, shipY - 0.03f, 0.24f, -1.28f)
                    }
                }
            }

            // Spawn enemy fighters
            spawnCooldown -= dt
            val mutableEnemies = enemies.toMutableList()
            if (spawnCooldown <= 0f) {
                spawnCooldown = (0.95f - wave * 0.06f).coerceAtLeast(0.32f)
                val roll = Random.nextFloat()
                val kind = when {
                    wave >= 2 && roll < 0.22f -> EnemyKind.CRUISER
                    roll < 0.56f -> EnemyKind.ZIGZAG
                    else -> EnemyKind.SCOUT
                }
                val hp = when (kind) {
                    EnemyKind.SCOUT -> 1 + (wave / 5)
                    EnemyKind.ZIGZAG -> 2 + (wave / 4)
                    EnemyKind.CRUISER -> 4 + (wave / 2)
                }
                val vy = when (kind) {
                    EnemyKind.SCOUT -> 0.30f + wave * 0.018f
                    EnemyKind.ZIGZAG -> 0.23f + wave * 0.015f
                    EnemyKind.CRUISER -> 0.14f + wave * 0.010f
                }.coerceAtMost(0.58f)
                mutableEnemies += SpaceEnemy(
                    x = Random.nextFloat() * 0.78f + 0.11f,
                    y = -0.05f,
                    vy = vy,
                    phase = Random.nextFloat() * 6.28f,
                    hp = hp,
                    maxHp = hp,
                    kind = kind,
                    shotCooldown = if (kind == EnemyKind.CRUISER) 1.2f else 99f
                )
            }

            // Update bullets
            val movedBullets = newBullets.mapNotNull { b ->
                val nx = b.x + b.vx * dt
                val ny = b.y + b.vy * dt
                if (ny < -0.05f || ny > 1.05f || nx < -0.05f || nx > 1.05f) null
                else b.copy(x = nx, y = ny)
            }.toMutableList()

            // Update enemies + enemy fire
            val updatedEnemies = mutableListOf<SpaceEnemy>()
            for (en in mutableEnemies) {
                val ny = en.y + en.vy * dt
                if (ny > 1.06f) continue
                val nPhase = en.phase + dt * 3.4f
                val nx = if (en.kind == EnemyKind.ZIGZAG) {
                    (en.x + sin(nPhase) * 0.24f * dt).coerceIn(0.08f, 0.92f)
                } else en.x
                var cd = en.shotCooldown - dt
                if (en.kind == EnemyKind.CRUISER && cd <= 0f && ny in 0.08f..0.55f) {
                    cd = (1.9f - wave * 0.08f).coerceAtLeast(0.85f)
                    movedBullets += SpaceBullet(nx, ny + 0.03f, 0f, 0.44f, isEnemy = true)
                }
                updatedEnemies += en.copy(x = nx, y = ny, phase = nPhase, shotCooldown = cd)
            }

            // Player bullets vs enemies
            val mutableSparks = sparks.mapNotNull { sp ->
                val nl = sp.life - dt * 2.6f
                if (nl <= 0f) null
                else sp.copy(x = sp.x + sp.vx * dt, y = sp.y + sp.vy * dt, life = nl)
            }.toMutableList()
            val mutableCapsules = capsules.mapNotNull { cap ->
                val ny = cap.y + 0.22f * dt
                if (ny > 1.05f) null else cap.copy(y = ny)
            }.toMutableList()

            val remainingBullets = mutableListOf<SpaceBullet>()
            for (b in movedBullets) {
                if (b.isEnemy) {
                    remainingBullets += b
                    continue
                }
                var consumed = false
                for (ei in updatedEnemies.indices) {
                    val en = updatedEnemies[ei]
                    val hitRadius = if (en.kind == EnemyKind.CRUISER) 0.055f else 0.040f
                    if (abs(b.x - en.x) < hitRadius && abs(b.y - en.y) < hitRadius) {
                        consumed = true
                        val nextHp = en.hp - 1
                        if (nextHp <= 0) {
                            val pts = when (en.kind) {
                                EnemyKind.SCOUT -> 20
                                EnemyKind.ZIGZAG -> 35
                                EnemyKind.CRUISER -> 80
                            }
                            score += pts
                            if (score > localBest) {
                                localBest = score
                                onSaveBestScore(score)
                            }
                            val sparkColor = when (en.kind) {
                                EnemyKind.SCOUT -> AccentCoral
                                EnemyKind.ZIGZAG -> AccentViolet
                                EnemyKind.CRUISER -> AccentAmber
                            }
                            repeat(6) {
                                mutableSparks += SpaceSpark(
                                    x = en.x,
                                    y = en.y,
                                    vx = (Random.nextFloat() - 0.5f) * 0.55f,
                                    vy = (Random.nextFloat() - 0.5f) * 0.55f,
                                    life = 1f,
                                    color = sparkColor
                                )
                            }
                            if (Random.nextFloat() < if (en.kind == EnemyKind.CRUISER) 0.42f else 0.10f) {
                                mutableCapsules += SpaceCapsule(
                                    x = en.x,
                                    y = en.y,
                                    kind = if (Random.nextFloat() < 0.65f) CapsuleKind.WEAPON else CapsuleKind.SHIELD
                                )
                            }
                            updatedEnemies.removeAt(ei)
                        } else {
                            updatedEnemies[ei] = en.copy(hp = nextHp)
                        }
                        break
                    }
                }
                if (!consumed) remainingBullets += b
            }

            // Collect capsules
            val remainingCapsules = mutableListOf<SpaceCapsule>()
            for (cap in mutableCapsules) {
                if (abs(cap.x - shipX) < 0.065f && abs(cap.y - shipY) < 0.065f) {
                    when (cap.kind) {
                        CapsuleKind.WEAPON -> {
                            if (weaponLevel < 3) weaponLevel++ else score += 100
                        }
                        CapsuleKind.SHIELD -> {
                            hasShield = true
                        }
                    }
                    if (score > localBest) {
                        localBest = score
                        onSaveBestScore(score)
                    }
                    if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } else {
                    remainingCapsules += cap
                }
            }

            // Check enemy & bullet collisions with player ship
            var playerHit = false
            if (invulnSec <= 0f) {
                val bulletHitIdx = remainingBullets.indexOfFirst {
                    it.isEnemy && abs(it.x - shipX) < 0.036f && abs(it.y - shipY) < 0.036f
                }
                if (bulletHitIdx >= 0) {
                    remainingBullets.removeAt(bulletHitIdx)
                    playerHit = true
                } else {
                    val enemyHitIdx = updatedEnemies.indexOfFirst { en ->
                        val r = if (en.kind == EnemyKind.CRUISER) 0.062f else 0.048f
                        abs(en.x - shipX) < r && abs(en.y - shipY) < r
                    }
                    if (enemyHitIdx >= 0) {
                        updatedEnemies.removeAt(enemyHitIdx)
                        playerHit = true
                    }
                }
            }

            if (playerHit) {
                if (hasShield) {
                    hasShield = false
                    invulnSec = 1.1f
                    if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } else {
                    lives--
                    weaponLevel = (weaponLevel - 1).coerceAtLeast(1)
                    invulnSec = 1.5f
                    if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (lives <= 0) {
                        bullets = remainingBullets
                        enemies = updatedEnemies
                        capsules = remainingCapsules
                        sparks = mutableSparks
                        gameOverAtMs = SystemClock.elapsedRealtime()
                        gameState = SpaceState.GAME_OVER
                        if (score > 0) onSaveBestScore(score)
                        break
                    }
                }
            }

            bullets = remainingBullets
            enemies = updatedEnemies
            capsules = remainingCapsules
            sparks = mutableSparks
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "星际战机",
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
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .padding(12.dp),
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF0B101D),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(22.dp))
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                down.consume()

                                when (currentGameState) {
                                    SpaceState.READY -> {
                                        startFreshGame()
                                        if (currentHapticEnabled) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                    SpaceState.PAUSED -> {
                                        gameState = SpaceState.RUNNING
                                    }
                                    SpaceState.GAME_OVER -> {
                                        if (SystemClock.elapsedRealtime() - gameOverAtMs > 280L) {
                                            startFreshGame()
                                            if (currentHapticEnabled) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                    }
                                    SpaceState.RUNNING -> Unit
                                }

                                var prevPos = down.position
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val active = event.changes.firstOrNull { it.id == down.id }
                                    if (active == null || !active.pressed) break
                                    active.consume()

                                    if (currentGameState == SpaceState.RUNNING) {
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                        val dx = (active.position.x - prevPos.x) / w
                                        val dy = (active.position.y - prevPos.y) / h
                                        prevPos = active.position
                                        shipX = (shipX + dx).coerceIn(0.06f, 0.94f)
                                        shipY = (shipY + dy).coerceIn(0.28f, 0.92f)
                                    }
                                }
                            }
                        }
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("space_canvas")
                    ) {
                        drawRect(Color(0xFF0B101D))
                        val w = size.width
                        val h = size.height
                        val unit = minOf(w, h) * 0.01f

                        // Scrolling pixel starfield
                        stars.forEach { st ->
                            drawRect(
                                color = Color(0xFFE2E8F0).copy(alpha = st.alpha),
                                topLeft = Offset(st.x * w, st.y * h),
                                size = Size(st.sizePx, st.sizePx)
                            )
                        }

                        // Capsules
                        capsules.forEach { cap ->
                            val cx = cap.x * w
                            val cy = cap.y * h
                            val r = 2.6f * unit
                            val capColor = if (cap.kind == CapsuleKind.WEAPON) AccentAmber else AccentEmerald
                            drawRoundRect(
                                color = capColor.copy(alpha = 0.9f),
                                topLeft = Offset(cx - r, cy - r),
                                size = Size(r * 2f, r * 2f),
                                cornerRadius = CornerRadius(r * 0.6f, r * 0.6f)
                            )
                            drawRect(
                                color = Color(0xFF0F172A),
                                topLeft = Offset(cx - r * 0.35f, cy - r * 0.35f),
                                size = Size(r * 0.7f, r * 0.7f)
                            )
                        }

                        // Bullets
                        bullets.forEach { b ->
                            val bx = b.x * w
                            val by = b.y * h
                            if (b.isEnemy) {
                                drawCircle(AccentCoral, radius = 1.3f * unit, center = Offset(bx, by))
                                drawCircle(Color.White, radius = 0.55f * unit, center = Offset(bx, by))
                            } else {
                                drawRoundRect(
                                    color = AccentCyan,
                                    topLeft = Offset(bx - 0.6f * unit, by - 2.4f * unit),
                                    size = Size(1.2f * unit, 4.8f * unit),
                                    cornerRadius = CornerRadius(2f, 2f)
                                )
                            }
                        }

                        // Enemies
                        enemies.forEach { en ->
                            drawPixelEnemyShip(en.x * w, en.y * h, unit, en)
                        }

                        // Explosion pixel sparks
                        sparks.forEach { sp ->
                            val sz = 1.5f * unit * sp.life
                            drawRect(
                                color = sp.color.copy(alpha = sp.life.coerceIn(0f, 1f)),
                                topLeft = Offset(sp.x * w - sz * 0.5f, sp.y * h - sz * 0.5f),
                                size = Size(sz, sz)
                            )
                        }

                        // Player Starfighter (flashes lightly during invuln)
                        val visibleShip = invulnSec <= 0f || ((invulnSec * 14f).toInt() % 2 == 0)
                        if (visibleShip) {
                            drawPlayerFighter(shipX * w, shipY * h, unit, weaponLevel, hasShield)
                        }
                    }

                    // Transparent integrated top HUD inside the starfield canvas
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = "WAVE $wave · ♥ $lives",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AccentEmerald
                            )
                            Text(
                                text = "火力 LV.$weaponLevel" + if (hasShield) " · 护盾激活" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (hasShield) AccentCyan else AccentAmber
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "$score",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF1F5F9),
                                modifier = Modifier.testTag("space_score_text")
                            )
                            Text(
                                text = "最高 $localBest",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }

                    if (gameState != SpaceState.RUNNING) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFF161F33).copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, Color(0xFF475569).copy(alpha = 0.7f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = when (gameState) {
                                        SpaceState.READY -> "单指滑动驾驶 · 自动连发激光"
                                        SpaceState.PAUSED -> "轻触屏幕继续战斗"
                                        SpaceState.GAME_OVER -> "战机坠毁 · 本局 $score 分"
                                        SpaceState.RUNNING -> ""
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF1F5F9)
                                )
                                Text(
                                    text = if (gameState == SpaceState.GAME_OVER) {
                                        "轻触屏幕任意位置重返战场"
                                    } else {
                                        "拾取金色胶囊升级多路火力 · 绿色胶囊获能量护盾"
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

private fun DrawScope.drawPlayerFighter(
    cx: Float,
    cy: Float,
    u: Float,
    weaponLevel: Int,
    hasShield: Boolean
) {
    if (hasShield) {
        drawCircle(
            color = AccentEmerald.copy(alpha = 0.35f),
            radius = 5.8f * u,
            center = Offset(cx, cy),
            style = Stroke(width = 0.7f * u)
        )
        drawCircle(
            color = AccentEmerald.copy(alpha = 0.10f),
            radius = 5.8f * u,
            center = Offset(cx, cy)
        )
    }

    // Thruster flame
    drawRect(AccentAmber, Offset(cx - 1.1f * u, cy + 2.8f * u), Size(2.2f * u, 2.2f * u))
    drawRect(AccentCoral, Offset(cx - 0.6f * u, cy + 4.4f * u), Size(1.2f * u, 1.4f * u))

    // Pixel wings + fuselage + cockpit
    val bodyColor = if (weaponLevel >= 3) AccentAmber else AccentSky
    drawRect(Color(0xFF0284C7), Offset(cx - 4.2f * u, cy + 0.8f * u), Size(8.4f * u, 1.8f * u))
    drawRect(bodyColor, Offset(cx - 2.6f * u, cy - 0.8f * u), Size(5.2f * u, 3.2f * u))
    drawRect(bodyColor, Offset(cx - 1.2f * u, cy - 4.0f * u), Size(2.4f * u, 6.8f * u))
    drawRect(AccentCyan, Offset(cx - 0.7f * u, cy - 2.2f * u), Size(1.4f * u, 2.2f * u))
    // Wingtip cannons
    drawRect(AccentCyan, Offset(cx - 4.2f * u, cy - 0.4f * u), Size(0.8f * u, 1.8f * u))
    drawRect(AccentCyan, Offset(cx + 3.4f * u, cy - 0.4f * u), Size(0.8f * u, 1.8f * u))
}

private fun DrawScope.drawPixelEnemyShip(
    cx: Float,
    cy: Float,
    u: Float,
    en: SpaceEnemy
) {
    when (en.kind) {
        EnemyKind.SCOUT -> {
            drawRect(AccentCoral, Offset(cx - 2.6f * u, cy - 1.4f * u), Size(5.2f * u, 2.2f * u))
            drawRect(Color(0xFFE11D48), Offset(cx - 1.2f * u, cy - 2.4f * u), Size(2.4f * u, 4.2f * u))
            drawRect(AccentAmber, Offset(cx - 0.5f * u, cy), Size(1.0f * u, 1.2f * u))
        }
        EnemyKind.ZIGZAG -> {
            drawRect(AccentViolet, Offset(cx - 3.2f * u, cy - 1.2f * u), Size(6.4f * u, 2.2f * u))
            drawRect(Color(0xFF7C3AED), Offset(cx - 1.5f * u, cy - 2.6f * u), Size(3.0f * u, 4.8f * u))
            drawRect(AccentCyan, Offset(cx - 0.8f * u, cy - 0.6f * u), Size(1.6f * u, 1.6f * u))
        }
        EnemyKind.CRUISER -> {
            drawRect(Color(0xFFB45309), Offset(cx - 4.8f * u, cy - 2.2f * u), Size(9.6f * u, 3.6f * u))
            drawRect(AccentAmber, Offset(cx - 2.4f * u, cy - 3.2f * u), Size(4.8f * u, 5.8f * u))
            drawRect(AccentCoral, Offset(cx - 1.0f * u, cy - 1.0f * u), Size(2.0f * u, 2.0f * u))
            // Mini HP bar above armored cruiser
            val barW = 7.6f * u
            val ratio = (en.hp.toFloat() / en.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
            drawRect(Color(0xFF1E293B), Offset(cx - barW * 0.5f, cy - 4.6f * u), Size(barW, 0.9f * u))
            drawRect(AccentEmerald, Offset(cx - barW * 0.5f, cy - 4.6f * u), Size(barW * ratio, 0.9f * u))
        }
    }
}
