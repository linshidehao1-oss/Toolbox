package com.example.ui.screens.tools.quick

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RmbUppercaseScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    var amountInput by rememberSaveable { mutableStateOf("1234.56") }
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val uppercaseResult = remember(amountInput) {
        convertRmbToUppercase(amountInput)
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "人民币大写",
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
                OutlinedTextField(
                    value = amountInput,
                    onValueChange = { raw ->
                        if (raw.length <= 16 && raw.all { it.isDigit() || it == '.' } && raw.count { it == '.' } <= 1) {
                            amountInput = raw
                        }
                    },
                    label = { Text("小写金额 (元)") },
                    prefix = { Text("¥ ") },
                    trailingIcon = {
                        if (amountInput.isNotEmpty()) {
                            IconButton(onClick = { amountInput = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "清空")
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rmb_input_field")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("100", "1234.56", "88888", "100050.8").forEach { sample ->
                        FilterChip(
                            selected = amountInput == sample,
                            onClick = { amountInput = sample },
                            label = { Text("¥$sample") }
                        )
                    }
                }

                CopyableResultCard(
                    label = "中文大写金额",
                    value = uppercaseResult ?: "请输入有效金额（最大支持千亿级）",
                    onCopy = {
                        if (uppercaseResult != null) {
                            clipboard.setText(AnnotatedString(uppercaseResult))
                            scope.launch { snackbarHostState.showSnackbar("已复制：$uppercaseResult") }
                        }
                    },
                    modifier = Modifier.testTag("rmb_result_card")
                )

                Text(
                    text = "规范说明：整数结尾无角分时自动补“整”，零角零分按财务标准缩略处理，支持发票、合同、报销单填写对照。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

fun convertRmbToUppercase(raw: String): String? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    val bd = runCatching { BigDecimal(trimmed) }.getOrNull() ?: return null
    if (bd < BigDecimal.ZERO || bd >= BigDecimal("1000000000000")) return null

    val fenTotal = bd.multiply(BigDecimal(100))
        .setScale(0, RoundingMode.HALF_UP)
        .toLong()

    if (fenTotal == 0L) return "零元整"

    val cnNums = charArrayOf('零', '壹', '贰', '叁', '肆', '伍', '陆', '柒', '捌', '玖')
    val cnIntRadice = arrayOf("", "拾", "佰", "仟")
    val cnIntUnits = arrayOf("", "万", "亿")

    val integerPart = fenTotal / 100
    val jiao = ((fenTotal % 100) / 10).toInt()
    val fen = (fenTotal % 10).toInt()

    val sb = StringBuilder()

    if (integerPart > 0) {
        val intStr = integerPart.toString()
        val len = intStr.length
        var zeroCount = 0
        for (i in 0 until len) {
            val digit = intStr[i] - '0'
            val pos = len - i - 1
            val sectionIdx = pos / 4
            val unitIdx = pos % 4
            if (digit == 0) {
                zeroCount++
            } else {
                if (zeroCount > 0) {
                    sb.append(cnNums[0])
                }
                zeroCount = 0
                sb.append(cnNums[digit]).append(cnIntRadice[unitIdx])
            }
            if (unitIdx == 0 && zeroCount < 4) {
                sb.append(cnIntUnits[sectionIdx])
            }
        }
        sb.append("元")
    }

    when {
        jiao == 0 && fen == 0 -> sb.append("整")
        jiao != 0 && fen == 0 -> sb.append(cnNums[jiao]).append("角整")
        jiao == 0 && fen != 0 -> {
            if (integerPart > 0) sb.append("零")
            sb.append(cnNums[fen]).append("分")
        }
        else -> sb.append(cnNums[jiao]).append("角").append(cnNums[fen]).append("分")
    }

    return sb.toString()
}
