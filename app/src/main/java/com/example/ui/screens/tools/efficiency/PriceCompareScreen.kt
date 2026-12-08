package com.example.ui.screens.tools.efficiency

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.ui.components.ToolTopAppBar
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentEmeraldSoft
import com.example.ui.theme.JetBrainsMonoFamily
import java.util.Locale

enum class CompareDimension(val label: String, val baseLabel: String) {
    WEIGHT("重量 (g / kg / 斤)", "每100克"),
    VOLUME("容量 (ml / L)", "每100毫升"),
    COUNT("数量 (个 / 件 / 包)", "每1件")
}

enum class CompareUnit(
    val label: String,
    val dimension: CompareDimension,
    val factorToBase100Or1: Double
) {
    GRAM("克 (g)", CompareDimension.WEIGHT, 1.0),
    KILOGRAM("千克 (kg)", CompareDimension.WEIGHT, 1000.0),
    JIN("斤", CompareDimension.WEIGHT, 500.0),
    ML("毫升 (mL)", CompareDimension.VOLUME, 1.0),
    LITER("升 (L)", CompareDimension.VOLUME, 1000.0),
    PIECE("件/个", CompareDimension.COUNT, 1.0)
}

data class CompareItem(
    val id: Int,
    val name: String,
    val priceText: String,
    val couponText: String = "",
    val packCountText: String = "1",
    val amountText: String,
    val unit: CompareUnit
) {
    fun unitPrice(dimension: CompareDimension): Double? {
        val price = priceText.toDoubleOrNull() ?: return null
        val coupon = couponText.toDoubleOrNull() ?: 0.0
        val packCount = (packCountText.toDoubleOrNull() ?: 1.0).coerceAtLeast(1.0)
        val amount = amountText.toDoubleOrNull() ?: return null
        val netPrice = price - coupon
        if (netPrice <= 0.0 || amount <= 0.0) return null
        val normalized = packCount * amount * unit.factorToBase100Or1
        return when (dimension) {
            CompareDimension.WEIGHT, CompareDimension.VOLUME -> netPrice / (normalized / 100.0)
            CompareDimension.COUNT -> netPrice / normalized
        }
    }
}

