package com.example.ui.screens.tools.efficiency

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun RulerScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    val metrics = remember(context) { context.resources.displayMetrics }

    var modeIndex by rememberSaveable { mutableIntStateOf(0) } // 0 = Ruler, 1 = Protractor
    var dpiScale by rememberSaveable { mutableFloatStateOf(1.0f) }
    var caliperStartPx by rememberSaveable { mutableFloatStateOf(80f) }
    var caliperEndPx by rememberSaveable { mutableFloatStateOf(420f) }
    var protractorDeg by rememberSaveable { mutableFloatStateOf(45f) }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "屏幕尺",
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
                .padding(innerPadding)
        ) {
            val isLandscape = maxWidth > maxHeight
            val axisDpi = (if (isLandscape) metrics.xdpi else metrics.ydpi).coerceAtLeast(120f) * dpiScale
            val pxPerMm = axisDpi / 25.4f

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Mode switch + Calibration strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = modeIndex == 0,
                            onClick = { modeIndex = 0 },
                            label = { Text("直尺测长") },
                            modifier = Modifier.testTag("ruler_mode_ruler")
                        )
                        FilterChip(
                            selected = modeIndex == 1,
                            onClick = { modeIndex = 1 },
                            label = { Text("量角器") },
                            modifier = Modifier.testTag("ruler_mode_protractor")
                        )
                    }

                    if (modeIndex == 0 && dpiScale != 1f) {
                        TextButton(onClick = { dpiScale = 1f }) {
                            Text("重置缩放")
                        }
                    }
                }

                if (modeIndex == 0) {
                    val deltaPx = abs(caliperEndPx - caliperStartPx)
                    val measuredMm = deltaPx / pxPerMm
                    val measuredIn = measuredMm / 25.4f

                    // Interactive Ruler + Caliper area
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                    ) {
                        if (isLandscape) {
                            // Horizontal ruler along top edge in landscape
                            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                val widthPx = constraints.maxWidth.toFloat()
                                val heightPx = constraints.maxHeight.toFloat()
                                val startClamped = caliperStartPx.coerceIn(0f, widthPx)
                                val endClamped = caliperEndPx.coerceIn(0f, widthPx)
                                val onSurfaceColor = MaterialTheme.colorScheme.onSurface
                                val subtleColor = MaterialTheme.colorScheme.onSurfaceVariant
                                val density = LocalDensity.current
                                val cmTextPaint = remember(onSurfaceColor, density) {
                                    android.graphics.Paint().apply {
                                        color = onSurfaceColor.toArgb()
                                        textSize = with(density) { 12.dp.toPx() }
                                        textAlign = android.graphics.Paint.Align.CENTER
                                        isAntiAlias = true
                                    }
                                }
                                val inchTextPaint = remember(subtleColor, density) {
                                    android.graphics.Paint().apply {
                                        color = subtleColor.toArgb()
                                        textSize = with(density) { 11.dp.toPx() }
                                        textAlign = android.graphics.Paint.Align.CENTER
                                        isAntiAlias = true
                                    }
                                }

                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .pointerInput(widthPx) {
                                            var draggingStart = false
                                            detectDragGestures(
                                                onDragStart = { offset ->
                                                    draggingStart = abs(offset.x - caliperStartPx) < abs(offset.x - caliperEndPx)
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    if (draggingStart) {
                                                        caliperStartPx = (caliperStartPx + dragAmount.x).coerceIn(0f, widthPx)
                                                    } else {
                                                        caliperEndPx = (caliperEndPx + dragAmount.x).coerceIn(0f, widthPx)
                                                    }
                                                }
                                            )
                                        }
                                        .testTag("ruler_canvas")
                                ) {
                                    // Top millimeter scale
                                    var mm = 0
                                    while (mm * pxPerMm <= widthPx) {
                                        val x = mm * pxPerMm
                                        val isCm = mm % 10 == 0
                                        val isHalfCm = mm % 5 == 0
                                        val len = when {
                                            isCm -> 32.dp.toPx()
                                            isHalfCm -> 22.dp.toPx()
                                            else -> 13.dp.toPx()
                                        }
                                        drawLine(
                                            color = onSurfaceColor.copy(alpha = if (isCm) 0.85f else 0.4f),
                                            start = Offset(x, 0f),
                                            end = Offset(x, len),
                                            strokeWidth = if (isCm) 1.8.dp.toPx() else 1.dp.toPx()
                                        )
                                        if (isCm) {
                                            drawContext.canvas.nativeCanvas.drawText(
                                                "${mm / 10}",
                                                x,
                                                len + 15.dp.toPx(),
                                                cmTextPaint
                                            )
                                        }
                                        mm++
                                    }

                                    // Bottom inch scale
                                    val pxPerEighthInch = axisDpi / 8f
                                    var eighth = 0
                                    while (eighth * pxPerEighthInch <= widthPx) {
                                        val x = eighth * pxPerEighthInch
                                        val isInch = eighth % 8 == 0
                                        val isHalf = eighth % 4 == 0
                                        val len = when {
                                            isInch -> 30.dp.toPx()
                                            isHalf -> 20.dp.toPx()
                                            else -> 12.dp.toPx()
                                        }
                                        drawLine(
                                            color = subtleColor.copy(alpha = if (isInch) 0.8f else 0.38f),
                                            start = Offset(x, heightPx),
                                            end = Offset(x, heightPx - len),
                                            strokeWidth = if (isInch) 1.8.dp.toPx() else 1.dp.toPx()
                                        )
                                        if (isInch && eighth > 0) {
                                            drawContext.canvas.nativeCanvas.drawText(
                                                "${eighth / 8}\"",
                                                x,
                                                heightPx - len - 6.dp.toPx(),
                                                inchTextPaint
                                            )
                                        }
                                        eighth++
                                    }

                                    // Caliper lines & highlight band
                                    val minX = minOf(startClamped, endClamped)
                                    val maxX = maxOf(startClamped, endClamped)
                                    drawRect(
                                        color = BrandIndigo.copy(alpha = 0.12f),
                                        topLeft = Offset(minX, 0f),
                                        size = androidx.compose.ui.geometry.Size(maxX - minX, heightPx)
                                    )
                                    drawLine(
                                        color = BrandIndigo,
                                        start = Offset(startClamped, 0f),
                                        end = Offset(startClamped, heightPx),
                                        strokeWidth = 2.5.dp.toPx()
                                    )
                                    drawLine(
                                        color = AccentCoral,
                                        start = Offset(endClamped, 0f),
                                        end = Offset(endClamped, heightPx),
                                        strokeWidth = 2.5.dp.toPx()
                                    )
                                }

                                // Centered digital caliper readout
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(12.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = String.format(Locale.US, "%.1f mm (%.2f cm)", measuredMm, measuredMm / 10f),
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = BrandIndigo
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.2f in · 拖动两条彩线可测量", measuredIn),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            // Vertical ruler along left edge (cm/mm) & right edge (inch) in portrait
                            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                val widthPx = constraints.maxWidth.toFloat()
                                val heightPx = constraints.maxHeight.toFloat()
                                val startClamped = caliperStartPx.coerceIn(0f, heightPx)
                                val endClamped = caliperEndPx.coerceIn(0f, heightPx)
                                val onSurfaceColor = MaterialTheme.colorScheme.onSurface
                                val subtleColor = MaterialTheme.colorScheme.onSurfaceVariant
                                val density = LocalDensity.current
                                val cmTextPaint = remember(onSurfaceColor, density) {
                                    android.graphics.Paint().apply {
                                        color = onSurfaceColor.toArgb()
                                        textSize = with(density) { 12.dp.toPx() }
                                        textAlign = android.graphics.Paint.Align.LEFT
                                        isAntiAlias = true
                                    }
                                }
                                val inchTextPaint = remember(subtleColor, density) {
                                    android.graphics.Paint().apply {
                                        color = subtleColor.toArgb()
                                        textSize = with(density) { 11.dp.toPx() }
                                        textAlign = android.graphics.Paint.Align.RIGHT
                                        isAntiAlias = true
                                    }
                                }

                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .pointerInput(heightPx) {
                                            var draggingStart = false
                                            detectDragGestures(
                                                onDragStart = { offset ->
                                                    draggingStart = abs(offset.y - caliperStartPx) < abs(offset.y - caliperEndPx)
                                                },
                                                onDrag = { change, dragAmount ->
                                                    change.consume()
                                                    if (draggingStart) {
                                                        caliperStartPx = (caliperStartPx + dragAmount.y).coerceIn(0f, heightPx)
                                                    } else {
                                                        caliperEndPx = (caliperEndPx + dragAmount.y).coerceIn(0f, heightPx)
                                                    }
                                                }
                                            )
                                        }
                                        .testTag("ruler_canvas")
                                ) {
                                    var mm = 0
                                    while (mm * pxPerMm <= heightPx) {
                                        val y = mm * pxPerMm
                                        val isCm = mm % 10 == 0
                                        val isHalfCm = mm % 5 == 0
                                        val len = when {
                                            isCm -> 32.dp.toPx()
                                            isHalfCm -> 22.dp.toPx()
                                            else -> 13.dp.toPx()
                                        }
                                        drawLine(
                                            color = onSurfaceColor.copy(alpha = if (isCm) 0.85f else 0.4f),
                                            start = Offset(0f, y),
                                            end = Offset(len, y),
                                            strokeWidth = if (isCm) 1.8.dp.toPx() else 1.dp.toPx()
                                        )
                                        if (isCm) {
                                            drawContext.canvas.nativeCanvas.drawText(
                                                "${mm / 10} cm",
                                                len + 6.dp.toPx(),
                                                y + 4.dp.toPx(),
                                                cmTextPaint
                                            )
                                        }
                                        mm++
                                    }

                                    val pxPerEighthInch = axisDpi / 8f
                                    var eighth = 0
                                    while (eighth * pxPerEighthInch <= heightPx) {
                                        val y = eighth * pxPerEighthInch
                                        val isInch = eighth % 8 == 0
                                        val isHalf = eighth % 4 == 0
                                        val len = when {
                                            isInch -> 30.dp.toPx()
                                            isHalf -> 20.dp.toPx()
                                            else -> 12.dp.toPx()
                                        }
                                        drawLine(
                                            color = subtleColor.copy(alpha = if (isInch) 0.8f else 0.38f),
                                            start = Offset(widthPx, y),
                                            end = Offset(widthPx - len, y),
                                            strokeWidth = if (isInch) 1.8.dp.toPx() else 1.dp.toPx()
                                        )
                                        if (isInch && eighth > 0) {
                                            drawContext.canvas.nativeCanvas.drawText(
                                                "${eighth / 8}\"",
                                                widthPx - len - 6.dp.toPx(),
                                                y + 4.dp.toPx(),
                                                inchTextPaint
                                            )
                                        }
                                        eighth++
                                    }

                                    val minY = minOf(startClamped, endClamped)
                                    val maxY = maxOf(startClamped, endClamped)
                                    drawRect(
                                        color = BrandIndigo.copy(alpha = 0.12f),
                                        topLeft = Offset(0f, minY),
                                        size = androidx.compose.ui.geometry.Size(widthPx, maxY - minY)
                                    )
                                    drawLine(
                                        color = BrandIndigo,
                                        start = Offset(0f, startClamped),
                                        end = Offset(widthPx, startClamped),
                                        strokeWidth = 2.5.dp.toPx()
                                    )
                                    drawLine(
                                        color = AccentCoral,
                                        start = Offset(0f, endClamped),
                                        end = Offset(widthPx, endClamped),
                                        strokeWidth = 2.5.dp.toPx()
                                    )
                                }

                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(16.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text("游标测距", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = String.format(Locale.US, "%.1f mm", measuredMm),
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 26.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BrandIndigo
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.2f cm · %.2f in", measuredMm / 10f, measuredIn),
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "上下拖动蓝红双线即可测量",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom micro-calibration slider
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "精度微调 ${String.format(Locale.US, "%.2fx", dpiScale)}",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.width(104.dp)
                            )
                            Slider(
                                value = dpiScale,
                                onValueChange = { dpiScale = it },
                                valueRange = 0.90f..1.10f,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    // Protractor mode
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                    ) {
                        val onSurfaceColor = MaterialTheme.colorScheme.onSurface
                        val outlineColor = MaterialTheme.colorScheme.outline
                        val density = LocalDensity.current
                        val degreePaint = remember(onSurfaceColor, density) {
                            android.graphics.Paint().apply {
                                color = onSurfaceColor.toArgb()
                                textSize = with(density) { 11.dp.toPx() }
                                textAlign = android.graphics.Paint.Align.CENTER
                                isAntiAlias = true
                            }
                        }

                        Box(modifier = Modifier.fillMaxSize()) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp)
                                    .pointerInput(Unit) {
                                        detectDragGestures { change, _ ->
                                            change.consume()
                                            val cx = size.width / 2f
                                            val cy = size.height * 0.82f
                                            val dx = change.position.x - cx
                                            val dy = cy - change.position.y
                                            val angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                                            if (angle in 0f..180f) {
                                                protractorDeg = angle
                                            }
                                        }
                                    }
                                    .testTag("protractor_canvas")
                            ) {
                                val radius = minOf(size.width / 2f, size.height * 0.75f)
                                val origin = Offset(size.width / 2f, size.height * 0.82f)

                                drawArc(
                                    color = BrandIndigo.copy(alpha = 0.08f),
                                    startAngle = 180f,
                                    sweepAngle = 180f,
                                    useCenter = true,
                                    topLeft = Offset(origin.x - radius, origin.y - radius),
                                    size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2)
                                )
                                drawArc(
                                    color = outlineColor.copy(alpha = 0.6f),
                                    startAngle = 180f,
                                    sweepAngle = 180f,
                                    useCenter = true,
                                    topLeft = Offset(origin.x - radius, origin.y - radius),
                                    size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2),
                                    style = Stroke(width = 2.dp.toPx())
                                )

                                for (deg in 0..180 step 5) {
                                    val isMajor = deg % 30 == 0
                                    val isMed = deg % 10 == 0
                                    val tickLen = when {
                                        isMajor -> 16.dp.toPx()
                                        isMed -> 10.dp.toPx()
                                        else -> 5.dp.toPx()
                                    }
                                    val rad = Math.toRadians(deg.toDouble())
                                    val sx = origin.x + ((radius - tickLen) * cos(rad)).toFloat()
                                    val sy = origin.y - ((radius - tickLen) * sin(rad)).toFloat()
                                    val ex = origin.x + (radius * cos(rad)).toFloat()
                                    val ey = origin.y - (radius * sin(rad)).toFloat()
                                    drawLine(
                                        color = onSurfaceColor.copy(alpha = if (isMajor) 0.85f else 0.4f),
                                        start = Offset(sx, sy),
                                        end = Offset(ex, ey),
                                        strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx()
                                    )
                                    if (isMajor) {
                                        val lr = radius - 30.dp.toPx()
                                        val lx = origin.x + (lr * cos(rad)).toFloat()
                                        val ly = origin.y - (lr * sin(rad)).toFloat()
                                        drawContext.canvas.nativeCanvas.drawText(
                                            "$deg°",
                                            lx,
                                            ly + 4.dp.toPx(),
                                            degreePaint
                                        )
                                    }
                                }

                                val armRad = Math.toRadians(protractorDeg.toDouble())
                                val armEnd = Offset(
                                    origin.x + (radius * 0.98f * cos(armRad)).toFloat(),
                                    origin.y - (radius * 0.98f * sin(armRad)).toFloat()
                                )
                                drawLine(
                                    color = AccentCoral,
                                    start = origin,
                                    end = armEnd,
                                    strokeWidth = 3.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                drawCircle(color = AccentCoral, radius = 9.dp.toPx(), center = armEnd)
                                drawCircle(color = BrandIndigo, radius = 6.dp.toPx(), center = origin)
                            }

                            Column(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "${protractorDeg.roundToInt()}°",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AccentCoral
                                )
                                Text(
                                    text = "余角 ${180 - protractorDeg.roundToInt()}° · 拖动红线测角度",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
