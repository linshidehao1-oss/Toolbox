package com.example.ui.screens.tools.quick

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Sos
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val CHAR_TO_MORSE = mapOf(
    'A' to ".-", 'B' to "-...", 'C' to "-.-.", 'D' to "-..", 'E' to ".",
    'F' to "..-.", 'G' to "--.", 'H' to "....", 'I' to "..", 'J' to ".---",
    'K' to "-.-", 'L' to ".-..", 'M' to "--", 'N' to "-.", 'O' to "---",
    'P' to ".--.", 'Q' to "--.-", 'R' to ".-.", 'S' to "...", 'T' to "-",
    'U' to "..-", 'V' to "...-", 'W' to ".--", 'X' to "-..-", 'Y' to "-.--",
    'Z' to "--..",
    '0' to "-----", '1' to ".----", '2' to "..---", '3' to "...--", '4' to "....-",
    '5' to ".....", '6' to "-....", '7' to "--...", '8' to "---..", '9' to "----.",
    '.' to ".-.-.-", ',' to "--..--", '?' to "..--..", '!' to "-.-.--",
    '/' to "-..-.", '-' to "-....-", '@' to ".--.-."
)

private val MORSE_TO_CHAR = CHAR_TO_MORSE.entries.associate { (k, v) -> v to k }

fun encodeToMorse(input: String): String {
    if (input.isBlank()) return ""
    return input.trim()
        .uppercase()
        .split(Regex("\\s+"))
        .mapNotNull { word ->
            val encodedLetters = word.mapNotNull { CHAR_TO_MORSE[it] }
            if (encodedLetters.isEmpty()) null else encodedLetters.joinToString(" ")
        }
        .joinToString(" / ")
}

