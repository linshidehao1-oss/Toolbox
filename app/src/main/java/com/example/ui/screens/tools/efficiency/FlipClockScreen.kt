package com.example.ui.screens.tools.efficiency

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun FlipClockScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    var use24Hour by rememberSaveable { mutableStateOf(true) }
    var showSeconds by rememberSaveable { mutableStateOf(true) }
    var darkCardStyle by rememberSaveable { mutableStateOf(true) }
    var immersiveMode by rememberSaveable { mutableStateOf(false) }
    var forceLandscapeInFullscreen by rememberSaveable { mutableStateOf(true) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val context = LocalContext.current
    val activity = remember(context) { context.findClockActivity() }
    val view = LocalView.current

    BackHandler(enabled = immersiveMode) {
        immersiveMode = false
    }

    DisposableEffect(view) {
        val prev = view.keepScreenOn
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = prev }
    }

    // Fullscreen desk clock automatically requests landscape & hides system bars
    DisposableEffect(immersiveMode, activity, view) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        if (immersiveMode) {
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

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(250L)
        }
    }

    val calendar = remember(nowMillis) {
        Calendar.getInstance().apply { timeInMillis = nowMillis }
    }
    val rawHour = calendar.get(Calendar.HOUR_OF_DAY)
    val amPm = if (rawHour < 12) "AM" else "PM"
    val displayHour = if (use24Hour) rawHour else {
        val h = rawHour % 12
        if (h == 0) 12 else h
    }
    val minute = calendar.get(Calendar.MINUTE)
    val second = calendar.get(Calendar.SECOND)

    val dateFormatter = remember {
        SimpleDateFormat("yyyy年MM月dd日 EEEE", Locale.CHINA)
    }
    val dateText = dateFormatter.format(calendar.time)

    val screenBg = if (immersiveMode && darkCardStyle) Color(0xFF0A0B0F) else MaterialTheme.colorScheme.background
    val cardBg = if (darkCardStyle) Color(0xFF171920) else Color(0xFFFFFFFF)
    val cardFg = if (darkCardStyle) Color(0xFFF5F7FA) else Color(0xFF14161D)
    val dividerColor = if (darkCardStyle) Color(0xFF0A0B0E) else Color(0xFFE5E7EB)

    Scaffold(
        containerColor = screenBg,
        topBar = {
            if (!immersiveMode) {
                ToolTopAppBar(
                    title = "数字时钟",
                    isFavorite = isFavorite,
                    hapticEnabled = hapticEnabled,
                    onBack = onBack,
                    onToggleFavorite = onToggleFavorite,
                    actions = {
                        IconButton(
                            onClick = { immersiveMode = true },
                            modifier = Modifier.testTag("clock_fullscreen_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fullscreen,
                                contentDescription = "全屏横屏时钟"
                            )
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        if (immersiveMode) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(screenBg)
                    .padding(innerPadding)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { immersiveMode = false }
                    .testTag("clock_immersive_overlay")
            ) {
                val isDevicePortrait = maxHeight > maxWidth
                val shouldRotate90 = isDevicePortrait && forceLandscapeInFullscreen
                val effectiveWidth = if (shouldRotate90) maxHeight else maxWidth
                val effectiveHeight = if (shouldRotate90) maxWidth else maxHeight

                val fullscreenContent: @Composable () -> Unit = {
                    FullscreenFlipClockContent(
                        displayHour = displayHour,
                        minute = minute,
                        second = second,
                        amPm = amPm,
                        use24Hour = use24Hour,
                        showSeconds = showSeconds,
                        dateText = dateText,
                        darkCardStyle = darkCardStyle,
                        cardBg = cardBg,
                        cardFg = cardFg,
                        dividerColor = dividerColor,
                        availableWidth = effectiveWidth,
                        availableHeight = effectiveHeight
                    )
                }

                if (shouldRotate90) {
                    Layout(
                        content = fullscreenContent,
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
                    fullscreenContent()
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val badgeBg = if (darkCardStyle) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.12f)
                    val badgeFg = if (darkCardStyle) Color.White else Color(0xFF14161D)
                    if (isDevicePortrait) {
                        Surface(
                            shape = CircleShape,
                            color = badgeBg
                        ) {
                            IconButton(onClick = { forceLandscapeInFullscreen = !forceLandscapeInFullscreen }) {
                                Icon(
                                    imageVector = Icons.Rounded.ScreenRotation,
                                    contentDescription = "切换横竖屏显示",
                                    tint = badgeFg
                                )
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = badgeBg
                    ) {
                        IconButton(onClick = { immersiveMode = false }) {
                            Icon(
                                imageVector = Icons.Rounded.FullscreenExit,
                                contentDescription = "退出全屏",
                                tint = badgeFg
                            )
                        }
                    }
                }
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                val isWide = maxWidth >= 520.dp
                val isCompactHeight = maxHeight < 460.dp
                val digitFontSize = when {
                    isWide && !showSeconds -> 108.sp
                    isWide && showSeconds -> 82.sp
                    !showSeconds -> 74.sp
                    else -> 54.sp
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                        .verticalScroll(rememberScrollState())
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { immersiveMode = true }
                        .padding(horizontal = 16.dp, vertical = if (isCompactHeight) 8.dp else 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        FilterChip(
                            selected = use24Hour,
                            onClick = { use24Hour = !use24Hour },
                            label = { Text(if (use24Hour) "24小时制" else "12小时制") },
                            modifier = Modifier.testTag("clock_format_chip")
                        )
                        FilterChip(
                            selected = showSeconds,
                            onClick = { showSeconds = !showSeconds },
                            label = { Text(if (showSeconds) "显示秒数" else "隐藏秒数") },
                            modifier = Modifier.testTag("clock_seconds_chip")
                        )
                        FilterChip(
                            selected = darkCardStyle,
                            onClick = { darkCardStyle = !darkCardStyle },
                            label = { Text(if (darkCardStyle) "深色翻页" else "浅色翻页") },
                            modifier = Modifier.testTag("clock_theme_chip")
                        )
                    }

                    Spacer(modifier = Modifier.height(if (isCompactHeight) 10.dp else 20.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (!use24Hour) {
                            Text(
                                text = amPm,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FlipDigitCard(
                                value = displayHour.toString().padStart(2, '0'),
                                label = "时",
                                fontSize = digitFontSize,
                                verticalPad = if (isCompactHeight) 16.dp else 26.dp,
                                cardBg = cardBg,
                                cardFg = cardFg,
                                dividerColor = dividerColor,
                                modifier = Modifier.weight(1f)
                            )
                            FlipDigitCard(
                                value = minute.toString().padStart(2, '0'),
                                label = "分",
                                fontSize = digitFontSize,
                                verticalPad = if (isCompactHeight) 16.dp else 26.dp,
                                cardBg = cardBg,
                                cardFg = cardFg,
                                dividerColor = dividerColor,
                                modifier = Modifier.weight(1f)
                            )
                            if (showSeconds) {
                                FlipDigitCard(
                                    value = second.toString().padStart(2, '0'),
                                    label = "秒",
                                    fontSize = digitFontSize,
                                    verticalPad = if (isCompactHeight) 16.dp else 26.dp,
                                    cardBg = cardBg,
                                    cardFg = cardFg,
                                    dividerColor = dividerColor,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(if (isCompactHeight) 12.dp else 22.dp))
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("clock_date_text")
                        )
                    }

                    Spacer(modifier = Modifier.height(if (isCompactHeight) 10.dp else 20.dp))

                    Text(
                        text = "点击时钟进入横屏沉浸全屏 · 屏幕常亮已开启",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun FullscreenFlipClockContent(
    displayHour: Int,
    minute: Int,
    second: Int,
    amPm: String,
    use24Hour: Boolean,
    showSeconds: Boolean,
    dateText: String,
    darkCardStyle: Boolean,
    cardBg: Color,
    cardFg: Color,
    dividerColor: Color,
    availableWidth: Dp,
    availableHeight: Dp
) {
    val widthBasedSize = availableWidth.value / (if (showSeconds) 5.2f else 3.4f)
    val heightBasedSize = availableHeight.value * 0.36f
    val digitFontSize = minOf(widthBasedSize, heightBasedSize).coerceIn(48f, 156f).sp
    val cardVerticalPad = (availableHeight * 0.08f).coerceIn(16.dp, 40.dp)
    val hintFg = if (darkCardStyle) Color.White else MaterialTheme.colorScheme.onBackground

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(4.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 880.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (!use24Hour) {
                Text(
                    text = amPm,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlipDigitCard(
                    value = displayHour.toString().padStart(2, '0'),
                    label = "时",
                    fontSize = digitFontSize,
                    verticalPad = cardVerticalPad,
                    cardBg = cardBg,
                    cardFg = cardFg,
                    dividerColor = dividerColor,
                    modifier = Modifier.weight(1f)
                )
                FlipDigitCard(
                    value = minute.toString().padStart(2, '0'),
                    label = "分",
                    fontSize = digitFontSize,
                    verticalPad = cardVerticalPad,
                    cardBg = cardBg,
                    cardFg = cardFg,
                    dividerColor = dividerColor,
                    modifier = Modifier.weight(1f)
                )
                if (showSeconds) {
                    FlipDigitCard(
                        value = second.toString().padStart(2, '0'),
                        label = "秒",
                        fontSize = digitFontSize,
                        verticalPad = cardVerticalPad,
                        cardBg = cardBg,
                        cardFg = cardFg,
                        dividerColor = dividerColor,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = dateText,
                style = MaterialTheme.typography.titleMedium,
                color = hintFg.copy(alpha = 0.68f),
                modifier = Modifier.testTag("clock_date_text")
            )
        }

        Text(
            text = "轻触屏幕退出沉浸全屏",
            style = MaterialTheme.typography.bodySmall,
            color = hintFg.copy(alpha = 0.42f)
        )
    }
}

@Composable
private fun FlipDigitCard(
    value: String,
    label: String,
    fontSize: TextUnit,
    verticalPad: Dp,
    cardBg: Color,
    cardFg: Color,
    dividerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = cardBg,
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = verticalPad, horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = value,
                transitionSpec = {
                    (slideInVertically { -it / 3 } + fadeIn())
                        .togetherWith(slideOutVertically { it / 3 } + fadeOut())
                },
                label = "flip_digit"
            ) { target ->
                Text(
                    text = target,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = fontSize,
                    color = cardFg,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFeatureSettings = "tnum"
                    )
                )
            }
            HorizontalDivider(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center),
                thickness = 2.dp,
                color = dividerColor.copy(alpha = 0.78f)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(top = 6.dp, end = 6.dp)
                    .background(Color.Transparent)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = cardFg.copy(alpha = 0.45f)
                )
            }
        }
    }
}

private tailrec fun Context.findClockActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findClockActivity()
    else -> null
}
