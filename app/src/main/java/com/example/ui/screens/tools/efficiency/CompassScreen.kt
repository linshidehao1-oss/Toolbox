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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExploreOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.withSave
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.JetBrainsMonoFamily
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun CompassScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }
    val rotationSensor = remember(sensorManager) {
        sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    }
    val accelSensor = remember(sensorManager) {
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }
    val magSensor = remember(sensorManager) {
        sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    }
    val hasCompassSupport = rotationSensor != null || (accelSensor != null && magSensor != null)

    var azimuthDeg by remember { mutableFloatStateOf(0f) }
    var magneticFieldUt by remember { mutableFloatStateOf(0f) }

    DisposableEffect(hasCompassSupport, view) {
        val prev = view.keepScreenOn
        if (hasCompassSupport) view.keepScreenOn = true
        onDispose { view.keepScreenOn = prev }
    }

    DisposableEffect(lifecycleOwner, sensorManager, rotationSensor, accelSensor, magSensor, context) {
        if (sensorManager == null || !hasCompassSupport) {
            return@DisposableEffect onDispose { }
        }
        var smoothAzimuth = 0f
        var initialized = false
        val rotationMatrix = FloatArray(9)
        val remappedMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        var hasGravity = false
        var hasGeomagnetic = false

        fun updateSmoothedAzimuth(rawDeg: Float) {
            val normalized = ((rawDeg % 360f) + 360f) % 360f
            if (!initialized) {
                smoothAzimuth = normalized
                initialized = true
            } else {
                val delta = ((normalized - smoothAzimuth + 540f) % 360f) - 180f
                smoothAzimuth = ((smoothAzimuth + delta * 0.18f) % 360f + 360f) % 360f
            }
            azimuthDeg = smoothAzimuth
        }

        fun computeAzimuthFromMatrix() {
            val (axisX, axisY) = when (context.getDisplayRotationCompat()) {
                DisplaySurface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                DisplaySurface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                DisplaySurface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
            }
            SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedMatrix)
            SensorManager.getOrientation(remappedMatrix, orientation)
            updateSmoothedAzimuth(Math.toDegrees(orientation[0].toDouble()).toFloat())
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        computeAzimuthFromMatrix()
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, gravity, 0, 3)
                        hasGravity = true
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        val mx = event.values[0]
                        val my = event.values[1]
                        val mz = event.values[2]
                        magneticFieldUt = sqrt(mx * mx + my * my + mz * mz)
                        System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                        hasGeomagnetic = true
                    }
                }
                if (rotationSensor == null && hasGravity && hasGeomagnetic) {
                    if (SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                        computeAzimuthFromMatrix()
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        fun registerSensors() {
            if (rotationSensor != null) {
                sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
            } else {
                accelSensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
            }
            magSensor?.let { sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
        }

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> registerSensors()
                Lifecycle.Event.ON_STOP -> sensorManager.unregisterListener(listener)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            registerSensors()
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            sensorManager.unregisterListener(listener)
        }
    }

    val roundedAzimuth = azimuthDeg.roundToInt() % 360
    val directionLabel = remember(roundedAzimuth) { describeDirection(roundedAzimuth) }

    @Composable
    fun CompassDial(modifier: Modifier = Modifier) {
        val surfaceColor = MaterialTheme.colorScheme.surface
        val outlineColor = MaterialTheme.colorScheme.outline
        val onSurfaceColor = MaterialTheme.colorScheme.onSurface
        val primaryColor = MaterialTheme.colorScheme.primary
        val northTextPaint = remember {
            android.graphics.Paint().apply {
                color = AccentCoral.toArgb()
                textAlign = android.graphics.Paint.Align.CENTER
                isAntiAlias = true
                isFakeBoldText = true
            }
        }
        val cardinalTextPaint = remember(onSurfaceColor) {
            android.graphics.Paint().apply {
                color = onSurfaceColor.toArgb()
                textAlign = android.graphics.Paint.Align.CENTER
                isAntiAlias = true
                isFakeBoldText = true
            }
        }

        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(32.dp),
            color = surfaceColor,
            border = BorderStroke(0.8.dp, outlineColor.copy(alpha = 0.7f)),
            shadowElevation = 2.dp
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
                    .testTag("compass_dial_canvas")
            ) {
                val radius = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                drawCircle(
                    color = primaryColor.copy(alpha = 0.05f),
                    radius = radius,
                    center = center
                )
                drawCircle(
                    color = outlineColor.copy(alpha = 0.4f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )

                // Top fixed lubber line
                drawLine(
                    color = AccentCoral,
                    start = Offset(center.x, center.y - radius - 4.dp.toPx()),
                    end = Offset(center.x, center.y - radius + 16.dp.toPx()),
                    strokeWidth = 3.dp.toPx()
                )

                rotate(degrees = -azimuthDeg, pivot = center) {
                    for (deg in 0 until 360 step 5) {
                        val isMajor = deg % 30 == 0
                        val isMedium = deg % 15 == 0
                        val tickLen = when {
                            isMajor -> 14.dp.toPx()
                            isMedium -> 9.dp.toPx()
                            else -> 5.dp.toPx()
                        }
                        val rad = Math.toRadians((deg - 90).toDouble())
                        val outerR = radius - 6.dp.toPx()
                        val innerR = outerR - tickLen
                        val tickColor = if (deg == 0) AccentCoral else onSurfaceColor.copy(alpha = if (isMajor) 0.75f else 0.3f)
                        drawLine(
                            color = tickColor,
                            start = Offset(
                                center.x + (innerR * cos(rad)).toFloat(),
                                center.y + (innerR * sin(rad)).toFloat()
                            ),
                            end = Offset(
                                center.x + (outerR * cos(rad)).toFloat(),
                                center.y + (outerR * sin(rad)).toFloat()
                            ),
                            strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.dp.toPx()
                        )
                    }

                    val cardinals = listOf(
                        0 to "北",
                        90 to "东",
                        180 to "南",
                        270 to "西"
                    )
                    val labelRadius = radius - 34.dp.toPx()
                    val labelTextSize = (radius * 0.14f).coerceIn(28f, 44f)
                    cardinals.forEach { (deg, label) ->
                        val rad = Math.toRadians((deg - 90).toDouble())
                        val lx = center.x + (labelRadius * cos(rad)).toFloat()
                        val ly = center.y + (labelRadius * sin(rad)).toFloat()
                        val paint = if (deg == 0) northTextPaint else cardinalTextPaint
                        paint.textSize = labelTextSize
                        drawContext.canvas.nativeCanvas.withSave {
                            translate(lx, ly)
                            rotate(deg.toFloat())
                            drawText(label, 0f, paint.textSize / 3f, paint)
                        }
                    }

                    // Needle pointing North & South
                    val needleLen = radius * 0.56f
                    val halfW = radius * 0.08f
                    val northPath = Path().apply {
                        moveTo(center.x, center.y - needleLen)
                        lineTo(center.x - halfW, center.y)
                        lineTo(center.x + halfW, center.y)
                        close()
                    }
                    val southPath = Path().apply {
                        moveTo(center.x, center.y + needleLen)
                        lineTo(center.x - halfW, center.y)
                        lineTo(center.x + halfW, center.y)
                        close()
                    }
                    drawPath(northPath, color = AccentCoral)
                    drawPath(southPath, color = onSurfaceColor.copy(alpha = 0.25f))
                }

                drawCircle(color = surfaceColor, radius = 8.dp.toPx(), center = center)
                drawCircle(color = primaryColor, radius = 5.dp.toPx(), center = center)
            }
        }
    }

    @Composable
    fun CompassInfoPanel() {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = directionLabel,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${roundedAzimuth}°",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("compass_degree_text")
                    )
                }
            }

            if (magSensor != null) {
                val magWarning = magneticFieldUt > 70f || magneticFieldUt in 1f..20f
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = if (magWarning) AccentAmber.copy(alpha = 0.14f) else AccentEmerald.copy(alpha = 0.12f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "磁场强度：${magneticFieldUt.roundToInt()} μT",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (magWarning) AccentAmber else AccentEmerald
                        )
                        Text(
                            text = if (magWarning) {
                                "附近可能存在强磁干扰，建议远离金属物并将手机按「8」字形挥动校准"
                            } else {
                                "地磁环境正常，罗盘指向稳定可靠"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "指南针",
                isFavorite = isFavorite,
                hapticEnabled = hapticEnabled,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite
            )
        }
    ) { innerPadding ->
        if (!hasCompassSupport) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.ExploreOff,
                        contentDescription = null,
                        tint = AccentAmber,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("当前设备未配备磁力或方向传感器", style = MaterialTheme.typography.titleMedium)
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
                            CompassDial(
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
                            CompassInfoPanel()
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
                        CompassDial(
                            modifier = Modifier
                                .fillMaxWidth(0.84f)
                                .widthIn(max = 320.dp)
                                .aspectRatio(1f)
                        )
                        CompassInfoPanel()
                    }
                }
            }
        }
    }
}

private fun describeDirection(deg: Int): String = when (deg) {
    in 338..360, in 0..22 -> "正北"
    in 23..67 -> "东北"
    in 68..112 -> "正东"
    in 113..157 -> "东南"
    in 158..202 -> "正南"
    in 203..247 -> "西南"
    in 248..292 -> "正西"
    else -> "西北"
}

private tailrec fun Context.findCompassActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findCompassActivity()
    else -> null
}

private fun Context.getDisplayRotationCompat(): Int {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val activityDisplay = findCompassActivity()?.display
        if (activityDisplay != null) return activityDisplay.rotation
    }
    @Suppress("DEPRECATION")
    return (getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay?.rotation
        ?: DisplaySurface.ROTATION_0
}
