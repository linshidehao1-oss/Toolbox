package com.example.ui.screens.tools.efficiency

import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.data.local.PomodoroRecordEntity
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.SoundAlertHelper
import kotlinx.coroutines.delay
import java.util.Calendar

private enum class FocusMode(val label: String, val defaultMinutes: Int) {
    FOCUS("专注", 25),
    SHORT_BREAK("短休", 5),
    LONG_BREAK("长休", 15)
}

@Composable
fun PomodoroScreen(
    records: List<PomodoroRecordEntity>,
    onRecordSession: (Int) -> Unit,
    onClearRecords: () -> Unit,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    var mode by rememberSaveable { mutableStateOf(FocusMode.FOCUS) }
    var customFocusMin by rememberSaveable { mutableIntStateOf(25) }
    var remainingSeconds by rememberSaveable { mutableIntStateOf(25 * 60) }
    var endElapsedMs by rememberSaveable { mutableLongStateOf(0L) }
    var isRunning by rememberSaveable { mutableStateOf(false) }
    var soundEnabled by rememberSaveable { mutableStateOf(true) }

    val activeMinutes = if (mode == FocusMode.FOCUS) customFocusMin else mode.defaultMinutes
    val totalSeconds = (activeMinutes * 60).coerceAtLeast(60)
    val progress by animateFloatAsState(
        targetValue = (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f),
        label = "pomodoro_ring"
    )

    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val context = LocalContext.current
    val currentSoundEnabled by rememberUpdatedState(soundEnabled)
    val playingResId by SoundAlertHelper.playingResId.collectAsStateWithLifecycle()
    val isBellPlaying = playingResId == R.raw.pomodoro_bell

    val todayStartMillis = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val todayMinutes = remember(records, todayStartMillis) {
        records.filter { it.completedAt >= todayStartMillis }.sumOf { it.minutes }
    }

    DisposableEffect(Unit) {
        onDispose {
            SoundAlertHelper.stop()
        }
    }

    DisposableEffect(isRunning, view) {
        val prev = view.keepScreenOn
        if (isRunning) view.keepScreenOn = true
        onDispose { view.keepScreenOn = prev }
    }

    LaunchedEffect(isRunning, mode) {
        if (!isRunning) return@LaunchedEffect
        val targetEndMs = if (endElapsedMs > 0L) {
            endElapsedMs
        } else {
            (SystemClock.elapsedRealtime() + remainingSeconds * 1000L).also { endElapsedMs = it }
        }
        while (isRunning && remainingSeconds > 0) {
            val remMs = (targetEndMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            remainingSeconds = ((remMs + 999L) / 1000L).toInt().coerceAtMost(totalSeconds)
            if (remMs == 0L) {
                isRunning = false
                endElapsedMs = 0L
                if (mode == FocusMode.FOCUS) {
                    onRecordSession(activeMinutes)
                }
                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                if (currentSoundEnabled) {
                    SoundAlertHelper.play(context, R.raw.pomodoro_bell)
                }
                break
            }
            delay(200L)
        }
    }

    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val timeString = "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
    val ringColor = if (mode == FocusMode.FOCUS) AccentCyan else AccentEmerald

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "番茄专注",
                isFavorite = isFavorite,
                hapticEnabled = hapticEnabled,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite,
                actions = {
                    IconButton(
                        onClick = {
                            if (isBellPlaying) {
                                SoundAlertHelper.stop()
                            } else {
                                SoundAlertHelper.play(context, R.raw.pomodoro_bell)
                            }
                        },
                        modifier = Modifier.testTag("pomodoro_preview_sound_button")
                    ) {
                        Icon(
                            imageVector = if (isBellPlaying) Icons.Rounded.Stop else Icons.Rounded.MusicNote,
                            contentDescription = if (isBellPlaying) "停止提示音" else "试听提示音"
                        )
                    }
                    IconButton(
                        onClick = {
                            soundEnabled = !soundEnabled
                            if (!soundEnabled && isBellPlaying) {
                                SoundAlertHelper.stop()
                            }
                        },
                        modifier = Modifier.testTag("pomodoro_sound_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = "完成提示音开关"
                        )
                    }
                    if (records.isNotEmpty()) {
                        IconButton(onClick = onClearRecords) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "清空专注记录")
                        }
                    }
                }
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
            val ringSize = if (isLandscape) {
                (maxHeight * 0.78f).coerceIn(150.dp, 250.dp)
            } else {
                (minOf(maxWidth, maxHeight) * 0.62f).coerceIn(180.dp, 250.dp)
            }
            val timerFontSize = if (ringSize < 190.dp) 40.sp else 52.sp

            val ringView: @Composable () -> Unit = {
                Box(
                    modifier = Modifier.size(ringSize),
                    contentAlignment = Alignment.Center
                ) {
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 16.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = timeString,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = timerFontSize,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("pomodoro_time_text")
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (remainingSeconds == 0) "本轮已完成！" else "${mode.label}中",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            val modeControls: @Composable () -> Unit = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        FocusMode.entries.forEach { item ->
                            val minsLabel = if (item == FocusMode.FOCUS) "$customFocusMin" else "${item.defaultMinutes}"
                            FilterChip(
                                selected = mode == item,
                                onClick = {
                                    SoundAlertHelper.stop()
                                    isRunning = false
                                    endElapsedMs = 0L
                                    mode = item
                                    remainingSeconds = (if (item == FocusMode.FOCUS) customFocusMin else item.defaultMinutes) * 60
                                },
                                label = { Text("${item.label} ${minsLabel}m") },
                                modifier = Modifier.testTag("pomodoro_mode_${item.name.lowercase()}")
                            )
                        }
                    }

                    if (mode == FocusMode.FOCUS && !isRunning) {
                        Row(
                            modifier = Modifier.fillMaxWidth(0.9f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("时长", style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.width(8.dp))
                            Slider(
                                value = customFocusMin.toFloat(),
                                onValueChange = {
                                    customFocusMin = it.toInt()
                                    endElapsedMs = 0L
                                    remainingSeconds = customFocusMin * 60
                                },
                                valueRange = 5f..60f,
                                steps = 10,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            val bottomActions: @Composable () -> Unit = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isBellPlaying) {
                        FilterChip(
                            selected = true,
                            onClick = { SoundAlertHelper.stop() },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("提示音播放中 · 点击停止") },
                            modifier = Modifier.testTag("pomodoro_stop_sound_chip")
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    ) {
                        Text(
                            text = "今日已专注 ${todayMinutes} 分钟 · 累计 ${records.size} 次",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                SoundAlertHelper.stop()
                                isRunning = false
                                endElapsedMs = 0L
                                remainingSeconds = activeMinutes * 60
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("pomodoro_reset_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("重置")
                        }
                        Button(
                            onClick = {
                                SoundAlertHelper.stop()
                                if (isRunning) {
                                    val nowMs = SystemClock.elapsedRealtime()
                                    if (endElapsedMs > nowMs) {
                                        remainingSeconds = (((endElapsedMs - nowMs) + 999L) / 1000L)
                                            .toInt()
                                            .coerceAtMost(totalSeconds)
                                    }
                                    endElapsedMs = 0L
                                    isRunning = false
                                } else {
                                    if (remainingSeconds == 0) remainingSeconds = activeMinutes * 60
                                    endElapsedMs = SystemClock.elapsedRealtime() + remainingSeconds * 1000L
                                    isRunning = true
                                }
                            },
                            modifier = Modifier
                                .weight(1.5f)
                                .height(52.dp)
                                .testTag("pomodoro_play_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(
                                imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isRunning) "暂停" else "开始计时")
                        }
                    }
                }
            }

            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 820.dp)
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        ringView()
                    }
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        modeControls()
                        bottomActions()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 520.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    modeControls()
                    Spacer(modifier = Modifier.height(12.dp))
                    ringView()
                    Spacer(modifier = Modifier.height(12.dp))
                    bottomActions()
                }
            }
        }
    }
}
