package com.example.ui.screens.tools.efficiency

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AccentAmber

private data class LightPreset(val name: String, val color: Color)

@Composable
fun FillLightScreen(
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val presets = remember {
        listOf(
            LightPreset("冷白", Color(0xFFF8FAFF)),
            LightPreset("自然", Color(0xFFFFF8EB)),
            LightPreset("暖黄", Color(0xFFFFE4A8)),
            LightPreset("柔粉", Color(0xFFFFD6E5)),
            LightPreset("夜灯", Color(0xFFFFB26B)),
            LightPreset("冰蓝", Color(0xFFD6EEFF))
        )
    }

    var selectedColorIdx by rememberSaveable { mutableStateOf(1) }
    var useWarmthSlider by rememberSaveable { mutableStateOf(false) }
    var warmthFraction by rememberSaveable { mutableFloatStateOf(0.5f) } // 0=warm 2700K, 1=cool 6500K
    var brightness by rememberSaveable { mutableFloatStateOf(0.85f) }
    var breathingMode by rememberSaveable { mutableStateOf(false) }
    var controlsVisible by rememberSaveable { mutableStateOf(true) }

    val selectedColor = presets[selectedColorIdx.coerceIn(0, presets.lastIndex)].color

    BackHandler(enabled = !controlsVisible) {
        controlsVisible = true
    }

    val transition = rememberInfiniteTransition(label = "fill_light_breath")
    val breathAlpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.62f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_alpha"
    )

    val baseColor = if (useWarmthSlider) {
        lerp(Color(0xFFFFBA6B), Color(0xFFF3F8FF), warmthFraction)
    } else {
        selectedColor
    }
    val displayColor = if (breathingMode) baseColor.copy(alpha = breathAlpha) else baseColor

    val context = LocalContext.current
    val activity = remember(context) { context.findFillLightActivity() }
    val view = LocalView.current

    DisposableEffect(activity, view) {
        val window = activity?.window
        val originalBrightness = window?.attributes?.screenBrightness ?: -1f
        val prevKeepOn = view.keepScreenOn
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = prevKeepOn
            window?.let { w ->
                val params = w.attributes
                params.screenBrightness = originalBrightness
                w.attributes = params
            }
        }
    }

    LaunchedEffect(brightness, activity) {
        activity?.window?.let { w ->
            val params = w.attributes
            params.screenBrightness = brightness.coerceIn(0.05f, 1f)
            w.attributes = params
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .background(displayColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { controlsVisible = !controlsVisible }
            .testTag("fill_light_canvas")
    ) {
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                val panelMaxHeight = (maxHeight - 76.dp).coerceAtLeast(140.dp)
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .widthIn(max = 560.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Black.copy(alpha = 0.45f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("fill_light_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "返回",
                                tint = Color.White
                            )
                        }
                        Text(
                            text = "补光灯 · 轻触屏幕隐藏面板",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Row {
                            IconButton(
                                onClick = { controlsVisible = false },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VisibilityOff,
                                    contentDescription = "隐藏控制栏",
                                    tint = Color.White
                                )
                            }
                            IconButton(
                                onClick = onToggleFavorite,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = "收藏",
                                    tint = if (isFavorite) AccentAmber else Color.White
                                )
                            }
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = 560.dp)
                        .heightIn(max = panelMaxHeight),
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Black.copy(alpha = 0.58f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BrightnessHigh,
                                    contentDescription = null,
                                    tint = Color.White
                                )
                                Text(
                                    text = "亮度 ${(brightness * 100).toInt()}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                            }
                            FilterChip(
                                selected = breathingMode,
                                onClick = { breathingMode = !breathingMode },
                                label = { Text("夜灯呼吸") }
                            )
                        }

                        Slider(
                            value = brightness,
                            onValueChange = { brightness = it },
                            valueRange = 0.1f..1f,
                            modifier = Modifier.testTag("fill_light_brightness_slider")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val kelvin = (2700 + (warmthFraction * 3800)).toInt()
                            Text(
                                text = if (useWarmthSlider) "无极色温 ${kelvin}K" else "无极色温调节",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = if (useWarmthSlider) "暖 → 冷" else "拖动启用",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f)
                            )
                        }
                        Slider(
                            value = warmthFraction,
                            onValueChange = {
                                useWarmthSlider = true
                                warmthFraction = it
                            }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            presets.forEachIndexed { idx, preset ->
                                val isSelected = !useWarmthSlider && selectedColorIdx == idx
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            useWarmthSlider = false
                                            selectedColorIdx = idx
                                        }
                                        .padding(4.dp)
                                        .testTag("fill_light_preset_${preset.name}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(preset.color)
                                            .border(
                                                width = if (isSelected) 3.dp else 1.dp,
                                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.4f),
                                                shape = CircleShape
                                            )
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = preset.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!controlsVisible) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(16.dp),
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.28f)
            ) {
                IconButton(onClick = { controlsVisible = true }) {
                    Icon(
                        imageVector = Icons.Rounded.Visibility,
                        contentDescription = "显示控制栏",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

private tailrec fun Context.findFillLightActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findFillLightActivity()
    else -> null
}

