package com.example.ui.screens.tools.games

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private enum class SpaceState { READY, RUNNING, PAUSED, GAME_OVER }
private enum class EnemyKind { INTERCEPTOR, PHANTOM, VANGUARD, DREADNOUGHT }
private enum class CapsuleKind { WEAPON, SHIELD, OVERDRIVE, REPAIR }

private data class SpaceBullet(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val isEnemy: Boolean = false,
    val color: Color = AccentCyan
)

private data class SpaceEnemy(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val phase: Float,
    val hp: Int,
    val maxHp: Int,
    val kind: EnemyKind,
    val shotCooldown: Float,
    val hitFlash: Float = 0f
)

private data class SpaceCapsule(
    val x: Float,
    val y: Float,
    val kind: CapsuleKind,
    val pulse: Float = 0f
)

private data class SpaceSpark(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val life: Float,
    val sizeScale: Float,
    val color: Color
)

private data class ExplosionShockwave(
    val x: Float,
    val y: Float,
    val progress: Float,
    val maxRadiusUnits: Float,
    val color: Color
)

private data class SpaceCallout(
    val x: Float,
    val y: Float,
    val text: String,
    val color: Color,
    val life: Float
)

private data class StarFieldDot(
    val x: Float,
    val y: Float,
    val speed: Float,
    val sizePx: Float,
    val alpha: Float,
    val tint: Color
)

