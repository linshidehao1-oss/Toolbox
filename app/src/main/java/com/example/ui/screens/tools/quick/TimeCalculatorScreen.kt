package com.example.ui.screens.tools.quick

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.components.CopyableResultCard
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch

@Composable
fun TimeCalculatorScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    var mode by remember { mutableIntStateOf(0) }
    var startHour by remember { mutableStateOf("09") }
    var startMin by remember { mutableStateOf("30") }
    var endHour by remember { mutableStateOf("18") }
    var endMin by remember { mutableStateOf("15") }

    var deltaSign by remember { mutableIntStateOf(1) }
    var deltaHours by remember { mutableStateOf("2") }
    var deltaMins by remember { mutableStateOf("45") }

    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "时间计算",
                isFavorite = isFavorite,
                hapticEnabled = hapticEnabled,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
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
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("计算时间间隔", "时间加减推算").forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = mode == idx,
                            onClick = { mode = idx },
                            shape = SegmentedButtonDefaults.itemShape(idx, 2),
                            modifier = Modifier.testTag("time_mode_$idx")
                        ) {
                            Text(label)
                        }
                    }
                }

                TimeInputCard(
                    title = if (mode == 0) "开始时间 (24小时制)" else "基准时间 (24小时制)",
                    hour = startHour,
                    minute = startMin,
                    onHourChange = { if (it.length <= 2 && it.all(Char::isDigit)) startHour = it },
                    onMinuteChange = { if (it.length <= 2 && it.all(Char::isDigit)) startMin = it },
                    tagPrefix = "start_time"
                )

                if (mode == 0) {
                    TimeInputCard(
                        title = "结束时间 (若早于开始时间则按次日计)",
                        hour = endHour,
                        minute = endMin,
                        onHourChange = { if (it.length <= 2 && it.all(Char::isDigit)) endHour = it },
                        onMinuteChange = { if (it.length <= 2 && it.all(Char::isDigit)) endMin = it },
                        tagPrefix = "end_time"
                    )

                    val sH = startHour.toIntOrNull()?.coerceIn(0, 23)
                    val sM = startMin.toIntOrNull()?.coerceIn(0, 59)
                    val eH = endHour.toIntOrNull()?.coerceIn(0, 23)
                    val eM = endMin.toIntOrNull()?.coerceIn(0, 59)

                    val resultText = if (sH != null && sM != null && eH != null && eM != null) {
                        val sTotal = sH * 60 + sM
                        var eTotal = eH * 60 + eM
                        val nextDay = eTotal < sTotal
                        if (nextDay) eTotal += 24 * 60
                        val diff = eTotal - sTotal
                        val h = diff / 60
                        val m = diff % 60
                        "${h}小时 ${m}分钟（共 ${diff} 分钟）" + if (nextDay) "\n跨天次日计算" else ""
                    } else {
                        "请输入有效的小时 (0-23) 与分钟 (0-59)"
                    }

                    CopyableResultCard(
                        label = "相差时长",
                        value = resultText,
                        onCopy = {
                            clipboard.setText(AnnotatedString(resultText))
                            scope.launch { snackbarHostState.showSnackbar("已复制结果") }
                        },
                        modifier = Modifier.testTag("time_interval_result")
                    )
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = deltaSign == 1,
                                    onClick = { deltaSign = 1 },
                                    label = { Text("往后加 (+)") }
                                )
                                FilterChip(
                                    selected = deltaSign == -1,
                                    onClick = { deltaSign = -1 },
                                    label = { Text("往前减 (-)") }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = deltaHours,
                                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) deltaHours = it },
                                    label = { Text("小时") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = deltaMins,
                                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) deltaMins = it },
                                    label = { Text("分钟") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    val sH = startHour.toIntOrNull()?.coerceIn(0, 23)
                    val sM = startMin.toIntOrNull()?.coerceIn(0, 59)
                    val dH = deltaHours.toIntOrNull() ?: 0
                    val dM = deltaMins.toIntOrNull() ?: 0

                    val resultText = if (sH != null && sM != null) {
                        val baseTotal = sH * 60 + sM
                        val raw = baseTotal + deltaSign * (dH * 60 + dM)
                        val dayShift = Math.floorDiv(raw, 1440)
                        val modMin = Math.floorMod(raw, 1440)
                        val outH = (modMin / 60).toString().padStart(2, '0')
                        val outM = (modMin % 60).toString().padStart(2, '0')
                        val dayNote = when {
                            dayShift == 0 -> "当天"
                            dayShift > 0 -> "后第 $dayShift 天"
                            else -> "前第 ${-dayShift} 天"
                        }
                        "$dayNote $outH:$outM"
                    } else {
                        "请输入有效基准时间"
                    }

                    CopyableResultCard(
                        label = "推算时间",
                        value = resultText,
                        onCopy = {
                            clipboard.setText(AnnotatedString(resultText))
                            scope.launch { snackbarHostState.showSnackbar("已复制结果") }
                        },
                        modifier = Modifier.testTag("time_offset_result")
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeInputCard(
    title: String,
    hour: String,
    minute: String,
    onHourChange: (String) -> Unit,
    onMinuteChange: (String) -> Unit,
    tagPrefix: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = hour,
                    onValueChange = onHourChange,
                    label = { Text("时 (0-23)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${tagPrefix}_hour")
                )
                Text(":", fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = minute,
                    onValueChange = onMinuteChange,
                    label = { Text("分 (0-59)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${tagPrefix}_minute")
                )
            }
        }
    }
}
