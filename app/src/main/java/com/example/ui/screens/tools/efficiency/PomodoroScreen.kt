package com.example.ui.screens.tools.efficiency

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.remember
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
import com.linshidehao.toolbox.R
import com.example.data.local.PomodoroRecordEntity
import com.example.service.ActiveTimerController
import com.example.service.PomodoroFocusMode
import com.example.service.ToolboxNotificationHelper
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.util.SoundAlertHelper
import java.util.Calendar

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
    @Suppress("UNUSED_VARIABLE")
    val unusedRecordCallback = onRecordSession

    val timerState by ActiveTimerController.pomodoroState.collectAsStateWithLifecycle()
    val mode = timerState.mode
    val customFocusMin = timerState.customFocusMin
    val remainingSeconds = timerState.remainingSeconds
    val isRunning = timerState.isRunning
    val soundEnabled = timerState.soundEnabled
    val totalSeconds = timerState.totalSeconds

    val progress by animateFloatAsState(
        targetValue = (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f),
        label = "pomodoro_ring"
    )

    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val context = LocalContext.current
    val playingResId by SoundAlertHelper.playingResId.collectAsStateWithLifecycle()
    val isBellPlaying = playingResId == R.raw.pomodoro_bell

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        ActiveTimerController.togglePomodoroRunPause(context)
    }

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

    LaunchedEffect(timerState.completedJustNow) {
        if (timerState.completedJustNow && hapticEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    DisposableEffect(isRunning, view) {
        val prev = view.keepScreenOn
        if (isRunning) view.keepScreenOn = true
        onDispose { view.keepScreenOn = prev }
    }

    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val timeString = "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
    val ringColor = if (mode == PomodoroFocusMode.FOCUS) AccentCyan else AccentEmerald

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
                            ActiveTimerController.setPomodoroSoundEnabled(!soundEnabled)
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
                            text = when {
                                remainingSeconds == 0 -> "本轮已完成！"
                                isRunning -> "${mode.label}中 · 后台通知同步"
                                else -> "准备${mode.label}"
                            },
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
                        PomodoroFocusMode.entries.forEach { item ->
                            val minsLabel = if (item == PomodoroFocusMode.FOCUS) "$customFocusMin" else "${item.defaultMinutes}"
                            FilterChip(
                                selected = mode == item,
                                onClick = {
                                    ActiveTimerController.selectPomodoroMode(context, item)
                                },
                                label = { Text("${item.label} ${minsLabel}m") },
                                modifier = Modifier.testTag("pomodoro_mode_${item.name.lowercase()}")
                            )
                        }
                    }

                    if (mode == PomodoroFocusMode.FOCUS && !isRunning) {
                        Row(
                            modifier = Modifier.fillMaxWidth(0.9f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("时长", style = MaterialTheme.typography.labelMedium)
                            Spacer(modifier = Modifier.width(8.dp))
                            Slider(
                                value = customFocusMin.toFloat(),
                                onValueChange = {
                                    ActiveTimerController.setPomodoroCustomMinutes(it.toInt())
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
                                ActiveTimerController.resetPomodoro(context)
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
                                if (!isRunning &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !ToolboxNotificationHelper.hasNotificationPermission(context)
                                ) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    ActiveTimerController.togglePomodoroRunPause(context)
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