private data class NebulaCloud(
    val x: Float,
    val y: Float,
    val radiusRatio: Float,
    val speed: Float,
    val color: Color
)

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
    var waveProgress by remember { mutableFloatStateOf(0f) }
    var lives by remember { mutableIntStateOf(3) }
    var weaponLevel by remember { mutableIntStateOf(1) }
    var hasShield by remember { mutableStateOf(false) }
    var overdriveSec by remember { mutableFloatStateOf(0f) }
    var localBest by remember(bestScore) { mutableIntStateOf(bestScore) }

    var shipX by remember { mutableFloatStateOf(0.5f) }
    var shipY by remember { mutableFloatStateOf(0.84f) }
    var shipBank by remember { mutableFloatStateOf(0f) }
    var invulnSec by remember { mutableFloatStateOf(0f) }
    var shakeSec by remember { mutableFloatStateOf(0f) }
    var animTime by remember { mutableFloatStateOf(0f) }
    var waveBannerUntilMs by remember { mutableLongStateOf(0L) }
    var clockNowMs by remember { mutableLongStateOf(0L) }
    var arenaWidthPx by remember { mutableFloatStateOf(1f) }
    var arenaHeightPx by remember { mutableFloatStateOf(1f) }

    var bullets by remember { mutableStateOf<List<SpaceBullet>>(emptyList()) }
    var enemies by remember { mutableStateOf<List<SpaceEnemy>>(emptyList()) }
    var capsules by remember { mutableStateOf<List<SpaceCapsule>>(emptyList()) }
    var sparks by remember { mutableStateOf<List<SpaceSpark>>(emptyList()) }
    var shockwaves by remember { mutableStateOf<List<ExplosionShockwave>>(emptyList()) }
    var callouts by remember { mutableStateOf<List<SpaceCallout>>(emptyList()) }

    var stars by remember {
        mutableStateOf(
            List(54) { idx ->
                val depth = when (idx % 3) {
                    0 -> 0.06f + Random.nextFloat() * 0.06f
                    1 -> 0.14f + Random.nextFloat() * 0.10f
                    else -> 0.28f + Random.nextFloat() * 0.16f
                }
                val tint = when {
                    idx % 7 == 0 -> AccentCyan
                    idx % 11 == 0 -> AccentAmber
                    else -> Color(0xFFE2E8F0)
                }
                StarFieldDot(
                    x = Random.nextFloat(),
                    y = Random.nextFloat(),
                    speed = depth,
                    sizePx = if (depth > 0.25f) 3.2f else if (depth > 0.12f) 2.2f else 1.4f,
                    alpha = (depth * 2.2f).coerceIn(0.18f, 0.78f),
                    tint = tint
                )
            }
        )
    }

    var nebulas by remember {
        mutableStateOf(
            listOf(
                NebulaCloud(0.22f, 0.24f, 0.44f, 0.018f, Color(0xFF0EA5E9).copy(alpha = 0.13f)),
                NebulaCloud(0.78f, 0.56f, 0.48f, 0.014f, Color(0xFF8B5CF6).copy(alpha = 0.12f)),
                NebulaCloud(0.45f, 0.85f, 0.40f, 0.022f, Color(0xFF14B8A6).copy(alpha = 0.09f))
            )
        )
    }

    var gameOverAtMs by remember { mutableLongStateOf(0L) }

    val currentGameState by rememberUpdatedState(gameState)
    val currentHapticEnabled by rememberUpdatedState(hapticEnabled)

    fun startFreshGame() {
        score = 0
        wave = 1
        waveProgress = 0f
        lives = 3
        weaponLevel = 1
        hasShield = false
        overdriveSec = 0f
        shipX = 0.5f
        shipY = 0.84f
        shipBank = 0f
        invulnSec = 0.9f
        shakeSec = 0f
        bullets = emptyList()
        enemies = emptyList()
        capsules = emptyList()
        sparks = emptyList()
        shockwaves = emptyList()
        callouts = emptyList()
        waveBannerUntilMs = SystemClock.elapsedRealtime() + 1400L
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

    // Subtle idle cosmic drift even before game starts so background feels alive on entry
    LaunchedEffect(gameState) {
        if (gameState == SpaceState.RUNNING) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        while (gameState != SpaceState.RUNNING) {
            val nowNanos = withFrameNanos { it }
            val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
            lastNanos = nowNanos
            animTime += dt
            stars = stars.map { st ->
                val ny = st.y + st.speed * 0.45f * dt
                if (ny > 1.02f) st.copy(y = -0.02f, x = Random.nextFloat()) else st.copy(y = ny)
            }
            nebulas = nebulas.map { nb ->
                val ny = nb.y + nb.speed * 0.5f * dt
                if (ny > 1.35f) nb.copy(y = -0.35f, x = Random.nextFloat() * 0.7f + 0.15f) else nb.copy(y = ny)
            }
        }
    }

    LaunchedEffect(gameState) {
        if (gameState != SpaceState.RUNNING) return@LaunchedEffect
        var lastNanos = withFrameNanos { it }
        var fireCooldown = 0f
        var spawnCooldown = 0.35f
        var waveKills = 0
        var bossSpawnedForWave = 0

        while (gameState == SpaceState.RUNNING) {
            val nowNanos = withFrameNanos { it }
            val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.036f)
            lastNanos = nowNanos
            animTime += dt
            clockNowMs = SystemClock.elapsedRealtime()

            if (invulnSec > 0f) invulnSec = (invulnSec - dt).coerceAtLeast(0f)
            if (overdriveSec > 0f) overdriveSec = (overdriveSec - dt).coerceAtLeast(0f)
            if (shakeSec > 0f) shakeSec = (shakeSec - dt).coerceAtLeast(0f)
            shipBank *= (1f - (dt * 11f).coerceAtMost(0.9f))

            val starSpeedScale = if (overdriveSec > 0f) 1.65f else 1f + (wave * 0.04f).coerceAtMost(0.6f)
            stars = stars.map { st ->
                val ny = st.y + st.speed * starSpeedScale * dt
                if (ny > 1.02f) st.copy(y = -0.02f, x = Random.nextFloat()) else st.copy(y = ny)
            }
            nebulas = nebulas.map { nb ->
                val ny = nb.y + nb.speed * starSpeedScale * dt
                if (ny > 1.35f) nb.copy(y = -0.35f, x = Random.nextFloat() * 0.7f + 0.15f) else nb.copy(y = ny)
            }

            // Auto-fire neon ion bolts (4 weapon tiers + overdrive rapid pulse)
            fireCooldown -= dt
            val newBullets = bullets.toMutableList()
            if (fireCooldown <= 0f) {
                val baseInterval = when (weaponLevel) {
                    1 -> 0.175f
                    2 -> 0.155f
                    3 -> 0.138f
                    else -> 0.125f
                }
                fireCooldown = if (overdriveSec > 0f) baseInterval * 0.62f else baseInterval
                val boltColor = if (overdriveSec > 0f) AccentAmber else AccentCyan
                when (weaponLevel) {
                    1 -> {
                        newBullets += SpaceBullet(shipX - 0.017f, shipY - 0.038f, 0f, -1.35f, color = boltColor)
                        newBullets += SpaceBullet(shipX + 0.017f, shipY - 0.038f, 0f, -1.35f, color = boltColor)
                    }
                    2 -> {
                        newBullets += SpaceBullet(shipX, shipY - 0.046f, 0f, -1.42f, color = AccentSky)
                        newBullets += SpaceBullet(shipX - 0.024f, shipY - 0.032f, -0.14f, -1.36f, color = boltColor)
                        newBullets += SpaceBullet(shipX + 0.024f, shipY - 0.032f, 0.14f, -1.36f, color = boltColor)
                    }
                    3 -> {
                        newBullets += SpaceBullet(shipX - 0.013f, shipY - 0.045f, 0f, -1.46f, color = AccentSky)
                        newBullets += SpaceBullet(shipX + 0.013f, shipY - 0.045f, 0f, -1.46f, color = AccentSky)
                        newBullets += SpaceBullet(shipX - 0.030f, shipY - 0.030f, -0.22f, -1.38f, color = boltColor)
                        newBullets += SpaceBullet(shipX + 0.030f, shipY - 0.030f, 0.22f, -1.38f, color = boltColor)
                    }
                    else -> {
                        newBullets += SpaceBullet(shipX, shipY - 0.048f, 0f, -1.52f, color = AccentAmber)
                        newBullets += SpaceBullet(shipX - 0.020f, shipY - 0.040f, -0.10f, -1.46f, color = AccentSky)
                        newBullets += SpaceBullet(shipX + 0.020f, shipY - 0.040f, 0.10f, -1.46f, color = AccentSky)
                        newBullets += SpaceBullet(shipX - 0.034f, shipY - 0.026f, -0.30f, -1.38f, color = boltColor)
                        newBullets += SpaceBullet(shipX + 0.034f, shipY - 0.026f, 0.30f, -1.38f, color = boltColor)
                    }
                }
            }

            // Enemy spawning & boss waves
            val mutableEnemies = enemies.toMutableList()
            val hasActiveBoss = mutableEnemies.any { it.kind == EnemyKind.DREADNOUGHT }
            if (wave % 4 == 0 && bossSpawnedForWave < wave && !hasActiveBoss) {
                bossSpawnedForWave = wave
                val bossHp = 22 + wave * 4
                mutableEnemies += SpaceEnemy(
                    x = 0.5f,
                    y = -0.08f,
                    vx = 0.16f + (wave * 0.01f).coerceAtMost(0.10f),
                    vy = 0.14f,
                    phase = 0f,
                    hp = bossHp,
                    maxHp = bossHp,
                    kind = EnemyKind.DREADNOUGHT,
                    shotCooldown = 1.1f
                )
            }

            spawnCooldown -= dt
            if (spawnCooldown <= 0f && !hasActiveBoss) {
                spawnCooldown = (0.88f - wave * 0.048f).coerceAtLeast(0.28f)
                val roll = Random.nextFloat()
                val kind = when {
                    wave >= 2 && roll < (0.16f + wave * 0.015f).coerceAtMost(0.30f) -> EnemyKind.VANGUARD
                    roll < 0.58f -> EnemyKind.PHANTOM
                    else -> EnemyKind.INTERCEPTOR
                }
                val hp = when (kind) {
                    EnemyKind.INTERCEPTOR -> 1 + (wave / 5)
                    EnemyKind.PHANTOM -> 2 + (wave / 4)
                    EnemyKind.VANGUARD -> 5 + (wave / 2)
                    EnemyKind.DREADNOUGHT -> 24
                }
                val vy = when (kind) {
                    EnemyKind.INTERCEPTOR -> 0.32f + wave * 0.018f
                    EnemyKind.PHANTOM -> 0.24f + wave * 0.014f
                    EnemyKind.VANGUARD -> 0.15f + wave * 0.010f
                    EnemyKind.DREADNOUGHT -> 0.10f
                }.coerceAtMost(0.62f)
                val shootCd = when (kind) {
                    EnemyKind.INTERCEPTOR -> 99f
                    EnemyKind.PHANTOM -> if (wave >= 3) 1.45f else 99f
                    EnemyKind.VANGUARD -> 1.15f
                    EnemyKind.DREADNOUGHT -> 1.0f
                }
                mutableEnemies += SpaceEnemy(
                    x = Random.nextFloat() * 0.78f + 0.11f,
                    y = -0.05f,
                    vx = 0f,
                    vy = vy,
                    phase = Random.nextFloat() * 6.28f,
                    hp = hp,
                    maxHp = hp,
                    kind = kind,
                    shotCooldown = shootCd
                )
            }

            val movedBullets = newBullets.mapNotNull { b ->
                val nx = b.x + b.vx * dt
                val ny = b.y + b.vy * dt
                if (ny < -0.06f || ny > 1.06f || nx < -0.06f || nx > 1.06f) null
                else b.copy(x = nx, y = ny)
            }.toMutableList()

            val updatedEnemies = mutableListOf<SpaceEnemy>()
            for (en in mutableEnemies) {
                var nx = en.x
                var ny = en.y
                var nvx = en.vx
                val nPhase = en.phase + dt * 3.6f
                val nFlash = (en.hitFlash - dt * 8f).coerceAtLeast(0f)

                when (en.kind) {
                    EnemyKind.DREADNOUGHT -> {
                        if (ny < 0.19f) {
                            ny += en.vy * dt
                        } else {
                            nx += nvx * dt
                            if (nx < 0.16f) {
                                nx = 0.16f
                                nvx = abs(nvx)
                            } else if (nx > 0.84f) {
                                nx = 0.84f
                                nvx = -abs(nvx)
                            }
                        }
                    }
                    EnemyKind.PHANTOM -> {
                        ny += en.vy * dt
                        nx = (nx + sin(nPhase) * 0.28f * dt).coerceIn(0.08f, 0.92f)
                    }
                    else -> {
                        ny += en.vy * dt
                    }
                }

                if (ny > 1.08f) continue

                var cd = en.shotCooldown - dt
                if (cd <= 0f && ny in 0.08f..0.62f) {
                    when (en.kind) {
                        EnemyKind.PHANTOM -> {
                            cd = (1.9f - wave * 0.06f).coerceAtLeast(1.05f)
                            val dx = shipX - nx
                            val dy = shipY - ny
                            val dist = sqrt(dx * dx + dy * dy).coerceAtLeast(0.01f)
                            val speed = 0.42f + (wave * 0.015f).coerceAtMost(0.18f)
                            movedBullets += SpaceBullet(nx, ny + 0.025f, dx / dist * speed, dy / dist * speed, isEnemy = true, color = AccentViolet)
                        }
                        EnemyKind.VANGUARD -> {
                            cd = (1.85f - wave * 0.07f).coerceAtLeast(0.85f)
                            val speed = 0.44f + (wave * 0.015f).coerceAtMost(0.16f)
                            movedBullets += SpaceBullet(nx - 0.02f, ny + 0.03f, -0.08f, speed, isEnemy = true, color = AccentCoral)
                            movedBullets += SpaceBullet(nx + 0.02f, ny + 0.03f, 0.08f, speed, isEnemy = true, color = AccentCoral)
                        }
                        EnemyKind.DREADNOUGHT -> {
                            cd = (1.35f - wave * 0.04f).coerceAtLeast(0.75f)
                            val fan = listOf(-0.26f, -0.10f, 0.10f, 0.26f)
                            fan.forEach { vxOff ->
                                movedBullets += SpaceBullet(nx, ny + 0.045f, vxOff, 0.46f, isEnemy = true, color = AccentCoral)
                            }
                        }
                        EnemyKind.INTERCEPTOR -> Unit
                    }
                }
                updatedEnemies += en.copy(x = nx, y = ny, vx = nvx, phase = nPhase, shotCooldown = cd, hitFlash = nFlash)
            }

            val mutableSparks = sparks.mapNotNull { sp ->
                val nl = sp.life - dt * 2.4f
                if (nl <= 0f) null
                else sp.copy(x = sp.x + sp.vx * dt, y = sp.y + sp.vy * dt, vx = sp.vx * 0.96f, vy = sp.vy * 0.96f, life = nl)
            }.toMutableList()
            val mutableWaves = shockwaves.mapNotNull { sw ->
                val np = sw.progress + dt * 3.1f
                if (np >= 1f) null else sw.copy(progress = np)
            }.toMutableList()
            val mutableCallouts = callouts.mapNotNull { co ->
                val nl = co.life - dt * 1.15f
                if (nl <= 0f) null else co.copy(y = co.y - 0.06f * dt, life = nl)
            }.toMutableList()

            val mutableCapsules = capsules.mapNotNull { cap ->
                var cx = cap.x
                var cy = cap.y + 0.20f * dt
                // Gentle magnetic attraction when starfighter gets close
                val dx = shipX - cx
                val dy = shipY - cy
                val dist = sqrt(dx * dx + dy * dy)
                if (dist < 0.16f && dist > 0.001f) {
                    cx += (dx / dist) * 0.45f * dt
                    cy += (dy / dist) * 0.45f * dt
                }
                if (cy > 1.05f) null else cap.copy(x = cx, y = cy, pulse = cap.pulse + dt * 5f)
            }.toMutableList()

            // Player bullets vs enemies
            val remainingBullets = mutableListOf<SpaceBullet>()
            val killsRequiredForWave = 9 + wave * 3
            for (b in movedBullets) {
                if (b.isEnemy) {
                    remainingBullets += b
                    continue
                }
                var consumed = false
                for (ei in updatedEnemies.indices) {
                    val en = updatedEnemies[ei]
                    val hitW = when (en.kind) {
                        EnemyKind.DREADNOUGHT -> 0.095f
                        EnemyKind.VANGUARD -> 0.056f
                        else -> 0.042f
                    }
                    val hitH = when (en.kind) {
                        EnemyKind.DREADNOUGHT -> 0.065f
                        EnemyKind.VANGUARD -> 0.048f
                        else -> 0.040f
                    }
                    if (abs(b.x - en.x) < hitW && abs(b.y - en.y) < hitH) {
                        consumed = true
                        // Micro impact spark
                        repeat(2) {
                            mutableSparks += SpaceSpark(
                                x = b.x,
                                y = b.y,
                                vx = (Random.nextFloat() - 0.5f) * 0.35f,
                                vy = Random.nextFloat() * 0.25f,
                                life = 0.7f,
                                sizeScale = 0.7f,
                                color = AccentCyan
                            )
                        }
                        val nextHp = en.hp - 1
                        if (nextHp <= 0) {
                            val pts = when (en.kind) {
                                EnemyKind.INTERCEPTOR -> 25
                                EnemyKind.PHANTOM -> 40
                                EnemyKind.VANGUARD -> 90
                                EnemyKind.DREADNOUGHT -> 350
                            }
                            score += pts
                            waveKills += if (en.kind == EnemyKind.DREADNOUGHT) killsRequiredForWave else 1
                            if (score > localBest) {
                                localBest = score
                                onSaveBestScore(score)
                            }
                            val burstColor = when (en.kind) {
                                EnemyKind.INTERCEPTOR -> AccentCoral
                                EnemyKind.PHANTOM -> AccentViolet
                                EnemyKind.VANGUARD -> AccentAmber
                                EnemyKind.DREADNOUGHT -> AccentCyan
                            }
                            val sparkCount = if (en.kind == EnemyKind.DREADNOUGHT) 22 else 10
                            repeat(sparkCount) {
                                val ang = Random.nextFloat() * 6.283f
                                val spd = 0.18f + Random.nextFloat() * (if (en.kind == EnemyKind.DREADNOUGHT) 0.55f else 0.38f)
                                mutableSparks += SpaceSpark(
                                    x = en.x,
                                    y = en.y,
                                    vx = cos(ang) * spd,
                                    vy = sin(ang) * spd,
                                    life = 1f,
                                    sizeScale = if (en.kind == EnemyKind.DREADNOUGHT) 1.5f else 1.0f,
                                    color = if (it % 3 == 0) Color.White else burstColor
                                )
                            }
                            mutableWaves += ExplosionShockwave(
                                x = en.x,
                                y = en.y,
                                progress = 0f,
                                maxRadiusUnits = if (en.kind == EnemyKind.DREADNOUGHT) 14f else if (en.kind == EnemyKind.VANGUARD) 8.5f else 6f,
                                color = burstColor
                            )
                            if (en.kind == EnemyKind.DREADNOUGHT) {
                                shakeSec = 0.25f
                                mutableCallouts += SpaceCallout(en.x, en.y, "+$pts BOSS!", AccentAmber, 1.2f)
                                if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                mutableCapsules += SpaceCapsule((en.x - 0.04f).coerceIn(0.1f, 0.9f), en.y, CapsuleKind.WEAPON)
                                mutableCapsules += SpaceCapsule((en.x + 0.04f).coerceIn(0.1f, 0.9f), en.y, CapsuleKind.SHIELD)
                            } else {
                                if (en.kind == EnemyKind.VANGUARD) {
                                    mutableCallouts += SpaceCallout(en.x, en.y, "+$pts", AccentAmber, 0.85f)
                                }
                                val dropChance = if (en.kind == EnemyKind.VANGUARD) 0.36f else 0.11f
                                if (Random.nextFloat() < dropChance) {
                                    val cKind = when {
                                        lives < 3 && Random.nextFloat() < 0.20f -> CapsuleKind.REPAIR
                                        Random.nextFloat() < 0.45f -> CapsuleKind.WEAPON
                                        Random.nextFloat() < 0.72f -> CapsuleKind.OVERDRIVE
                                        else -> CapsuleKind.SHIELD
                                    }
                                    mutableCapsules += SpaceCapsule(en.x, en.y, cKind)
                                }
                            }
                            updatedEnemies.removeAt(ei)
                        } else {
                            updatedEnemies[ei] = en.copy(hp = nextHp, hitFlash = 1f)
                        }
                        break
                    }
                }
                if (!consumed) remainingBullets += b
            }

            // Advance wave cleanly
            waveProgress = (waveKills.toFloat() / killsRequiredForWave).coerceIn(0f, 1f)
            if (waveKills >= killsRequiredForWave) {
                wave++
                waveKills = 0
                waveProgress = 0f
                waveBannerUntilMs = clockNowMs + 1400L
            }

            // Collect powerups
            val remainingCapsules = mutableListOf<SpaceCapsule>()
            for (cap in mutableCapsules) {
                if (abs(cap.x - shipX) < 0.068f && abs(cap.y - shipY) < 0.068f) {
                    when (cap.kind) {
                        CapsuleKind.WEAPON -> {
                            if (weaponLevel < 4) {
                                weaponLevel++
                                mutableCallouts += SpaceCallout(shipX, shipY - 0.05f, "火力 LV.$weaponLevel!", AccentSky, 1f)
                            } else {
                                score += 120
                                mutableCallouts += SpaceCallout(shipX, shipY - 0.05f, "+120", AccentAmber, 0.9f)
                            }
                        }
                        CapsuleKind.SHIELD -> {
                            hasShield = true
                            mutableCallouts += SpaceCallout(shipX, shipY - 0.05f, "护盾展开!", AccentEmerald, 1f)
                        }
                        CapsuleKind.OVERDRIVE -> {
                            overdriveSec = 7.0f
                            mutableCallouts += SpaceCallout(shipX, shipY - 0.05f, "超载连射!", AccentAmber, 1.1f)
                        }
                        CapsuleKind.REPAIR -> {
                            lives = (lives + 1).coerceAtMost(3)
                            mutableCallouts += SpaceCallout(shipX, shipY - 0.05f, "装甲修复 +1", AccentEmerald, 1f)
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

            // Enemy collisions with starfighter
            var playerHit = false
            if (invulnSec <= 0f) {
                val bulletHitIdx = remainingBullets.indexOfFirst {
                    it.isEnemy && abs(it.x - shipX) < 0.032f && abs(it.y - shipY) < 0.032f
                }
                if (bulletHitIdx >= 0) {
                    remainingBullets.removeAt(bulletHitIdx)
                    playerHit = true
                } else {
                    val enemyHitIdx = updatedEnemies.indexOfFirst { en ->
                        val r = if (en.kind == EnemyKind.DREADNOUGHT) 0.075f else if (en.kind == EnemyKind.VANGUARD) 0.055f else 0.044f
                        abs(en.x - shipX) < r && abs(en.y - shipY) < r
                    }
                    if (enemyHitIdx >= 0) {
                        val hitEnemy = updatedEnemies[enemyHitIdx]
                        if (hitEnemy.kind != EnemyKind.DREADNOUGHT) {
                            updatedEnemies.removeAt(enemyHitIdx)
                        }
                        playerHit = true
                    }
                }
            }

            if (playerHit) {
                shakeSec = 0.22f
                mutableWaves += ExplosionShockwave(shipX, shipY, 0f, 8.5f, if (hasShield) AccentEmerald else AccentCoral)
                if (hasShield) {
                    hasShield = false
                    invulnSec = 1.15f
                    mutableCallouts += SpaceCallout(shipX, shipY - 0.05f, "护盾抵挡!", AccentEmerald, 0.9f)
                    if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } else {
                    lives--
                    weaponLevel = (weaponLevel - 1).coerceAtLeast(1)
                    overdriveSec = 0f
                    invulnSec = 1.6f
                    if (currentHapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (lives <= 0) {
                        bullets = remainingBullets
                        enemies = updatedEnemies
                        capsules = remainingCapsules
                        sparks = mutableSparks
                        shockwaves = mutableWaves
                        callouts = mutableCallouts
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
            shockwaves = mutableWaves
            callouts = mutableCallouts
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
                    .widthIn(max = 820.dp)
                    .padding(12.dp),
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF050814),
                border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.28f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(24.dp))
                        .onSizeChanged { sz ->
                            arenaWidthPx = sz.width.toFloat().coerceAtLeast(1f)
                            arenaHeightPx = sz.height.toFloat().coerceAtLeast(1f)
                        }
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
                                        shipY = (shipY + dy).coerceIn(0.24f, 0.92f)
                                        shipBank = (shipBank + dx * 18f).coerceIn(-0.42f, 0.42f)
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
                        val w = size.width
                        val h = size.height
                        val u = minOf(w, h) * 0.01f
                        val shakeX = if (shakeSec > 0f) (Random.nextFloat() - 0.5f) * 1.4f * u else 0f
                        val shakeY = if (shakeSec > 0f) (Random.nextFloat() - 0.5f) * 1.4f * u else 0f

                        // Deep cosmic backdrop gradient
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFF040712), Color(0xFF0A1124), Color(0xFF060B18))
                            )
                        )

                        // Dynamic drifting soft nebula clouds
                        nebulas.forEach { nb ->
                            val center = Offset(nb.x * w, nb.y * h)
                            val radius = nb.radiusRatio * maxOf(w, h)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(nb.color, nb.color.copy(alpha = 0.03f), Color.Transparent),
                                    center = center,
                                    radius = radius
                                ),
                                radius = radius,
                                center = center
                            )
                        }

                        // Multi-layer parallax starfield
                        stars.forEach { st ->
                            val sx = st.x * w
                            val sy = st.y * h
                            if (st.speed > 0.25f) {
                                // Fast near stars have sleek subtle motion trail
                                drawLine(
                                    color = st.tint.copy(alpha = st.alpha),
                                    start = Offset(sx, sy),
                                    end = Offset(sx, sy + st.sizePx * (if (overdriveSec > 0f) 4.2f else 2.4f)),
                                    strokeWidth = st.sizePx * 0.7f,
                                    cap = StrokeCap.Round
                                )
                            } else {
                                drawCircle(
                                    color = st.tint.copy(alpha = st.alpha),
                                    radius = st.sizePx * 0.55f,
                                    center = Offset(sx, sy)
                                )
                            }
                        }

                        withTransform({
                            translate(left = shakeX, top = shakeY)
                        }) {
                            // Sci-fi glowing capsules
                            capsules.forEach { cap ->
                                drawSciFiCapsule(cap.x * w, cap.y * h, u, cap, animTime)
                            }

                            // Laser & plasma projectiles with soft outer bloom
                            bullets.forEach { b ->
                                val bx = b.x * w
                                val by = b.y * h
                                if (b.isEnemy) {
                                    drawCircle(
                                        color = b.color.copy(alpha = 0.30f),
                                        radius = 2.4f * u,
                                        center = Offset(bx, by)
                                    )
                                    drawCircle(
                                        color = b.color,
                                        radius = 1.3f * u,
                                        center = Offset(bx, by)
                                    )
                                    drawCircle(
                                        color = Color.White,
                                        radius = 0.55f * u,
                                        center = Offset(bx, by)
                                    )
                                } else {
                                    val angleDeg = Math.toDegrees(atan2(b.vy.toDouble(), b.vx.toDouble())).toFloat() + 90f
                                    withTransform({ rotate(angleDeg, Offset(bx, by)) }) {
                                        drawRoundRect(
                                            color = b.color.copy(alpha = 0.32f),
                                            topLeft = Offset(bx - 1.0f * u, by - 3.0f * u),
                                            size = Size(2.0f * u, 6.0f * u),
                                            cornerRadius = CornerRadius(u, u)
                                        )
                                        drawRoundRect(
                                            color = b.color,
                                            topLeft = Offset(bx - 0.55f * u, by - 2.4f * u),
                                            size = Size(1.1f * u, 4.8f * u),
                                            cornerRadius = CornerRadius(u, u)
                                        )
                                        drawRoundRect(
                                            color = Color.White,
                                            topLeft = Offset(bx - 0.25f * u, by - 1.8f * u),
                                            size = Size(0.5f * u, 3.2f * u),
                                            cornerRadius = CornerRadius(u, u)
                                        )
                                    }
                                }
                            }

                            // Vector sci-fi enemy ships
                            enemies.forEach { en ->
                                drawModernEnemyShip(en.x * w, en.y * h, u, en, animTime)
                            }

                            // Expanding shockwaves & particle sparks
                            shockwaves.forEach { sw ->
                                val rad = (1f + sw.progress * sw.maxRadiusUnits) * u
                                val alpha = (1f - sw.progress).coerceIn(0f, 1f)
                                drawCircle(
                                    color = sw.color.copy(alpha = alpha * 0.72f),
                                    radius = rad,
                                    center = Offset(sw.x * w, sw.y * h),
                                    style = Stroke(width = (1.1f * u * alpha).coerceAtLeast(1.5f))
                                )
                                if (sw.progress < 0.35f) {
                                    val flashAlpha = (1f - sw.progress / 0.35f) * 0.55f
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            listOf(Color.White.copy(alpha = flashAlpha), Color.Transparent),
                                            center = Offset(sw.x * w, sw.y * h),
                                            radius = rad * 0.9f
                                        ),
                                        radius = rad * 0.9f,
                                        center = Offset(sw.x * w, sw.y * h)
                                    )
                                }
                            }

                            sparks.forEach { sp ->
                                val sx = sp.x * w
                                val sy = sp.y * h
                                val alpha = sp.life.coerceIn(0f, 1f)
                                drawCircle(
                                    color = sp.color.copy(alpha = alpha * 0.45f),
                                    radius = 1.4f * u * sp.sizeScale * sp.life,
                                    center = Offset(sx, sy)
                                )
                                drawLine(
                                    color = sp.color.copy(alpha = alpha),
                                    start = Offset(sx, sy),
                                    end = Offset(sx - sp.vx * 0.04f * w, sy - sp.vy * 0.04f * h),
                                    strokeWidth = (0.8f * u * sp.sizeScale).coerceAtLeast(2f),
                                    cap = StrokeCap.Round
                                )
                            }

                            // Player vector starfighter with sleek banking tilt & thruster glow
                            val visibleShip = invulnSec <= 0f || ((invulnSec * 14f).toInt() % 2 == 0)
                            if (visibleShip) {
                                drawModernStarfighter(
                                    cx = shipX * w,
                                    cy = shipY * h,
                                    u = u,
                                    bank = shipBank,
                                    weaponLevel = weaponLevel,
                                    hasShield = hasShield,
                                    overdrive = overdriveSec > 0f,
                                    animTime = animTime
                                )
                            }
                        }
                    }

                    // Floating sci-fi combat callouts aligned to actual arena coordinates
                    callouts.forEach { co ->
                        Box(modifier = Modifier.fillMaxSize()) {
                            Text(
                                text = co.text,
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = co.color.copy(alpha = co.life.coerceIn(0f, 1f)),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .offset {
                                        IntOffset(
                                            x = (co.x * arenaWidthPx - 36.dp.toPx()).roundToInt(),
                                            y = (co.y * arenaHeightPx).roundToInt()
                                        )
                                    }
                            )
                        }
                    }

                    // Sleek atmospheric glassmorphic sci-fi HUD integrated cleanly at top
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFF040712).copy(alpha = 0.78f), Color.Transparent)
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        // Left cluster: Wave chip + Hull Armor pips + Weapon Tier bars
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = AccentCyan.copy(alpha = 0.14f),
                                    border = BorderStroke(0.8.dp, AccentCyan.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = "WAVE ${wave.toString().padStart(2, '0')}",
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AccentCyan,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }

                                // Segmented hull integrity bars
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    repeat(3) { idx ->
                                        val active = idx < lives
                                        Box(
                                            modifier = Modifier
                                                .width(14.dp)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(
                                                    if (active) AccentEmerald else Color(0xFF334155).copy(alpha = 0.55f)
                                                )
                                        )
                                    }
                                }
                            }

                            // Weapon tier gauge + Shield/Overdrive pills
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "MK.$weaponLevel",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AccentSky
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    repeat(4) { idx ->
                                        Box(
                                            modifier = Modifier
                                                .width(8.dp)
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(
                                                    if (idx < weaponLevel) AccentSky else Color(0xFF334155).copy(alpha = 0.45f)
                                                )
                                        )
                                    }
                                }
                                if (hasShield) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(AccentEmerald)
                                    )
                                    Text(
                                        text = "SHIELD",
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AccentEmerald
                                    )
                                }
                                if (overdriveSec > 0f) {
                                    Text(
                                        text = "⚡${overdriveSec.roundToInt()}s",
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AccentAmber
                                    )
                                }
                            }
                        }

                        // Right cluster: Score & Best readout + thin wave progress bar
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = score.toString().padStart(6, '0'),
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF8FAFC),
                                modifier = Modifier.testTag("space_score_text")
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "BEST ${localBest.toString().padStart(6, '0')}",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(72.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color(0xFF1E293B))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(waveProgress.coerceIn(0.05f, 1f))
                                        .height(3.dp)
                                        .background(AccentCyan)
                                )
                            }
                        }
                    }

                    // Subtle Wave Arrival Banner
                    AnimatedVisibility(
                        visible = gameState == SpaceState.RUNNING && clockNowMs < waveBannerUntilMs,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 68.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF0F172A).copy(alpha = 0.78f),
                            border = BorderStroke(0.8.dp, if (wave % 4 == 0) AccentCoral else AccentCyan.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = if (wave % 4 == 0) "警告 · 第 $wave 波无畏母舰来袭" else "SECTOR WAVE $wave",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (wave % 4 == 0) AccentCoral else AccentCyan,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                            )
                        }
                    }

                    if (gameState != SpaceState.RUNNING) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp),
                            shape = RoundedCornerShape(22.dp),
                            color = Color(0xFF0D1528).copy(alpha = 0.90f),
                            border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.42f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 26.dp, vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = when (gameState) {
                                        SpaceState.READY -> "STARFIGHTER · 轻触启航"
                                        SpaceState.PAUSED -> "战术暂停 · 轻触恢复"
                                        SpaceState.GAME_OVER -> "机体损毁 · 本局 $score 分"
                                        SpaceState.RUNNING -> ""
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF8FAFC)
                                )
                                Text(
                                    text = if (gameState == SpaceState.GAME_OVER) {
                                        "轻触屏幕任意位置再次出击"
                                    } else {
                                        "单指拖动全向闪避 · 自动连发 · 拾取升级/护盾/超载"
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

private fun DrawScope.drawModernStarfighter(
    cx: Float,
    cy: Float,
    u: Float,
    bank: Float,
    weaponLevel: Int,
    hasShield: Boolean,
    overdrive: Boolean,
    animTime: Float
) {
    val pulse = 0.85f + 0.15f * sin(animTime * 16f)

    // Energy shield halo
    if (hasShield) {
        val shieldRadius = 6.2f * u
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, AccentEmerald.copy(alpha = 0.18f), AccentEmerald.copy(alpha = 0.42f)),
                center = Offset(cx, cy),
                radius = shieldRadius
            ),
            radius = shieldRadius,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = AccentEmerald.copy(alpha = 0.72f),
            radius = shieldRadius,
            center = Offset(cx, cy),
            style = Stroke(width = 0.45f * u)
        )
    }

    if (overdrive) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(AccentAmber.copy(alpha = 0.25f), Color.Transparent),
                center = Offset(cx, cy),
                radius = 6.8f * u
            ),
            radius = 6.8f * u,
            center = Offset(cx, cy)
        )
    }

    withTransform({
        scale(scaleX = (1f - abs(bank) * 0.45f).coerceAtLeast(0.75f), scaleY = 1f, pivot = Offset(cx, cy))
        rotate(degrees = bank * 26f, pivot = Offset(cx, cy))
    }) {
        // Twin plasma thruster plumes
        val flameLen = (3.4f + (if (overdrive) 1.4f else 0f)) * u * pulse
        val flameColor = if (overdrive) AccentAmber else AccentCyan
        listOf(-1.15f * u, 1.15f * u).forEach { ox ->
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, flameColor.copy(alpha = 0.7f), Color.Transparent),
                    center = Offset(cx + ox, cy + 3.0f * u),
                    radius = flameLen
                ),
                radius = flameLen,
                center = Offset(cx + ox, cy + 3.0f * u)
            )
        }

        // Swept main wings (clean sci-fi vector silhouette)
        val wingColor = if (weaponLevel >= 4) AccentAmber else AccentSky
        val wingPath = Path().apply {
            moveTo(cx, cy - 3.6f * u)
            lineTo(cx + 4.8f * u, cy + 2.4f * u)
            lineTo(cx + 2.0f * u, cy + 2.8f * u)
            lineTo(cx, cy + 1.9f * u)
            lineTo(cx - 2.0f * u, cy + 2.8f * u)
            lineTo(cx - 4.8f * u, cy + 2.4f * u)
            close()
        }
        drawPath(
            path = wingPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFE2E8F0), wingColor, Color(0xFF0369A1)),
                startY = cy - 4f * u,
                endY = cy + 3f * u
            )
        )
        drawPath(
            path = wingPath,
            color = Color.White.copy(alpha = 0.42f),
            style = Stroke(width = 0.25f * u)
        )

        // Wingtip laser pods
        drawRoundRect(
            color = AccentCyan,
            topLeft = Offset(cx - 4.7f * u, cy + 0.3f * u),
            size = Size(0.75f * u, 2.2f * u),
            cornerRadius = CornerRadius(u, u)
        )
        drawRoundRect(
            color = AccentCyan,
            topLeft = Offset(cx + 3.95f * u, cy + 0.3f * u),
            size = Size(0.75f * u, 2.2f * u),
            cornerRadius = CornerRadius(u, u)
        )

        // Sleek central titanium fuselage
        val hullPath = Path().apply {
            moveTo(cx, cy - 4.9f * u)
            lineTo(cx + 1.5f * u, cy + 0.8f * u)
            lineTo(cx + 0.9f * u, cy + 3.1f * u)
            lineTo(cx - 0.9f * u, cy + 3.1f * u)
            lineTo(cx - 1.5f * u, cy + 0.8f * u)
            close()
        }
        drawPath(path = hullPath, color = Color(0xFFF8FAFC))

        // Glowing glass cockpit canopy
        val canopyPath = Path().apply {
            moveTo(cx, cy - 2.9f * u)
            lineTo(cx + 0.72f * u, cy - 0.5f * u)
            lineTo(cx, cy + 0.6f * u)
            lineTo(cx - 0.72f * u, cy - 0.5f * u)
            close()
        }
        drawPath(
            path = canopyPath,
            brush = Brush.verticalGradient(listOf(Color(0xFF67E8F9), Color(0xFF0284C7)))
        )
    }
}

