package com.example.ui.screens.tools.efficiency

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch
import kotlin.math.ceil

data class TextStats(
    val totalChars: Int,
    val nonWhitespaceChars: Int,
    val cjkChars: Int,
    val latinWords: Int,
    val lines: Int,
    val nonEmptyLines: Int,
    val estReadMinutes: Int
)

fun computeTextStats(text: String): TextStats {
    if (text.isEmpty()) return TextStats(0, 0, 0, 0, 0, 0, 0)
    val total = text.length
    val nonWs = text.count { !it.isWhitespace() }
    val cjk = text.count { ch ->
        val code = ch.code
        code in 0x4E00..0x9FFF || code in 0x3400..0x4DBF
    }
    val latinWords = Regex("[A-Za-z0-9_]+").findAll(text).count()
    val rawLines = text.split('\n')
    val nonEmpty = rawLines.count { it.isNotBlank() }
    val combinedUnits = cjk + latinWords
    val estMins = if (combinedUnits == 0) 0 else ceil(combinedUnits / 350.0).toInt().coerceAtLeast(1)
    return TextStats(
        totalChars = total,
        nonWhitespaceChars = nonWs,
        cjkChars = cjk,
        latinWords = latinWords,
        lines = rawLines.size,
        nonEmptyLines = nonEmpty,
        estReadMinutes = estMins
    )
}

enum class TextTransformAction(val label: String) {
    REMOVE_EMPTY_LINES("去除空行"),
    DEDUPLICATE_LINES("按行去重"),
    TRIM_LINES("去首尾空格"),
    COLLAPSE_SPACES("合并多余空格"),
    TO_UPPERCASE("全转大写"),
    TO_LOWERCASE("全转小写"),
    ADD_LINE_NUMBERS("添加行号"),
    SORT_LINES("按行升序")
}

fun applyTextTransform(input: String, action: TextTransformAction): String {
    return when (action) {
        TextTransformAction.REMOVE_EMPTY_LINES ->
            input.lines().filter { it.isNotBlank() }.joinToString("\n")

        TextTransformAction.DEDUPLICATE_LINES ->
            input.lines().distinct().joinToString("\n")

        TextTransformAction.TRIM_LINES ->
            input.lines().joinToString("\n") { it.trim() }

        TextTransformAction.COLLAPSE_SPACES ->
            input.lines().joinToString("\n") { it.replace(Regex("[ \\t\\u00A0]+"), " ").trim() }

        TextTransformAction.TO_UPPERCASE ->
            input.uppercase()

        TextTransformAction.TO_LOWERCASE ->
            input.lowercase()

        TextTransformAction.ADD_LINE_NUMBERS ->
            input.lines().mapIndexed { idx, line -> "${idx + 1}. $line" }.joinToString("\n")

        TextTransformAction.SORT_LINES ->
            input.lines().sorted().joinToString("\n")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TextToolsScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var text by remember {
        mutableStateOf("输入或粘贴需要统计字数、清理格式的文字内容。\n支持一键去空行、按行去重和大小写转换。")
    }
    val undoStack = remember { mutableStateListOf<String>() }
    val stats = remember(text) { computeTextStats(text) }

    fun pushUndoAndUpdate(next: String) {
        if (next != text) {
            undoStack.add(text)
            if (undoStack.size > 20) undoStack.removeAt(0)
            text = next
        }
    }

    @Composable
    fun EditorCard() {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("文本编辑区") },
                    placeholder = { Text("在此输入或粘贴文本…") },
                    minLines = 6,
                    maxLines = 10,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("text_tools_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (undoStack.isNotEmpty()) {
                                text = undoStack.removeAt(undoStack.lastIndex)
                            }
                        },
                        enabled = undoStack.isNotEmpty(),
                        modifier = Modifier.height(44.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("撤销")
                    }
                    OutlinedButton(
                        onClick = { pushUndoAndUpdate("") },
                        enabled = text.isNotEmpty(),
                        modifier = Modifier.height(44.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("清空")
                    }
                    Button(
                        onClick = {
                            clipboard.setText(AnnotatedString(text))
                            if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar("已复制全部文本")
                            }
                        },
                        enabled = text.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("text_tools_copy_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("复制结果")
                    }
                }
            }
        }
    }

    @Composable
    fun StatsAndTransformsCard() {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("实时字数统计", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextStatCell("总字符", "${stats.totalChars}", BrandIndigo, Modifier.weight(1f))
                        TextStatCell("非空字符", "${stats.nonWhitespaceChars}", AccentViolet, Modifier.weight(1f))
                        TextStatCell("汉字数", "${stats.cjkChars}", AccentEmerald, Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextStatCell("英文/数字词", "${stats.latinWords}", AccentOrange, Modifier.weight(1f))
                        TextStatCell("有效行数", "${stats.nonEmptyLines}/${stats.lines}", BrandIndigo, Modifier.weight(1f))
                        TextStatCell("预计阅读", if (stats.estReadMinutes == 0) "0分" else "~${stats.estReadMinutes}分", AccentEmerald, Modifier.weight(1f))
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("一键排版与清理", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TextTransformAction.entries.forEach { action ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    pushUndoAndUpdate(applyTextTransform(text, action))
                                    if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                label = { Text(action.label) },
                                modifier = Modifier.testTag("text_action_${action.name.lowercase()}")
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
                title = "文本助手",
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
                            .weight(1.05f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        EditorCard()
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        StatsAndTransformsCard()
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
                    EditorCard()
                    StatsAndTransformsCard()
                }
            }
        }
    }
}

@Composable
private fun TextStatCell(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.09f)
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
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}
