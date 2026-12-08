package com.example.ui.screens.tools.efficiency

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CalcHistoryEntity
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.sqrt

@Composable
fun CalculatorPlusScreen(
    history: List<CalcHistoryEntity>,
    onAddHistory: (String, String) -> Unit,
    onDeleteHistory: (Long) -> Unit,
    onClearHistory: () -> Unit,
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    var expression by rememberSaveable { mutableStateOf("") }
    var justEvaluated by rememberSaveable { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val livePreview = remember(expression) {
        if (expression.isBlank()) "" else evaluateMathExpression(expression) ?: ""
    }

    fun tapHaptic() {
        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun appendToken(token: String) {
        tapHaptic()
        val binaryOps = setOf("+", "-", "×", "÷")
        val isDigitOrStart = token.all { it.isDigit() } || token == "(" || token == "√("

        if (justEvaluated) {
            justEvaluated = false
            when {
                token == "." -> {
                    expression = "0."
                    return
                }
                isDigitOrStart -> {
                    expression = token
                    return
                }
                // Operators (+, -, ×, ÷, %) continue chaining from evaluated result
            }
        }

        if (token in binaryOps) {
            if (expression.isEmpty()) {
                if (token == "-") expression = "-"
                return
            }
            val last = expression.last().toString()
            if (last in binaryOps) {
                // Allow replacing trailing binary operator unless expression is solely "-"
                if (!(expression.length == 1 && expression == "-")) {
                    expression = expression.dropLast(1) + token
                }
                return
            }
            if (last == "(" && token != "-") return
        }

        if (token == ".") {
            val currentSegment = expression.takeLastWhile { it.isDigit() || it == '.' }
            if ('.' in currentSegment) return
            if (currentSegment.isEmpty()) {
                expression += "0."
                return
            }
        }

        expression += token
    }

    fun evaluateAndCommit() {
        tapHaptic()
        if (expression.isBlank()) return
        val result = evaluateMathExpression(expression)
        if (result != null) {
            if (result != expression) {
                onAddHistory(expression, result)
            }
            expression = result
            justEvaluated = true
        } else {
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar("算式格式有误或除数不能为零")
            }
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "计算器+",
                isFavorite = isFavorite,
                hapticEnabled = hapticEnabled,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite,
                actions = {
                    if (expression.isNotBlank()) {
                        IconButton(
                            onClick = {
                                val textToCopy = livePreview.ifEmpty { expression }
                                clipboard.setText(AnnotatedString(textToCopy))
                                scope.launch { snackbarHostState.showSnackbar("已复制：$textToCopy") }
                            }
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "复制当前结果")
                        }
                    }
                    if (history.isNotEmpty()) {
                        IconButton(
                            onClick = onClearHistory,
                            modifier = Modifier.testTag("calc_clear_history")
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "清空历史记录")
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
            val isLandscape = maxWidth > maxHeight && maxWidth >= 540.dp

            val historyCard: @Composable (Modifier) -> Unit = { cardModifier ->
                Surface(
                    modifier = cardModifier,
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "本地计算记录（点击可复用，重启不丢失）",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        if (history.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "输入算式并按 =，过程会自动保存在本地",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                reverseLayout = true,
                                contentPadding = PaddingValues(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(history, key = { it.id }) { step ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                expression = step.result
                                                justEvaluated = false
                                            }
                                            .padding(vertical = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${step.expression} = ${step.result}",
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { onDeleteHistory(step.id) },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "删除记录",
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val displayCard: @Composable () -> Unit = {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = expression.ifEmpty { "0" },
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = if (isLandscape) 26.sp else 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.End,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("calc_expression_text")
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (livePreview.isNotEmpty() && livePreview != expression) "= $livePreview" else " ",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("calc_preview_text")
                        )
                    }
                }
            }

            val keypadPanel: @Composable (Modifier) -> Unit = { padModifier ->
                val rows = listOf(
                    listOf("C", "(", ")", "√", "÷"),
                    listOf("7", "8", "9", "%", "×"),
                    listOf("4", "5", "6", ".", "-"),
                    listOf("1", "2", "3", "0", "+")
                )

                Column(
                    modifier = padModifier,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rows.forEach { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (isLandscape) Modifier.weight(1f) else Modifier),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            row.forEach { key ->
                                val isOperator = key in setOf("÷", "×", "-", "+", "%", "(", ")", "√")
                                val isAction = key == "C"
                                Button(
                                    onClick = {
                                        when (key) {
                                            "C" -> {
                                                tapHaptic()
                                                expression = ""
                                                justEvaluated = false
                                            }
                                            "√" -> appendToken("√(")
                                            else -> appendToken(key)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .then(if (isLandscape) Modifier.fillMaxHeight() else Modifier.height(52.dp))
                                        .testTag("calc_key_$key"),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = when {
                                        isAction -> ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.errorContainer,
                                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        isOperator -> ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        else -> ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.surface,
                                            contentColor = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text(
                                        text = key,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = if (isLandscape) 17.sp else 19.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (isLandscape) Modifier.weight(1f) else Modifier),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                tapHaptic()
                                justEvaluated = false
                                if (expression.isNotEmpty()) expression = expression.dropLast(1)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .then(if (isLandscape) Modifier.fillMaxHeight() else Modifier.height(54.dp))
                                .testTag("calc_key_DEL"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = "退格"
                            )
                        }
                        Button(
                            onClick = { evaluateAndCommit() },
                            modifier = Modifier
                                .weight(3f)
                                .then(if (isLandscape) Modifier.fillMaxHeight() else Modifier.height(54.dp))
                                .testTag("calc_key_equals"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(
                                text = "=",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 920.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        historyCard(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        )
                        displayCard()
                    }
                    keypadPanel(
                        Modifier
                            .weight(1.1f)
                            .fillMaxHeight()
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 560.dp)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    historyCard(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                    displayCard()
                    keypadPanel(Modifier.fillMaxWidth())
                }
            }
        }
    }
}

private class MathParser(private val expr: String) {
    private var pos = 0

    private fun peek(): Char? = expr.getOrNull(pos)

    fun parse(): Double {
        val result = parseExpression()
        if (pos != expr.length) throw IllegalArgumentException("Unexpected char at $pos")
        return result
    }

    private fun parseExpression(): Double {
        var value = parseTerm()
        while (true) {
            when (peek()) {
                '+' -> { pos++; value += parseTerm() }
                '-' -> { pos++; value -= parseTerm() }
                else -> return value
            }
        }
    }

    private fun parseTerm(): Double {
        var value = parseFactor()
        while (true) {
            when (peek()) {
                '*' -> { pos++; value *= parseFactor() }
                '/' -> {
                    pos++
                    val divisor = parseFactor()
                    if (divisor == 0.0) throw ArithmeticException("Divide by zero")
                    value /= divisor
                }
                else -> return value
            }
        }
    }

    private fun parseFactor(): Double {
        var sign = 1.0
        while (peek() == '+' || peek() == '-') {
            if (peek() == '-') sign = -sign
            pos++
        }
        var value = when (peek()) {
            '√' -> {
                pos++
                val inner = parseFactor()
                if (inner < 0.0) throw ArithmeticException("Negative sqrt")
                sqrt(inner)
            }
            '(' -> {
                pos++
                val inner = parseExpression()
                if (peek() != ')') throw IllegalArgumentException("Unclosed parenthesis")
                pos++
                inner
            }
            else -> {
                val start = pos
                while (peek()?.let { it.isDigit() || it == '.' } == true) {
                    pos++
                }
                if (start == pos) throw IllegalArgumentException("Expected number")
                expr.substring(start, pos).toDouble()
            }
        }
        while (peek() == '%') {
            pos++
            value /= 100.0
        }
        return sign * value
    }
}

fun evaluateMathExpression(raw: String): String? {
    val expr = raw.replace("×", "*").replace("÷", "/").replace(" ", "")
    if (expr.isEmpty()) return null
    return runCatching {
        val result = MathParser(expr).parse()
        if (result.isNaN() || result.isInfinite()) return null
        BigDecimal.valueOf(result)
            .setScale(8, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
    }.getOrNull()
}
