package com.example.ui.screens.tools.efficiency

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch

enum class RadixBase(val radix: Int, val label: String) {
    HEX(16, "HEX"),
    DEC(10, "DEC"),
    OCT(8, "OCT"),
    BIN(2, "BIN")
}

enum class BitWidth(val bits: Int, val label: String) {
    BIT_8(8, "8位"),
    BIT_16(16, "16位"),
    BIT_32(32, "32位"),
    BIT_64(64, "64位")
}

enum class BitwiseOp(val symbol: String) {
    AND("AND"),
    OR("OR"),
    XOR("XOR")
}

fun applyBitMask(value: Long, width: BitWidth): Long = when (width) {
    BitWidth.BIT_8 -> value and 0xFFL
    BitWidth.BIT_16 -> value and 0xFFFFL
    BitWidth.BIT_32 -> value and 0xFFFFFFFFL
    BitWidth.BIT_64 -> value
}

fun formatValueInRadix(value: Long, base: RadixBase, width: BitWidth, signedDec: Boolean): String {
    val masked = applyBitMask(value, width)
    return when (base) {
        RadixBase.HEX -> java.lang.Long.toUnsignedString(masked, 16).uppercase()
        RadixBase.OCT -> java.lang.Long.toUnsignedString(masked, 8)
        RadixBase.BIN -> {
            val raw = java.lang.Long.toUnsignedString(masked, 2)
            val padLen = ((raw.length + 3) / 4) * 4
            raw.padStart(padLen.coerceAtLeast(4), '0').chunked(4).joinToString(" ")
        }
        RadixBase.DEC -> {
            if (!signedDec) {
                java.lang.Long.toUnsignedString(masked, 10)
            } else {
                when (width) {
                    BitWidth.BIT_8 -> masked.toByte().toLong().toString()
                    BitWidth.BIT_16 -> masked.toShort().toLong().toString()
                    BitWidth.BIT_32 -> masked.toInt().toLong().toString()
                    BitWidth.BIT_64 -> masked.toString()
                }
            }
        }
    }
}

fun parseRadixInput(rawDigits: String, base: RadixBase): Long? {
    val cleaned = rawDigits.trim().replace(" ", "")
    if (cleaned.isEmpty() || cleaned == "-") return 0L
    return runCatching {
        if (base == RadixBase.DEC && cleaned.startsWith("-")) {
            cleaned.toLong(10)
        } else {
            java.lang.Long.parseUnsignedLong(cleaned.removePrefix("-"), base.radix)
        }
    }.getOrNull()
}