private fun DrawScope.drawModernEnemyShip(
    cx: Float,
    cy: Float,
    u: Float,
    en: SpaceEnemy,
    animTime: Float
) {
    val flash = en.hitFlash > 0.1f

    when (en.kind) {
        EnemyKind.INTERCEPTOR -> {
            val primary = if (flash) Color.White else AccentCoral
            val secondary = if (flash) Color.White else Color(0xFFBE123C)
            val path = Path().apply {
                moveTo(cx, cy + 2.8f * u)
                lineTo(cx + 3.0f * u, cy - 1.8f * u)
                lineTo(cx + 0.9f * u, cy - 1.1f * u)
                lineTo(cx, cy - 2.3f * u)
                lineTo(cx - 0.9f * u, cy - 1.1f * u)
                lineTo(cx - 3.0f * u, cy - 1.8f * u)
                close()
            }
            drawPath(path, brush = Brush.verticalGradient(listOf(secondary, primary), cy - 2.4f * u, cy + 2.8f * u))
            drawCircle(AccentAmber, radius = 0.65f * u, center = Offset(cx, cy - 0.2f * u))
        }

        EnemyKind.PHANTOM -> {
            val primary = if (flash) Color.White else AccentViolet
            val dark = if (flash) Color.White else Color(0xFF5B21B6)
            val path = Path().apply {
                moveTo(cx, cy + 2.9f * u)
                lineTo(cx + 3.7f * u, cy - 0.4f * u)
                lineTo(cx + 2.0f * u, cy - 2.5f * u)
                lineTo(cx, cy - 0.9f * u)
                lineTo(cx - 2.0f * u, cy - 2.5f * u)
                lineTo(cx - 3.7f * u, cy - 0.4f * u)
                close()
            }
            drawPath(path, brush = Brush.verticalGradient(listOf(dark, primary), cy - 2.5f * u, cy + 2.9f * u))
            drawCircle(AccentCyan, radius = 0.8f * u, center = Offset(cx, cy + 0.4f * u))
        }

        EnemyKind.VANGUARD -> {
            val primary = if (flash) Color.White else AccentAmber
            val hull = if (flash) Color.White else Color(0xFFB45309)
            val path = Path().apply {
                moveTo(cx, cy + 3.5f * u)
                lineTo(cx + 2.2f * u, cy + 2.1f * u)
                lineTo(cx + 4.8f * u, cy + 0.2f * u)
                lineTo(cx + 3.8f * u, cy - 2.8f * u)
                lineTo(cx - 3.8f * u, cy - 2.8f * u)
                lineTo(cx - 4.8f * u, cy + 0.2f * u)
                lineTo(cx - 2.2f * u, cy + 2.1f * u)
                close()
            }
            drawPath(path, brush = Brush.verticalGradient(listOf(hull, primary), cy - 2.8f * u, cy + 3.5f * u))
            drawCircle(AccentCoral, radius = 1.15f * u, center = Offset(cx, cy + 0.3f * u))
            drawHpArcOrBar(cx, cy - 4.2f * u, 7.6f * u, u, en.hp, en.maxHp, AccentAmber)
        }

        EnemyKind.DREADNOUGHT -> {
            val primary = if (flash) Color.White else Color(0xFF0EA5E9)
            val dark = if (flash) Color.White else Color(0xFF1E3A8A)
            val pulse = 0.8f + 0.2f * sin(animTime * 8f)
            val path = Path().apply {
                moveTo(cx, cy + 4.6f * u)
                lineTo(cx + 3.8f * u, cy + 2.5f * u)
                lineTo(cx + 8.6f * u, cy + 0.4f * u)
                lineTo(cx + 6.8f * u, cy - 3.5f * u)
                lineTo(cx + 2.4f * u, cy - 4.2f * u)
                lineTo(cx - 2.4f * u, cy - 4.2f * u)
                lineTo(cx - 6.8f * u, cy - 3.5f * u)
                lineTo(cx - 8.6f * u, cy + 0.4f * u)
                lineTo(cx - 3.8f * u, cy + 2.5f * u)
                close()
            }
            drawPath(path, brush = Brush.verticalGradient(listOf(dark, primary), cy - 4.2f * u, cy + 4.6f * u))
            drawPath(path, color = AccentCyan.copy(alpha = 0.7f), style = Stroke(width = 0.35f * u))
            drawCircle(AccentCoral.copy(alpha = 0.35f * pulse), radius = 3.0f * u, center = Offset(cx, cy + 0.4f * u))
            drawCircle(AccentCoral, radius = 1.6f * u, center = Offset(cx, cy + 0.4f * u))
            drawCircle(Color.White, radius = 0.7f * u, center = Offset(cx, cy + 0.4f * u))
            drawHpArcOrBar(cx, cy - 5.6f * u, 14f * u, u, en.hp, en.maxHp, AccentCoral)
        }
    }
}

