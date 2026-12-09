package com.example.ui.screens.tools.efficiency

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt

enum class RepaymentMethod(val label: String) {
    EQUAL_INSTALLMENT("等额本息"),
    EQUAL_PRINCIPAL("等额本金")
}

data class LoanScheduleRow(
    val monthIndex: Int,
    val payment: Double,
    val principalPaid: Double,
    val interestPaid: Double,
    val remainingPrincipal: Double
)

data class LoanSummary(
    val firstMonthPayment: Double,
    val monthlyDecrease: Double,
    val totalPayment: Double,
    val totalInterest: Double,
    val principalYuan: Double,
    val schedule: List<LoanScheduleRow>
)

fun calculateLoanSummary(
    principalWan: Double,
    years: Int,
    annualRatePercent: Double,
    method: RepaymentMethod
): LoanSummary? {
    if (principalWan <= 0.0 || years <= 0 || annualRatePercent < 0.0) return null
    val principal = principalWan * 10_000.0
    val months = years * 12
    val monthlyRate = (annualRatePercent / 100.0) / 12.0

    val rows = ArrayList<LoanScheduleRow>(months)
    var totalPayment = 0.0

    when (method) {
        RepaymentMethod.EQUAL_INSTALLMENT -> {
            val monthlyPay = if (monthlyRate == 0.0) {
                principal / months
            } else {
                val factor = (1.0 + monthlyRate).pow(months)
                principal * monthlyRate * factor / (factor - 1.0)
            }
            var remaining = principal
            for (m in 1..months) {
                val interest = remaining * monthlyRate
                val principalPart = (monthlyPay - interest).coerceAtMost(remaining)
                remaining = (remaining - principalPart).coerceAtLeast(0.0)
                totalPayment += monthlyPay
                rows.add(
                    LoanScheduleRow(
                        monthIndex = m,
                        payment = monthlyPay,
                        principalPaid = principalPart,
                        interestPaid = interest,
                        remainingPrincipal = remaining
                    )
                )
            }
            return LoanSummary(
                firstMonthPayment = monthlyPay,
                monthlyDecrease = 0.0,
                totalPayment = totalPayment,
                totalInterest = (totalPayment - principal).coerceAtLeast(0.0),
                principalYuan = principal,
                schedule = rows
            )
        }

        RepaymentMethod.EQUAL_PRINCIPAL -> {
            val fixedPrincipal = principal / months
            var remaining = principal
            for (m in 1..months) {
                val interest = remaining * monthlyRate
                val pay = fixedPrincipal + interest
                remaining = (remaining - fixedPrincipal).coerceAtLeast(0.0)
                totalPayment += pay
                rows.add(
                    LoanScheduleRow(
                        monthIndex = m,
                        payment = pay,
                        principalPaid = fixedPrincipal,
                        interestPaid = interest,
                        remainingPrincipal = remaining
                    )
                )
            }
            val firstPay = rows.firstOrNull()?.payment ?: 0.0
            val decrease = fixedPrincipal * monthlyRate
            return LoanSummary(
                firstMonthPayment = firstPay,
                monthlyDecrease = decrease,
                totalPayment = totalPayment,
                totalInterest = (totalPayment - principal).coerceAtLeast(0.0),
                principalYuan = principal,
                schedule = rows
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoanCalculatorScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    var method by remember { mutableStateOf(RepaymentMethod.EQUAL_INSTALLMENT) }
    var principalText by remember { mutableStateOf("100") }
    var years by remember { mutableIntStateOf(30) }
    var rateText by remember { mutableStateOf("3.10") }
    var scheduleExpanded by remember { mutableStateOf(false) }

    val principalWan = principalText.toDoubleOrNull()?.coerceIn(0.0, 50_000.0) ?: 0.0
    val annualRate = rateText.toDoubleOrNull()?.coerceIn(0.0, 30.0) ?: 0.0
    val summary = remember(principalWan, years, annualRate, method) {
        calculateLoanSummary(principalWan, years, annualRate, method)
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
                    RepaymentMethod.entries.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = method == option,
                            onClick = { method = option },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = RepaymentMethod.entries.size
                            ),
                            modifier = Modifier.testTag("loan_method_${option.name.lowercase()}")
                        ) {
                            Text(option.label)
                        }
                    }
                }

                OutlinedTextField(
                    value = principalText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d{0,5}(\\.\\d{0,2})?$"))) {
                            principalText = input
                        }
                    },
                    label = { Text("贷款金额（万元）") },
                    suffix = { Text("万元") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("loan_principal_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("30", "50", "100", "200", "300").forEach { preset ->
                        FilterChip(
                            selected = principalText == preset,
                            onClick = { principalText = preset },
                            label = { Text("${preset}万") }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("贷款期限", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "$years 年 (${years * 12} 期)",
                        fontFamily = JetBrainsMonoFamily,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Slider(
                    value = years.toFloat(),
                    onValueChange = { years = it.roundToInt().coerceIn(1, 30) },
                    valueRange = 1f..30f
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(5, 10, 15, 20, 30).forEach { y ->
                        FilterChip(
                            selected = years == y,
                            onClick = { years = y },
                            label = { Text("${y}年") }
                        )
                    }
                }

                OutlinedTextField(
                    value = rateText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("^\\d{0,2}(\\.\\d{0,2})?$"))) {
                            rateText = input
                        }
                    },
                    label = { Text("年利率（%）") },
                    suffix = { Text("%") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("loan_rate_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "商贷 3.10%" to "3.10",
                        "公积金 2.85%" to "2.85",
                        "分期 4.20%" to "4.20"
                    ).forEach { (label, rateVal) ->
                        FilterChip(
                            selected = rateText == rateVal,
                            onClick = { rateText = rateVal },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun ResultsCard() {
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
                    if (summary == null) {
                        Text(
                            text = "请输入大于 0 的贷款金额",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = if (method == RepaymentMethod.EQUAL_INSTALLMENT) "每月固定月供" else "首月月供",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, "¥%.2f", summary.firstMonthPayment),
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("loan_monthly_payment_text")
                            )
                            if (method == RepaymentMethod.EQUAL_PRINCIPAL && summary.monthlyDecrease > 0.0) {
                                Text(
                                    text = String.format(Locale.US, "每月递减 ¥%.2f", summary.monthlyDecrease),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AccentOrange,
                                    modifier = Modifier.padding(bottom = 5.dp)
                                )
                            }
                        }

                        // Principal vs Interest split bar
                        val total = summary.totalPayment.coerceAtLeast(1.0)
                        val principalRatio = (summary.principalYuan / total).toFloat().coerceIn(0.05f, 0.99f)
                        val interestRatio = (1f - principalRatio).coerceAtLeast(0.01f)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(principalRatio)
                                    .fillMaxHeight()
                                    .background(BrandIndigo)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(interestRatio)
                                    .fillMaxHeight()
                                    .background(AccentOrange)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("贷款本金", style = MaterialTheme.typography.labelSmall, color = BrandIndigo)
                                Text(
                                    text = String.format(Locale.US, "%.2f 万", summary.principalYuan / 10_000.0),
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("累计利息", style = MaterialTheme.typography.labelSmall, color = AccentOrange)
                                Text(
                                    text = String.format(Locale.US, "%.2f 万", summary.totalInterest / 10_000.0),
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("还款总额", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = String.format(Locale.US, "%.2f 万", summary.totalPayment / 10_000.0),
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }
                }
            }

            if (summary != null && summary.schedule.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { scheduleExpanded = !scheduleExpanded }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("loan_schedule_toggle"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "前 12 期还款明细预览",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Icon(
                                imageVector = if (scheduleExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (scheduleExpanded) "收起" else "展开"
                            )
                        }

                        if (scheduleExpanded) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Text("期数", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(0.7f))
                                    Text("月供", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1.1f))
                                    Text("本金", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                                    Text("利息", style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                                }
                                summary.schedule.take(12).forEach { row ->
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = "第${row.monthIndex}期",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(0.7f)
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.0f", row.payment),
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1.1f)
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.0f", row.principalPaid),
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.0f", row.interestPaid),
                                            fontFamily = JetBrainsMonoFamily,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "房贷计算",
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
                        ResultsCard()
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
                    ResultsCard()
                    InputsCard()
                }
            }
        }
    }
}
