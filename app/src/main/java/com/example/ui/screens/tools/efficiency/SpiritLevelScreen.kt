package com.example.ui.screens.tools.efficiency

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.Surface as DisplaySurface
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SensorsOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sqrt

@Composable
fun SpiritLevelScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }
    val tiltSensor = remember(sensorManager) {
        sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }

    var rawRollDeg by remember { mutableFloatStateOf(0f) }
    var rawPitchDeg by remember { mutableFloatStateOf(0f) }
    var zeroRollOffset by remember { mutableFloatStateOf(0f) }
    var zeroPitchOffset by remember { mutableFloatStateOf(0f) }
    var isHeld by remember { mutableStateOf(false) }
    var wasLeveled by remember { mutableStateOf(false) }

    DisposableEffect(tiltSensor, isHeld, view) {
        val prev = view.keepScreenOn
        if (tiltSensor != null && !isHeld) view.keepScreenOn = true
        onDispose { view.keepScreenOn = prev }
    }

    DisposableEffect(lifecycleOwner, sensorManager, tiltSensor, isHeld, context) {
        if (sensorManager == null || tiltSensor == null || isHeld) {
            return@DisposableEffect onDispose { }
        }
        var smoothX = 0f
        var smoothY = 0f
        var smoothZ = 9.81f
        var initialized = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rawX = event.values[0]
                val rawY = event.values[1]
                val (ax, ay) = when (context.getSpiritDisplayRotationCompat()) {
                    DisplaySurface.ROTATION_90 -> -rawY to rawX
                    DisplaySurface.ROTATION_180 -> -rawX to -rawY
                    DisplaySurface.ROTATION_270 -> rawY to -rawX
                    else -> rawX to rawY
                }
                val az = event.values[2]
                if (!initialized) {
                    smoothX = ax
                    smoothY = ay
                    smoothZ = az
                    initialized = true
                } else {
                    val alpha = 0.16f
                    smoothX += alpha * (ax - smoothX)
                    smoothY += alpha * (ay - smoothY)
                    smoothZ += alpha * (az - smoothZ)
                }
                val roll = Math.toDegrees(
                    atan2(smoothX.toDouble(), hypot(smoothY.toDouble(), smoothZ.toDouble()))
                ).toFloat()
                val pitch = Math.toDegrees(
                    atan2(smoothY.toDouble(), hypot(smoothX.toDouble(), smoothZ.toDouble()))
                ).toFloat()
                rawRollDeg = -roll
                rawPitchDeg = pitch
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    sensorManager.registerListener(listener, tiltSensor, SensorManager.SENSOR_DELAY_UI)
                }
                Lifecycle.Event.ON_STOP -> {
                    sensorManager.unregisterListener(listener)
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            sensorManager.registerListener(listener, tiltSensor, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            sensorManager.unregisterListener(listener)
        }
    }

    val rollDeg = rawRollDeg - zeroRollOffset
    val pitchDeg = rawPitchDeg - zeroPitchOffset
    val totalTilt = sqrt(rollDeg * rollDeg + pitchDeg * pitchDeg)
    val isLeveled = abs(rollDeg) < 0.8f && abs(pitchDeg) < 0.8f

    LaunchedEffect(isLeveled, hapticEnabled) {
        if (isLeveled && !wasLeveled && hapticEnabled && tiltSensor != null) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        wasLeveled = isLeveled
    }

    @Composable
    fun BullseyeDial(modifier: Modifier = Modifier) {
        val activeColor = if (isLeveled) AccentEmerald else BrandIndigo
        val outlineColor = MaterialTheme.colorScheme.outline
        val surfaceColor = MaterialTheme.colorScheme.surface
        val subtleTextColor = MaterialTheme.colorScheme.onSurfaceVariant

        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(28.dp),
            color = surfaceColor,
            border = BorderStroke(
                width = if (isLeveled) 2.dp else 1.dp,
                color = if (isLeveled) AccentEmerald.copy(alpha = 0.8f) else outlineColor.copy(alpha = 0.7f)
            ),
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
                        .testTag("spirit_level_canvas")
                ) {
                    val radius = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    drawCircle(
                        color = activeColor.copy(alpha = if (isLeveled) 0.14f else 0.06f),
                        radius = radius,
                        center = center
                    )
                    drawCircle(
                        color = outlineColor.copy(alpha = 0.45f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(
                        color = outlineColor.copy(alpha = 0.35f),
                        radius = radius * 0.6f,
                        center = center,
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                    drawCircle(
                        color = activeColor.copy(alpha = 0.75f),
                        radius = radius * 0.24f,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )

                    drawLine(
                        color = subtleTextColor.copy(alpha = 0.3f),
                        start = Offset(center.x - radius, center.y),
                        end = Offset(center.x + radius, center.y),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = subtleTextColor.copy(alpha = 0.3f),
                        start = Offset(center.x, center.y - radius),
                        end = Offset(center.x, center.y + radius),
                        strokeWidth = 1.dp.toPx()
                    )

                    val maxAngle = 30f
                    val normX = (rollDeg / maxAngle).coerceIn(-1f, 1f)
                    val normY = (-pitchDeg / maxAngle).coerceIn(-1f, 1f)
                    val bubbleRadius = radius * 0.17f
                    val travel = radius - bubbleRadius - 6.dp.toPx()
                    val bx = center.x + normX * travel
                    val by = center.y + normY * travel

                    drawCircle(
                        color = activeColor,
                        radius = bubbleRadius,
                        center = Offset(bx, by)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.55f),
                        radius = bubbleRadius * 0.34f,
                        center = Offset(bx - bubbleRadius * 0.28f, by - bubbleRadius * 0.28f)
                    )
                }
            }
        }
    }

    @Composable
    fun ReadoutsAndControls() {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = if (isLeveled) AccentEmerald.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    0.8.dp,
                    if (isLeveled) AccentEmerald.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isLeveled) "已完全水平 (±0.8°)" else "综合倾角",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isLeveled) AccentEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f°", totalTilt),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isLeveled) AccentEmerald else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("spirit_level_angle_text")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("左右横滚 (X)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = String.format(Locale.US, "%+.1f°", rollDeg),
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("前后俯仰 (Y)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = String.format(Locale.US, "%+.1f°", pitchDeg),
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        zeroRollOffset = rawRollDeg
                        zeroPitchOffset = rawPitchDeg
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("spirit_level_calibrate_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("以此面归零", maxLines = 1)
                }
                Button(
                    onClick = { isHeld = !isHeld },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("spirit_level_hold_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = if (isHeld) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isHeld) "解除锁定" else "锁定读数", maxLines = 1)
                }
            }

            if (zeroRollOffset != 0f || zeroPitchOffset != 0f) {
                OutlinedButton(
                    onClick = {
                        zeroRollOffset = 0f
                        zeroPitchOffset = 0f
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("恢复绝对水平基准")
                }
            }
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "水平仪",
                isFavorite = isFavorite,
                hapticEnabled = hapticEnabled,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite
            )
        }
    ) { innerPadding ->
        if (tiltSensor == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.SensorsOff,
                        contentDescription = null,
                        tint = AccentAmber,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("当前设备未检测到重力或加速度传感器", style = MaterialTheme.typography.titleMedium)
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
                    val dialSize = (maxHeight - 24.dp).coerceIn(170.dp, 300.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 920.dp)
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
                            BullseyeDial(
                                modifier = Modifier
                                    .size(dialSize)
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
                            ReadoutsAndControls()
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 540.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        BullseyeDial(
                            modifier = Modifier
                                .fillMaxWidth(0.82f)
                                .widthIn(max = 310.dp)
                                .aspectRatio(1f)
                        )
                        ReadoutsAndControls()
                    }
                }
            }
        }
    }
}

private tailrec fun Context.findSpiritActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findSpiritActivity()
    else -> null
}

private fun Context.getSpiritDisplayRotationCompat(): Int {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val activityDisplay = findSpiritActivity()?.display
        if (activityDisplay != null) return activityDisplay.rotation
    }
    @Suppress("DEPRECATION")
    return (getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay?.rotation
        ?: DisplaySurface.ROTATION_0
}
