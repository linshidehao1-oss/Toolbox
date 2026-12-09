package com.example.ui.screens.tools.quick

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch
import java.security.SecureRandom
import kotlin.math.log2
import kotlin.math.roundToInt

private const val UPPERCASE_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
private const val LOWERCASE_CHARS = "abcdefghijklmnopqrstuvwxyz"
private const val DIGIT_CHARS = "0123456789"
private const val SYMBOL_CHARS = "!@#$%^&*()-_=+[]{}?"
private val AMBIGUOUS_SET = setOf('0', 'O', '1', 'l', 'I')

data class PasswordStrength(
    val entropyBits: Double,
    val label: String,
    val progress: Float
)

fun generateSecurePassword(
    length: Int,
    includeUppercase: Boolean,
    includeLowercase: Boolean,
    includeDigits: Boolean,
    includeSymbols: Boolean,
    excludeAmbiguous: Boolean,
    random: SecureRandom = SecureRandom()
): String {
    val safeLen = length.coerceIn(4, 64)
    val pools = buildList {
        if (includeUppercase) add(filterPool(UPPERCASE_CHARS, excludeAmbiguous))
        if (includeLowercase) add(filterPool(LOWERCASE_CHARS, excludeAmbiguous))
        if (includeDigits) add(filterPool(DIGIT_CHARS, excludeAmbiguous))
        if (includeSymbols) add(filterPool(SYMBOL_CHARS, excludeAmbiguous))
    }.filter { it.isNotEmpty() }

    val effectivePools = pools.ifEmpty { listOf(filterPool(LOWERCASE_CHARS, excludeAmbiguous)) }
    val combined = effectivePools.joinToString("")
    val chars = ArrayList<Char>(safeLen)

    for (pool in effectivePools) {
        if (chars.size < safeLen) {
            chars.add(pool[random.nextInt(pool.length)])
        }
    }
    while (chars.size < safeLen) {
        chars.add(combined[random.nextInt(combined.length)])
    }

    for (i in chars.lastIndex downTo 1) {
        val j = random.nextInt(i + 1)
        val tmp = chars[i]
        chars[i] = chars[j]
        chars[j] = tmp
    }
    return chars.joinToString("")
}

fun evaluatePasswordStrength(
    length: Int,
    includeUppercase: Boolean,
    includeLowercase: Boolean,
    includeDigits: Boolean,
    includeSymbols: Boolean,
    excludeAmbiguous: Boolean
): PasswordStrength {
    var poolSize = 0
    if (includeUppercase) poolSize += filterPool(UPPERCASE_CHARS, excludeAmbiguous).length
    if (includeLowercase) poolSize += filterPool(LOWERCASE_CHARS, excludeAmbiguous).length
    if (includeDigits) poolSize += filterPool(DIGIT_CHARS, excludeAmbiguous).length
    if (includeSymbols) poolSize += filterPool(SYMBOL_CHARS, excludeAmbiguous).length
    if (poolSize <= 1) poolSize = 26

    val bits = length * log2(poolSize.toDouble())
    return when {
        bits < 40.0 -> PasswordStrength(bits, "较弱", 0.25f)
        bits < 60.0 -> PasswordStrength(bits, "中等", 0.52f)
        bits < 80.0 -> PasswordStrength(bits, "强", 0.78f)
        else -> PasswordStrength(bits, "极强", 1f)
    }
}

