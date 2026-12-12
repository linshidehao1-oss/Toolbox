package com.example.ui.screens.tools.efficiency

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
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
import kotlin.math.roundToInt

private enum class MarqueeStyleOption(
    val key: String,
    val label: String,
    val fontFamily: FontFamily,
    val fontWeight: FontWeight
) {
    BOLD_SANS("bold_sans", "醒目粗黑", FontFamily.SansSerif, FontWeight.Black),
    SERIF("serif", "国风宋体", FontFamily.Serif, FontWeight.Bold),
    ITALIC_RACING("italic_racing", "疾风斜体", FontFamily.SansSerif, FontWeight.Black),
    NEON_OUTLINE("neon_outline", "空心霓虹", FontFamily.SansSerif, FontWeight.Bold),
    LED_MATRIX("led_matrix", "LED点阵", FontFamily.SansSerif, FontWeight.Black),
    RETRO_3D("retro_3d", "立体宽距", FontFamily.Serif, FontWeight.Black);

    companion object {
        fun fromKey(key: String): MarqueeStyleOption =
            entries.firstOrNull { it.key == key } ?: BOLD_SANS
    }
}

private data class MarqueeBgOption(val name: String, val color: Color)

@Composable
fun LedMarqueeScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    var text by rememberSaveable { mutableStateOf("你好世界！欢迎使用轻巧工具箱 ✨") }
    var selectedTextColorIdx by rememberSaveable { mutableIntStateOf(1) }
    var selectedBgIdx by rememberSaveable { mutableIntStateOf(0) }
    var speedDpPerSec by rememberSaveable { mutableFloatStateOf(220f) }
    var fontSizeSp by rememberSaveable { mutableFloatStateOf(64f) }
    var fitScreenSize by rememberSaveable { mutableStateOf(false) }
    var isPaused by rememberSaveable { mutableStateOf(false) }
    var blinkEnabled by rememberSaveable { mutableStateOf(false) }
    var selectedStyleKey by rememberSaveable { mutableStateOf(MarqueeStyleOption.BOLD_SANS.key) }
    var fullScreenMode by rememberSaveable { mutableStateOf(false) }
    var forceLandscapeText by rememberSaveable { mutableStateOf(true) }

    val colorChoices = remember {
        listOf(
            Color.White,
            AccentAmber,
            AccentCyan,
            AccentEmerald,
            AccentRose,
            AccentCoral,
            Color(0xFFFACC15),
            Color(0xFFC084FC),
            Color(0xFF38BDF8)
        )
    }

    val bgChoices = remember {
        listOf(
            MarqueeBgOption("纯黑", Color(0xFF0B0D12)),
            MarqueeBgOption("深蓝", Color(0xFF081533)),
            MarqueeBgOption("暗红", Color(0xFF2B0813)),
            MarqueeBgOption("霓紫", Color(0xFF1A0930)),
            MarqueeBgOption("墨绿", Color(0xFF07231A)),
            MarqueeBgOption("暗金", Color(0xFF241706)),
            MarqueeBgOption("深青", Color(0xFF062129)),
            MarqueeBgOption("夜岩", Color(0xFF1E2430))
        )
    }

    val quickPhrases = remember {
        listOf("接机在此 ✨", "加油必胜！", "保持安静 🤫", "生日快乐 🎂")
    }

    val textColor = colorChoices[selectedTextColorIdx.coerceIn(0, colorChoices.lastIndex)]
    val boardBgColor = bgChoices[selectedBgIdx.coerceIn(0, bgChoices.lastIndex)].color
    val selectedStyle = MarqueeStyleOption.fromKey(selectedStyleKey)

    val blinkTransition = rememberInfiniteTransition(label = "marquee_blink")
    val blinkAlpha by blinkTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 420),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blink_alpha"
    )
    val effectiveTextColor = if (blinkEnabled) textColor.copy(alpha = blinkAlpha) else textColor

    var containerWidthPx by remember { mutableFloatStateOf(1000f) }
    var textWidthPx by remember { mutableFloatStateOf(600f) }
    var offsetX by remember { mutableFloatStateOf(1000f) }

    val density = LocalDensity.current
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

    val gapPx = with(density) { 36.dp.toPx() }

    // Frame-accurate silky 60/120fps seamless marquee scrolling in dp/sec
    LaunchedEffect(
        text,
        speedDpPerSec,
        isPaused,
        containerWidthPx,
        textWidthPx,
        fullScreenMode,
        forceLandscapeText,
        selectedStyleKey,
        fontSizeSp,
        fitScreenSize
    ) {
        if (isPaused) {
            // Center horizontally if short, or keep readable start position
            offsetX = if (textWidthPx <= containerWidthPx) {
                (containerWidthPx - textWidthPx) / 2f
            } else {
                0f
            }
            return@LaunchedEffect
        }
        val cycleWidth = (textWidthPx + gapPx).coerceAtLeast(100f)
        if (offsetX > containerWidthPx || offsetX < -cycleWidth) {
            offsetX = containerWidthPx * 0.85f
        }
        val speedPxPerSec = with(density) { speedDpPerSec.dp.toPx() }
        var lastFrameNanos = withFrameNanos { it }
        while (true) {
            val frameNanos = withFrameNanos { it }
            val dt = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastFrameNanos = frameNanos
            offsetX -= speedPxPerSec * dt
            while (offsetX <= -cycleWidth) {
                offsetX += cycleWidth
            }
        }
    }

    Scaffold(
        containerColor = if (fullScreenMode) boardBgColor else MaterialTheme.colorScheme.background,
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
                        .background(boardBgColor)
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
                    val shortSideDp = minOf(maxWidth, maxHeight).value
                    val maxFullFont = (shortSideDp * 0.72f).coerceAtLeast(36f)
                    val fullScreenFontSize = if (fitScreenSize) {
                        (shortSideDp * 0.62f).coerceIn(80f, 260f).sp
                    } else {
                        (fontSizeSp * 1.45f).coerceIn(36f, maxFullFont).sp
                    }

                    if (shouldRotate90) {
                        Layout(
                            content = {
                                MarqueeScrollingTrack(
                                    text = text.ifBlank { "请输入弹幕文字" },
                                    textColor = effectiveTextColor,
                                    boardBgColor = boardBgColor,
                                    fontSize = fullScreenFontSize,
                                    styleOption = selectedStyle,
                                    offsetX = offsetX,
                                    gapPx = gapPx,
                                    isPaused = isPaused,
                                    onContainerWidth = { containerWidthPx = it },
                                    onTextWidth = { textWidthPx = it }
                                )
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
                        MarqueeScrollingTrack(
                            text = text.ifBlank { "请输入弹幕文字" },
                            textColor = effectiveTextColor,
                            boardBgColor = boardBgColor,
                            fontSize = fullScreenFontSize,
                            styleOption = selectedStyle,
                            offsetX = offsetX,
                            gapPx = gapPx,
                            isPaused = isPaused,
                            onContainerWidth = { containerWidthPx = it },
                            onTextWidth = { textWidthPx = it }
                        )
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            IconButton(onClick = { isPaused = !isPaused }) {
                                Icon(
                                    imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = if (isPaused) "继续滚动" else "暂停滚动",
                                    tint = Color.White
                                )
                            }
                        }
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
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val isLandscape = maxWidth > maxHeight && maxWidth >= 520.dp

                    val previewBoard: @Composable (Modifier) -> Unit = { boardModifier ->
                        Surface(
                            modifier = boardModifier.clickable { fullScreenMode = true },
                            shape = RoundedCornerShape(24.dp),
                            color = boardBgColor,
                            shadowElevation = 4.dp
                        ) {
                            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                val maxPreviewFont = (maxHeight.value * 0.65f).coerceAtLeast(24f)
                                val previewFontSize = if (fitScreenSize) {
                                    (maxHeight.value * 0.52f).coerceIn(48f, 170f).sp
                                } else {
                                    fontSizeSp.coerceIn(24f, maxPreviewFont).sp
                                }
                                MarqueeScrollingTrack(
                                    text = text.ifBlank { "请输入弹幕文字" },
                                    textColor = effectiveTextColor,
                                    boardBgColor = boardBgColor,
                                    fontSize = previewFontSize,
                                    styleOption = selectedStyle,
                                    offsetX = offsetX,
                                    gapPx = gapPx,
                                    isPaused = isPaused,
                                    onContainerWidth = { containerWidthPx = it },
                                    onTextWidth = { textWidthPx = it },
                                    textTagName = "marquee_display_text"
                                )
                                Text(
                                    text = "点击灯牌进入横屏全屏模式",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.48f),
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 10.dp)
                                )
                            }
                        }
                    }

                    val phraseStrip: @Composable () -> Unit = {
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
                    }

                    val controlCard: @Composable (Modifier) -> Unit = { cardModifier ->
                        Surface(
                            modifier = cardModifier,
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = text,
                                    onValueChange = { text = it },
                                    label = { Text("弹幕内容") },
                                    trailingIcon = {
                                        if (text.isNotEmpty()) {
                                            IconButton(onClick = { text = "" }) {
                                                Icon(Icons.Rounded.Close, contentDescription = "清空弹幕")
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("marquee_text_input")
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = fitScreenSize,
                                        onClick = { fitScreenSize = !fitScreenSize },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.FitScreen,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text("铺满屏幕") },
                                        modifier = Modifier.testTag("marquee_fit_screen_chip")
                                    )
                                    FilterChip(
                                        selected = isPaused,
                                        onClick = { isPaused = !isPaused },
                                        leadingIcon = {
                                            Icon(
                                                if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text(if (isPaused) "静止中" else "滚动中") },
                                        modifier = Modifier.testTag("marquee_pause_chip")
                                    )
                                    FilterChip(
                                        selected = blinkEnabled,
                                        onClick = { blinkEnabled = !blinkEnabled },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.FlashOn,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text("闪烁灯效") },
                                        modifier = Modifier.testTag("marquee_blink_chip")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("字体", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(44.dp))
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        MarqueeStyleOption.entries.forEach { option ->
                                            FilterChip(
                                                selected = selectedStyleKey == option.key,
                                                onClick = { selectedStyleKey = option.key },
                                                label = {
                                                    Text(
                                                        text = option.label,
                                                        fontFamily = option.fontFamily,
                                                        fontWeight = option.fontWeight,
                                                        fontStyle = if (option == MarqueeStyleOption.ITALIC_RACING) FontStyle.Italic else FontStyle.Normal
                                                    )
                                                },
                                                modifier = Modifier.testTag("marquee_font_${option.key}")
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "速度",
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.width(44.dp)
                                    )
                                    Slider(
                                        value = speedDpPerSec,
                                        onValueChange = {
                                            isPaused = false
                                            speedDpPerSec = it
                                        },
                                        valueRange = 40f..650f,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("marquee_speed_slider")
                                    )
                                    Text(
                                        text = "${speedDpPerSec.roundToInt()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(34.dp)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "字号",
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.width(44.dp)
                                    )
                                    Slider(
                                        value = fontSizeSp,
                                        onValueChange = {
                                            fitScreenSize = false
                                            fontSizeSp = it
                                        },
                                        valueRange = 24f..160f,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("marquee_size_slider")
                                    )
                                    Text(
                                        text = if (fitScreenSize) "满屏" else "${fontSizeSp.roundToInt()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(34.dp)
                                    )
                                }

                                // Separate full-width scrollable row for Text Colors
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("颜色", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(44.dp))
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        colorChoices.forEachIndexed { idx, color ->
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(color)
                                                    .border(
                                                        width = if (selectedTextColorIdx == idx) 3.dp else 1.dp,
                                                        color = if (selectedTextColorIdx == idx) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.45f),
                                                        shape = CircleShape
                                                    )
                                                    .clickable { selectedTextColorIdx = idx }
                                                    .testTag("marquee_text_color_$idx")
                                            )
                                        }
                                    }
                                }

                                // Separate full-width scrollable row for Background Colors placed cleanly underneath
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("底色", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(44.dp))
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        bgChoices.forEachIndexed { idx, bg ->
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(bg.color)
                                                    .border(
                                                        width = if (selectedBgIdx == idx) 3.dp else 1.dp,
                                                        color = if (selectedBgIdx == idx) MaterialTheme.colorScheme.primary else Color.Gray.copy(alpha = 0.55f),
                                                        shape = CircleShape
                                                    )
                                                    .clickable { selectedBgIdx = idx }
                                                    .testTag("marquee_bg_color_$idx")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (isLandscape) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 960.dp)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(0.95f)
                                    .fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                previewBoard(
                                    Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                )
                                phraseStrip()
                            }
                            controlCard(
                                Modifier
                                    .weight(1.1f)
                                    .fillMaxHeight()
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 680.dp)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            previewBoard(
                                Modifier
                                    .fillMaxWidth()
                                    .weight(0.4f)
                            )
                            phraseStrip()
                            controlCard(
                                Modifier
                                    .fillMaxWidth()
                                    .weight(0.6f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MarqueeScrollingTrack(
    text: String,
    textColor: Color,
    boardBgColor: Color,
    fontSize: TextUnit,
    styleOption: MarqueeStyleOption,
    offsetX: Float,
    gapPx: Float,
    isPaused: Boolean,
    onContainerWidth: (Float) -> Unit,
    onTextWidth: (Float) -> Unit,
    textTagName: String? = null
) {
    var measuredContainerWidth by remember { mutableFloatStateOf(1000f) }
    var measuredTextWidth by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged {
                measuredContainerWidth = it.width.toFloat()
                onContainerWidth(measuredContainerWidth)
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val cycleWidth = (measuredTextWidth + gapPx).coerceAtLeast(100f)
        val copyCount = if (isPaused || measuredTextWidth <= 1f) {
            1
        } else {
            ((measuredContainerWidth / cycleWidth).toInt() + 2).coerceIn(2, 16)
        }

        for (index in 0 until copyCount) {
            val copyOffsetX = offsetX + index * cycleWidth
            if (index == 0 || copyOffsetX < measuredContainerWidth + 40f) {
                // wrapContentWidth(unbounded = true) guarantees full text measurement without clipping!
                Box(
                    modifier = Modifier
                        .wrapContentWidth(unbounded = true, align = Alignment.Start)
                        .then(
                            if (index == 0) {
                                Modifier.onSizeChanged {
                                    measuredTextWidth = it.width.toFloat()
                                    onTextWidth(measuredTextWidth)
                                }
                            } else {
                                Modifier
                            }
                        )
                        .graphicsLayer { translationX = copyOffsetX }
                        .let { if (index == 0 && textTagName != null) it.testTag(textTagName) else it }
                ) {
                    MarqueeTextDisplay(
                        text = text,
                        textColor = textColor,
                        boardBgColor = boardBgColor,
                        fontSize = fontSize,
                        styleOption = styleOption
                    )
                }
            }
        }
    }
}

@Composable
private fun MarqueeTextDisplay(
    text: String,
    textColor: Color,
    boardBgColor: Color,
    fontSize: TextUnit,
    styleOption: MarqueeStyleOption
) {
    val glowShadow = remember(textColor, styleOption) {
        when (styleOption) {
            MarqueeStyleOption.NEON_OUTLINE -> Shadow(
                color = textColor.copy(alpha = 0.85f),
                offset = Offset.Zero,
                blurRadius = 26f
            )
            MarqueeStyleOption.RETRO_3D -> Shadow(
                color = textColor.copy(alpha = 0.42f),
                offset = Offset(10f, 10f),
                blurRadius = 0f
            )
            else -> Shadow(
                color = textColor.copy(alpha = 0.55f),
                offset = Offset.Zero,
                blurRadius = 18f
            )
        }
    }

    val effectModifier = when (styleOption) {
        MarqueeStyleOption.ITALIC_RACING -> Modifier.drawWithContent {
            drawIntoCanvas { canvas ->
                canvas.save()
                canvas.translate(0f, size.height / 2f)
                canvas.skew(-0.26f, 0f)
                canvas.translate(0f, -size.height / 2f)
                drawContent()
                canvas.restore()
            }
        }
        MarqueeStyleOption.LED_MATRIX -> Modifier.drawWithContent {
            drawContent()
            val step = 4.5.dp.toPx()
            val strokeW = 1.5.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(boardBgColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = strokeW)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(boardBgColor, Offset(0f, y), Offset(size.width, y), strokeWidth = strokeW)
                y += step
            }
        }
        else -> Modifier
    }

    val textStyle = when (styleOption) {
        MarqueeStyleOption.NEON_OUTLINE -> TextStyle(
            color = textColor,
            fontSize = fontSize,
            fontFamily = styleOption.fontFamily,
            fontWeight = styleOption.fontWeight,
            drawStyle = Stroke(width = 5.5f, join = StrokeJoin.Round),
            shadow = glowShadow
        )
        MarqueeStyleOption.SERIF -> TextStyle(
            color = textColor,
            fontSize = fontSize,
            fontFamily = styleOption.fontFamily,
            fontWeight = styleOption.fontWeight,
            letterSpacing = 2.sp,
            shadow = glowShadow
        )
        MarqueeStyleOption.RETRO_3D -> TextStyle(
            color = textColor,
            fontSize = fontSize,
            fontFamily = styleOption.fontFamily,
            fontWeight = styleOption.fontWeight,
            letterSpacing = 5.sp,
            shadow = glowShadow
        )
        MarqueeStyleOption.ITALIC_RACING -> TextStyle(
            color = textColor,
            fontSize = fontSize,
            fontFamily = styleOption.fontFamily,
            fontWeight = styleOption.fontWeight,
            fontStyle = FontStyle.Italic,
            shadow = glowShadow
        )
        else -> TextStyle(
            color = textColor,
            fontSize = fontSize,
            fontFamily = styleOption.fontFamily,
            fontWeight = styleOption.fontWeight,
            shadow = glowShadow
        )
    }

    Box(
        modifier = Modifier
            .padding(horizontal = 14.dp)
            .then(effectModifier)
    ) {
        Text(
            text = text,
            style = textStyle,
            maxLines = 1,
            softWrap = false
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
