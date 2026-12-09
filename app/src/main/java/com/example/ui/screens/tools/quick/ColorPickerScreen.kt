package com.example.ui.screens.tools.quick

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentSky
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

fun calculateContrastRatio(colorA: Color, colorB: Color): Double {
    val l1 = colorA.luminance().toDouble()
    val l2 = colorB.luminance().toDouble()
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return (lighter + 0.05) / (darker + 0.05)
}

fun wcagBadge(ratio: Double): String = when {
    ratio >= 7.0 -> "AAA 极佳"
    ratio >= 4.5 -> "AA 清晰"
    ratio >= 3.0 -> "AA 大字"
    else -> "对比偏低"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorPickerScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var red by remember { mutableIntStateOf(47) }
    var green by remember { mutableIntStateOf(86) }
    var blue by remember { mutableIntStateOf(203) }

    val activeColor = Color(red, green, blue)
    val hexCode = String.format(Locale.US, "#%02X%02X%02X", red, green, blue)
    val rgbCode = "rgb($red, $green, $blue)"

    val hsv = remember(red, green, blue) {
        FloatArray(3).also { android.graphics.Color.RGBToHSV(red, green, blue, it) }
    }
    val hsvCode = String.format(
        Locale.US,
        "hsv(%d°, %d%%, %d%%)",
        hsv[0].roundToInt(),
        (hsv[1] * 100).roundToInt(),
        (hsv[2] * 100).roundToInt()
    )

    val whiteContrast = calculateContrastRatio(activeColor, Color.White)
    val blackContrast = calculateContrastRatio(activeColor, Color.Black)
    val previewForeground = if (whiteContrast >= blackContrast) Color.White else Color.Black

    val curatedSwatches = remember {
        listOf(
            "品牌蓝" to Color(0xFF2F56CB),
            "翡翠绿" to Color(0xFF12B886),
            "珊瑚红" to Color(0xFFFA5252),
            "琥珀金" to Color(0xFFF59F00),
            "极光紫" to Color(0xFF7950F2),
            "天际青" to Color(0xFF15AABF),
            "玫瑰粉" to Color(0xFFE64980),
            "活力橙" to Color(0xFFFD7E14),
            "墨石灰" to Color(0xFF1E2430),
            "雪雾白" to Color(0xFFF3F6FB)
        )
    }

    fun copyValue(label: String, value: String) {
        clipboard.setText(AnnotatedString(value))
        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar("已复制 $label：$value")
        }
    }

    @Composable
    fun PreviewAndContrastCard() {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp),
                shape = RoundedCornerShape(22.dp),
                color = activeColor,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                shadowElevation = 2.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Column(modifier = Modifier.align(Alignment.BottomStart)) {
                        Text(
                            text = hexCode,
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.headlineLarge,
                            color = previewForeground,
                            modifier = Modifier.testTag("color_picker_hex_text")
                        )
                        Text(
                            text = "$rgbCode · $hsvCode",
                            style = MaterialTheme.typography.bodySmall,
                            color = previewForeground.copy(alpha = 0.85f)
                        )
                    }
                    IconButton(
                        onClick = { copyValue("HEX", hexCode) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .testTag("color_picker_copy_hex")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "复制HEX",
                            tint = previewForeground
                        )
                    }
                }
            }

            // Copy format pills & WCAG contrast card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FormatCopyRow("HEX", hexCode, Modifier.weight(1f)) { copyValue("HEX", hexCode) }
                        FormatCopyRow("RGB", rgbCode, Modifier.weight(1f)) { copyValue("RGB", rgbCode) }
                        FormatCopyRow("HSV", hsvCode, Modifier.weight(1f)) { copyValue("HSV", hsvCode) }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ContrastBadgeBox(
                            title = "白字对比度",
                            ratio = whiteContrast,
                            bgColor = activeColor,
                            fgColor = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        ContrastBadgeBox(
                            title = "黑字对比度",
                            ratio = blackContrast,
                            bgColor = activeColor,
                            fgColor = Color.Black,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun SlidersAndSwatchesCard() {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("RGB 通道调色", style = MaterialTheme.typography.titleMedium)
                    OutlinedButton(
                        onClick = {
                            red = Random.nextInt(256)
                            green = Random.nextInt(256)
                            blue = Random.nextInt(256)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("color_picker_random_button")
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("随机灵感")
                    }
                }

                ChannelSliderRow("R", red, AccentCoral) { red = it }
                ChannelSliderRow("G", green, AccentEmerald) { green = it }
                ChannelSliderRow("B", blue, AccentSky) { blue = it }

                Text("常用配色板", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    curatedSwatches.forEach { (name, swatch) ->
                        val sr = (swatch.red * 255f).roundToInt()
                        val sg = (swatch.green * 255f).roundToInt()
                        val sb = (swatch.blue * 255f).roundToInt()
                        val selected = sr == red && sg == green && sb == blue
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable {
                                red = sr
                                green = sg
                                blue = sb
                            }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape
                                    )
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            ToolTopAppBar(
                title = "取色板",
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
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val isLandscape = maxWidth > maxHeight && maxWidth >= 520.dp
            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 960.dp)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        PreviewAndContrastCard()
                    }
                    Column(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        SlidersAndSwatchesCard()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 580.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PreviewAndContrastCard()
                    SlidersAndSwatchesCard()
                }
            }
        }
    }
}

@Composable
private fun ChannelSliderRow(
    label: String,
    value: Int,
    accent: Color,
    onValueChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            color = accent,
            modifier = Modifier.width(18.dp)
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent
            ),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value.toString().padStart(3, ' '),
            fontFamily = JetBrainsMonoFamily,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.width(34.dp)
        )
    }
}

@Composable
private fun FormatCopyRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ContrastBadgeBox(
    title: String,
    ratio: Double,
    bgColor: Color,
    fgColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = fgColor.copy(alpha = 0.85f))
            Text(
                text = String.format(Locale.US, "%.2f : 1 (%s)", ratio, wcagBadge(ratio)),
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = fgColor
            )
        }
    }
}