@Composable
fun PriceCompareScreen(
    isFavorite: Boolean,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    var dimension by remember { mutableStateOf(CompareDimension.WEIGHT) }
    var nextId by remember { mutableStateOf(3) }
    val items = remember {
        mutableStateListOf(
            CompareItem(1, "商品 A (单袋装)", "19.9", "0", "1", "500", CompareUnit.GRAM),
            CompareItem(2, "商品 B (两袋实惠装)", "45.0", "5", "2", "600", CompareUnit.GRAM)
        )
    }

    val validPrices = items.mapNotNull { item ->
        item.unitPrice(dimension)?.let { item.id to it }
    }
    val bestId = validPrices.minByOrNull { it.second }?.first
    val worstPrice = validPrices.maxByOrNull { it.second }?.second
    val bestPrice = validPrices.minByOrNull { it.second }?.second

    Scaffold(
        topBar = {
            ToolTopAppBar(
                title = "商品比价",
                isFavorite = isFavorite,
                hapticEnabled = hapticEnabled,
                onBack = onBack,
                onToggleFavorite = onToggleFavorite
            )
        }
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
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompareDimension.entries.forEach { dim ->
                        val selected = dimension == dim
                        FilterChip(
                            selected = selected,
                            onClick = {
                                dimension = dim
                                val defaultUnit = CompareUnit.entries.first { it.dimension == dim }
                                for (i in items.indices) {
                                    items[i] = items[i].copy(unit = defaultUnit)
                                }
                            },
                            label = { Text(dim.label.substringBefore(" ")) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (bestId != null && bestPrice != null) {
                    val winner = items.first { it.id == bestId }
                    val savePct = if (worstPrice != null && worstPrice > bestPrice) {
                        ((worstPrice - bestPrice) / worstPrice * 100).toInt()
                    } else 0
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = AccentEmeraldSoft
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalOffer,
                                contentDescription = null,
                                tint = AccentEmerald
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "推荐购买：${winner.name}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = AccentEmerald,
                                    modifier = Modifier.testTag("price_winner_text")
                                )
                                val pctNote = if (savePct > 0) " · 比最贵方案省约 $savePct%" else ""
                                Text(
                                    text = "${dimension.baseLabel}仅 ¥${String.format(Locale.CHINA, "%.2f", bestPrice)}$pctNote",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AccentEmerald
                                )
                            }
                        }
                    }
                }

                val availableUnits = CompareUnit.entries.filter { it.dimension == dimension }
                items.forEachIndexed { index, item ->
                    val unitPrice = item.unitPrice(dimension)
                    val isWinner = item.id == bestId && validPrices.size >= 2
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp,
                        border = if (isWinner) {
                            androidx.compose.foundation.BorderStroke(2.dp, AccentEmerald)
                        } else null
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = item.name,
                                    onValueChange = { items[index] = item.copy(name = it) },
                                    label = { Text("商品名称") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                if (items.size > 2) {
                                    IconButton(onClick = { items.removeAt(index) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "移除商品")
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = item.priceText,
                                    onValueChange = { items[index] = item.copy(priceText = sanitizeDecimal(it)) },
                                    label = { Text("标价 (¥)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("price_input_$index")
                                )
                                OutlinedTextField(
                                    value = item.couponText,
                                    onValueChange = { items[index] = item.copy(couponText = sanitizeDecimal(it)) },
                                    label = { Text("立减/券 (¥)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = item.packCountText,
                                    onValueChange = { items[index] = item.copy(packCountText = it.filter(Char::isDigit).take(4)) },
                                    label = { Text("件/瓶数") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(0.8f)
                                )
                                Text("×", fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = item.amountText,
                                    onValueChange = { items[index] = item.copy(amountText = sanitizeDecimal(it)) },
                                    label = { Text("单件规格") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1.1f)
                                        .testTag("amount_input_$index")
                                )
                                var unitMenu by remember { mutableStateOf(false) }
                                Box {
                                    OutlinedButton(
                                        onClick = { unitMenu = true },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(item.unit.label.substringBefore(" "))
                                    }
                                    DropdownMenu(
                                        expanded = unitMenu,
                                        onDismissRequest = { unitMenu = false }
                                    ) {
                                        availableUnits.forEach { u ->
                                            DropdownMenuItem(
                                                text = { Text(u.label) },
                                                onClick = {
                                                    items[index] = item.copy(unit = u)
                                                    unitMenu = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            val rawPrice = item.priceText.toDoubleOrNull()
                            val rawCoupon = item.couponText.toDoubleOrNull() ?: 0.0
                            val invalidNet = rawPrice != null && (rawPrice - rawCoupon) <= 0.0
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when {
                                        unitPrice != null -> "${dimension.baseLabel}：¥${String.format(Locale.CHINA, "%.2f", unitPrice)}"
                                        invalidNet -> "立减金额已大于或等于标价"
                                        else -> "请输入有效价格与规格"
                                    },
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    color = when {
                                        isWinner -> AccentEmerald
                                        invalidNet -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                if (isWinner) {
                                    Text(
                                        text = "最划算",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = AccentEmerald
                                    )
                                }
                            }
                        }
                    }
                }

                if (items.size < 5) {
                    FilledTonalButton(
                        onClick = {
                            val defaultUnit = CompareUnit.entries.first { it.dimension == dimension }
                            items.add(
                                CompareItem(
                                    id = nextId++,
                                    name = "商品 ${('A' + items.size)}",
                                    priceText = "",
                                    couponText = "0",
                                    packCountText = "1",
                                    amountText = "",
                                    unit = defaultUnit
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_compare_item_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("添加对比商品")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

private fun sanitizeDecimal(raw: String): String {
    val sb = StringBuilder()
    var hasDot = false
    for (c in raw) {
        if (c.isDigit()) {
            sb.append(c)
        } else if (c == '.' && !hasDot) {
            hasDot = true
            sb.append(c)
        }
    }
    return sb.toString().take(10)
}