@Composable
fun BaseConverterScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var activeBase by remember { mutableStateOf(RadixBase.DEC) }
    var bitWidth by remember { mutableStateOf(BitWidth.BIT_32) }
    var signedDec by remember { mutableStateOf(true) }

    var inputBuffer by remember { mutableStateOf("255") }
    var currentValue by remember { mutableStateOf(255L) }
    var pendingOp by remember { mutableStateOf<BitwiseOp?>(null) }
    var leftOperand by remember { mutableStateOf<Long?>(null) }

    fun syncBufferFromValue(value: Long) {
        val masked = applyBitMask(value, bitWidth)
        currentValue = masked
        inputBuffer = when (activeBase) {
            RadixBase.BIN -> java.lang.Long.toUnsignedString(masked, 2)
            RadixBase.OCT -> java.lang.Long.toUnsignedString(masked, 8)
            RadixBase.HEX -> java.lang.Long.toUnsignedString(masked, 16).uppercase()
            RadixBase.DEC -> formatValueInRadix(masked, RadixBase.DEC, bitWidth, signedDec)
        }
    }

    fun onDigitPressed(token: String) {
        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val next = if (inputBuffer == "0") token else inputBuffer + token
        val parsed = parseRadixInput(next, activeBase) ?: return
        val masked = applyBitMask(parsed, bitWidth)
        if (parsed == masked || activeBase != RadixBase.DEC) {
            inputBuffer = next
            currentValue = masked
        } else {
            inputBuffer = next
            currentValue = masked
        }
    }

    fun onBackspace() {
        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val next = if (inputBuffer.length <= 1 || inputBuffer == "-") "0" else inputBuffer.dropLast(1)
        inputBuffer = next
        currentValue = applyBitMask(parseRadixInput(next, activeBase) ?: 0L, bitWidth)
    }

    fun onClearAll() {
        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        leftOperand = null
        pendingOp = null
        syncBufferFromValue(0L)
    }

    fun commitPendingOpIfAny(): Long {
        val op = pendingOp
        val lhs = leftOperand
        val rhs = currentValue
        val result = if (op != null && lhs != null) {
            when (op) {
                BitwiseOp.AND -> lhs and rhs
                BitwiseOp.OR -> lhs or rhs
                BitwiseOp.XOR -> lhs xor rhs
            }
        } else {
            rhs
        }
        leftOperand = null
        pendingOp = null
        return applyBitMask(result, bitWidth)
    }

    fun onBinaryOp(op: BitwiseOp) {
        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val lhs = commitPendingOpIfAny()
        leftOperand = lhs
        pendingOp = op
        inputBuffer = "0"
        currentValue = 0L
    }

    fun onEquals() {
        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        val res = commitPendingOpIfAny()
        syncBufferFromValue(res)
    }

    fun copyRadix(base: RadixBase) {
        val formatted = formatValueInRadix(currentValue, base, bitWidth, signedDec)
        clipboard.setText(AnnotatedString(formatted))
        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar("已复制 ${base.label}：$formatted")
        }
    }

    val lowByte = (currentValue and 0xFFL).toInt()
    val asciiLabel = when {
        lowByte in 32..126 -> "'${lowByte.toChar()}' (ASCII $lowByte)"
        lowByte == 10 -> "\\n 换行 (ASCII 10)"
        lowByte == 13 -> "\\r 回车 (ASCII 13)"
        lowByte == 9 -> "\\t 制表 (ASCII 9)"
        else -> "低字节 0x${lowByte.toString(16).uppercase().padStart(2, '0')} ($lowByte)"
    }

    @Composable
    fun ReadoutsCard() {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)),
            shadowElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BitWidth.entries.forEach { w ->
                        FilterChip(
                            selected = bitWidth == w,
                            onClick = {
                                bitWidth = w
                                syncBufferFromValue(currentValue)
                            },
                            label = { Text(w.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    FilterChip(
                        selected = signedDec,
                        onClick = {
                            signedDec = !signedDec
                            if (activeBase == RadixBase.DEC) syncBufferFromValue(currentValue)
                        },
                        label = { Text(if (signedDec) "有符号" else "无符号", style = MaterialTheme.typography.labelSmall) }
                    )
                }

                if (pendingOp != null && leftOperand != null) {
                    Text(
                        text = "${formatValueInRadix(leftOperand!!, activeBase, bitWidth, signedDec)} ${pendingOp!!.symbol} ...",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = BrandIndigo
                    )
                }

                RadixBase.entries.forEach { base ->
                    val selected = activeBase == base
                    val displayStr = if (selected) {
                        inputBuffer
                    } else {
                        formatValueInRadix(currentValue, base, bitWidth, signedDec)
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                if (activeBase != base) {
                                    activeBase = base
                                    syncBufferFromValue(currentValue)
                                } else {
                                    copyRadix(base)
                                }
                            }
                            .testTag("base_row_${base.label.lowercase()}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) BrandIndigo.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 0.6.dp,
                            color = if (selected) BrandIndigo else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = base.label,
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) BrandIndigo else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = displayStr,
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("ASCII / 低字节", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = asciiLabel,
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }

    @Composable
    fun KeypadCard() {
        val hexDigits = setOf("A", "B", "C", "D", "E", "F")
        val decOnlyDigits = setOf("8", "9")

        fun isDigitEnabled(token: String): Boolean = when (activeBase) {
            RadixBase.BIN -> token == "0" || token == "1"
            RadixBase.OCT -> token in "0".."7"
            RadixBase.DEC -> token !in hexDigits
            RadixBase.HEX -> true
        }

        val rows = listOf(
            listOf("AND", "OR", "XOR", "NOT"),
            listOf("A", "B", "<<", ">>"),
            listOf("C", "D", "7", "8"),
            listOf("E", "F", "9", "4"),
            listOf("5", "6", "1", "2"),
            listOf("3", "0", "⌫", "=")
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Quick utility top strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KeypadButton(
                        label = "AC 清零",
                        enabled = true,
                        isAccent = true,
                        modifier = Modifier.weight(1f),
                        tag = "base_btn_ac"
                    ) { onClearAll() }
                    KeypadButton(
                        label = "复制当前",
                        enabled = true,
                        isAccent = false,
                        modifier = Modifier.weight(1f),
                        tag = "base_btn_copy"
                    ) { copyRadix(activeBase) }
                }

                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { key ->
                            val isDigit = key.length == 1 && (key[0] in '0'..'9' || key[0] in 'A'..'F')
                            val enabled = if (isDigit) isDigitEnabled(key) else true
                            val isAccent = key in listOf("=", "NOT", "AND", "OR", "XOR", "<<", ">>", "⌫")
                            KeypadButton(
                                label = key,
                                enabled = enabled,
                                isAccent = isAccent,
                                modifier = Modifier.weight(1f),
                                tag = "base_key_$key"
                            ) {
                                when (key) {
                                    "AND" -> onBinaryOp(BitwiseOp.AND)
                                    "OR" -> onBinaryOp(BitwiseOp.OR)
                                    "XOR" -> onBinaryOp(BitwiseOp.XOR)
                                    "NOT" -> syncBufferFromValue(currentValue.inv())
                                    "<<" -> syncBufferFromValue(currentValue shl 1)
                                    ">>" -> syncBufferFromValue(currentValue ushr 1)
                                    "⌫" -> onBackspace()
                                    "=" -> onEquals()
                                    else -> onDigitPressed(key)
                                }
                            }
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
                title = "进制计算",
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
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        ReadoutsCard()
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        KeypadCard()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 580.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ReadoutsCard()
                    KeypadCard()
                }
            }
        }
    }
}

@Composable
private fun KeypadButton(
    label: String,
    enabled: Boolean,
    isAccent: Boolean,
    modifier: Modifier = Modifier,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(12.dp),
        color = when {
            !enabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f)
            isAccent -> BrandIndigo.copy(alpha = 0.14f)
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = when {
                    !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                    isAccent -> BrandIndigo
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}