fun decodeFromMorse(morse: String): String {
    if (morse.isBlank()) return ""
    return morse.trim()
        .split(Regex("\\s*/\\s*"))
        .joinToString(" ") { wordCode ->
            wordCode.trim()
                .split(Regex("\\s+"))
                .map { symbol -> MORSE_TO_CHAR[symbol] ?: "?" }
                .joinToString("")
        }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MorseSosScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val cameraManager = remember(context) {
        context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    }
    val torchCameraId = remember(cameraManager) {
        runCatching {
            cameraManager?.cameraIdList?.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val isBack = chars.get(CameraCharacteristics.LENS_FACING) ==
                    CameraCharacteristics.LENS_FACING_BACK
                hasFlash && isBack
            } ?: cameraManager?.cameraIdList?.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
    }

    var textInput by remember { mutableStateOf("SOS") }
    var morseInput by remember { mutableStateOf(encodeToMorse("SOS")) }
    var dotMs by remember { mutableIntStateOf(160) }
    var isTransmitting by remember { mutableStateOf(false) }
    var isSosLoop by remember { mutableStateOf(false) }
    var lightOn by remember { mutableStateOf(false) }
    var torchUnavailableWarning by remember { mutableStateOf(false) }
    var activeJob by remember { mutableStateOf<Job?>(null) }

    fun setTorch(on: Boolean) {
        lightOn = on
        if (torchCameraId != null) {
            runCatching { cameraManager?.setTorchMode(torchCameraId, on) }
                .onSuccess { if (on) torchUnavailableWarning = false }
                .onFailure {
                    if (on) torchUnavailableWarning = true
                }
        }
    }

    fun stopTransmission() {
        activeJob?.cancel()
        activeJob = null
        isTransmitting = false
        isSosLoop = false
        setTorch(false)
    }

    DisposableEffect(isTransmitting, view) {
        val prev = view.keepScreenOn
        if (isTransmitting) view.keepScreenOn = true
        onDispose { view.keepScreenOn = prev }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                stopTransmission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            stopTransmission()
        }
    }

    fun startTransmission(codeToSend: String, loop: Boolean) {
        if (codeToSend.isBlank()) {
            scope.launch { snackbarHostState.showSnackbar("请先输入有效文本或电码") }
            return
        }
        stopTransmission()
        isTransmitting = true
        isSosLoop = loop
        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)

        activeJob = scope.launch {
            try {
                do {
                    val words = codeToSend.split("/")
                    for ((wIdx, word) in words.withIndex()) {
                        val letters = word.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                        for ((lIdx, letter) in letters.withIndex()) {
                            for ((sIdx, sym) in letter.withIndex()) {
                                if (!isActive) break
                                when (sym) {
                                    '.' -> {
                                        setTorch(true)
                                        delay(dotMs.toLong())
                                        setTorch(false)
                                    }
                                    '-' -> {
                                        setTorch(true)
                                        delay((dotMs * 3).toLong())
                                        setTorch(false)
                                    }
                                }
                                if (sIdx < letter.lastIndex) {
                                    delay(dotMs.toLong())
                                }
                            }
                            if (lIdx < letters.lastIndex) {
                                delay((dotMs * 3).toLong())
                            }
                        }
                        if (wIdx < words.lastIndex) {
                            delay((dotMs * 7).toLong())
                        }
                    }
                    if (loop && isActive) {
                        delay((dotMs * 7).toLong())
                    }
                } while (loop && isActive)
            } catch (_: CancellationException) {
                // normal stop
            } finally {
                setTorch(false)
                isTransmitting = false
                isSosLoop = false
            }
        }
    }

    @Composable
    fun BeaconCard() {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                shape = RoundedCornerShape(22.dp),
                color = if (lightOn) Color.White else Color(0xFF141824),
                border = BorderStroke(
                    width = if (lightOn) 2.dp else 1.dp,
                    color = if (isSosLoop) AccentCoral else AccentOrange.copy(alpha = 0.6f)
                )
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.FlashlightOn,
                            contentDescription = null,
                            tint = if (lightOn) AccentOrange else Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when {
                                torchUnavailableWarning -> "硬件闪光灯被占用，已切换屏幕光脉冲"
                                lightOn && isSosLoop -> "SOS 信号发射中"
                                lightOn -> "闪光信号发射中"
                                torchCameraId == null -> "屏幕脉冲光信号待命（无硬件闪光灯）"
                                isTransmitting -> "电码间隔中…"
                                else -> "就绪 · 后置闪光灯 + 屏幕同步脉冲"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (lightOn) Color.Black else Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (isSosLoop) stopTransmission() else startTransmission("... --- ...", loop = true)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSosLoop) AccentCoral else AccentOrange
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("morse_sos_loop_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = if (isSosLoop) Icons.Rounded.Stop else Icons.Rounded.Sos,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isSosLoop) "停止 SOS" else "SOS 循环求救")
                }

                OutlinedButton(
                    onClick = {
                        if (isTransmitting && !isSosLoop) {
                            stopTransmission()
                        } else {
                            startTransmission(morseInput, loop = false)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("morse_send_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = if (isTransmitting && !isSosLoop) Icons.Rounded.Stop else Icons.Rounded.FlashlightOn,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isTransmitting && !isSosLoop) "停止发送" else "发送当前电码")
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("脉冲速率（点时长）", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "$dotMs ms",
                            fontFamily = JetBrainsMonoFamily,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Slider(
                        value = dotMs.toFloat(),
                        onValueChange = { dotMs = it.roundToInt().coerceIn(80, 300) },
                        valueRange = 80f..300f
                    )
                }
            }
        }
    }

    @Composable
    fun ConverterCard() {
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("快捷短语", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("SOS", "HELP", "OK", "HELLO").forEach { phrase ->
                        FilterChip(
                            selected = textInput.equals(phrase, ignoreCase = true),
                            onClick = {
                                textInput = phrase
                                morseInput = encodeToMorse(phrase)
                            },
                            label = { Text(phrase) }
                        )
                    }
                }

                OutlinedTextField(
                    value = textInput,
                    onValueChange = {
                        textInput = it
                        morseInput = encodeToMorse(it)
                    },
                    label = { Text("明文（英文字母 / 数字 / 标点）") },
                    trailingIcon = {
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(textInput))
                            scope.launch { snackbarHostState.showSnackbar("已复制明文") }
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "复制明文")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("morse_text_input"),
                    shape = RoundedCornerShape(14.dp)
                )

                OutlinedTextField(
                    value = morseInput,
                    onValueChange = {
                        morseInput = it
                        textInput = decodeFromMorse(it)
                    },
                    label = { Text("摩斯电码（. 短  - 长  / 分词）") },
                    trailingIcon = {
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(morseInput))
                            scope.launch { snackbarHostState.showSnackbar("已复制摩斯电码") }
                        }) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "复制电码")
                        }
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFamily),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("morse_code_input"),
                    shape = RoundedCornerShape(14.dp)
                )
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            ToolTopAppBar(
                title = "摩斯手电",
                isFavorite = isFavorite,
                hapticEnabled = hapticEnabled,
                onBack = {
                    stopTransmission()
                    onBack()
                },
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
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        BeaconCard()
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        ConverterCard()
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
                    BeaconCard()
                    ConverterCard()
                }
            }
        }
    }
}
