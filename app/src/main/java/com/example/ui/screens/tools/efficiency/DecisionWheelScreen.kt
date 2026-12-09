package com.example.ui.screens.tools.efficiency

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.DecisionPresetEntity
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentSky
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.BrandIndigo
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val wheelPalette = listOf(
    BrandIndigo,
    AccentOrange,
    AccentEmerald,
    AccentViolet,
    AccentRose,
    AccentCyan,
    AccentAmber,
    AccentSky,
    AccentCoral
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DecisionWheelScreen(
    presets: List<DecisionPresetEntity>,
    parseOptions: (String) -> List<String>,
    onSavePreset: (String, List<String>, Long?) -> Unit,
    onDeletePreset: (Long) -> Unit,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    var activePresetId by remember { mutableLongStateOf(-1L) }
    val options = remember {
        mutableStateListOf("麻辣烫", "黄焖鸡", "轻食沙拉", "牛肉面", "寿司", "盖浇饭")
    }
    var newOptionText by remember { mutableStateOf("") }
    var resultText by remember { mutableStateOf<String?>(null) }
    var isSpinning by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var newWheelTitle by remember { mutableStateOf("") }

    val rotation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(presets) {
        if (presets.isNotEmpty() && presets.none { it.id == activePresetId }) {
            val first = presets.first()
            activePresetId = first.id
            val parsed = parseOptions(first.optionsJson)
            if (parsed.size >= 2) {
                options.clear()
                options.addAll(parsed)
            }
        }
    }

    val activePreset = presets.find { it.id == activePresetId }

    fun spinWheel() {
        if (!isSpinning && options.size >= 2) {
            scope.launch {
                isSpinning = true
                resultText = null
                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                val extraSpins = 360f * Random.nextInt(5, 8)
                val randomOffset = Random.nextFloat() * 360f
                val target = rotation.value + extraSpins + randomOffset
                rotation.animateTo(
                    targetValue = target,
                    animationSpec = tween(
                        durationMillis = 2600,
                        easing = FastOutSlowInEasing
                    )
                )
                val normalized = ((rotation.value % 360f) + 360f) % 360f
                val pointerAngleInWheel = (360f - normalized) % 360f
                val sweep = 360f / options.size
                val winningIndex = (pointerAngleInWheel / sweep).toInt() % options.size
                resultText = options[winningIndex]
                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                isSpinning = false
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("新建自定义转盘") },
            text = {
                OutlinedTextField(
                    value = newWheelTitle,
                    onValueChange = { newWheelTitle = it },
                    label = { Text("转盘主题名称") },
                    placeholder = { Text("例如：下班去哪玩") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val title = newWheelTitle.trim()
                        if (title.isNotEmpty() && options.size >= 2) {
                            onSavePreset(title, options.toList(), null)
                            newWheelTitle = ""
                            showCreateDialog = false
                            scope.launch { snackbarHostState.showSnackbar("已保存转盘「$title」") }
                        }
                    }
                ) {
                    Text("保存当前选项")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("取消") }
            }
        )
    }

    @Composable
    fun WheelCanvasBox(modifier: Modifier = Modifier) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val diameter = size.minDimension
                val radius = diameter / 2f
                val center = Offset(size.width / 2f, size.height / 2f)
                val count = options.size.coerceAtLeast(1)
                val sweep = 360f / count

                drawCircle(color = Color.White, radius = radius, center = center)

                rotate(degrees = rotation.value, pivot = center) {
                    options.forEachIndexed { index, label ->
                        val startAngle = -90f + index * sweep
                        val sliceColor = wheelPalette[index % wheelPalette.size]
                        drawArc(
                            color = sliceColor,
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = true,
                            topLeft = Offset(center.x - radius + 8f, center.y - radius + 8f),
                            size = Size(diameter - 16f, diameter - 16f)
                        )

                        val midAngleRad = Math.toRadians((startAngle + sweep / 2f).toDouble())
                        val textRadius = radius * 0.62f
                        val tx = center.x + (textRadius * cos(midAngleRad)).toFloat()
                        val ty = center.y + (textRadius * sin(midAngleRad)).toFloat()

                        drawContext.canvas.nativeCanvas.apply {
                            save()
                            translate(tx, ty)
                            rotate((startAngle + sweep / 2f + 90f))
                            val paint = android.graphics.Paint().apply {
                                color = android.graphics.Color.WHITE
                                textSize = (radius * 0.13f).coerceIn(24f, 40f)
                                textAlign = android.graphics.Paint.Align.CENTER
                                isAntiAlias = true
                                isFakeBoldText = true
                            }
                            val clipped = if (label.length > 6) label.take(5) + "…" else label
                            drawText(clipped, 0f, paint.textSize / 3f, paint)
                            restore()
                        }
                    }
                }

                drawCircle(color = Color.White, radius = radius * 0.14f, center = center)
                drawCircle(color = BrandIndigo, radius = radius * 0.08f, center = center)

                val pointerPath = Path().apply {
                    moveTo(center.x, 26f)
                    lineTo(center.x - 16f, 0f)
                    lineTo(center.x + 16f, 0f)
                    close()
                }
                drawPath(pointerPath, color = AccentCoral)
            }
        }
    }

    @Composable
    fun PresetsRow() {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { preset ->
                FilterChip(
                    selected = activePresetId == preset.id,
                    onClick = {
                        if (!isSpinning) {
                            activePresetId = preset.id
                            val parsed = parseOptions(preset.optionsJson)
                            if (parsed.size >= 2) {
                                options.clear()
                                options.addAll(parsed)
                            }
                            resultText = null
                        }
                    },
                    label = { Text(preset.title) }
                )
            }
            FilterChip(
                selected = false,
                onClick = { if (!isSpinning) showCreateDialog = true },
                leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("另存新转盘") }
            )
        }
    }

    @Composable
    fun ResultCard(compact: Boolean) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (compact) 10.dp else 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isSpinning) "正在转动命运转盘…" else "决定结果",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = resultText ?: "点击下方按钮开始抽取",
                    style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("decision_result_text")
                )
            }
        }
    }

    @Composable
    fun SpinButton(compact: Boolean) {
        Button(
            onClick = ::spinWheel,
            enabled = !isSpinning && options.size >= 2,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 46.dp else 52.dp)
                .testTag("spin_wheel_button"),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Rounded.Casino, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (isSpinning) "抽取中…" else "开始转盘决定",
                style = MaterialTheme.typography.titleMedium
            )
        }
    }

    @Composable
    fun OptionEditorCard() {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "当前选项 (${options.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (activePreset != null) {
                        TextButton(
                            onClick = {
                                onSavePreset(activePreset.title, options.toList(), activePreset.id)
                                scope.launch { snackbarHostState.showSnackbar("已更新「${activePreset.title}」到本地") }
                            }
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("保存修改")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newOptionText,
                        onValueChange = { newOptionText = it },
                        placeholder = { Text("输入新选项…") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("decision_option_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            val trimmed = newOptionText.trim()
                            if (trimmed.isNotEmpty() && !isSpinning) {
                                options.add(trimmed)
                                newOptionText = ""
                            }
                        },
                        modifier = Modifier.testTag("add_decision_option_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "添加选项")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    options.forEachIndexed { index, item ->
                        InputChip(
                            selected = false,
                            onClick = {
                                if (!isSpinning && options.size > 2) {
                                    options.removeAt(index)
                                }
                            },
                            label = { Text(item) },
                            trailingIcon = if (options.size > 2) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "删除 $item",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null
                        )
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "帮我做决定",
                isFavorite = isFavorite,
                hapticEnabled = hapticEnabled,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite,
                actions = {
                    if (activePreset != null && !activePreset.isBuiltIn && presets.size > 1) {
                        IconButton(
                            onClick = {
                                onDeletePreset(activePreset.id)
                                scope.launch { snackbarHostState.showSnackbar("已删除转盘「${activePreset.title}」") }
                            }
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除转盘")
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val isLandscape = maxWidth > maxHeight && maxWidth >= 520.dp

            if (isLandscape) {
                val wheelSize = (maxHeight - 24.dp).coerceIn(170.dp, 310.dp)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 940.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        WheelCanvasBox(
                            modifier = Modifier
                                .size(wheelSize)
                                .aspectRatio(1f)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ResultCard(compact = true)
                        SpinButton(compact = true)
                        PresetsRow()
                        OptionEditorCard()
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier.widthIn(max = 560.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PresetsRow()
                        Spacer(modifier = Modifier.height(14.dp))
                        WheelCanvasBox(
                            modifier = Modifier
                                .fillMaxWidth(0.82f)
                                .widthIn(max = 340.dp)
                                .aspectRatio(1f)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        ResultCard(compact = false)
                        Spacer(modifier = Modifier.height(14.dp))
                        SpinButton(compact = false)
                        Spacer(modifier = Modifier.height(16.dp))
                        OptionEditorCard()
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }
            }
        }
    }
}