private fun DrawScope.drawHpArcOrBar(
    cx: Float,
    y: Float,
    barW: Float,
    u: Float,
    hp: Int,
    maxHp: Int,
    fillColor: Color
) {
    val ratio = (hp.toFloat() / maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
    drawRoundRect(
        color = Color(0xFF0F172A).copy(alpha = 0.85f),
        topLeft = Offset(cx - barW * 0.5f, y),
        size = Size(barW, 1.0f * u),
        cornerRadius = CornerRadius(u, u)
    )
    drawRoundRect(
        color = fillColor,
        topLeft = Offset(cx - barW * 0.5f, y),
        size = Size(barW * ratio, 1.0f * u),
        cornerRadius = CornerRadius(u, u)
    )
}

private fun DrawScope.drawSciFiCapsule(
    cx: Float,
    cy: Float,
    u: Float,
    cap: SpaceCapsule,
    animTime: Float
) {
    val color = when (cap.kind) {
        CapsuleKind.WEAPON -> AccentSky
        CapsuleKind.SHIELD -> AccentEmerald
        CapsuleKind.OVERDRIVE -> AccentAmber
        CapsuleKind.REPAIR -> AccentCoral
    }
    val halo = (3.4f + 0.6f * sin(animTime * 8f + cap.pulse)) * u
    drawCircle(
        brush = Brush.radialGradient(
            listOf(color.copy(alpha = 0.42f), Color.Transparent),
            center = Offset(cx, cy),
            radius = halo
        ),
        radius = halo,
        center = Offset(cx, cy)
    )
    // Diamond beacon body
    val r = 2.2f * u
    val diamond = Path().apply {
        moveTo(cx, cy - r)
        lineTo(cx + r, cy)
        lineTo(cx, cy + r)
        lineTo(cx - r, cy)
        close()
    }
    drawPath(diamond, color = Color(0xFF0F172A))
    drawPath(diamond, color = color, style = Stroke(width = 0.45f * u))
    drawCircle(color, radius = 0.85f * u, center = Offset(cx, cy))
}
