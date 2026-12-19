package com.example.ui.screens.tools.efficiency

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale
import kotlin.math.ceil

enum class BreathingProtocol(
    val title: String,
    val subtitle: String,
    val inhaleSec: Int,
    val holdFullSec: Int,
    val exhaleSec: Int,
    val holdEmptySec: Int
) {
    SLEEP_478("4-7-8 助眠", "吸4秒 · 屏7秒 · 呼8秒，快速平复焦虑促眠", 4, 7, 8, 0),
    BOX_4444("盒式专注", "4-4-4-4 均匀节律，提升注意力与冷静度", 4, 4, 4, 4),
    COHERENT_55("5-5 减压", "吸5秒 · 呼5秒，温和调整心率呼吸平衡", 5, 0, 5, 0)
}

private enum class VibrationIntensity(
    val label: String,
    val amplitude: Int,
    val durationScale: Float
) {
    GENTLE("轻柔", 130, 0.78f),
    STANDARD("标准", 210, 1.0f),
    STRONG("强劲", 255, 1.32f)
}

private enum class BreathPhase(val label: String) {
    READY("准备开始"),
    INHALE("慢慢吸气"),
    HOLD_FULL("屏住呼吸"),
    EXHALE("缓缓吐气"),
    HOLD_EMPTY("保持放松")
}

private fun resolveVibrator(context: Context): Vibrator? {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vm?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
}

