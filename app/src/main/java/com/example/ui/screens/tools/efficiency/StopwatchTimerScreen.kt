package com.example.ui.screens.tools.efficiency

import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.SoundAlertHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale

private enum class TimerTabMode(val label: String) {
    STOPWATCH("计圈秒表"),
    MULTI_TIMER("多路倒计时")
}

private data class StopwatchLap(
    val number: Int,
    val splitMs: Long,
    val totalMs: Long
)

private data class MultiCountdownItem(
    val id: Int,
    val label: String,
    val totalMs: Long,
    val remainingMs: Long,
    val isRunning: Boolean,
    val endElapsedMs: Long = 0L
)

fun formatStopwatchMillis(millis: Long): String {
    val safe = millis.coerceAtLeast(0L)
    val totalSec = safe / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val centis = (safe % 1000L) / 10L
    return String.format(Locale.US, "%02d:%02d.%02d", mins, secs, centis)
}

fun formatCountdownSeconds(millis: Long): String {
    val totalSec = ((millis.coerceAtLeast(0L) + 999L) / 1000L)
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StopwatchTimerScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val playingResId by SoundAlertHelper.playingResId.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        onDispose { SoundAlertHelper.stop() }
    }

    var mode by remember { mutableStateOf(TimerTabMode.STOPWATCH) }

    // Stopwatch state
    var swRunning by remember { mutableStateOf(false) }
    var swAccumulatedMs by remember { mutableLongStateOf(0L) }
    var swDisplayMs by remember { mutableLongStateOf(0L) }
    var swStartElapsedRef by remember { mutableLongStateOf(0L) }
    val laps = remember { mutableStateListOf<StopwatchLap>() }

    LaunchedEffect(swRunning) {
        if (!swRunning) {
            swDisplayMs = swAccumulatedMs
            return@LaunchedEffect
        }
        swStartElapsedRef = SystemClock.elapsedRealtime()
        while (isActive && swRunning) {
            val nowMs = SystemClock.elapsedRealtime()
            swDisplayMs = swAccumulatedMs + (nowMs - swStartElapsedRef).coerceAtLeast(0L)
            delay(25L)
        }
    }

    // Multi countdown timers state
    var nextTimerId by remember { mutableIntStateOf(3) }
    val timers = remember {
        mutableStateListOf(
            MultiCountdownItem(1, "泡茶 / 咖啡", 3 * 60_000L, 3 * 60_000L, false),
            MultiCountdownItem(2, "煮面 / 面膜", 10 * 60_000L, 10 * 60_000L, false)
        )
    }

    val anyTimerRunning = timers.any { it.isRunning }

    DisposableEffect(swRunning, anyTimerRunning, view) {
        val prev = view.keepScreenOn
        if (swRunning || anyTimerRunning) view.keepScreenOn = true
        onDispose { view.keepScreenOn = prev }
    }

    LaunchedEffect(anyTimerRunning) {
        if (!anyTimerRunning) return@LaunchedEffect
        while (isActive) {
            delay(100L)
            val nowMs = SystemClock.elapsedRealtime()

            var anyJustFinished = false
            for (i in timers.indices) {
                val item = timers[i]
                if (item.isRunning) {
                    val nextRem = (item.endElapsedMs - nowMs).coerceAtLeast(0L)
                    if (nextRem == 0L) {
                        timers[i] = item.copy(remainingMs = 0L, isRunning = false, endElapsedMs = 0L)
                        anyJustFinished = true
                    } else {
                        timers[i] = item.copy(remainingMs = nextRem)
                    }
                }
            }
            if (anyJustFinished) {
                SoundAlertHelper.play(context, R.raw.pomodoro_bell)
                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            if (timers.none { it.isRunning }) break
        }
    }

    val fastestLapSplit = if (laps.size >= 2) laps.minOf { it.splitMs } else null
    val slowestLapSplit = if (laps.size >= 2) laps.maxOf { it.splitMs } else null

    @Composable
    fun StopwatchPanel() {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)),
            shadowElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("精准毫秒秒表", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    text = formatStopwatchMillis(swDisplayMs),
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 46.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (swRunning) AccentCoral else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("stopwatch_display_text")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = {
                            if (swRunning) {
                                val currentTotal = swDisplayMs
                                val prevTotal = laps.firstOrNull()?.totalMs ?: 0L
                                val split = (currentTotal - prevTotal).coerceAtLeast(0L)
                                laps.add(0, StopwatchLap(laps.size + 1, split, currentTotal))
                            } else {
                                swAccumulatedMs = 0L
                                swDisplayMs = 0L
                                laps.clear()
                            }
                            if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        enabled = swRunning || swDisplayMs > 0L,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("stopwatch_lap_or_reset_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = if (swRunning) Icons.Rounded.Flag else Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (swRunning) "计圈" else "归零")
                    }

                    Button(
                        onClick = {
                            if (swRunning) {
                                val nowMs = SystemClock.elapsedRealtime()
                                swAccumulatedMs += (nowMs - swStartElapsedRef).coerceAtLeast(0L)
                                swDisplayMs = swAccumulatedMs
                                swRunning = false
                            } else {
                                swRunning = true
                            }
                            if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (swRunning) AccentCoral else BrandIndigo
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("stopwatch_toggle_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = if (swRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (swRunning) "暂停" else if (swDisplayMs > 0L) "继续" else "开始")
                    }
                }
            }
        }
    }

    @Composable
    fun LapsCard() {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("分圈记录 (${laps.size})", style = MaterialTheme.typography.titleMedium)
                if (laps.isEmpty()) {
                    Text(
                        text = "开始计时后点击“计圈”，可记录每次分段成绩",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    laps.forEach { lap ->
                        val badgeText = when (lap.splitMs) {
                            fastestLapSplit -> "最快"
                            slowestLapSplit -> "最慢"
                            else -> null
                        }
                        val badgeColor = when (badgeText) {
                            "最快" -> AccentEmerald
                            "最慢" -> AccentCoral
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "#${lap.number}",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (badgeText != null) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = badgeColor.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = badgeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = badgeColor,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "+${formatStopwatchMillis(lap.splitMs)}",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.bodyMedium,
                                color = badgeColor,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = formatStopwatchMillis(lap.totalMs),
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun MultiTimersPanel() {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (playingResId != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = AccentCoral.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AccentCoral.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("倒计时时间到！", style = MaterialTheme.typography.titleMedium, color = AccentCoral)
                        FilledTonalButton(onClick = { SoundAlertHelper.stop() }) {
                            Icon(Icons.Rounded.VolumeOff, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("静音")
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("快捷添加倒计时", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            1 to "1分钟",
                            3 to "3分钟",
                            5 to "5分钟",
                            10 to "10分钟",
                            15 to "15分钟",
                            30 to "30分钟"
                        ).forEach { (mins, label) ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    val ms = mins * 60_000L
                                    timers.add(
                                        MultiCountdownItem(
                                            id = nextTimerId++,
                                            label = "${mins}分钟计时",
                                            totalMs = ms,
                                            remainingMs = ms,
                                            isRunning = true,
                                            endElapsedMs = SystemClock.elapsedRealtime() + ms
                                        )
                                    )
                                },
                                leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            timers.forEachIndexed { idx, timer ->
                val progress = if (timer.totalMs > 0L) {
                    (timer.remainingMs.toFloat() / timer.totalMs.toFloat()).coerceIn(0f, 1f)
                } else 0f
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (timer.remainingMs == 0L) AccentCoral.copy(alpha = 0.75f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(timer.label, style = MaterialTheme.typography.titleMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = formatCountdownSeconds(timer.remainingMs),
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (timer.remainingMs == 0L) AccentCoral else BrandIndigo
                                )
                                IconButton(onClick = { timers.removeAt(idx) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除")
                                }
                            }
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = if (timer.remainingMs == 0L) AccentCoral else AccentEmerald,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    timers[idx] = timer.copy(remainingMs = timer.totalMs, isRunning = false, endElapsedMs = 0L)
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("重置")
                            }
                            Button(
                                onClick = {
                                    val nowMs = SystemClock.elapsedRealtime()
                                    if (timer.isRunning) {
                                        val frozenRem = (timer.endElapsedMs - nowMs).coerceAtLeast(0L)
                                        timers[idx] = timer.copy(
                                            remainingMs = frozenRem,
                                            isRunning = false,
                                            endElapsedMs = 0L
                                        )
                                    } else {
                                        val resetIfDone = if (timer.remainingMs == 0L) timer.totalMs else timer.remainingMs
                                        timers[idx] = timer.copy(
                                            remainingMs = resetIfDone,
                                            isRunning = true,
                                            endElapsedMs = nowMs + resetIfDone
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(if (timer.isRunning) "暂停" else "开始")
                            }
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "秒表计时",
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
            val isLandscape = maxWidth > maxHeight && maxWidth >= 520.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (isLandscape) 960.dp else 580.dp)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TimerTabMode.entries.forEachIndexed { idx, option ->
                        SegmentedButton(
                            selected = mode == option,
                            onClick = { mode = option },
                            shape = SegmentedButtonDefaults.itemShape(idx, TimerTabMode.entries.size),
                            modifier = Modifier.testTag("timer_mode_${option.name.lowercase()}")
                        ) {
                            Text(option.label)
                        }
                    }
                }

                if (mode == TimerTabMode.STOPWATCH) {
                    if (isLandscape) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f)) { StopwatchPanel() }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState())
                            ) { LapsCard() }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StopwatchPanel()
                            LapsCard()
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        MultiTimersPanel()
                    }
                }
            }
        }
    }
}
