package com.example.ui.screens.tools.efficiency

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.min

enum class SplitMode(val label: String) {
    QUICK_EVEN("快速均摊"),
    MULTI_PAYER("多人垫付结算")
}

data class SplitMemberInput(
    val id: Int,
    val name: String,
    val paidText: String,
    val weight: Double = 1.0
)

data class SplitTransfer(
    val fromName: String,
    val toName: String,
    val amountYuan: Double
)

data class SplitSettlement(
    val totalPaid: Double,
    val totalShares: Double,
    val perShareYuan: Double,
    val transfers: List<SplitTransfer>
)

fun calculateSplitTransfers(members: List<SplitMemberInput>): SplitSettlement {
    if (members.isEmpty()) return SplitSettlement(0.0, 0.0, 0.0, emptyList())
    val paidList = members.map { it.paidText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0 }
    val weights = members.map { it.weight.coerceAtLeast(0.0) }
    val totalPaid = paidList.sum()
    val totalShares = weights.sum()
    if (totalPaid <= 0.0 || totalShares <= 0.0) {
        return SplitSettlement(totalPaid, totalShares, 0.0, emptyList())
    }

    val perShare = totalPaid / totalShares
    val balances = members.indices.map { i ->
        members[i].name.ifBlank { "成员${i + 1}" } to (paidList[i] - perShare * weights[i])
    }

    val debtors = balances.filter { it.second < -0.005 }
        .map { it.first to -it.second }
        .toMutableList()
    val creditors = balances.filter { it.second > 0.005 }
        .map { it.first to it.second }
        .toMutableList()

    val transfers = mutableListOf<SplitTransfer>()
    var d = 0
    var c = 0
    while (d < debtors.size && c < creditors.size) {
        val (dName, dNeed) = debtors[d]
        val (cName, cOwed) = creditors[c]
        val pay = min(dNeed, cOwed)
        if (pay >= 0.01) {
            transfers.add(SplitTransfer(fromName = dName, toName = cName, amountYuan = pay))
        }
        val remDebt = dNeed - pay
        val remCred = cOwed - pay
        if (remDebt <= 0.005) d++ else debtors[d] = dName to remDebt
        if (remCred <= 0.005) c++ else creditors[c] = cName to remCred
    }

    return SplitSettlement(
        totalPaid = totalPaid,
        totalShares = totalShares,
        perShareYuan = perShare,
        transfers = transfers
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SplitBillScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var mode by remember { mutableStateOf(SplitMode.QUICK_EVEN) }

    // Quick even state
    var totalText by remember { mutableStateOf("240") }
    var discountText by remember { mutableStateOf("0") }
    var peopleCount by remember { mutableIntStateOf(4) }

    // Multi-payer state
    var nextId by remember { mutableIntStateOf(4) }
    val members = remember {
        mutableStateListOf(
            SplitMemberInput(1, "我", "180", 1.0),
            SplitMemberInput(2, "小王", "60", 1.0),
            SplitMemberInput(3, "小李", "0", 1.0)
        )
    }

    val rawTotal = totalText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val discount = discountText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val netTotal = (rawTotal - discount).coerceAtLeast(0.0)
    val perPerson = if (peopleCount > 0) netTotal / peopleCount else 0.0

    val settlement = remember(members.toList()) { calculateSplitTransfers(members) }

    fun copySummary(text: String) {
        clipboard.setText(AnnotatedString(text))
        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar("已复制账单明细")
        }
    }

    @Composable
    fun ResultCard() {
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (mode == SplitMode.QUICK_EVEN) {
                    Text("每人应付", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = String.format(Locale.US, "¥%.2f", perPerson),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("split_per_person_text")
                    )
                    Text(
                        text = String.format(Locale.US, "实付总额 ¥%.2f ÷ %d 人", netTotal, peopleCount),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            val summary = buildString {
                                append("【AA 分账明细】\n")
                                append(String.format(Locale.US, "账单总额：¥%.2f\n", rawTotal))
                                if (discount > 0.0) {
                                    append(String.format(Locale.US, "优惠减免：-¥%.2f\n", discount))
                                }
                                append(String.format(Locale.US, "实付金额：¥%.2f\n", netTotal))
                                append("分摊人数：$peopleCount 人\n")
                                append(String.format(Locale.US, "每人应付：¥%.2f", perPerson))
                            }
                            copySummary(summary)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("split_copy_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("复制 AA 账单发群里")
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("总支出", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = String.format(Locale.US, "¥%.2f", settlement.totalPaid),
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("人均每份", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = String.format(Locale.US, "¥%.2f", settlement.perShareYuan),
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = AccentEmerald
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                    Text("最优结算转账方案", style = MaterialTheme.typography.titleMedium)
                    if (settlement.transfers.isEmpty()) {
                        Text(
                            text = "当前所有成员账目已结清，无需互相转账",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        settlement.transfers.forEach { t ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = AccentOrange.copy(alpha = 0.1f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${t.fromName}  →  ${t.toName}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = String.format(Locale.US, "¥%.2f", t.amountYuan),
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = AccentOrange
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val summary = buildString {
                                append("【多人垫付 AA 结算】\n")
                                append(String.format(Locale.US, "总花费：¥%.2f（每份 ¥%.2f）\n", settlement.totalPaid, settlement.perShareYuan))
                                members.forEach { m ->
                                    val p = m.paidText.toDoubleOrNull() ?: 0.0
                                    append("${m.name}：垫付 ¥${String.format(Locale.US, "%.2f", p)}（${m.weight}份）\n")
                                }
                                append("\n转账方案：\n")
                                if (settlement.transfers.isEmpty()) {
                                    append("无需转账，已平衡")
                                } else {
                                    settlement.transfers.forEach { t ->
                                        append("${t.fromName} 转给 ${t.toName} ¥${String.format(Locale.US, "%.2f", t.amountYuan)}\n")
                                    }
                                }
                            }.trim()
                            copySummary(summary)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("复制结算转账清单")
                    }
                }
            }
        }
    }

    @Composable
    fun InputsCard() {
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
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SplitMode.entries.forEachIndexed { idx, option ->
                        SegmentedButton(
                            selected = mode == option,
                            onClick = { mode = option },
                            shape = SegmentedButtonDefaults.itemShape(idx, SplitMode.entries.size),
                            modifier = Modifier.testTag("split_mode_${option.name.lowercase()}")
                        ) {
                            Text(option.label)
                        }
                    }
                }

                if (mode == SplitMode.QUICK_EVEN) {
                    OutlinedTextField(
                        value = totalText,
                        onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d{0,7}(\\.\\d{0,2})?$"))) totalText = it },
                        label = { Text("消费总金额（元）") },
                        prefix = { Text("¥") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("split_total_input")
                    )

                    OutlinedTextField(
                        value = discountText,
                        onValueChange = { if (it.isEmpty() || it.matches(Regex("^\\d{0,7}(\\.\\d{0,2})?$"))) discountText = it },
                        label = { Text("满减 / 红包抵扣（元，可选）") },
                        prefix = { Text("-¥") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("分摊人数", style = MaterialTheme.typography.titleMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (peopleCount > 1) peopleCount-- },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "减少人数")
                            }
                            Text(
                                text = "$peopleCount 人",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { if (peopleCount < 50) peopleCount++ },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "增加人数")
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(2, 3, 4, 5, 6, 8, 10).forEach { count ->
                            FilterChip(
                                selected = peopleCount == count,
                                onClick = { peopleCount = count },
                                label = { Text("${count}人") }
                            )
                        }
                    }
                } else {
                    members.forEachIndexed { index, member ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = member.name,
                                        onValueChange = { members[index] = member.copy(name = it) },
                                        label = { Text("姓名") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    OutlinedTextField(
                                        value = member.paidText,
                                        onValueChange = { input ->
                                            if (input.isEmpty() || input.matches(Regex("^\\d{0,7}(\\.\\d{0,2})?$"))) {
                                                members[index] = member.copy(paidText = input)
                                            }
                                        },
                                        label = { Text("垫付 ¥") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    if (members.size > 2) {
                                        IconButton(onClick = { members.removeAt(index) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "移除成员")
                                        }
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf(0.5 to "半份", 1.0 to "1份", 1.5 to "1.5份", 2.0 to "2份").forEach { (w, label) ->
                                        FilterChip(
                                            selected = member.weight == w,
                                            onClick = { members[index] = member.copy(weight = w) },
                                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            members.add(SplitMemberInput(nextId++, "成员${members.size + 1}", "0", 1.0))
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("添加成员")
                    }
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            ToolTopAppBar(
                title = "AA 分账",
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
                        InputsCard()
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        ResultCard()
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
                    ResultCard()
                    InputsCard()
                }
            }
        }
    }
}