private fun filterPool(source: String, excludeAmbiguous: Boolean): String =
    if (!excludeAmbiguous) source else source.filterNot { it in AMBIGUOUS_SET }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PasswordGeneratorScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val secureRandom = remember { SecureRandom() }

    var length by remember { mutableIntStateOf(16) }
    var useUpper by remember { mutableStateOf(true) }
    var useLower by remember { mutableStateOf(true) }
    var useDigits by remember { mutableStateOf(true) }
    var useSymbols by remember { mutableStateOf(true) }
    var excludeAmbiguous by remember { mutableStateOf(false) }

    var password by remember {
        mutableStateOf(
            generateSecurePassword(16, true, true, true, true, false, secureRandom)
        )
    }
    var copiedJustNow by remember { mutableStateOf(false) }
    val recentPasswords = remember { mutableStateListOf<String>() }

    fun regenerate() {
        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (password.isNotEmpty() && recentPasswords.firstOrNull() != password) {
            recentPasswords.add(0, password)
            if (recentPasswords.size > 6) recentPasswords.removeAt(recentPasswords.lastIndex)
        }
        password = generateSecurePassword(
            length = length,
            includeUppercase = useUpper,
            includeLowercase = useLower,
            includeDigits = useDigits,
            includeSymbols = useSymbols,
            excludeAmbiguous = excludeAmbiguous,
            random = secureRandom
        )
        copiedJustNow = false
    }

    fun ensureOneActiveAndRegenerate(
        nextUpper: Boolean = useUpper,
        nextLower: Boolean = useLower,
        nextDigits: Boolean = useDigits,
        nextSymbols: Boolean = useSymbols,
        nextExclude: Boolean = excludeAmbiguous
    ) {
        if (!nextUpper && !nextLower && !nextDigits && !nextSymbols) {
            scope.launch { snackbarHostState.showSnackbar("请至少保留一种字符类型") }
            return
        }
        useUpper = nextUpper
        useLower = nextLower
        useDigits = nextDigits
        useSymbols = nextSymbols
        excludeAmbiguous = nextExclude
        regenerate()
    }

    fun copyText(text: String) {
        clipboard.setText(AnnotatedString(text))
        copiedJustNow = true
        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar("已复制密码到剪贴板")
        }
    }

    val strength = remember(length, useUpper, useLower, useDigits, useSymbols, excludeAmbiguous) {
        evaluatePasswordStrength(length, useUpper, useLower, useDigits, useSymbols, excludeAmbiguous)
    }
    val strengthColor = when {
        strength.entropyBits < 40.0 -> AccentCoral
        strength.entropyBits < 60.0 -> AccentAmber
        strength.entropyBits < 80.0 -> BrandIndigo
        else -> AccentEmerald
    }

    @Composable
    fun OutputCard() {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "加密安全随机生成",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = strengthColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "${strength.label} · ${strength.entropyBits.roundToInt()} bit",
                                style = MaterialTheme.typography.labelSmall,
                                color = strengthColor,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .padding(horizontal = 14.dp, vertical = 16.dp)
                    ) {
                        Text(
                            text = password,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 28.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("password_output_text")
                        )
                    }

                    LinearProgressIndicator(
                        progress = { strength.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = strengthColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { regenerate() },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("password_regenerate_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("换一个")
                        }
                        Button(
                            onClick = { copyText(password) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("password_copy_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = if (copiedJustNow) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (copiedJustNow) "已复制" else "复制密码")
                        }
                    }
                }
            }

            if (recentPasswords.isNotEmpty()) {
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "本次会话临时记录（退出即清）",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            IconButton(
                                onClick = { recentPasswords.clear() },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "清空临时记录",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        recentPasswords.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { copyText(item) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = item,
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "复制",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun ConfigCard() {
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("密码长度", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "$length 位",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Slider(
                    value = length.toFloat(),
                    onValueChange = {
                        val v = it.roundToInt().coerceIn(6, 32)
                        if (v != length) {
                            length = v
                            regenerate()
                        }
                    },
                    valueRange = 6f..32f,
                    modifier = Modifier.testTag("password_length_slider")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(8, 12, 16, 24, 32).forEach { preset ->
                        FilterChip(
                            selected = length == preset,
                            onClick = {
                                length = preset
                                regenerate()
                            },
                            label = { Text("${preset}位") }
                        )
                    }
                }

                Text("包含字符集", style = MaterialTheme.typography.titleMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = useUpper,
                        onClick = { ensureOneActiveAndRegenerate(nextUpper = !useUpper) },
                        label = { Text("大写 A-Z") },
                        modifier = Modifier.testTag("password_upper_chip")
                    )
                    FilterChip(
                        selected = useLower,
                        onClick = { ensureOneActiveAndRegenerate(nextLower = !useLower) },
                        label = { Text("小写 a-z") },
                        modifier = Modifier.testTag("password_lower_chip")
                    )
                    FilterChip(
                        selected = useDigits,
                        onClick = { ensureOneActiveAndRegenerate(nextDigits = !useDigits) },
                        label = { Text("数字 0-9") },
                        modifier = Modifier.testTag("password_digits_chip")
                    )
                    FilterChip(
                        selected = useSymbols,
                        onClick = { ensureOneActiveAndRegenerate(nextSymbols = !useSymbols) },
                        label = { Text("符号 !@#") },
                        modifier = Modifier.testTag("password_symbols_chip")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("排除易混淆字符", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "移除 0 / O / 1 / l / I，避免肉眼认错",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = excludeAmbiguous,
                        onCheckedChange = { ensureOneActiveAndRegenerate(nextExclude = it) },
                        modifier = Modifier.testTag("password_ambiguous_switch")
                    )
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            ToolTopAppBar(
                title = "随机密码",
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
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        OutputCard()
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        ConfigCard()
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
                    OutputCard()
                    ConfigCard()
                }
            }
        }
    }
}
