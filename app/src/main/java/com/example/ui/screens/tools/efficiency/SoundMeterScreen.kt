package com.example.ui.screens.tools.efficiency

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.log10
import kotlin.math.roundToInt
import kotlin.math.sqrt

@Composable
fun SoundMeterScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedOnce by remember { mutableStateOf(false) }
    var isForeground by remember { mutableStateOf(true) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> isForeground = true
                Lifecycle.Event.ON_RESUME -> {
                    isForeground = true
                    hasMicPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                }
                Lifecycle.Event.ON_STOP -> isForeground = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (!granted) {
            permissionDeniedOnce = true
        }
    }

    var isMeasuring by remember { mutableStateOf(true) }
    var calibrationOffsetDb by remember { mutableFloatStateOf(0f) }
    var currentDb by remember { mutableFloatStateOf(0f) }
    var minDb by remember { mutableFloatStateOf(120f) }
    var maxDb by remember { mutableFloatStateOf(0f) }
    var sumDb by remember { mutableFloatStateOf(0f) }
    var sampleCount by remember { mutableIntStateOf(0) }
    var micErrorText by remember { mutableStateOf<String?>(null) }
    val dbHistory = remember { mutableStateListOf<Float>() }

    DisposableEffect(hasMicPermission, isMeasuring, isForeground, view) {
        val prev = view.keepScreenOn
        if (hasMicPermission && isMeasuring && isForeground) {
            view.keepScreenOn = true
        }
        onDispose { view.keepScreenOn = prev }
    }

    LaunchedEffect(hasMicPermission, isMeasuring, isForeground) {
        if (!hasMicPermission || !isMeasuring || !isForeground) return@LaunchedEffect
        micErrorText = null
        runAudioMeterLoop(
            onSampleDb = { rawDb ->
                val adjusted = (rawDb + calibrationOffsetDb).coerceIn(15f, 120f)
                currentDb = if (sampleCount == 0) adjusted else currentDb * 0.55f + adjusted * 0.45f
                if (currentDb < minDb) minDb = currentDb
                if (currentDb > maxDb) maxDb = currentDb
                sumDb += currentDb
                sampleCount += 1
                dbHistory.add(currentDb)
                if (dbHistory.size > 48) {
                    dbHistory.removeAt(0)
                }
            },
            onError = { msg ->
                micErrorText = msg
            }
        )
    }

    val avgDb = if (sampleCount > 0) sumDb / sampleCount else 0f
    val levelMeta = remember(currentDb) { classifyNoiseLevel(currentDb) }

    @Composable
    fun MeterGaugeCard(compact: Boolean) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
            shadowElevation = 2.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (compact) 12.dp else 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = levelMeta.first,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = levelMeta.second
                    )
                    Text(
                        text = if (isMeasuring) "实时监测中" else "已暂停",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = if (sampleCount > 0) "${currentDb.roundToInt()}" else "--",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = if (compact) 46.sp else 58.sp,
                        fontWeight = FontWeight.Bold,
                        color = levelMeta.second,
                        modifier = Modifier.testTag("sound_meter_db_text")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "dB",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compact) 72.dp else 104.dp)
                        .testTag("sound_meter_waveform")
                ) {
                    val maxBars = 48
                    val gap = 3.dp.toPx()
                    val barW = ((size.width - gap * (maxBars - 1)) / maxBars).coerceAtLeast(2f)
                    val baselineColor = Color.Gray.copy(alpha = 0.16f)
                    drawLine(
                        color = baselineColor,
                        start = Offset(0f, size.height),
                        end = Offset(size.width, size.height),
                        strokeWidth = 1.dp.toPx()
                    )

                    val startSlot = maxBars - dbHistory.size
                    dbHistory.forEachIndexed { idx, value ->
                        val ratio = ((value - 15f) / 100f).coerceIn(0.06f, 1f)
                        val barH = size.height * ratio
                        val x = (startSlot + idx) * (barW + gap)
                        drawRoundRect(
                            color = classifyNoiseLevel(value).second,
                            topLeft = Offset(x, size.height - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun StatsAndControls() {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatCell("最小", if (sampleCount > 0) "${minDb.roundToInt()} dB" else "--")
                    StatCell("平均", if (sampleCount > 0) "${avgDb.roundToInt()} dB" else "--")
                    StatCell("峰值", if (sampleCount > 0) "${maxDb.roundToInt()} dB" else "--")
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "设备微调 ${if (calibrationOffsetDb >= 0) "+" else ""}${calibrationOffsetDb.roundToInt()} dB",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.width(126.dp)
                        )
                        Slider(
                            value = calibrationOffsetDb,
                            onValueChange = { calibrationOffsetDb = it },
                            valueRange = -15f..15f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = "参考：20-35 图书馆 · 40-60 正常交谈 · 75+ 繁华街道",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        minDb = 120f
                        maxDb = 0f
                        sumDb = 0f
                        sampleCount = 0
                        dbHistory.clear()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sound_meter_reset_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("清零统计")
                }

                Button(
                    onClick = { isMeasuring = !isMeasuring },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sound_meter_toggle_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = if (isMeasuring) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isMeasuring) "暂停检测" else "继续检测")
                }
            }

            if (micErrorText != null) {
                Text(
                    text = micErrorText ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = AccentCoral
                )
            }
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "分贝仪",
                isFavorite = isFavorite,
                hapticEnabled = hapticEnabled,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite
            )
        }
    ) { innerPadding ->
        if (!hasMicPermission) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.widthIn(max = 420.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = null,
                            tint = BrandIndigo,
                            modifier = Modifier.size(44.dp)
                        )
                        Text("需要麦克风权限", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (permissionDeniedOnce) {
                                "权限未授予，无法读取环境声压。请在弹窗或系统设置中允许麦克风权限；本工具仅做实时计算，绝不录音或保存音频。"
                            } else {
                                "分贝仪需使用麦克风实时读取环境声压级（纯本地内存运算，不录音、不上传）。"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sound_meter_grant_permission"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("授权麦克风并开始测噪")
                        }
                    }
                }
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                val isLandscape = maxWidth > maxHeight && maxWidth >= 520.dp
                if (isLandscape) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 940.dp)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            MeterGaugeCard(compact = true)
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.Center
                        ) {
                            StatsAndControls()
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 560.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        MeterGaugeCard(compact = false)
                        StatsAndControls()
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

private fun classifyNoiseLevel(db: Float): Pair<String, Color> = when {
    db < 35f -> "极静环境" to AccentCyan
    db < 55f -> "舒适安静" to AccentEmerald
    db < 70f -> "正常喧闹" to BrandIndigo
    db < 85f -> "环境嘈杂" to AccentAmber
    else -> "高分贝噪音" to AccentCoral
}

@SuppressLint("MissingPermission")
private suspend fun runAudioMeterLoop(
    onSampleDb: (Float) -> Unit,
    onError: (String) -> Unit
) = withContext(Dispatchers.IO) {
    val sampleRate = 44100
    val minBuffer = AudioRecord.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT
    ).coerceAtLeast(2048)

    var recorder: AudioRecord? = null
    try {
        recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuffer
        )
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            withContext(Dispatchers.Main) {
                onError("无法初始化麦克风硬件，请检查是否被其他应用占用")
            }
            return@withContext
        }
        recorder.startRecording()
        val buffer = ShortArray(minBuffer / 2)
        var lastEmitMs = 0L
        var accumDb = 0f
        var accumCount = 0
        var errorStreak = 0
        while (isActive) {
            val read = recorder.read(buffer, 0, buffer.size)
            if (read > 0) {
                errorStreak = 0
                var sumSq = 0.0
                for (i in 0 until read) {
                    val sample = buffer[i].toDouble()
                    sumSq += sample * sample
                }
                val rms = sqrt(sumSq / read).coerceAtLeast(1.0)
                val db = (20.0 * log10(rms)).toFloat()
                accumDb += db
                accumCount++
                val nowMs = SystemClock.elapsedRealtime()
                if (nowMs - lastEmitMs >= 100L && accumCount > 0) {
                    val avgWindowDb = accumDb / accumCount
                    lastEmitMs = nowMs
                    accumDb = 0f
                    accumCount = 0
                    withContext(Dispatchers.Main) {
                        onSampleDb(avgWindowDb)
                    }
                }
            } else if (read < 0) {
                errorStreak++
                if (errorStreak >= 5) {
                    withContext(Dispatchers.Main) {
                        onError("音频采集异常，请确认麦克风未被其他应用占用")
                    }
                    break
                }
            }
        }
    } catch (_: SecurityException) {
        withContext(Dispatchers.Main) {
            onError("缺少录音权限")
        }
    } catch (_: Exception) {
        withContext(Dispatchers.Main) {
            onError("音频采集设备不可用")
        }
    } finally {
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
    }
}
