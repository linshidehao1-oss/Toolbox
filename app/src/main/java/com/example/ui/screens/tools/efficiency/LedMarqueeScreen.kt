package com.example.ui.screens.tools.efficiency

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentRose
import kotlinx.coroutines.delay

@Composable
fun LedMarqueeScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    var text by rememberSaveable { mutableStateOf("你好世界！欢迎使用轻巧工具箱 ✨") }
    var textColor by remember { mutableStateOf(AccentAmber) }
    var speed by rememberSaveable { mutableFloatStateOf(160f) }
    var fontSizeSp by rememberSaveable { mutableFloatStateOf(52f) }
    var fullScreenMode by rememberSaveable { mutableStateOf(false) }
    var forceLandscapeText by rememberSaveable { mutableStateOf(true) }

    var containerWidthPx by remember { mutableFloatStateOf(1000f) }
    var textWidthPx by remember { mutableFloatStateOf(600f) }
    var offsetX by remember { mutableFloatStateOf(1000f) }

    val colorChoices = remember {
        listOf(
            Color.White,
            AccentAmber,
            AccentCyan,
            AccentEmerald,
            AccentRose,
            AccentCoral
        )
    }

    val quickPhrases = remember {
        listOf("接机在此 ✨", "加油必胜！", "保持安静 🤫", "生日快乐 🎂")
    }

    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val view = LocalView.current

    BackHandler(enabled = fullScreenMode) {
        fullScreenMode = false
    }

    DisposableEffect(view) {
        val prev = view.keepScreenOn
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = prev }
    }

    DisposableEffect(fullScreenMode, activity, view) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        if (fullScreenMode) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            controller?.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    LaunchedEffect(text, speed, containerWidthPx, textWidthPx, fullScreenMode, forceLandscapeText) {
        offsetX = containerWidthPx
        while (true) {
            delay(16L)
            offsetX -= (speed * 0.016f)
            if (offsetX < -textWidthPx) {
                offsetX = containerWidthPx
            }
        }
    }

    Scaffold(
        containerColor = if (fullScreenMode) Color(0xFF0B0D12) else MaterialTheme.colorScheme.background,
        topBar = {
            if (!fullScreenMode) {
                ToolTopAppBar(
                    title = "手持弹幕",
                    isFavorite = isFavorite,
                    hapticEnabled = hapticEnabled,
                    onBack = onBack,
                    onToggleFavorite = onToggleFavorite,
                    actions = {
                        IconButton(onClick = { fullScreenMode = true }) {
                            Icon(Icons.Rounded.Fullscreen, contentDescription = "全屏横屏灯牌")
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (fullScreenMode) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0B0D12))
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { fullScreenMode = false }
                        .testTag("marquee_fullscreen_overlay")
                ) {
                    val isDevicePortrait = maxHeight > maxWidth
                    val shouldRotate90 = isDevicePortrait && forceLandscapeText

                    if (shouldRotate90) {
                        // Rotate marquee 90 degrees so text scrolls along the full vertical long edge!
                        Layout(
                            content = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clipToBounds()
                                        .onSizeChanged { containerWidthPx = it.width.toFloat() },
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = text.ifBlank { "请输入弹幕文字" },
                                        color = textColor,
                                        fontSize = (fontSizeSp * 1.4f).sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier
                                            .onSizeChanged { textWidthPx = it.width.toFloat() }
                                            .graphicsLayer { translationX = offsetX }
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { rotationZ = 90f }
                        ) { measurables, constraints ->
                            val swappedConstraints = Constraints.fixed(
                                width = constraints.maxHeight,
                                height = constraints.maxWidth
                            )
                            val placeable = measurables.first().measure(swappedConstraints)
                            layout(constraints.maxWidth, constraints.maxHeight) {
                                val x = (constraints.maxWidth - placeable.width) / 2
                                val y = (constraints.maxHeight - placeable.height) / 2
                                placeable.place(x, y)
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clipToBounds()
                                .onSizeChanged { containerWidthPx = it.width.toFloat() },
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = text.ifBlank { "请输入弹幕文字" },
                                color = textColor,
                                fontSize = (fontSizeSp * 1.4f).sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .onSizeChanged { textWidthPx = it.width.toFloat() }
                                    .graphicsLayer { translationX = offsetX }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isDevicePortrait) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                IconButton(onClick = { forceLandscapeText = !forceLandscapeText }) {
                                    Icon(
                                        imageVector = Icons.Rounded.ScreenRotation,
                                        contentDescription = "切换横竖排文字",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            IconButton(onClick = { fullScreenMode = false }) {
                                Icon(
                                    imageVector = Icons.Rounded.FullscreenExit,
                                    contentDescription = "退出全屏",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .clickable { fullScreenMode = true },
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xFF0B0D12),
                        shadowElevation = 4.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clipToBounds()
                                .onSizeChanged { containerWidthPx = it.width.toFloat() },
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = text.ifBlank { "请输入弹幕文字" },
                                color = textColor,
                                fontSize = fontSizeSp.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .onSizeChanged { textWidthPx = it.width.toFloat() }
                                    .graphicsLayer { translationX = offsetX }
                                    .testTag("marquee_display_text")
                            )
                            Text(
                                text = "点击灯牌进入横屏全屏模式",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 10.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickPhrases.forEach { phrase ->
                            FilterChip(
                                selected = text == phrase,
                                onClick = { text = phrase },
                                label = { Text(phrase) }
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = text,
                                onValueChange = { text = it },
                                label = { Text("弹幕内容") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("marquee_text_input")
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("速度", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(48.dp))
                                Slider(
                                    value = speed,
                                    onValueChange = { speed = it },
                                    valueRange = 60f..380f,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("字号", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(48.dp))
                                Slider(
                                    value = fontSizeSp,
                                    onValueChange = { fontSizeSp = it },
                                    valueRange = 28f..88f,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("文字颜色", style = MaterialTheme.typography.labelMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    colorChoices.forEach { color ->
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(color)
                                                .border(
                                                    width = if (textColor == color) 3.dp else 1.dp,
                                                    color = if (textColor == color) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.4f),
                                                    shape = CircleShape
                                                )
                                                .clickable { textColor = color }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

