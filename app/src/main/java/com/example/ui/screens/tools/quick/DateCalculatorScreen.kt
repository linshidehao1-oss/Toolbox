package com.example.ui.screens.tools.quick

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.components.CopyableResultCard
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateCalculatorScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val todayUtcMillis = remember {
        val local = Calendar.getInstance()
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
    }

    var mode by remember { mutableIntStateOf(0) }
    var startDateMillis by remember { mutableLongStateOf(todayUtcMillis) }
    var endDateMillis by remember { mutableLongStateOf(todayUtcMillis + TimeUnit.DAYS.toMillis(30)) }
    var pickingTarget by remember { mutableStateOf<Int?>(null) }

    var offsetSign by remember { mutableIntStateOf(1) }
    var offsetDaysText by remember { mutableStateOf("100") }

    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val dateFormatter = remember {
        SimpleDateFormat("yyyy-MM-dd (EEEE)", Locale.CHINA).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }

    if (pickingTarget != null) {
        val initial = if (pickingTarget == 1) startDateMillis else endDateMillis
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initial)
        DatePickerDialog(
            onDismissRequest = { pickingTarget = null },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { selected ->
                        if (pickingTarget == 1) startDateMillis = selected else endDateMillis = selected
                    }
                    pickingTarget = null
                }) {
                    Text("确定")
                }
            },
            dismissButton = {
                TextButton(onClick = { pickingTarget = null }) {
                    Text("取消")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "日期计算",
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
                    listOf("日期天数间隔", "推算前后日期").forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = mode == idx,
                            onClick = { mode = idx },
                            shape = SegmentedButtonDefaults.itemShape(idx, 2),
                            modifier = Modifier.testTag("date_mode_$idx")
                        ) {
                            Text(label)
                        }
                    }
                }

                DatePickCard(
                    label = if (mode == 0) "开始日期" else "基准日期",
                    formattedDate = dateFormatter.format(startDateMillis),
                    onPick = { pickingTarget = 1 },
                    onSetToday = { startDateMillis = todayUtcMillis },
                    tag = "pick_start_date"
                )

                if (mode == 0) {
                    DatePickCard(
                        label = "目标日期",
                        formattedDate = dateFormatter.format(endDateMillis),
                        onPick = { pickingTarget = 2 },
                        onSetToday = { endDateMillis = todayUtcMillis },
                        tag = "pick_end_date"
                    )

                    val diffDays = TimeUnit.MILLISECONDS.toDays(endDateMillis - startDateMillis)
                    val absDays = abs(diffDays)
                    val weeks = absDays / 7
                    val remDays = absDays % 7
                    val direction = when {
                        diffDays > 0 -> "还剩 $absDays 天（约 $weeks 周 $remDays 天）"
                        diffDays < 0 -> "已过去 $absDays 天（约 $weeks 周 $remDays 天）"
                        else -> "同一天 (0 天)"
                    }

                    CopyableResultCard(
                        label = "相差天数",
                        value = direction,
                        onCopy = {
                            clipboard.setText(AnnotatedString(direction))
                            scope.launch { snackbarHostState.showSnackbar("已复制结果") }
                        },
                        modifier = Modifier.testTag("date_interval_result")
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
                                    selected = offsetSign == 1,
                                    onClick = { offsetSign = 1 },
                                    label = { Text("往后 (+)") }
                                )
                                FilterChip(
                                    selected = offsetSign == -1,
                                    onClick = { offsetSign = -1 },
                                    label = { Text("往前 (-)") }
                                )
                            }
                            OutlinedTextField(
                                value = offsetDaysText,
                                onValueChange = { if (it.length <= 5 && it.all(Char::isDigit)) offsetDaysText = it },
                                label = { Text("天数") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("date_offset_days_input")
                            )
                        }
                    }

                    val days = offsetDaysText.toLongOrNull() ?: 0L
                    val targetMillis = startDateMillis + offsetSign * TimeUnit.DAYS.toMillis(days)
                    val formatted = dateFormatter.format(targetMillis)

                    CopyableResultCard(
                        label = "推算结果日期",
                        value = formatted,
                        onCopy = {
                            clipboard.setText(AnnotatedString(formatted))
                            scope.launch { snackbarHostState.showSnackbar("已复制结果") }
                        },
                        modifier = Modifier.testTag("date_offset_result")
                    )
                }
            }
        }
    }
}

@Composable
private fun DatePickCard(
    label: String,
    formattedDate: String,
    onPick: () -> Unit,
    onSetToday: () -> Unit,
    tag: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onSetToday) {
                    Text("设为今天")
                }
            }
            OutlinedButton(
                onClick = onPick,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(tag)
            ) {
                Text(
                    text = formattedDate,
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}