private fun triggerBreathingVibration(
    context: Context,
    phase: BreathPhase,
    intensity: VibrationIntensity
): Boolean {
    val vibrator = resolveVibrator(context) ?: return false
    if (!vibrator.hasVibrator()) return false
    val amp = intensity.amplitude.coerceIn(1, 255)
    val scale = intensity.durationScale
    fun d(ms: Long) = (ms * scale).toLong().coerceAtLeast(35L)

    val (timings, amplitudes) = when (phase) {
        BreathPhase.INHALE -> longArrayOf(0L, d(140L), 80L, d(180L)) to intArrayOf(0, (amp * 0.8f).toInt().coerceAtLeast(1), 0, amp)
        BreathPhase.HOLD_FULL -> longArrayOf(0L, d(90L), 80L, d(90L)) to intArrayOf(0, amp, 0, amp)
        BreathPhase.EXHALE -> longArrayOf(0L, d(300L)) to intArrayOf(0, (amp * 0.9f).toInt().coerceAtLeast(1))
        BreathPhase.HOLD_EMPTY -> longArrayOf(0L, d(120L)) to intArrayOf(0, (amp * 0.75f).toInt().coerceAtLeast(1))
        BreathPhase.READY -> longArrayOf(0L, d(140L), 80L, d(180L)) to intArrayOf(0, amp, 0, amp)
    }

    return runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = if (vibrator.hasAmplitudeControl()) {
                VibrationEffect.createWaveform(timings, amplitudes, -1)
            } else {
                VibrationEffect.createWaveform(timings, -1)
            }
            vibrator.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(timings, -1)
        }
        true
    }.getOrDefault(false)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BreathingScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    var protocol by remember { mutableStateOf(BreathingProtocol.SLEEP_478) }
    var targetMinutes by remember { mutableIntStateOf(3) } // 0 = unlimited
    var hapticCue by remember { mutableStateOf(true) }
    var vibIntensity by remember { mutableStateOf(VibrationIntensity.STANDARD) }
    var isRunning by remember { mutableStateOf(false) }

    var phase by remember { mutableStateOf(BreathPhase.READY) }
    var phaseCountdownSec by remember { mutableIntStateOf(0) }
    var orbScale by remember { mutableFloatStateOf(0.58f) }
    var elapsedSessionSec by remember { mutableIntStateOf(0) }
    var completedCycles by remember { mutableIntStateOf(0) }

    DisposableEffect(isRunning, view) {
        val prev = view.keepScreenOn
        if (isRunning) view.keepScreenOn = true
        onDispose { view.keepScreenOn = prev }
    }

    LaunchedEffect(isRunning, protocol, targetMinutes, hapticCue, vibIntensity, hapticEnabled) {
        if (!isRunning) {
            phase = BreathPhase.READY
            orbScale = 0.58f
            phaseCountdownSec = 0
            return@LaunchedEffect
        }
        elapsedSessionSec = 0
        completedCycles = 0

        val steps = buildList {
            if (protocol.inhaleSec > 0) add(BreathPhase.INHALE to protocol.inhaleSec)
            if (protocol.holdFullSec > 0) add(BreathPhase.HOLD_FULL to protocol.holdFullSec)
            if (protocol.exhaleSec > 0) add(BreathPhase.EXHALE to protocol.exhaleSec)
            if (protocol.holdEmptySec > 0) add(BreathPhase.HOLD_EMPTY to protocol.holdEmptySec)
        }

        val sessionStartMs = SystemClock.elapsedRealtime()
        val goalMillis = if (targetMinutes > 0) targetMinutes * 60_000L else Long.MAX_VALUE

        while (isActive) {
            for ((stepPhase, durationSec) in steps) {
                if (!isActive) break
                phase = stepPhase
                if (hapticEnabled && hapticCue) {
                    val vibrated = triggerBreathingVibration(context, stepPhase, vibIntensity)
                    if (!vibrated) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                }
                val stepStartMs = SystemClock.elapsedRealtime()
                val durationMs = durationSec * 1000L
                while (isActive) {
                    val now = SystemClock.elapsedRealtime()
                    val totalElapsedMs = now - sessionStartMs
                    elapsedSessionSec = (totalElapsedMs / 1000L).toInt()
                    if (totalElapsedMs >= goalMillis) {
                        isRunning = false
                        break
                    }
                    val stepElapsedMs = now - stepStartMs
                    if (stepElapsedMs >= durationMs) break

                    val progress = (stepElapsedMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                    val remainingSec = ceil((durationMs - stepElapsedMs) / 1000.0).toInt().coerceAtLeast(1)
                    phaseCountdownSec = remainingSec

                    orbScale = when (stepPhase) {
                        BreathPhase.INHALE -> 0.56f + 0.40f * progress
                        BreathPhase.HOLD_FULL -> 0.96f
                        BreathPhase.EXHALE -> 0.96f - 0.40f * progress
                        BreathPhase.HOLD_EMPTY -> 0.56f
                        BreathPhase.READY -> 0.58f
                    }
                    delay(32L)
                }
                if (!isRunning || !isActive) break
            }
            if (isRunning && isActive) {
                completedCycles++
            } else {
                break
            }
        }
    }

    val phaseAccent = when (phase) {
        BreathPhase.READY -> BrandIndigo
        BreathPhase.INHALE -> AccentCyan
        BreathPhase.HOLD_FULL -> AccentViolet
        BreathPhase.EXHALE -> AccentEmerald
        BreathPhase.HOLD_EMPTY -> BrandIndigo
    }

    @Composable
    fun OrbCard(modifier: Modifier = Modifier) {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, phaseAccent.copy(alpha = 0.45f)),
            shadowElevation = 2.dp
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp)
                        .testTag("breathing_orb_canvas")
                ) {
                    val maxR = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    drawCircle(
                        color = phaseAccent.copy(alpha = 0.12f),
                        radius = maxR,
                        center = center
                    )
                    drawCircle(
                        color = phaseAccent.copy(alpha = 0.3f),
                        radius = maxR,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    drawCircle(
                        color = phaseAccent.copy(alpha = 0.28f),
                        radius = maxR * (orbScale + 0.06f).coerceAtMost(1f),
                        center = center
                    )
                    drawCircle(
                        color = phaseAccent.copy(alpha = 0.85f),
                        radius = maxR * orbScale,
                        center = center
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = phase.label,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.testTag("breathing_phase_text")
                    )
                    if (isRunning && phaseCountdownSec > 0) {
                        Text(
                            text = "${phaseCountdownSec}s",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun ControlsCard() {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("已完成 $completedCycles 个循环", style = MaterialTheme.typography.labelLarge, color = AccentEmerald)
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", elapsedSessionSec / 60, elapsedSessionSec % 60),
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text("呼吸节律方案", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BreathingProtocol.entries.forEach { item ->
                        FilterChip(
                            selected = protocol == item,
                            onClick = {
                                protocol = item
                                isRunning = false
                            },
                            label = { Text(item.title) }
                        )
                    }
                }
                Text(
                    text = protocol.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text("练习时长", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1 to "1分钟", 3 to "3分钟", 5 to "5分钟", 0 to "自由循环").forEach { (mins, label) ->
                        FilterChip(
                            selected = targetMinutes == mins,
                            onClick = { targetMinutes = mins },
                            label = { Text(label) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("吸呼切换震动提示（闭眼可用）", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = hapticCue, onCheckedChange = { hapticCue = it })
                }

                if (hapticCue) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            VibrationIntensity.entries.forEach { level ->
                                FilterChip(
                                    selected = vibIntensity == level,
                                    onClick = {
                                        vibIntensity = level
                                        if (hapticEnabled) {
                                            if (!triggerBreathingVibration(context, BreathPhase.HOLD_FULL, level)) {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                        }
                                    },
                                    label = { Text(level.label) }
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                if (!triggerBreathingVibration(context, BreathPhase.INHALE, vibIntensity)) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                            },
                            modifier = Modifier.testTag("breathing_test_vibrate_button")
                        ) {
                            Icon(Icons.Rounded.Vibration, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("试震")
                        }
                    }
                }

                Button(
                    onClick = { isRunning = !isRunning },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRunning) MaterialTheme.colorScheme.error else AccentEmerald
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("breathing_toggle_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isRunning) "结束本次呼吸引导" else "开始正念呼吸")
                }
            }
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "正念呼吸",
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
            val isLandscape = maxWidth > maxHeight && maxWidth >= 520.dp
            if (isLandscape) {
                val orbSize = (maxHeight - 24.dp).coerceIn(170.dp, 290.dp)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 940.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        OrbCard(
                            modifier = Modifier
                                .size(orbSize)
                                .aspectRatio(1f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        contentAlignment = Alignment.Center
                    ) {
                        ControlsCard()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 560.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OrbCard(
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .widthIn(max = 270.dp)
                            .aspectRatio(1f)
                    )
                    ControlsCard()
                }
            }
        }
    }
}
