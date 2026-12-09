package com.example.ui.screens.tools.quick

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.BrandIndigo

private enum class ScreenTestMode {
    MENU,
    SOLID_COLORS,
    GRAYSCALE,
    TOUCH_GRID
}

@Composable
fun ScreenTesterScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    var mode by remember { mutableStateOf(ScreenTestMode.MENU) }
    var colorIndex by remember { mutableIntStateOf(0) }

    val solidColors = remember {
        listOf(
            "纯红 Red" to Color(0xFFFF0000),
            "纯绿 Green" to Color(0xFF00FF00),
            "纯蓝 Blue" to Color(0xFF0000FF),
            "纯白 White" to Color(0xFFFFFFFF),
            "纯黑 Black" to Color(0xFF000000),
            "青色 Cyan" to Color(0xFF00FFFF),
            "品红 Magenta" to Color(0xFFFF00FF),
            "黄色 Yellow" to Color(0xFFFFFF00)
        )
    }

    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val view = LocalView.current
    val isFullScreen = mode != ScreenTestMode.MENU

    BackHandler(enabled = isFullScreen) {
        mode = ScreenTestMode.MENU
    }

    DisposableEffect(isFullScreen, activity, view) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevKeepScreenOn = view.keepScreenOn
        if (isFullScreen) {
            view.keepScreenOn = true
            controller?.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            view.keepScreenOn = prevKeepScreenOn
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            view.keepScreenOn = prevKeepScreenOn
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    when (mode) {
        ScreenTestMode.SOLID_COLORS -> {
            val (label, color) = solidColors[colorIndex]
            val fgColor = if (color.luminance() > 0.5f) Color.Black else Color.White
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(color)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        colorIndex = (colorIndex + 1) % solidColors.size
                    }
                    .testTag("screen_tester_solid_overlay")
            ) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = fgColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = "$label (${colorIndex + 1}/${solidColors.size}) · 点击换色",
                            style = MaterialTheme.typography.labelMedium,
                            color = fgColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = fgColor.copy(alpha = 0.14f)
                    ) {
                        IconButton(onClick = { mode = ScreenTestMode.MENU }) {
                            Icon(Icons.Rounded.Close, contentDescription = "退出检测", tint = fgColor)
                        }
                    }
                }
            }
        }

        ScreenTestMode.GRAYSCALE -> {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // 16-step grayscale strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        for (i in 0 until 16) {
                            val v = (i / 15f)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .background(Color(v, v, v))
                            )
                        }
                    }
                    // Smooth RGB color gradient
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Red,
                                        Color.Yellow,
                                        Color.Green,
                                        Color.Cyan,
                                        Color.Blue,
                                        Color.Magenta,
                                        Color.Red
                                    )
                                )
                            )
                    )
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(14.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Black.copy(alpha = 0.55f)
                ) {
                    IconButton(onClick = { mode = ScreenTestMode.MENU }) {
                        Icon(Icons.Rounded.Close, contentDescription = "退出检测", tint = Color.White)
                    }
                }
            }
        }

        ScreenTestMode.TOUCH_GRID -> {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0E1117))
            ) {
                val isLandscape = maxWidth > maxHeight
                val cols = if (isLandscape) 15 else 9
                val rows = if (isLandscape) 9 else 15
                val touched = remember(cols, rows) {
                    mutableStateListOf<Boolean>().apply { repeat(cols * rows) { add(false) } }
                }
                val outlineColor = MaterialTheme.colorScheme.outline

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(cols, rows) {
                            fun markAt(pos: Offset) {
                                if (size.width <= 0 || size.height <= 0) return
                                val c = ((pos.x / size.width) * cols).toInt().coerceIn(0, cols - 1)
                                val r = ((pos.y / size.height) * rows).toInt().coerceIn(0, rows - 1)
                                touched[r * cols + c] = true
                            }
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                markAt(down.position)
                                do {
                                    val event = awaitPointerEvent()
                                    event.changes.forEach { change ->
                                        if (change.pressed) {
                                            markAt(change.position)
                                            change.consume()
                                        }
                                    }
                                } while (event.changes.any { it.pressed })
                            }
                        }
                        .testTag("screen_tester_touch_canvas")
                ) {
                    val cellW = size.width / cols
                    val cellH = size.height / rows
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            val idx = r * cols + c
                            if (touched[idx]) {
                                drawRect(
                                    color = AccentEmerald.copy(alpha = 0.72f),
                                    topLeft = Offset(c * cellW, r * cellH),
                                    size = Size(cellW, cellH)
                                )
                            }
                            drawRect(
                                color = outlineColor.copy(alpha = 0.35f),
                                topLeft = Offset(c * cellW, r * cellH),
                                size = Size(cellW, cellH),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val hitCount = touched.count { it }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.65f)
                    ) {
                        Text(
                            text = "已测 $hitCount/${cols * rows}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.65f)
                    ) {
                        IconButton(onClick = { mode = ScreenTestMode.MENU }) {
                            Icon(Icons.Rounded.Close, contentDescription = "退出检测", tint = Color.White)
                        }
                    }
                }
            }
        }

        ScreenTestMode.MENU -> {
            Scaffold(
                topBar = {
                    ToolTopAppBar(
                        title = "屏幕检测",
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
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 580.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TestOptionCard(
                            icon = Icons.Rounded.Palette,
                            accent = BrandIndigo,
                            title = "纯色坏点与漏光检测",
                            subtitle = "全屏切换红、绿、蓝、白、黑等纯色，检查坏点、亮点与屏幕均匀度",
                            tag = "test_mode_solid",
                            onClick = {
                                colorIndex = 0
                                mode = ScreenTestMode.SOLID_COLORS
                            }
                        )
                        TestOptionCard(
                            icon = Icons.Rounded.Gradient,
                            accent = AccentCyan,
                            title = "灰阶与色彩过渡检测",
                            subtitle = "16 级灰阶条与全彩平滑渐变，排查色阶断层与偏色问题",
                            tag = "test_mode_grayscale",
                            onClick = { mode = ScreenTestMode.GRAYSCALE }
                        )
                        TestOptionCard(
                            icon = Icons.Rounded.GridOn,
                            accent = AccentEmerald,
                            title = "全屏触控网格检测",
                            subtitle = "全屏滑动涂满网格，检查边缘断触或触控失灵区域",
                            tag = "test_mode_touch",
                            onClick = { mode = ScreenTestMode.TOUCH_GRID }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TestOptionCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = RoundedCornerShape(14.dp),
                color = accent.copy(alpha = 0.14f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
